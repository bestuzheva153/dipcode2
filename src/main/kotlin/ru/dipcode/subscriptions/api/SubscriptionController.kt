package ru.dipcode.subscriptions.api

import jakarta.servlet.http.HttpServletResponse
import jakarta.validation.Valid
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import ru.dipcode.subscriptions.domain.SubscriptionStatus
import ru.dipcode.subscriptions.service.SubscriptionService
import java.time.LocalDate
import java.util.UUID

@RestController
@RequestMapping("/api/subscriptions")
class SubscriptionController(
    private val service: SubscriptionService,
) {
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(@Valid @RequestBody request: CreateSubscriptionRequest): SubscriptionResponse =
        service.create(request)

    @PatchMapping("/{id}/status")
    fun changeStatus(
        @PathVariable id: UUID,
        @RequestBody request: ChangeSubscriptionStatusRequest,
    ): SubscriptionResponse =
        service.changeStatus(id, request.status, request.reason)

    @PostMapping("/{id}/cancel")
    fun cancel(@PathVariable id: UUID): SubscriptionResponse =
        service.changeStatus(id, SubscriptionStatus.CANCELLED, "Cancelled by API request")

    @PostMapping("/{id}/pause")
    fun pause(@PathVariable id: UUID): SubscriptionResponse =
        service.changeStatus(id, SubscriptionStatus.PAUSED, "Paused by API request")

    @PostMapping("/{id}/extend")
    fun extend(@PathVariable id: UUID, @RequestBody request: ExtendSubscriptionRequest): SubscriptionResponse =
        service.extend(id, request.newEndDate)

    @GetMapping("/{id}")
    fun getById(@PathVariable id: UUID): SubscriptionResponse =
        service.getById(id)

    @GetMapping
    fun findAll(
        @RequestParam(required = false) userId: UUID?,
        @RequestParam(required = false) serviceName: String?,
        @RequestParam(required = false) status: SubscriptionStatus?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startFrom: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) startTo: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endFrom: LocalDate?,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) endTo: LocalDate?,
        pageable: Pageable,
    ): Page<SubscriptionResponse> =
        service.findAll(userId, serviceName, status, startFrom, startTo, endFrom, endTo, pageable)

    @GetMapping("/users/{userId}/active")
    fun getActiveByUser(@PathVariable userId: UUID): List<SubscriptionResponse> =
        service.getActiveByUser(userId)

    @GetMapping("/stats")
    fun stats(): SubscriptionStatsResponse =
        service.stats()

    @GetMapping("/export.csv")
    fun exportCsv(response: HttpServletResponse) {
        response.contentType = "text/csv"
        response.setHeader("Content-Disposition", "attachment; filename=subscriptions.csv")
        service.writeCsv(response.writer)
    }
}
