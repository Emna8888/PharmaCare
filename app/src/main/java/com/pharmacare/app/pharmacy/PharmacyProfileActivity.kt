
package com.pharmacare.app.pharmacy

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.Pharmacy
import kotlinx.coroutines.launch

class PharmacyProfileActivity : AppCompatActivity() {

    private lateinit var nameInput: EditText
    private lateinit var addressInput: EditText
    private lateinit var phoneInput: EditText
    private lateinit var hoursInput: EditText
    private lateinit var dutyGroup: RadioGroup
    private lateinit var dutyYes: RadioButton
    private lateinit var dutyNo: RadioButton
    private lateinit var saveButton: Button

    private var currentPharmacy: Pharmacy? = null

    private val green = Color.rgb(23, 107, 69)
    private val darkText = Color.rgb(36, 51, 43)
    private val secondaryText = Color.rgb(109, 123, 114)
    private val screenBackground = Color.rgb(244, 247, 245)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        loadPharmacy()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            setBackgroundColor(screenBackground)
        }

        val scroll = ScrollView(this)
        scroll.isFillViewport = true

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "Profil de la pharmacie"
            textSize = 26f
            setTextColor(darkText)
            setTypeface(null, Typeface.BOLD)
        }

        content.addView(
            title,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val subtitle = TextView(this).apply {
            text = "Gérez les informations de votre établissement."
            textSize = 14f
            setTextColor(secondaryText)
            setPadding(0, dp(8), 0, dp(22))
        }
        content.addView(subtitle)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(20))
            background = roundedBackground(
                Color.WHITE,
                18,
                Color.rgb(224, 233, 227)
            )
            elevation = dp(2).toFloat()
        }

        val sectionTitle = TextView(this).apply {
            text = "Informations générales"
            textSize = 18f
            setTextColor(darkText)
            setTypeface(null, Typeface.BOLD)
        }
        card.addView(sectionTitle)

        val sectionSubtitle = TextView(this).apply {
            text = "Vérifiez et mettez à jour vos coordonnées."
            textSize = 13f
            setTextColor(secondaryText)
            setPadding(0, dp(6), 0, dp(20))
        }
        card.addView(sectionSubtitle)

        nameInput = createInput("Nom de la pharmacie")
        addressInput = createInput("Adresse complète")
        phoneInput = createInput("Numéro de téléphone").apply {
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        hoursInput = createInput("Ex. : 08:00 - 18:00").apply {
            minLines = 1
            maxLines = 2
        }

        addField(card, "Nom de la pharmacie", nameInput)
        addField(card, "Adresse", addressInput)
        addField(card, "Téléphone", phoneInput)
        addField(card, "Horaires d'ouverture", hoursInput)

        val dutyLabel = TextView(this).apply {
            text = "Service de garde"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(darkText)
            setPadding(0, dp(18), 0, dp(8))
        }
        card.addView(dutyLabel)

        dutyGroup = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
        }

        dutyYes = RadioButton(this).apply {
            id = android.view.View.generateViewId()
            text = "Oui"
            textSize = 15f
            setTextColor(darkText)
            buttonTintList = android.content.res.ColorStateList.valueOf(green)
        }

        dutyNo = RadioButton(this).apply {
            id = android.view.View.generateViewId()
            text = "Non"
            textSize = 15f
            setTextColor(darkText)
            buttonTintList = android.content.res.ColorStateList.valueOf(green)
        }

        dutyGroup.addView(
            dutyYes,
            RadioGroup.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )
        dutyGroup.addView(
            dutyNo,
            RadioGroup.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            )
        )

        card.addView(dutyGroup)

        saveButton = Button(this).apply {
            text = "Enregistrer les modifications"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedBackground(green, 12)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { savePharmacy() }
        }

        val buttonParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            topMargin = dp(24)
        }
        card.addView(saveButton, buttonParams)

        content.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }

    private fun addField(
        parent: LinearLayout,
        labelText: String,
        input: EditText
    ) {
        val label = TextView(this).apply {
            text = labelText
            textSize = 14f
            setTextColor(darkText)
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(14), 0, dp(7))
        }
        parent.addView(label)

        parent.addView(
            input,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun createInput(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            textSize = 15f
            setTextColor(darkText)
            setHintTextColor(secondaryText)
            setSingleLine(false)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = roundedBackground(
                Color.WHITE,
                12,
                Color.rgb(224, 233, 227)
            )
        }
    }

    private fun loadPharmacy() {
        lifecycleScope.launch {
            try {
                val pharmacist = ServiceLocator.sessionManager.getCurrentUser()

                if (pharmacist == null) {
                    Toast.makeText(
                        this@PharmacyProfileActivity,
                        "Session introuvable.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                val pharmacy = ServiceLocator.pharmacyRepository
                    .getById(pharmacist.uid)

                if (pharmacy == null) {
                    Toast.makeText(
                        this@PharmacyProfileActivity,
                        "Aucune pharmacie disponible.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                currentPharmacy = pharmacy

                nameInput.setText(pharmacy.name)
                addressInput.setText(pharmacy.address)
                phoneInput.setText(pharmacy.phone)
                hoursInput.setText(pharmacy.openingHours)

                if (pharmacy.onDuty) {
                    dutyYes.isChecked = true
                } else {
                    dutyNo.isChecked = true
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@PharmacyProfileActivity,
                    "Erreur de chargement : ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun savePharmacy() {
        val oldPharmacy = currentPharmacy ?: run {
            Toast.makeText(
                this,
                "Pharmacie introuvable.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val name = nameInput.text.toString().trim()
        val address = addressInput.text.toString().trim()
        val phone = phoneInput.text.toString().trim()
        val hours = hoursInput.text.toString().trim()

        if (name.isBlank() || address.isBlank() || phone.isBlank()) {
            Toast.makeText(
                this,
                "Le nom, l'adresse et le téléphone sont obligatoires.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (dutyGroup.checkedRadioButtonId == -1) {
            Toast.makeText(
                this,
                "Choisissez oui ou non pour le service de garde.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val onDuty = dutyGroup.checkedRadioButtonId == dutyYes.id

        val updatedPharmacy = oldPharmacy.copy(
            name = name,
            address = address,
            phone = phone,
            openingHours = hours,
            onDuty = onDuty,
            updatedAt = System.currentTimeMillis()
        )

        lifecycleScope.launch {
            saveButton.isEnabled = false
            saveButton.text = "Enregistrement..."

            try {
                when (
                    val result = ServiceLocator.pharmacyRepository.save(
                        updatedPharmacy
                    )
                ) {
                    is AppResult.Success -> {
                        currentPharmacy = updatedPharmacy

                        Toast.makeText(
                            this@PharmacyProfileActivity,
                            "Profil enregistré avec succès.",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    is AppResult.Failure -> {
                        Toast.makeText(
                            this@PharmacyProfileActivity,
                            "Échec : ${result.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@PharmacyProfileActivity,
                    "Erreur : ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                saveButton.isEnabled = true
                saveButton.text = "Enregistrer les modifications"
            }
        }
    }

    private fun roundedBackground(
        color: Int,
        radiusDp: Int,
        strokeColor: Int? = null
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()

            if (strokeColor != null) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
