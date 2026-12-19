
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
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup

class PatientProfileActivity : AppCompatActivity() {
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
            Toast.makeText(this, "Veuillez vous connecter d'abord", Toast.LENGTH_LONG).show()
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
        val scrollView = ScrollView(this).apply {
            setBackgroundColor(backgroundColor)
            isFillViewport = true
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(32))
        }

        content.addView(TextView(this).apply {
            text = "Mon profil"
            textSize = 26f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
        })

        content.addView(TextView(this).apply {
            text = "Gérez vos informations personnelles et vos préférences"
            textSize = 14f
            setTextColor(mutedColor)
            setPadding(0, dp(6), 0, dp(24))
        })

        val profileCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = roundedBackground(
                Color.WHITE,
                18,
                Color.rgb(224, 233, 227)
            )
            elevation = dp(2).toFloat()
        }

        fun addLabel(text: String) {
            profileCard.addView(TextView(this).apply {
                this.text = text
                textSize = 14f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(textColor)
                setPadding(0, dp(14), 0, dp(8))
            })
        }

        fun addField(hint: String, multiline: Boolean = false): EditText {
            val field = EditText(this).apply {
                this.hint = hint
                textSize = 14f
                setTextColor(textColor)
                setHintTextColor(mutedColor)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = roundedBackground(
                    Color.WHITE,
                    12,
                    Color.rgb(224, 233, 227)
                )

                if (multiline) {
                    minLines = 3
                    gravity = Gravity.TOP
                }
            }

            profileCard.addView(
                field,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )

            return field
        }

        addLabel("Date de naissance")
        birthDateInput = addField("Sélectionnez votre date de naissance").apply {
            isFocusable = false
            isClickable = true
        }

        addLabel("Allergies")
        allergiesInput = addField(
            "Indiquez vos allergies, ou écrivez Aucune",
            multiline = true
        )

        addLabel("Personne à contacter")
        caregiverNameInput = addField("Nom complet de la personne à contacter")

        addLabel("Téléphone de la personne à contacter")
        caregiverPhoneInput = addField("Numéro de téléphone")

        content.addView(
            profileCard,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val notificationCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = roundedBackground(
                Color.WHITE,
                18,
                Color.rgb(224, 233, 227)
            )
            elevation = dp(2).toFloat()
        }

        notificationCard.addView(TextView(this).apply {
            text = "Rappels et notifications"
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(textColor)
        })

        notificationsSwitch = Switch(this).apply {
            text = "Activer les rappels de médicaments"
            textSize = 14f
            setTextColor(textColor)
            isChecked = true
            setPadding(0, dp(12), 0, 0)
        }

        notificationCard.addView(notificationsSwitch)

        content.addView(
            notificationCard,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(16)
            }
        )

        saveButton = Button(this).apply {
            text = "Enregistrer le profil"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedBackground(green, 12)
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }

        content.addView(
            saveButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(22)
            }
        )

        scrollView.addView(
            content,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(scrollView)
    }
    private fun showDatePicker() {
        val calendar = Calendar.getInstance()

        DatePickerDialog(
            this,
            { _, year, month, day ->
                calendar.set(year, month, day)
                calendar.set(Calendar.HOUR_OF_DAY, 12)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)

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
                "Veuillez sélectionner votre date de naissance",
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
                        "Profil enregistré avec succès !",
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
