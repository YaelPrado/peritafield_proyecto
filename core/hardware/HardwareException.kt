package com.personal.peritafield.core.hardware

/** El dispositivo no tiene el componente (o está apagado, por ejemplo la ubicación del sistema). */
class HardwareUnavailableException(message: String) : Exception(message)
