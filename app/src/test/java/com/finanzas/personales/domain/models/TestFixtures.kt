package com.finanzas.personales.domain.models

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/** Instante al mediodía de [year]-[month]-[day] en la zona horaria del sistema (la que usa Purchase). */
internal fun instantOf(year: Int, month: Int, day: Int): Instant =
    LocalDateTime(year, month, day, 12, 0).toInstant(TimeZone.currentSystemDefault())

internal fun testPurchase(
    purchaseDate: Instant,
    installments: Int = 3,
    installmentAmount: Double = 100.0,
    paidInstallments: Int = 0
) = Purchase(
    id = 1,
    cardId = 1,
    description = "Compra de prueba",
    totalAmount = installments * installmentAmount,
    installments = installments,
    installmentAmount = installmentAmount,
    paidInstallments = paidInstallments,
    purchaseDate = purchaseDate
)

internal fun testCard(
    id: Long = 1,
    totalLimit: Double = 1_000.0,
    availableLimit: Double = 600.0,
    cutoffDay: Int = 15,
    paymentDay: Int = 28
) = CreditCard(
    id = id,
    name = "Tarjeta $id",
    totalLimit = totalLimit,
    availableLimit = availableLimit,
    cutoffDay = cutoffDay,
    paymentDay = paymentDay,
    color = "#000000",
    createdAt = instantOf(2025, 1, 1),
    updatedAt = instantOf(2025, 1, 1)
)

internal fun date(year: Int, month: Int, day: Int) = LocalDate(year, month, day)
