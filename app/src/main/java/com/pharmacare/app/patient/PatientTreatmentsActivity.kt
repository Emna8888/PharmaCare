
package com.pharmacare.app.patient

import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.Treatment
import kotlinx.coroutines.launch

class PatientTreatmentsActivity : AppCompatActivity() {
    private fun showAddTreatmentDialog() {
        val medicineInput = android.widget.EditText(this).apply {
            hint = "Medicine name"
        }

        val dosageInput = android.widget.EditText(this).apply {
            hint = "Dosage (as prescribed)"
        }

        val frequencyInput = android.widget.EditText(this).apply {
            hint = "Frequency in hours (as prescribed)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        val durationInput = android.widget.EditText(this).apply {
            hint = "Duration in days (as prescribed)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 16, 40, 0)
            addView(medicineInput)
            addView(dosageInput)
            addView(frequencyInput)
            addView(durationInput)
        }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Add Treatment")
            .setView(layout)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {
                            val medicine = medicineInput.text.toString().trim()
                            val dosage = dosageInput.text.toString().trim()
                            val frequency = frequencyInput.text.toString().toIntOrNull()
                            val duration = durationInput.text.toString().toIntOrNull()

                            if (medicine.isBlank() || dosage.isBlank() ||
                                frequency == null || frequency <= 0 ||
                                duration == null || duration <= 0
                            ) {
                                Toast.makeText(
                                    this@PatientTreatmentsActivity,
                                    "Please enter valid treatment details",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@setOnClickListener
                            }

                            saveTreatment(
                                medicine,
                                dosage,
                                frequency,
                                duration
                            )

                            dismiss()
                        }
                }
                show()
            }
    }
    private fun saveTreatment(
        medicine: String,
        dosage: String,
        frequency: Int,
        duration: Int
    ) {
        val user = ServiceLocator.sessionManager.getCurrentUser() ?: return

        val treatment = Treatment(
            id = java.util.UUID.randomUUID().toString(),
            patientId = user.uid,
            medicineName = medicine,
            dosage = dosage,
            frequencyHours = frequency,
            startDate = System.currentTimeMillis(),
            durationDays = duration,
            pillsTotal = 0,
            pillsLeft = 0,
            status = com.pharmacare.app.common.model.TreatmentStatus.ACTIVE,
            updatedAt = System.currentTimeMillis(),
            syncStatus = com.pharmacare.app.common.model.SyncStatus.SYNCED
        )

        lifecycleScope.launch {
            when (
                val result = ServiceLocator.treatmentRepository.saveTreatment(treatment)
            ) {
                is com.pharmacare.app.common.AppResult.Success -> {
                    Toast.makeText(
                        this@PatientTreatmentsActivity,
                        "Treatment saved successfully!",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                is com.pharmacare.app.common.AppResult.Failure -> {
                    Toast.makeText(
                        this@PatientTreatmentsActivity,
                        result.message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        setContentView(container)

        addTitle()
        observeTreatments()
    }

    private fun addTitle() {
        val title = TextView(this).apply {
            text = "My Treatments"
            textSize = 26f
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 24)
        }

        container.addView(title)
        val addButton = android.widget.Button(this).apply {
            text = "+ Add Treatment"
            setOnClickListener {
                showAddTreatmentDialog()
            }
        }

        container.addView(addButton)
    }

    private fun observeTreatments() {
        val user = ServiceLocator.sessionManager.getCurrentUser()

        if (user == null) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        lifecycleScope.launch {
            ServiceLocator.treatmentRepository
                .observeTreatments(user.uid)
                .collect { treatments ->
                    displayTreatments(treatments)
                }
        }
    }

    private fun displayTreatments(treatments: List<Treatment>) {
        // Keep the title and refresh only the treatment list
        while (container.childCount > 2) {
            container.removeViewAt(2)
        }

        if (treatments.isEmpty()) {
            val emptyMessage = TextView(this).apply {
                text = "You don't have any treatments yet."
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(0, 32, 0, 32)
            }

            container.addView(emptyMessage)
            return
        }

        treatments.forEach { treatment ->
            val treatmentView = TextView(this).apply {
                text = """
                    ${treatment.medicineName}
                    
                    Dosage: ${treatment.dosage}
                    Frequency: Every ${treatment.frequencyHours} hours
                    Duration: ${treatment.durationDays} days
                    Pills remaining: ${treatment.pillsLeft}
                    Status: ${treatment.status}
                """.trimIndent()

                textSize = 16f
                setPadding(16, 20, 16, 20)
            }

            container.addView(treatmentView)
        }
    }
}
