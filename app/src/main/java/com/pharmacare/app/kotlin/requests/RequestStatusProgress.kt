package com.pharmacare.app.requests

import com.pharmacare.app.common.model.RequestStatus

/** Valeur de progression utilisable par une ProgressBar Android (max = 4). */
object RequestStatusProgress {
    fun value(status: RequestStatus): Int = when (status) {
        RequestStatus.SENT -> 1
        RequestStatus.PREPARING -> 2
        RequestStatus.READY -> 3
        RequestStatus.PICKED_UP -> 4
        RequestStatus.EXPIRED, RequestStatus.CANCELLED -> 0
    }

    fun label(status: RequestStatus): String = when (status) {
        RequestStatus.SENT -> "Reçue"
        RequestStatus.PREPARING -> "En préparation"
        RequestStatus.READY -> "Prête"
        RequestStatus.PICKED_UP -> "Récupérée"
        RequestStatus.EXPIRED -> "Expirée"
        RequestStatus.CANCELLED -> "Annulée"
    }
}
