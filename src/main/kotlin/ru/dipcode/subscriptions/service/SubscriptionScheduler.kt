package ru.dipcode.subscriptions.service

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import ru.dipcode.subscriptions.config.SubscriptionProperties
import ru.dipcode.subscriptions.repository.SubscriptionRepository
import java.time.LocalDate

@Component
class SubscriptionScheduler(
    private val subscriptions: SubscriptionRepository,
    private val properties: SubscriptionProperties,
) {
    @Scheduled(fixedDelayString = "\${app.subscriptions.scheduler-delay:60000}")
    @Transactional
    fun expireOutdatedSubscriptions() {
        if (!properties.schedulerEnabled) return
        subscriptions.expireOutdated(LocalDate.now())
    }
}
