package com.personal.peritafield.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Estado vacío: icono, mensaje y acción sugerida (opcional). */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.outline)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (actionLabel != null && onAction != null) PrimaryButton(text = actionLabel, onClick = onAction)
    }
}

/** Estado de error: mensaje, causa breve y botón Reintentar. Úsalo también para "Este rol necesita internet". */
@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Algo salió mal",
    icon: ImageVector = Icons.Filled.ErrorOutline,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.error)
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(message, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        PrimaryButton(text = "Reintentar", onClick = onRetry, icon = Icons.Filled.Refresh)
    }
}

/** Error por falta de internet para supervisor y analista ("Este rol necesita internet"). */
@Composable
fun NeedsInternetState(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    ErrorState(
        message = "Conéctate a internet para ver esta información.",
        onRetry = onRetry,
        modifier = modifier,
        title = "Este rol necesita internet",
        icon = Icons.Filled.CloudOff,
    )
}

/** Esqueleto de carga para lista de tarjetas. */
@Composable
fun SkeletonList(modifier: Modifier = Modifier, count: Int = 4, itemHeight: Int = 88) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.4f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "alpha",
    )
    Column(modifier = modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) {
            Box(
                modifier = Modifier.fillMaxWidth().height(itemHeight.dp).alpha(alpha)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)),
            )
        }
    }
}

/** Indicador centrado para cargas cortas. */
@Composable
fun CenteredLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
}

enum class BannerKind { Offline, Pending, Syncing, Success, Error }

/** Banner de conexión / sincronización: sin conexión, con pendientes, sincronizando, éxito o error. */
@Composable
fun ConnectionBanner(
    message: String,
    kind: BannerKind,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val (icon, container, content) = when (kind) {
        BannerKind.Offline -> Triple(Icons.Filled.CloudOff, Color(0xFFE8E4DC), Color(0xFF4A4038))
        BannerKind.Pending -> Triple(Icons.Filled.Schedule, Color(0xFFFFF1D6), Color(0xFF7A4A00))
        BannerKind.Syncing -> Triple(Icons.Filled.CloudSync, Color(0xFFE0E7F3), Color(0xFF1F3A6B))
        BannerKind.Success -> Triple(Icons.Filled.CheckCircle, Color(0xFFE3F1E4), Color(0xFF1B5E20))
        BannerKind.Error -> Triple(Icons.Filled.ErrorOutline, Color(0xFFFADBD8), Color(0xFF8C1D18))
    }
    Surface(modifier = modifier.fillMaxWidth(), color = container, contentColor = content) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (kind == BannerKind.Syncing) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = content)
            else Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            if (actionLabel != null && onAction != null) {
                TextButton(onClick = onAction) { Text(actionLabel, color = content) }
            }
        }
    }
}

/** Muestra un mensaje de una sola vez en el Snackbar y avisa al ViewModel (messageShown / errorShown). */
@Composable
fun MessageEffect(message: String?, snackbar: SnackbarHostState, onShown: () -> Unit) {
    LaunchedEffect(message) {
        if (message != null) {
            snackbar.showSnackbar(message)
            onShown()
        }
    }
}
