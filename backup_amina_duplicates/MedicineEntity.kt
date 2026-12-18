
package com.pharmacare.app.data.local.amina

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pharmacare.app.common.model.Medicine
import com.pharmacare.app.common.model.SyncStatus

@Entity(
    tableName = "medicines",
    indices = [Index("pharmacyId")]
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
    val syncStatus: String = SyncStatus.PENDING.name,
    val deleted: Boolean = false
)

fun MedicineEntity.toModel() = Medicine(
    id = id,
    pharmacyId = pharmacyId,
    name = name,
    category = category,
    price = price,
    quantity = quantity,
    stockCapacity = stockCapacity,
    lowStockThreshold = lowStockThreshold,
    available = available,
    updatedAt = updatedAt,
    syncStatus = SyncStatus.valueOf(syncStatus),
    deleted = deleted
)

fun Medicine.toEntity() = MedicineEntity(
    id = id,
    pharmacyId = pharmacyId,
    name = name,
    category = category,
    price = price,
    quantity = quantity,
    stockCapacity = stockCapacity,
    lowStockThreshold = lowStockThreshold,
    available = available,
    updatedAt = updatedAt,
    syncStatus = syncStatus.name,
    deleted = deleted
)
