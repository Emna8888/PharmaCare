
package com.pharmacare.app.requests

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.pharmacare.app.requests.PrescriptionPhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.app.Activity
import android.content.Intent

class PatientRequestsActivity : AppCompatActivity() {

    private val green = Color.rgb(20, 125, 85)
    private val dark = Color.rgb(35, 48, 42)
    private val muted = Color.rgb(112, 128, 119)

    private lateinit var root: LinearLayout
    private lateinit var pharmacySpinner: Spinner
    private lateinit var typeSpinner: Spinner
    private lateinit var medicineSpinner: Spinner
    private lateinit var quantityInput: EditText
    private lateinit var noteInput: EditText
    private lateinit var photoButton: Button
    private lateinit var sendButton: Button
    private lateinit var medicines: List<Medicine>

    private var pharmacies: List<Pharmacy> = emptyList()
    private var selectedPhotoUri: Uri? = null
    private var loadingMedicines = false

    private val photoPicker =
        registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            selectedPhotoUri = uri
            photoButton.text = if (uri != null) {
                "Photo sélectionnée ✓"
            } else {
                "Choisir une photo d'ordonnance"
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = ServiceLocator.sessionManager.getCurrentUser()
        if (user == null) {
            Toast.makeText(this, "Connectez-vous d'abord.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp(), 20.dp(), 20.dp(), 24.dp())
            setBackgroundColor(Color.rgb(245, 248, 246))
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }
        setContentView(scroll)

        addText("Mes demandes", 26f, true, dark)
        addText(
            "Réservez vos médicaments ou envoyez une ordonnance.",
            14f,
            false,
            muted
        )

        addText("Pharmacie", 16f, true, dark)
        pharmacySpinner = Spinner(this)
        root.addView(pharmacySpinner, matchWrap())

        addText("Type de demande", 16f, true, dark)
        typeSpinner = Spinner(this)
        typeSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Réservation de médicaments", "Envoyer une ordonnance")
        )
        root.addView(typeSpinner, matchWrap())

        addText("Médicament", 16f, true, dark)
        medicineSpinner = Spinner(this)
        root.addView(medicineSpinner, matchWrap())

        addText("Quantité", 16f, true, dark)
        quantityInput = EditText(this).apply {
            hint = "Ex. : 2"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        root.addView(quantityInput, matchWrap())

        addText("Note (facultatif)", 16f, true, dark)
        noteInput = EditText(this).apply {
            hint = "Informations complémentaires"
            minLines = 2
            gravity = android.view.Gravity.TOP
        }
        root.addView(noteInput, matchWrap())

        photoButton = Button(this).apply {
            text = "Choisir une photo d'ordonnance"
            setOnClickListener { photoPicker.launch("image/*") }
        }
        root.addView(photoButton, matchWrap())

        sendButton = Button(this).apply {
            text = "Envoyer la demande"
            setTextColor(Color.WHITE)
            background = rounded(green, 12)
            setOnClickListener { submitRequest() }
        }
        root.addView(sendButton, matchWrap().apply {
            topMargin = 12.dp()
            bottomMargin = 24.dp()
        })

        addText("Historique et suivi", 21f, true, dark)
        addText(
            "Les statuts sont actualisés lorsque le dépôt de données les modifie.",
            13f,
            false,
            muted
        )

        typeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit

            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                updateFormVisibility()
            }
        }

        lifecycleScope.launch {
            try {
                pharmacies = ServiceLocator.pharmacyRepository.getAll()
                pharmacySpinner.adapter = ArrayAdapter(
                    this@PatientRequestsActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    pharmacies.map { "${it.name} — ${it.address}" }
                )

                pharmacySpinner.onItemSelectedListener =
                    object : AdapterView.OnItemSelectedListener {
                        override fun onNothingSelected(parent: AdapterView<*>?) = Unit

                        override fun onItemSelected(
                            parent: AdapterView<*>?,
                            view: View?,
                            position: Int,
                            id: Long
                        ) {
                            loadMedicines()
                        }
                    }

                if (pharmacies.isEmpty()) {
                    addText(
                        "Aucune pharmacie disponible pour le moment.",
                        14f,
                        false,
                        muted
                    )
                } else {
                    loadMedicines()
                }
            } catch (e: Exception) {
                toast("Impossible de charger les pharmacies : ${e.message}")
            }
        }

        lifecycleScope.launch {
            ServiceLocator.requestRepository
                .observeForPatient(user.uid)
                .collect { requests ->
                    renderRequests(requests)
                }
        }

