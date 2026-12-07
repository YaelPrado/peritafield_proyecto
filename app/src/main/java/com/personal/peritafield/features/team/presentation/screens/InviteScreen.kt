package com.personal.peritafield.features.team.presentation.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.InvitationOptions
import com.personal.peritafield.features.team.presentation.viewmodels.InviteViewModel
import com.personal.peritafield.ui.components.BannerKind
import com.personal.peritafield.ui.components.ConnectionBanner
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.RoleChip
import com.personal.peritafield.ui.components.SecondaryButton
import com.personal.peritafield.ui.components.label
import kotlinx.coroutines.launch

private val InvitableRoles = listOf(UserRole.EXPERT, UserRole.ANALYST)

/** S-07 · Invitar al equipo: genera un código con rol, vigencia y usos. */
@Composable
fun InviteScreen(
    onBack: () -> Unit,
    viewModel: InviteViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = { PFTopBar(title = "Invitar al equipo", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val created = state.created
            if (created != null) {
                CreatedCode(
                    invitation = created,
                    validDays = state.validDays,
                    onCopy = {
                        context.copyText("Código de invitación", created.code)
                        scope.launch { snackbar.showSnackbar("Código copiado") }
                    },
                    onShare = { context.shareCode(created.code) },
                    onAnother = viewModel::another,
                    onDone = onBack,
                )
            } else {
                Text("Elige a quién vas a invitar", style = MaterialTheme.typography.titleLarge)

                Text("Rol", style = MaterialTheme.typography.titleMedium)
                ChipRow {
                    InvitableRoles.forEach { role ->
                        SelectableChip(role.label(), state.role == role, !state.isCreating) { viewModel.selectRole(role) }
                    }
                }

                Text("Vigencia", style = MaterialTheme.typography.titleMedium)
                ChipRow {
                    InvitationOptions.validDays.forEach { days ->
                        SelectableChip(daysLabel(days), state.validDays == days, !state.isCreating) { viewModel.selectValidDays(days) }
                    }
                }

                Text("Usos máximos", style = MaterialTheme.typography.titleMedium)
                ChipRow {
                    InvitationOptions.maxUses.forEach { uses ->
                        SelectableChip(usesLabel(uses), state.maxUses == uses, !state.isCreating) { viewModel.selectMaxUses(uses) }
                    }
                }

                state.error?.let { error ->
                    ConnectionBanner(
                        message = error,
                        kind = BannerKind.Error,
                        actionLabel = "Reintentar",
                        onAction = viewModel::generate,
                    )
                }

                PrimaryButton(
                    text = if (state.isCreating) "Generando…" else "Generar código",
                    onClick = viewModel::generate,
                    loading = state.isCreating,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), content = content)
}

@Composable
private fun RowScope.SelectableChip(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    FilterChip(
        modifier = Modifier.weight(1f),
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        leadingIcon = if (selected) ({ Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }) else null,
    )
}

@Composable
private fun CreatedCode(
    invitation: Invitation,
    validDays: Int,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onAnother: () -> Unit,
    onDone: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Código generado", style = MaterialTheme.typography.titleMedium)
            SelectionContainer {
                Text(
                    invitation.code,
                    style = MaterialTheme.typography.displaySmall,
                    fontFamily = FontFamily.Monospace,
                    textAlign = TextAlign.Center,
                )
            }
            RoleChip(invitation.role)
            Text(
                "Vigencia: ${daysLabel(validDays)} · ${usesLabel(invitation.maxUses)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Comparte este código solo con quien deba unirse.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        SecondaryButton("Copiar", onCopy, icon = Icons.Filled.ContentCopy, modifier = Modifier.weight(1f))
        SecondaryButton("Compartir", onShare, icon = Icons.Filled.Share, modifier = Modifier.weight(1f))
    }
    SecondaryButton("Generar otro", onAnother, icon = Icons.Filled.Refresh, modifier = Modifier.fillMaxWidth())
    PrimaryButton("Listo", onDone, modifier = Modifier.fillMaxWidth())
}

private fun daysLabel(days: Int): String = if (days == 1) "1 día" else "$days días"
private fun usesLabel(uses: Int): String = if (uses == 1) "1 uso" else "$uses usos"

private fun Context.copyText(label: String, value: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
}

private fun Context.shareCode(code: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "Únete a mi equipo en PeritaField con el código $code")
    }
    try {
        startActivity(Intent.createChooser(send, "Compartir código").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // Sin app para compartir: queda la opción de copiar.
    }
}
