package com.personal.peritafield.core.storage

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Dónde se guardan fotos y audios en el dispositivo: almacenamiento privado de la app
 * (no aparece en la galería ni lo leen otras apps). Room guardará solo la ruta.
 */
@Singleton
class EvidenceFileStorage @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val root = File(context.filesDir, "evidence")
    private val photosDir get() = File(root, "photos").also { it.mkdirs() }
    private val audioDir get() = File(root, "audio").also { it.mkdirs() }

    fun newPhotoFile(): File = File(photosDir, "${UUID.randomUUID()}.jpg")

    // MediaRecorder (MPEG-4 + AAC) produce audio/mp4, que la API acepta.
    fun newAudioFile(): File = File(audioDir, "${UUID.randomUUID()}.m4a")

    /** Borra un archivo solo si está dentro de la carpeta de evidencias. */
    fun delete(path: String): Boolean {
        val file = File(path)
        val inside = runCatching { file.canonicalPath.startsWith(root.canonicalPath + File.separator) }.getOrDefault(false)
        return inside && file.delete()
    }
}
