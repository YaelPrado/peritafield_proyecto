package com.personal.peritafield.core.network

/**
 * Mensajes en español por código de error de la API (guía de pantallas, sección 8).
 * La app decide por `code`; el texto del servidor solo se usa si el código no está aquí.
 * TOKEN_EXPIRED no se muestra nunca: el Authenticator renueva la sesión en silencio.
 */
object ApiMessages {
    private val byCode = mapOf(
        "INVALID_CREDENTIALS" to "Correo o contraseña incorrectos.",
        "TOO_MANY_ATTEMPTS" to "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.",
        "EMAIL_IN_USE" to "Ese correo ya está registrado.",
        "INVALID_DATA" to "Revisa los datos marcados.",
        "INVITE_INVALID" to "Ese código no existe. Revísalo con tu supervisor.",
        "INVITE_EXPIRED" to "Este código venció. Pide uno nuevo a tu supervisor.",
        "INVITE_REVOKED" to "Este código ya no está activo. Pide uno nuevo a tu supervisor.",
        "INVITE_EXHAUSTED" to "Este código ya no tiene lugares disponibles.",
        "NOT_IN_TEAM" to "Ya no formas parte de un equipo. Pide un código de invitación nuevo.",
        "INVALID_TOKEN" to "Tu sesión terminó. Inicia sesión de nuevo.",
        "INVALID_REFRESH" to "Tu sesión terminó. Inicia sesión de nuevo.",
        "SESSION_CLOSED" to "Tu sesión terminó. Inicia sesión de nuevo.",
        "NOT_AUTHENTICATED" to "Tu sesión terminó. Inicia sesión de nuevo.",
        "CASE_NOT_FOUND" to "Este expediente ya no está disponible.",
        "FILE_NOT_FOUND" to "No se encontró el archivo.",
        "CASE_CLOSED" to "Este expediente ya está cerrado y no admite indicios nuevos.",
        "FOLIO_IN_USE" to "Ese folio ya existe. Deja que se genere automáticamente o usa otro.",
        "ID_IN_USE" to "Conflicto al sincronizar. Se reintentará.",
        "FILE_TOO_LARGE" to "El archivo es demasiado grande.",
        "UNSUPPORTED_FILE_TYPE" to "Formato de archivo no admitido.",
        "TOO_MANY_FILES" to "Alcanzaste el máximo de fotos por indicio.",
        "HASH_MISMATCH" to "El archivo no llegó íntegro. Se reintentará la subida.",
        "FORBIDDEN" to "No tienes permiso para esta acción.",
        "INVALID_STATE" to "Esta acción ya no es posible en el estado actual del expediente.",
        "INTERNAL_ERROR" to "Algo salió mal en el servidor. Inténtalo de nuevo.",
    )

    fun forCode(code: String): String? = byCode[code]
}
