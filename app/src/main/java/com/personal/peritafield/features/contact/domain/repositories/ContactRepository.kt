package com.personal.peritafield.features.contact.domain.repositories

interface ContactRepository {
    /** Envía el mensaje de contacto a la API (POST /contact). Requiere red. [name] y [email] solo se mandan sin sesión. */
    suspend fun send(subject: String?, message: String, name: String? = null, email: String? = null): Result<Unit>
}
