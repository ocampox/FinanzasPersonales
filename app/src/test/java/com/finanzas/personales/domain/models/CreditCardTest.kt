package com.finanzas.personales.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CreditCardTest {

    @Test
    fun `cupo usado es cupo total menos disponible`() {
        val card = testCard(totalLimit = 1_000.0, availableLimit = 600.0)
        assertEquals(400.0, card.usedLimit, 0.001)
    }

    @Test
    fun `porcentaje de uso del cupo`() {
        val card = testCard(totalLimit = 1_000.0, availableLimit = 750.0)
        assertEquals(25f, card.usagePercentage, 0.001f)
    }

    @Test
    fun `porcentaje de uso es cero si el cupo total es cero`() {
        val card = testCard(totalLimit = 0.0, availableLimit = 0.0)
        assertEquals(0f, card.usagePercentage, 0.001f)
    }

    @Test
    fun `tarjeta sin uso tiene 0 por ciento y totalmente usada tiene 100 por ciento`() {
        assertEquals(0f, testCard(totalLimit = 500.0, availableLimit = 500.0).usagePercentage, 0.001f)
        assertEquals(100f, testCard(totalLimit = 500.0, availableLimit = 0.0).usagePercentage, 0.001f)
    }

    @Test
    fun `hasAvailableCredit permite un monto igual al disponible`() {
        val card = testCard(availableLimit = 600.0)
        assertTrue(card.hasAvailableCredit(600.0))
        assertTrue(card.hasAvailableCredit(100.0))
    }

    @Test
    fun `hasAvailableCredit rechaza un monto mayor al disponible`() {
        val card = testCard(availableLimit = 600.0)
        assertFalse(card.hasAvailableCredit(600.01))
    }
}
