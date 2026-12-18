
package com.pharmacare.app.data.local.amina

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.pharmacare.app.common.model.Pharmacy
import com.pharmacare.app.common.model.SyncStatus

@Entity(tableName = "pharmacies")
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
    val syncStatus: String = SyncStatus.PENDING.name,
    val deleted: Boolean = false
)

fun PharmacyEntity.toModel() = Pharmacy(
    id = id,
    name = name,
    address = address,
    lat = lat,
    lng = lng,
    phone = phone,
    onDuty = onDuty,
    openingHours = openingHours,
    updatedAt = updatedAt,
    syncStatus = SyncStatus.valueOf(syncStatus),
    deleted = deleted
)

fun Pharmacy.toEntity() = PharmacyEntity(
    id = id,
    name = name,
    address = address,
    lat = lat,
    lng = lng,
    phone = phone,
    onDuty = onDuty,
    openingHours = openingHours,
    updatedAt = updatedAt,
    syncStatus = syncStatus.name,
    deleted = deleted
)
