package com.personal.peritafield.core.network

import com.personal.peritafield.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrl

object ApiUrls {
    /** Convierte una ruta del servidor ("/api/files/<id>") en URL completa. */
    fun absolute(path: String): String =
        BuildConfig.API_BASE_URL.toHttpUrl().resolve(path)?.toString() ?: path
}
