package com.personal.peritafield.features.auth.presentation.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContactSupport
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.BuildConfig
import com.personal.peritafield.core.permissions.AppPermission
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.presentation.viewmodels.AccountViewModel
import com.personal.peritafield.ui.components.CenteredLoading
import com.personal.peritafield.ui.components.ConfirmDialog
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.RoleChip
import com.personal.peritafield.ui.components.SecondaryButton

/** C-05 · Cuenta / menú. */
@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onContact: () -> Unit,
    onOpenSync: (() -> Unit)?,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(state.message, snackbar, viewModel::messageShown)

    Scaffold(
        topBar = { PFTopBar(title = "Cuenta", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            val user = state.user
            if (user == null) {
                CenteredLoading()
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ProfileCard(user)
                    NotificationsCard()

                    if (onOpenSync != null) {
                        SyncSummaryCard(pendingCount = state.pendingCount, onOpenSync = onOpenSync)
                    }

                    SecondaryButton(
                        text = "Contacto",
                        onClick = onContact,
                        icon = Icons.Filled.ContactSupport,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PrimaryButton(
                        text = "Cerrar sesión",
                        onClick = viewModel::requestLogout,
                        icon = Icons.AutoMirrored.Filled.Logout,
                        enabled = !state.isLoggingOut,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "PeritaField · versión ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (state.showLogoutDialog) {
                ConfirmDialog(
                    title = "¿Cerrar sesión?",
                    message = "Tendrás que iniciar sesión de nuevo para entrar a la app.",
                    confirmLabel = "Cerrar sesión",
                    onConfirm = viewModel::confirmLogout,
                    onDismiss = viewModel::dismiss,
                    loading = state.isLoggingOut,
                )
            }
            if (state.showPendingDialog) {
                PendingLogoutDialog(
                    count = state.pendingCount,
                    isSyncing = state.isSyncing,
                    onSyncFirst = viewModel::syncFirst,
                    onLogoutAnyway = viewModel::confirmLogout,
                    onDismiss = viewModel::dismiss,
                )
            }
            if (state.isLoggingOut) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.85f))
                        .clickable(enabled = false) {},
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator()
                        Text("Cerrando sesión…", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(user: User) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(user.name, style = MaterialTheme.typography.headlineSmall)
            Text(user.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            RoleChip(user.role)
            if (!user.teamName.isNullOrBlank()) {
                Text("Equipo: ${user.teamName}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SyncSummaryCard(pendingCount: Int, onOpenSync: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusLine(
                icon = if (pendingCount == 0) Icons.Filled.CheckCircle else Icons.Filled.CloudSync,
                title = "Sincronización",
                text = when (pendingCount) {
                    0 -> "Todo sincronizado."
                    1 -> "1 elemento sin sincronizar."
                    else -> "$pendingCount elementos sin sincronizar."
                },
            )
            SecondaryButton(
                text = "Ver sincronización",
                onClick = onOpenSync,
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StatusLine(icon: ImageVector, title: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Estado de las notificaciones; el aviso solo aparece en Android 13+ cuando falta el permiso. */
@Composable
private fun NotificationsCard() {
    val context = LocalContext.current
    val permission = AppPermission.Notifications
    var granted by remember { mutableStateOf(permission.isGranted(context)) }
    var deniedForever by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = permission.isGranted(context)
        if (!ok && !granted) {
            val activity = context.findActivity()
            deniedForever = activity != null &&
                permission.required.none { ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = permission.isGranted(context)
        if (granted) deniedForever = false
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (granted) MaterialTheme.colorScheme.surface else Color(0xFFFFF1D6),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (granted) {
                StatusLine(Icons.Filled.NotificationsActive, "Notificaciones", "Activadas.")
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.NotificationsOff, contentDescription = null, tint = Color(0xFF7A4A00), modifier = Modifier.size(24.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notificaciones desactivadas", style = MaterialTheme.typography.titleMedium, color = Color(0xFF7A4A00))
                        Text(
                            "No recibirás avisos de asignaciones ni de entregas. Puedes seguir usando la app.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF7A4A00),
                        )
                    }
                }
                if (deniedForever) {
                    SecondaryButton(text = "Abrir ajustes", onClick = { context.openAppSettings() }, modifier = Modifier.fillMaxWidth())
                } else {
                    val toRequest = permission.requested.firstOrNull()
                    if (toRequest != null) {
                        SecondaryButton(
                            text = "Activar notificaciones",
                            onClick = { launcher.launch(toRequest) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

/** Cerrar sesión con pendientes: tres salidas (sincronizar, salir igual, cancelar). */
@Composable
private fun PendingLogoutDialog(
    count: Int,
    isSyncing: Boolean,
    onSyncFirst: () -> Unit,
    onLogoutAnyway: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isSyncing) onDismiss() },
        title = { Text("Tienes elementos sin sincronizar") },
        text = {
            Text(
                "Tienes $count ${if (count == 1) "elemento" else "elementos"} sin sincronizar. " +
                    "Tus datos se conservan en este teléfono, pero no estarán en el servidor hasta que sincronices.",
            )
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                TextButton(onClick = onSyncFirst, enabled = !isSyncing, modifier = Modifier.heightIn(min = 48.dp)) {
                    if (isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("  Sincronizando…")
                    } else {
                        Text("Sincronizar primero")
                    }
                }
                TextButton(onClick = onLogoutAnyway, enabled = !isSyncing, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cerrar sesión de todos modos", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss, enabled = !isSyncing, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Cancelar")
                }
            }
        },
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
