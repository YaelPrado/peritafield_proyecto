package com.personal.peritafield.features.team.domain

/**
 * Código de invitación: `PF-XXXX-XXXX` (8 caracteres tras el prefijo "PF-").
 * La pantalla muestra el prefijo fijo y guarda solo los 8 caracteres ([sanitize]).
 */
object InviteCode {
    const val BODY_LENGTH = 8
    private const val PREFIX = "PF"

    /** Limpia lo que escribe o pega el usuario: mayúsculas, solo letras y números, sin el "PF-" inicial, máximo 8. */
    fun sanitize(raw: String): String {
        var s = raw.uppercase().filter { it.isLetterOrDigit() }
        if (s.length > BODY_LENGTH && s.startsWith(PREFIX)) s = s.drop(PREFIX.length)
        return s.take(BODY_LENGTH)
    }

    /** `PF-XXXX-XXXX` si el cuerpo está completo; null si falta algo. */
    fun normalize(raw: String): String? {
        val body = sanitize(raw)
        return if (body.length == BODY_LENGTH) format(body) else null
    }

    fun format(body: String): String = "$PREFIX-${body.take(4)}-${body.drop(4)}"
}
