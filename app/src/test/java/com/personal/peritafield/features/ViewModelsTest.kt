package com.personal.peritafield.features

import com.personal.peritafield.core.fakes.MainDispatcherRule
import com.personal.peritafield.core.network.ApiException
import com.personal.peritafield.features.auth.domain.entities.Enrollment
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.auth.domain.usescases.LoginUseCase
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import com.personal.peritafield.features.auth.domain.usescases.RegisterUseCase
import com.personal.peritafield.features.auth.presentation.viewmodels.LoginViewModel
import com.personal.peritafield.features.auth.presentation.viewmodels.RegisterStep
import com.personal.peritafield.features.auth.presentation.viewmodels.RegisterViewModel
import com.personal.peritafield.features.contact.domain.usescases.SendContactMessageUseCase
import com.personal.peritafield.features.contact.presentation.viewmodels.ContactViewModel
import com.personal.peritafield.features.team.domain.entities.Team
import com.personal.peritafield.features.team.domain.usescases.GetMyTeamUseCase
import com.personal.peritafield.features.team.domain.usescases.PreviewInviteUseCase
import com.personal.peritafield.features.team.domain.usescases.RemoveMemberUseCase
import com.personal.peritafield.features.team.domain.usescases.RevokeInvitationUseCase
import com.personal.peritafield.features.team.presentation.viewmodels.TeamViewModel
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private fun inviteError(code: String) = ApiException(code, "mensaje $code", 409)

class LoginViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val repo = FakeAuthRepository()
    private fun vm() = LoginViewModel(LoginUseCase(repo))

    @Test fun `correo invalido marca el campo y no llama al servidor`() {
        val vm = vm()
        vm.onEmailChange("no-es-correo"); vm.onPasswordChange("x"); vm.submit()
        assertNotNull(vm.state.value.fieldErrors["email"])
        assertEquals(0, repo.loginCalls)
        assertFalse(vm.state.value.isLoading)
    }

    @Test fun `login correcto limpia la contrasena`() {
        val vm = vm()
        vm.onEmailChange("a@b.com"); vm.onPasswordChange("12345678"); vm.submit()
        assertEquals(1, repo.loginCalls)
        assertEquals("", vm.state.value.password)
        assertNull(vm.state.value.error)
    }

    @Test fun `credenciales incorrectas muestran el error general`() {
        repo.loginResult = Result.failure(ApiException("INVALID_CREDENTIALS", "Correo o contraseña incorrectos.", 401))
        val vm = vm()
        vm.onEmailChange("a@b.com"); vm.onPasswordChange("12345678"); vm.submit()
        assertEquals("Correo o contraseña incorrectos.", vm.state.value.error)
        assertFalse(vm.state.value.isLoading)
    }
}

class RegisterViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = FakeAuthRepository()
    private val team = FakeTeamRepository()
    private fun vm() = RegisterViewModel(RegisterUseCase(auth), PreviewInviteUseCase(team))

    private fun RegisterViewModel.fillPersonalData() {
        onNameChange("Ana Pérez"); onEmailChange("ana@x.com"); onPasswordChange("12345678"); onConfirmationChange("12345678")
    }

    @Test fun `el codigo se limpia al escribirlo y solo se verifica completo`() {
        val vm = vm()
        vm.chooseJoin()
        vm.onInviteCodeChange(" pf-7k3m ")
        assertFalse(vm.state.value.codeIsComplete)
        vm.onInviteCodeChange("PF-7K3M-9QX2")
        assertEquals("7K3M9QX2", vm.state.value.inviteCode)
        assertTrue(vm.state.value.codeIsComplete)
    }

    @Test fun `un codigo valido muestra equipo y rol y pasa a los datos`() {
        val vm = vm()
        vm.chooseJoin(); vm.onInviteCodeChange("7K3M9QX2"); vm.verifyCode()
        assertEquals(RegisterStep.JOIN_DETAILS, vm.state.value.step)
        assertEquals("Zona Norte", vm.state.value.preview?.teamName)
        assertEquals(UserRole.EXPERT, vm.state.value.preview?.role)
    }

    @Test fun `un codigo vencido se queda en el paso del codigo con su mensaje`() {
        team.preview = Result.failure(inviteError("INVITE_EXPIRED"))
        val vm = vm()
        vm.chooseJoin(); vm.onInviteCodeChange("7K3M9QX2"); vm.verifyCode()
        assertEquals(RegisterStep.JOIN_CODE, vm.state.value.step)
        assertEquals("mensaje INVITE_EXPIRED", vm.state.value.fieldErrors["inviteCode"])
    }

    @Test fun `crear equipo registra al supervisor con el nombre del equipo`() {
        val vm = vm()
        vm.chooseCreateTeam(); vm.fillPersonalData(); vm.onTeamNameChange("Zona Norte"); vm.submit()
        assertEquals(Enrollment.CreateTeam("Zona Norte"), auth.lastEnrollment)
        assertEquals("", vm.state.value.password)
    }

    @Test fun `si el codigo deja de servir al crear la cuenta regresa al paso del codigo`() {
        val vm = vm()
        vm.chooseJoin(); vm.onInviteCodeChange("7K3M9QX2"); vm.verifyCode(); vm.fillPersonalData()
        auth.registerResult = Result.failure(inviteError("INVITE_REVOKED"))
        vm.submit()
        assertEquals(RegisterStep.JOIN_CODE, vm.state.value.step)
        assertNotNull(vm.state.value.fieldErrors["inviteCode"])
        assertNull(vm.state.value.preview)
    }

    @Test fun `correo repetido se marca bajo el campo de correo`() {
        auth.registerResult = Result.failure(ApiException("EMAIL_IN_USE", "Ese correo ya está registrado.", 409))
        val vm = vm()
        vm.chooseCreateTeam(); vm.fillPersonalData(); vm.onTeamNameChange("Zona Norte"); vm.submit()
        assertEquals("Ese correo ya está registrado.", vm.state.value.fieldErrors["email"])
        assertNull(vm.state.value.error)
    }

    @Test fun `atras recorre los pasos y al inicio deja salir`() {
        val vm = vm()
        vm.chooseJoin(); vm.onInviteCodeChange("7K3M9QX2"); vm.verifyCode()
        assertTrue(vm.back()); assertEquals(RegisterStep.JOIN_CODE, vm.state.value.step)
        assertTrue(vm.back()); assertEquals(RegisterStep.CHOOSE, vm.state.value.step)
        assertFalse(vm.back())
    }
}

class TeamViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = FakeAuthRepository()
    private val repo = FakeTeamRepository()
    private val clock = Clock.fixed(Instant.ofEpochMilli(500_000L), ZoneOffset.UTC)

    private fun vm(): TeamViewModel {
        auth.user.value = User("sup", "Marta", "m@x.com", UserRole.SUPERVISOR, "Zona Norte")
        val session = ObserveSessionUseCase(auth)
        return TeamViewModel(GetMyTeamUseCase(repo), RemoveMemberUseCase(repo, session), RevokeInvitationUseCase(repo), session, clock)
    }

    @Test fun `carga el equipo y separa invitaciones activas de las que ya no sirven`() {
        repo.team = Result.success(
            Team("t1", "Zona Norte", listOf(aMember("sup", UserRole.SUPERVISOR)), listOf(
                anInvitation("activa", expiresAt = 900_000L),
                anInvitation("vencida", expiresAt = 100_000L),
                anInvitation("revocada", revoked = true, expiresAt = 900_000L),
            )),
        )
        val s = vm().state.value
        assertEquals("sup", s.myUserId)
        assertTrue(s.isAlone)
        assertEquals(listOf("activa"), s.activeInvitations.map { it.id })
        assertEquals(2, s.inactiveInvitations.size)
    }

    @Test fun `quitar un miembro pide confirmacion, lo quita y recarga`() {
        val vm = vm()
        val member = aMember("perito-1")
        vm.requestRemove(member)
        assertEquals(member, vm.state.value.memberToRemove)
        vm.confirmRemove()
        assertEquals("perito-1", repo.removed)
        assertNull(vm.state.value.memberToRemove)
        assertEquals(2, repo.teamCalls)   // carga inicial + recarga
    }

    @Test fun `cancelar no quita a nadie`() {
        val vm = vm()
        vm.requestRemove(aMember("perito-1")); vm.cancelRemove()
        assertNull(repo.removed)
    }

    @Test fun `un error al cargar muestra el mensaje para reintentar`() {
        repo.team = Result.failure(ApiException("FORBIDDEN", "No tienes permiso para esta acción.", 403))
        val s = vm().state.value
        assertEquals("No tienes permiso para esta acción.", s.error)
        assertFalse(s.isLoading)
    }
}

class ContactViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val auth = FakeAuthRepository()
    private val repo = FakeContactRepository()

    private fun vm() = ContactViewModel(
        sendMessage = SendContactMessageUseCase(repo),
        observeSession = ObserveSessionUseCase(auth),
    )

    @Test fun `mensaje vacio marca el campo y no envia`() {
        val vm = vm()
        vm.send()
        assertNotNull(vm.state.value.fieldErrors["message"])
        assertNull(repo.sent)
    }

    @Test fun `envio correcto limpia el formulario`() {
        val vm = vm()
        vm.onSubjectChange("Duda"); vm.onMessageChange("Hola"); vm.send()
        assertEquals("Duda", repo.sent?.subject)
        assertEquals("Hola", repo.sent?.message)
        assertTrue(vm.state.value.sent)
        assertEquals("", vm.state.value.message)
    }

    @Test fun `el envio incluye nombre y correo de la sesion`() {
        auth.user.value = User("u1", "Ana Pérez", "ana@x.com", UserRole.EXPERT, "Zona Norte")
        val vm = vm()
        vm.onMessageChange("Hola"); vm.send()
        assertEquals("Ana Pérez", repo.sent?.name)
        assertEquals("ana@x.com", repo.sent?.email)
    }

    @Test fun `si falla conserva lo escrito para reintentar`() {
        repo.result = Result.failure(Exception("Sin conexión"))
        val vm = vm()
        vm.onMessageChange("Hola"); vm.send()
        assertEquals("Hola", vm.state.value.message)
        assertEquals("Sin conexión", vm.state.value.error)
        assertFalse(vm.state.value.sent)
    }
}
