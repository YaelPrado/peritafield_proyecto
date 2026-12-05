package com.personal.peritafield.core.hardware.camera.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.personal.peritafield.core.hardware.HardwareUnavailableException
import com.personal.peritafield.core.storage.EvidenceFileStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * CameraX: vista previa + captura, ligadas al ciclo de vida de la pantalla (bindToLifecycle).
 * Es singleton para que la vista previa y el botón de captura compartan el mismo [ImageCapture].
 * Todos los métodos se llaman desde el hilo principal.
 */
@Singleton
class CameraDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storage: EvidenceFileStorage,
) {
    private var imageCapture: ImageCapture? = null

    fun isAvailable(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    suspend fun bind(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        if (!isAvailable()) throw HardwareUnavailableException("Este dispositivo no tiene cámara")
        if (!hasPermission()) throw SecurityException("Permiso de cámara no concedido")

        val provider = awaitCameraProvider()
        val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
        // Para evidencia se prioriza la calidad sobre la velocidad.
        val capture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()

        provider.unbindAll()
        provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
        imageCapture = capture
    }

    /** Libera la referencia al salir de la pantalla de captura. */
    fun release() {
        imageCapture = null
    }

    suspend fun takePhoto(): File {
        val capture = imageCapture
            ?: throw IllegalStateException("La cámara no está lista. Espera a que aparezca la vista previa.")
        val file = storage.newPhotoFile()
        val options = ImageCapture.OutputFileOptions.Builder(file).build()

        return suspendCancellableCoroutine { continuation ->
            capture.takePicture(
                options,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                        continuation.resume(file)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        file.delete()
                        continuation.resumeWithException(exception)
                    }
                },
            )
        }
    }

    private suspend fun awaitCameraProvider(): ProcessCameraProvider =
        suspendCancellableCoroutine { continuation ->
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener(
                {
                    try {
                        continuation.resume(future.get())
                    } catch (e: Exception) {
                        continuation.resumeWithException(e)
                    }
                },
                ContextCompat.getMainExecutor(context),
            )
        }
}
