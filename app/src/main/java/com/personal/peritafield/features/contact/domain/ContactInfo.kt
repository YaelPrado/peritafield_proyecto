package com.personal.peritafield.features.contact.domain

/**
 * Pantalla de Contacto estática (decisión propuesta en el README §13.4): los datos se muestran y se abren con intents.
 * Cambia estos valores por los reales del equipo.
 */
object ContactInfo {
    const val TEAM = "Hanna Guadalupe Aguilar Lopez · Yael Alejandro Prado Lara"
    const val EMAIL = "contacto@peritafield.example"   // TODO: correo real
    const val PHONE = "+520000000000"                  // TODO: teléfono real

    /** Para Intent.ACTION_SENDTO / ACTION_DIAL. */
    const val EMAIL_URI = "mailto:$EMAIL"
    const val PHONE_URI = "tel:$PHONE"
}
