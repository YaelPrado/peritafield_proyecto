package com.personal.peritafield

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.personal.peritafield.core.navigation.MainAppScreen
import com.personal.peritafield.features.notifications.data.service.NotificationHelper
import com.personal.peritafield.ui.theme.PeritaFieldTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** Expediente que abrió el usuario al tocar una notificación; la navegación lo consume cuando hay sesión. */
    private var pendingCaseId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingCaseId = intent.caseIdExtra()
        setContent {
            PeritaFieldTheme {
                MainAppScreen(
                    pendingCaseId = pendingCaseId,
                    onPendingCaseConsumed = { pendingCaseId = null },
                )
            }
        }
    }

    // La notificación usa SINGLE_TOP: con la app abierta llega aquí en vez de crear otra actividad.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingCaseId = intent.caseIdExtra()
    }

    private fun Intent?.caseIdExtra(): String? = this?.getStringExtra(NotificationHelper.EXTRA_CASE_ID)
}
