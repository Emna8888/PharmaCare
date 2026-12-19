
package com.pharmacare.app.data.local.amina

import androidx.room.withTransaction
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.Config
import com.pharmacare.app.common.model.Medicine
import com.pharmacare.app.common.model.Pharmacy
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestItem
import com.pharmacare.app.common.model.RequestStatus
import com.pharmacare.app.common.model.RequestType
import com.pharmacare.app.common.model.SyncStatus
import com.pharmacare.app.common.repository.MedicineRepository
import com.pharmacare.app.common.repository.PharmacyRepository
import com.pharmacare.app.common.repository.RequestRepository
import com.pharmacare.app.requests.ReservationRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private fun String.toSyncStatus(): SyncStatus =
    runCatching { SyncStatus.valueOf(this) }
        .getOrDefault(SyncStatus.PENDING)

private fun PharmacyEntity.toModel() = Pharmacy(
    id = id,
    name = name,
    address = address,
    lat = lat,
    lng = lng,
    phone = phone,
    onDuty = onDuty,
    openingHours = openingHours,
    updatedAt = updatedAt,
    syncStatus = syncStatus.toSyncStatus(),
    deleted = deleted
)

private fun Pharmacy.toEntity(now: Long = System.currentTimeMillis()) =
    PharmacyEntity(
        id = id,
        name = name,
        address = address,
        lat = lat,
        lng = lng,
        phone = phone,
        onDuty = onDuty,
        openingHours = openingHours,
        updatedAt = now,
        syncStatus = SyncStatus.PENDING.name,
        deleted = deleted
    )

private fun MedicineEntity.toModel() = Medicine(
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
    syncStatus = syncStatus.toSyncStatus(),
    deleted = deleted
)

private fun Medicine.toEntity(now: Long = System.currentTimeMillis()) =
    MedicineEntity(
        id = id,
        pharmacyId = pharmacyId,
        name = name,
        category = category,
        price = price,
        quantity = quantity,
        stockCapacity = stockCapacity,
        lowStockThreshold = lowStockThreshold,
        available = quantity > 0,
        updatedAt = now,
        syncStatus = SyncStatus.PENDING.name,
        deleted = deleted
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
    return runCatching {
        val array = JSONArray(this)
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            RequestItem(
                medicineId = item.optString("medicineId"),
                medicineName = item.optString("medicineName"),
                quantity = item.optInt("quantity", 1)
            )
        }
    }.getOrDefault(emptyList())
}

private fun RequestEntity.toModel() = PharmacyRequest(
    id = id,
    patientId = patientId,
    patientName = patientName,
    patientPhone = patientPhone,
    pharmacyId = pharmacyId,
    pharmacyName = pharmacyName,
    type = runCatching { RequestType.valueOf(type) }
        .getOrDefault(RequestType.PRESCRIPTION),
    items = itemsJson.toRequestItems(),
    prescriptionPhotoUrl = prescriptionPhotoUrl,
    note = note,
    status = runCatching { RequestStatus.valueOf(status) }
        .getOrDefault(RequestStatus.SENT),
    holdUntil = holdUntil,
    createdAt = createdAt,
    updatedAt = updatedAt,
    syncStatus = syncStatus.toSyncStatus(),
    deleted = deleted
)

private fun PharmacyRequest.toEntity(
    now: Long = System.currentTimeMillis()
) = RequestEntity(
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
    updatedAt = now,
    syncStatus = SyncStatus.PENDING.name,
    deleted = deleted
)

class RoomPharmacyRepository(
    private val dao: PharmacyDao
) : PharmacyRepository {

    override fun observeAll(): Flow<List<Pharmacy>> =
        dao.observeAll().map { rows -> rows.map { it.toModel() } }

    override suspend fun getAll(): List<Pharmacy> =
        dao.getAll().map { it.toModel() }

    override suspend fun getById(id: String): Pharmacy? =
        dao.getById(id)?.toModel()

    override suspend fun save(pharmacy: Pharmacy): AppResult<Unit> {
        return try {
            if (pharmacy.id.isBlank() || pharmacy.name.isBlank()) {
                AppResult.Failure(
                    "L'identifiant et le nom de la pharmacie sont obligatoires."
                )
            } else {
                dao.upsert(pharmacy.toEntity())
                AppResult.Success(Unit)
            }
        } catch (e: Exception) {
            AppResult.Failure(
                e.message ?: "Erreur lors de l'enregistrement de la pharmacie.",
                e
            )
        }
    }
}


