package com.personal.peritafield.features.review.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.core.hardware.orientation.domain.model.CardinalDirection
import com.personal.peritafield.features.review.domain.entities.Analysis
import com.personal.peritafield.features.review.domain.entities.ReviewEvidence
import com.personal.peritafield.features.review.domain.usescases.ANALYSIS_TYPE_MAX
import com.personal.peritafield.features.review.domain.usescases.CONCLUSIONS_MAX
import com.personal.peritafield.features.review.presentation.viewmodels.ReviewCaseDetailViewModel
import com.personal.peritafield.features.review.presentation.viewmodels.VerificationState
import com.personal.peritafield.ui.components.AudioPlayerBar
import com.personal.peritafield.ui.components.EmptyState
import com.personal.peritafield.ui.components.ErrorState
import com.personal.peritafield.ui.components.IntegrityChip
import com.personal.peritafield.ui.components.IntegrityStatus
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.NeedsInternetState
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PhotoGallery
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton
import com.personal.peritafield.ui.components.SkeletonList
import com.personal.peritafield.ui.components.abbreviateHash
import com.personal.peritafield.ui.components.format
import com.personal.peritafield.ui.components.formatDateTime

/**
 * S-05 / A-03 / A-04: indicio con fotos, audio, verificación de integridad (SHA-256)
 * y resultados de análisis. El analista asignado puede agregar resultados (inmutables).
 * Reutiliza [ReviewCaseDetailViewModel]; el indicio se toma de `viewModel.evidenceId`.
 */
