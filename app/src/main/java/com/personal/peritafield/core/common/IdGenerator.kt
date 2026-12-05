package com.personal.peritafield.core.common

/** Genera los identificadores de expedientes, indicios y archivos. Los crea la app (no la base de datos). */
interface IdGenerator {
    fun newId(): String
}
