package com.personal.peritafield.core.navigation

import com.personal.peritafield.features.auth.domain.entities.UserRole

object NavArgs {
    const val CASE_ID = "caseId"
    const val EVIDENCE_ID = "evidenceId"
    /** Rol preseleccionado al invitar (opcional). */
    const val ROLE = "role"
}

/**
 * Rutas de la app. Sin sesión: Login, Register, Contact. Con sesión, cada rol tiene su inicio:
 * perito → Cases (Room, sin internet); supervisor y analista → ReviewCases (API, en línea).
 */
sealed class Screen(val route: String) {
    // ---- sin sesión ----
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Contact : Screen("contact")

    // ---- comunes con sesión ----
    data object Account : Screen("account")

    // ---- perito (offline-first) ----
    data object Cases : Screen("cases")

    /** No se llama "cases/new" para que no choque con "cases/{caseId}". */
    data object CreateCase : Screen("new-case")

    data object CaseDetail : Screen("cases/{${NavArgs.CASE_ID}}") {
        fun createRoute(caseId: String) = "cases/$caseId"
    }

    data object CaptureEvidence : Screen("cases/{${NavArgs.CASE_ID}}/capture") {
        fun createRoute(caseId: String) = "cases/$caseId/capture"
    }

    data object EvidenceDetail : Screen("cases/{${NavArgs.CASE_ID}}/evidences/{${NavArgs.EVIDENCE_ID}}") {
        fun createRoute(caseId: String, evidenceId: String) = "cases/$caseId/evidences/$evidenceId"
    }

    /** Agregar fotos a un indicio pendiente (dentro del radio del indicio). */
    data object AddEvidencePhotos : Screen("cases/{${NavArgs.CASE_ID}}/evidences/{${NavArgs.EVIDENCE_ID}}/photos") {
        fun createRoute(caseId: String, evidenceId: String) = "cases/$caseId/evidences/$evidenceId/photos"
    }

    data object Sync : Screen("sync")

    // ---- supervisor y analista (en línea) ----
    /** Lista de expedientes: supervisor (todos los de su equipo) o analista (asignados). */
    data object ReviewCases : Screen("review")

    data object ReviewCaseDetail : Screen("review/{${NavArgs.CASE_ID}}") {
        fun createRoute(caseId: String) = "review/$caseId"
    }

    data object ReviewEvidence : Screen("review/{${NavArgs.CASE_ID}}/evidences/{${NavArgs.EVIDENCE_ID}}") {
        fun createRoute(caseId: String, evidenceId: String) = "review/$caseId/evidences/$evidenceId"
    }

    // ---- supervisor: equipo ----
    data object Team : Screen("team")

    /** El rol (EXPERT o ANALYST) es opcional: viene preseleccionado al invitar desde "Asignar analista". */
    data object Invite : Screen("team/invite?${NavArgs.ROLE}={${NavArgs.ROLE}}") {
        fun createRoute(role: String? = null) = if (role.isNullOrBlank()) "team/invite" else "team/invite?${NavArgs.ROLE}=$role"
    }
}

/** Pantalla de inicio según el rol: el perito trabaja con Room; supervisor y analista, con la API. */
fun homeRouteFor(role: UserRole): String = when (role) {
    UserRole.EXPERT -> Screen.Cases.route
    UserRole.SUPERVISOR, UserRole.ANALYST -> Screen.ReviewCases.route
}

/** Detalle de expediente según el rol (por ejemplo, al tocar una notificación). */
fun caseRouteFor(role: UserRole, caseId: String): String = when (role) {
    UserRole.EXPERT -> Screen.CaseDetail.createRoute(caseId)
    UserRole.SUPERVISOR, UserRole.ANALYST -> Screen.ReviewCaseDetail.createRoute(caseId)
}