class RoomMedicineRepository(
    private val database: PharmaCareDatabase
) : MedicineRepository {

    private val dao get() = database.medicineDao()

    override fun observeByPharmacy(
        pharmacyId: String
    ): Flow<List<Medicine>> =
        dao.observeByPharmacy(pharmacyId)
            .map { rows -> rows.map { it.toModel() } }

    override suspend fun getById(id: String): Medicine? =
        dao.getById(id)?.toModel()

    override suspend fun save(medicine: Medicine): AppResult<Unit> {
        return try {
            when {
                medicine.id.isBlank() ||
                        medicine.pharmacyId.isBlank() ->
                    AppResult.Failure(
                        "L'identifiant du médicament et celui de la pharmacie sont obligatoires."
                    )

                medicine.name.isBlank() ->
                    AppResult.Failure(
                        "Le nom du médicament est obligatoire."
                    )

                !medicine.price.isFinite() || medicine.price < 0 ->
                    AppResult.Failure(
                        "Le prix doit être positif ou nul."
                    )

                medicine.quantity < 0 ||
                        medicine.stockCapacity < 0 ||
                        medicine.quantity > medicine.stockCapacity ->
                    AppResult.Failure("Quantité de stock invalide.")

                medicine.lowStockThreshold < 0 ->
                    AppResult.Failure("Le seuil d'alerte est invalide.")

                else -> {
                    dao.upsert(medicine.toEntity())
                    AppResult.Success(Unit)
                }
            }
        } catch (e: Exception) {
            AppResult.Failure(
                e.message ?: "Erreur lors de l'enregistrement du médicament.",
                e
            )
        }
    }

    override suspend fun delete(id: String): AppResult<Unit> {
        return try {
            if (dao.getById(id) == null) {
                AppResult.Failure("Médicament introuvable.")
            } else {
                dao.softDelete(id, System.currentTimeMillis())
                AppResult.Success(Unit)
            }
        } catch (e: Exception) {
            AppResult.Failure(
                e.message ?: "Erreur lors de la suppression du médicament.",
                e
            )
        }
    }

    override suspend fun adjustQuantity(
        id: String,
        delta: Int
    ): AppResult<Unit> {
        return try {
            database.withTransaction {
                val current = dao.getById(id)
                    ?: return@withTransaction AppResult.Failure(
                        "Médicament introuvable."
                    )

                val quantity = current.quantity.toLong() + delta.toLong()

                if (quantity < 0 || quantity > current.stockCapacity) {
                    return@withTransaction AppResult.Failure(
                        "La quantité demandée dépasse les limites du stock."
                    )
                }

                dao.setQuantity(
                    id = id,
                    quantity = quantity.toInt(),
                    available = quantity > 0,
                    now = System.currentTimeMillis()
                )

                AppResult.Success(Unit)
            }
        } catch (e: Exception) {
            AppResult.Failure(
                e.message ?: "Erreur lors de la modification du stock.",
                e
            )
        }
    }
}

