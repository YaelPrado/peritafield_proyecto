package com.personal.peritafield.features.contact.data.datasources.remote.api

import com.personal.peritafield.features.contact.data.datasources.remote.models.ContactRequest
import retrofit2.http.Body
import retrofit2.http.POST

interface ContactApi {
    /** Funciona con o sin sesión: si hay token, el servidor asocia el mensaje al usuario. */
    @POST("contact")
    suspend fun send(@Body body: ContactRequest)
}
