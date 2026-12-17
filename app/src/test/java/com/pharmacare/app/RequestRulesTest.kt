
package com.pharmacare.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RequestRulesTest {

    private fun isValidReservation(
        medicineId: String,
        medicineName: String,
        quantity: Int
    ): Boolean {
        return medicineId.isNotBlank() &&
                medicineName.isNotBlank() &&
                quantity > 0
    }

    private fun isValidPrescription(photoUri: String): Boolean {
        return photoUri.isNotBlank()
    }

    @Test
    fun reservationWithPositiveQuantityIsValid() {
        assertTrue(isValidReservation("med-1", "Paracetamol", 2))
    }

    @Test
    fun reservationWithZeroQuantityIsInvalid() {
        assertFalse(isValidReservation("med-1", "Paracetamol", 0))
    }

    @Test
    fun reservationWithoutMedicineIsInvalid() {
        assertFalse(isValidReservation("", "", 1))
    }

    @Test
    fun prescriptionWithPhotoIsValid() {
        assertTrue(isValidPrescription("content://photo/123"))
    }

    @Test
    fun prescriptionWithoutPhotoIsInvalid() {
        assertFalse(isValidPrescription(""))
    }
}
