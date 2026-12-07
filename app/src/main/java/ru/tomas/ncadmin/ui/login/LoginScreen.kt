package ru.tomas.ncadmin.ui.login

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.data.auth.Account
import ru.tomas.ncadmin.ui.common.ConfirmDialog
import ru.tomas.ncadmin.ui.common.ncFactory
import ru.tomas.ncadmin.ui.theme.ButtonKind
import ru.tomas.ncadmin.ui.theme.Glass
import ru.tomas.ncadmin.ui.theme.GlassButton
import ru.tomas.ncadmin.ui.theme.GlassCard
import ru.tomas.ncadmin.ui.theme.GlassDivider
import ru.tomas.ncadmin.ui.theme.GlassIconButton
import ru.tomas.ncadmin.ui.theme.GlassLevel
import ru.tomas.ncadmin.ui.theme.GlassListRow
import ru.tomas.ncadmin.ui.theme.GlassSection
import ru.tomas.ncadmin.ui.theme.GlassTextField
import ru.tomas.ncadmin.ui.theme.IconBadge
import ru.tomas.ncadmin.ui.theme.Tone
import ru.tomas.ncadmin.ui.theme.glass

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    vm: LoginViewModel = viewModel(factory = ncFactory { c, _ -> LoginViewModel(c) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val p = Glass.colors
    var accountToRemove by remember { mutableStateOf<Account?>(null) }

    LaunchedEffect(Unit) {
        vm.events.collect { ev ->
            when (ev) {
                is LoginEvent.OpenUrl -> CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, Uri.parse(ev.url))
                LoginEvent.LoggedIn -> onLoggedIn()
            }
        }
    }

    val editable = state.phase is LoginPhase.Idle || state.phase is LoginPhase.Error
    val error = (state.phase as? LoginPhase.Error)?.message

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            Modifier.widthIn(max = 520.dp).fillMaxSize().imePadding(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item { Spacer(Modifier.statusBarsPadding().height(40.dp)) }
            item { FloatingLogo() }
            item {
                Column {
                    Text("Подключение\nк серверу", style = MaterialTheme.typography.displaySmall, color = p.text)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Вход через браузер по Login Flow v2. Пароль администратора приложение не видит и не хранит.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.text2,
                    )
                }
            }
            item {
                GlassTextField(
                    value = state.serverUrl,
                    onValueChange = vm::onServerUrlChange,
                    label = stringResource(R.string.login_server_label),
                    placeholder = stringResource(R.string.login_server_hint),
                    enabled = editable,
                    isError = error != null,
                    supporting = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (state.serverUrl.isNotBlank()) vm.startLogin() }),
                )
            }
            item {
                AnimatedContent(
                    targetState = editable,
                    transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
                    label = "login",
                ) { idle ->
                    if (idle) {
                        GlassButton(
                            stringResource(R.string.login_button),
                            onClick = vm::startLogin,
                            enabled = state.serverUrl.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        WaitingCard(
                            phase = state.phase,
                            onReopen = { url -> CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(url)) },
                            onCancel = vm::cancelLogin,
                        )
                    }
                }
            }
            if (state.accounts.isNotEmpty()) {
                item {
                    GlassSection(stringResource(R.string.login_accounts_title)) {
                        state.accounts.forEachIndexed { i, acc ->
                            if (i > 0) GlassDivider(inset = 68.dp)
                            GlassListRow(
                                acc.host,
                                subtitle = buildString {
                                    append(acc.loginName)
                                    if (acc.serverVersion.isNotBlank()) append(" · Nextcloud ").append(acc.serverVersion)
                                },
                                leading = { IconBadge(Icons.Rounded.Cloud, Tone.Accent) },
                                trailing = {
                                    GlassIconButton(
                                        Icons.Rounded.DeleteOutline,
                                        stringResource(R.string.login_remove_account),
                                        onClick = { accountToRemove = acc },
                                        size = 38.dp,
                                        tint = p.text3,
                                    )
                                },
                                onClick = { vm.selectAccount(acc.id) },
                            )
                        }
                    }
                }
            }
            item {
                Text(
                    "Поддерживается Nextcloud 33 и новее · только HTTPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.text3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 24.dp),
                )
            }
        }
    }

    accountToRemove?.let { acc ->
        ConfirmDialog(
            title = stringResource(R.string.login_remove_account),
            text = stringResource(R.string.login_remove_confirm, acc.host),
            confirmLabel = stringResource(R.string.action_delete),
            destructive = true,
            onConfirm = { vm.removeAccount(acc.id) },
            onDismiss = { accountToRemove = null },
        )
    }
}

@Composable
private fun FloatingLogo() {
    val p = Glass.colors
    val t = rememberInfiniteTransition(label = "logo")
    val y = t.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
    Box(
        Modifier
            .size(76.dp)
            .graphicsLayer {
                translationY = -10f * y.value
                rotationZ = -4f * y.value
            }
            .glass(RoundedCornerShape(26.dp), GlassLevel.STRONG),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Hub, contentDescription = null, tint = p.accent, modifier = Modifier.size(38.dp))
    }
}

@Composable
private fun WaitingCard(phase: LoginPhase, onReopen: (String) -> Unit, onCancel: () -> Unit) {
    val p = Glass.colors
    GlassCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(Modifier.size(26.dp), color = p.accent, strokeWidth = 2.5.dp, trackColor = p.track)
            Spacer(Modifier.padding(start = 14.dp))
            Column {
                Text(
                    if (phase is LoginPhase.Verifying) "Проверяю доступ…" else stringResource(R.string.login_waiting),
                    style = MaterialTheme.typography.titleSmall,
                    color = p.text,
                )
                Text("Версия сервера, группа admin, ncadmin_api", style = MaterialTheme.typography.bodySmall, color = p.text3)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (phase is LoginPhase.WaitingBrowser) {
                GlassButton("Открыть браузер", onClick = { onReopen(phase.loginUrl) }, modifier = Modifier.weight(1f), kind = ButtonKind.Secondary)
            }
            GlassButton(stringResource(R.string.login_cancel), onClick = onCancel, modifier = Modifier.weight(1f), kind = ButtonKind.Ghost)
        }
    }
}
