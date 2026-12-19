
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
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.Date
import com.pharmacare.app.common.Millis
import com.pharmacare.app.common.model.DoseLog
import com.pharmacare.app.common.model.DoseStatus
import kotlinx.coroutines.Job
import com.pharmacare.app.common.AppResult
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.pharmacare.app.notifications.DoseReminderScheduler

class PatientTreatmentsActivity : AppCompatActivity() {
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                Toast.makeText(
                    this,
                    "Notification permission granted",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Notifications are disabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

            val permission = Manifest.permission.POST_NOTIFICATIONS

            if (
                ContextCompat.checkSelfPermission(
                    this,
                    permission
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(permission)
            }
        }
    }
    private var selectedStartDate = Calendar.getInstance()
    private val doseObserverJobs = mutableMapOf<String, Job>()


    private val dateTimeFormat =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    private fun showFirstDosePicker(onSelected: (Long) -> Unit) {
        val calendar = selectedStartDate.clone() as Calendar

        DatePickerDialog(
            this,
            { _, year, month, day ->
                calendar.set(Calendar.YEAR, year)
                calendar.set(Calendar.MONTH, month)
                calendar.set(Calendar.DAY_OF_MONTH, day)

                TimePickerDialog(
                    this,
                    { _, hour, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hour)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)
                        calendar.set(Calendar.MILLISECOND, 0)

                        selectedStartDate = calendar
                        onSelected(calendar.timeInMillis)
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true
                ).show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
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
        var selectedFirstDose: Long? = null

        val firstDoseButton = android.widget.Button(this).apply {
            text = "Select first dose date & time"

            setOnClickListener {
                showFirstDosePicker { timestamp ->
                    selectedFirstDose = timestamp
                    text = "First dose: ${dateTimeFormat.format(Date(timestamp))}"
                }
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 16, 40, 0)
            addView(medicineInput)
            addView(dosageInput)
            addView(frequencyInput)
            addView(durationInput)
            addView(firstDoseButton)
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
                                duration == null || duration <= 0 ||
                                selectedFirstDose == null
                            ) {
                                Toast.makeText(
                                    this@PatientTreatmentsActivity,
                                    "Please enter valid treatment details",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@setOnClickListener
                            }

                            val firstDoseTimestamp = selectedFirstDose

                            if (firstDoseTimestamp == null) {
                                Toast.makeText(
                                    this@PatientTreatmentsActivity,
                                    "Please select the first dose date and time",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@setOnClickListener
                            }

                            saveTreatment(
                                medicine,
                                dosage,
                                frequency,
                                duration,
                                firstDoseTimestamp
                            )

                            dismiss()
                        }
                }
                show()
            }
    }
    private fun generateDoseSchedule(treatment: Treatment): List<DoseLog> {
        val doses = mutableListOf<DoseLog>()

        val intervalMillis =
            treatment.frequencyHours.toLong() * Millis.HOUR

        val endTime =
            treatment.startDate + treatment.durationDays.toLong() * Millis.DAY

        var scheduledAt = treatment.startDate

        while (scheduledAt < endTime) {
            doses.add(
                DoseLog(
                    id = "${treatment.id}_$scheduledAt",
                    treatmentId = treatment.id,
                    patientId = treatment.patientId,
                    medicineName = treatment.medicineName,
                    scheduledAt = scheduledAt,
                    status = DoseStatus.PENDING,
                    updatedAt = System.currentTimeMillis()
                )
            )

            scheduledAt += intervalMillis
        }

        return doses
    }


    private fun saveTreatment(
        medicine: String,
        dosage: String,
        frequency: Int,
        duration: Int,
        firstDoseTimestamp: Long
    ) {
        val user = ServiceLocator.sessionManager.getCurrentUser() ?: return

        val treatment = Treatment(
            id = java.util.UUID.randomUUID().toString(),
            patientId = user.uid,
            medicineName = medicine,
            dosage = dosage,
            frequencyHours = frequency,
            startDate = firstDoseTimestamp,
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
                    val doses = generateDoseSchedule(treatment)

                    when (
                        val doseResult = ServiceLocator.treatmentRepository.saveDoses(doses)
                    ) {
                        is com.pharmacare.app.common.AppResult.Success -> {

                            doses.forEach { dose ->
                                DoseReminderScheduler.schedule(
                                    this@PatientTreatmentsActivity,
                                    dose
                                )
                            }

                            Toast.makeText(
                                this@PatientTreatmentsActivity,
                                "Treatment and dose schedule saved successfully!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        is com.pharmacare.app.common.AppResult.Failure -> {
                            Toast.makeText(
                                this@PatientTreatmentsActivity,
                                "Treatment saved, but dose schedule failed: ${doseResult.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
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
        requestNotificationPermission()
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
    private fun displayDoses(treatmentId: String, doseContainer: LinearLayout) {
        doseObserverJobs[treatmentId] = lifecycleScope.launch {
            ServiceLocator.treatmentRepository
                .observeDoses(treatmentId)
                .collect { doses ->

                    doseContainer.removeAllViews()
                    doses
                        .filter { it.status == DoseStatus.PENDING }
                        .forEach { dose ->
                            DoseReminderScheduler.schedule(
                                this@PatientTreatmentsActivity,
                                dose
                            )
                        }

                    if (doses.isEmpty()) {
                        doseContainer.addView(TextView(this@PatientTreatmentsActivity).apply {
                            text = "No scheduled doses."
                            textSize = 14f
                        })
                        return@collect
                    }

                    doses.forEach { dose ->

                        val doseView = TextView(this@PatientTreatmentsActivity).apply {
                            val date = Date(dose.scheduledAt)
                            val formattedDate = dateTimeFormat.format(date)

                            text = "$formattedDate\nStatus: ${dose.status}"
                            textSize = 14f
                            setPadding(12, 12, 12, 12)
                        }

                        doseContainer.addView(doseView)

                        if (dose.status == DoseStatus.PENDING) {
                            val takenButton = android.widget.Button(
                                this@PatientTreatmentsActivity
                            ).apply {
                                text = "Mark as taken"

                                setOnClickListener {
                                    lifecycleScope.launch {
                                        val updatedDose = dose.copy(
                                            status = DoseStatus.TAKEN,
                                            takenAt = System.currentTimeMillis(),
                                            updatedAt = System.currentTimeMillis()
                                        )

                                        when (
                                            val result = ServiceLocator.treatmentRepository
                                                .updateDose(updatedDose)
                                        ) {
                                            is AppResult.Success -> {
                                                DoseReminderScheduler.cancel(
                                                    this@PatientTreatmentsActivity,
                                                    dose
                                                )
                                                Toast.makeText(
                                                    this@PatientTreatmentsActivity,
                                                    "Dose marked as taken",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }

                                            is AppResult.Failure -> {
                                                Toast.makeText(
                                                    this@PatientTreatmentsActivity,
                                                    "Could not update dose: ${result.message}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                }
                            }

                            doseContainer.addView(takenButton)
                        }
                    }
                }
        }
    }

    private fun displayTreatments(treatments: List<Treatment>) {

        // Cancel previous dose observers before rebuilding the list
        doseObserverJobs.values.forEach { it.cancel() }
        doseObserverJobs.clear()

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

            // Container for this treatment's scheduled doses
            val doseContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(32, 0, 16, 16)
            }

            container.addView(doseContainer)

            // Observe and display the doses
            displayDoses(treatment.id, doseContainer)
        }
    }
}
