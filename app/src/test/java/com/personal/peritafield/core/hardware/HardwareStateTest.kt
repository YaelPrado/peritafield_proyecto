package com.personal.peritafield.core.hardware

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class HardwareStateTest {

    @Test
    fun `cada valor del flujo llega como Active`() = runTest {
        val states = flow { emit(1); emit(2) }.asHardwareState().toList()
        assertEquals(listOf(HardwareState.Active(1), HardwareState.Active(2)), states)
    }

    @Test
    fun `sin permiso el flujo termina en PermissionRequired`() = runTest {
        val states = flow<Int> { throw SecurityException("sin permiso") }.asHardwareState().toList()
        assertEquals(listOf<HardwareState<Int>>(HardwareState.PermissionRequired), states)
    }

    @Test
    fun `sin hardware el flujo termina en Unavailable con el motivo`() = runTest {
        val states = flow<Int> { throw HardwareUnavailableException("sin GPS") }.asHardwareState().toList()
        assertEquals(listOf<HardwareState<Int>>(HardwareState.Unavailable("sin GPS")), states)
    }

    @Test
    fun `cualquier otro fallo termina en Error`() = runTest {
        val states = flow<Int> { emit(1); throw IllegalStateException("falló") }.asHardwareState().toList()
        assertEquals(listOf(HardwareState.Active(1), HardwareState.Error("falló")), states)
    }
}
