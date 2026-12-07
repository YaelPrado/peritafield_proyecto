package com.personal.peritafield.features.contact.presentation.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.contact.domain.ContactInfo
import com.personal.peritafield.features.contact.domain.usescases.CONTACT_MESSAGE_MAX
import com.personal.peritafield.features.contact.domain.usescases.CONTACT_NAME_MAX
import com.personal.peritafield.features.contact.domain.usescases.CONTACT_SUBJECT_MAX
import com.personal.peritafield.features.contact.presentation.viewmodels.ContactViewModel
import com.personal.peritafield.ui.components.BannerKind
import com.personal.peritafield.ui.components.ConnectionBanner
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton
import kotlinx.coroutines.launch

private const val NO_APP_MESSAGE = "No hay una app para esto. Copia el dato."

/** C-04 · Contacto. Funciona con y sin sesión. */
@Composable
fun ContactScreen(
    onBack: () -> Unit,
    viewModel: ContactViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun toast(message: String) { scope.launch { snackbar.showSnackbar(message) } }
    fun open(intent: Intent) { if (!context.launchSafely(intent)) toast(NO_APP_MESSAGE) }
    fun copy(label: String, value: String) { context.copyText(label, value); toast("Copiado: $label") }

    Scaffold(
        topBar = { PFTopBar(title = "Contacto", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ---- datos del equipo ----
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    InfoRow(Icons.Filled.Group, "Equipo de desarrollo", ContactInfo.TEAM, null)
                    InfoRow(Icons.Filled.Email, "Correo", ContactInfo.EMAIL) { copy("correo", ContactInfo.EMAIL) }
                    SecondaryButton(
                        text = "Enviar correo",
                        onClick = { open(Intent(Intent.ACTION_SENDTO, Uri.parse(ContactInfo.EMAIL_URI))) },
                        icon = Icons.Filled.Email,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    InfoRow(Icons.Filled.Phone, "Teléfono", ContactInfo.PHONE) { copy("teléfono", ContactInfo.PHONE) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SecondaryButton(
                            text = "Llamar",
                            onClick = { open(Intent(Intent.ACTION_DIAL, Uri.parse(ContactInfo.PHONE_URI))) },
                            icon = Icons.Filled.Call,
                            modifier = Modifier.weight(1f),
                        )
                        SecondaryButton(
                            text = "WhatsApp",
                            onClick = { open(Intent(Intent.ACTION_VIEW, Uri.parse(whatsAppUrl(ContactInfo.PHONE)))) },
                            icon = Icons.Filled.Send,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // ---- formulario ----
            Text("Escríbenos", style = MaterialTheme.typography.titleLarge)

            if (state.sent) {
                ConnectionBanner(
                    message = "Mensaje enviado. Gracias por escribirnos.",
                    kind = BannerKind.Success,
                )
            }
            state.error?.let { error ->
                ConnectionBanner(
                    message = error,
                    kind = BannerKind.Error,
                    actionLabel = "Reintentar",
                    onAction = viewModel::send,
                )
            }

            // Sin sesión se pide nombre y correo; con sesión la API los toma de la cuenta.
            if (state.signedIn == false) {
                PFTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChange,
                    label = "Tu nombre",
                    error = state.fieldErrors["name"],
                    enabled = !state.isSending,
                    supportingText = "${state.name.length}/$CONTACT_NAME_MAX",
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                )
                PFTextField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Tu correo",
                    error = state.fieldErrors["email"],
                    enabled = !state.isSending,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
            }
            PFTextField(
                value = state.subject,
                onValueChange = viewModel::onSubjectChange,
                label = "Asunto (opcional)",
                error = state.fieldErrors["subject"],
                enabled = !state.isSending,
                supportingText = "${state.subject.length}/$CONTACT_SUBJECT_MAX",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            PFTextField(
                value = state.message,
                onValueChange = viewModel::onMessageChange,
                label = "Mensaje",
                error = state.fieldErrors["message"],
                enabled = !state.isSending,
                singleLine = false,
                minLines = 4,
                maxLines = 8,
                supportingText = "${state.message.length}/$CONTACT_MESSAGE_MAX",
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            PrimaryButton(
                text = if (state.isSending) "Enviando…" else "Enviar mensaje",
                onClick = viewModel::send,
                loading = state.isSending,
                icon = Icons.Filled.Send,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, onCopy: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyLarge)
        }
        if (onCopy != null) {
            IconButton(onClick = onCopy) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar $label")
            }
        }
    }
}

// ---- intents ----

/** Abre el intent; devuelve false si no hay una app que lo atienda. */
private fun Context.launchSafely(intent: Intent): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
}

private fun Context.copyText(label: String, value: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
}

/** wa.me solo acepta dígitos (sin "+" ni espacios). */
private fun whatsAppUrl(phone: String): String = "https://wa.me/" + phone.filter { it.isDigit() }
