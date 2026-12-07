package com.personal.peritafield.features.auth.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.auth.presentation.viewmodels.LoginViewModel
import com.personal.peritafield.ui.components.PFTextField
import com.personal.peritafield.ui.components.PasswordField
import com.personal.peritafield.ui.components.PrimaryButton
import com.personal.peritafield.ui.components.SecondaryButton
import com.personal.peritafield.ui.theme.PFColors

/** C-02 · Login. Fondo oscuro; el formulario va en una tarjeta clara para conservar el contraste. */
@Composable
fun LoginScreen(
    onRegister: () -> Unit,
    onContact: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PFColors.LoginDark)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            "PeritaField",
            style = MaterialTheme.typography.displaySmall,
            color = PFColors.Cream,
            textAlign = TextAlign.Center,
        )
        Text(
            "Registro de indicios en campo",
            style = MaterialTheme.typography.bodyLarge,
            color = PFColors.Cream,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Inicia sesión", style = MaterialTheme.typography.titleLarge)
                PFTextField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChange,
                    label = "Correo",
                    error = state.fieldErrors["email"],
                    enabled = !state.isLoading,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                PasswordField(
                    value = state.password,
                    onValueChange = viewModel::onPasswordChange,
                    label = "Contraseña",
                    error = state.fieldErrors["password"],
                    enabled = !state.isLoading,
                )
                state.error?.let { message ->
                    Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                PrimaryButton(
                    text = "Iniciar sesión",
                    onClick = viewModel::submit,
                    modifier = Modifier.fillMaxWidth(),
                    loading = state.isLoading,
                )
                if (state.error != null && !state.isLoading) {
                    SecondaryButton(text = "Reintentar", onClick = viewModel::submit, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onRegister, modifier = Modifier.heightIn(min = 48.dp), enabled = !state.isLoading) {
            Text("¿Aún no tienes cuenta? Regístrate", color = PFColors.Cream)
        }
        TextButton(onClick = onContact, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Contacto", color = PFColors.Cream)
        }
    }
}
