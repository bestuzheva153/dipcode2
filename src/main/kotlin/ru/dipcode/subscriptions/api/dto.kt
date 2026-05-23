package ru.dipcode.subscriptions.api

import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import ru.dipcode.subscriptions.domain.SubscriptionStatus
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class CreateSubscriptionRequest(
    @field:NotNull
    val userId: UUID?,
    @field:NotBlank
    @field:Size(max = 120)
    val serviceName: String,
    @field:NotBlank
    @field:Size(max = 120)
    val tariffName: String,
    @field:DecimalMin("0.01")
    val price: BigDecimal,
    @field:Pattern(regexp = "[A-Z]{3}")
    val currency: String = "RUB",
    val startDate: LocalDate,
    val endDate: LocalDate,
)

data class ChangeSubscriptionStatusRequest(
    val status: SubscriptionStatus,
    val reason: String? = null,
)

data class ExtendSubscriptionRequest(
    val newEndDate: LocalDate,
)

data class SubscriptionResponse(
    val id: UUID,
    val userId: UUID,
    val serviceName: String,
    val tariffName: String,
    val price: BigDecimal,
    val currency: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val status: SubscriptionStatus,
    val createdAt: Instant?,
    val updatedAt: Instant?,
)

data class SubscriptionStatsResponse(
    val active: Long,
    val paused: Long,
    val cancelled: Long,
    val expired: Long,
)
