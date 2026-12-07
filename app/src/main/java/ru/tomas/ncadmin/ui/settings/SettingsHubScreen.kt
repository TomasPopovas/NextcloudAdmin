package ru.tomas.ncadmin.ui.settings

import ru.tomas.ncadmin.L
import ru.tomas.ncadmin.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.tomas.ncadmin.data.AppContainer
import ru.tomas.ncadmin.data.repo.CompanionStatus
import ru.tomas.ncadmin.ui.common.ncFactory
import ru.tomas.ncadmin.ui.common.userMessage
import ru.tomas.ncadmin.ui.theme.ButtonKind
import ru.tomas.ncadmin.ui.theme.Glass
import ru.tomas.ncadmin.ui.theme.GlassButton
import ru.tomas.ncadmin.ui.theme.GlassCard
import ru.tomas.ncadmin.ui.theme.GlassDivider
import ru.tomas.ncadmin.ui.theme.GlassListRow
import ru.tomas.ncadmin.ui.theme.GlassSection
import ru.tomas.ncadmin.ui.theme.IconBadge
import ru.tomas.ncadmin.ui.theme.LargeHeader
import ru.tomas.ncadmin.ui.theme.LocalBottomReserve
import ru.tomas.ncadmin.ui.theme.Tone

data class HubUiState(
    val status: CompanionStatus? = null,
    val checking: Boolean = true,
    val error: String? = null,
)

class SettingsHubViewModel(private val container: AppContainer) : ViewModel() {
    val state = MutableStateFlow(HubUiState())

    init { check() }

    fun check() {
        viewModelScope.launch {
            state.update { it.copy(checking = true, error = null) }
            try {
                val st = container.requireSession().companion.status()
                state.update { it.copy(status = st, checking = false) }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                state.update { it.copy(checking = false, error = e.userMessage()) }
            }
        }
    }

    fun confirmNow() {
        viewModelScope.launch {
            runCatching { container.requireSession().companion.confirm() }
            check()
        }
    }
}

private fun sectionIcon(id: String): ImageVector = when (id) {
    "basic" -> Icons.Rounded.Schedule
    "sharing" -> Icons.Rounded.Share
    "federation" -> Icons.Rounded.Public
    "security" -> Icons.Rounded.Lock
    "theming" -> Icons.Rounded.Palette
    else -> Icons.Rounded.Tune
}

@Composable
fun SettingsHubScreen(
    onServers: () -> Unit,
    onOpenSection: (String) -> Unit,
    onOpenSystem: () -> Unit,
    onOpenApps: () -> Unit,
    vm: SettingsHubViewModel = viewModel(factory = ncFactory { c, _ -> SettingsHubViewModel(c) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val p = Glass.colors
    val chevron: @Composable () -> Unit = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = p.text3) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            LargeHeader(
                title = L.s(R.string.nav_server),
                subtitle = L.s(R.string.hub_sub),
                modifier = Modifier.statusBarsPadding().padding(top = 8.dp),
            )
        }
        item { CompanionCard(state, onRecheck = vm::check, onConfirm = vm::confirmNow) }
        item {
            GlassSection(L.s(R.string.section_settings)) {
                SettingsCatalog.sections.forEachIndexed { i, s ->
                    if (i > 0) GlassDivider(inset = 68.dp)
                    GlassListRow(
                        s.title,
                        subtitle = s.description,
                        leading = { IconBadge(sectionIcon(s.id)) },
                        trailing = chevron,
                        onClick = { onOpenSection(s.id) },
                    )
                }
            }
        }
        item {
            GlassSection(L.s(R.string.hub_system)) {
                GlassListRow(
                    L.s(R.string.apps_title),
                    subtitle = L.s(R.string.hub_apps_sub),
                    leading = { IconBadge(Icons.Rounded.Apps) },
                    trailing = chevron,
                    onClick = onOpenApps,
                )
                GlassDivider(inset = 68.dp)
                GlassListRow(
                    "config.php",
                    subtitle = L.s(R.string.hub_config_sub),
                    leading = { IconBadge(Icons.Rounded.Code) },
                    trailing = chevron,
                    onClick = onOpenSystem,
                )
            }
        }
        item {
            GlassSection(L.s(R.string.hub_connections)) {
                GlassListRow(
                    L.s(R.string.servers_title),
                    subtitle = L.s(R.string.hub_servers_sub),
                    leading = { IconBadge(Icons.Rounded.Dns) },
                    trailing = chevron,
                    onClick = onServers,
                )
            }
        }
        item { Spacer(Modifier.navigationBarsPadding().height(LocalBottomReserve.current)) }
    }
}

@Composable
private fun CompanionCard(state: HubUiState, onRecheck: () -> Unit, onConfirm: () -> Unit) {
    val p = Glass.colors
    val st = state.status
    val ok = st?.installed == true
    GlassCard(
        Modifier.fillMaxWidth(),
        tint = if (ok || state.checking) null else p.warningSoft,
        contentPadding = PaddingValues(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber, if (ok) Tone.Success else Tone.Warning)
            Spacer(Modifier.width(14.dp))
            Text(
                when {
                    state.checking -> L.s(R.string.companion_checking)
                    state.error != null -> L.s(R.string.companion_check_failed)
                    ok -> L.s(R.string.companion_installed, st?.version.orEmpty())
                    else -> L.s(R.string.companion_missing)
                },
                style = MaterialTheme.typography.titleSmall,
                color = p.text,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            when {
                state.error != null -> state.error.orEmpty()
                ok && st?.confirmed == true -> L.s(R.string.companion_confirmed)
                ok -> L.s(R.string.companion_will_confirm)
                else -> L.s(R.string.companion_missing_long)
            },
            style = MaterialTheme.typography.bodySmall,
            color = p.text2,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton(L.s(R.string.action_check), onClick = onRecheck, kind = ButtonKind.Secondary, loading = state.checking)
            if (ok && st?.confirmed != true) GlassButton(L.s(R.string.action_confirm), onClick = onConfirm, kind = ButtonKind.Ghost)
        }
    }
}
