package com.personal.peritafield.features.notifications.data.datasources.remote.api

import com.personal.peritafield.features.notifications.data.datasources.remote.models.RegisterDeviceRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.POST
import retrofit2.http.Path

interface DevicesApi {
    @POST("devices")
    suspend fun register(@Body body: RegisterDeviceRequest)

    @DELETE("devices/{token}")
    suspend fun unregister(@Path("token", encoded = false) token: String)
}
