package com.personal.peritafield.features

import com.personal.peritafield.core.common.ValidationException
import com.personal.peritafield.features.auth.domain.entities.User
import com.personal.peritafield.features.auth.domain.entities.UserRole
import com.personal.peritafield.features.auth.domain.usescases.ObserveSessionUseCase
import com.personal.peritafield.features.contact.domain.usescases.SendContactMessageUseCase
import com.personal.peritafield.features.team.domain.InviteCode
import com.personal.peritafield.features.team.domain.entities.InvitationStatus
import com.personal.peritafield.features.team.domain.usescases.CreateInvitationUseCase
import com.personal.peritafield.features.team.domain.usescases.PreviewInviteUseCase
import com.personal.peritafield.features.team.domain.usescases.RemoveMemberUseCase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun Result<*>.field(): String? = (exceptionOrNull() as? ValidationException)?.field

class InviteCodeTest {
    @Test fun `sanitize acepta con o sin prefijo y en cualquier formato`() {
        assertEquals("7K3M9QX2", InviteCode.sanitize("PF-7K3M-9QX2"))
        assertEquals("7K3M9QX2", InviteCode.sanitize(" pf-7k3m 9qx2 "))
        assertEquals("7K3M9QX2", InviteCode.sanitize("7k3m9qx2"))
        assertEquals("7K3M9QX2", InviteCode.sanitize("7K3M9QX2EXTRA"))
    }

    @Test fun `normalize da PF-XXXX-XXXX o null si esta incompleto`() {
        assertEquals("PF-7K3M-9QX2", InviteCode.normalize("7k3m9qx2"))
        assertNull(InviteCode.normalize("7K3M"))
        assertNull(InviteCode.normalize(""))
    }
}

class InvitationStatusTest {
    @Test fun `el estado de una invitacion sigue el orden revocada, agotada, vencida`() {
        assertEquals(InvitationStatus.ACTIVE, anInvitation(expiresAt = 100).statusAt(now = 50))
        assertEquals(InvitationStatus.EXPIRED, anInvitation(expiresAt = 100).statusAt(now = 100))
        assertEquals(InvitationStatus.EXHAUSTED, anInvitation(maxUses = 1, used = 1, expiresAt = 100).statusAt(now = 50))
        assertEquals(InvitationStatus.REVOKED, anInvitation(revoked = true, used = 5, expiresAt = 1).statusAt(now = 50))
    }
}

class TeamUseCasesTest {
    private val repo = FakeTeamRepository()
    private val auth = FakeAuthRepository()

    @Test fun `invitar rechaza supervisor, vigencia y usos fuera de las opciones`() = runBlocking {
        val uc = CreateInvitationUseCase(repo)
        assertEquals("role", uc(UserRole.SUPERVISOR, 7, 5).field())
        assertEquals("validDays", uc(UserRole.EXPERT, 3, 5).field())
        assertEquals("maxUses", uc(UserRole.EXPERT, 7, 2).field())
        assertNull(repo.created)
    }

    @Test fun `invitar manda el rol, la vigencia y los usos`() = runBlocking {
        val r = CreateInvitationUseCase(repo)(UserRole.ANALYST, 30, 10)
        assertTrue(r.isSuccess)
        assertEquals(UserRole.ANALYST, repo.created?.role)
        assertEquals(30, repo.created?.validDays)
        assertEquals(10, repo.created?.maxUses)
    }

    @Test fun `el supervisor no puede quitarse a si mismo`() = runBlocking {
        auth.user.value = User("sup", "Marta", "m@x.com", UserRole.SUPERVISOR)
        val uc = RemoveMemberUseCase(repo, ObserveSessionUseCase(auth))
        assertEquals("member", uc("sup").field())
        assertNull(repo.removed)
        assertTrue(uc("perito-1").isSuccess)
        assertEquals("perito-1", repo.removed)
    }

    @Test fun `ver un codigo incompleto no llama al servidor`() = runBlocking {
        val uc = PreviewInviteUseCase(repo)
        assertEquals("inviteCode", uc("PF-12").field())
        assertEquals(0, repo.previewCalls)
        assertTrue(uc("pf-7k3m-9qx2").isSuccess)
        assertEquals(1, repo.previewCalls)
    }
}

class ContactUseCaseTest {
    private val repo = FakeContactRepository()

    @Test fun `el mensaje es obligatorio y el asunto opcional`() = runBlocking {
        val uc = SendContactMessageUseCase(repo)
        assertEquals("message", uc("Hola", "   ").field())
        assertEquals("message", uc("Hola", "x".repeat(2001)).field())
        assertEquals("subject", uc("x".repeat(101), "Mensaje").field())
        assertNull(repo.sent)
        assertTrue(uc("   ", "  Necesito ayuda  ").isSuccess)
        assertEquals(null to "Necesito ayuda", repo.sent)
    }
}
