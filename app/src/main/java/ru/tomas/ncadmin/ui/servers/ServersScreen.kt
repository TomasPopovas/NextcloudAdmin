package ru.tomas.ncadmin.ui.servers

import ru.tomas.ncadmin.L
import ru.tomas.ncadmin.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ru.tomas.ncadmin.data.AppContainer
import ru.tomas.ncadmin.data.auth.Account
import ru.tomas.ncadmin.ui.common.BackButton
import ru.tomas.ncadmin.ui.common.ConfirmDialog
import ru.tomas.ncadmin.ui.common.ncFactory
import ru.tomas.ncadmin.ui.theme.ButtonKind
import ru.tomas.ncadmin.ui.theme.Glass
import ru.tomas.ncadmin.ui.theme.GlassButton
import ru.tomas.ncadmin.ui.theme.GlassCard
import ru.tomas.ncadmin.ui.theme.GlassIconButton
import ru.tomas.ncadmin.ui.theme.GlassListRow
import ru.tomas.ncadmin.ui.theme.IconBadge
import ru.tomas.ncadmin.ui.theme.LargeHeader
import ru.tomas.ncadmin.ui.theme.OrbitMark
import ru.tomas.ncadmin.ui.theme.StatusPill
import ru.tomas.ncadmin.ui.theme.Tone

enum class Reach { CHECKING, ONLINE, OFFLINE }

data class ServersUiState(
    val accounts: List<Account> = emptyList(),
    val currentId: String? = null,
    val reach: Map<String, Reach> = emptyMap(),
    val versions: Map<String, String> = emptyMap(),
)

class ServersViewModel(private val container: AppContainer) : ViewModel() {
    val state = MutableStateFlow(ServersUiState())

    init {
        viewModelScope.launch {
            container.accounts.accounts.collect { list ->
                state.update { it.copy(accounts = list, currentId = container.accounts.currentId.value) }
            }
        }
        check()
    }

    /** Проверка связи со всеми серверами параллельно (capabilities, до 8 секунд на сервер). */
    fun check() {
        val list = container.accounts.accounts.value
        state.update { s -> s.copy(reach = list.associate { it.id to Reach.CHECKING }) }
        list.forEach { acc ->
            viewModelScope.launch {
                val info = withTimeoutOrNull(8_000) {
                    runCatching { container.probeSession(acc).server.serverInfo() }.getOrNull()
                }
                state.update { s ->
                    s.copy(
                        reach = s.reach + (acc.id to if (info != null) Reach.ONLINE else Reach.OFFLINE),
                        versions = if (info != null) s.versions + (acc.id to info.versionString) else s.versions,
                    )
                }
            }
        }
    }

    fun select(id: String) = container.accounts.setCurrent(id)

    /** Удаляет сервер из приложения; возвращает true, если серверов не осталось. */
    fun remove(id: String): Boolean {
        container.accounts.remove(id)
        return container.accounts.accounts.value.isEmpty()
    }
}

@Composable
fun ServersScreen(
    onOpen: () -> Unit,
    onAdd: () -> Unit,
    onEmpty: () -> Unit,
    onBack: (() -> Unit)? = null,
    vm: ServersViewModel = viewModel(factory = ncFactory { c, _ -> ServersViewModel(c) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val p = Glass.colors
    var toRemove by remember { mutableStateOf<Account?>(null) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 560.dp).fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    Modifier.statusBarsPadding().padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onBack != null) {
                        BackButton(onBack)
                        Spacer(Modifier.width(12.dp))
                    }
                    OrbitMark(Modifier.size(44.dp))
                    Spacer(Modifier.weight(1f))
                    GlassIconButton(Icons.Rounded.Refresh, L.s(R.string.servers_check), onClick = vm::check)
                }
            }
            item {
                LargeHeader(
                    title = L.s(R.string.servers_title),
                    eyebrow = "Orbit",
                    subtitle = L.s(R.string.servers_sub),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            items(state.accounts, key = { it.id }) { acc ->
                val current = acc.id == state.currentId
                val reach = state.reach[acc.id] ?: Reach.CHECKING
                val version = state.versions[acc.id] ?: acc.serverVersion
                GlassCard(
                    Modifier.fillMaxWidth(),
                    onClick = { vm.select(acc.id); onOpen() },
                    shape = RoundedCornerShape(24.dp),
                    tint = if (current) p.accentSoft else null,
                    borderColor = if (current) p.accent.copy(alpha = 0.45f) else null,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    GlassListRow(
                        acc.host,
                        subtitle = buildString {
                            append(acc.displayName.ifBlank { acc.loginName })
                            if (version.isNotBlank()) append(" · Nextcloud ").append(version)
                        },
                        leading = {
                            IconBadge(
                                Icons.Rounded.Cloud,
                                when (reach) {
                                    Reach.ONLINE -> Tone.Success
                                    Reach.OFFLINE -> Tone.Danger
                                    Reach.CHECKING -> Tone.Neutral
                                },
                            )
                        },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    when (reach) {
                                        Reach.CHECKING -> L.s(R.string.reach_checking)
                                        Reach.ONLINE -> if (current) L.s(R.string.reach_current) else L.s(R.string.reach_online)
                                        Reach.OFFLINE -> L.s(R.string.reach_offline)
                                    },
                                    when (reach) {
                                        Reach.ONLINE -> if (current) Tone.Accent else Tone.Success
                                        Reach.OFFLINE -> Tone.Danger
                                        Reach.CHECKING -> Tone.Neutral
                                    },
                                )
                                Spacer(Modifier.width(8.dp))
                                GlassIconButton(
                                    Icons.Rounded.DeleteOutline,
                                    L.s(R.string.servers_remove_cd, acc.host),
                                    onClick = { toRemove = acc },
                                    size = 36.dp,
                                    tint = p.text3,
                                )
                            }
                        },
                    )
                }
            }
            item {
                GlassButton(
                    L.s(R.string.servers_add),
                    onClick = onAdd,
                    icon = Icons.Rounded.Add,
                    kind = if (state.accounts.isEmpty()) ButtonKind.Primary else ButtonKind.Secondary,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
            item {
                Text(
                    L.s(R.string.servers_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.text3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 24.dp),
                )
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    toRemove?.let { acc ->
        ConfirmDialog(
            title = L.s(R.string.servers_remove_title),
            text = L.s(R.string.servers_remove_text, acc.host),
            confirmLabel = L.s(R.string.action_delete_short),
            destructive = true,
            onConfirm = { if (vm.remove(acc.id)) onEmpty() },
            onDismiss = { toRemove = null },
        )
    }
}
