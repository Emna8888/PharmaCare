
package com.pharmacare.app.data.local.amina

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.fake.FakeData
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestItem
import com.pharmacare.app.common.model.RequestStatus
import com.pharmacare.app.common.model.RequestType
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomAminaRepositoriesTest {

    private fun createDatabase(context: Context): PharmaCareDatabase =
        Room.inMemoryDatabaseBuilder(
            context,
            PharmaCareDatabase::class.java
        ).allowMainThreadQueries().build()

    @Test
    fun seedingTwiceDoesNotOverwriteExistingStock() = runBlocking {
        val context =
            InstrumentationRegistry.getInstrumentation().targetContext
        val db = createDatabase(context)

        try {
            seedAminaDatabaseIfEmpty(db)

            val medicine = db.medicineDao().getById("fake-med-1")
            assertNotNull(medicine)

            db.medicineDao().setQuantity(
                id = "fake-med-1",
                quantity = 77,
                available = true,
                now = System.currentTimeMillis()
            )

            seedAminaDatabaseIfEmpty(db)

            val saved = db.medicineDao().getById("fake-med-1")
            assertEquals(77, saved?.quantity)
        } finally {
            db.close()
        }
    }

    @Test
    fun cancellingReservationRestoresStock() = runBlocking {
        val context =
            InstrumentationRegistry.getInstrumentation().targetContext
        val db = createDatabase(context)

        try {
            seedAminaDatabaseIfEmpty(db)

            val medicineId = "fake-med-11"
            val initialMedicine = db.medicineDao().getById(medicineId)
            assertNotNull(initialMedicine)

            val initialQuantity = initialMedicine!!.quantity

            val repository = RoomRequestRepository(db)

            val request = PharmacyRequest(
                id = "test-reservation-cancel",
                patientId = FakeData.PATIENT_ID,
                patientName = "Test Patient",
                patientPhone = "+21600000010",
                pharmacyId = "pharmacy-10",
                pharmacyName = "Pharmacie Beni Hassen",
                type = RequestType.RESERVATION,
                items = listOf(
                    RequestItem(
                        medicineId = medicineId,
                        medicineName = initialMedicine.name,
                        quantity = 2
                    )
                )
            )

            val creation = repository.create(request)
            assertTrue(
                "La réservation devrait être créée.",
                creation is AppResult.Success
            )

            val afterReservation =
                db.medicineDao().getById(medicineId)
            assertEquals(initialQuantity - 2, afterReservation?.quantity)

            val cancellation = repository.updateStatus(
                "test-reservation-cancel",
                RequestStatus.CANCELLED
            )

            assertTrue(
                "L'annulation devrait réussir.",
                cancellation is AppResult.Success
            )

            val afterCancellation =
                db.medicineDao().getById(medicineId)
            assertEquals(initialQuantity, afterCancellation?.quantity)
        } finally {
            db.close()
        }
    }
}
