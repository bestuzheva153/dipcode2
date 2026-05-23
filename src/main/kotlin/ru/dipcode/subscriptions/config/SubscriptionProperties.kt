package ru.dipcode.subscriptions.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.subscriptions")
data class SubscriptionProperties(
    val schedulerEnabled: Boolean = true,
    val reminderDaysBeforeEnd: Long = 3,
)
