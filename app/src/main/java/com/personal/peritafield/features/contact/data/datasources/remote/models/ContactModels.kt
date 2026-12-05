package com.personal.peritafield.features.contact.data.datasources.remote.models

import kotlinx.serialization.Serializable

@Serializable
data class ContactRequest(val subject: String? = null, val message: String)
