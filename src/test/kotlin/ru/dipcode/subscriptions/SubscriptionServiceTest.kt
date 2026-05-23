package ru.dipcode.subscriptions

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.data.domain.PageRequest
import org.springframework.test.context.TestPropertySource
import ru.dipcode.subscriptions.api.CreateSubscriptionRequest
import ru.dipcode.subscriptions.domain.SubscriptionStatus
import ru.dipcode.subscriptions.service.InvalidSubscriptionException
import ru.dipcode.subscriptions.service.SubscriptionService
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertFailsWith

@SpringBootTest
@TestPropertySource(
    properties = [
        "spring.datasource.url=jdbc:h2:mem:subscription-service-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH",
        "app.subscriptions.scheduler-enabled=false",
    ],
)
class SubscriptionServiceTest {
    @Autowired
    private lateinit var service: SubscriptionService

    @Test
    fun `creates and reads subscription`() {
        val userId = UUID.randomUUID()

        val created = service.create(request(userId = userId, serviceName = "Netflix"))
        val loaded = service.getById(created.id)

        assertThat(loaded.userId).isEqualTo(userId)
        assertThat(loaded.serviceName).isEqualTo("Netflix")
        assertThat(loaded.status).isEqualTo(SubscriptionStatus.ACTIVE)
    }

    @Test
    fun `filters by user service and status`() {
        val userId = UUID.randomUUID()
        service.create(request(userId = userId, serviceName = "Spotify"))

        val page = service.findAll(
            userId = userId,
            serviceName = "Spotify",
            status = SubscriptionStatus.ACTIVE,
            startFrom = null,
            startTo = null,
            endFrom = null,
            endTo = null,
            pageable = PageRequest.of(0, 10),
        )

        assertThat(page.content).hasSize(1)
    }

    @Test
    fun `pauses and cancels subscription`() {
        val created = service.create(request())

        val paused = service.changeStatus(created.id, SubscriptionStatus.PAUSED, "test pause")
        val cancelled = service.changeStatus(created.id, SubscriptionStatus.CANCELLED, "test cancel")

        assertThat(paused.status).isEqualTo(SubscriptionStatus.PAUSED)
        assertThat(cancelled.status).isEqualTo(SubscriptionStatus.CANCELLED)
    }

    @Test
    fun `does not activate expired subscription without extension`() {
        val created = service.create(
            request(
                startDate = LocalDate.now().minusDays(20),
                endDate = LocalDate.now().minusDays(1),
            ),
        )

        assertThat(created.status).isEqualTo(SubscriptionStatus.EXPIRED)
        assertFailsWith<InvalidSubscriptionException> {
            service.changeStatus(created.id, SubscriptionStatus.ACTIVE, "reactivate")
        }
    }

    @Test
    fun `extends expired subscription and activates it`() {
        val created = service.create(
            request(
                startDate = LocalDate.now().minusDays(20),
                endDate = LocalDate.now().minusDays(1),
            ),
        )

        val extended = service.extend(created.id, LocalDate.now().plusDays(30))

        assertThat(extended.status).isEqualTo(SubscriptionStatus.ACTIVE)
        assertThat(extended.endDate).isAfter(LocalDate.now())
    }

    @Test
    fun `rejects invalid dates`() {
        assertFailsWith<InvalidSubscriptionException> {
            service.create(
                request(
                    startDate = LocalDate.now().plusDays(10),
                    endDate = LocalDate.now(),
                ),
            )
        }
    }

    private fun request(
        userId: UUID = UUID.randomUUID(),
        serviceName: String = "Kinopoisk",
        startDate: LocalDate = LocalDate.now(),
        endDate: LocalDate = LocalDate.now().plusMonths(1),
    ): CreateSubscriptionRequest =
        CreateSubscriptionRequest(
            userId = userId,
            serviceName = serviceName,
            tariffName = "Premium",
            price = BigDecimal("499.00"),
            currency = "RUB",
            startDate = startDate,
            endDate = endDate,
        )
}
