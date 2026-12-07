package com.personal.peritafield.features.review.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.review.domain.entities.ReviewCase
import com.personal.peritafield.features.review.domain.entities.ReviewEvidence
import com.personal.peritafield.features.review.presentation.viewmodels.ReviewCaseDetailViewModel
import com.personal.peritafield.features.review.presentation.viewmodels.ReviewDetailUiState
import com.personal.peritafield.ui.components.CounterCard
import com.personal.peritafield.ui.components.ConfirmDialog
import com.personal.peritafield.ui.components.EmptyState
import com.personal.peritafield.ui.components.ErrorState
import com.personal.peritafield.ui.components.EvidenceThumbnail
import com.personal.peritafield.ui.components.LabelChip
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.NeedsInternetState
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton
import com.personal.peritafield.ui.components.SkeletonList
import com.personal.peritafield.ui.components.StatusChip
import com.personal.peritafield.ui.components.format
import kotlinx.coroutines.launch
import com.personal.peritafield.ui.components.formatDate
import com.personal.peritafield.ui.components.formatDateTime
import com.personal.peritafield.ui.components.label

/**
 * S-02/S-03/S-04 (supervisor) y A-02/A-05 (analista): detalle de un expediente.
 * Asignar analista, concluir y entregar resultados son hoja/diálogos de esta pantalla.
 */
