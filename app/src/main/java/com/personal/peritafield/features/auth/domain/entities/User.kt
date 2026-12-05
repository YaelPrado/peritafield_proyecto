package com.personal.peritafield.features.auth.domain.entities

/** Rol del usuario; la API lo devuelve en `user.role`. */
enum class UserRole {
    /** Perito de campo: captura sin conexión, ve solo sus expedientes. */
    EXPERT,

    /** Supervisor / coordinador pericial: asigna analistas y concluye. Trabaja en línea. */
    SUPERVISOR,

    /** Analista forense: analiza lo que se le asignó. Trabaja en línea. */
    ANALYST;

    companion object {
        /** Un rol desconocido cae en el menos privilegiado. */
        fun parse(value: String?): UserRole =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: EXPERT
    }
}

/** [teamName]: equipo al que pertenece (un usuario pertenece a un solo equipo). */
data class User(
    val id: String,
    val name: String,
    val email: String,
    val role: UserRole = UserRole.EXPERT,
    val teamName: String? = null,
)
