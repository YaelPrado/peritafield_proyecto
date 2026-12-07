package com.personal.peritafield.features.review.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.cases.domain.entities.CaseStatus
import com.personal.peritafield.features.review.domain.entities.ReviewCase
import com.personal.peritafield.features.review.domain.entities.ReviewFilter
import com.personal.peritafield.features.review.presentation.viewmodels.ReviewCasesViewModel
import com.personal.peritafield.features.review.presentation.viewmodels.ReviewHomeViewModel
import com.personal.peritafield.ui.components.CounterCard
import com.personal.peritafield.ui.components.EmptyState
import com.personal.peritafield.ui.components.ErrorState
import com.personal.peritafield.ui.components.LabelChip
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.NeedsInternetState
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.RoleHeader
import com.personal.peritafield.ui.components.SkeletonList
import com.personal.peritafield.ui.components.StatusChip
import com.personal.peritafield.ui.components.formatDate
import androidx.compose.ui.graphics.Color

/** Filtro local del analista (el ReviewFilter existente es del supervisor). */
private enum class AnalystFilter(val label: String) {
    PENDING("Pendientes"), DELIVERED("Entregados"), ALL("Todos")
}

private fun ReviewCase.myAssignment(userId: String?) = assignments.firstOrNull { it.analystId == userId }
private fun ReviewCase.deliveredBy(userId: String?) = myAssignment(userId)?.isDelivered == true

private fun ReviewFilter.label() = when (this) {
    ReviewFilter.ALL -> "Todos"
    ReviewFilter.PENDING_ASSIGNMENT -> "Por asignar"
    ReviewFilter.IN_ANALYSIS -> "En análisis"
    ReviewFilter.CONCLUDED -> "Concluidos"
}

/**
 * S-01 (supervisor) y A-01 (analista): lista de expedientes. Una sola pantalla, comportamiento por rol.
 * Necesita internet: sin conexión se muestra "Este rol necesita internet".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewCasesScreen(
    onOpenCase: (String) -> Unit,
    onAccount: () -> Unit,
    viewModel: ReviewCasesViewModel = hiltViewModel(),
    homeViewModel: ReviewHomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user by homeViewModel.user.collectAsStateWithLifecycle(initialValue = null)
    val isSupervisor = user?.role == UserRole.SUPERVISOR
    var analystFilter by rememberSaveable { mutableStateOf(AnalystFilter.PENDING) }
    val snackbar = remember { SnackbarHostState() }

    // Error al refrescar con datos ya en pantalla: aviso breve (sin tirar la lista).
    MessageEffect(state.error.takeIf { state.all.isNotEmpty() }, snackbar, viewModel::errorShown)

    val visible = if (isSupervisor) state.visible else state.visible.filter {
        when (analystFilter) {
            AnalystFilter.PENDING -> !it.deliveredBy(user?.id)
            AnalystFilter.DELIVERED -> it.deliveredBy(user?.id)
            AnalystFilter.ALL -> true
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            user?.let { u ->
                RoleHeader(
                    name = u.name,
                    role = u.role,
                    teamName = u.teamName,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    trailing = {
                        IconButton(onClick = onAccount) { Icon(Icons.Filled.AccountCircle, contentDescription = "Cuenta") }
                    },
                )
            }
            when {
                state.isLoading && state.all.isEmpty() -> SkeletonList()
                state.error != null && state.all.isEmpty() ->
                    if (state.offline) NeedsInternetState(onRetry = viewModel::refresh)
                    else ErrorState(message = state.error.orEmpty(), onRetry = viewModel::refresh)
                state.all.isEmpty() -> EmptyState(
                    icon = Icons.Filled.Folder,
                    title = if (isSupervisor) "Sin expedientes" else "Sin asignaciones",
                    message = if (isSupervisor) "Aún no hay expedientes de los peritos."
                    else "No tienes expedientes asignados. Te avisaremos cuando el supervisor te asigne uno.",
                )
                else -> PullToRefreshBox(
                    isRefreshing = state.isLoading,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Counters(state.all, isSupervisor, user)
                        PFTextField(
                            value = state.query,
                            onValueChange = viewModel::onQueryChange,
                            label = "Buscar por folio o título",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            trailingIcon = if (state.query.isNotEmpty()) ({
                                IconButton(onClick = { viewModel.onQueryChange("") }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Borrar búsqueda")
                                }
                            }) else null,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isSupervisor) {
                                ReviewFilter.entries.forEach { f ->
                                    FilterChip(selected = state.filter == f, onClick = { viewModel.selectFilter(f) }, label = { Text(f.label()) })
                                }
                            } else {
                                AnalystFilter.entries.forEach { f ->
                                    FilterChip(selected = analystFilter == f, onClick = { analystFilter = f }, label = { Text(f.label) })
                                }
                            }
                        }
                        if (visible.isEmpty()) {
                            EmptyState(
                                icon = Icons.Filled.SearchOff,
                                title = if (state.query.isNotBlank()) "Sin resultados" else "Nada por aquí",
                                message = if (state.query.isNotBlank()) "No hay expedientes con \"${state.query.trim()}\"."
                                else "No hay expedientes en este filtro.",
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(visible, key = { it.id }) { c ->
                                    ReviewCaseCard(c, isSupervisor, user, onClick = { onOpenCase(c.id) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Counters(all: List<ReviewCase>, isSupervisor: Boolean, user: User?) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (isSupervisor) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CounterCard(Icons.Filled.Inbox, all.count { it.status == CaseStatus.CLOSED }, "Por asignar", Modifier.weight(1f))
                CounterCard(Icons.Filled.Science, all.count { it.status == CaseStatus.IN_ANALYSIS }, "En análisis", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CounterCard(Icons.Filled.CheckCircle, all.count { it.status == CaseStatus.CONCLUDED }, "Concluidos", Modifier.weight(1f))
                CounterCard(Icons.Filled.PhotoCamera, all.count { it.status == CaseStatus.OPEN }, "En campo", Modifier.weight(1f))
            }
        } else {
            val delivered = all.count { it.deliveredBy(user?.id) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CounterCard(Icons.Filled.Schedule, all.size - delivered, "Por entregar", Modifier.weight(1f))
                CounterCard(Icons.Filled.CheckCircle, delivered, "Entregados", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ReviewCaseCard(case: ReviewCase, isSupervisor: Boolean, user: User?, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(case.folio, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                StatusChip(case.status)
            }
            Text(case.title, style = MaterialTheme.typography.titleMedium)
            case.expertName?.let {
                Text("Perito: $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(formatDate(case.openedAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${case.evidenceCount} indicios", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isSupervisor && case.assignments.isNotEmpty()) {
                    Text("${case.assignments.size} analistas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!isSupervisor) {
                val mine = case.myAssignment(user?.id)
                mine?.let { Text("Asignado el ${formatDate(it.assignedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (mine?.isDelivered == true) {
                    LabelChip("Entregado", Icons.Filled.CheckCircle, Color(0xFFE3F1E4), Color(0xFF1B5E20))
                } else {
                    LabelChip("Pendiente de entrega", Icons.Filled.Schedule, Color(0xFFFFF1D6), Color(0xFF7A4A00))
                }
            }
        }
    }
}
