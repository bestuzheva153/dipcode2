package ru.dipcode.subscriptions.api

import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import ru.dipcode.subscriptions.service.InvalidSubscriptionException
import ru.dipcode.subscriptions.service.SubscriptionNotFoundException

@RestControllerAdvice
class RestExceptionHandler {
    @ExceptionHandler(SubscriptionNotFoundException::class)
    fun notFound(ex: SubscriptionNotFoundException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.message ?: "Subscription not found")

    @ExceptionHandler(InvalidSubscriptionException::class)
    fun invalid(ex: InvalidSubscriptionException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.message ?: "Invalid subscription operation")

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun validation(ex: MethodArgumentNotValidException): ProblemDetail =
        ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            ex.bindingResult.fieldErrors.joinToString { "${it.field}: ${it.defaultMessage}" },
        )
}
