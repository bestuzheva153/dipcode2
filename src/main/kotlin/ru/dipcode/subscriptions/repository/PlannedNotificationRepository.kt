package ru.dipcode.subscriptions.repository

import org.springframework.data.jpa.repository.JpaRepository
import ru.dipcode.subscriptions.domain.PlannedNotification
import java.util.UUID

interface PlannedNotificationRepository : JpaRepository<PlannedNotification, UUID> {
    fun existsBySubscriptionId(subscriptionId: UUID): Boolean
}