class RoomRequestRepository(
    private val database: PharmaCareDatabase
) : RequestRepository {

    private val requests get() = database.requestDao()
    private val medicines get() = database.medicineDao()

    override fun observeForPatient(
        patientId: String
    ): Flow<List<PharmacyRequest>> =
        requests.observeForPatient(patientId)
            .map { rows -> rows.map { it.toModel() } }

    override fun observeForPharmacy(
        pharmacyId: String
    ): Flow<List<PharmacyRequest>> =
        requests.observeForPharmacy(pharmacyId)
            .map { rows -> rows.map { it.toModel() } }

    override suspend fun getById(id: String): PharmacyRequest? =
        requests.getById(id)?.toModel()

    override suspend fun create(
        request: PharmacyRequest
    ): AppResult<PharmacyRequest> = try {
        database.withTransaction {
            if (request.patientId.isBlank() ||
                request.patientName.isBlank() ||
                request.pharmacyId.isBlank() ||
                request.pharmacyName.isBlank()
            ) {
                return@withTransaction AppResult.Failure(
                    "Les informations du patient et de la pharmacie sont obligatoires."
                )
            }

            if (request.type == RequestType.RESERVATION &&
                request.items.isEmpty()
            ) {
                return@withTransaction AppResult.Failure(
                    "Une réservation doit contenir au moins un médicament."
                )
            }

            if (request.type == RequestType.PRESCRIPTION &&
                request.prescriptionPhotoUrl.isBlank()
            ) {
                return@withTransaction AppResult.Failure(
                    "Une ordonnance doit comporter une photo."
                )
            }

            if (request.items.any {
                    it.medicineId.isBlank() ||
                            it.medicineName.isBlank() ||
                            it.quantity <= 0
                }
            ) {
                return@withTransaction AppResult.Failure(
                    "Les médicaments et leurs quantités sont invalides."
                )
            }

            val now = System.currentTimeMillis()
            val id = request.id.ifBlank {
                UUID.randomUUID().toString()
            }

            if (requests.getById(id) != null) {
                return@withTransaction AppResult.Failure(
                    "Cette demande existe déjà."
                )
            }

            // Vérifier puis réserver le stock dans la même transaction.
            if (request.type == RequestType.RESERVATION) {
                val quantities = request.items
                    .groupBy { it.medicineId }
                    .mapValues { (_, items) -> items.sumOf { it.quantity } }

                for ((medicineId, amount) in quantities) {
                    val medicine = medicines.getById(medicineId)
                        ?: return@withTransaction AppResult.Failure(
                            "Un médicament n'est plus disponible."
                        )

                    if (medicine.deleted ||
                        medicine.pharmacyId != request.pharmacyId ||
                        medicine.quantity < amount
                    ) {
                        return@withTransaction AppResult.Failure(
                            "Stock insuffisant ou médicament indisponible : ${medicine.name}."
                        )
                    }
                }

                for ((medicineId, amount) in quantities) {
                    val medicine = medicines.getById(medicineId)
                        ?: error("Médicament introuvable pendant la réservation.")

                    val newQuantity = medicine.quantity - amount
                    val changed = medicines.setQuantity(
                        id = medicineId,
                        quantity = newQuantity,
                        available = newQuantity > 0,
                        now = now
                    )
                    check(changed == 1) {
                        "Impossible de mettre à jour le stock."
                    }
                }
            }

            val created = request.copy(
                id = id,
                createdAt = now,
                updatedAt = now,
                status = RequestStatus.SENT,
                holdUntil = if (request.type == RequestType.RESERVATION) {
                    ReservationRules.holdUntil(
                        now,
                        Config.RESERVATION_HOLD_HOURS
                    )
                } else {
                    0L
                },
                syncStatus = SyncStatus.PENDING,
                deleted = false
            )

            requests.upsert(created.toEntity(now))
            AppResult.Success(created)
        }
    } catch (e: Exception) {
        AppResult.Failure(
            e.message ?: "Impossible de créer la demande.",
            e
        )
    }

    override suspend fun updateStatus(
        id: String,
        status: RequestStatus
    ): AppResult<Unit> = try {
        database.withTransaction {
            val entity = requests.getById(id)
                ?: return@withTransaction AppResult.Failure(
                    "Demande introuvable."
                )
            val request = entity.toModel()

            if (request.status == status) {
                return@withTransaction AppResult.Success(Unit)
            }

            val allowed = when (request.status) {
                RequestStatus.SENT -> setOf(
                    RequestStatus.PREPARING,
                    RequestStatus.CANCELLED
                )
                RequestStatus.PREPARING -> setOf(
                    RequestStatus.READY,
                    RequestStatus.CANCELLED
                )
                RequestStatus.READY -> setOf(
                    RequestStatus.PICKED_UP,
                    RequestStatus.CANCELLED,
                    RequestStatus.EXPIRED
                )
                RequestStatus.PICKED_UP,
                RequestStatus.EXPIRED,
                RequestStatus.CANCELLED -> emptySet()
            }

            if (status !in allowed) {
                return@withTransaction AppResult.Failure(
                    "Transition de statut invalide : ${request.status} → $status."
                )
            }

            // Si la réservation est annulée ou expire avant le retrait,
            // remettre les quantités réservées dans le stock.


            if (
                request.type == RequestType.RESERVATION &&
                status in setOf(
                    RequestStatus.CANCELLED,
                    RequestStatus.EXPIRED
                )
            ) {
                val quantities = request.items
                    .groupBy { it.medicineId }
                    .mapValues { (_, items) ->
                        items.sumOf { it.quantity }
                    }

                // Vérifier toutes les quantités avant de modifier le stock.
                val restorationPlan = mutableListOf<Pair<MedicineEntity, Int>>()

                for ((medicineId, amount) in quantities) {
                    val medicine = medicines.getById(medicineId)
                        ?: return@withTransaction AppResult.Failure(
                            "Impossible de restituer le stock : médicament introuvable."
                        )

                    val restored = medicine.quantity.toLong() + amount.toLong()

                    if (restored > medicine.stockCapacity) {
                        return@withTransaction AppResult.Failure(
                            "Impossible de restituer le stock : capacité dépassée."
                        )
                    }

                    restorationPlan.add(medicine to restored.toInt())
                }

                // Toutes les validations sont terminées : appliquer les changements.
                val now = System.currentTimeMillis()

                for ((medicine, restored) in restorationPlan) {
                    val changed = medicines.setQuantity(
                        id = medicine.id,
                        quantity = restored,
                        available = restored > 0,
                        now = now
                    )

                    check(changed == 1) {
                        "Impossible de restituer le stock."
                    }
                }
            }

            val changed = requests.updateStatus(
                id = id,
                status = status.name,
                now = System.currentTimeMillis()
            )

            if (changed == 0) {
                AppResult.Failure("La demande n'a pas été mise à jour.")
            } else {
                AppResult.Success(Unit)
            }
        }
    } catch (e: Exception) {
        AppResult.Failure(
            e.message ?: "Erreur lors de la modification de la demande.",
            e
        )
    }
}
