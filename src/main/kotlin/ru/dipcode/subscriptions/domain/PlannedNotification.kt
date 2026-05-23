package ru.dipcode.subscriptions.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "planned_notifications")
class PlannedNotification(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    var id: UUID? = null,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subscription_id", nullable = false)
    var subscription: Subscription,

    @Column(nullable = false)
    var notifyAt: LocalDate,

    @Column(nullable = false, length = 500)
    var message: String,

    @Column(nullable = false)
    var createdAt: Instant = Instant.now(),

    var sentAt: Instant? = null,
)
