package com.personal.peritafield.features.team.presentation.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.team.domain.entities.Invitation
import com.personal.peritafield.features.team.domain.entities.InvitationStatus
import com.personal.peritafield.features.team.domain.entities.TeamMember
import com.personal.peritafield.features.team.presentation.viewmodels.TeamViewModel
import com.personal.peritafield.ui.components.ConfirmDialog
import com.personal.peritafield.ui.components.CounterCard
import com.personal.peritafield.ui.components.EmptyState
import com.personal.peritafield.ui.components.ErrorState
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.NeedsInternetState
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.RoleChip
import com.personal.peritafield.ui.components.SkeletonList
import com.personal.peritafield.ui.components.formatDate
import com.personal.peritafield.ui.components.formatDateTime
import com.personal.peritafield.ui.components.label
import kotlinx.coroutines.launch

/** S-06 · Mi equipo (pestaña del supervisor). */
@Composable
fun TeamScreen(
    onInvite: (role: String?) -> Unit,
    viewModel: TeamViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    MessageEffect(state.message, snackbar, viewModel::messageShown)

    val team = state.team
    val error = state.error

    Scaffold(
        topBar = { PFTopBar(title = "Mi equipo") },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                state.isLoading && team == null -> SkeletonList()
                error != null && !state.isLoading ->
                    if (error.contains("conexión", ignoreCase = true)) NeedsInternetState(onRetry = viewModel::load)
                    else ErrorState(message = error, onRetry = viewModel::load)
                team == null -> SkeletonList()
                state.isAlone && state.activeInvitations.isEmpty() -> EmptyState(
                    icon = Icons.Filled.Group,
                    title = team.name,
                    message = "Aún eres el único miembro. Invita a tus peritos y analistas.",
                    actionLabel = "Invitar al equipo",
                    onAction = { onInvite(null) },
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(team.name, style = MaterialTheme.typography.headlineSmall)
                            val n = team.members.size
                            Text(
                                if (n == 1) "1 miembro" else "$n miembros",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            CounterCard(Icons.Filled.PhotoCamera, state.experts.size, "Peritos", Modifier.weight(1f))
                            CounterCard(Icons.Filled.Science, state.analysts.size, "Analistas", Modifier.weight(1f))
                        }
                    }
                    item {
                        PrimaryButton(
                            text = "Invitar al equipo",
                            onClick = { onInvite(null) },
                            icon = Icons.Filled.PersonAdd,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (state.isWorking) {
                        item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
                    }

                    // ---- miembros por rol ----
                    memberSection("Supervisor", state.supervisors, state.myUserId, viewModel::requestRemove)
                    memberSection("Peritos de campo", state.experts, state.myUserId, viewModel::requestRemove)
                    memberSection("Analistas forenses", state.analysts, state.myUserId, viewModel::requestRemove)

                    // ---- invitaciones ----
                    item { Text("Invitaciones activas", style = MaterialTheme.typography.titleMedium) }
                    if (state.activeInvitations.isEmpty()) {
                        item {
                            Text(
                                "No hay códigos activos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(state.activeInvitations, key = { "a-" + it.id }) { invitation ->
                            ActiveInvitationCard(
                                invitation = invitation,
                                onCopy = {
                                    context.copyText("Código de invitación", invitation.code)
                                    scope.launch { snackbar.showSnackbar("Código copiado") }
                                },
                                onShare = { context.shareInvitation(team.name, invitation.code) },
                                onRevoke = { viewModel.requestRevoke(invitation) },
                            )
                        }
                    }
                    if (state.inactiveInvitations.isNotEmpty()) {
                        item { Text("Invitaciones inactivas", style = MaterialTheme.typography.titleMedium) }
                        items(state.inactiveInvitations, key = { "i-" + it.id }) { invitation ->
                            InactiveInvitationCard(invitation, state.now)
                        }
                    }
                }
            }
        }
    }

    state.memberToRemove?.let { member ->
        ConfirmDialog(
            title = "Quitar del equipo",
            message = "¿Quitar a ${member.name} del equipo? Dejará de ver y sincronizar expedientes de este equipo. " +
                "Sus expedientes ya enviados se conservan.",
            confirmLabel = "Quitar",
            onConfirm = viewModel::confirmRemove,
            onDismiss = viewModel::cancelRemove,
            irreversible = true,
        )
    }
    state.invitationToRevoke?.let { invitation ->
        ConfirmDialog(
            title = "Revocar código",
            message = "Este código dejará de funcionar.\n\n${invitation.code}",
            confirmLabel = "Revocar",
            onConfirm = viewModel::confirmRevoke,
            onDismiss = viewModel::cancelRevoke,
            irreversible = true,
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.memberSection(
    title: String,
    members: List<TeamMember>,
    myUserId: String?,
    onRemove: (TeamMember) -> Unit,
) {
    if (members.isEmpty()) return
    item(key = "h-$title") { Text(title, style = MaterialTheme.typography.titleMedium) }
    items(members, key = { "m-" + it.id }) { member ->
        MemberRow(member, isMe = member.id == myUserId, onRemove = { onRemove(member) })
    }
}

@Composable
private fun MemberRow(member: TeamMember, isMe: Boolean, onRemove: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (isMe) "${member.name} · Tú · ${member.role.label()}" else member.name,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(member.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoleChip(member.role)
                    Text(
                        "Ingresó el ${formatDate(member.joinedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!isMe && member.role.name != "SUPERVISOR") {
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Opciones de ${member.name}")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Quitar del equipo") },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = { menuOpen = false; onRemove() },
                        )
                    }
                }
            }
        }
    }
}

private val ActionPadding = PaddingValues(horizontal = 8.dp)

@Composable
private fun ActiveInvitationCard(invitation: Invitation, onCopy: () -> Unit, onShare: () -> Unit, onRevoke: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(invitation.code, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace)
                RoleChip(invitation.role)
            }
            Text(
                "Usos: ${invitation.usedCount} de ${invitation.maxUses} · Vence el ${formatDateTime(invitation.expiresAt)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onCopy, contentPadding = ActionPadding, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Copiar")
                }
                TextButton(onClick = onShare, contentPadding = ActionPadding, modifier = Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Compartir")
                }
                TextButton(
                    onClick = onRevoke,
                    contentPadding = ActionPadding,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Revocar")
                }
            }
        }
    }
}

@Composable
private fun InactiveInvitationCard(invitation: Invitation, now: Long) {
    val reason = when (invitation.statusAt(now)) {
        InvitationStatus.REVOKED -> "Revocado"
        InvitationStatus.EXHAUSTED -> "Agotado (${invitation.usedCount} de ${invitation.maxUses} usos)"
        InvitationStatus.EXPIRED -> "Vencido el ${formatDateTime(invitation.expiresAt)}"
        InvitationStatus.ACTIVE -> "Activo"
    }
    Card(
        modifier = Modifier.fillMaxWidth().alpha(0.7f),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(invitation.code, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace)
                RoleChip(invitation.role)
            }
            Text(reason, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

// ---- intents ----

private fun Context.copyText(label: String, value: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
}

private fun Context.shareInvitation(teamName: String, code: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, "Únete a $teamName en PeritaField con el código $code")
    }
    try {
        startActivity(Intent.createChooser(send, "Compartir código").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // Sin app para compartir: el supervisor aún puede copiar el código.
    }
}
