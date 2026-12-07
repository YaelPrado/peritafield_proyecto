package com.personal.peritafield.features.contact.data.datasources.remote.models

import kotlinx.serialization.Serializable

@Serializable
data class ContactRequest(
    val subject: String? = null,
    val message: String,
    /** Solo sin sesión: con sesión la API toma nombre y correo de la cuenta. */
    val name: String? = null,
    val email: String? = null,
)