        updateFormVisibility()
    }

    private fun loadMedicines() {
        if (pharmacies.isEmpty()) return

        lifecycleScope.launch {
            try {
                loadingMedicines = true
                val pharmacy = pharmacies[pharmacySpinner.selectedItemPosition]
                medicines = ServiceLocator.medicineRepository
                    .observeByPharmacy(pharmacy.id)
                    .first()
                    .filter { !it.deleted && it.available && it.quantity > 0 }

                medicineSpinner.adapter = ArrayAdapter(
                    this@PatientRequestsActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    medicines.map {
                        "${it.name} — ${it.price} DT (stock : ${it.quantity})"
                    }
                )
            } catch (e: Exception) {
                toast("Impossible de charger les médicaments : ${e.message}")
            } finally {
                loadingMedicines = false
            }
        }
    }

    private fun updateFormVisibility() {
        val reservation = typeSpinner.selectedItemPosition == 0
        medicineSpinner.visibility = if (reservation) View.VISIBLE else View.GONE
        quantityInput.visibility = if (reservation) View.VISIBLE else View.GONE
        photoButton.visibility = if (reservation) View.GONE else View.VISIBLE
    }

    private fun submitRequest() {
        val user = ServiceLocator.sessionManager.getCurrentUser() ?: return

        if (pharmacies.isEmpty()) {
            toast("Aucune pharmacie disponible.")
            return
        }

        val pharmacy = pharmacies[pharmacySpinner.selectedItemPosition]
        val isReservation = typeSpinner.selectedItemPosition == 0

        val quantity = quantityInput.text.toString().toIntOrNull()
        if (isReservation && (quantity == null || quantity <= 0)) {
            quantityInput.error = "Saisissez une quantité valide."
            return
        }

        val selectedMedicine = if (isReservation && medicines.isNotEmpty()) {
            medicines.getOrNull(medicineSpinner.selectedItemPosition)
        } else {
            null
        }

        if (isReservation && selectedMedicine == null) {
            toast("Aucun médicament disponible dans cette pharmacie.")
            return
        }

        if (!isReservation && selectedPhotoUri == null) {
            toast("Choisissez une photo de votre ordonnance.")
            return
        }


        val photoUri = selectedPhotoUri

        sendButton.isEnabled = false

        lifecycleScope.launch {
            try {
                val storedPhotoPath = if (!isReservation && photoUri != null) {
                    withContext(Dispatchers.IO) {
                        PrescriptionPhotoStorage.copyToAppStorage(
                            this@PatientRequestsActivity,
                            photoUri
                        )
                    }
                } else {
                    ""
                }

                val request = PharmacyRequest(
                    patientId = user.uid,
                    patientName = user.name,
                    patientPhone = user.phone,
                    pharmacyId = pharmacy.id,
                    pharmacyName = pharmacy.name,
                    type = if (isReservation) {
                        RequestType.RESERVATION
                    } else {
                        RequestType.PRESCRIPTION
                    },
                    items = if (isReservation && selectedMedicine != null) {
                        listOf(
                            RequestItem(
                                medicineId = selectedMedicine.id,
                                medicineName = selectedMedicine.name,
                                quantity = quantity!!
                            )
                        )
                    } else {
                        emptyList()
                    },
                    prescriptionPhotoUrl = storedPhotoPath,
                    note = noteInput.text.toString().trim()
                )

                when (val result = ServiceLocator.requestRepository.create(request)) {
                    is AppResult.Success -> {
                        toast("Demande envoyée avec succès.")
                        quantityInput.text.clear()
                        noteInput.text.clear()
                        selectedPhotoUri = null
                        photoButton.text = "Choisir une photo d'ordonnance"
                    }

                    is AppResult.Failure -> {
                        toast("Échec de l'envoi : ${result.message}")
                    }
                }
            } catch (e: Exception) {
                toast("Erreur : ${e.message ?: "Impossible d'envoyer la demande."}")
            } finally {
                sendButton.isEnabled = true
            }
        }


    }

    private fun renderRequests(requests: List<PharmacyRequest>) {
        // Supprime uniquement les anciennes cartes de demandes.
        val oldStart = root.tag as? Int
        if (oldStart != null && oldStart < root.childCount) {
            root.removeViews(oldStart, root.childCount - oldStart)
        }

        root.tag = root.childCount

        if (requests.isEmpty()) {
            addText("Vous n'avez envoyé aucune demande.", 14f, false, muted)
            return
        }

        requests.forEach { request ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16.dp(), 14.dp(), 16.dp(), 14.dp())
                background = rounded(Color.WHITE, 14)
                elevation = 2.dp().toFloat()
            }

            card.addView(TextView(this).apply {
                text = request.pharmacyName
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
                setTextColor(dark)
            })

            card.addView(TextView(this).apply {
                text = "Type : ${if (request.type == RequestType.RESERVATION) "Réservation" else "Ordonnance"}"
                textSize = 14f
                setTextColor(muted)
                setPadding(0, 6.dp(), 0, 0)
            })

            card.addView(TextView(this).apply {
                text = "Statut : ${request.status.name}"
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(green)
                setPadding(0, 6.dp(), 0, 0)
            })

            if (request.items.isNotEmpty()) {
                card.addView(TextView(this).apply {
                    text = request.items.joinToString("\n") {
                        "${it.medicineName} × ${it.quantity}"
                    }
                    textSize = 14f
                    setTextColor(dark)
                    setPadding(0, 6.dp(), 0, 0)
                })
            }

            if (request.note.isNotBlank()) {
                card.addView(TextView(this).apply {
                    text = "Note : ${request.note}"
                    textSize = 13f
                    setTextColor(muted)
                    setPadding(0, 6.dp(), 0, 0)
                })
            }

            root.addView(card, matchWrap().apply {
                topMargin = 10.dp()
            })
        }
    }

    private fun addText(
        value: String,
        size: Float,
        bold: Boolean,
        color: Int
    ) {
        root.addView(TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(null, Typeface.BOLD)
            setPadding(0, 8.dp(), 0, 8.dp())
        })
    }

    private fun matchWrap() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun rounded(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.dp().toFloat()
        }

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun Int.dp(): Int =
        (this * resources.displayMetrics.density).toInt()
}
