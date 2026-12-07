package ru.tomas.ncadmin.widget

import ru.tomas.ncadmin.L
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import ru.tomas.ncadmin.MainActivity
import ru.tomas.ncadmin.NcAdminApp
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.data.repo.Overview
import ru.tomas.ncadmin.data.repo.loadOverview
import ru.tomas.ncadmin.ui.common.formatBytes
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.DateFormat
import java.util.Date
import javax.net.ssl.SSLException

/**
 * Виджет «Обзор сервера» для домашнего экрана: состояние, пользователи, активность,
 * свободное место и самое важное предупреждение.
 *
 * Источники данных:
 *  - приложение: каждый раз, когда открывается «Обзор», готовые данные сразу кладутся в виджет
 *    (без отдельного запроса — так виджет обновляется даже там, где системе не нравится
 *    сеть в фоне);
 *  - сам виджет: раз в 30 минут и по кнопке ↻.
 * При ошибке показываются последние успешные данные с пометкой времени.
 */
class OverviewWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refresh(context, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) refresh(context, widgetIds(context))
    }

    private fun refresh(context: Context, ids: IntArray) {
        if (ids.isEmpty()) return
        val mgr = AppWidgetManager.getInstance(context)
        val app = context.applicationContext as NcAdminApp
        val pending = goAsync()
        ids.forEach {
            mgr.partiallyUpdateAppWidget(it, RemoteViews(context.packageName, R.layout.widget_overview).apply {
                setTextViewText(R.id.w_updated, L.s(R.string.widget_updating))
            })
        }
        scope.launch {
            try {
                val session = app.container.session
                val views = if (session == null) {
                    base(context).apply {
                        setTextViewText(R.id.w_host, "Orbit")
                        setTextViewText(R.id.w_status, L.s(R.string.widget_sign_in))
                        setTextColor(R.id.w_dot, MUTED)
                        setTextViewText(R.id.w_alert, "")
                        setTextViewText(R.id.w_updated, "")
                    }
                } else {
                    val host = session.account.host
                    try {
                        val o = withTimeout(25_000) { session.loadOverview() }
                        WidgetCache.save(context, host, o)
                        render(context, host, o, System.currentTimeMillis())
                    } catch (e: Exception) {
                        offline(context, host, friendly(e))
                    }
                }
                ids.forEach { mgr.updateAppWidget(it, views) }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "ru.tomas.ncadmin.widget.REFRESH"
        private val SUCCESS = Color.parseColor("#63D6A5")
        private val WARNING = Color.parseColor("#F4BE6A")
        private val DANGER = Color.parseColor("#FF8A93")
        private val MUTED = Color.parseColor("#8E98A8")
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private fun widgetIds(context: Context): IntArray =
            AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, OverviewWidget::class.java))

        /** Приложение уже загрузило сводку — сразу показываем её в виджете, без сетевого запроса. */
        fun pushFromApp(context: Context, host: String, o: Overview) {
            WidgetCache.save(context, host, o)
            val ids = widgetIds(context)
            if (ids.isEmpty()) return
            val views = render(context, host, o, System.currentTimeMillis())
            val mgr = AppWidgetManager.getInstance(context)
            ids.forEach { mgr.updateAppWidget(it, views) }
        }

        private fun render(context: Context, host: String, o: Overview, at: Long): RemoteViews {
            val snap = WidgetCache.snapshot(host, o, at)
            return fromSnapshot(context, snap).apply {
                setTextViewText(
                    R.id.w_status,
                    if (o.companion?.installed == false) L.s(R.string.widget_online_no_companion) else L.s(R.string.status_online),
                )
                setTextColor(R.id.w_dot, if (o.companion?.installed == false) WARNING else SUCCESS)
                setTextViewText(R.id.w_updated, L.s(R.string.widget_updated_prefix) + time(at))
            }
        }

        /** Нет связи: последние данные (если были) + понятная причина. */
        private fun offline(context: Context, host: String, reason: String): RemoteViews {
            val cached = WidgetCache.load(context)?.takeIf { it.host == host }
            val views = if (cached != null) fromSnapshot(context, cached) else base(context).apply {
                setTextViewText(R.id.w_host, host)
            }
            return views.apply {
                setTextViewText(R.id.w_status, L.s(R.string.status_offline))
                setTextColor(R.id.w_dot, DANGER)
                setTextViewText(R.id.w_alert, reason)
                setTextColor(R.id.w_alert, DANGER)
                setTextViewText(
                    R.id.w_updated,
                    if (cached != null) L.s(R.string.widget_data_from, time(cached.at), time(System.currentTimeMillis()))
                    else L.s(R.string.widget_checked_at, time(System.currentTimeMillis())),
                )
            }
        }

        private fun fromSnapshot(context: Context, s: WidgetCache.Snapshot): RemoteViews = base(context).apply {
            setTextViewText(R.id.w_host, s.host)
            setTextViewText(R.id.w_users, s.users)
            setTextViewText(R.id.w_active, s.active)
            setTextViewText(R.id.w_free, s.free)
            setTextViewText(R.id.w_alert, s.alert)
            setTextColor(R.id.w_alert, if (s.alertDanger) DANGER else MUTED)
        }

        /** Разметка с обработчиками: весь виджет открывает приложение, кнопка — обновляет. */
        private fun base(context: Context) = RemoteViews(context.packageName, R.layout.widget_overview).apply {
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val refresh = PendingIntent.getBroadcast(
                context, 1,
                Intent(context, OverviewWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            setOnClickPendingIntent(R.id.widget_root, open)
            setOnClickPendingIntent(R.id.w_refresh, refresh)
        }

        private fun time(millis: Long): String = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(millis))

        /** Человеческая причина вместо сырого текста исключения. */
        private fun friendly(e: Throwable): String {
            var t: Throwable? = e
            while (t != null) {
                when (t) {
                    is UnknownHostException -> return L.s(R.string.widget_err_dns)
                    is ConnectException, is NoRouteToHostException ->
                        return L.s(R.string.widget_err_connect)
                    is SocketTimeoutException, is TimeoutCancellationException -> return L.s(R.string.widget_err_timeout)
                    is SSLException -> return L.s(R.string.widget_err_tls)
                }
                t = t.cause
            }
            return e.message?.take(100) ?: L.s(R.string.widget_err_generic)
        }
    }
}

