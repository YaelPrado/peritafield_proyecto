package com.personal.peritafield.core.hardware.playback.data

import com.personal.peritafield.core.hardware.playback.domain.AudioPlaybackRepository
import com.personal.peritafield.core.hardware.playback.domain.PlaybackEvent
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class AudioPlaybackRepositoryImpl @Inject constructor(
    private val dataSource: AudioPlaybackDataSource,
) : AudioPlaybackRepository {
    override fun play(path: String?, remoteUrl: String?): Flow<PlaybackEvent> = dataSource.play(path, remoteUrl)
}
