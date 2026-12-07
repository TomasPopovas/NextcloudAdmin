package ru.tomas.ncadmin.ui.home

import ru.tomas.ncadmin.L
import ru.tomas.ncadmin.R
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.tomas.ncadmin.data.AppContainer
import ru.tomas.ncadmin.data.api.NcUser
import ru.tomas.ncadmin.data.repo.CompanionStatus
import ru.tomas.ncadmin.data.repo.ServerStats
import ru.tomas.ncadmin.data.repo.loadOverview
import ru.tomas.ncadmin.widget.OverviewWidget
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
                val o = container.requireSession().loadOverview()
                state.update {
                    it.copy(
                        loading = false,
                        companion = o.companion,
                        stats = o.stats,
                        groups = o.groups,
                        quotaAlerts = o.quotaAlerts,
                        disabled = o.disabled,
                        sampled = o.sampled,
                    )
                }
                acc?.host?.let { OverviewWidget.pushFromApp(container.appContext, it, o) }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                state.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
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
                title = L.s(R.string.nav_overview),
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
                        L.s(R.string.action_toggle_theme),
                        onClick = { theme.set(if (theme.isDark) ThemeMode.LIGHT else ThemeMode.DARK) },
                    )
                    GlassIconButton(Icons.Rounded.SwapHoriz, L.s(R.string.action_switch_server), onClick = onSwitchAccount)
                }
                GlassIconButton(Icons.Rounded.Refresh, L.s(R.string.action_refresh_short), onClick = vm::load)
            }
        }

        item {
            Reveal(shown, 0) { StatusCard(state) }
        }

        val attention = buildList<@Composable () -> Unit> {
            if (!state.loading && state.companion?.installed == false) add {
                GlassListRow(
                    L.s(R.string.companion_missing),
                    subtitle = L.s(R.string.companion_missing_short),
                    leading = { IconBadge(Icons.Rounded.WarningAmber, Tone.Warning) },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = p.text3) },
                    onClick = onSettings,
                )
            }
            state.quotaAlerts.take(5).forEach { u ->
                add {
                    GlassListRow(
                        u.displayNameOrId,
                        subtitle = L.s(R.string.home_quota_line, u.id, formatBytes(u.quota.used), formatBytes(u.quota.quota)),
                        leading = { Avatar(u.displayNameOrId, u.id, size = 40.dp) },
                        trailing = { StatusPill("${(u.quota.relative ?: 0.0).toInt()} %", Tone.Danger) },
                        onClick = { onOpenUser(u.id) },
                    )
                }
            }
            if (state.disabled > 0) add {
                GlassListRow(
                    L.s(R.string.home_disabled_accounts),
                    subtitle = L.s(R.string.home_disabled_of, state.disabled, state.sampled),
                    leading = { IconBadge(Icons.Rounded.Block, Tone.Neutral) },
                    trailing = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = p.text3) },
                    onClick = onUsers,
                )
            }
        }
        if (attention.isNotEmpty()) {
            item {
                Reveal(shown, 1) {
                    GlassSection(L.s(R.string.home_attention)) {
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
                L.s(R.string.home_sections),
                style = MaterialTheme.typography.labelMedium,
                color = p.text3,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
            )
        }
        val tiles = listOf(
            Tile(L.s(R.string.nav_users), state.stats.users?.let { L.s(R.string.tile_users_count, it) } ?: L.s(R.string.tile_users_sub), Icons.Rounded.People, onUsers),
            Tile(L.s(R.string.nav_groups), state.groups?.let { L.s(R.string.tile_groups_count, it) } ?: L.s(R.string.tile_groups_sub), Icons.Rounded.Groups, onGroups),
            Tile(L.s(R.string.apps_title), L.s(R.string.tile_apps_sub), Icons.Rounded.Apps, onApps),
            Tile("config.php", L.s(R.string.tile_config_sub), Icons.Rounded.Code, onSystem),
            Tile(L.s(R.string.section_settings), L.s(R.string.tile_settings_sub), Icons.Rounded.Tune, onSettings),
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
                    state.loading -> L.s(R.string.status_checking)
                    ok -> L.s(R.string.status_online)
                    else -> L.s(R.string.status_offline)
                },
                style = MaterialTheme.typography.titleSmall,
                color = p.text,
                modifier = Modifier.weight(1f),
            )
            val c = state.companion
            when {
                c == null -> {}
                c.installed -> StatusPill("ncadmin_api ${c.version}", Tone.Accent)
                else -> StatusPill(L.s(R.string.pill_no_companion), Tone.Warning)
            }
        }
        if (!ok) {
            Spacer(Modifier.height(8.dp))
            Text(state.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = p.danger)
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric(L.s(R.string.nav_users), state.stats.users?.toString() ?: state.sampled.takeIf { it > 0 }?.toString() ?: "—", Modifier.weight(1f))
            Metric(L.s(R.string.metric_active), state.stats.active24h?.toString() ?: "—", Modifier.weight(1f))
            Metric(L.s(R.string.metric_free), state.stats.freeBytes?.let { formatBytes(it) } ?: "—", Modifier.weight(1f))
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
            // Длинные значения («245.3 GB») уменьшаем, чтобы они не обрезались на узких экранах.
            val style = when {
                value.length <= 6 -> MaterialTheme.typography.titleLarge
                value.length <= 8 -> MaterialTheme.typography.titleMedium
                else -> MaterialTheme.typography.titleSmall
            }
            Text(value, style = style, color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
