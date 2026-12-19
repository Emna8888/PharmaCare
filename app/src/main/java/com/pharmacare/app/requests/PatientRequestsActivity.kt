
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
import android.view.Gravity

class PatientRequestsActivity : AppCompatActivity() {

    private val green = Color.rgb(23, 107, 69)
    private val backgroundColor = Color.rgb(244, 247, 245)
    private val dark = Color.rgb(36, 51, 43)
    private val muted = Color.rgb(109, 123, 114)

    private lateinit var root: LinearLayout
    private lateinit var pharmacySpinner: Spinner
    private lateinit var typeSpinner: Spinner
    private lateinit var medicineSpinner: Spinner
    private lateinit var quantityInput: EditText
    private lateinit var medicineLabel: TextView
    private lateinit var quantityLabel: TextView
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
            setBackgroundColor(backgroundColor)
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

        val formCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18.dp(), 18.dp(), 18.dp(), 18.dp())
            background = rounded(Color.WHITE, 18)
            elevation = 2.dp().toFloat()
        }

        fun addFormLabel(value: String): TextView {
            val label = TextView(this).apply {
                text = value
                textSize = 14f
                setTypeface(null, Typeface.BOLD)
                setTextColor(dark)
                setPadding(0, 12.dp(), 0, 8.dp())
            }

            formCard.addView(label)
            return label
        }

        fun addFormField(field: View) {
            formCard.addView(
                field,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        addFormLabel("Pharmacie")
        pharmacySpinner = Spinner(this)
        addFormField(pharmacySpinner)

        addFormLabel("Type de demande")
        typeSpinner = Spinner(this)
        typeSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Réservation de médicaments", "Envoyer une ordonnance")
        )
        addFormField(typeSpinner)

        medicineLabel = addFormLabel("Médicament")
        medicineSpinner = Spinner(this)
        addFormField(medicineSpinner)

        quantityLabel = addFormLabel("Quantité")
        quantityInput = EditText(this).apply {
            hint = "Ex. : 2"
            textSize = 14f
            setTextColor(dark)
            setHintTextColor(muted)
            setPadding(14.dp(), 12.dp(), 14.dp(), 12.dp())
            background = rounded(Color.WHITE, 12)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        addFormField(quantityInput)

        addFormLabel("Note (facultatif)")
        noteInput = EditText(this).apply {
            hint = "Informations complémentaires"
            textSize = 14f
            setTextColor(dark)
            setHintTextColor(muted)
            minLines = 2
            gravity = android.view.Gravity.TOP
            setPadding(14.dp(), 12.dp(), 14.dp(), 12.dp())
            background = rounded(Color.WHITE, 12)
        }
        addFormField(noteInput)

        photoButton = Button(this).apply {
            text = "Choisir une photo d'ordonnance"
            textSize = 13f
            isAllCaps = false
            setTextColor(green)
            background = rounded(Color.rgb(232, 245, 236), 12)
            setOnClickListener { photoPicker.launch("image/*") }
        }
        addFormField(photoButton)

        sendButton = Button(this).apply {
            text = "Envoyer la demande"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = rounded(green, 12)
            setOnClickListener { submitRequest() }
        }

        formCard.addView(
            sendButton,
            matchWrap().apply {
                topMargin = 18.dp()
            }
        )

        root.addView(
            formCard,
            matchWrap().apply {
                topMargin = 16.dp()
                bottomMargin = 24.dp()
            }
        )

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

        medicineLabel.visibility = if (reservation) View.VISIBLE else View.GONE
        medicineSpinner.visibility = if (reservation) View.VISIBLE else View.GONE

        quantityLabel.visibility = if (reservation) View.VISIBLE else View.GONE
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
            val emptyCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(20.dp(), 24.dp(), 20.dp(), 24.dp())
                background = rounded(Color.WHITE, 16)
            }

            emptyCard.addView(TextView(this).apply {
                text = "Aucune demande pour le moment"
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(dark)
                gravity = Gravity.CENTER
            })

            emptyCard.addView(TextView(this).apply {
                text = "Vos réservations et ordonnances apparaîtront ici."
                textSize = 13f
                setTextColor(muted)
                gravity = Gravity.CENTER
                setPadding(0, 6.dp(), 0, 0)
            })

            root.addView(emptyCard, matchWrap().apply {
                topMargin = 12.dp()
            })
            return
        }

        requests.forEach { request ->
            val statusInfo = when (request.status) {
                RequestStatus.SENT ->
                    Triple("Nouvelle", Color.rgb(232, 240, 254), Color.rgb(36, 87, 167))
                RequestStatus.PREPARING ->
                    Triple("En préparation", Color.rgb(255, 243, 224), Color.rgb(154, 87, 0))
                RequestStatus.READY ->
                    Triple("Prête", Color.rgb(232, 245, 236), green)
                RequestStatus.PICKED_UP ->
                    Triple("Récupérée", Color.rgb(224, 242, 241), Color.rgb(0, 105, 92))
                RequestStatus.EXPIRED ->
                    Triple("Expirée", Color.rgb(238, 238, 238), Color.rgb(97, 97, 97))
                RequestStatus.CANCELLED ->
                    Triple("Annulée", Color.rgb(252, 232, 230), Color.rgb(179, 38, 30))
            }

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(18.dp(), 16.dp(), 18.dp(), 16.dp())
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 18.dp().toFloat()
                    setStroke(1.dp(), Color.rgb(224, 233, 227))
                }
                elevation = 2.dp().toFloat()
            }

            card.addView(TextView(this).apply {
                text = request.pharmacyName
                textSize = 17f
                setTypeface(null, Typeface.BOLD)
                setTextColor(dark)
            })

            val statusBadge = TextView(this).apply {
                text = statusInfo.first
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(statusInfo.third)
                setPadding(12.dp(), 7.dp(), 12.dp(), 7.dp())
                background = rounded(statusInfo.second, 20)
            }

            card.addView(statusBadge, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 10.dp()
            })

            card.addView(TextView(this).apply {
                text = "Type : ${if (request.type == RequestType.RESERVATION) "Réservation" else "Ordonnance"}"
                textSize = 14f
                setTextColor(muted)
                setPadding(0, 12.dp(), 0, 0)
            })

            if (request.items.isNotEmpty()) {
                card.addView(TextView(this).apply {
                    text = request.items.joinToString("\n") {
                        "${it.medicineName} × ${it.quantity}"
                    }
                    textSize = 14f
                    setTextColor(dark)
                    setPadding(0, 10.dp(), 0, 0)
                })
            }

            if (request.note.isNotBlank()) {
                card.addView(TextView(this).apply {
                    text = "Note : ${request.note}"
                    textSize = 13f
                    setTextColor(muted)
                    setPadding(0, 10.dp(), 0, 0)
                })
            }

            root.addView(card, matchWrap().apply {
                topMargin = 12.dp()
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
