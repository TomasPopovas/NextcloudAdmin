package ru.tomas.ncadmin.ui.common

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.tomas.ncadmin.R
import ru.tomas.ncadmin.ui.theme.ButtonKind
import ru.tomas.ncadmin.ui.theme.Glass
import ru.tomas.ncadmin.ui.theme.GlassButton
import ru.tomas.ncadmin.ui.theme.GlassEmpty
import ru.tomas.ncadmin.ui.theme.GlassError
import ru.tomas.ncadmin.ui.theme.GlassIconButton
import ru.tomas.ncadmin.ui.theme.GlassSkeletonList

@Composable
fun BackButton(onClick: () -> Unit) {
    GlassIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back), onClick)
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(top = 8.dp)) { GlassSkeletonList() }
}

@Composable
fun ErrorBox(message: String, onRetry: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { GlassError(message, onRetry) }
}

@Composable
fun EmptyBox(text: String = stringResource(R.string.label_empty), modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { GlassEmpty(text) }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String = stringResource(R.string.label_yes),
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium, color = Glass.colors.text2) },
        confirmButton = {
            GlassButton(
                confirmLabel,
                onClick = { onDismiss(); onConfirm() },
                kind = if (destructive) ButtonKind.Danger else ButtonKind.Primary,
            )
        },
        dismissButton = {
            GlassButton(stringResource(R.string.action_cancel), onClick = onDismiss, kind = ButtonKind.Ghost)
        },
    )
}
