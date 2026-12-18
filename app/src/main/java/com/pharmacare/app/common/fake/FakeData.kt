package com.pharmacare.app.common.fake

import com.pharmacare.app.common.Millis
import com.pharmacare.app.common.model.DoseLog
import com.pharmacare.app.common.model.DoseStatus
import com.pharmacare.app.common.model.Medicine
import com.pharmacare.app.common.model.PatientProfile
import com.pharmacare.app.common.model.Pharmacy
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestItem
import com.pharmacare.app.common.model.RequestStatus
import com.pharmacare.app.common.model.RequestType
import com.pharmacare.app.common.model.SyncStatus
import com.pharmacare.app.common.model.Treatment
import com.pharmacare.app.common.model.TreatmentStatus
import com.pharmacare.app.common.model.User
import com.pharmacare.app.common.model.UserRole

/**
 * Sample data used by the fake repositories.
 * The pharmacies are around Monastir (names and phone numbers are fictional):
 * feel free to move them near you so the "nearby" screen is easy to test.
 */
object FakeData {
    const val PATIENT_ID = "fake-patient-1"
    const val PHARMACIST_ID = "fake-pharmacist-1"   // also the id of pharmacy #1

    private val now: Long = System.currentTimeMillis()

    val patientUser = User(
        uid = PATIENT_ID, name = "Test Patient", email = "patient@test.com",
        phone = "+21600000010", role = UserRole.PATIENT,
        createdAt = now, updatedAt = now, syncStatus = SyncStatus.SYNCED
    )

    val pharmacistUser = User(
        uid = PHARMACIST_ID, name = "Test Pharmacist", email = "pharmacist@test.com",
        phone = "+21600000001", role = UserRole.PHARMACIST,
        createdAt = now, updatedAt = now, syncStatus = SyncStatus.SYNCED
    )

    val patientProfile = PatientProfile(
        uid = PATIENT_ID, allergies = "Penicillin",
        caregiverName = "Test Caregiver", caregiverPhone = "+21600000020",
        updatedAt = now, syncStatus = SyncStatus.SYNCED
    )

    // ------------------------------------------------------------ pharmacies
    private fun pharmacy(
        id: String, n: Int, name: String, address: String,
        lat: Double, lng: Double, onDuty: Boolean = false
    ) = Pharmacy(
        id = id, name = name, address = address, lat = lat, lng = lng,
        phone = "+216000000%02d".format(n), onDuty = onDuty,
        openingHours = if (onDuty) "24h/24" else "08:00 - 20:00",
        updatedAt = now, syncStatus = SyncStatus.SYNCED
    )

    val pharmacies: List<Pharmacy> = listOf(
        pharmacy(PHARMACIST_ID, 1, "Pharmacie Centrale Monastir", "Avenue de la Republique, Monastir", 35.7643, 10.8113, true),
        pharmacy("pharmacy-2", 2, "Pharmacie du Ribat", "Rue du Ribat, Monastir", 35.7770, 10.8262),
        pharmacy("pharmacy-3", 3, "Pharmacie Skanes", "Skanes, Monastir", 35.7625, 10.7900, true),
        pharmacy("pharmacy-4", 4, "Pharmacie Jemmal Centre", "Centre ville, Jemmal", 35.6208, 10.7586),
        pharmacy("pharmacy-5", 5, "Pharmacie Ksar Hellal", "Avenue Habib Bourguiba, Ksar Hellal", 35.6431, 10.8911),
        pharmacy("pharmacy-6", 6, "Pharmacie Moknine", "Centre ville, Moknine", 35.6339, 10.9047, true),
        pharmacy("pharmacy-7", 7, "Pharmacie Sahline", "Sahline Centre", 35.7450, 10.7050),
        pharmacy("pharmacy-8", 8, "Pharmacie Ouerdanine", "Ouerdanine", 35.7167, 10.7167),
        pharmacy("pharmacy-9", 9, "Pharmacie Sousse Centre", "Boulevard 14 Janvier, Sousse", 35.8256, 10.6369),
        pharmacy("pharmacy-10", 10, "Pharmacie Beni Hassen", "Beni Hassen", 35.6833, 10.7833)
    )

