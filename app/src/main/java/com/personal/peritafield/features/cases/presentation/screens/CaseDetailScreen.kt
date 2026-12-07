package com.personal.peritafield.features.cases.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.cases.domain.entities.Case
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.cases.presentation.viewmodels.CaseDetailUiState
import com.personal.peritafield.features.cases.presentation.viewmodels.CaseDetailViewModel
import com.personal.peritafield.features.evidences.domain.entities.Evidence
import com.personal.peritafield.ui.components.BannerKind
import com.personal.peritafield.ui.components.ConfirmDialog
import com.personal.peritafield.ui.components.ConnectionBanner
import com.personal.peritafield.ui.components.CounterCard
import com.personal.peritafield.ui.components.ErrorState
import com.personal.peritafield.ui.components.EvidenceThumbnail
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton
import com.personal.peritafield.ui.components.SkeletonList
import com.personal.peritafield.ui.components.StatusChip
import com.personal.peritafield.ui.components.SyncChip
import com.personal.peritafield.ui.components.EmptyState
import com.personal.peritafield.ui.components.format
import com.personal.peritafield.ui.components.formatDateTime

/** P-03 · Detalle de expediente (perito) con el cierre oficial (P-04). */
@Composable
fun CaseDetailScreen(
    onBack: () -> Unit,
    onCapture: () -> Unit,
    onOpenEvidence: (String) -> Unit,
    onOpenSync: () -> Unit,
    viewModel: CaseDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(state.message, snackbar) { viewModel.messageShown() }
    MessageEffect(state.error, snackbar) { viewModel.errorShown() }

    Scaffold(
        topBar = { PFTopBar(title = state.case?.folio ?: "Expediente", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val case = state.case
        when {
            state.isLoading -> SkeletonList(Modifier.padding(padding))
            case == null -> EmptyState(
                icon = Icons.Filled.FolderOff,
                title = "No disponible",
                message = "Este expediente ya no está disponible.",
                modifier = Modifier.padding(padding),
                actionLabel = "Volver",
                onAction = onBack,
            )
            else -> DetailContent(case, state, padding, viewModel, onCapture, onOpenEvidence, onOpenSync)
        }
    }

    if (state.showCloseDialog) CloseDialog(state, viewModel)
}

@Composable
private fun DetailContent(
    case: Case,
    state: CaseDetailUiState,
    padding: PaddingValues,
    viewModel: CaseDetailViewModel,
    onCapture: () -> Unit,
    onOpenEvidence: (String) -> Unit,
    onOpenSync: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.padding(padding).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Tocar "Abierto" inicia el cierre.
                    StatusChip(
                        case.status,
                        modifier = if (state.canClose) Modifier.heightIn(min = 48.dp).clickable(onClick = viewModel::requestClose) else Modifier,
                    )
                    if (state.canClose) Text("Toca para cerrar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(case.title, style = MaterialTheme.typography.headlineSmall)
                case.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text("Apertura: ${formatDateTime(case.openedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                case.location?.let { Text("Ubicación: ${it.format()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                SyncChip(case.syncState, isSyncing = state.isSyncing)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                CounterCard(Icons.Filled.PhotoCamera, case.photoCount, "Fotografías", Modifier.weight(1f))
                CounterCard(Icons.Filled.Mic, case.audioCount, "Audios", Modifier.weight(1f))
                CounterCard(Icons.Filled.Inventory2, case.evidenceCount, "Indicios", Modifier.weight(1f))
            }
        }
        item { StageBanner(case.status, state, onOpenSync, viewModel::retryFailedItems) }
        item { Text("Indicios registrados", style = MaterialTheme.typography.titleLarge) }
        if (state.evidences.isEmpty()) {
            item {
                Text(
                    if (state.canCapture) "Aún no hay indicios. Agrega el primero." else "Este expediente no tiene indicios.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(state.evidences, key = { it.id }) { e -> EvidenceCard(e, state.isSyncing) { onOpenEvidence(e.id) } }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state.canCapture) {
                    PrimaryButton("Agregar indicio", onClick = onCapture, icon = Icons.Filled.AddAPhoto, modifier = Modifier.fillMaxWidth())
                }
                SecondaryButton(
                    "Sincronizar", onClick = viewModel::sync, loading = state.isSyncing,
                    icon = Icons.Filled.CloudSync, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun StageBanner(status: CaseStatus, state: CaseDetailUiState, onOpenSync: () -> Unit, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (status) {
            CaseStatus.OPEN -> Unit
            CaseStatus.CLOSED -> ConnectionBanner("Este expediente está cerrado y espera asignación.", BannerKind.Offline)
            CaseStatus.IN_ANALYSIS -> ConnectionBanner("Este expediente está en análisis. Ya no admite indicios.", BannerKind.Pending)
            CaseStatus.CONCLUDED -> ConnectionBanner("Este expediente está concluido. Solo lectura.", BannerKind.Success)
        }
        if (!state.isOnline) ConnectionBanner("Sin conexión. Trabajas con los datos de este teléfono.", BannerKind.Offline)
        else if (state.hasFailed) ConnectionBanner("Hubo un error al sincronizar.", BannerKind.Error, actionLabel = "Reintentar", onAction = onRetry)
        else if (state.hasUnsynced) ConnectionBanner("Hay elementos sin sincronizar.", BannerKind.Pending, actionLabel = "Ver", onAction = onOpenSync)
    }
}

@Composable
private fun EvidenceCard(evidence: Evidence, isSyncing: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            EvidenceThumbnail(evidence.photos.firstOrNull(), Modifier.size(64.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    evidence.description?.takeIf { it.isNotBlank() } ?: "Indicio sin descripción",
                    style = MaterialTheme.typography.titleMedium, maxLines = 2,
                )
                Text(formatDateTime(evidence.capturedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                evidence.location?.let { Text(it.format(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                SyncChip(evidence.syncState, isSyncing = isSyncing)
            }
        }
    }
}

/** P-04 · Cierre oficial, irreversible. Tres variantes: todo sincronizado, hay pendientes y sin conexión. */
@Composable
private fun CloseDialog(state: CaseDetailUiState, viewModel: CaseDetailViewModel) {
    val case = state.case ?: return
    val header = "${case.folio} · ${case.title}"
    val warning = "Al cerrar el expediente ya no podrás agregar indicios. Esta acción no se puede deshacer."
    when {
        !state.isOnline -> ConfirmDialog(
            title = "Cerrar expediente",
            message = "$header\n\n$warning",
            confirmLabel = "Cerrar expediente",
            onConfirm = {},
            onDismiss = viewModel::dismissClose,
            irreversible = true,
            blockedReason = "Conéctate para cerrar el expediente.",
        )
        state.hasUnsynced -> ConfirmDialog(
            title = "Primero hay que sincronizar",
            message = "$header\n\nSe enviará todo al servidor y, si llega completo, se cerrará el expediente.\n\n$warning",
            confirmLabel = "Sincronizar y cerrar",
            onConfirm = viewModel::syncAndClose,
            onDismiss = viewModel::dismissClose,
            irreversible = true,
            loading = state.isClosing,
        )
        else -> ConfirmDialog(
            title = "Cerrar expediente",
            message = "$header\n\n$warning",
            confirmLabel = "Cerrar expediente",
            onConfirm = viewModel::confirmClose,
            onDismiss = viewModel::dismissClose,
            irreversible = true,
            loading = state.isClosing,
        )
    }
}
