package ru.tomas.ncadmin.widget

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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import ru.tomas.ncadmin.MainActivity
import ru.tomas.ncadmin.NcAdminApp
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.data.repo.Overview
import ru.tomas.ncadmin.data.repo.loadOverview
import ru.tomas.ncadmin.ui.common.formatBytes
import java.text.DateFormat
import java.util.Date

/**
 * Виджет «Обзор сервера» для домашнего экрана: состояние, пользователи, активность,
 * свободное место и самое важное предупреждение. Обновляется раз в 30 минут,
 * по кнопке и каждый раз, когда в приложении открывается «Обзор».
 */
class OverviewWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        refresh(context, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val mgr = AppWidgetManager.getInstance(context)
            refresh(context, mgr.getAppWidgetIds(ComponentName(context, OverviewWidget::class.java)))
        }
    }

    private fun refresh(context: Context, ids: IntArray) {
        if (ids.isEmpty()) return
        val mgr = AppWidgetManager.getInstance(context)
        val app = context.applicationContext as NcAdminApp
        val pending = goAsync()
        ids.forEach { mgr.partiallyUpdateAppWidget(it, RemoteViews(context.packageName, R.layout.widget_overview).apply {
            setTextViewText(R.id.w_updated, "Обновляю…")
        }) }
        scope.launch {
            try {
                val session = app.container.session
                val views = if (session == null) {
                    base(context).apply {
                        setTextViewText(R.id.w_host, "NC Admin")
                        setTextViewText(R.id.w_status, "Войдите в приложение")
                        setTextColor(R.id.w_dot, MUTED)
                        setTextViewText(R.id.w_alert, "")
                        setTextViewText(R.id.w_updated, "")
                    }
                } else {
                    try {
                        val o = withTimeout(25_000) { session.loadOverview() }
                        render(context, session.account.host, o)
                    } catch (e: Exception) {
                        base(context).apply {
                            setTextViewText(R.id.w_host, session.account.host)
                            setTextViewText(R.id.w_status, "Нет связи с сервером")
                            setTextColor(R.id.w_dot, DANGER)
                            setTextViewText(R.id.w_alert, e.message.orEmpty().take(120))
                            setTextViewText(R.id.w_updated, stamp())
                        }
                    }
                }
                ids.forEach { mgr.updateAppWidget(it, views) }
            } finally {
                pending.finish()
            }
        }
    }

    private fun render(context: Context, host: String, o: Overview): RemoteViews = base(context).apply {
        setTextViewText(R.id.w_host, host)
        setTextViewText(R.id.w_status, if (o.companion?.installed == false) "На связи · без ncadmin_api" else "Сервер на связи")
        setTextColor(R.id.w_dot, if (o.companion?.installed == false) WARNING else SUCCESS)
        setTextViewText(R.id.w_users, (o.stats.users ?: o.sampled).toString())
        setTextViewText(R.id.w_active, o.stats.active24h?.toString() ?: "—")
        setTextViewText(R.id.w_free, o.stats.freeBytes?.let { formatBytes(it) } ?: "—")
        val alert = when {
            o.quotaAlerts.isNotEmpty() -> {
                val first = o.quotaAlerts.first()
                val more = if (o.quotaAlerts.size > 1) " и ещё ${o.quotaAlerts.size - 1}" else ""
                "Квота заполнена: ${first.id}$more"
            }
            o.disabled > 0 -> "Заблокировано учётных записей: ${o.disabled}"
            else -> "Предупреждений нет"
        }
        setTextViewText(R.id.w_alert, alert)
        setTextColor(R.id.w_alert, if (o.quotaAlerts.isNotEmpty()) DANGER else MUTED)
        setTextViewText(R.id.w_updated, stamp())
    }

    /** Разметка с обработчиками нажатий: весь виджет открывает приложение, кнопка — обновляет. */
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

    private fun stamp(): String = "Обновлено " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date())

    companion object {
        const val ACTION_REFRESH = "ru.tomas.ncadmin.widget.REFRESH"
        private val SUCCESS = Color.parseColor("#63D6A5")
        private val WARNING = Color.parseColor("#F4BE6A")
        private val DANGER = Color.parseColor("#FF8A93")
        private val MUTED = Color.parseColor("#8E98A8")
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Попросить виджеты обновиться (если хотя бы один установлен). */
        fun requestUpdate(context: Context) {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            val ids = mgr.getAppWidgetIds(ComponentName(context, OverviewWidget::class.java))
            if (ids.isNotEmpty()) {
                context.sendBroadcast(Intent(context, OverviewWidget::class.java).setAction(ACTION_REFRESH))
            }
        }
    }
}
