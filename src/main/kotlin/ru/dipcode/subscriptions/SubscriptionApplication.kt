package ru.dipcode.subscriptions

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling
import ru.dipcode.subscriptions.config.SubscriptionProperties

@EnableScheduling
@SpringBootApplication
@EnableConfigurationProperties(SubscriptionProperties::class)
class SubscriptionApplication

fun main(args: Array<String>) {
    runApplication<SubscriptionApplication>(*args)
}
