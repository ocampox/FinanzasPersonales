package com.finanzas.personales.domain.usecases

import com.finanzas.personales.domain.repository.FinanceRepository
import com.finanzas.personales.domain.models.FinanceError
import com.finanzas.personales.domain.models.PaymentDue
import com.finanzas.personales.domain.models.Result
import com.finanzas.personales.domain.models.testCard
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * El caso de uso toma la fecha actual del reloj del sistema, por eso las pruebas
 * usan dias de pago (1 y 28, validos en cualquier mes) y verifican propiedades
 * que se cumplen sin importar el dia en que se ejecuten.
 */
class GetUpcomingPaymentsUseCaseTest {

    private val repository = mockk<FinanceRepository>()
    private val useCase = GetUpcomingPaymentsUseCase(repository)

    private fun today() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date

    private fun success(payments: Result<List<PaymentDue>>): List<PaymentDue> {
        assertTrue("Se esperaba Success pero fue $payments", payments is Result.Success)
        return (payments as Result.Success).data
    }

    @Test
    fun `sin tarjetas devuelve lista vacia`() = runTest {
        every { repository.getAllCreditCards() } returns flowOf(emptyList())
        every { repository.getAllPurchases() } returns flowOf(emptyList())

        assertTrue(success(useCase()).isEmpty())
    }

    @Test
    fun `tarjeta con monto cero en el corte no genera pago proximo`() = runTest {
        every { repository.getAllCreditCards() } returns flowOf(listOf(testCard(id = 1, paymentDay = 28)))
        every { repository.getAllPurchases() } returns flowOf(emptyList())
        coEvery { repository.calculatePaymentForCutoff(any(), any()) } returns Result.Success(0.0)

        assertTrue(success(useCase(daysAhead = 366)).isEmpty())
    }

    @Test
    fun `error al calcular el monto se trata como cero y no se incluye`() = runTest {
        every { repository.getAllCreditCards() } returns flowOf(listOf(testCard(id = 1, paymentDay = 28)))
        every { repository.getAllPurchases() } returns flowOf(emptyList())
        coEvery { repository.calculatePaymentForCutoff(any(), any()) } returns
            Result.Error(FinanceError.DatabaseError("falla"))

        assertTrue(success(useCase(daysAhead = 366)).isEmpty())
    }

    @Test
    fun `tarjeta con monto pendiente genera un pago con la proxima fecha de pago`() = runTest {
        val card = testCard(id = 1, cutoffDay = 15, paymentDay = 28)
        every { repository.getAllCreditCards() } returns flowOf(listOf(card))
        every { repository.getAllPurchases() } returns flowOf(emptyList())
        coEvery { repository.calculatePaymentForCutoff(1, any()) } returns Result.Success(300.0)

        val payments = success(useCase(daysAhead = 366))

        assertEquals(1, payments.size)
        val payment = payments.single()
        assertEquals(300.0, payment.amount, 0.001)
        assertEquals(card, payment.card)
        assertEquals(28, payment.dueDate.dayOfMonth)
        val daysUntil = payment.daysUntilDue(today())
        assertTrue("La fecha de pago no puede estar en el pasado: $daysUntil", daysUntil >= 0)
        assertTrue("La proxima fecha de pago debe estar a menos de ~1 mes: $daysUntil", daysUntil <= 31)
    }

    @Test
    fun `con daysAhead cero no se incluye ningun pago`() = runTest {
        every { repository.getAllCreditCards() } returns flowOf(listOf(testCard(id = 1, paymentDay = 28)))
        every { repository.getAllPurchases() } returns flowOf(emptyList())
        coEvery { repository.calculatePaymentForCutoff(any(), any()) } returns Result.Success(300.0)

        // El dia de pago 28 nunca cae "hoy" como proximo pago (si hoy es 28 el proximo es el mes siguiente).
        assertTrue(success(useCase(daysAhead = 0)).isEmpty())
    }

    @Test
    fun `los pagos se ordenan por fecha mas proxima primero`() = runTest {
        val cards = listOf(
            testCard(id = 1, paymentDay = 28),
            testCard(id = 2, paymentDay = 1)
        )
        every { repository.getAllCreditCards() } returns flowOf(cards)
        every { repository.getAllPurchases() } returns flowOf(emptyList())
        coEvery { repository.calculatePaymentForCutoff(any(), any()) } returns Result.Success(100.0)

        val payments = success(useCase(daysAhead = 366))

        assertEquals(2, payments.size)
        assertEquals(payments.map { it.dueDate }.sorted(), payments.map { it.dueDate })
    }

    @Test
    fun `una excepcion del repositorio se convierte en DatabaseError`() = runTest {
        every { repository.getAllCreditCards() } throws IllegalStateException("boom")

        val result = useCase()

        assertTrue(result is Result.Error)
        val error = (result as Result.Error).error
        assertTrue(error is FinanceError.DatabaseError)
        assertEquals("boom", (error as FinanceError.DatabaseError).message)
    }
}
