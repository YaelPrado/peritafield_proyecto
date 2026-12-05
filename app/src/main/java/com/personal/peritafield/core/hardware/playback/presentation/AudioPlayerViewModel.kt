package com.personal.peritafield.core.hardware.playback.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.peritafield.core.common.userMessage
import com.personal.peritafield.core.hardware.playback.domain.AudioPlaybackRepository
import com.personal.peritafield.core.hardware.playback.domain.PlaybackEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface PlayerUiState {
    data object Stopped : PlayerUiState
    data object Loading : PlayerUiState
    data class Playing(val positionMs: Long, val durationMs: Long) : PlayerUiState
    data class Error(val message: String) : PlayerUiState
}

/** Controla la reproducción de una nota de voz. Al destruirse el ViewModel se cancela y libera el reproductor. */
@HiltViewModel
class AudioPlayerViewModel @Inject constructor(
    private val playback: AudioPlaybackRepository,
) : ViewModel() {

    private val _state = MutableStateFlow<PlayerUiState>(PlayerUiState.Stopped)
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()
    private var job: Job? = null

    fun toggle(path: String?, remoteUrl: String?) {
        if (job?.isActive == true) stop() else start(path, remoteUrl)
    }

    private fun start(path: String?, remoteUrl: String?) {
        _state.value = PlayerUiState.Loading
        job = viewModelScope.launch {
            playback.play(path, remoteUrl)
                .catch { e -> _state.value = PlayerUiState.Error(e.userMessage()) }
                .collect { event ->
                    _state.value = when (event) {
                        PlaybackEvent.Preparing -> PlayerUiState.Loading
                        is PlaybackEvent.Playing -> PlayerUiState.Playing(event.positionMs, event.durationMs)
                        PlaybackEvent.Completed -> PlayerUiState.Stopped
                    }
                }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        _state.value = PlayerUiState.Stopped
    }
}
