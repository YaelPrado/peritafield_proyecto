package com.personal.peritafield.core.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.peritafield.features.auth.presentation.viewmodels.SessionState
import com.personal.peritafield.features.auth.presentation.viewmodels.SessionViewModel

/**
 * Raíz de la UI. La sesión decide qué grafo de navegación existe:
 * - cargando → arranque (C-01);
 * - sin sesión → Login / Registro / Contacto;
 * - con sesión → el inicio de su rol.
 * Al cerrar sesión (o si un 401 no se puede renovar) el grafo con sesión desaparece, así "Atrás" no puede volver a él.
 */
@Composable
fun MainAppScreen(
    pendingCaseId: String?,
    onPendingCaseConsumed: () -> Unit,
    modifier: Modifier = Modifier,
    sessionViewModel: SessionViewModel = hiltViewModel(),
) {
    val session by sessionViewModel.state.collectAsStateWithLifecycle()
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        when (val s = session) {
            SessionState.Loading -> SplashScreen()
            SessionState.LoggedOut -> AuthNavHost()
            is SessionState.LoggedIn -> key(s.user.id) {
                // key: otro usuario en el mismo teléfono arranca con una pila de navegación nueva.
                AppNavHost(
                    user = s.user,
                    pendingCaseId = pendingCaseId,
                    onPendingCaseConsumed = onPendingCaseConsumed,
                )
            }
        }
    }
}
