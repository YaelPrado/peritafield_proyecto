package com.personal.peritafield.features.evidences.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.features.evidences.presentation.viewmodels.EvidenceDetailViewModel
import com.personal.peritafield.ui.components.AudioPlayerBar
import com.personal.peritafield.ui.components.BannerKind
import com.personal.peritafield.ui.components.ConnectionBanner
import com.personal.peritafield.ui.components.EmptyState
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PhotoGallery
import com.personal.peritafield.ui.components.SecondaryButton
import com.personal.peritafield.ui.components.CenteredLoading
import com.personal.peritafield.ui.components.SyncChip
import com.personal.peritafield.ui.components.format
import com.personal.peritafield.ui.components.formatDateTime

/** Detalle de un indicio (perito): fotos, audio, observación, ubicación y rumbo. */
@Composable
fun EvidenceDetailScreen(
    onBack: () -> Unit,
    onAddPhotos: (caseId: String, evidenceId: String) -> Unit,
    viewModel: EvidenceDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val evidence = state.evidence

    Scaffold(topBar = { PFTopBar(title = "Indicio", onBack = onBack) }) { padding ->
        when {
            state.isLoading -> CenteredLoading(Modifier.padding(padding))
            evidence == null -> EmptyState(
                icon = Icons.Filled.SearchOff,
                title = "Indicio no disponible",
                message = "Este indicio ya no existe.",
                modifier = Modifier.padding(padding),
                actionLabel = "Volver",
                onAction = onBack,
            )
            else -> Column(
                modifier = Modifier.padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PhotoGallery(evidence.photos)
                evidence.audio?.let { AudioPlayerBar(it) }
                Text(
                    evidence.description?.takeIf { it.isNotBlank() } ?: "Sin descripción.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text("Capturado: ${formatDateTime(evidence.capturedAt)}", style = MaterialTheme.typography.bodyMedium)
                evidence.location?.let { Text("Ubicación: ${it.format()}", style = MaterialTheme.typography.bodyMedium) }
                evidence.headingDegrees?.let { Text("Rumbo: ${it.toInt()}°", style = MaterialTheme.typography.bodyMedium) }
                SyncChip(evidence.syncState)
                if (evidence.syncState == SyncState.FAILED && !evidence.syncError.isNullOrBlank()) {
                    ConnectionBanner(evidence.syncError, BannerKind.Error)
                }
                if (evidence.syncState != SyncState.PENDING) {
                    Text(
                        "Este indicio ya se sincronizó y no se puede modificar.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.canAddPhotos) {
                    SecondaryButton(
                        "Agregar fotos", onClick = { onAddPhotos(evidence.caseId, evidence.id) },
                        icon = Icons.Filled.AddAPhoto, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
