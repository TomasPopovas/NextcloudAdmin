package ru.tomas.ncadmin.ui.settings

import ru.tomas.ncadmin.L
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import ru.tomas.ncadmin.ui.theme.GlassSnackbarHost
import androidx.compose.material3.SnackbarHostState
import ru.tomas.ncadmin.ui.theme.GlassSwitch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import ru.tomas.ncadmin.ui.theme.GlassTopBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.data.AppContainer
import ru.tomas.ncadmin.data.repo.SystemValue
import ru.tomas.ncadmin.ui.common.BackButton
import ru.tomas.ncadmin.ui.common.ErrorBox
import ru.tomas.ncadmin.ui.common.LoadingBox
import ru.tomas.ncadmin.ui.common.ncFactory
import ru.tomas.ncadmin.ui.common.userMessage

/** Группировка ключей config.php для экрана. */
private val SYSTEM_GROUPS: List<Pair<String, (String) -> Boolean>> = listOf(
    L.s(R.string.sys_group_mail) to { k -> k.startsWith("mail_") },
    L.s(R.string.sys_group_security) to { k ->
        k.startsWith("auth.") || k.startsWith("ratelimit.") || k in setOf("session_lifetime", "remember_login_cookie_lifetime", "token_auth_enforced")
    },
    L.s(R.string.sys_group_files) to { k -> k.contains("retention") || k.startsWith("preview") || k == "enable_previews" || k == "filelocking.enabled" || k.contains("directory") },
    L.s(R.string.sys_group_general) to { _: String -> true },
)

private val KEY_TITLES = mapOf(
    "mail_smtpmode" to L.s(R.string.sys_mail_smtpmode),
    "mail_sendmailmode" to L.s(R.string.sys_mail_sendmailmode),
    "mail_smtphost" to L.s(R.string.sys_mail_smtphost),
    "mail_smtpport" to L.s(R.string.sys_mail_smtpport),
    "mail_smtpsecure" to L.s(R.string.sys_mail_secure),
    "mail_smtpauth" to L.s(R.string.sys_mail_auth),
    "mail_smtpname" to L.s(R.string.sys_mail_smtpname),
    "mail_smtppassword" to L.s(R.string.sys_mail_smtppassword),
    "mail_from_address" to L.s(R.string.sys_mail_from),
    "mail_domain" to L.s(R.string.sys_mail_domain),
    "mail_smtpdebug" to L.s(R.string.sys_mail_debug),
    "mail_smtptimeout" to L.s(R.string.sys_mail_timeout),
    "maintenance" to L.s(R.string.sys_maintenance),
    "maintenance_window_start" to L.s(R.string.sys_maint_window),
    "loglevel" to L.s(R.string.sys_loglevel),
    "log_rotate_size" to L.s(R.string.sys_log_rotate),
    "trusted_domains" to L.s(R.string.sys_trusted_domains),
    "overwrite.cli.url" to L.s(R.string.sys_overwrite_cli_url),
    "default_language" to L.s(R.string.sys_default_language),
    "default_locale" to L.s(R.string.sys_default_locale),
    "default_phone_region" to L.s(R.string.sys_phone_region),
    "defaultapp" to L.s(R.string.sys_defaultapp),
    "skeletondirectory" to L.s(R.string.sys_skeletondir),
    "templatedirectory" to L.s(R.string.sys_templatedir),
    "knowledgebaseenabled" to L.s(R.string.sys_knowledgebase),
    "allow_user_to_change_display_name" to L.s(R.string.sys_change_displayname),
    "lost_password_link" to L.s(R.string.sys_lost_password),
    "has_internet_connection" to L.s(R.string.sys_internet),
    "updatechecker" to L.s(R.string.sys_updatechecker),
    "updater.release.channel" to L.s(R.string.sys_update_channel),
    "upgrade.disable-web" to L.s(R.string.sys_disable_web_upgrade),
    "auth.bruteforce.protection.enabled" to L.s(R.string.sys_bruteforce),
    "ratelimit.protection.enabled" to L.s(R.string.sys_ratelimit),
    "session_lifetime" to L.s(R.string.sys_session_lifetime),
    "remember_login_cookie_lifetime" to L.s(R.string.sys_remember_login),
    "token_auth_enforced" to L.s(R.string.sys_token_auth),
    "auth.webauthn.enabled" to L.s(R.string.sys_webauthn),
    "trashbin_retention_obligation" to L.s(R.string.sys_trash_retention),
    "versions_retention_obligation" to L.s(R.string.sys_versions_retention),
    "filelocking.enabled" to L.s(R.string.sys_filelocking),
    "enable_previews" to L.s(R.string.sys_previews),
    "preview_max_x" to L.s(R.string.sys_preview_x),
    "preview_max_y" to L.s(R.string.sys_preview_y),
)

data class SystemUiState(
    val values: List<SystemValue> = emptyList(),
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: String? = null,
    val companionMissing: Boolean = false,
)

class SystemConfigViewModel(private val container: AppContainer) : ViewModel() {
    val state = MutableStateFlow(SystemUiState())
    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()
    private val companion get() = container.requireSession().companion

    init { load() }

    fun load() {
        viewModelScope.launch {
            state.update { it.copy(loading = true, error = null) }
            try {
                val st = companion.status()
                if (!st.installed) {
                    state.update { it.copy(loading = false, companionMissing = true) }
                    return@launch
                }
                val values = companion.systemConfig()
                state.update { it.copy(loading = false, values = values, companionMissing = false) }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                state.update { it.copy(loading = false, error = e.userMessage()) }
            }
        }
    }

