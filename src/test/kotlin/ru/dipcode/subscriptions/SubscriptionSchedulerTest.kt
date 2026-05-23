package ru.dipcode.subscriptions

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.TestPropertySource
import ru.dipcode.subscriptions.api.CreateSubscriptionRequest
import ru.dipcode.subscriptions.domain.SubscriptionStatus
import ru.dipcode.subscriptions.service.SubscriptionScheduler
import ru.dipcode.subscriptions.service.SubscriptionService
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

@SpringBootTest
@TestPropertySource(
    properties = [
        "spring.datasource.url=jdbc:h2:mem:subscription-scheduler-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "app.subscriptions.scheduler-enabled=true",
    ],
)
class SubscriptionSchedulerTest {
    @Autowired
    private lateinit var service: SubscriptionService

    @Autowired
    private lateinit var scheduler: SubscriptionScheduler

    @Test
    fun `scheduler expires outdated active subscriptions`() {
        val subscription = service.create(
            CreateSubscriptionRequest(
                userId = UUID.randomUUID(),
                serviceName = "Cloud",
                tariffName = "Basic",
                price = BigDecimal("199.00"),
                currency = "RUB",
                startDate = LocalDate.now().minusMonths(2),
                endDate = LocalDate.now().minusDays(1),
            ),
        )

        scheduler.expireOutdatedSubscriptions()

        assertThat(service.getById(subscription.id).status).isEqualTo(SubscriptionStatus.EXPIRED)
    }
}
