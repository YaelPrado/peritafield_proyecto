package com.personal.peritafield.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.personal.peritafield.core.common.SyncState
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.cases.domain.entities.CaseStatus

/** Etiqueta base: icono + texto + color. El color nunca va solo. */
@Composable
fun LabelChip(
    text: String,
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelSmall)
        }
    }
}

/*     P Abierto / Cerrado / En análisis / Concluido */
@Composable
fun StatusChip(status: CaseStatus, modifier: Modifier = Modifier) {
    val (icon, container, content) = when (status) {
        CaseStatus.OPEN -> Triple(Icons.Filled.LockOpen, Color(0xFFE3F1E4), Color(0xFF1B5E20))
        CaseStatus.CLOSED -> Triple(Icons.Filled.Lock, Color(0xFFE8E4DC), Color(0xFF4A4038))
        CaseStatus.IN_ANALYSIS -> Triple(Icons.Filled.Science, Color(0xFFFFF1D6), Color(0xFF7A4A00))
        CaseStatus.CONCLUDED -> Triple(Icons.Filled.CheckCircle, Color(0xFFE0E7F3), Color(0xFF1F3A6B))
    }
    LabelChip(status.label(), icon, container, content, modifier)
}

/** Sincronizado / Pendiente / Sincronizando / Error. [isSyncing] solo aplica cuando hay una sincronización en curso. */
@Composable
fun SyncChip(state: SyncState, modifier: Modifier = Modifier, isSyncing: Boolean = false) {
    when {
        isSyncing && state != SyncState.SYNCED ->
            LabelChip("Sincronizando", Icons.Filled.CloudSync, Color(0xFFE0E7F3), Color(0xFF1F3A6B), modifier)
        state == SyncState.SYNCED ->
            LabelChip(state.label(), Icons.Filled.CloudDone, Color(0xFFE3F1E4), Color(0xFF1B5E20), modifier)
        state == SyncState.PENDING ->
            LabelChip(state.label(), Icons.Filled.Schedule, Color(0xFFFFF1D6), Color(0xFF7A4A00), modifier)
        else ->
            LabelChip(state.label(), Icons.Filled.ErrorOutline, Color(0xFFFADBD8), Color(0xFF8C1D18), modifier)
    }
}

/** Perito de campo / Supervisor / Analista forense. */
@Composable
fun RoleChip(role: UserRole, modifier: Modifier = Modifier) {
    val icon = when (role) {
        UserRole.EXPERT -> Icons.Filled.PhotoCamera
        UserRole.SUPERVISOR -> Icons.Filled.AdminPanelSettings
        UserRole.ANALYST -> Icons.Filled.Science
    }
    LabelChip(role.label(), icon, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, modifier)
}
