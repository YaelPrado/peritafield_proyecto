package com.personal.peritafield.core.common

import java.util.UUID
import javax.inject.Inject

/**
 * UUID v4 en texto. Como la app genera el id, la API reconoce un reintento de sincronización
 * (mismo id) y devuelve lo ya guardado en vez de duplicarlo.
 */
class UuidIdGenerator @Inject constructor() : IdGenerator {
    override fun newId(): String = UUID.randomUUID().toString()
}
