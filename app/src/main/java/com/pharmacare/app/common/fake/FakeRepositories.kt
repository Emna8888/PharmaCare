package com.pharmacare.app.common.fake
import com.pharmacare.app.common.model.RequestType
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.Ids
import com.pharmacare.app.common.model.DoseLog
import com.pharmacare.app.common.model.Medicine
import com.pharmacare.app.common.model.PatientProfile
import com.pharmacare.app.common.model.Pharmacy
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestStatus
import com.pharmacare.app.common.model.SyncStatus
import com.pharmacare.app.common.model.Treatment
import com.pharmacare.app.common.model.User
import com.pharmacare.app.common.model.UserRole
import com.pharmacare.app.common.repository.AuthRepository
import com.pharmacare.app.common.repository.MedicineRepository
import com.pharmacare.app.common.repository.PatientRepository
import com.pharmacare.app.common.repository.PharmacyRepository
import com.pharmacare.app.common.repository.RequestRepository
import com.pharmacare.app.common.repository.SessionManager
import com.pharmacare.app.common.repository.TreatmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import com.pharmacare.app.common.model.DoseStatus
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/*
 * In-memory fake repositories. Data lives only while the app runs and is reset
 * on restart. They behave like the real ones: observe...() emits again after a save.
 */

// ---------------------------------------------------------------- session

class FakeSessionManager(initial: User? = FakeData.patientUser) : SessionManager {
    private val user = MutableStateFlow<User?>(initial)

    override fun getCurrentUser(): User? = user.value
    override fun observeCurrentUser(): Flow<User?> = user
    override fun logout() { user.value = null }

    fun setUser(newUser: User?) { user.value = newUser }

    /** Debug switch: pretend to be the sample patient or the sample pharmacist. */
    fun loginAs(role: UserRole) {
        user.value = if (role == UserRole.PATIENT) FakeData.patientUser else FakeData.pharmacistUser
    }
}

/**
 * Accepts any password. Known test accounts: patient@test.com and
 * pharmacist@test.com. A registered account is kept until the app restarts.
 */
class FakeAuthRepository(private val session: FakeSessionManager) : AuthRepository {
    private val users = mutableListOf(FakeData.patientUser, FakeData.pharmacistUser)

    override suspend fun register(
        name: String, email: String, password: String, phone: String, role: UserRole
    ): AppResult<User> {
        if (users.any { it.email.equals(email, ignoreCase = true) }) {
            return AppResult.Failure("Cette adresse e-mail est déjà utilisée")
        }
        val now = System.currentTimeMillis()
        val user = User(
            uid = Ids.newId(), name = name, email = email, phone = phone, role = role,
            createdAt = now, updatedAt = now, syncStatus = SyncStatus.PENDING
        )
        users.add(user)
        session.setUser(user)
        return AppResult.Success(user)
    }

    override suspend fun login(email: String, password: String): AppResult<User> {
        val user = users.firstOrNull { it.email.equals(email, ignoreCase = true) }
            ?: return AppResult.Failure("Aucun compte associé à cette adresse e-mail")
        session.setUser(user)
        return AppResult.Success(user)
    }

    override suspend fun sendPasswordReset(email: String): AppResult<Unit> = AppResult.Success(Unit)
}

class FakePatientRepository : PatientRepository {
    private val profiles = MutableStateFlow(listOf(FakeData.patientProfile))

    override fun observeProfile(uid: String): Flow<PatientProfile?> =
        profiles.map { list -> list.firstOrNull { it.uid == uid && !it.deleted } }

    override suspend fun saveProfile(profile: PatientProfile): AppResult<Unit> {
        profiles.update { list -> list.filter { it.uid != profile.uid } + profile }
        return AppResult.Success(Unit)
    }
}

class FakeTreatmentRepository : TreatmentRepository {
    private val treatments = MutableStateFlow(FakeData.treatments)
    private val doses = MutableStateFlow(FakeData.doses)
    private val doseUpdateMutex = Mutex()

    override fun observeTreatments(patientId: String): Flow<List<Treatment>> =
        treatments.map { list -> list.filter { it.patientId == patientId && !it.deleted } }

    override suspend fun getTreatment(id: String): Treatment? =
        treatments.value.firstOrNull { it.id == id && !it.deleted }

    override suspend fun saveTreatment(treatment: Treatment): AppResult<Unit> {
        treatments.update { list -> list.filter { it.id != treatment.id } + treatment }
        return AppResult.Success(Unit)
    }

    override suspend fun deleteTreatment(id: String): AppResult<Unit> {
        treatments.update { list -> list.map { if (it.id == id) it.copy(deleted = true) else it } }
        doses.update { list -> list.map { if (it.treatmentId == id) it.copy(deleted = true) else it } }
        return AppResult.Success(Unit)
    }

