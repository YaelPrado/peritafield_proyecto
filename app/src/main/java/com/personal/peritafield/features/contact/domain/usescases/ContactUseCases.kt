package com.personal.peritafield.features.contact.domain.usescases

import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.contact.domain.repositories.ContactRepository
import javax.inject.Inject

const val CONTACT_SUBJECT_MAX = 100
const val CONTACT_MESSAGE_MAX = 2000

class SendContactMessageUseCase @Inject constructor(private val repository: ContactRepository) {
    suspend operator fun invoke(subject: String, message: String): Result<Unit> {
        val cleanSubject = subject.trim().takeIf { it.isNotEmpty() }
        val cleanMessage = message.trim()
        if (cleanSubject != null && cleanSubject.length > CONTACT_SUBJECT_MAX) {
            return Result.failure(ValidationException("subject", "El asunto admite máximo $CONTACT_SUBJECT_MAX caracteres."))
        }
        if (cleanMessage.isEmpty()) return Result.failure(ValidationException("message", "Escribe tu mensaje."))
        if (cleanMessage.length > CONTACT_MESSAGE_MAX) {
            return Result.failure(ValidationException("message", "El mensaje admite máximo $CONTACT_MESSAGE_MAX caracteres."))
        }
        return repository.send(cleanSubject, cleanMessage)
    }
}
