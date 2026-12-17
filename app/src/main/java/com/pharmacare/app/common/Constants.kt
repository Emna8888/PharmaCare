package com.pharmacare.app.common

import java.util.UUID

/** Firestore collection names. Use these constants, never raw strings. */
object FirestorePaths {
    const val USERS = "users"                 // users/{uid}
    const val PATIENTS = "patients"           // patients/{uid}
    const val TREATMENTS = "treatments"       // treatments/{id}
    const val DOSES = "doses"                 // treatments/{id}/doses/{doseId}
    const val PHARMACIES = "pharmacies"       // pharmacies/{id}
    const val MEDICINES = "medicines"         // pharmacies/{id}/medicines/{medicineId}
    const val REQUESTS = "requests"           // requests/{id}
}

/** Notification channel ids (created once by NotificationHelper). */
object NotificationChannels {
    const val DOSE_REMINDERS = "dose_reminders"
    const val REQUEST_UPDATES = "request_updates"
}

/** Time constants in milliseconds. All dates in the app are epoch millis (Long). */
object Millis {
    const val SECOND: Long = 1_000L
    const val MINUTE: Long = 60 * SECOND
    const val HOUR: Long = 60 * MINUTE
    const val DAY: Long = 24 * HOUR
}

object Ids {
    fun newId(): String = UUID.randomUUID().toString()
}
