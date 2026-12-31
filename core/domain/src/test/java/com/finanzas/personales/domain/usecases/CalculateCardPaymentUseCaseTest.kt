package com.finanzas.personales.domain.usecases

import com.finanzas.personales.domain.repository.FinanceRepository
import com.finanzas.personales.domain.models.FinanceError
import com.finanzas.personales.domain.models.Result
import com.finanzas.personales.domain.models.date
import com.finanzas.personales.domain.models.testCard
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalculateCardPaymentUseCaseTest {

    private val repository = mockk<FinanceRepository>()
    private val useCase = CalculateCardPaymentUseCase(repository)
    private val cutoff = date(2025, 2, 15)

    @Test
    fun `id de tarjeta invalido devuelve error de validacion sin consultar el repositorio`() = runTest {
        listOf(0L, -5L).forEach { invalidId ->
            val result = useCase(invalidId, cutoff)

            assertTrue(result is Result.Error)
            assertTrue((result as Result.Error).error is FinanceError.ValidationError)
        }
        coVerify(exactly = 0) { repository.getCreditCardById(any()) }
        coVerify(exactly = 0) { repository.calculatePaymentForCutoff(any(), any()) }
    }

    @Test
    fun `tarjeta inexistente propaga el error y no calcula el pago`() = runTest {
        val notFound = Result.Error(FinanceError.NotFound("CreditCard", 7))
        coEvery { repository.getCreditCardById(7) } returns notFound

        val result = useCase(7, cutoff)

        assertEquals(notFound, result)
        coVerify(exactly = 0) { repository.calculatePaymentForCutoff(any(), any()) }
    }

    @Test
    fun `tarjeta existente delega el calculo al repositorio`() = runTest {
        coEvery { repository.getCreditCardById(1) } returns Result.Success(testCard(id = 1))
        coEvery { repository.calculatePaymentForCutoff(1, cutoff) } returns Result.Success(1_250.0)

        val result = useCase(1, cutoff)

        assertEquals(Result.Success(1_250.0), result)
        coVerify(exactly = 1) { repository.calculatePaymentForCutoff(1, cutoff) }
    }

    @Test
    fun `error del repositorio al calcular se propaga`() = runTest {
        val dbError = Result.Error(FinanceError.DatabaseError("falla"))
        coEvery { repository.getCreditCardById(1) } returns Result.Success(testCard(id = 1))
        coEvery { repository.calculatePaymentForCutoff(1, cutoff) } returns dbError

        assertEquals(dbError, useCase(1, cutoff))
    }
}