    override fun observeDoses(treatmentId: String): Flow<List<DoseLog>> =
        doses.map { list ->
            list.filter { it.treatmentId == treatmentId && !it.deleted }.sortedBy { it.scheduledAt }
        }

    override fun observeDosesForPatient(patientId: String): Flow<List<DoseLog>> =
        doses.map { list ->
            list.filter { it.patientId == patientId && !it.deleted }.sortedBy { it.scheduledAt }
        }

    override suspend fun saveDoses(doses: List<DoseLog>): AppResult<Unit> {
        val ids = doses.map { it.id }.toSet()
        this.doses.update { list -> list.filter { it.id !in ids } + doses }
        return AppResult.Success(Unit)
    }

    override suspend fun updateDose(dose: DoseLog): AppResult<Unit> = saveDoses(listOf(dose))
    override suspend fun markDoseTaken(dose: DoseLog): AppResult<Unit> =
        doseUpdateMutex.withLock {
            val currentDose = doses.value.firstOrNull {
                it.id == dose.id && it.treatmentId == dose.treatmentId && !it.deleted
            } ?: return@withLock AppResult.Failure("Dose introuvable")

            val currentTreatment = treatments.value.firstOrNull {
                it.id == dose.treatmentId && !it.deleted
            } ?: return@withLock AppResult.Failure("Traitement introuvable")

            if (currentDose.status != DoseStatus.PENDING) {
                return@withLock AppResult.Failure("Cette dose a déjà été traitée")
            }

            doses.update { list ->
                list.map {
                    if (it.id == dose.id && it.treatmentId == dose.treatmentId) {
                        it.copy(
                            status = DoseStatus.TAKEN,
                            takenAt = dose.takenAt,
                            updatedAt = dose.updatedAt
                        )
                    } else {
                        it
                    }
                }
            }

            treatments.update { list ->
                list.map {
                    if (it.id == dose.treatmentId) {
                        it.copy(
                            pillsLeft = (currentTreatment.pillsLeft - 1).coerceAtLeast(0),
                            updatedAt = dose.updatedAt
                        )
                    } else {
                        it
                    }
                }
            }

            AppResult.Success(Unit)
        }
}

class FakePharmacyRepository : PharmacyRepository {
    private val items = MutableStateFlow(FakeData.pharmacies)

    override fun observeAll(): Flow<List<Pharmacy>> =
        items.map { list -> list.filter { !it.deleted } }

    override suspend fun getAll(): List<Pharmacy> = items.value.filter { !it.deleted }

    override suspend fun getById(id: String): Pharmacy? =
        items.value.firstOrNull { it.id == id && !it.deleted }

    override suspend fun save(pharmacy: Pharmacy): AppResult<Unit> {
        items.update { list -> list.filter { it.id != pharmacy.id } + pharmacy }
        return AppResult.Success(Unit)
    }
}


class FakeMedicineRepository : MedicineRepository {
    private val items = MutableStateFlow(FakeData.medicines)

    override fun observeByPharmacy(pharmacyId: String): Flow<List<Medicine>> =
        items.map { list ->
            list.filter { it.pharmacyId == pharmacyId && !it.deleted }
        }

    override suspend fun getById(id: String): Medicine? =
        items.value.firstOrNull { it.id == id && !it.deleted }

    override suspend fun save(medicine: Medicine): AppResult<Unit> {
        if (medicine.id.isBlank()) {
            return AppResult.Failure("L'identifiant du médicament est obligatoire.")
        }

        if (medicine.pharmacyId.isBlank()) {
            return AppResult.Failure("L'identifiant de la pharmacie est obligatoire.")
        }

        if (medicine.name.isBlank()) {
            return AppResult.Failure("Le nom du médicament est obligatoire.")
        }

        if (medicine.price < 0 || !medicine.price.isFinite()) {
            return AppResult.Failure("Le prix doit être un nombre positif ou nul.")
        }

        if (medicine.quantity < 0) {
            return AppResult.Failure("Le stock ne peut pas être négatif.")
        }

        if (medicine.stockCapacity < 0 ||
            medicine.quantity > medicine.stockCapacity
        ) {
            return AppResult.Failure("La quantité dépasse la capacité du stock.")
        }

        if (medicine.lowStockThreshold < 0) {
            return AppResult.Failure("Le seuil d'alerte ne peut pas être négatif.")
        }

        val existing = items.value.firstOrNull { it.id == medicine.id }

        if (existing != null && existing.deleted) {
            return AppResult.Failure("Ce médicament a été supprimé.")
        }

        val savedMedicine = medicine.copy(
            available = medicine.quantity > 0,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )

        items.update { list ->
            list.filterNot { it.id == savedMedicine.id } + savedMedicine
        }

        return AppResult.Success(Unit)
    }