@Composable
fun ReviewEvidenceScreen(
    onBack: () -> Unit,
    viewModel: ReviewCaseDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val case = state.case
    val evidences = case?.evidences.orEmpty()
    val evidence = evidences.firstOrNull { it.id == viewModel.evidenceId }
    val index = evidences.indexOfFirst { it.id == viewModel.evidenceId } + 1

    MessageEffect(state.error.takeIf { case != null }, snackbar, viewModel::errorShown)

    Scaffold(
        topBar = { PFTopBar(title = if (evidence != null) "Indicio $index" else "Indicio", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val modifier = Modifier.padding(padding).fillMaxSize()
        when {
            state.isLoading && case == null -> SkeletonList(modifier)
            case == null -> {
                if (state.offline) NeedsInternetState(onRetry = viewModel::load, modifier = modifier)
                else ErrorState(message = state.error ?: "No se pudo cargar el indicio.", onRetry = viewModel::load, modifier = modifier)
            }
            evidence == null -> EmptyState(
                icon = Icons.Filled.Folder,
                title = "Indicio no disponible",
                message = "Este indicio ya no está disponible.",
                modifier = modifier,
                actionLabel = "Volver",
                onAction = onBack,
            )
            else -> EvidenceContent(
                evidence = evidence,
                modifier = modifier,
                verifications = state.verifications,
                canAnalyze = state.canAnalyze,
                isWorking = state.isWorking,
                errorsByField = state.fieldErrors,
                hasError = state.error != null,
                onVerify = viewModel::verify,
                onAddAnalysis = { type, conclusions -> viewModel.addAnalysis(evidence.id, type, conclusions) },
            )
        }
    }
}

@Composable
private fun EvidenceContent(
    evidence: ReviewEvidence,
    modifier: Modifier,
    verifications: Map<String, VerificationState>,
    canAnalyze: Boolean,
    isWorking: Boolean,
    errorsByField: Map<String, String>,
    hasError: Boolean,
    onVerify: (fileId: String, remoteUrl: String, expectedSha256: String?) -> Unit,
    onAddAnalysis: (type: String, conclusions: String) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { PhotoGallery(evidence.photos, Modifier.fillMaxWidth()) }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Captura: ${formatDateTime(evidence.capturedAt)}", style = MaterialTheme.typography.bodyMedium)
                evidence.location?.let { Text("Ubicación: ${it.format()}", style = MaterialTheme.typography.bodyMedium) }
                evidence.headingDegrees?.let {
                    val dir = CardinalDirection.fromDegrees(it)
                    Text("Rumbo: ${it.toInt()}° ${dir.abbreviation} (${dir.label})", style = MaterialTheme.typography.bodyMedium)
                }
                evidence.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        item { evidence.audio?.let { AudioPlayerBar(it, Modifier.fillMaxWidth()) } }

        // ---- integridad ----
        val files = buildList {
            evidence.photos.forEachIndexed { i, p ->
                p.remoteUrl?.let { add(IntegrityFile(p.id, "Fotografía ${i + 1}", it, p.sha256)) }
            }
            evidence.audio?.remoteUrl?.let { add(IntegrityFile(AUDIO_FILE_ID, "Audio", it, evidence.audio.sha256)) }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Integridad de archivos", style = MaterialTheme.typography.titleMedium)
                    if (files.isEmpty()) Text("Este indicio no tiene archivos para verificar.", style = MaterialTheme.typography.bodyMedium)
                    files.forEach { f -> IntegrityRow(f, verifications[f.id], onVerify) }
                }
            }
        }

        // ---- resultados ----
        item { Text("Resultados de análisis", style = MaterialTheme.typography.titleLarge) }
        if (evidence.analyses.isEmpty()) {
            item { Text("Aún no hay resultados para este indicio.", style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(evidence.analyses) { AnalysisCard(it) }
        }

        if (canAnalyze) {
            item {
                AnalysisForm(
                    isWorking = isWorking,
                    hasError = hasError,
                    typeError = errorsByField["type"],
                    conclusionsError = errorsByField["conclusions"],
                    onSubmit = onAddAnalysis,
                    resultCount = evidence.analyses.size,
                )
            }
        }
    }
}

private const val AUDIO_FILE_ID = "audio"

private data class IntegrityFile(val id: String, val label: String, val url: String, val sha256: String?)

@Composable
private fun IntegrityRow(
    file: IntegrityFile,
    verification: VerificationState?,
    onVerify: (String, String, String?) -> Unit,
) {
    val status = when (verification) {
        null -> IntegrityStatus.Unverified
        VerificationState.Running -> IntegrityStatus.Verifying
        is VerificationState.Done -> if (verification.result.matches) IntegrityStatus.Intact else IntegrityStatus.Mismatch
        is VerificationState.Failed -> IntegrityStatus.Error
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(file.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            IntegrityChip(status)
        }
        file.sha256?.let { Text("SHA-256 del servidor: ${it.abbreviateHash()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        when (verification) {
            is VerificationState.Done -> if (!verification.result.matches) {
                Text(
                    "El archivo descargado no coincide con la huella registrada (${verification.result.actualSha256.abbreviateHash()}). Podría haber sido alterado.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            is VerificationState.Failed -> Text(verification.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            else -> Unit
        }
        if (file.sha256 == null) {
            Text("El servidor no registró una huella para este archivo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SecondaryButton(
            text = if (verification == null) "Verificar integridad" else "Verificar de nuevo",
            onClick = { onVerify(file.id, file.url, file.sha256) },
            enabled = verification != VerificationState.Running,
            loading = verification == VerificationState.Running,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AnalysisCard(a: Analysis) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(a.type, style = MaterialTheme.typography.titleMedium)
            Text("${a.analystName} · ${formatDateTime(a.createdAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(a.conclusions, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** Formulario de nuevo resultado. Se limpia cuando el servidor lo acepta (llega uno más a la lista). */
@Composable
private fun AnalysisForm(
    isWorking: Boolean,
    hasError: Boolean,
    typeError: String?,
    conclusionsError: String?,
    resultCount: Int,
    onSubmit: (String, String) -> Unit,
) {
    var type by rememberSaveable { mutableStateOf("") }
    var conclusions by rememberSaveable { mutableStateOf("") }
    var confirming by rememberSaveable { mutableStateOf(false) }

    // Un resultado nuevo en la lista significa que el guardado fue exitoso: limpiar.
    LaunchedEffect(resultCount) { type = ""; conclusions = "" }

    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Agregar resultado", style = MaterialTheme.typography.titleMedium)
            Text("Una vez guardado, el resultado no se puede editar ni borrar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PFTextField(
                value = type,
                onValueChange = { if (it.length <= ANALYSIS_TYPE_MAX) type = it },
                label = "Tipo de análisis",
                error = typeError,
                enabled = !isWorking,
            )
            PFTextField(
                value = conclusions,
                onValueChange = { if (it.length <= CONCLUSIONS_MAX) conclusions = it },
                label = "Conclusiones (${conclusions.length}/$CONCLUSIONS_MAX)",
                error = conclusionsError,
                enabled = !isWorking,
                singleLine = false,
                minLines = 4,
            )
            if (confirming) {
                com.personal.peritafield.ui.components.ConfirmDialog(
                    title = "Guardar resultado",
                    message = "El resultado quedará registrado y no podrá modificarse.",
                    confirmLabel = "Guardar",
                    onConfirm = { confirming = false; onSubmit(type, conclusions) },
                    onDismiss = { confirming = false },
                    irreversible = true,
                )
            }
            PrimaryButton(
                text = "Guardar resultado",
                onClick = { confirming = true },
                enabled = type.isNotBlank() && conclusions.isNotBlank(),
                loading = isWorking,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
