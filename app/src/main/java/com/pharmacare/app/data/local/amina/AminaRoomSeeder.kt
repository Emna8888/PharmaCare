
package com.pharmacare.app.data.local.amina

import androidx.room.withTransaction
import com.pharmacare.app.common.fake.FakeData
import org.json.JSONArray
import org.json.JSONObject

/**
 * Initialise les données de démonstration une seule fois,
 * lorsque la base de données est encore vide.
 */
suspend fun seedAminaDatabaseIfEmpty(
    database: PharmaCareDatabase
) {
    database.withTransaction {
        val pharmacyDao = database.pharmacyDao()
        val medicineDao = database.medicineDao()
        val requestDao = database.requestDao()

        // Ne pas réinitialiser les données d'un utilisateur existant.
        if (pharmacyDao.getAll().isNotEmpty()) {
            return@withTransaction
        }

        pharmacyDao.upsertAll(
            FakeData.pharmacies.map { pharmacy ->
                PharmacyEntity(
                    id = pharmacy.id,
                    name = pharmacy.name,
                    address = pharmacy.address,
                    lat = pharmacy.lat,
                    lng = pharmacy.lng,
                    phone = pharmacy.phone,
                    onDuty = pharmacy.onDuty,
                    openingHours = pharmacy.openingHours,
                    updatedAt = pharmacy.updatedAt,
                    syncStatus = pharmacy.syncStatus.name,
                    deleted = pharmacy.deleted
                )
            }
        )

        medicineDao.upsertAll(
            FakeData.medicines.map { medicine ->
                MedicineEntity(
                    id = medicine.id,
                    pharmacyId = medicine.pharmacyId,
                    name = medicine.name,
                    category = medicine.category,
                    price = medicine.price,
                    quantity = medicine.quantity,
                    stockCapacity = medicine.stockCapacity,
                    lowStockThreshold = medicine.lowStockThreshold,
                    available = medicine.available,
                    updatedAt = medicine.updatedAt,
                    syncStatus = medicine.syncStatus.name,
                    deleted = medicine.deleted
                )
            }
        )

        requestDao.upsertAll(
            FakeData.requests.map { request ->
                val itemsJson = JSONArray()

                request.items.forEach { item ->
                    itemsJson.put(
                        JSONObject()
                            .put("medicineId", item.medicineId)
                            .put("medicineName", item.medicineName)
                            .put("quantity", item.quantity)
                    )
                }

                RequestEntity(
                    id = request.id,
                    patientId = request.patientId,
                    patientName = request.patientName,
                    patientPhone = request.patientPhone,
                    pharmacyId = request.pharmacyId,
                    pharmacyName = request.pharmacyName,
                    type = request.type.name,
                    itemsJson = itemsJson.toString(),
                    prescriptionPhotoUrl = request.prescriptionPhotoUrl,
                    note = request.note,
                    status = request.status.name,
                    holdUntil = request.holdUntil,
                    createdAt = request.createdAt,
                    updatedAt = request.updatedAt,
                    syncStatus = request.syncStatus.name,
                    deleted = request.deleted
                )
            }
        )
    }
}
