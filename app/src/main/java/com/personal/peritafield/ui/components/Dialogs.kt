package com.personal.peritafield.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Diálogo de confirmación. Variantes:
 * - normal;
 * - irreversible ([irreversible] = true: el botón de confirmar va en rojo y se muestra una advertencia);
 * - bloqueado con motivo ([blockedReason] != null: el botón queda deshabilitado y se explica por qué).
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissLabel: String = "Cancelar",
    irreversible: Boolean = false,
    blockedReason: String? = null,
    loading: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        icon = if (irreversible) ({ Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) }) else null,
        title = { Text(title) },
        text = {
            Column {
                SelectionContainer { Text(message) }
                if (blockedReason != null) {
                    Spacer(Modifier.height(12.dp))
                    Text(blockedReason, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = blockedReason == null && !loading) {
                Text(
                    text = if (loading) "Procesando…" else confirmLabel,
                    color = if (irreversible && blockedReason == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !loading) { Text(dismissLabel) } },
    )
}
