
package com.pharmacare.app.data.local.amina

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestItem
import com.pharmacare.app.common.model.RequestStatus
import com.pharmacare.app.common.model.RequestType
import com.pharmacare.app.common.model.SyncStatus
import org.json.JSONArray
import org.json.JSONObject

@Entity(
    tableName = "pharmacy_requests",
    indices = [
        Index("patientId"),
        Index("pharmacyId"),
        Index("status")
    ]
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
    val syncStatus: String = SyncStatus.PENDING.name,
    val deleted: Boolean = false
)

private fun List<RequestItem>.toJson(): String {
    val array = JSONArray()
    forEach { item ->
        array.put(
            JSONObject()
                .put("medicineId", item.medicineId)
                .put("medicineName", item.medicineName)
                .put("quantity", item.quantity)
        )
    }
    return array.toString()
}

private fun String.toRequestItems(): List<RequestItem> {
    val array = JSONArray(this)
    return List(array.length()) { index ->
        val item = array.getJSONObject(index)
        RequestItem(
            medicineId = item.optString("medicineId"),
            medicineName = item.optString("medicineName"),
            quantity = item.optInt("quantity", 1)
        )
    }
}

fun RequestEntity.toModel() = PharmacyRequest(
    id = id,
    patientId = patientId,
    patientName = patientName,
    patientPhone = patientPhone,
    pharmacyId = pharmacyId,
    pharmacyName = pharmacyName,
    type = RequestType.valueOf(type),
    items = itemsJson.toRequestItems(),
    prescriptionPhotoUrl = prescriptionPhotoUrl,
    note = note,
    status = RequestStatus.valueOf(status),
    holdUntil = holdUntil,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = SyncStatus.valueOf(syncStatus),
    deleted = deleted
)

fun PharmacyRequest.toEntity() = RequestEntity(
    id = id,
    patientId = patientId,
    patientName = patientName,
    patientPhone = patientPhone,
    pharmacyId = pharmacyId,
    pharmacyName = pharmacyName,
    type = type.name,
    itemsJson = items.toJson(),
    prescriptionPhotoUrl = prescriptionPhotoUrl,
    note = note,
    status = status.name,
    holdUntil = holdUntil,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus.name,
    deleted = deleted
)
