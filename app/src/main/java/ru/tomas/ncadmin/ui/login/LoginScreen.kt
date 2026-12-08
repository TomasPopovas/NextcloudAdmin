package ru.tomas.ncadmin.ui.login

import ru.tomas.ncadmin.L
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.data.auth.Account
import ru.tomas.ncadmin.ui.common.BackButton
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
import ru.tomas.ncadmin.ui.theme.OrbitMark
import ru.tomas.ncadmin.ui.theme.Tone
import ru.tomas.ncadmin.ui.theme.glass

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onBack: (() -> Unit)? = null,
    vm: LoginViewModel = viewModel(factory = ncFactory { c, _ -> LoginViewModel(c) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val p = Glass.colors

    // Вернулись из браузера — сразу проверяем, завершён ли вход.
    LifecycleResumeEffect(vm) {
        vm.onResume()
        onPauseOrDispose { }
    }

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
            item {
                Row(Modifier.statusBarsPadding().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onBack != null) BackButton(onBack)
                }
            }
            item { FloatingLogo() }
            item {
                Column {
                    Text(if (onBack != null) L.s(R.string.login_title_new) else L.s(R.string.login_title_first), style = MaterialTheme.typography.displaySmall, color = p.text)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        L.s(R.string.login_intro),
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
            if (onBack == null && editable) {
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        GlassButton(
                            L.s(R.string.login_demo),
                            onClick = vm::startDemo,
                            modifier = Modifier.fillMaxWidth(),
                            kind = ButtonKind.Ghost,
                        )
                        Text(L.s(R.string.login_demo_hint), style = MaterialTheme.typography.labelSmall, color = p.text3)
                    }
                }
            }
            item {
                Text(
                    L.s(R.string.login_footer),
                    style = MaterialTheme.typography.labelSmall,
                    color = p.text3,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 24.dp),
                )
            }
        }
    }

}

@Composable
private fun FloatingLogo() {
    val t = rememberInfiniteTransition(label = "logo")
    val y = t.animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "y")
    val orbit = t.animateFloat(0f, (2 * Math.PI).toFloat(), infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "orbit")
    Box(
        Modifier
            .size(84.dp)
            .graphicsLayer { translationY = -8f * y.value }
            .glass(RoundedCornerShape(28.dp), GlassLevel.STRONG),
        contentAlignment = Alignment.Center,
    ) {
        OrbitMark(Modifier.size(70.dp), satellite = orbit.value)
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
                    if (phase is LoginPhase.Verifying) L.s(R.string.login_verifying) else stringResource(R.string.login_waiting),
                    style = MaterialTheme.typography.titleSmall,
                    color = p.text,
                )
                Text(L.s(R.string.login_checks), style = MaterialTheme.typography.bodySmall, color = p.text3)
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (phase is LoginPhase.WaitingBrowser) {
                GlassButton(L.s(R.string.login_open_browser), onClick = { onReopen(phase.loginUrl) }, modifier = Modifier.weight(1f), kind = ButtonKind.Secondary)
            }
            GlassButton(stringResource(R.string.login_cancel), onClick = onCancel, modifier = Modifier.weight(1f), kind = ButtonKind.Ghost)
        }
    }
}