@Composable
fun ReviewCaseDetailScreen(
    onBack: () -> Unit,
    onOpenEvidence: (String) -> Unit,
    onInviteAnalysts: () -> Unit,
    viewModel: ReviewCaseDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAssign by rememberSaveable { mutableStateOf(false) }
    var showConclude by rememberSaveable { mutableStateOf(false) }
    var showDeliver by rememberSaveable { mutableStateOf(false) }
    val case = state.case

    // Errores de acciones (asignar, concluir, entregar) con el expediente ya en pantalla.
    MessageEffect(state.error.takeIf { case != null }, snackbar, viewModel::errorShown)

    Scaffold(
        topBar = { PFTopBar(title = case?.folio ?: "Expediente", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val modifier = Modifier.padding(padding).fillMaxSize()
        when {
            state.isLoading && case == null -> SkeletonList(modifier)
            state.notFound -> EmptyState(
                icon = Icons.Filled.Folder,
                title = "No disponible",
                message = "Este expediente ya no está disponible.",
                modifier = modifier,
                actionLabel = "Volver",
                onAction = onBack,
            )
            case == null -> {
                if (state.offline) NeedsInternetState(onRetry = viewModel::load, modifier = modifier)
                else ErrorState(message = state.error ?: "No se pudo cargar el expediente.", onRetry = viewModel::load, modifier = modifier)
            }
            else -> CaseContent(
                state = state,
                case = case,
                modifier = modifier,
                onOpenEvidence = onOpenEvidence,
                onAssign = { showAssign = true },
                onConclude = { showConclude = true },
                onDeliver = { showDeliver = true },
            )
        }
    }

    if (case != null) {
        if (showAssign) {
            AssignSheet(
                state = state,
                onLoad = viewModel::loadAnalysts,
                onAssign = viewModel::assignAnalyst,
                onInvite = { showAssign = false; onInviteAnalysts() },
                onDone = {
                    showAssign = false
                    scope.launch { snackbar.showSnackbar("Analista asignado. Se le envió un aviso.") }
                },
                onDismiss = { showAssign = false },
            )
        }
        if (showConclude) {
            val pending = case.assignments.filter { !it.isDelivered }.map { it.analystName }
            ConfirmDialog(
                title = "Concluir expediente",
                message = "${case.folio} · ${case.title}\n\nAl concluir, el expediente queda en solo lectura para todos.",
                confirmLabel = "Concluir",
                onConfirm = { viewModel.concludeCase(); showConclude = false },
                onDismiss = { showConclude = false },
                irreversible = true,
                blockedReason = when {
                    case.assignments.isEmpty() -> "Asigna al menos un analista antes de concluir."
                    pending.isNotEmpty() -> "Faltan entregas de: ${pending.joinToString(", ")}."
                    else -> null
                },
                loading = state.isWorking,
            )
        }
        if (showDeliver) {
            val myId = state.user?.id
            val withResult = case.evidences.count { e -> e.analyses.any { it.analystId == myId } }
            val without = case.evidences.size - withResult
            ConfirmDialog(
                title = "Entregar resultados",
                message = buildString {
                    append("Resumen: $withResult indicio(s) con resultado y $without sin resultado.\n\n")
                    if (without > 0) append("$without indicios no tienen resultado. ¿Entregar de todos modos?\n\n")
                    append("Se avisará al supervisor. Después de entregar no podrás emitir más resultados.")
                },
                confirmLabel = "Entregar",
                onConfirm = { viewModel.deliverResults(); showDeliver = false },
                onDismiss = { showDeliver = false },
                loading = state.isWorking,
            )
        }
    }
}

@Composable
private fun CaseContent(
    state: ReviewDetailUiState,
    case: ReviewCase,
    modifier: Modifier,
    onOpenEvidence: (String) -> Unit,
    onAssign: () -> Unit,
    onConclude: () -> Unit,
    onDeliver: () -> Unit,
) {
    val isSupervisor = state.user?.role == UserRole.SUPERVISOR
    val myId = state.user?.id
    val delivered = case.assignments.count { it.isDelivered }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(case.folio, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    StatusChip(case.status)
                }
                Text(case.title, style = MaterialTheme.typography.headlineSmall)
                case.description?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text("Apertura: ${formatDateTime(case.openedAt)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                case.expertName?.let { Text("Perito responsable: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                case.closedAt?.let { Text("Cierre: ${formatDateTime(it)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                case.location?.let { Text("Ubicación: ${it.format()}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        item { StatusTimeline(case) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CounterCard(Icons.Filled.PhotoCamera, case.photoCount, "Fotografías", Modifier.weight(1f))
                CounterCard(Icons.Filled.Mic, case.audioCount, "Audios", Modifier.weight(1f))
                CounterCard(Icons.Filled.Folder, case.evidenceCount, "Indicios", Modifier.weight(1f))
            }
        }

        // ---- analistas (supervisor) / mi entrega (analista) ----
        item {
            if (isSupervisor) {
                Section("Analistas asignados") {
                    when {
                        case.assignments.isEmpty() -> Text(
                            if (case.status == CaseStatus.CLOSED) "Cerrado sin analistas. Asigna uno para iniciar el análisis."
                            else "Todavía no hay analistas asignados.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        else -> {
                            case.assignments.forEach { a ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                    Text(a.analystName, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    if (a.isDelivered) LabelChip("Entregó", Icons.Filled.CheckCircle, Color(0xFFE3F1E4), Color(0xFF1B5E20))
                                    else LabelChip("Asignado", Icons.Filled.Schedule, Color(0xFFFFF1D6), Color(0xFF7A4A00))
                                }
                            }
                            if (case.status == CaseStatus.IN_ANALYSIS) {
                                Text(
                                    if (case.allDelivered) "Todos entregaron. Ya puedes concluir el expediente."
                                    else "$delivered de ${case.assignments.size} analistas entregaron.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                val mine = case.assignments.firstOrNull { it.analystId == myId }
                Section("Estado de mi entrega") {
                    if (mine?.isDelivered == true) {
                        LabelChip("Entregado", Icons.Filled.CheckCircle, Color(0xFFE3F1E4), Color(0xFF1B5E20))
                        mine.deliveredAt?.let { Text("Entregaste el ${formatDateTime(it)}. Solo lectura.", style = MaterialTheme.typography.bodyMedium) }
                    } else {
                        LabelChip("Pendiente", Icons.Filled.Schedule, Color(0xFFFFF1D6), Color(0xFF7A4A00))
                        if (case.status == CaseStatus.CONCLUDED) Text("El expediente está concluido. Solo lectura.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        // ---- indicios ----
        item { Text("Indicios", style = MaterialTheme.typography.titleLarge) }
        if (case.evidences.isEmpty()) {
            item { Text("Este expediente no tiene indicios registrados.", style = MaterialTheme.typography.bodyMedium) }
        } else {
            items(case.evidences, key = { it.id }) { e ->
                EvidenceRow(index = case.evidences.indexOf(e) + 1, evidence = e, isSupervisor = isSupervisor, myId = myId, onClick = { onOpenEvidence(e.id) })
            }
        }

        // ---- acciones ----
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isSupervisor) {
                    when (case.status) {
                        CaseStatus.OPEN -> Text("En campo, el perito aún captura.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        CaseStatus.CONCLUDED -> Text("Expediente concluido. Solo lectura.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> Unit
                    }
                    if (state.canAssign) {
                        PrimaryButton(
                            text = if (case.assignments.isEmpty()) "Asignar analista" else "Asignar otro analista",
                            onClick = onAssign,
                            icon = Icons.Filled.Groups,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (case.status == CaseStatus.IN_ANALYSIS) {
                        SecondaryButton(text = "Concluir expediente", onClick = onConclude, modifier = Modifier.fillMaxWidth())
                    }
                } else if (state.canDeliver) {
                    PrimaryButton(text = "Entregar resultados", onClick = onDeliver, loading = state.isWorking, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

/** Línea de tiempo del estado: Abierto → Cerrado → En análisis → Concluido. */
@Composable
private fun StatusTimeline(case: ReviewCase) {
    val steps = listOf(
        CaseStatus.OPEN to formatDate(case.openedAt),
        CaseStatus.CLOSED to case.closedAt?.let { formatDate(it) },
        CaseStatus.IN_ANALYSIS to null,
        CaseStatus.CONCLUDED to null,
    )
    Section("Avance del expediente") {
        steps.forEach { (status, date) ->
            val reached = status.ordinal <= case.status.ordinal
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = if (reached) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                    contentDescription = if (reached) "Completado" else "Pendiente",
                    tint = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp),
                )
                Text(status.label(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                if (reached && date != null) Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EvidenceRow(index: Int, evidence: ReviewEvidence, isSupervisor: Boolean, myId: String?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            EvidenceThumbnail(evidence.photos.firstOrNull(), Modifier.size(64.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Indicio $index", style = MaterialTheme.typography.titleMedium)
                Text(formatDateTime(evidence.capturedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                evidence.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                }
                if (isSupervisor) {
                    Text(
                        if (evidence.analyses.isEmpty()) "Sin resultados" else "${evidence.analyses.size} resultado(s)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (evidence.analyses.any { it.analystId == myId }) {
                    LabelChip("Con resultado", Icons.Filled.CheckCircle, Color(0xFFE3F1E4), Color(0xFF1B5E20))
                } else {
                    LabelChip("Sin resultado", Icons.Filled.Schedule, Color(0xFFFFF1D6), Color(0xFF7A4A00))
                }
            }
        }
    }
}

/** S-03: hoja para elegir a qué analista del equipo asignar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignSheet(
    state: ReviewDetailUiState,
    onLoad: () -> Unit,
    onAssign: (String) -> Unit,
    onInvite: () -> Unit,
    onDone: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var requested by remember { mutableStateOf(false) }
    val assignedIds = state.case?.assignments?.map { it.analystId }.orEmpty().toSet()

    LaunchedEffect(Unit) { onLoad() }
    // Al terminar de asignar sin error: cerrar la hoja y avisar.
    LaunchedEffect(state.isWorking) {
        if (!state.isWorking && requested) {
            requested = false
            if (state.error == null) onDone()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Asignar analista", style = MaterialTheme.typography.titleLarge)
            when {
                !state.analystsLoaded -> CenteredLoadingBox()
                state.analysts.isEmpty() -> {
                    Text("Tu equipo aún no tiene analistas. Invítalos con un código.", style = MaterialTheme.typography.bodyMedium)
                    PrimaryButton(text = "Invitar analistas", onClick = onInvite, modifier = Modifier.fillMaxWidth())
                }
                else -> {
                    PFTextField(value = query, onValueChange = { query = it }, label = "Buscar analista")
                    val list = state.analysts.filter { query.isBlank() || it.name.contains(query, true) || it.email.contains(query, true) }
                    if (list.isEmpty()) Text("Sin resultados para \"${query.trim()}\".", style = MaterialTheme.typography.bodyMedium)
                    list.forEach { a ->
                        val already = a.id in assignedIds
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !already) { selectedId = a.id }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                if (selectedId == a.id) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = if (selectedId == a.id) "Seleccionado" else "No seleccionado",
                                tint = if (already) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(a.name, style = MaterialTheme.typography.bodyLarge)
                                Text(a.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (already) Text("Ya asignado", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                    }
                    PrimaryButton(
                        text = "Asignar",
                        onClick = { selectedId?.let { requested = true; onAssign(it) } },
                        enabled = selectedId != null,
                        loading = state.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Cancelar") }
        }
    }
}

@Composable
private fun CenteredLoadingBox() {
    Column(modifier = Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.material3.CircularProgressIndicator()
    }
}
