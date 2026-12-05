package com.personal.peritafield.core.hardware.orientation.domain.model

/** Rumbo hacia donde apunta la parte trasera del teléfono (la cámara). 0° = norte magnético, crece hacia el este. */
data class HeadingModel(
    val degrees: Float,
    val cardinal: CardinalDirection = CardinalDirection.fromDegrees(degrees),
)
