package com.pharmacare.app.common.fake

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
            return AppResult.Failure("This email is already used")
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
            ?: return AppResult.Failure("No account with this email")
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
        items.map { list -> list.filter { it.pharmacyId == pharmacyId && !it.deleted } }

    override suspend fun getById(id: String): Medicine? =
        items.value.firstOrNull { it.id == id && !it.deleted }

    override suspend fun save(medicine: Medicine): AppResult<Unit> {
        items.update { list -> list.filter { it.id != medicine.id } + medicine }
        return AppResult.Success(Unit)
    }

    override suspend fun delete(id: String): AppResult<Unit> {
        items.update { list -> list.map { if (it.id == id) it.copy(deleted = true) else it } }
        return AppResult.Success(Unit)
    }

    override suspend fun adjustQuantity(id: String, delta: Int): AppResult<Unit> {
        items.update { list ->
            list.map {
                if (it.id == id) {
                    val q = (it.quantity + delta).coerceAtLeast(0)
                    it.copy(
                        quantity = q, available = q > 0,
                        updatedAt = System.currentTimeMillis(), syncStatus = SyncStatus.PENDING
                    )
                } else it
            }
        }
        return AppResult.Success(Unit)
    }
}

class FakeRequestRepository : RequestRepository {
    private val items = MutableStateFlow(FakeData.requests)

    override fun observeForPatient(patientId: String): Flow<List<PharmacyRequest>> =
        items.map { list ->
            list.filter { it.patientId == patientId && !it.deleted }.sortedByDescending { it.createdAt }
        }

    override fun observeForPharmacy(pharmacyId: String): Flow<List<PharmacyRequest>> =
        items.map { list ->
            list.filter { it.pharmacyId == pharmacyId && !it.deleted }.sortedByDescending { it.createdAt }
        }

    override suspend fun getById(id: String): PharmacyRequest? =
        items.value.firstOrNull { it.id == id && !it.deleted }

    override suspend fun create(request: PharmacyRequest): AppResult<PharmacyRequest> {
        val now = System.currentTimeMillis()
        val created = request.copy(
            id = request.id.ifEmpty { Ids.newId() },
            createdAt = now, updatedAt = now, syncStatus = SyncStatus.PENDING
        )
        items.update { list -> list + created }
        return AppResult.Success(created)
    }

    override suspend fun updateStatus(id: String, status: RequestStatus): AppResult<Unit> {
        items.update { list ->
            list.map {
                if (it.id == id) {
                    it.copy(status = status, updatedAt = System.currentTimeMillis(), syncStatus = SyncStatus.PENDING)
                } else it
            }
        }
        return AppResult.Success(Unit)
    }
}
