package com.pharmacare.app.common

import android.content.Context
import com.pharmacare.app.data.local.amina.PharmaCareDatabase
import com.pharmacare.app.data.local.amina.RoomPharmacyRepository
import com.pharmacare.app.data.local.amina.RoomMedicineRepository
import com.pharmacare.app.data.local.amina.RoomRequestRepository
import com.pharmacare.app.common.fake.FakeAuthRepository
import com.pharmacare.app.common.fake.FakeMedicineRepository
import com.pharmacare.app.common.fake.FakePatientRepository
import com.pharmacare.app.common.fake.FakePharmacyRepository
import com.pharmacare.app.common.fake.FakeRequestRepository
import com.pharmacare.app.common.fake.FakeSessionManager
import com.pharmacare.app.common.fake.FakeTreatmentRepository
import com.pharmacare.app.common.fake.StubIntentHelper
import com.pharmacare.app.notifications.AndroidNotificationHelper
import com.pharmacare.app.common.helpers.IntentHelper
import com.pharmacare.app.common.helpers.NotificationHelper
import com.pharmacare.app.common.repository.AuthRepository
import com.pharmacare.app.common.repository.MedicineRepository
import com.pharmacare.app.common.repository.PatientRepository
import com.pharmacare.app.common.repository.PharmacyRepository
import com.pharmacare.app.common.repository.RequestRepository
import com.pharmacare.app.common.repository.SessionManager
import com.pharmacare.app.common.repository.TreatmentRepository
import com.pharmacare.app.firebase.FirebaseAuthRepository
import com.pharmacare.app.firebase.FirebaseSessionManager
import com.pharmacare.app.firebase.FirebasePatientRepository
import com.pharmacare.app.firebase.FirebaseTreatmentRepository
/**
 * One place where screens get their repositories and helpers.
 *
 * Every property starts with a FAKE implementation, so the whole app runs on
 * sample data from day one. When a real implementation is ready, its owner
 * replaces the property (later, in an Application class, only when
 * Config.USE_MOCKS is false). Screens never create repositories themselves:
 *
 *     val pharmacies = ServiceLocator.pharmacyRepository.observeAll()
 */

object ServiceLocator {
    private val fakeSession = FakeSessionManager()

    // Real Firebase session is initialized only when needed.
    private val firebaseSession by lazy {
        FirebaseSessionManager()
    }

    // Owner: Emna
    var sessionManager: SessionManager =
        if (Config.USE_MOCKS) fakeSession else firebaseSession

    var authRepository: AuthRepository =
        if (Config.USE_MOCKS) {
            FakeAuthRepository(fakeSession)
        } else {
            FirebaseAuthRepository { user ->
                firebaseSession.setCurrentUser(user)
            }
        }

    var patientRepository: PatientRepository =
        if (Config.USE_MOCKS) FakePatientRepository()
        else FirebasePatientRepository()
    var treatmentRepository: TreatmentRepository =
        if (Config.USE_MOCKS) FakeTreatmentRepository()
        else FirebaseTreatmentRepository()
    var notificationHelper: NotificationHelper = AndroidNotificationHelper()

    // Owner: Amina
    var pharmacyRepository: PharmacyRepository = FakePharmacyRepository()
    var medicineRepository: MedicineRepository = FakeMedicineRepository()
    var requestRepository: RequestRepository = FakeRequestRepository()
    var intentHelper: IntentHelper = com.pharmacare.app.utils.RealIntentHelper()
    fun useRoomRepositories(context: Context) {
        val database = PharmaCareDatabase.getInstance(context)

        pharmacyRepository = RoomPharmacyRepository(
            database.pharmacyDao()
        )

        medicineRepository = RoomMedicineRepository(
            database
        )

        requestRepository = RoomRequestRepository(
            database
        )
    }
}
