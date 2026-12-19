package com.pharmacare.app.common.repository

import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.model.DoseLog
import com.pharmacare.app.common.model.Medicine
import com.pharmacare.app.common.model.PatientProfile
import com.pharmacare.app.common.model.Pharmacy
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestStatus
import com.pharmacare.app.common.model.Treatment
import com.pharmacare.app.common.model.User
import com.pharmacare.app.common.model.UserRole
import kotlinx.coroutines.flow.Flow

/*
 * Repository interfaces = the contract between the screens and the data.
 * Screens only know these interfaces. Each has a Fake version (sample data in
 * memory) and, later, a Real version (SQLite + Firestore).
 *
 * observeXxx(): returns a Flow that emits again every time the data changes.
 * suspend fun: must be called from a coroutine (e.g. lifecycleScope.launch).
 */

// ---------------------------------------------------------------- Emna

interface AuthRepository {
    suspend fun register(
        name: String,
        email: String,
        password: String,
        phone: String,
        role: UserRole
    ): AppResult<User>

    suspend fun login(email: String, password: String): AppResult<User>

    suspend fun sendPasswordReset(email: String): AppResult<Unit>
}

/** Who is logged in right now. Amina uses this to route by role. */
interface SessionManager {
    fun getCurrentUser(): User?
    fun observeCurrentUser(): Flow<User?>
    fun logout()

    fun getRole(): UserRole? = getCurrentUser()?.role
    fun isLoggedIn(): Boolean = getCurrentUser() != null
}

interface PatientRepository {
    fun observeProfile(uid: String): Flow<PatientProfile?>
    suspend fun saveProfile(profile: PatientProfile): AppResult<Unit>
}

interface TreatmentRepository {
    fun observeTreatments(patientId: String): Flow<List<Treatment>>
    suspend fun getTreatment(id: String): Treatment?
    suspend fun saveTreatment(treatment: Treatment): AppResult<Unit>
    suspend fun deleteTreatment(id: String): AppResult<Unit>

    fun observeDoses(treatmentId: String): Flow<List<DoseLog>>
    fun observeDosesForPatient(patientId: String): Flow<List<DoseLog>>
    suspend fun saveDoses(doses: List<DoseLog>): AppResult<Unit>
    suspend fun updateDose(dose: DoseLog): AppResult<Unit>
    suspend fun markDoseTaken(dose: DoseLog): AppResult<Unit>
}

// --------------------------------------------------------------- Amina

/** Emna reads this for the "nearby pharmacies" screen. */
interface PharmacyRepository {
    fun observeAll(): Flow<List<Pharmacy>>
    suspend fun getAll(): List<Pharmacy>
    suspend fun getById(id: String): Pharmacy?
    suspend fun save(pharmacy: Pharmacy): AppResult<Unit>
}

interface MedicineRepository {
    fun observeByPharmacy(pharmacyId: String): Flow<List<Medicine>>
    suspend fun getById(id: String): Medicine?
    suspend fun save(medicine: Medicine): AppResult<Unit>
    suspend fun delete(id: String): AppResult<Unit>
    suspend fun adjustQuantity(id: String, delta: Int): AppResult<Unit>
}

interface RequestRepository {
    fun observeForPatient(patientId: String): Flow<List<PharmacyRequest>>
    fun observeForPharmacy(pharmacyId: String): Flow<List<PharmacyRequest>>
    suspend fun getById(id: String): PharmacyRequest?
    suspend fun create(request: PharmacyRequest): AppResult<PharmacyRequest>
    suspend fun updateStatus(id: String, status: RequestStatus): AppResult<Unit>
}
