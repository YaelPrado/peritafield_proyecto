package com.personal.peritafield.core.hardware.camera.presentation

import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.core.hardware.HardwareState

/**
 * Vista previa de la cámara. Úsala dentro de un PermissionGate(AppPermission.Camera).
 * Para tomar la foto, usa CameraRepository.capturePhoto() desde el ViewModel de la pantalla.
 */
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    viewModel: CameraPreviewViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }

    LaunchedEffect(lifecycleOwner, previewView) { viewModel.bind(lifecycleOwner, previewView) }
    DisposableEffect(Unit) { onDispose { viewModel.release() } }

    Box(modifier = modifier) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
        val message = when (val s = state) {
            is HardwareState.Unavailable -> s.reason.ifBlank { "La cámara no está disponible" }
            HardwareState.PermissionRequired -> "Falta el permiso de la cámara"
            is HardwareState.Error -> "Error de cámara: ${s.message}"
            else -> null
        }
        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )
        }
    }
}
