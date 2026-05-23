package ru.dipcode.subscriptions.service

import ru.dipcode.subscriptions.api.SubscriptionResponse
import ru.dipcode.subscriptions.domain.Subscription

fun Subscription.toResponse(): SubscriptionResponse =
    SubscriptionResponse(
        id = requireNotNull(id),
        userId = userId,
        serviceName = serviceName,
        tariffName = tariffName,
        price = price,
        currency = currency,
        startDate = startDate,
        endDate = endDate,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