/** Последние успешные данные виджета (переживают перезапуск и отсутствие сети). */
object WidgetCache {
    data class Snapshot(
        val host: String,
        val users: String,
        val active: String,
        val free: String,
        val alert: String,
        val alertDanger: Boolean,
        val at: Long,
    )

    private const val PREFS = "overview_widget"

    fun snapshot(host: String, o: Overview, at: Long): Snapshot {
        val alert = when {
            o.quotaAlerts.isNotEmpty() -> {
                val more = if (o.quotaAlerts.size > 1) L.s(R.string.widget_and_more, o.quotaAlerts.size - 1) else ""
                L.s(R.string.widget_quota_full, o.quotaAlerts.first().id) + more
            }
            o.disabled > 0 -> L.s(R.string.widget_disabled_accounts, o.disabled)
            else -> L.s(R.string.widget_no_alerts)
        }
        return Snapshot(
            host = host,
            users = (o.stats.users ?: o.sampled).toString(),
            active = o.stats.active24h?.toString() ?: "—",
            free = o.stats.freeBytes?.let { formatBytes(it) } ?: "—",
            alert = alert,
            alertDanger = o.quotaAlerts.isNotEmpty(),
            at = at,
        )
    }

    fun save(context: Context, host: String, o: Overview) {
        val s = snapshot(host, o, System.currentTimeMillis())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("host", s.host)
            .putString("users", s.users)
            .putString("active", s.active)
            .putString("free", s.free)
            .putString("alert", s.alert)
            .putBoolean("alertDanger", s.alertDanger)
            .putLong("at", s.at)
            .apply()
    }

    fun load(context: Context): Snapshot? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val host = p.getString("host", null) ?: return null
        return Snapshot(
            host = host,
            users = p.getString("users", "—") ?: "—",
            active = p.getString("active", "—") ?: "—",
            free = p.getString("free", "—") ?: "—",
            alert = p.getString("alert", "") ?: "",
            alertDanger = p.getBoolean("alertDanger", false),
            at = p.getLong("at", 0L),
        )
    }
}
