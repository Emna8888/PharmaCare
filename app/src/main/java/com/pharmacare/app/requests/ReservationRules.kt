package com.pharmacare.app.requests

import com.pharmacare.app.common.Config
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestStatus
import com.pharmacare.app.common.model.RequestType

/** Règles métier pures pour les réservations, indépendantes de l'interface Android. */
object ReservationRules {
    fun holdUntil(
        createdAtMillis: Long,
        holdHours: Long = Config.RESERVATION_HOLD_HOURS
    ): Long {
        require(holdHours > 0L) { "La durée de réservation doit être positive." }
        return createdAtMillis + holdHours * MILLIS_PER_HOUR
    }

    fun remainingMillis(
        request: PharmacyRequest,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        if (request.type != RequestType.RESERVATION || request.holdUntil <= 0L) return 0L
        if (request.status in terminalStatuses) return 0L
        return (request.holdUntil - nowMillis).coerceAtLeast(0L)
    }

    fun shouldExpire(
        request: PharmacyRequest,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = request.type == RequestType.RESERVATION &&
        request.holdUntil > 0L &&
        nowMillis >= request.holdUntil &&
        request.status in activeStatuses

    fun nextStatusAfterDeadline(
        request: PharmacyRequest,
        nowMillis: Long = System.currentTimeMillis()
    ): RequestStatus = if (shouldExpire(request, nowMillis)) RequestStatus.EXPIRED else request.status

    private val terminalStatuses = setOf(
        RequestStatus.PICKED_UP,
        RequestStatus.CANCELLED,
        RequestStatus.EXPIRED
    )

    private val activeStatuses = setOf(
        RequestStatus.SENT,
        RequestStatus.PREPARING,
        RequestStatus.READY
    )

    private const val MILLIS_PER_HOUR = 60L * 60L * 1_000L
}
