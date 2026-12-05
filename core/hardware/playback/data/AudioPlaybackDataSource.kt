package com.personal.peritafield.core.hardware.playback.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.personal.peritafield.core.hardware.HardwareUnavailableException
import com.personal.peritafield.core.hardware.playback.domain.PlaybackEvent
import com.personal.peritafield.core.network.ApiUrls
import com.personal.peritafield.core.network.TokenProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** MediaPlayer envuelto en un flujo: al dejar de recolectar, se detiene y se libera. */
class AudioPlaybackDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tokens: TokenProvider,
) {
    fun play(path: String?, remoteUrl: String?): Flow<PlaybackEvent> = callbackFlow {
        val player = MediaPlayer()
        var poll: Job? = null
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build(),
            )
            when {
                path != null -> player.setDataSource(path)
                remoteUrl != null -> {
                    val headers = tokens.accessToken()?.let { mapOf("Authorization" to "Bearer $it") }.orEmpty()
                    player.setDataSource(context, Uri.parse(ApiUrls.absolute(remoteUrl)), headers)
                }
                else -> throw HardwareUnavailableException("No hay audio para reproducir.")
            }
            player.setOnPreparedListener { p ->
                p.start()
                trySend(PlaybackEvent.Playing(0, p.duration.toLong()))
                poll = launch {
                    while (isActive) {
                        delay(200)
                        trySend(PlaybackEvent.Playing(p.currentPosition.toLong(), p.duration.toLong()))
                    }
                }
            }
            player.setOnCompletionListener {
                trySend(PlaybackEvent.Completed)
                close()
            }
            player.setOnErrorListener { _, _, _ ->
                close(IOException("No se pudo reproducir el audio."))
                true
            }
            trySend(PlaybackEvent.Preparing)
            player.prepareAsync()
        } catch (e: Throwable) {
            close(e)
        }
        awaitClose {
            poll?.cancel()
            runCatching { player.stop() }
            player.release()
        }
    }
}
