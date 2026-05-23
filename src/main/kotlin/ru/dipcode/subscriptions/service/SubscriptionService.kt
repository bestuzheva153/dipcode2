package ru.dipcode.subscriptions.service

import jakarta.persistence.criteria.Predicate
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.domain.Specification
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.dipcode.subscriptions.api.CreateSubscriptionRequest
import ru.dipcode.subscriptions.api.SubscriptionResponse
import ru.dipcode.subscriptions.api.SubscriptionStatsResponse
import ru.dipcode.subscriptions.config.SubscriptionProperties
import ru.dipcode.subscriptions.domain.PlannedNotification
import ru.dipcode.subscriptions.domain.Subscription
import ru.dipcode.subscriptions.domain.SubscriptionStatus
import ru.dipcode.subscriptions.domain.SubscriptionStatusHistory
import ru.dipcode.subscriptions.repository.PlannedNotificationRepository
import ru.dipcode.subscriptions.repository.SubscriptionRepository
import ru.dipcode.subscriptions.repository.SubscriptionStatusHistoryRepository
import java.io.PrintWriter
import java.time.LocalDate
import java.util.UUID

@Service
class SubscriptionService(
    private val subscriptions: SubscriptionRepository,
    private val history: SubscriptionStatusHistoryRepository,
    private val notifications: PlannedNotificationRepository,
    private val properties: SubscriptionProperties,
) {
    @Transactional
    fun create(request: CreateSubscriptionRequest): SubscriptionResponse {
        validateDates(request.startDate, request.endDate)
        val subscription = subscriptions.save(
            Subscription(
                userId = requireNotNull(request.userId),
                serviceName = request.serviceName.trim(),
                tariffName = request.tariffName.trim(),
                price = request.price,
                currency = request.currency,
                startDate = request.startDate,
                endDate = request.endDate,
                status = if (request.endDate < LocalDate.now()) SubscriptionStatus.EXPIRED else SubscriptionStatus.ACTIVE,
            ),
        )
        addHistory(subscription, subscription.status, "Subscription created")
        planReminder(subscription)
        return subscription.toResponse()
    }

    @Transactional
    fun changeStatus(id: UUID, status: SubscriptionStatus, reason: String?): SubscriptionResponse {
        val subscription = find(id)
        if (subscription.status == SubscriptionStatus.CANCELLED && status != SubscriptionStatus.CANCELLED) {
            throw InvalidSubscriptionException("Cancelled subscription cannot be reactivated")
        }
        if (status == SubscriptionStatus.ACTIVE && subscription.endDate < LocalDate.now()) {
            throw InvalidSubscriptionException("Expired subscription cannot be activated without extension")
        }
        if (subscription.status == SubscriptionStatus.EXPIRED && status != SubscriptionStatus.EXPIRED) {
            throw InvalidSubscriptionException("Expired subscription must be extended before activation")
        }
        subscription.status = status
        addHistory(subscription, status, reason ?: "Status changed to $status")
        return subscription.toResponse()
    }

    @Transactional
    fun extend(id: UUID, newEndDate: LocalDate): SubscriptionResponse {
        val subscription = find(id)
        if (newEndDate <= subscription.endDate) {
            throw InvalidSubscriptionException("New end date must be after current end date")
        }
        subscription.endDate = newEndDate
        if (subscription.status == SubscriptionStatus.EXPIRED) {
            subscription.status = SubscriptionStatus.ACTIVE
            addHistory(subscription, SubscriptionStatus.ACTIVE, "Subscription extended and activated")
        }
        planReminder(subscription)
        return subscription.toResponse()
    }

    @Transactional(readOnly = true)
    fun getById(id: UUID): SubscriptionResponse =
        find(id).toResponse()

    @Transactional(readOnly = true)
    fun findAll(
        userId: UUID?,
        serviceName: String?,
        status: SubscriptionStatus?,
        startFrom: LocalDate?,
        startTo: LocalDate?,
        endFrom: LocalDate?,
        endTo: LocalDate?,
        pageable: Pageable,
    ): Page<SubscriptionResponse> =
        subscriptions.findAll(filter(userId, serviceName, status, startFrom, startTo, endFrom, endTo), pageable)
            .map { it.toResponse() }

    @Transactional(readOnly = true)
    fun getActiveByUser(userId: UUID): List<SubscriptionResponse> =
        subscriptions.findByUserIdAndStatus(userId, SubscriptionStatus.ACTIVE).map { it.toResponse() }

    @Transactional(readOnly = true)
    fun stats(): SubscriptionStatsResponse =
        SubscriptionStatsResponse(
            active = subscriptions.countByStatus(SubscriptionStatus.ACTIVE),
            paused = subscriptions.countByStatus(SubscriptionStatus.PAUSED),
            cancelled = subscriptions.countByStatus(SubscriptionStatus.CANCELLED),
            expired = subscriptions.countByStatus(SubscriptionStatus.EXPIRED),
        )

    @Transactional(readOnly = true)
    fun writeCsv(writer: PrintWriter) {
        writer.println("id,userId,serviceName,tariffName,price,currency,startDate,endDate,status")
        subscriptions.findAll().forEach {
            writer.println(
                listOf(
                    it.id,
                    it.userId,
                    csv(it.serviceName),
                    csv(it.tariffName),
                    it.price,
                    it.currency,
                    it.startDate,
                    it.endDate,
                    it.status,
                ).joinToString(","),
            )
        }
    }

    fun find(id: UUID): Subscription =
        subscriptions.findById(id).orElseThrow { SubscriptionNotFoundException("Subscription $id not found") }

    fun addHistory(subscription: Subscription, status: SubscriptionStatus, message: String?) {
        history.save(SubscriptionStatusHistory(subscription = subscription, status = status, message = message))
    }

    private fun validateDates(startDate: LocalDate, endDate: LocalDate) {
        if (endDate < startDate) {
            throw InvalidSubscriptionException("End date must be greater than or equal to start date")
        }
    }

    private fun planReminder(subscription: Subscription) {
        val id = subscription.id ?: return
        if (notifications.existsBySubscriptionId(id)) return
        val notifyAt = subscription.endDate.minusDays(properties.reminderDaysBeforeEnd)
        notifications.save(
            PlannedNotification(
                subscription = subscription,
                notifyAt = notifyAt,
                message = "Subscription ${subscription.serviceName} ends at ${subscription.endDate}",
            ),
        )
    }

    private fun filter(
        userId: UUID?,
        serviceName: String?,
        status: SubscriptionStatus?,
        startFrom: LocalDate?,
        startTo: LocalDate?,
        endFrom: LocalDate?,
        endTo: LocalDate?,
    ): Specification<Subscription> =
        Specification { root, _, cb ->
            val predicates = mutableListOf<Predicate>()
            userId?.let { predicates += cb.equal(root.get<UUID>("userId"), it) }
            serviceName?.let { predicates += cb.equal(cb.lower(root.get("serviceName")), it.lowercase()) }
            status?.let { predicates += cb.equal(root.get<SubscriptionStatus>("status"), it) }
            startFrom?.let { predicates += cb.greaterThanOrEqualTo(root.get("startDate"), it) }
            startTo?.let { predicates += cb.lessThanOrEqualTo(root.get("startDate"), it) }
            endFrom?.let { predicates += cb.greaterThanOrEqualTo(root.get("endDate"), it) }
            endTo?.let { predicates += cb.lessThanOrEqualTo(root.get("endDate"), it) }
            cb.and(*predicates.toTypedArray())
        }

    private fun csv(value: String): String =
        "\"${value.replace("\"", "\"\"")}\""
}

class SubscriptionNotFoundException(message: String) : RuntimeException(message)
class InvalidSubscriptionException(message: String) : RuntimeException(message)
