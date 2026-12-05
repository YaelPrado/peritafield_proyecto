package com.personal.peritafield.features.notifications.data.datasources.remote.models

import kotlinx.serialization.Serializable

@Serializable
data class RegisterDeviceRequest(val token: String, val platform: String = "ANDROID")
