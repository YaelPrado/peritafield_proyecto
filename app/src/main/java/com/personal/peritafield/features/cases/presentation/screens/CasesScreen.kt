package com.personal.peritafield.features.cases.presentation.screens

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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.cases.domain.entities.Case
import com.personal.peritafield.features.cases.domain.entities.CaseTab
import com.personal.peritafield.features.cases.presentation.viewmodels.CasesUiState
import com.personal.peritafield.features.cases.presentation.viewmodels.CasesViewModel
import com.personal.peritafield.features.cases.presentation.viewmodels.HomeUserViewModel
import com.personal.peritafield.ui.components.BannerKind
import com.personal.peritafield.ui.components.ConnectionBanner
import com.personal.peritafield.ui.components.CounterCard
import com.personal.peritafield.ui.components.EmptyState
import com.personal.peritafield.ui.components.ErrorState
import com.personal.peritafield.ui.components.MessageEffect
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.RoleHeader
import com.personal.peritafield.ui.components.SkeletonList
import com.personal.peritafield.ui.components.StatusChip
import com.personal.peritafield.ui.components.SyncChip
import com.personal.peritafield.ui.components.formatDateTime
import com.personal.peritafield.features.auth.domain.entities.UserRole

/** P-01 · Mis expedientes (perito). Lee de Room: funciona sin internet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CasesScreen(
    onOpenCase: (String) -> Unit,
    onNewCase: () -> Unit,
    onAccount: () -> Unit,
    onOpenSync: () -> Unit,
    viewModel: CasesViewModel = hiltViewModel(),
    userViewModel: HomeUserViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val user by userViewModel.user.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    MessageEffect(state.message, snackbar) { viewModel.messageShown() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewCase,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuevo expediente") },
            )
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isSyncing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(padding).fillMaxSize(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                RoleHeader(
                    name = user?.name.orEmpty(),
                    role = user?.role ?: UserRole.EXPERT,
                    teamName = user?.teamName,
                    modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 8.dp),
                    trailing = {
                        IconButton(onClick = onAccount) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = "Cuenta", modifier = Modifier.padding(0.dp))
                        }
                    },
                )
                Banner(state, onOpenSync, onRetry = viewModel::retryFailedItems)
                Counters(state)
                Filters(state, viewModel::selectTab, viewModel::onQueryChange)
                CasesContent(state, onOpenCase, onNewCase, onRetry = viewModel::refresh)
            }
        }
    }
}

@Composable
private fun Banner(state: CasesUiState, onOpenSync: () -> Unit, onRetry: () -> Unit) {
    val pendingTotal = state.pending.pending + state.pending.failed
    when {
        state.isSyncing -> ConnectionBanner("Sincronizando…", BannerKind.Syncing)
        !state.isOnline -> ConnectionBanner(
            "Sin conexión. Trabajas con los datos de este teléfono.", BannerKind.Offline,
            actionLabel = if (pendingTotal > 0) "Ver" else null, onAction = if (pendingTotal > 0) onOpenSync else null,
        )
        state.pending.failed > 0 -> ConnectionBanner(
            "${state.pending.failed} elementos con error al sincronizar", BannerKind.Error,
            actionLabel = "Reintentar", onAction = onRetry,
        )
        pendingTotal > 0 -> ConnectionBanner(
            "$pendingTotal elementos sin sincronizar", BannerKind.Pending,
            actionLabel = "Ver", onAction = onOpenSync,
        )
    }
}

@Composable
private fun Counters(state: CasesUiState) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CounterCard(Icons.Filled.Inventory2, state.counts.total, "Total", Modifier.weight(1f))
        CounterCard(Icons.Filled.LockOpen, state.counts.open, "Abiertos", Modifier.weight(1f))
        CounterCard(Icons.Filled.Lock, state.counts.closed, "Cerrados", Modifier.weight(1f))
    }
}

@Composable
private fun Filters(state: CasesUiState, onTab: (CaseTab) -> Unit, onQuery: (String) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PFTextField(
            value = state.query,
            onValueChange = onQuery,
            label = "Buscar por folio o título",
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            trailingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CaseTab.entries.forEach { tab ->
                FilterChip(
                    selected = state.tab == tab,
                    onClick = { onTab(tab) },
                    label = { Text(tab.label()) },
                )
            }
        }
    }
}

private fun CaseTab.label() = when (this) {
    CaseTab.ALL -> "Todos"
    CaseTab.OPEN -> "Abiertos"
    CaseTab.CLOSED -> "Cerrados"
}

@Composable
private fun CasesContent(state: CasesUiState, onOpenCase: (String) -> Unit, onNewCase: () -> Unit, onRetry: () -> Unit) {
    when {
        state.isLoading -> SkeletonList()
        state.cases.isEmpty() && state.counts.total == 0 && state.error != null ->
            ErrorState(message = state.error, onRetry = onRetry, title = "No se pudieron descargar tus expedientes")
        state.cases.isEmpty() && state.counts.total == 0 -> EmptyState(
            icon = Icons.Filled.FolderOpen,
            title = "Aún no tienes expedientes",
            message = "Crea el primero con +.",
            actionLabel = "Nuevo expediente",
            onAction = onNewCase,
        )
        state.cases.isEmpty() && state.query.isNotBlank() -> EmptyState(
            icon = Icons.Filled.SearchOff,
            title = "Sin resultados",
            message = "No hay expedientes que coincidan con \"${state.query}\".",
        )
        state.cases.isEmpty() -> EmptyState(
            icon = Icons.Filled.FolderOpen,
            title = if (state.tab == CaseTab.OPEN) "No hay expedientes abiertos" else "No hay expedientes cerrados",
            message = "Cambia el filtro para ver otros expedientes.",
        )
        else -> LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(state.cases, key = { it.id }) { case -> CaseCard(case, state.isSyncing) { onOpenCase(case.id) } }
        }
    }
}

@Composable
private fun CaseCard(case: Case, isSyncing: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(case.folio, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                StatusChip(case.status)
            }
            Text(case.title, style = MaterialTheme.typography.titleMedium)
            Text(
                "${formatDateTime(case.openedAt)} · ${case.evidenceCount} indicios",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SyncChip(case.syncState, isSyncing = isSyncing)
        }
    }
}
