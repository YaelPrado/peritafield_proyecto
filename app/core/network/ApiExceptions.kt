package com.personal.peritafield.core.network

/** Error que devuelve la API: { "error": { "code", "message" } }. [code] es estable (por ejemplo FOLIO_IN_USE). */
class ApiException(val code: String, message: String, val httpStatus: Int) : Exception(message)

/** No se pudo llegar al servidor (sin internet, tiempo agotado, servidor caído). */
class NoConnectionException : Exception("Sin conexión con el servidor. Tus datos siguen guardados en el teléfono.")