    override suspend fun delete(id: String): AppResult<Unit> {
        val existing = getById(id)
            ?: return AppResult.Failure("Médicament introuvable.")

        items.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(
                        deleted = true,
                        updatedAt = System.currentTimeMillis(),
                        syncStatus = SyncStatus.PENDING
                    )
                } else {
                    it
                }
            }
        }

        return AppResult.Success(Unit)
    }

    override suspend fun adjustQuantity(
        id: String,
        delta: Int
    ): AppResult<Unit> {
        val existing = getById(id)
            ?: return AppResult.Failure("Médicament introuvable.")

        val newQuantity = existing.quantity.toLong() + delta.toLong()

        if (newQuantity < 0) {
            return AppResult.Failure(
                "Stock insuffisant : la quantité ne peut pas devenir négative."
            )
        }

        if (newQuantity > existing.stockCapacity) {
            return AppResult.Failure(
                "La quantité dépasse la capacité maximale du stock."
            )
        }

        val updatedMedicine = existing.copy(
            quantity = newQuantity.toInt(),
            available = newQuantity > 0,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )

        items.update { list ->
            list.map {
                if (it.id == id) updatedMedicine else it
            }
        }

        return AppResult.Success(Unit)
    }
}



class FakeRequestRepository : RequestRepository {
    private val items = MutableStateFlow(FakeData.requests)

    override fun observeForPatient(patientId: String): Flow<List<PharmacyRequest>> =
        items.map { list ->
            list.filter { it.patientId == patientId && !it.deleted }
                .sortedByDescending { it.createdAt }
        }

    override fun observeForPharmacy(pharmacyId: String): Flow<List<PharmacyRequest>> =
        items.map { list ->
            list.filter { it.pharmacyId == pharmacyId && !it.deleted }
                .sortedByDescending { it.createdAt }
        }

    override suspend fun getById(id: String): PharmacyRequest? =
        items.value.firstOrNull { it.id == id && !it.deleted }

    override suspend fun create(
        request: PharmacyRequest
    ): AppResult<PharmacyRequest> {
        if (request.patientId.isBlank()) {
            return AppResult.Failure("L'identifiant du patient est obligatoire.")
        }

        if (request.pharmacyId.isBlank()) {
            return AppResult.Failure("L'identifiant de la pharmacie est obligatoire.")
        }

        if (request.patientName.isBlank()) {
            return AppResult.Failure("Le nom du patient est obligatoire.")
        }

        if (request.pharmacyName.isBlank()) {
            return AppResult.Failure("Le nom de la pharmacie est obligatoire.")
        }

        if (request.type == RequestType.RESERVATION && request.items.isEmpty()) {
            return AppResult.Failure(
                "Une réservation doit contenir au moins un médicament."
            )
        }

        if (request.items.any {
                it.medicineId.isBlank() ||
                it.medicineName.isBlank() ||
                it.quantity <= 0
            }
        ) {
            return AppResult.Failure(
                "Chaque médicament doit avoir un identifiant, un nom et une quantité positive."
            )
        }

        if (request.type == RequestType.PRESCRIPTION &&
            request.prescriptionPhotoUrl.isBlank()
        ) {
            return AppResult.Failure(
                "Une ordonnance doit comporter une photo."
            )
        }

        val now = System.currentTimeMillis()
        val id = request.id.ifBlank { Ids.newId() }

        if (items.value.any { it.id == id }) {
            return AppResult.Failure("Une demande avec cet identifiant existe déjà.")
        }

        val created = request.copy(
            id = id,
            createdAt = now,
            updatedAt = now,
            status = RequestStatus.SENT,
            syncStatus = SyncStatus.PENDING,
            deleted = false
        )

        items.update { list -> list + created }
        return AppResult.Success(created)
    }

    override suspend fun updateStatus(
        id: String,
        status: RequestStatus
    ): AppResult<Unit> {
        val existing = getById(id)
            ?: return AppResult.Failure("Demande introuvable.")

        if (existing.status == status) {
            return AppResult.Success(Unit)
        }

        val allowedTransitions = when (existing.status) {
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

        if (status !in allowedTransitions) {
            return AppResult.Failure(
                "Transition de statut invalide : ${existing.status} → $status."
            )
        }

        val now = System.currentTimeMillis()

        items.update { list ->
            list.map {
                if (it.id == id && !it.deleted) {
                    it.copy(
                        status = status,
                        updatedAt = now,
                        syncStatus = SyncStatus.PENDING
                    )
                } else {
                    it
                }
            }
        }

        return AppResult.Success(Unit)
    }
}
