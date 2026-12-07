package com.personal.peritafield.features.auth.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.auth.domain.usescases.MIN_PASSWORD_LENGTH
import com.personal.peritafield.features.auth.presentation.viewmodels.RegisterStep
import com.personal.peritafield.features.auth.presentation.viewmodels.RegisterUiState
import com.personal.peritafield.features.auth.presentation.viewmodels.RegisterViewModel
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.PFTopBar
import com.personal.peritafield.ui.components.PasswordField
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.RoleChip

/**
 * C-03 · Registro con equipos. Nadie elige su rol: crear un equipo te hace supervisor;
 * unirte con un código te da el rol que trae el código.
 */
@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    onContact: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val goBack = { if (!viewModel.back()) onBack() }
    BackHandler(onBack = goBack)

    Scaffold(
        topBar = { PFTopBar(title = "Crea tu cuenta", onBack = goBack) },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.step) {
                RegisterStep.CHOOSE -> ChooseStep(
                    onCreateTeam = viewModel::chooseCreateTeam,
                    onJoin = viewModel::chooseJoin,
                )

                RegisterStep.CREATE_TEAM -> {
                    Text("Crear un equipo", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Serás el supervisor de este equipo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PFTextField(
                        value = state.teamName,
                        onValueChange = viewModel::onTeamNameChange,
                        label = "Nombre del equipo",
                        error = state.fieldErrors["teamName"],
                        enabled = !state.isLoading,
                    )
                    PersonalFields(state, viewModel)
                    GeneralError(state.error)
                    PrimaryButton(
                        text = "Crear equipo y cuenta",
                        onClick = viewModel::submit,
                        modifier = Modifier.fillMaxWidth(),
                        loading = state.isLoading,
                    )
                }

                RegisterStep.JOIN_CODE -> {
                    Text("Unirme con código", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Tu supervisor te dará un código de invitación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PFTextField(
                        value = state.inviteCode,
                        onValueChange = viewModel::onInviteCodeChange,
                        label = "Código de invitación",
                        prefix = "PF-",
                        error = state.fieldErrors["inviteCode"],
                        supportingText = "8 caracteres, por ejemplo 7K3M-9QX2",
                        enabled = !state.isVerifyingCode,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                    )
                    GeneralError(state.error)
                    PrimaryButton(
                        text = "Continuar",
                        onClick = viewModel::verifyCode,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = state.codeIsComplete,
                        loading = state.isVerifyingCode,
                    )
                }

                RegisterStep.JOIN_DETAILS -> {
                    state.preview?.let { preview ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Te unirás a", style = MaterialTheme.typography.bodyMedium)
                                Text(preview.teamName, style = MaterialTheme.typography.titleLarge)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("como", style = MaterialTheme.typography.bodyMedium)
                                    RoleChip(preview.role)
                                }
                            }
                        }
                    }
                    PersonalFields(state, viewModel)
                    GeneralError(state.error)
                    PrimaryButton(
                        text = "Crear cuenta",
                        onClick = viewModel::submit,
                        modifier = Modifier.fillMaxWidth(),
                        loading = state.isLoading,
                    )
                }
            }
            TextButton(onClick = onContact, modifier = Modifier.heightIn(min = 48.dp)) { Text("¿Necesitas ayuda? Contacto") }
        }
    }
}

@Composable
private fun ChooseStep(onCreateTeam: () -> Unit, onJoin: () -> Unit) {
    ChoiceCard(
        icon = Icons.Filled.Groups,
        title = "Crear un equipo",
        description = "Para supervisores: organiza a tu equipo, asigna analistas y concluye expedientes.",
        onClick = onCreateTeam,
    )
    ChoiceCard(
        icon = Icons.Filled.VpnKey,
        title = "Unirme con código",
        description = "Para peritos y analistas: tu supervisor te dará un código de invitación.",
        onClick = onJoin,
    )
}

@Composable
private fun ChoiceCard(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier.padding(16.dp).heightIn(min = 72.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PersonalFields(state: RegisterUiState, viewModel: RegisterViewModel) {
    val enabled = !state.isLoading
    PFTextField(
        value = state.name,
        onValueChange = viewModel::onNameChange,
        label = "Nombre completo",
        error = state.fieldErrors["name"],
        enabled = enabled,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    PFTextField(
        value = state.email,
        onValueChange = viewModel::onEmailChange,
        label = "Correo",
        error = state.fieldErrors["email"],
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
    )
    PasswordField(
        value = state.password,
        onValueChange = viewModel::onPasswordChange,
        label = "Contraseña",
        error = state.fieldErrors["password"],
        enabled = enabled,
    )
    RequirementRow(met = state.password.length >= MIN_PASSWORD_LENGTH, text = "Mínimo $MIN_PASSWORD_LENGTH caracteres")
    PasswordField(
        value = state.confirmation,
        onValueChange = viewModel::onConfirmationChange,
        label = "Confirmar contraseña",
        error = state.fieldErrors["confirmation"],
        enabled = enabled,
    )
    RequirementRow(
        met = state.confirmation.isNotEmpty() && state.confirmation == state.password,
        text = "Las contraseñas coinciden",
    )
}

/** Indicador de requisito: icono + texto (el color nunca va solo). */
@Composable
private fun RequirementRow(met: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Icon(
            imageVector = if (met) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = if (met) "Cumplido" else "Pendiente",
            modifier = Modifier.size(16.dp),
            tint = if (met) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun GeneralError(message: String?) {
    if (message != null) Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}
