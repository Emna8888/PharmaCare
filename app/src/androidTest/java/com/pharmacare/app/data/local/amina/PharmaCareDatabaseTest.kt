
package com.pharmacare.app.data.local.amina

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PharmaCareDatabaseTest {

    @Test
    fun pharmacyCanBeSavedAndReadBack() = runBlocking {
        val context =
            InstrumentationRegistry.getInstrumentation().targetContext

        val db = PharmaCareDatabase.getInstance(context)
        val dao = db.pharmacyDao()

        val pharmacy = PharmacyEntity(
            id = "test-pharmacy-001",
            name = "Pharmacie Test",
            address = "Monastir",
            lat = 35.7643,
            lng = 10.8113,
            phone = "70000000",
            onDuty = true,
            openingHours = "24h/24",
            updatedAt = System.currentTimeMillis()
        )

        dao.upsert(pharmacy)

        val saved = dao.getById("test-pharmacy-001")

        assertNotNull(saved)
        assertEquals("Pharmacie Test", saved?.name)

        // Nettoyage du test : on supprime uniquement la donnée de test.
        dao.softDelete("test-pharmacy-001", System.currentTimeMillis())
        db.close()
    }
}
