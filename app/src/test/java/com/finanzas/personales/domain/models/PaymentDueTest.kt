package com.finanzas.personales.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentDueTest {

    private val dueDate = date(2025, 3, 10)
    private val payment = PaymentDue(
        card = testCard(),
        amount = 500.0,
        dueDate = dueDate,
        purchases = emptyList()
    )

    @Test
    fun `no esta vencido el mismo dia de pago`() {
        assertFalse(payment.isOverdue(date(2025, 3, 10)))
    }

    @Test
    fun `esta vencido al dia siguiente`() {
        assertTrue(payment.isOverdue(date(2025, 3, 11)))
    }

    @Test
    fun `no esta vencido antes de la fecha`() {
        assertFalse(payment.isOverdue(date(2025, 3, 1)))
    }

    @Test
    fun `dias hasta el vencimiento es positivo antes de la fecha y negativo despues`() {
        assertEquals(5, payment.daysUntilDue(date(2025, 3, 5)))
        assertEquals(0, payment.daysUntilDue(date(2025, 3, 10)))
        assertEquals(-2, payment.daysUntilDue(date(2025, 3, 12)))
    }

    @Test
    fun `dias hasta el vencimiento cruza fin de mes`() {
        assertEquals(10, payment.daysUntilDue(date(2025, 2, 28)))
    }

    @Test
    fun `isUpcoming incluye de 0 hasta el umbral`() {
        assertTrue(payment.isUpcoming(date(2025, 3, 10))) // hoy
        assertTrue(payment.isUpcoming(date(2025, 3, 9)))
        assertTrue(payment.isUpcoming(date(2025, 3, 7)))  // exactamente 3 dias
    }

    @Test
    fun `isUpcoming excluye lo que esta fuera del umbral o ya vencio`() {
        assertFalse(payment.isUpcoming(date(2025, 3, 6)))  // 4 dias
        assertFalse(payment.isUpcoming(date(2025, 3, 11))) // vencido
    }

    @Test
    fun `isUpcoming respeta un umbral personalizado`() {
        assertTrue(payment.isUpcoming(date(2025, 3, 3), daysThreshold = 7))
        assertFalse(payment.isUpcoming(date(2025, 3, 2), daysThreshold = 7))
    }
}
