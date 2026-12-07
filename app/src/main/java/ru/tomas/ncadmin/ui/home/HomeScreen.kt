package ru.tomas.ncadmin.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.tomas.ncadmin.data.AppContainer
import ru.tomas.ncadmin.data.api.NcUser
import ru.tomas.ncadmin.data.api.int
import ru.tomas.ncadmin.data.api.long
import ru.tomas.ncadmin.data.api.obj
import ru.tomas.ncadmin.data.repo.CompanionStatus
import ru.tomas.ncadmin.ui.common.formatBytes
import ru.tomas.ncadmin.ui.common.ncFactory
import ru.tomas.ncadmin.ui.common.userMessage
import ru.tomas.ncadmin.ui.theme.Avatar
import ru.tomas.ncadmin.ui.theme.Glass
import ru.tomas.ncadmin.ui.theme.GlassCard
import ru.tomas.ncadmin.ui.theme.GlassDivider
import ru.tomas.ncadmin.ui.theme.GlassIconButton
import ru.tomas.ncadmin.ui.theme.GlassListRow
import ru.tomas.ncadmin.ui.theme.GlassSection
import ru.tomas.ncadmin.ui.theme.IconBadge
import ru.tomas.ncadmin.ui.theme.LargeHeader
import ru.tomas.ncadmin.ui.theme.LocalBottomReserve
import ru.tomas.ncadmin.ui.theme.LocalThemeState
import ru.tomas.ncadmin.ui.theme.StatusPill
import ru.tomas.ncadmin.ui.theme.ThemeMode
import ru.tomas.ncadmin.ui.theme.Tone

/** Сводка с serverinfo; любое поле может отсутствовать (приложение serverinfo выключено). */
data class ServerStats(
    val users: Int? = null,
    val files: Long? = null,
    val active24h: Int? = null,
    val freeBytes: Long? = null,
)