    // ------------------------------------------------------------- medicines
    private fun med(
        n: Int, name: String, category: String, price: Double,
        quantity: Int, capacity: Int, low: Int
    ) = Medicine(
        id = "fake-med-$n", pharmacyId = PHARMACIST_ID, name = name, category = category,
        price = price, quantity = quantity, stockCapacity = capacity, lowStockThreshold = low,
        available = quantity > 0, updatedAt = now, syncStatus = SyncStatus.SYNCED
    )


    val medicines: List<Medicine> = listOf(
        // Médicaments de la Pharmacie Centrale Monastir
        med(1, "Paracetamol 500 mg", "Pain", 2.5, 80, 100, 10),
        med(2, "Ibuprofen 400 mg", "Pain", 4.2, 35, 100, 10),
        med(3, "Amoxicillin 500 mg", "Antibiotic", 9.8, 12, 60, 10),
        med(4, "Omeprazole 20 mg", "Digestive", 7.5, 4, 50, 8),
        med(5, "Salbutamol inhaler", "Respiratory", 12.0, 0, 30, 5),
        med(6, "Vitamin C 1000 mg", "Supplement", 6.0, 55, 80, 10),

        // Médicaments de la Pharmacie Beni Hassen
        med(11, "Paracetamol 1 g", "Pain", 3.5, 40, 80, 10)
            .copy(pharmacyId = "pharmacy-10"),
        med(12, "Vitamine C 500 mg", "Supplement", 5.0, 30, 60, 8)
            .copy(pharmacyId = "pharmacy-10"),
        med(13, "Omeprazole 20 mg", "Digestive", 7.0, 20, 50, 5)
            .copy(pharmacyId = "pharmacy-10")
    )


    // ------------------------------------------------------------ treatments
    private val treatmentStart: Long = now - Millis.DAY
    private const val TREATMENT_ID = "fake-treatment-1"

    val treatments: List<Treatment> = listOf(
        Treatment(
            id = TREATMENT_ID, patientId = PATIENT_ID, medicineName = "Amoxicillin 500 mg",
            dosage = "1 capsule", frequencyHours = 8, startDate = treatmentStart,
            durationDays = 7, pillsTotal = 21, pillsLeft = 18,
            status = TreatmentStatus.ACTIVE, updatedAt = now, syncStatus = SyncStatus.SYNCED
        )
    )

    val doses: List<DoseLog> = (0 until 21).map { i ->
        val at = treatmentStart + i * 8 * Millis.HOUR
        val passed = at + 2 * Millis.HOUR < now
        DoseLog(
            id = "fake-dose-$i", treatmentId = TREATMENT_ID, patientId = PATIENT_ID,
            medicineName = "Amoxicillin 500 mg", scheduledAt = at,
            takenAt = if (passed) at else 0L,
            status = if (passed) DoseStatus.TAKEN else DoseStatus.PENDING,
            updatedAt = now, syncStatus = SyncStatus.SYNCED
        )
    }

    // -------------------------------------------------------------- requests
    val requests: List<PharmacyRequest> = listOf(
        PharmacyRequest(
            id = "fake-request-1", patientId = PATIENT_ID, patientName = "Test Patient",
            patientPhone = "+21600000010", pharmacyId = PHARMACIST_ID,
            pharmacyName = "Pharmacie Centrale Monastir", type = RequestType.RESERVATION,
            items = listOf(RequestItem("fake-med-1", "Paracetamol 500 mg", 2)),
            status = RequestStatus.PREPARING, holdUntil = now + 2 * Millis.HOUR,
            createdAt = now - 30 * Millis.MINUTE, updatedAt = now, syncStatus = SyncStatus.SYNCED
        ),
        PharmacyRequest(
            id = "fake-request-2", patientId = PATIENT_ID, patientName = "Test Patient",
            patientPhone = "+21600000010", pharmacyId = PHARMACIST_ID,
            pharmacyName = "Pharmacie Centrale Monastir", type = RequestType.PRESCRIPTION,
            note = "Prescription photo attached",
            status = RequestStatus.SENT,
            createdAt = now - 5 * Millis.MINUTE, updatedAt = now, syncStatus = SyncStatus.SYNCED
        )
    )
}
