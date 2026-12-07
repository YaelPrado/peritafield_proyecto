package com.personal.peritafield.features.cases.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.core.permissions.AppPermission
import com.personal.peritafield.features.cases.presentation.viewmodels.CreateCaseViewModel
import com.personal.peritafield.ui.components.ConfirmDialog
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton
import com.personal.peritafield.ui.components.format

/** P-02 · Nuevo expediente. Se guarda en el teléfono; el folio se genera si se deja vacío. */
@Composable
fun CreateCaseScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    viewModel: CreateCaseViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDiscard by remember { mutableStateOf(false) }
    var locationDenied by remember { mutableStateOf(false) }

    val hasChanges = state.title.isNotBlank() || state.description.isNotBlank() || state.folio.isNotBlank() || state.location != null
    val requestBack = { if (hasChanges && !state.isSaving) showDiscard = true else onBack() }

    BackHandler(onBack = requestBack)
    LaunchedEffect(state.createdCaseId) {
        state.createdCaseId?.let { id -> onCreated(id); viewModel.consumeCreated() }
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (AppPermission.Location.isGranted(context)) {
            locationDenied = false
            viewModel.captureLocation()
        } else {
            locationDenied = true
        }
    }
    val useMyLocation = {
        if (AppPermission.Location.isGranted(context)) viewModel.captureLocation()
        else permissionLauncher.launch(AppPermission.Location.requested.toTypedArray())
    }

    Scaffold(
        topBar = { PFTopBar(title = "Nuevo expediente", onBack = requestBack) },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PFTextField(
                value = state.folio,
                onValueChange = viewModel::onFolioChange,
                label = "Folio (opcional)",
                error = state.fieldErrors["folio"],
                enabled = !state.isSaving,
                supportingText = "Si lo dejas vacío, se asignará automáticamente.",
            )
            PFTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                label = "Título",
                error = state.fieldErrors["title"],
                enabled = !state.isSaving,
            )
            PFTextField(
                value = state.description,
                onValueChange = viewModel::onDescriptionChange,
                label = "Descripción (opcional)",
                error = state.fieldErrors["description"],
                enabled = !state.isSaving,
                singleLine = false,
                minLines = 3,
            )

            Text("Ubicación", style = MaterialTheme.typography.titleMedium)
            val location = state.location
            when {
                state.isLocating -> Text("Obteniendo ubicación…", style = MaterialTheme.typography.bodyMedium)
                location != null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(location.format(), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::clearLocation) { Text("Quitar") }
                }
                locationDenied -> Text(
                    "Sin permiso de ubicación. Puedes guardar el expediente sin ella.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> Text("Aún sin ubicación (opcional).", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            SecondaryButton(
                text = if (location == null) "Usar mi ubicación" else "Actualizar ubicación",
                onClick = useMyLocation,
                loading = state.isLocating,
                enabled = !state.isSaving,
                icon = Icons.Filled.MyLocation,
                modifier = Modifier.fillMaxWidth(),
            )

            PrimaryButton(
                text = "Guardar",
                onClick = viewModel::save,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            SecondaryButton(text = "Cancelar", onClick = requestBack, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth())
        }
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "¿Descartar este expediente?",
            message = "Se perderán los datos que escribiste.",
            confirmLabel = "Descartar",
            onConfirm = { showDiscard = false; onBack() },
            onDismiss = { showDiscard = false },
            irreversible = true,
        )
    }
}
