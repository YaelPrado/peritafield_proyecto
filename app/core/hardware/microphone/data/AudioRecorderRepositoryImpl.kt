package com.personal.peritafield.core.hardware.microphone.data

import com.personal.peritafield.core.common.runCatchingCancellable
import com.personal.peritafield.core.di.IoDispatcher
import com.personal.peritafield.core.hardware.microphone.domain.AudioRecorderRepository
import com.personal.peritafield.core.hardware.microphone.domain.model.AudioRecordingModel
import com.personal.peritafield.core.storage.EvidenceFileStorage
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

class AudioRecorderRepositoryImpl @Inject constructor(
    private val dataSource: AudioRecorderDataSource,
    private val storage: EvidenceFileStorage,
    @IoDispatcher private val io: CoroutineDispatcher,
) : AudioRecorderRepository {

    override val isRecording: StateFlow<Boolean> = dataSource.isRecording

    override fun isMicrophoneAvailable(): Boolean = dataSource.isAvailable()

    override fun start(): Result<Unit> = runCatchingCancellable { dataSource.start() }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun elapsedMs(): Flow<Long> = isRecording.flatMapLatest { recording ->
        if (recording) {
            flow {
                while (true) {
                    emit(dataSource.elapsedMs())
                    delay(TICK_MS)
                }
            }
        } else {
            flowOf(0L)
        }
    }

    override suspend fun stop(): Result<AudioRecordingModel> = runCatchingCancellable {
        withContext(io) {
            val (file, duration) = dataSource.stop()
            file.toRecordingModel(duration)
        }
    }

    override suspend fun cancel() {
        withContext(io) { dataSource.cancel() }
    }

    override suspend fun delete(path: String) {
        withContext(io) { storage.delete(path) }
    }

    private companion object {
        const val TICK_MS = 250L
    }
}
