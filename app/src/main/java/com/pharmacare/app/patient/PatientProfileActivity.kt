
package com.pharmacare.app.patient

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.PatientProfile
import com.pharmacare.app.common.model.SyncStatus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import android.content.Intent

class PatientProfileActivity : AppCompatActivity() {

    private lateinit var birthDateInput: EditText
    private lateinit var allergiesInput: EditText
    private lateinit var caregiverNameInput: EditText
    private lateinit var caregiverPhoneInput: EditText
    private lateinit var notificationsSwitch: Switch
    private lateinit var saveButton: Button

    private var selectedBirthDate: Long = 0L

    private val dateFormat =
        SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = ServiceLocator.sessionManager.getCurrentUser()

        if (user == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        createLayout()

        birthDateInput.setOnClickListener {
            showDatePicker()
        }

        saveButton.setOnClickListener {
            saveProfile(user.uid)
        }

        loadExistingProfile(user.uid)
    }

    private fun createLayout() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
        }

        val scrollView = ScrollView(this)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun addLabel(text: String) {
            content.addView(TextView(this).apply {
                this.text = text
                textSize = 16f
                setPadding(0, 20, 0, 8)
            })
        }

        fun addField(hint: String, multiline: Boolean = false): EditText {
            val field = EditText(this).apply {
                this.hint = hint
                textSize = 16f
                if (multiline) {
                    minLines = 3
                    gravity = android.view.Gravity.TOP
                }
            }

            content.addView(field)
            return field
        }

        content.addView(TextView(this).apply {
            text = "Complete your patient profile"
            textSize = 24f
            setPadding(0, 0, 0, 20)
        })

        addLabel("Date of birth")
        birthDateInput = addField("Select your birth date").apply {
            isFocusable = false
            isClickable = true
        }

        addLabel("Allergies")
        allergiesInput = addField(
            "Enter your allergies, or write None",
            multiline = true
        )

        addLabel("Caregiver name")
        caregiverNameInput = addField("Caregiver's full name")

        addLabel("Caregiver phone")
        caregiverPhoneInput = addField("Caregiver's phone number")

        notificationsSwitch = Switch(this).apply {
            text = "Enable medication notifications"
            isChecked = true
            setPadding(0, 24, 0, 24)
        }

        content.addView(notificationsSwitch)

        saveButton = Button(this).apply {
            text = "Save profile"
        }

        content.addView(saveButton)

        scrollView.addView(content)
        root.addView(scrollView)

        setContentView(root)
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->
                calendar.set(year, month, day)
                selectedBirthDate = calendar.timeInMillis
                birthDateInput.setText(dateFormat.format(calendar.time))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.maxDate = System.currentTimeMillis()
            show()
        }
    }

    private fun loadExistingProfile(uid: String) {
        lifecycleScope.launch {
            ServiceLocator.patientRepository
                .observeProfile(uid)
                .collect { profile ->

                    if (profile != null) {
                        selectedBirthDate = profile.birthDate

                        if (profile.birthDate > 0L) {
                            birthDateInput.setText(
                                dateFormat.format(Date(profile.birthDate))
                            )
                        }

                        allergiesInput.setText(profile.allergies)
                        caregiverNameInput.setText(profile.caregiverName)
                        caregiverPhoneInput.setText(profile.caregiverPhone)
                        notificationsSwitch.isChecked =
                            profile.notificationsEnabled
                    }
                }
        }
    }

    private fun saveProfile(uid: String) {

        if (selectedBirthDate == 0L) {
            Toast.makeText(
                this,
                "Please select your date of birth",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val profile = PatientProfile(
            uid = uid,
            birthDate = selectedBirthDate,
            allergies = allergiesInput.text.toString().trim(),
            caregiverName = caregiverNameInput.text.toString().trim(),
            caregiverPhone = caregiverPhoneInput.text.toString().trim(),
            reminderLeadMinutes = 5,
            notificationsEnabled = notificationsSwitch.isChecked,
            language = "fr",
            darkTheme = false,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.SYNCED
        )

        saveButton.isEnabled = false

        lifecycleScope.launch {
            val result = ServiceLocator.patientRepository.saveProfile(profile)

            saveButton.isEnabled = true

            when (result) {
                is AppResult.Success -> {
                    Toast.makeText(
                        this@PatientProfileActivity,
                        "Profile saved successfully!",
                        Toast.LENGTH_SHORT
                    ).show()

                    startActivity(
                        Intent(this@PatientProfileActivity, com.pharmacare.app.MainActivity::class.java)
                    )
                    finish()
                }

                is AppResult.Failure -> {
                    Toast.makeText(
                        this@PatientProfileActivity,
                        result.message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
}
