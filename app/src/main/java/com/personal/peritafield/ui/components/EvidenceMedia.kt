package com.personal.peritafield.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.personal.peritafield.core.hardware.playback.presentation.AudioPlayerViewModel
import com.personal.peritafield.core.hardware.playback.presentation.PlayerUiState
import com.personal.peritafield.core.network.ApiUrls
import com.personal.peritafield.features.evidences.domain.entities.EvidenceAudio
import com.personal.peritafield.features.evidences.domain.entities.EvidencePhoto
import java.io.File

/** Lo que se le pasa a Coil: el archivo local si existe; si no, la URL del servidor (el ImageLoader de la app agrega el token). */
fun EvidencePhoto.coilModel(): Any? = localPath?.let { File(it) } ?: remoteUrl?.let { ApiUrls.absolute(it) }

/**
 * Galería de fotos de un indicio: paginador horizontal con contador "1/N".
 * Tocar una foto abre el visor de pantalla completa (C-06).
 */
@Composable
fun PhotoGallery(photos: List<EvidencePhoto>, modifier: Modifier = Modifier) {
    if (photos.isEmpty()) {
        Box(
            modifier = modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text("Sin fotografías", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val pagerState = rememberPagerState(pageCount = { photos.size })
    var viewerIndex by rememberSaveable { mutableStateOf<Int?>(null) }

    Box(
        modifier = modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            PhotoImage(
                photo = photos[page],
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clickable(onClickLabel = "Ver foto completa") { viewerIndex = page },
            )
        }
        CounterPill(
            text = "${pagerState.currentPage + 1}/${photos.size}",
            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
        )
    }

    viewerIndex?.let { start ->
        PhotoViewerDialog(photos = photos, initialPage = start.coerceIn(0, photos.size - 1), onDismiss = { viewerIndex = null })
    }
}

/** Reproductor de la nota de voz de un indicio (local o del servidor). Se detiene al salir. */
@Composable
fun AudioPlayerBar(audio: EvidenceAudio, modifier: Modifier = Modifier) {
    val viewModel: AudioPlayerViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    DisposableEffect(audio.localPath, audio.remoteUrl) { onDispose { viewModel.stop() } }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val current = state
            IconButton(
                onClick = { viewModel.toggle(audio.localPath, audio.remoteUrl) },
                modifier = Modifier.size(48.dp),
            ) {
                when (current) {
                    PlayerUiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    is PlayerUiState.Playing -> Icon(Icons.Filled.Stop, contentDescription = "Detener audio")
                    is PlayerUiState.Error -> Icon(Icons.Filled.Refresh, contentDescription = "Reintentar audio")
                    PlayerUiState.Stopped -> Icon(Icons.Filled.PlayArrow, contentDescription = "Reproducir audio")
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                when (current) {
                    PlayerUiState.Stopped -> {
                        Text("Nota de voz", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            formatDuration(audio.durationMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    PlayerUiState.Loading -> Text("Cargando audio…", style = MaterialTheme.typography.bodyMedium)
                    is PlayerUiState.Playing -> {
                        val total = if (current.durationMs > 0) current.durationMs else audio.durationMs
                        val fraction = if (total > 0) (current.positionMs.toFloat() / total).coerceIn(0f, 1f) else 0f
                        LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                        Text(
                            "${formatDuration(current.positionMs)} / ${formatDuration(total)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is PlayerUiState.Error -> {
                        Text(current.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                        Text(
                            "Toca para reintentar",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Miniatura cuadrada de un indicio (primera foto); sin foto, un icono. Pensada para listas. */
@Composable
fun EvidenceThumbnail(photo: EvidencePhoto?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (photo == null) {
            Icon(Icons.Filled.Image, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
        } else {
            SubcomposeAsyncImage(
                model = photo.coilModel(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                },
                error = {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.BrokenImage, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }
                },
            )
        }
    }
}

@Composable
private fun CounterPill(text: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.65f), contentColor = Color.White) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
    }
}

/** Imagen con estados: cargando, error (icono de imagen rota y Reintentar) y contenido. */
@Composable
private fun PhotoImage(photo: EvidencePhoto, contentScale: ContentScale, modifier: Modifier = Modifier) {
    var attempt by remember(photo.id) { mutableIntStateOf(0) }
    key(attempt) {
        SubcomposeAsyncImage(
            model = photo.coilModel(),
            contentDescription = "Fotografía del indicio",
            modifier = modifier,
            contentScale = contentScale,
            loading = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            },
            error = {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.BrokenImage, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.outline)
                    Text(
                        "No se pudo cargar la foto. Si solo está en el servidor, necesitas conexión.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = { attempt++ }) { Text("Reintentar") }
                }
            },
        )
    }
}

/** C-06 · Visor de foto de pantalla completa: zoom con pellizco o doble toque, contador y cerrar. */
@Composable
private fun PhotoViewerDialog(photos: List<EvidencePhoto>, initialPage: Int, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { photos.size })
        var zoomed by remember { mutableStateOf(false) }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(state = pagerState, userScrollEnabled = !zoomed, modifier = Modifier.fillMaxSize()) { page ->
                ZoomableBox(onZoomChange = { zoomed = it }) {
                    PhotoImage(photo = photos[page], contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                }
            }
            Row(
                modifier = Modifier.align(Alignment.TopStart).fillMaxWidth().systemBarsPadding().padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CounterPill("${pagerState.currentPage + 1}/${photos.size}")
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar visor", tint = Color.White)
                }
            }
        }
    }
}

/** Contenedor con zoom (1x a 5x) por pellizco y doble toque; con zoom 1x deja pasar el gesto al paginador. */
@Composable
private fun ZoomableBox(onZoomChange: (Boolean) -> Unit, content: @Composable () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }

    fun clamp(value: Offset, forScale: Float): Offset {
        val maxX = size.width * (forScale - 1f) / 2f
        val maxY = size.height * (forScale - 1f) / 2f
        return Offset(value.x.coerceIn(-maxX, maxX), value.y.coerceIn(-maxY, maxY))
    }

    LaunchedEffect(scale) { onZoomChange(scale > 1f) }
    DisposableEffect(Unit) { onDispose { onZoomChange(false) } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = {
                    if (scale > 1f) {
                        scale = 1f
                        offset = Offset.Zero
                    } else {
                        scale = 2.5f
                    }
                })
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoom = event.calculateZoom()
                        val pan = event.calculatePan()
                        val multiTouch = event.changes.count { it.pressed } > 1
                        if (multiTouch || scale > 1f) {
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            offset = if (newScale == 1f) Offset.Zero else clamp(offset + pan, newScale)
                            scale = newScale
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        Box(
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = offset.x
                translationY = offset.y
            },
        ) { content() }
    }
}
