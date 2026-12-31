package com.finanzas.personales.domain.models

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PurchaseTest {

    // ---------- Cuotas restantes / monto pendiente ----------

    @Test
    fun `cuotas restantes es total menos pagadas`() {
        val purchase = testPurchase(instantOf(2025, 1, 10), installments = 6, paidInstallments = 2)
        assertEquals(4, purchase.getRemainingInstallments())
    }

    @Test
    fun `cuotas restantes nunca es negativo`() {
        val purchase = testPurchase(instantOf(2025, 1, 10), installments = 3, paidInstallments = 5)
        assertEquals(0, purchase.getRemainingInstallments())
    }

    @Test
    fun `monto restante es cuotas restantes por valor de cuota`() {
        val purchase = testPurchase(
            instantOf(2025, 1, 10), installments = 6, installmentAmount = 50.0, paidInstallments = 2
        )
        assertEquals(200.0, purchase.getRemainingAmount(), 0.001)
    }

    @Test
    fun `isFullyPaid solo cuando no quedan cuotas`() {
        assertFalse(testPurchase(instantOf(2025, 1, 10), installments = 3, paidInstallments = 2).isFullyPaid())
        assertTrue(testPurchase(instantOf(2025, 1, 10), installments = 3, paidInstallments = 3).isFullyPaid())
    }

    // ---------- Fecha de vencimiento de cada cuota ----------

    @Test
    fun `compra antes del dia de corte va al corte del mismo mes`() {
        val purchase = testPurchase(instantOf(2025, 1, 10))
        assertEquals(date(2025, 1, 15), purchase.getInstallmentDueDate(1, cutoffDay = 15))
        assertEquals(date(2025, 2, 15), purchase.getInstallmentDueDate(2, cutoffDay = 15))
        assertEquals(date(2025, 3, 15), purchase.getInstallmentDueDate(3, cutoffDay = 15))
    }

    @Test
    fun `compra el mismo dia de corte va al siguiente corte`() {
        val purchase = testPurchase(instantOf(2025, 1, 15))
        assertEquals(date(2025, 2, 15), purchase.getInstallmentDueDate(1, cutoffDay = 15))
    }

    @Test
    fun `compra despues del dia de corte va al siguiente corte`() {
        val purchase = testPurchase(instantOf(2025, 1, 20))
        assertEquals(date(2025, 2, 15), purchase.getInstallmentDueDate(1, cutoffDay = 15))
    }

    @Test
    fun `compra en diciembre despues del corte pasa a enero del anio siguiente`() {
        val purchase = testPurchase(instantOf(2025, 12, 20))
        assertEquals(date(2026, 1, 15), purchase.getInstallmentDueDate(1, cutoffDay = 15))
        assertEquals(date(2026, 2, 15), purchase.getInstallmentDueDate(2, cutoffDay = 15))
    }

    @Test
    fun `las cuotas cruzan el cambio de anio correctamente`() {
        val purchase = testPurchase(instantOf(2025, 11, 20), installments = 3)
        assertEquals(date(2025, 12, 15), purchase.getInstallmentDueDate(1, cutoffDay = 15))
        assertEquals(date(2026, 1, 15), purchase.getInstallmentDueDate(2, cutoffDay = 15))
        assertEquals(date(2026, 2, 15), purchase.getInstallmentDueDate(3, cutoffDay = 15))
    }

    @Test
    fun `cuotas largas avanzan mas de un anio`() {
        val purchase = testPurchase(instantOf(2025, 3, 10), installments = 36)
        assertEquals(date(2025, 3, 15), purchase.getInstallmentDueDate(1, cutoffDay = 15))
        assertEquals(date(2026, 3, 15), purchase.getInstallmentDueDate(13, cutoffDay = 15))
        assertEquals(date(2028, 2, 15), purchase.getInstallmentDueDate(36, cutoffDay = 15))
    }

    @Test
    fun `dia de corte 31 se ajusta al ultimo dia de febrero en anio no bisiesto`() {
        val purchase = testPurchase(instantOf(2025, 1, 10))
        assertEquals(date(2025, 1, 31), purchase.getInstallmentDueDate(1, cutoffDay = 31))
        assertEquals(date(2025, 2, 28), purchase.getInstallmentDueDate(2, cutoffDay = 31))
        assertEquals(date(2025, 3, 31), purchase.getInstallmentDueDate(3, cutoffDay = 31))
    }

    @Test
    fun `dia de corte 31 se ajusta a 29 de febrero en anio bisiesto`() {
        val purchase = testPurchase(instantOf(2028, 1, 10))
        assertEquals(date(2028, 2, 29), purchase.getInstallmentDueDate(2, cutoffDay = 31))
    }

    @Test
    fun `dia de corte 31 se ajusta a 30 en meses de 30 dias`() {
        val purchase = testPurchase(instantOf(2025, 3, 10))
        assertEquals(date(2025, 4, 30), purchase.getInstallmentDueDate(2, cutoffDay = 31))
    }

    @Test
    fun `numero de cuota fuera de rango lanza excepcion`() {
        val purchase = testPurchase(instantOf(2025, 1, 10), installments = 3)
        listOf(0, 4, -1).forEach { invalid ->
            try {
                purchase.getInstallmentDueDate(invalid, cutoffDay = 15)
                fail("Se esperaba IllegalArgumentException para la cuota $invalid")
            } catch (expected: IllegalArgumentException) {
                // ok
            }
        }
    }

    // ---------- Cuotas que vencen en un corte ----------

    @Test
    fun `cuotas que vencen en un corte`() {
        val purchase = testPurchase(instantOf(2025, 1, 10), installments = 3)
        assertEquals(listOf(1), purchase.getInstallmentsDueInCutoff(date(2025, 1, 15), cutoffDay = 15))
        assertEquals(listOf(2), purchase.getInstallmentsDueInCutoff(date(2025, 2, 15), cutoffDay = 15))
        assertEquals(listOf(3), purchase.getInstallmentsDueInCutoff(date(2025, 3, 15), cutoffDay = 15))
    }

    @Test
    fun `corte sin cuotas devuelve lista vacia`() {
        val purchase = testPurchase(instantOf(2025, 1, 10), installments = 3)
        assertTrue(purchase.getInstallmentsDueInCutoff(date(2025, 4, 15), cutoffDay = 15).isEmpty())
        assertTrue(purchase.getInstallmentsDueInCutoff(date(2024, 12, 15), cutoffDay = 15).isEmpty())
    }

    @Test
    fun `la comparacion de corte solo usa anio y mes`() {
        // Corte 31 en febrero se ajusta al 28; el corte consultado puede traer cualquier dia del mes.
        val purchase = testPurchase(instantOf(2025, 1, 10), installments = 3)
        assertEquals(listOf(2), purchase.getInstallmentsDueInCutoff(date(2025, 2, 28), cutoffDay = 31))
        assertEquals(listOf(2), purchase.getInstallmentsDueInCutoff(date(2025, 2, 1), cutoffDay = 31))
    }

    @Test
    fun `detalle de cuotas contiene todas las cuotas con su fecha y monto`() {
        val purchase = testPurchase(instantOf(2025, 1, 10), installments = 3, installmentAmount = 75.0)
        val details = purchase.getInstallmentDetails(cutoffDay = 15)

        assertEquals(listOf(1, 2, 3), details.map { it.installmentNumber })
        assertEquals(listOf(75.0, 75.0, 75.0), details.map { it.installmentAmount })
        assertEquals(
            listOf(date(2025, 1, 15), date(2025, 2, 15), date(2025, 3, 15)),
            details.map { it.dueDate }
        )
    }
}
