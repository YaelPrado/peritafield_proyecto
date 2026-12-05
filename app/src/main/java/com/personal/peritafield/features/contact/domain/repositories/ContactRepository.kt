package com.personal.peritafield.features.contact.domain.repositories

interface ContactRepository {
    /** Envía el mensaje de contacto a la API (POST /contact). Requiere red. */
    suspend fun send(subject: String?, message: String): Result<Unit>
}
