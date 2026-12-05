package com.personal.peritafield.core.hardware.microphone.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.personal.peritafield.core.hardware.HardwareUnavailableException
import com.personal.peritafield.core.storage.EvidenceFileStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * MediaRecorder: AAC dentro de MPEG-4 (.m4a, audio/mp4), formato que acepta la API.
 * Importante: Android corta el micrófono si la app pasa a segundo plano sin un servicio en primer plano.
 * El ViewModel que grabe debe llamar a cancel() o stop() en onCleared / al salir de la pantalla.
 */
@Singleton
class AudioRecorderDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storage: EvidenceFileStorage,
) {
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    fun isAvailable(): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)

    fun elapsedMs(): Long = if (_isRecording.value) SystemClock.elapsedRealtime() - startedAt else 0L

    fun start() {
        if (!isAvailable()) throw HardwareUnavailableException("Este dispositivo no tiene micrófono")
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            throw SecurityException("Permiso de micrófono no concedido")
        }
        check(!_isRecording.value) { "Ya hay una grabación en curso" }

        val target = storage.newAudioFile()
        val newRecorder = createRecorder()
        try {
            newRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioChannels(1)
                setAudioSamplingRate(44_100)
                setAudioEncodingBitRate(96_000)
                setOutputFile(target.absolutePath)
                prepare()
                start()
            }
        } catch (e: Exception) {
            newRecorder.release()
            target.delete()
            throw e
        }
        recorder = newRecorder
        file = target
        startedAt = SystemClock.elapsedRealtime()
        _isRecording.value = true
    }

    /** Devuelve el archivo y la duración medida. */
    fun stop(): Pair<File, Long> {
        val active = recorder ?: throw IllegalStateException("No hay una grabación en curso")
        val target = checkNotNull(file)
        val duration = elapsedMs()
        try {
            active.stop()
        } catch (e: RuntimeException) {
            // MediaRecorder lanza RuntimeException si se detiene casi de inmediato (no hay audio).
            target.delete()
            throw IllegalStateException("La grabación fue demasiado corta")
        } finally {
            active.release()
            reset()
        }
        return target to duration
    }

    fun cancel() {
        recorder?.let {
            runCatching { it.stop() }
            it.release()
        }
        file?.delete()
        reset()
    }

    private fun reset() {
        recorder = null
        file = null
        _isRecording.value = false
    }

    private fun createRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
}
