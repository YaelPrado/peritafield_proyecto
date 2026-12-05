package com.personal.peritafield.core.hardware.microphone.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.personal.peritafield.core.di.MainDispatcher
import com.personal.peritafield.core.hardware.HardwareUnavailableException
import com.personal.peritafield.core.hardware.microphone.domain.model.SpeechError
import com.personal.peritafield.core.hardware.microphone.domain.model.SpeechEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn

class SpeechDataSource @Inject constructor(
    @ApplicationContext private val context: Context,
    @MainDispatcher private val main: CoroutineDispatcher,
) {
    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    /** SpeechRecognizer solo se puede usar desde el hilo principal, por eso el flowOn(main). */
    fun listen(languageTag: String): Flow<SpeechEvent> = callbackFlow {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            close(SecurityException("Permiso de micrófono no concedido"))
            return@callbackFlow
        }
        if (!isAvailable()) {
            close(HardwareUnavailableException("El dictado por voz no está disponible en este dispositivo"))
            return@callbackFlow
        }

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                trySend(SpeechEvent.Listening)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults.firstResult()?.let { trySend(SpeechEvent.Partial(it)) }
            }

            override fun onResults(results: Bundle?) {
                val text = results.firstResult()
                trySend(if (text.isNullOrBlank()) SpeechEvent.Failure(SpeechError.NoMatch) else SpeechEvent.Final(text))
                close()
            }

            override fun onError(error: Int) {
                trySend(SpeechEvent.Failure(error.toSpeechError()))
                close()
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)   // en campo puede no haber internet
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
        recognizer.startListening(intent)

        awaitClose {
            recognizer.cancel()
            recognizer.destroy()
        }
    }.flowOn(main)
}
