package com.personal.peritafield.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Estado de la verificación de integridad (SHA-256) de un archivo. */
enum class IntegrityStatus { Unverified, Verifying, Intact, Mismatch, Error }

/** Etiqueta de integridad: sin verificar, verificando, íntegro, no coincide, error. Texto + icono + color. */
@Composable
fun IntegrityChip(status: IntegrityStatus, modifier: Modifier = Modifier) {
    when (status) {
        IntegrityStatus.Unverified ->
            LabelChip("Sin verificar", Icons.Filled.GppMaybe, Color(0xFFE8E4DC), Color(0xFF4A4038), modifier)
        IntegrityStatus.Verifying ->
            LabelChip("Verificando…", Icons.Filled.Schedule, Color(0xFFE0E7F3), Color(0xFF1F3A6B), modifier)
        IntegrityStatus.Intact ->
            LabelChip("Íntegro", Icons.Filled.CheckCircle, Color(0xFFE3F1E4), Color(0xFF1B5E20), modifier)
        IntegrityStatus.Mismatch ->
            LabelChip("No coincide", Icons.Filled.Report, Color(0xFFFADBD8), Color(0xFF8C1D18), modifier)
        IntegrityStatus.Error ->
            LabelChip("No se pudo verificar", Icons.Filled.ErrorOutline, Color(0xFFFFF1D6), Color(0xFF7A4A00), modifier)
    }
}
