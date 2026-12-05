package com.personal.peritafield.core.common

/** Mensaje en español para mostrar al usuario. Las excepciones de dominio y de la API ya traen el suyo. */
fun Throwable.userMessage(): String = message?.takeIf { it.isNotBlank() } ?: "Ocurrió un error inesperado."
