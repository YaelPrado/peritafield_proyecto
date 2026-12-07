package com.personal.peritafield.features.evidences.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import com.personal.peritafield.features.evidences.presentation.viewmodels.AddEvidencePhotosViewModel
import com.personal.peritafield.features.evidences.presentation.viewmodels.MAX_PHOTO_ACCURACY_METERS
import com.personal.peritafield.features.evidences.domain.usescases.PHOTO_RADIUS_METERS
import com.personal.peritafield.ui.components.BannerKind
import com.personal.peritafield.ui.components.ConfirmDialog
import com.personal.peritafield.ui.components.ConnectionBanner
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton
import java.io.File

/** Agregar fotos a un indicio pendiente: solo se permite dentro del radio de su ubicación. */
@Composable
fun AddEvidencePhotosScreen(
    onBack: () -> Unit,
    viewModel: AddEvidencePhotosViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showDiscard by remember { mutableStateOf(false) }
    var locationGranted by remember { mutableStateOf(AppPermission.Location.isGranted(context)) }

    MessageEffect(state.error, snackbar) { viewModel.errorShown() }
    LaunchedEffect(state.saved) { if (state.saved) onBack() }

    val requestBack = { if (state.newPhotoPaths.isNotEmpty() && !state.isSaving) showDiscard = true else onBack() }
    BackHandler(onBack = requestBack)

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        locationGranted = AppPermission.Location.isGranted(context)
    }
    LaunchedEffect(locationGranted) {
        if (locationGranted) viewModel.startGps() else launcher.launch(AppPermission.Location.requested.toTypedArray())
    }
    DisposableEffect(Unit) { onDispose { viewModel.stopGps() } }

    Scaffold(
        topBar = { PFTopBar(title = "Agregar fotos", onBack = requestBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RadioBanner(state.location, state.radius?.withinRadius, state.radius?.distanceMeters, state.accuracyOk, state.accuracyMeters)
            PermissionGate(AppPermission.Camera, "Necesitamos la cámara para fotografiar el indicio.") {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp))) {
                    CameraPreview(modifier = Modifier.fillMaxWidth())
                }
            }
            PrimaryButton(
                "Tomar foto (quedan ${state.remainingSlots.coerceAtLeast(0)})",
                onClick = viewModel::takePhoto,
                enabled = state.canTakePhoto,
                loading = state.isCapturing,
                icon = Icons.Filled.PhotoCamera,
                modifier = Modifier.fillMaxWidth(),
            )
            if (state.newPhotoPaths.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.newPhotoPaths, key = { it }) { path ->
                        Box {
                            AsyncImage(
                                model = File(path), contentDescription = "Foto nueva", contentScale = ContentScale.Crop,
                                modifier = Modifier.size(88.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            IconButton(onClick = { viewModel.removePhoto(path) }, modifier = Modifier.align(Alignment.TopEnd)) {
                                Icon(Icons.Filled.Close, contentDescription = "Quitar foto")
                            }
                        }
                    }
                }
            }
            PrimaryButton(
                "Guardar fotos",
                onClick = viewModel::save,
                enabled = state.newPhotoPaths.isNotEmpty() && !state.isSaving,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            SecondaryButton("Cancelar", onClick = requestBack, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth())
        }
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "¿Descartar las fotos?",
            message = "Se perderán las fotos que tomaste.",
            confirmLabel = "Descartar",
            onConfirm = { showDiscard = false; onBack() },
            onDismiss = { showDiscard = false },
            irreversible = true,
        )
    }
}

@Composable
private fun RadioBanner(
    location: HardwareState<*>,
    withinRadius: Boolean?,
    distance: Double?,
    accuracyOk: Boolean,
    accuracy: Float?,
) {
    val radius = PHOTO_RADIUS_METERS.toInt()
    when {
        location !is HardwareState.Active -> ConnectionBanner(
            if (location is HardwareState.Idle) "Buscando señal GPS…" else "No se pudo obtener tu ubicación. Revisa el permiso y el GPS.",
            BannerKind.Pending,
        )
        !accuracyOk -> ConnectionBanner(
            "Precisión GPS insuficiente (±${accuracy?.toInt()} m). Se requiere ±${MAX_PHOTO_ACCURACY_METERS.toInt()} m o mejor.",
            BannerKind.Pending,
        )
        withinRadius == true -> ConnectionBanner("Estás dentro del radio de $radius m del indicio.", BannerKind.Success)
        else -> ConnectionBanner(
            "Estás fuera del radio de $radius m del indicio" + (distance?.let { " (a ${it.toInt()} m)" } ?: "") + ". Acércate para fotografiar.",
            BannerKind.Error,
        )
    }
}
