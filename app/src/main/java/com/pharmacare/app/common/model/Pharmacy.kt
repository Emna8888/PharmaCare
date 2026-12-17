package com.pharmacare.app.common.model

/** Owner: Amina. Firestore: pharmacies/{id}  (id = the pharmacist's uid) */
data class Pharmacy(
    val id: String = "",
    val name: String = "",
    val address: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val phone: String = "",
    val onDuty: Boolean = false,
    val openingHours: String = "",
    val updatedAt: Long = 0L,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deleted: Boolean = false
)

/**
 * Owner: Amina. Firestore: pharmacies/{id}/medicines/{medicineId}
 * stockCapacity is the "full shelf" quantity, used as the max of the
 * stock ProgressBar (quantity / stockCapacity).
 */
data class Medicine(
    val id: String = "",
    val pharmacyId: String = "",
    val name: String = "",
    val category: String = "",
    val price: Double = 0.0,
    val quantity: Int = 0,
    val stockCapacity: Int = 100,
    val lowStockThreshold: Int = 5,
    val available: Boolean = true,
    val updatedAt: Long = 0L,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val deleted: Boolean = false
)
