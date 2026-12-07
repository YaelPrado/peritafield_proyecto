package com.personal.peritafield.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.auth.presentation.screens.AccountScreen
import com.personal.peritafield.features.cases.presentation.screens.CaseDetailScreen
import com.personal.peritafield.features.cases.presentation.screens.CasesScreen
import com.personal.peritafield.features.cases.presentation.screens.CreateCaseScreen
import com.personal.peritafield.features.contact.presentation.screens.ContactScreen
import com.personal.peritafield.features.evidences.presentation.screens.AddEvidencePhotosScreen
import com.personal.peritafield.features.evidences.presentation.screens.CaptureEvidenceScreen
import com.personal.peritafield.features.evidences.presentation.screens.EvidenceDetailScreen
import com.personal.peritafield.features.review.presentation.screens.ReviewCaseDetailScreen
import com.personal.peritafield.features.review.presentation.screens.ReviewCasesScreen
import com.personal.peritafield.features.review.presentation.screens.ReviewEvidenceScreen
import com.personal.peritafield.features.sync.presentation.screens.SyncScreen
import com.personal.peritafield.features.team.presentation.screens.InviteScreen
import com.personal.peritafield.features.team.presentation.screens.TeamScreen

/**
 * Navegación con sesión. El inicio depende del rol ([homeRouteFor]); el supervisor tiene además
 * navegación inferior (Expedientes · Equipo) en sus dos pantallas principales.
 */
@Composable
fun AppNavHost(
    user: User,
    pendingCaseId: String?,
    onPendingCaseConsumed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    // Al tocar una notificación: abrir el expediente según el rol (si hay sesión).
    LaunchedEffect(pendingCaseId) {
        if (pendingCaseId != null) {
            navController.navigate(caseRouteFor(user.role, pendingCaseId)) { launchSingleTop = true }
            onPendingCaseConsumed()
        }
    }

    val showBottomBar = user.role == UserRole.SUPERVISOR &&
        (currentRoute == Screen.ReviewCases.route || currentRoute == Screen.Team.route)

    Scaffold(
        modifier = modifier,
        bottomBar = { if (showBottomBar) SupervisorBottomBar(navController, currentRoute) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = homeRouteFor(user.role),
            modifier = Modifier.padding(innerPadding),
        ) {
            val caseArg = navArgument(NavArgs.CASE_ID) { type = NavType.StringType }
            val evidenceArg = navArgument(NavArgs.EVIDENCE_ID) { type = NavType.StringType }

            // ---------- comunes ----------
            composable(Screen.Account.route) {
                AccountScreen(
                    onBack = { navController.popBackStack() },
                    onContact = { navController.navigate(Screen.Contact.route) },
                    onOpenSync = if (user.role == UserRole.EXPERT) ({ navController.navigate(Screen.Sync.route) }) else null,
                )
            }
            composable(Screen.Contact.route) { ContactScreen(onBack = { navController.popBackStack() }) }

            // ---------- perito (offline-first) ----------
            composable(Screen.Cases.route) {
                CasesScreen(
                    onOpenCase = { navController.navigate(Screen.CaseDetail.createRoute(it)) },
                    onNewCase = { navController.navigate(Screen.CreateCase.route) },
                    onAccount = { navController.navigate(Screen.Account.route) },
                    onOpenSync = { navController.navigate(Screen.Sync.route) },
                )
            }
            composable(Screen.CreateCase.route) {
                CreateCaseScreen(
                    onBack = { navController.popBackStack() },
                    onCreated = { caseId ->
                        navController.navigate(Screen.CaseDetail.createRoute(caseId)) {
                            popUpTo(Screen.CreateCase.route) { inclusive = true }   // "Atrás" no vuelve al formulario
                        }
                    },
                )
            }
            composable(Screen.CaseDetail.route, arguments = listOf(caseArg)) { entry ->
                val caseId = entry.arguments?.getString(NavArgs.CASE_ID).orEmpty()
                CaseDetailScreen(
                    onBack = { navController.popBackStack() },
                    onCapture = { navController.navigate(Screen.CaptureEvidence.createRoute(caseId)) },
                    onOpenEvidence = { navController.navigate(Screen.EvidenceDetail.createRoute(caseId, it)) },
                    onOpenSync = { navController.navigate(Screen.Sync.route) },
                )
            }
            composable(Screen.CaptureEvidence.route, arguments = listOf(caseArg)) {
                CaptureEvidenceScreen(
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
            composable(Screen.EvidenceDetail.route, arguments = listOf(caseArg, evidenceArg)) {
                EvidenceDetailScreen(
                    onBack = { navController.popBackStack() },
                    onAddPhotos = { caseId, evidenceId -> navController.navigate(Screen.AddEvidencePhotos.createRoute(caseId, evidenceId)) },
                )
            }
            composable(Screen.AddEvidencePhotos.route, arguments = listOf(caseArg, evidenceArg)) {
                AddEvidencePhotosScreen(onBack = { navController.popBackStack() })
            }
            composable(Screen.Sync.route) { SyncScreen(onBack = { navController.popBackStack() }) }

            // ---------- supervisor y analista (en línea) ----------
            composable(Screen.ReviewCases.route) {
                ReviewCasesScreen(
                    onOpenCase = { navController.navigate(Screen.ReviewCaseDetail.createRoute(it)) },
                    onAccount = { navController.navigate(Screen.Account.route) },
                )
            }
            composable(Screen.ReviewCaseDetail.route, arguments = listOf(caseArg)) { entry ->
                val caseId = entry.arguments?.getString(NavArgs.CASE_ID).orEmpty()
                ReviewCaseDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenEvidence = { navController.navigate(Screen.ReviewEvidence.createRoute(caseId, it)) },
                    onInviteAnalysts = { navController.navigate(Screen.Invite.createRoute(UserRole.ANALYST.name)) },
                )
            }
            composable(Screen.ReviewEvidence.route, arguments = listOf(caseArg, evidenceArg)) {
                ReviewEvidenceScreen(onBack = { navController.popBackStack() })
            }

            // ---------- supervisor: equipo ----------
            composable(Screen.Team.route) {
                TeamScreen(onInvite = { role -> navController.navigate(Screen.Invite.createRoute(role)) })
            }
            composable(
                Screen.Invite.route,
                arguments = listOf(navArgument(NavArgs.ROLE) { type = NavType.StringType; nullable = true; defaultValue = null }),
            ) {
                InviteScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}

@Composable
private fun SupervisorBottomBar(navController: NavHostController, currentRoute: String?) {
    NavigationBar {
        NavigationBarItem(
            selected = currentRoute == Screen.ReviewCases.route,
            onClick = { navController.switchTab(Screen.ReviewCases.route) },
            icon = { Icon(Icons.Filled.Folder, contentDescription = null) },
            label = { Text("Expedientes") },
        )
        NavigationBarItem(
            selected = currentRoute == Screen.Team.route,
            onClick = { navController.switchTab(Screen.Team.route) },
            icon = { Icon(Icons.Filled.Groups, contentDescription = null) },
            label = { Text("Equipo") },
        )
    }
}

private fun NavHostController.switchTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
