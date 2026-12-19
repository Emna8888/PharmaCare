package com.pharmacare.app.data.local.amina

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entités locales séparées des modèles partagés de common/model.
 * updatedAt est en millisecondes epoch ; syncStatus vaut SYNCED ou PENDING.
 */
@Entity(tableName = "amina_pharmacies", indices = [Index("updatedAt")])
data class PharmacyEntity(
    @PrimaryKey val id: String,
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double,
    val phone: String,
    val onDuty: Boolean,
    val openingHours: String,
    val updatedAt: Long,
    val syncStatus: String = "PENDING",
    val deleted: Boolean = false
)

@Entity(
    tableName = "amina_medicines",
    indices = [Index("pharmacyId"), Index("updatedAt")]
)
data class MedicineEntity(
    @PrimaryKey val id: String,
    val pharmacyId: String,
    val name: String,
    val category: String,
    val price: Double,
    val quantity: Int,
    val stockCapacity: Int,
    val lowStockThreshold: Int,
    val available: Boolean,
    val updatedAt: Long,
    val syncStatus: String = "PENDING",
    val deleted: Boolean = false
)

@Entity(
    tableName = "amina_requests",
    indices = [Index("patientId"), Index("pharmacyId"), Index("status"), Index("updatedAt")]
)
data class RequestEntity(
    @PrimaryKey val id: String,
    val patientId: String,
    val patientName: String,
    val patientPhone: String,
    val pharmacyId: String,
    val pharmacyName: String,
    val type: String,
    val itemsJson: String,
    val prescriptionPhotoUrl: String,
    val note: String,
    val status: String,
    val holdUntil: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String = "PENDING",
    val deleted: Boolean = false
)