    private fun act(message: String?, block: suspend () -> Unit) {
        viewModelScope.launch {
            state.update { it.copy(busy = true) }
            try {
                block()
                message?.let { _messages.send(it) }
                state.update { it.copy(values = companion.systemConfig()) }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _messages.send(e.userMessage())
            } finally {
                state.update { it.copy(busy = false) }
            }
        }
    }

    fun set(key: String, value: String) = act(L.s(R.string.saved_item, key)) { companion.setSystem(key, value) }
    fun reset(key: String) = act(L.s(R.string.reset_item, key)) { companion.deleteSystem(key) }
    fun testMail() = act(null) {
        val to = companion.testMail()
        _messages.send(L.s(R.string.test_mail_sent, to))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemConfigScreen(
    onBack: () -> Unit,
    vm: SystemConfigViewModel = viewModel(factory = ncFactory { c, _ -> SystemConfigViewModel(c) }),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<SystemValue?>(null) }

    LaunchedEffect(Unit) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        snackbarHost = { GlassSnackbarHost(snackbar) },
        topBar = {
            GlassTopBar(
                title = { Text("config.php") },
                navigationIcon = { BackButton(onBack) },
                actions = {
                    IconButton(onClick = vm::testMail, enabled = !state.busy && !state.companionMissing) {
                        Icon(Icons.Default.Email, L.s(R.string.sys_test_mail))
                    }
                    IconButton(onClick = vm::load) { Icon(Icons.Default.Refresh, stringResource(R.string.action_refresh)) }
                },
            )
        },
    ) { padding ->
        when {
            state.loading -> LoadingBox(Modifier.padding(padding))
            state.companionMissing -> ErrorBox(
                L.s(R.string.sys_companion_missing),
                onRetry = vm::load, modifier = Modifier.padding(padding),
            )
            state.error != null -> ErrorBox(state.error!!, onRetry = vm::load, modifier = Modifier.padding(padding))
            else -> Column(Modifier.padding(padding)) {
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                val remaining = state.values.toMutableList()
                val grouped = SYSTEM_GROUPS.map { (title, pred) ->
                    val part = remaining.filter { pred(it.key) }
                    remaining.removeAll(part)
                    title to part
                }.filter { it.second.isNotEmpty() }
                LazyColumn {
                    grouped.forEach { (title, items) ->
                        item(key = "h:$title") {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp))
                        }
                        items(items, key = { it.key }) { sv ->
                            SystemRow(sv, enabled = !state.busy && !sv.readOnly,
                                onToggle = { vm.set(sv.key, it.toString()) }, onEdit = { editing = sv })
                            HorizontalDivider()
                        }
                    }
                    item { Spacer(Modifier.height(32.dp)) }
                }
            }
        }
    }

    editing?.let { sv ->
        var text by remember(sv.key) { mutableStateOf(displayValue(sv, forEdit = true)) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(KEY_TITLES[sv.key] ?: sv.key) },
            text = {
                Column {
                    OutlinedTextField(
                        value = text, onValueChange = { text = it }, label = { Text(sv.key) },
                        singleLine = sv.type != "array", minLines = if (sv.type == "array") 3 else 1,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        when (sv.type) {
                            "array" -> L.s(R.string.sys_hint_array)
                            "int" -> L.s(R.string.sys_hint_int)
                            "secret" -> L.s(R.string.sys_hint_secret)
                            else -> L.s(R.string.sys_hint_string)
                        },
                        style = MaterialTheme.typography.labelSmall,
                    )
                    if (!sv.isSet) Text(L.s(R.string.sys_key_unset), style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.set(sv.key, text.trim()); editing = null },
                    enabled = sv.type != "int" || text.trim().toLongOrNull() != null) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                Row {
                    if (sv.isSet) TextButton(onClick = { vm.reset(sv.key); editing = null }) { Text(L.s(R.string.sys_delete_key)) }
                    TextButton(onClick = { editing = null }) { Text(stringResource(R.string.action_cancel)) }
                }
            },
        )
    }
}

private fun displayValue(sv: SystemValue, forEdit: Boolean = false): String = when (val v = sv.value) {
    null, JsonNull -> if (forEdit) (if (sv.type == "array") "[]" else "") else "—"
    is JsonPrimitive -> if (sv.type == "secret" && forEdit) "" else (v.contentOrNull ?: v.toString())
    is JsonArray -> if (forEdit) v.toString() else v.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.joinToString(", ").ifBlank { "[]" }
    else -> v.toString()
}

@Composable
private fun SystemRow(sv: SystemValue, enabled: Boolean, onToggle: (Boolean) -> Unit, onEdit: () -> Unit) {
    val isBool = sv.type == "bool"
    ListItem(
        headlineContent = { Text(KEY_TITLES[sv.key] ?: sv.key) },
        supportingContent = {
            Column {
                if (!isBool) Text(displayValue(sv) + if (!sv.isSet) L.s(R.string.sys_default_suffix) else "", maxLines = 3)
                Text(sv.key, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                if (sv.readOnly) Text(
                    L.s(R.string.sys_server_only),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error,
                )
            }
        },
        trailingContent = {
            if (isBool) {
                val checked = (sv.value as? JsonPrimitive)?.contentOrNull?.let { it == "true" || it == "1" } ?: false
                GlassSwitch(checked = checked, onCheckedChange = onToggle, enabled = enabled)
            }
        },
        modifier = if (isBool || !enabled) Modifier else Modifier.clickable(onClick = onEdit),
    )
}
