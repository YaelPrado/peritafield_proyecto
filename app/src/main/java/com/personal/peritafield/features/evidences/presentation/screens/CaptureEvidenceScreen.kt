package com.personal.peritafield.features.evidences.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.personal.peritafield.core.hardware.HardwareState
import com.personal.peritafield.core.hardware.camera.presentation.CameraPreview
import com.personal.peritafield.core.permissions.AppPermission
import com.personal.peritafield.core.permissions.PermissionGate
import com.personal.peritafield.features.evidences.domain.usescases.MAX_PHOTOS_PER_EVIDENCE
import com.personal.peritafield.features.evidences.presentation.viewmodels.CaptureEvidenceViewModel
import com.personal.peritafield.features.evidences.presentation.viewmodels.CaptureUiState
import com.personal.peritafield.ui.components.ConfirmDialog
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton
import com.personal.peritafield.ui.components.formatDuration
import java.io.File

/** Captura de un indicio: cámara, audio, dictado, GPS y brújula en vivo. Funciona sin internet. */
@Composable
fun CaptureEvidenceScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: CaptureEvidenceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showDiscard by remember { mutableStateOf(false) }
    var locationGranted by remember { mutableStateOf(AppPermission.Location.isGranted(context)) }

    MessageEffect(state.error, snackbar) { viewModel.errorShown() }

    val requestBack = { if (state.hasChanges && !state.isSaving) showDiscard = true else onBack() }
    BackHandler(onBack = requestBack)

    LaunchedEffect(state.savedEvidenceId) { if (state.savedEvidenceId != null) onSaved() }

    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        locationGranted = AppPermission.Location.isGranted(context)
    }

    val dictationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (AppPermission.Microphone.isGranted(context)) viewModel.startDictation()
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (AppPermission.Microphone.isGranted(context)) viewModel.startRecording()
    }

    LaunchedEffect(locationGranted) {
        if (locationGranted) viewModel.startSensors()
        else locationLauncher.launch(AppPermission.Location.requested.toTypedArray())
    }
    DisposableEffect(Unit) { onDispose { viewModel.stopSensors() } }

    Scaffold(
        topBar = { PFTopBar(title = "Nuevo indicio", onBack = requestBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PermissionGate(
                permission = AppPermission.Camera,
                rationale = "Necesitamos la cámara para fotografiar el indicio.",
            ) {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp))) {
                    CameraPreview(modifier = Modifier.fillMaxWidth())
                }
            }
            SensorsRow(state, locationGranted)
            PrimaryButton(
                text = "Tomar foto (${state.photoPaths.size}/$MAX_PHOTOS_PER_EVIDENCE)",
                onClick = viewModel::takePhoto,
                enabled = state.canAddPhoto,
                loading = state.isCapturingPhoto,
                icon = Icons.Filled.PhotoCamera,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.photoPaths.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.photoPaths, key = { it }) { path ->
                        Box {
                            AsyncImage(
                                model = File(path),
                                contentDescription = "Foto capturada",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(88.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            IconButton(onClick = { viewModel.removePhoto(path) }, modifier = Modifier.align(Alignment.TopEnd)) {
                                Icon(Icons.Filled.Close, contentDescription = "Quitar foto")
                            }
                        }
                    }
                }
            }

            Text("Audio", style = MaterialTheme.typography.titleMedium)
            AudioSection(
                state = state,
                onStart = {
                    if (AppPermission.Microphone.isGranted(context)) viewModel.startRecording()
                    else micLauncher.launch(AppPermission.Microphone.requested.toTypedArray())
                },
                onStop = viewModel::stopRecording,
                onDiscard = viewModel::discardAudio,
            )

            Text("Observaciones", style = MaterialTheme.typography.titleMedium)
            PFTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = "Descripción del indicio",
                error = state.fieldErrors["description"],
                enabled = !state.isSaving,
                singleLine = false,
                minLines = 3,
                supportingText = if (state.isDictating && state.dictationPartial.isNotBlank()) state.dictationPartial else null,
            )
            SecondaryButton(
                text = if (state.isDictating) "Detener dictado" else "Dictar",
                onClick = {
                    when {
                        state.isDictating -> viewModel.stopDictation()
                        AppPermission.Microphone.isGranted(context) -> viewModel.startDictation()
                        else -> dictationLauncher.launch(AppPermission.Microphone.requested.toTypedArray())
                    }
                },
                enabled = !state.isSaving,
                icon = if (state.isDictating) Icons.Filled.Stop else Icons.Filled.Mic,
                modifier = Modifier.fillMaxWidth(),
            )

            PrimaryButton(
                text = "Guardar indicio",
                onClick = viewModel::save,
                enabled = state.canSave,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            if (!state.canSave && !state.isSaving) {
                Text(
                    "Agrega una foto, un audio o una observación para guardar.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = requestBack, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
        }
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "¿Descartar este indicio?",
            message = "Se perderán las fotos, el audio y las notas capturadas.",
            confirmLabel = "Descartar",
            onConfirm = { showDiscard = false; onBack() },
            onDismiss = { showDiscard = false },
            irreversible = true,
        )
    }
}

@Composable
private fun SensorsRow(state: CaptureUiState, locationGranted: Boolean) {
    val gps = when (val l = state.location) {
        is HardwareState.Active -> {
            val acc = l.data.accuracy?.let { " · ±${it.toInt()} m" }.orEmpty()
            "%.5f, %.5f%s".format(l.data.latitude, l.data.longitude, acc)
        }
        is HardwareState.Unavailable -> "GPS no disponible"
        is HardwareState.Error -> "GPS: error"
        HardwareState.PermissionRequired -> "GPS sin permiso"
        HardwareState.Idle -> if (locationGranted) "Buscando señal GPS…" else "GPS sin permiso"
    }
    val heading = when (val h = state.heading) {
        is HardwareState.Active -> "${h.data.degrees.toInt()}° ${h.data.cardinal.abbreviation}"
        else -> "Brújula —"
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(gps, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(heading, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AudioSection(state: CaptureUiState, onStart: () -> Unit, onStop: () -> Unit, onDiscard: () -> Unit) {
    val audio = state.audio
    when {
        state.isRecording -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Grabando… ${formatDuration(state.recordingElapsedMs)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
            PrimaryButton("Detener grabación", onClick = onStop, icon = Icons.Filled.Stop, modifier = Modifier.fillMaxWidth())
        }
        audio != null -> Row(
            modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Audio grabado · ${formatDuration(audio.durationMs)}", style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onDiscard, enabled = !state.isSaving) { Text("Descartar") }
        }
        else -> SecondaryButton("Grabar audio", onClick = onStart, enabled = !state.isSaving, icon = Icons.Filled.Mic, modifier = Modifier.fillMaxWidth())
    }
}
