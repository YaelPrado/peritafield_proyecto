package com.personal.peritafield.core.common

import java.time.Instant
import java.time.OffsetDateTime

/** Fechas ISO 8601 de la API ⇄ epoch en milisegundos. */
object Iso {
    fun parse(value: String): Long = OffsetDateTime.parse(value).toInstant().toEpochMilli()
    fun format(epochMs: Long): String = Instant.ofEpochMilli(epochMs).toString()
}
