package com.pharmacare.app.common.model

/**
 * Owner: Emna. Firestore: users/{uid}
 *
 * All fields have default values on purpose: Firestore needs a no-argument
 * constructor to turn a document back into an object.
 * Dates are epoch milliseconds (0 = not set).
 */
data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.PATIENT,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deleted: Boolean = false
)

/** Owner: Emna. Firestore: patients/{uid} */
data class PatientProfile(
    val uid: String = "",
    val birthDate: Long = 0L,
    val allergies: String = "",
    val caregiverName: String = "",
    val caregiverPhone: String = "",
    val reminderLeadMinutes: Int = 5,
    val notificationsEnabled: Boolean = true,
    val language: String = "fr",
    val darkTheme: Boolean = false,
    val updatedAt: Long = 0L,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deleted: Boolean = false
)
