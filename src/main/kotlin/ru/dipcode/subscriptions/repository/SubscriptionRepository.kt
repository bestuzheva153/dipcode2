package ru.dipcode.subscriptions.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import ru.dipcode.subscriptions.domain.Subscription
import ru.dipcode.subscriptions.domain.SubscriptionStatus
import java.time.LocalDate
import java.util.UUID

interface SubscriptionRepository : JpaRepository<Subscription, UUID>, JpaSpecificationExecutor<Subscription> {
    fun countByStatus(status: SubscriptionStatus): Long
    fun findByUserIdAndStatus(userId: UUID, status: SubscriptionStatus): List<Subscription>

    @Modifying
    @Query(
        """
        update Subscription s
        set s.status = 'EXPIRED'
        where s.status in ('ACTIVE', 'PAUSED') and s.endDate < :today
        """,
    )
    fun expireOutdated(today: LocalDate): Int
}
