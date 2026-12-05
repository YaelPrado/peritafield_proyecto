package com.personal.peritafield.core.hardware.microphone.data

import com.personal.peritafield.core.hardware.microphone.domain.SpeechRepository
import com.personal.peritafield.core.hardware.microphone.domain.model.SpeechEvent
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SpeechRepositoryImpl @Inject constructor(
    private val dataSource: SpeechDataSource,
) : SpeechRepository {

    override fun isAvailable(): Boolean = dataSource.isAvailable()

    override fun listen(languageTag: String): Flow<SpeechEvent> = dataSource.listen(languageTag)
}
