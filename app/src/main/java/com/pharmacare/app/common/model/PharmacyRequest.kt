package com.pharmacare.app.common.model

data class RequestItem(
    val medicineId: String = "",
    val medicineName: String = "",
    val quantity: Int = 1
)

/**
 * Owner: Amina. Firestore: requests/{id}
 * Names and phones are copied into the request when it is created, so neither
 * of us needs the other's repository to display them.
 * holdUntil (epoch millis) is the end of the reservation hold; 0 = no hold.
 */
data class PharmacyRequest(
    val id: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val patientPhone: String = "",
    val pharmacyId: String = "",
    val pharmacyName: String = "",
    val type: RequestType = RequestType.PRESCRIPTION,
    val items: List<RequestItem> = emptyList(),
    val prescriptionPhotoUrl: String = "",
    val note: String = "",
    val status: RequestStatus = RequestStatus.SENT,
    val holdUntil: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deleted: Boolean = false
)
