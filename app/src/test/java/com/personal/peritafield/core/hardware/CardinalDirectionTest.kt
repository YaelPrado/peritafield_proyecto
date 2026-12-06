package com.personal.peritafield.core.hardware

import com.personal.peritafield.core.hardware.orientation.domain.model.CardinalDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class CardinalDirectionTest {

    @Test
    fun `los puntos cardinales exactos se reconocen`() {
        assertEquals(CardinalDirection.NORTH, CardinalDirection.fromDegrees(0f))
        assertEquals(CardinalDirection.EAST, CardinalDirection.fromDegrees(90f))
        assertEquals(CardinalDirection.SOUTH, CardinalDirection.fromDegrees(180f))
        assertEquals(CardinalDirection.WEST, CardinalDirection.fromDegrees(270f))
    }

    @Test
    fun `el norte abarca de 337 punto 5 a 22 punto 5 grados`() {
        assertEquals(CardinalDirection.NORTH, CardinalDirection.fromDegrees(359.9f))
        assertEquals(CardinalDirection.NORTH, CardinalDirection.fromDegrees(337.5f))
        assertEquals(CardinalDirection.NORTH, CardinalDirection.fromDegrees(22.4f))
        assertEquals(CardinalDirection.NORTH_EAST, CardinalDirection.fromDegrees(22.5f))
    }

    @Test
    fun `los intermedios se reconocen`() {
        assertEquals(CardinalDirection.NORTH_EAST, CardinalDirection.fromDegrees(45f))
        assertEquals(CardinalDirection.SOUTH_EAST, CardinalDirection.fromDegrees(135f))
        assertEquals(CardinalDirection.SOUTH_WEST, CardinalDirection.fromDegrees(225f))
        assertEquals(CardinalDirection.NORTH_WEST, CardinalDirection.fromDegrees(315f))
    }

    @Test
    fun `los grados fuera de rango se normalizan`() {
        assertEquals(CardinalDirection.EAST, CardinalDirection.fromDegrees(450f))
        assertEquals(CardinalDirection.WEST, CardinalDirection.fromDegrees(-90f))
    }

    @Test
    fun `las abreviaturas estan en espanol`() {
        assertEquals("SO", CardinalDirection.SOUTH_WEST.abbreviation)
        assertEquals("O", CardinalDirection.WEST.abbreviation)
    }
}
