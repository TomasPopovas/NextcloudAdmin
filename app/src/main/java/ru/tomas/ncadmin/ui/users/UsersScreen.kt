package ru.tomas.ncadmin.ui.users

import ru.tomas.ncadmin.L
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.data.api.NcUser
import ru.tomas.ncadmin.ui.common.ncFactory
import ru.tomas.ncadmin.ui.theme.Avatar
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
import ru.tomas.ncadmin.ui.theme.GlassSegmented
import ru.tomas.ncadmin.ui.theme.GlassSkeletonList
import ru.tomas.ncadmin.ui.theme.LargeHeader
import ru.tomas.ncadmin.ui.theme.LocalBottomReserve
import ru.tomas.ncadmin.ui.theme.StatusPill
import ru.tomas.ncadmin.ui.theme.Tone

@Composable
fun UsersScreen(
    onOpenUser: (String) -> Unit,
    onCreateUser: () -> Unit,
    selectedId: String? = null,
    vm: UsersViewModel = viewModel(factory = ncFactory { c, _ -> UsersViewModel(c) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val p = Glass.colors
    val reserve = LocalBottomReserve.current
    val filters = listOf(UserFilter.ALL, UserFilter.ENABLED, UserFilter.DISABLED)

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                LargeHeader(
                    title = stringResource(R.string.users_title),
                    subtitle = if (state.users.isNotEmpty()) L.s(R.string.users_loaded, state.users.size) else null,
                    modifier = Modifier.statusBarsPadding().padding(top = 8.dp, bottom = 6.dp),
                ) {
                    GlassIconButton(Icons.Rounded.Refresh, stringResource(R.string.action_refresh), onClick = vm::reload)
                }
            }
            item {
                GlassSearchField(state.query, vm::onQueryChange, stringResource(R.string.users_search_hint))
            }
            item {
                GlassSegmented(
                    options = listOf(
                        stringResource(R.string.users_filter_all),
                        stringResource(R.string.users_filter_enabled),
                        stringResource(R.string.users_filter_disabled),
                    ),
                    selected = filters.indexOf(state.filter).coerceAtLeast(0),
                    onSelect = { vm.onFilterChange(filters[it]) },
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            when {
                state.loading -> item { GlassSkeletonList(Modifier.padding(horizontal = 0.dp)) }
                state.error != null && state.users.isEmpty() -> item { GlassError(state.error!!, onRetry = vm::reload) }
                state.visible.isEmpty() -> item {
                    GlassEmpty(L.s(R.string.users_empty), Modifier.padding(top = 24.dp), icon = Icons.Rounded.SearchOff)
                }
                else -> {
                    items(state.visible, key = { it.id }) { user ->
                        UserCard(user, selected = user.id == selectedId, onClick = { onOpenUser(user.id) })
                    }
                    if (!state.endReached) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                                if (state.loadingMore) {
                                    CircularProgressIndicator(Modifier.size(26.dp), color = p.accent, strokeWidth = 2.5.dp)
                                } else {
                                    GlassButton(stringResource(R.string.users_load_more), onClick = vm::loadMore, kind = ButtonKind.Secondary)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(reserve + 72.dp)) }
        }
        GlassFab(
            Icons.Rounded.PersonAdd,
            stringResource(R.string.users_new),
            onClick = onCreateUser,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = reserve + 8.dp),
        )
    }
}

@Composable
private fun UserCard(user: NcUser, selected: Boolean, onClick: () -> Unit) {
    val p = Glass.colors
    val pct = user.quota.relative?.takeIf { !user.quota.isUnlimited }?.toInt()
    GlassCard(
        Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        tint = if (selected) p.accentSoft else null,
        borderColor = if (selected) p.accent.copy(alpha = 0.45f) else null,
        contentPadding = PaddingValues(0.dp),
    ) {
        GlassListRow(
            user.displayNameOrId,
            subtitle = buildString {
                append(user.id)
                user.email?.let { append(" · ").append(it) }
            },
            subtitleMaxLines = 1,
            leading = { Avatar(user.displayNameOrId, user.id, dimmed = !user.enabled) },
            trailing = {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    when {
                        !user.enabled -> StatusPill(stringResource(R.string.users_disabled_badge), Tone.Neutral)
                        pct != null && pct >= 95 -> StatusPill(L.s(R.string.quota_pct, pct), Tone.Danger)
                        "admin" in user.groups -> StatusPill(L.s(R.string.badge_admin), Tone.Accent)
                    }
                }
            },
        )
    }
}
