package ru.dipcode.subscriptions.repository

import org.springframework.data.jpa.repository.JpaRepository
import ru.dipcode.subscriptions.domain.SubscriptionStatusHistory
import java.util.UUID

interface SubscriptionStatusHistoryRepository : JpaRepository<SubscriptionStatusHistory, UUID>
