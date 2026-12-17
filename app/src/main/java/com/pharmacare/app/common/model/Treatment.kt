package com.pharmacare.app.common.model

/** Owner: Emna. Firestore: treatments/{id} */
data class Treatment(
    val id: String = "",
    val patientId: String = "",
    val medicineName: String = "",
    val dosage: String = "",            // e.g. "1 capsule" or "500 mg"
    val frequencyHours: Int = 8,        // one dose every X hours
    val startDate: Long = 0L,
    val durationDays: Int = 1,
    val pillsTotal: Int = 0,
    val pillsLeft: Int = 0,
    val status: TreatmentStatus = TreatmentStatus.ACTIVE,
    val updatedAt: Long = 0L,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deleted: Boolean = false
)

/**
 * Owner: Emna. Firestore: treatments/{id}/doses/{doseId}
 * patientId and medicineName are copied from the treatment so a screen can list
 * "all my doses" without loading the treatments first.
 */
data class DoseLog(
    val id: String = "",
    val treatmentId: String = "",
    val patientId: String = "",
    val medicineName: String = "",
    val scheduledAt: Long = 0L,
    val takenAt: Long = 0L,             // 0 = not taken
    val status: DoseStatus = DoseStatus.PENDING,
    val updatedAt: Long = 0L,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deleted: Boolean = false
)
