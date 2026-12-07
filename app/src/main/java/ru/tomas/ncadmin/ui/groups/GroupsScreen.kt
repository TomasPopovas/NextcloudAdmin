package ru.tomas.ncadmin.ui.groups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.data.api.NcGroup
import ru.tomas.ncadmin.ui.common.ncFactory
import ru.tomas.ncadmin.ui.theme.ButtonKind
import ru.tomas.ncadmin.ui.theme.Glass
import ru.tomas.ncadmin.ui.theme.GlassButton
import ru.tomas.ncadmin.ui.theme.GlassCard
import ru.tomas.ncadmin.ui.theme.GlassEmpty
import ru.tomas.ncadmin.ui.theme.GlassError
import ru.tomas.ncadmin.ui.theme.GlassFab
import ru.tomas.ncadmin.ui.theme.GlassIconButton
import ru.tomas.ncadmin.ui.theme.GlassListRow
import ru.tomas.ncadmin.ui.theme.GlassSearchField
import ru.tomas.ncadmin.ui.theme.GlassSkeletonList
import ru.tomas.ncadmin.ui.theme.GlassSnackbarHost
import ru.tomas.ncadmin.ui.theme.GlassTextField
import ru.tomas.ncadmin.ui.theme.IconBadge
import ru.tomas.ncadmin.ui.theme.LargeHeader
import ru.tomas.ncadmin.ui.theme.LocalBottomReserve
import ru.tomas.ncadmin.ui.theme.StatusPill
import ru.tomas.ncadmin.ui.theme.Tone

@Composable
fun GroupsScreen(
    onOpenGroup: (String) -> Unit,
    selectedId: String? = null,
    vm: GroupsViewModel = viewModel(factory = ncFactory { c, _ -> GroupsViewModel(c) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val reserve = LocalBottomReserve.current
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                LargeHeader(
                    title = stringResource(R.string.groups_title),
                    subtitle = if (state.groups.isNotEmpty()) "Всего: ${state.groups.size}" else null,
                    modifier = Modifier.statusBarsPadding().padding(top = 8.dp, bottom = 6.dp),
                ) {
                    GlassIconButton(Icons.Rounded.Refresh, stringResource(R.string.action_refresh), onClick = vm::reload)
                }
            }
            item {
                GlassSearchField(state.query, vm::onQueryChange, stringResource(R.string.action_search), Modifier.padding(bottom = 4.dp))
            }
            when {
                state.loading -> item { GlassSkeletonList() }
                state.error != null -> item { GlassError(state.error!!, onRetry = vm::reload) }
                state.visible.isEmpty() -> item {
                    GlassEmpty("Групп не нашлось", Modifier.padding(top = 24.dp), icon = Icons.Rounded.SearchOff)
                }
                else -> items(state.visible, key = { it.id }) { g ->
                    GroupCard(g, selected = g.id == selectedId, onClick = { onOpenGroup(g.id) })
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(reserve + 72.dp)) }
        }
        GlassFab(
            Icons.Rounded.GroupAdd,
            stringResource(R.string.groups_new),
            onClick = { showCreate = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = reserve + 8.dp),
        )
        GlassSnackbarHost(snackbar, Modifier.align(Alignment.TopCenter).statusBarsPadding())
    }

    if (showCreate) {
        CreateGroupDialog(
            onCreate = { id, name -> vm.create(id, name); showCreate = false },
            onDismiss = { showCreate = false },
        )
    }
}

@Composable
private fun GroupCard(g: NcGroup, selected: Boolean, onClick: () -> Unit) {
    val p = Glass.colors
    GlassCard(
        Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        tint = if (selected) p.accentSoft else null,
        borderColor = if (selected) p.accent.copy(alpha = 0.45f) else null,
        contentPadding = PaddingValues(0.dp),
    ) {
        GlassListRow(
            g.displayName,
            subtitle = buildString {
                if (g.displayName != g.id) append(g.id).append(" · ")
                append(stringResource(R.string.group_members, g.userCount))
            },
            leading = { IconBadge(if (g.isProtected) Icons.Rounded.Shield else Icons.Rounded.Groups, if (g.isProtected) Tone.Warning else Tone.Accent) },
            trailing = {
                Column(horizontalAlignment = Alignment.End) {
                    if (g.isProtected) StatusPill("защищена", Tone.Warning)
                    else if (g.disabledCount > 0) StatusPill("заблок.: ${g.disabledCount}", Tone.Neutral)
                    else Text(g.userCount.toString(), style = MaterialTheme.typography.titleSmall, color = p.text2)
                }
            },
        )
    }
}

@Composable
private fun CreateGroupDialog(onCreate: (String, String?) -> Unit, onDismiss: () -> Unit) {
    var id by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.groups_new), style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassTextField(id, { id = it }, stringResource(R.string.group_id))
                GlassTextField(name, { name = it }, stringResource(R.string.group_display_name))
            }
        },
        confirmButton = {
            GlassButton(stringResource(R.string.action_create), onClick = { onCreate(id, name.ifBlank { null }) }, enabled = id.isNotBlank())
        },
        dismissButton = { GlassButton(stringResource(R.string.action_cancel), onClick = onDismiss, kind = ButtonKind.Ghost) },
    )
}
