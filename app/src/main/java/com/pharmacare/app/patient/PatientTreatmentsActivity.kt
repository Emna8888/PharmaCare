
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
import com.pharmacare.app.common.model.TreatmentStatus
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
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup

class PatientTreatmentsActivity : AppCompatActivity() {
    private val green = Color.rgb(23, 107, 69)
    private val backgroundColor = Color.rgb(244, 247, 245)
    private val textColor = Color.rgb(36, 51, 43)
    private val mutedColor = Color.rgb(109, 123, 114)

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun roundedBackground(
        color: Int,
        radius: Int,
        strokeColor: Int? = null
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()

            if (strokeColor != null) {
                setStroke(dp(1), strokeColor)
            }
        }
    }
    private val notificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { isGranted ->
            if (isGranted) {
                Toast.makeText(
                    this,
                    "Autorisation des notifications accordée",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Les notifications sont désactivées",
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
            hint = "Nom du médicament"
            textSize = 14f
            setTextColor(textColor)
            setHintTextColor(mutedColor)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = roundedBackground(
                Color.WHITE,
                12,
                Color.rgb(224, 233, 227)
            )
        }

        val dosageInput = android.widget.EditText(this).apply {
            hint = "Posologie (selon la prescription)"
            textSize = 14f
            setTextColor(textColor)
            setHintTextColor(mutedColor)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = roundedBackground(
                Color.WHITE,
                12,
                Color.rgb(224, 233, 227)
            )
        }

        val frequencyInput = android.widget.EditText(this).apply {
            hint = "Fréquence en heures (selon la prescription)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            textSize = 14f
            setTextColor(textColor)
            setHintTextColor(mutedColor)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = roundedBackground(
                Color.WHITE,
                12,
                Color.rgb(224, 233, 227)
            )
        }

        val durationInput = android.widget.EditText(this).apply {
            hint = "Durée en jours (selon la prescription)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            textSize = 14f
            setTextColor(textColor)
            setHintTextColor(mutedColor)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = roundedBackground(
                Color.WHITE,
                12,
                Color.rgb(224, 233, 227)
            )
        }

        val pillsInput = android.widget.EditText(this).apply {
            hint = "Quantité initiale de comprimés"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            textSize = 14f
            setTextColor(textColor)
            setHintTextColor(mutedColor)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = roundedBackground(
                Color.WHITE,
                12,
                Color.rgb(224, 233, 227)
            )
        }

        var selectedFirstDose: Long? = null

        val firstDoseButton = android.widget.Button(this).apply {
            text = "Choisir la date et l'heure de la première dose"
            textSize = 13f
            isAllCaps = false
            setTextColor(green)
            background = roundedBackground(
                Color.rgb(232, 245, 236),
                12
            )
            setPadding(dp(12), dp(12), dp(12), dp(12))

            setOnClickListener {
                showFirstDosePicker { timestamp ->
                    selectedFirstDose = timestamp
                    text = "Première dose : ${dateTimeFormat.format(Date(timestamp))}"
                }
            }
        }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(12))

            val fields = listOf(
                medicineInput,
                dosageInput,
                frequencyInput,
                durationInput
            )

            fields.forEach { field ->
                addView(
                    field,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(12)
                    }
                )
            }

            addView(
                firstDoseButton,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }
            )

            addView(
                pillsInput,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        val scrollView = android.widget.ScrollView(this).apply {
            isFillViewport = true
            addView(
                layout,
                android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Ajouter un traitement")
            .setView(scrollView)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener {
                            val medicine = medicineInput.text.toString().trim()
                            val dosage = dosageInput.text.toString().trim()
                            val frequency = frequencyInput.text.toString().toIntOrNull()
                            val duration = durationInput.text.toString().toIntOrNull()
                            val pills = pillsInput.text.toString().toIntOrNull()

                            if (medicine.isBlank() || dosage.isBlank() ||
                                frequency == null || frequency <= 0 ||
                                duration == null || duration <= 0 ||
                                pills == null || pills <= 0 ||
                                selectedFirstDose == null
                            ) {
                                Toast.makeText(
                                    this@PatientTreatmentsActivity,
                                    "Veuillez saisir des informations valides sur le traitement",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@setOnClickListener
                            }

                            val firstDoseTimestamp = selectedFirstDose

                            if (firstDoseTimestamp == null) {
                                Toast.makeText(
                                    this@PatientTreatmentsActivity,
                                    "Veuillez sélectionner la date et l'heure de la première dose",
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@setOnClickListener
                            }

                            saveTreatment(
                                medicine,
                                dosage,
                                frequency,
                                duration,
                                firstDoseTimestamp,
                                pills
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
        firstDoseTimestamp: Long,
        pills: Int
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
            pillsTotal = pills,
            pillsLeft = pills,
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
                                "Traitement et calendrier des doses enregistrés avec succès !",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        is com.pharmacare.app.common.AppResult.Failure -> {
                            Toast.makeText(
                                this@PatientTreatmentsActivity,
                                "Traitement enregistré, mais échec de l'enregistrement du calendrier des doses : ${doseResult.message}",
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

        val scrollView = android.widget.ScrollView(this).apply {
            setBackgroundColor(backgroundColor)
            isFillViewport = true
        }

        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(32))
        }

        scrollView.addView(
            container,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(scrollView)

        addTitle()
        observeTreatments()
        requestNotificationPermission()
    }

    private fun addTitle() {
        val title = TextView(this).apply {
            text = "Mes traitements"
            textSize = 26f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.START
        }

        container.addView(
            title,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val subtitle = TextView(this).apply {
            text = "Suivez vos médicaments et vos prises quotidiennes"
            textSize = 14f
            setTextColor(mutedColor)
            setPadding(0, dp(6), 0, dp(20))
        }

        container.addView(subtitle)

        val addButton = android.widget.Button(this).apply {
            text = "+  Ajouter un traitement"
            textSize = 15f
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = roundedBackground(green, 12)
            setPadding(dp(16), dp(12), dp(16), dp(12))

            setOnClickListener {
                showAddTreatmentDialog()
            }
        }

        container.addView(
            addButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(52)
            ).apply {
                bottomMargin = dp(24)
            }
        )
    }

    private fun observeTreatments() {
        val user = ServiceLocator.sessionManager.getCurrentUser()

        if (user == null) {
            Toast.makeText(this, "Veuillez vous reconnecter", Toast.LENGTH_SHORT).show()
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

                    doses.filter { it.status == DoseStatus.PENDING }
                        .forEach { dose ->
                            DoseReminderScheduler.schedule(
                                this@PatientTreatmentsActivity,
                                dose
                            )
                        }

                    if (doses.isEmpty()) {
                        doseContainer.addView(TextView(this@PatientTreatmentsActivity).apply {
                            text = "Aucune dose programmée."
                            textSize = 13f
                            setTextColor(mutedColor)
                            setPadding(dp(8), dp(8), dp(8), dp(8))
                        })
                        return@collect
                    }

                    doses.forEach { dose ->

                        val doseCard = LinearLayout(this@PatientTreatmentsActivity).apply {
                            orientation = LinearLayout.VERTICAL
                            setPadding(dp(14), dp(14), dp(14), dp(14))
                            background = roundedBackground(
                                Color.WHITE,
                                14,
                                Color.rgb(224, 233, 227)
                            )
                        }

                        val date = Date(dose.scheduledAt)
                        val formattedDate = dateTimeFormat.format(date)

                        val doseDate = TextView(this@PatientTreatmentsActivity).apply {
                            text = formattedDate
                            textSize = 14f
                            setTypeface(null, android.graphics.Typeface.BOLD)
                            setTextColor(textColor)
                        }

                        doseCard.addView(doseDate)

                        val statusText = when (dose.status) {
                            DoseStatus.PENDING -> "En attente"
                            DoseStatus.TAKEN -> "Prise"
                            DoseStatus.SKIPPED -> "Ignorée"
                            DoseStatus.MISSED -> "Manquée"
                        }

                        val statusColor = when (dose.status) {
                            DoseStatus.PENDING -> Color.rgb(154, 87, 0)
                            DoseStatus.TAKEN -> green
                            DoseStatus.SKIPPED -> Color.rgb(97, 97, 97)
                            DoseStatus.MISSED -> Color.rgb(179, 38, 30)
                        }

                        val statusBackground = when (dose.status) {
                            DoseStatus.PENDING -> Color.rgb(255, 243, 224)
                            DoseStatus.TAKEN -> Color.rgb(232, 245, 236)
                            DoseStatus.SKIPPED -> Color.rgb(238, 238, 238)
                            DoseStatus.MISSED -> Color.rgb(252, 232, 230)
                        }

                        val statusBadge = TextView(this@PatientTreatmentsActivity).apply {
                            text = "Statut : $statusText"
                            textSize = 12f
                            setTypeface(null, android.graphics.Typeface.BOLD)
                            setTextColor(statusColor)
                            setPadding(dp(9), dp(6), dp(9), dp(6))
                            background = roundedBackground(statusBackground, 20)
                        }

                        doseCard.addView(
                            statusBadge,
                            LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.WRAP_CONTENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            ).apply {
                                topMargin = dp(8)
                            }
                        )

                        if (dose.status == DoseStatus.PENDING) {
                            val takenButton = android.widget.Button(
                                this@PatientTreatmentsActivity
                            ).apply {
                                text = "Marquer comme prise"
                                textSize = 13f
                                isAllCaps = false
                                setTextColor(Color.WHITE)
                                background = roundedBackground(green, 10)
                                setPadding(dp(12), dp(8), dp(12), dp(8))
                            }

                            takenButton.setOnClickListener {
                                takenButton.isEnabled = false

                                lifecycleScope.launch {
                                    val currentTime = System.currentTimeMillis()

                                    val updatedDose = dose.copy(
                                        status = DoseStatus.TAKEN,
                                        takenAt = currentTime,
                                        updatedAt = currentTime
                                    )

                                    when (
                                        val result = ServiceLocator.treatmentRepository
                                            .markDoseTaken(updatedDose)
                                    ) {
                                        is AppResult.Success -> {
                                            Toast.makeText(
                                                this@PatientTreatmentsActivity,
                                                "Dose marquée comme prise",
                                                Toast.LENGTH_SHORT
                                            ).show()

                                            DoseReminderScheduler.cancel(
                                                this@PatientTreatmentsActivity,
                                                dose
                                            )
                                        }

                                        is AppResult.Failure -> {
                                            takenButton.isEnabled = true

                                            Toast.makeText(
                                                this@PatientTreatmentsActivity,
                                                "Impossible de mettre à jour la dose : ${result.message}",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            }

                            doseCard.addView(
                                takenButton,
                                LinearLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    dp(46)
                                ).apply {
                                    topMargin = dp(12)
                                }
                            )
                        }

                        doseContainer.addView(
                            doseCard,
                            LinearLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.WRAP_CONTENT
                            ).apply {
                                bottomMargin = dp(8)
                            }
                        )
                    }
                }
        }
    }
    private fun displayTreatments(treatments: List<Treatment>) {

        doseObserverJobs.values.forEach { it.cancel() }
        doseObserverJobs.clear()

        while (container.childCount > 3) {
            container.removeViewAt(2)
        }

        if (treatments.isEmpty()) {
            val emptyCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(24), dp(32), dp(24), dp(32))
                background = roundedBackground(Color.WHITE, 18)
            }

            emptyCard.addView(TextView(this).apply {
                text = "Aucun traitement pour le moment"
                textSize = 17f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(textColor)
                gravity = Gravity.CENTER
            })

            emptyCard.addView(TextView(this).apply {
                text = "Ajoutez un traitement pour commencer votre suivi"
                textSize = 13f
                setTextColor(mutedColor)
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, 0)
            })

            container.addView(emptyCard)
            return
        }

        treatments.forEach { treatment ->

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(18), dp(18), dp(18))
                background = roundedBackground(
                    Color.WHITE,
                    18,
                    Color.rgb(224, 233, 227)
                )
                elevation = dp(2).toFloat()
            }

            val medicineTitle = TextView(this).apply {
                text = treatment.medicineName
                textSize = 19f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(textColor)
            }

            card.addView(medicineTitle)

            val statusText = when (treatment.status) {
                TreatmentStatus.ACTIVE -> "En cours"
                TreatmentStatus.COMPLETED -> "Terminé"
                TreatmentStatus.CANCELLED -> "Annulé"
            }

            val statusColor = when (treatment.status) {
                TreatmentStatus.ACTIVE -> green
                TreatmentStatus.COMPLETED -> Color.rgb(0, 105, 92)
                TreatmentStatus.CANCELLED -> Color.rgb(179, 38, 30)
            }

            val statusBadge = TextView(this).apply {
                text = statusText
                textSize = 12f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(statusColor)
                setPadding(dp(10), dp(6), dp(10), dp(6))
                background = roundedBackground(
                    when (treatment.status) {
                        TreatmentStatus.ACTIVE -> Color.rgb(232, 245, 236)
                        TreatmentStatus.COMPLETED -> Color.rgb(224, 242, 241)
                        TreatmentStatus.CANCELLED -> Color.rgb(252, 232, 230)
                    },
                    20
                )
            }

            card.addView(
                statusBadge,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(10)
                    bottomMargin = dp(16)
                }
            )

            val details = listOf(
                "Posologie" to treatment.dosage,
                "Fréquence" to "Toutes les ${treatment.frequencyHours} heures",
                "Durée" to "${treatment.durationDays} jours",
                "Comprimés restants" to "${treatment.pillsLeft}"
            )

            details.forEach { (label, value) ->
                val detailRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(0, dp(5), 0, dp(5))
                }

                detailRow.addView(TextView(this).apply {
                    text = label
                    textSize = 13f
                    setTextColor(mutedColor)
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                detailRow.addView(TextView(this).apply {
                    text = value
                    textSize = 13f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setTextColor(textColor)
                    gravity = Gravity.END
                })

                card.addView(detailRow)
            }

            container.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(12)
                }
            )

            val doseContainer = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(4), dp(8), dp(16))
            }

            container.addView(doseContainer)

            displayDoses(treatment.id, doseContainer)
        }
    }
}
