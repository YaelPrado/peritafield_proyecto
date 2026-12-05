package com.personal.peritafield.core.hardware.microphone.data

import android.os.Bundle
import android.speech.SpeechRecognizer
import com.personal.peritafield.core.hardware.microphone.domain.model.AudioRecordingModel
import com.personal.peritafield.core.hardware.microphone.domain.model.SpeechError
import java.io.File

fun File.toRecordingModel(durationMs: Long): AudioRecordingModel =
    AudioRecordingModel(path = absolutePath, durationMs = durationMs, sizeBytes = length())

fun Bundle?.firstResult(): String? =
    this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()

fun Int.toSpeechError(): SpeechError = when (this) {
    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechError.NoPermission
    SpeechRecognizer.ERROR_NO_MATCH -> SpeechError.NoMatch
    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechError.Timeout
    SpeechRecognizer.ERROR_NETWORK,
    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechError.Network
    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> SpeechError.Busy
    else -> SpeechError.Unknown
}
