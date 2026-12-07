package com.personal.peritafield.features.contact.domain.usescases

import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.contact.domain.repositories.ContactRepository
import javax.inject.Inject

const val CONTACT_NAME_MAX = 80
const val CONTACT_SUBJECT_MAX = 100
const val CONTACT_MESSAGE_MAX = 2000

private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

class SendContactMessageUseCase @Inject constructor(private val repository: ContactRepository) {
    /**
     * Con sesión ([signedIn] = true) la API toma nombre y correo de la cuenta: no se piden ni se envían.
     * Sin sesión el nombre (máx. 80) y un correo válido son obligatorios, para que el equipo pueda responder.
     */
    suspend operator fun invoke(
        subject: String,
        message: String,
        signedIn: Boolean = true,
        name: String = "",
        email: String = "",
    ): Result<Unit> {
        var cleanName: String? = null
        var cleanEmail: String? = null
        if (!signedIn) {
            cleanName = name.trim()
            cleanEmail = email.trim()
            if (cleanName.isEmpty()) return Result.failure(ValidationException("name", "Escribe tu nombre."))
            if (cleanName.length > CONTACT_NAME_MAX) {
                return Result.failure(ValidationException("name", "El nombre admite máximo $CONTACT_NAME_MAX caracteres."))
            }
            if (!EMAIL_REGEX.matches(cleanEmail)) {
                return Result.failure(ValidationException("email", "Escribe un correo válido para poder responderte."))
            }
        }
        val cleanSubject = subject.trim().takeIf { it.isNotEmpty() }
        val cleanMessage = message.trim()
        if (cleanSubject != null && cleanSubject.length > CONTACT_SUBJECT_MAX) {
            return Result.failure(ValidationException("subject", "El asunto admite máximo $CONTACT_SUBJECT_MAX caracteres."))
        }
        if (cleanMessage.isEmpty()) return Result.failure(ValidationException("message", "Escribe tu mensaje."))
        if (cleanMessage.length > CONTACT_MESSAGE_MAX) {
            return Result.failure(ValidationException("message", "El mensaje admite máximo $CONTACT_MESSAGE_MAX caracteres."))
        }
        return repository.send(cleanSubject, cleanMessage, cleanName, cleanEmail)
    }
}
