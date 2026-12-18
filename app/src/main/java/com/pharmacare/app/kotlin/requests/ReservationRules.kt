package com.pharmacare.app.requests

import com.pharmacare.app.common.Config
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestStatus

/**
 * Fonctions métier pures pour l'expiration des réservations.
 * Appeler depuis un worker ou un rafraîchissement des demandes.
 * L'expiration seule ne libère PAS le stock : la mise à jour du stock doit être
 * exécutée dans une transaction de repository, une fois par demande.
 */
object ReservationRules {
    fun holdUntil(createdAtMillis: Long, holdHours: Long = Config.RESERVATION_HOLD_HOURS): Long {
        require(holdHours > 0) { "La durée de réservation doit être positive." }
        return createdAtMillis + holdHours * 60L * 60L * 1000L
    }

    fun remainingMillis(request: PharmacyRequest, nowMillis: Long = System.currentTimeMillis()): Long {
        if (request.type.name != "RESERVATION" || request.holdUntil <= 0L) return 0L
        if (request.status in setOf(RequestStatus.PICKED_UP, RequestStatus.CANCELLED, RequestStatus.EXPIRED)) {
            return 0L
        }
        return (request.holdUntil - nowMillis).coerceAtLeast(0L)
    }

    fun shouldExpire(request: PharmacyRequest, nowMillis: Long = System.currentTimeMillis()): Boolean =
        request.type.name == "RESERVATION" &&
            request.holdUntil > 0L &&
            nowMillis >= request.holdUntil &&
            request.status in setOf(RequestStatus.SENT, RequestStatus.PREPARING, RequestStatus.READY)

    fun nextStatusAfterDeadline(request: PharmacyRequest, nowMillis: Long = System.currentTimeMillis()): RequestStatus =
        if (shouldExpire(request, nowMillis)) RequestStatus.EXPIRED else request.status
}