data class HomeUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val host: String = "",
    val version: String = "",
    val me: String = "",
    val companion: CompanionStatus? = null,
    val stats: ServerStats = ServerStats(),
    val quotaAlerts: List<NcUser> = emptyList(),
    val disabled: Int = 0,
    val groups: Int? = null,
    val sampled: Int = 0,
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    val state = MutableStateFlow(HomeUiState())

    init { load() }

    fun load() {
        val acc = container.accounts.current
        state.update {
            it.copy(
                loading = true, error = null,
                host = acc?.host.orEmpty(), version = acc?.serverVersion.orEmpty(),
                me = acc?.displayName?.ifBlank { acc.loginName } ?: "",
            )
        }
        viewModelScope.launch {
            try {
                val s = container.requireSession()
                val companion = async { runCatching { s.companion.status() }.getOrNull() }
                val stats = async { runCatching { loadStats(s.ocs) }.getOrDefault(ServerStats()) }
                val groups = async { runCatching { s.groups.list().size }.getOrNull() }
                val users = s.users.list(limit = 200)
                val alerts = users
                    .filter { u -> (u.quota.relative ?: 0.0) >= 95.0 && !u.quota.isUnlimited }
                    .sortedByDescending { it.quota.relative ?: 0.0 }
                state.update {
                    it.copy(
                        loading = false,
                        companion = companion.await(),
                        stats = stats.await(),
                        groups = groups.await(),
                        quotaAlerts = alerts,
                        disabled = users.count { u -> !u.enabled },
                        sampled = users.size,
                    )
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                state.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }

    private suspend fun loadStats(ocs: ru.tomas.ncadmin.data.api.OcsClient): ServerStats {
        val d = ocs.get("/ocs/v2.php/apps/serverinfo/api/v1/info").obj() ?: return ServerStats()
        val nc = d["nextcloud"].obj()
        val storage = nc?.get("storage").obj()
        val system = nc?.get("system").obj()
        return ServerStats(
            users = storage?.int("num_users"),
            files = storage?.long("num_files"),
            active24h = d["activeUsers"].obj()?.int("last24hours"),
            freeBytes = system?.long("freespace"),
        )
    }
}

@Composable
fun HomeScreen(
    onUsers: () -> Unit,
    onGroups: () -> Unit,
    onSettings: () -> Unit,
    onApps: () -> Unit,
    onSystem: () -> Unit,
    onOpenUser: (String) -> Unit,
    onSwitchAccount: () -> Unit,
    showThemeToggle: Boolean = true,
    vm: HomeViewModel = viewModel(factory = ncFactory { c, _ -> HomeViewModel(c) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val p = Glass.colors
    val theme = LocalThemeState.current
    val columns = if (LocalConfiguration.current.screenWidthDp >= 600) 4 else 2
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            LargeHeader(
                title = "Обзор",
                eyebrow = state.host,
                subtitle = listOfNotNull(
                    state.version.takeIf { it.isNotBlank() }?.let { "Nextcloud $it" },
                    state.me.takeIf { it.isNotBlank() },
                ).joinToString(" · ").ifBlank { null },
                modifier = Modifier.statusBarsPadding().padding(top = 8.dp),
            ) {
                if (showThemeToggle) {
                    GlassIconButton(
                        if (theme.isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        "Сменить тему",
                        onClick = { theme.set(if (theme.isDark) ThemeMode.LIGHT else ThemeMode.DARK) },
                    )
                    GlassIconButton(Icons.Rounded.SwapHoriz, "Сменить сервер", onClick = onSwitchAccount)
                }
                GlassIconButton(Icons.Rounded.Refresh, "Обновить", onClick = vm::load)
            }
        }

        item {
            Reveal(shown, 0) { StatusCard(state) }
        }

        val attention = buildList<@Composable () -> Unit> {
            if (!state.loading && state.companion?.installed == false) add {
                GlassListRow(
                    "ncadmin_api не установлен",
                    subtitle = "Без него настройки и пользователи доступны только для чтения",
                    leading = { IconBadge(Icons.Rounded.WarningAmber, Tone.Warning) },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = p.text3) },
                    onClick = onSettings,
                )
            }
            state.quotaAlerts.take(5).forEach { u ->
                add {
                    GlassListRow(
                        u.displayNameOrId,
                        subtitle = "${u.id} · квота ${formatBytes(u.quota.used)} из ${formatBytes(u.quota.quota)}",
                        leading = { Avatar(u.displayNameOrId, u.id, size = 40.dp) },
                        trailing = { StatusPill("${(u.quota.relative ?: 0.0).toInt()} %", Tone.Danger) },
                        onClick = { onOpenUser(u.id) },
                    )
                }
            }
            if (state.disabled > 0) add {
                GlassListRow(
                    "Заблокированные учётные записи",
                    subtitle = "${state.disabled} из первых ${state.sampled}",
                    leading = { IconBadge(Icons.Rounded.Block, Tone.Neutral) },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = p.text3) },
                    onClick = onUsers,
                )
            }
        }
        if (attention.isNotEmpty()) {
            item {
                Reveal(shown, 1) {
                    GlassSection("Требует внимания") {
                        attention.forEachIndexed { i, row ->
                            if (i > 0) GlassDivider(inset = 70.dp)
                            row()
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Разделы",
                style = MaterialTheme.typography.labelMedium,
                color = p.text3,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
            )
        }
        val tiles = listOf(
            Tile("Пользователи", state.stats.users?.let { "$it в системе" } ?: "поиск, квоты, доступ", Icons.Rounded.People, onUsers),
            Tile("Группы", state.groups?.let { "$it групп" } ?: "состав и субадмины", Icons.Rounded.Groups, onGroups),
            Tile("Приложения", "включение и выключение", Icons.Rounded.Apps, onApps),
            Tile("config.php", "через ncadmin_api", Icons.Rounded.Code, onSystem),
            Tile("Параметры", "общий доступ, почта, пароли", Icons.Rounded.Tune, onSettings),
        )
        tiles.chunked(columns).forEachIndexed { rowIndex, row ->
            item {
                Reveal(shown, 2 + rowIndex) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { t -> TileCard(t, Modifier.weight(1f)) }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        item { Spacer(Modifier.navigationBarsPadding().height(LocalBottomReserve.current)) }
    }
}

private data class Tile(val title: String, val sub: String, val icon: ImageVector, val onClick: () -> Unit)

@Composable
private fun TileCard(t: Tile, modifier: Modifier) {
    val p = Glass.colors
    GlassCard(modifier.heightIn(min = 118.dp), onClick = t.onClick, shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp), contentPadding = PaddingValues(16.dp)) {
        IconBadge(t.icon)
        Spacer(Modifier.height(16.dp))
        Text(t.title, style = MaterialTheme.typography.titleSmall, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(t.sub, style = MaterialTheme.typography.bodySmall, color = p.text3, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun StatusCard(state: HomeUiState) {
    val p = Glass.colors
    val ok = state.error == null
    GlassCard(Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            state.loading -> p.text3
                            ok -> p.success
                            else -> p.danger
                        },
                    ),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                when {
                    state.loading -> "Проверяю сервер…"
                    ok -> "Сервер на связи"
                    else -> "Нет связи с сервером"
                },
                style = MaterialTheme.typography.titleSmall,
                color = p.text,
                modifier = Modifier.weight(1f),
            )
            val c = state.companion
            when {
                c == null -> {}
                c.installed -> StatusPill("ncadmin_api ${c.version}", Tone.Accent)
                else -> StatusPill("без ncadmin_api", Tone.Warning)
            }
        }
        if (!ok) {
            Spacer(Modifier.height(8.dp))
            Text(state.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.danger)
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("Пользователи", state.stats.users?.toString() ?: state.sampled.takeIf { it > 0 }?.toString() ?: "—", Modifier.weight(1f))
            Metric("Активны за сутки", state.stats.active24h?.toString() ?: "—", Modifier.weight(1f))
            Metric("Свободно", state.stats.freeBytes?.let { formatBytes(it) } ?: "—", Modifier.weight(1f), icon = Icons.Rounded.Storage)
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier, icon: ImageVector? = null) {
    val p = Glass.colors
    Column(
        modifier
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
            .background(p.l1)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = p.text3, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, tint = p.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(value, style = MaterialTheme.typography.titleLarge, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Плавное появление блоков с небольшим сдвигом и задержкой по порядку. */
@Composable
private fun Reveal(visible: Boolean, order: Int, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(480, delayMillis = order * 60)) +
            slideInVertically(tween(520, delayMillis = order * 60)) { it / 8 },
    ) {
        content()
    }
}
