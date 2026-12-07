package com.personal.peritafield.features.sync.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.sync.domain.entities.SyncReport
import com.personal.peritafield.features.sync.presentation.viewmodels.SyncUiState
import com.personal.peritafield.features.sync.presentation.viewmodels.SyncViewModel
import com.personal.peritafield.ui.components.BannerKind
import com.personal.peritafield.ui.components.ConnectionBanner
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton

/** P-08 · Sincronización. */
@Composable
fun SyncScreen(
    onBack: () -> Unit,
    viewModel: SyncViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(topBar = { PFTopBar("Sincronización", onBack = onBack) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatusBanner(state)
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SummaryCard(state)
                state.lastReport?.let { ReportCard(it) }
                PrimaryButton(
                    text = "Sincronizar todo",
                    onClick = viewModel::syncAll,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.isOnline,
                    loading = state.isSyncing,
                    icon = Icons.Filled.Sync,
                )
                if (state.pending.failed > 0) {
                    SecondaryButton(
                        text = "Reintentar fallidos",
                        onClick = viewModel::retryFailedItems,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.isOnline && !state.isSyncing,
                        icon = Icons.Filled.Refresh,
                    )
                }
                if (!state.isOnline) {
                    Text(
                        "Conéctate a internet para sincronizar. Tus datos están a salvo en este teléfono.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBanner(state: SyncUiState) {
    val report = state.lastReport
    when {
        state.isSyncing -> ConnectionBanner("Sincronizando…", BannerKind.Syncing)
        state.error != null -> ConnectionBanner(state.error, BannerKind.Error)
        !state.isOnline -> ConnectionBanner("Sin conexión. Trabajas con los datos de este teléfono.", BannerKind.Offline)
        report?.stoppedOffline == true -> ConnectionBanner("Se cortó la conexión. Lo pendiente se enviará al volver la red.", BannerKind.Offline)
        state.hasPartialError -> ConnectionBanner("Algunos elementos no se pudieron enviar.", BannerKind.Error)
        state.isUpToDate && report != null -> ConnectionBanner("Todo sincronizado.", BannerKind.Success)
        state.isUpToDate -> ConnectionBanner("Todo está sincronizado.", BannerKind.Success)
        else -> ConnectionBanner("Hay elementos sin sincronizar.", BannerKind.Pending)
    }
}

@Composable
private fun SummaryCard(state: SyncUiState) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Pendientes", style = MaterialTheme.typography.titleLarge)
            Line("Por enviar", state.pending.pending)
            Line("Con error", state.pending.failed)
            if (state.isUpToDate) {
                Text("No hay nada pendiente.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ReportCard(report: SyncReport) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Última sincronización", style = MaterialTheme.typography.titleLarge)
            Line("Expedientes enviados", report.casesUploaded)
            Line("Indicios enviados", report.evidencesUploaded)
            Line("Expedientes descargados", report.casesDownloaded)
            Line("Indicios descargados", report.evidencesDownloaded)
            Line("Con error", report.failed)
        }
    }
}

@Composable
private fun Line(label: String, value: Int) {
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value.toString(), style = MaterialTheme.typography.bodyMedium)
    }
}
