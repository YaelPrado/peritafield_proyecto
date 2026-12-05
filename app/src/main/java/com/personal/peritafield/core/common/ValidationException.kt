package com.personal.peritafield.core.common

/** Dato inválido capturado por el usuario. [field] dice qué campo marcar en la pantalla. */
class ValidationException(val field: String, message: String) : Exception(message)

/** No hay sesión iniciada (o ya no es válida). */
class NotAuthenticatedException : Exception("Inicia sesión para continuar.")
