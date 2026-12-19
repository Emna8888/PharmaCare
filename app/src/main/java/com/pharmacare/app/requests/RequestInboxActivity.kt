package com.pharmacare.app.requests

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.PharmacyRequest
import com.pharmacare.app.common.model.RequestStatus
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.graphics.BitmapFactory
import android.widget.ImageView
import com.pharmacare.app.common.model.RequestType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
class RequestInboxActivity : AppCompatActivity() {

    private lateinit var requestContainer: LinearLayout
    private lateinit var emptyMessage: TextView
    private val countdownJobs = mutableMapOf<String, Job>()
    private var selectedFilter = "Toutes"
    private lateinit var filterContainer: LinearLayout
    private var latestRequests: List<PharmacyRequest> = emptyList()

    private val green = "#176B45"
    private val backgroundColor = "#F4F7F5"
    private val textColor = "#24332B"
    private val mutedColor = "#6D7B72"
    private val borderColor = "#E0E9E3"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        observeRequests()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun roundedBackground(
        color: String,
        radius: Int = 16,
        strokeColor: String? = null
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = dp(radius).toFloat()

            if (strokeColor != null) {
                setStroke(dp(1), Color.parseColor(strokeColor))
            }
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(12))
            setBackgroundColor(Color.parseColor(backgroundColor))
        }

        val title = TextView(this).apply {
            text = "Demandes des patients"
            textSize = 26f
            setTextColor(Color.parseColor(green))
            setTypeface(null, Typeface.BOLD)
        }

        val subtitle = TextView(this).apply {
            text = "Consultez et gérez les demandes reçues."
            textSize = 14f
            setTextColor(Color.parseColor(mutedColor))
            setPadding(0, dp(5), 0, dp(18))
        }

        emptyMessage = TextView(this).apply {
            text = "Chargement des demandes..."
            textSize = 14f
            setTextColor(Color.parseColor(mutedColor))
            setPadding(0, dp(4), 0, dp(12))
        }

        requestContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(
                requestContainer,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(createFilterBar())
        root.addView(emptyMessage)

        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
    }
    private fun createFilterBar(): LinearLayout {
        filterContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(12))
        }

        val filters = listOf(
            "Toutes",
            "Nouvelles",
            "En préparation",
            "Prêtes",
            "Terminées"
        )

        filters.forEach { filter ->
            val button = Button(this).apply {
                text = filter
                textSize = 11f
                isAllCaps = false
                setPadding(dp(6), dp(4), dp(6), dp(4))

                setTextColor(
                    Color.parseColor(
                        if (selectedFilter == filter) "#FFFFFF" else green
                    )
                )

                background = roundedBackground(
                    if (selectedFilter == filter) green else "#E8F5EC",
                    10
                )

                setOnClickListener {
                    selectedFilter = filter
                    refreshFilterButtons()
                    observeRequestsRefresh()
                }
            }

            filterContainer.addView(
                button,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    marginEnd = dp(3)
                }
            )
        }

        return filterContainer
    }
    private fun refreshFilterButtons() {
        for (i in 0 until filterContainer.childCount) {
            val button = filterContainer.getChildAt(i) as Button
            val isSelected = button.text.toString() == selectedFilter

            button.setTextColor(
                Color.parseColor(if (isSelected) "#FFFFFF" else green)
            )

            button.background = roundedBackground(
                if (isSelected) green else "#E8F5EC",
                10
            )
        }
    }

    private fun observeRequestsRefresh() {
        countdownJobs.values.forEach { it.cancel() }
        countdownJobs.clear()
        requestContainer.removeAllViews()

        val filteredRequests = when (selectedFilter) {
            "Nouvelles" -> latestRequests.filter {
                it.status == RequestStatus.SENT
            }

            "En préparation" -> latestRequests.filter {
                it.status == RequestStatus.PREPARING
            }

            "Prêtes" -> latestRequests.filter {
                it.status == RequestStatus.READY
            }

            "Terminées" -> latestRequests.filter {
                it.status in setOf(
                    RequestStatus.PICKED_UP,
                    RequestStatus.EXPIRED,
                    RequestStatus.CANCELLED
                )
            }

            else -> latestRequests
        }

        if (filteredRequests.isEmpty()) {
            emptyMessage.text = "Aucune demande dans cette catégorie."
            return
        }

        emptyMessage.text = "${filteredRequests.size} demande(s) affichée(s)"

        filteredRequests.forEach { request ->
            addRequestCard(request)
        }
    }

    private fun observeRequests() {
        lifecycleScope.launch {
            try {
                val pharmacist = ServiceLocator.sessionManager.getCurrentUser()

                if (pharmacist == null) {
                    emptyMessage.text = "Session introuvable."
                    return@launch
                }

                val pharmacy = ServiceLocator.pharmacyRepository
                    .getById(pharmacist.uid)

                if (pharmacy == null) {
                    requestContainer.removeAllViews()
                    emptyMessage.text = "Aucune pharmacie disponible."
                    return@launch
                }

                ServiceLocator.requestRepository
                    .observeForPharmacy(pharmacy.id)
                    .collectLatest { requests ->

                        countdownJobs.values.forEach { it.cancel() }
                        countdownJobs.clear()
                        requestContainer.removeAllViews()

                        latestRequests = requests
                            .filterNot { it.deleted }
                            .sortedByDescending { it.createdAt }

                        observeRequestsRefresh()
                    }
            } catch (e: Exception) {
                emptyMessage.text = "Impossible de charger les demandes."

                Toast.makeText(
                    this@RequestInboxActivity,
                    "Erreur : ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun addRequestCard(request: PharmacyRequest) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = roundedBackground("#FFFFFF", 18, borderColor)
            elevation = dp(2).toFloat()
        }

        val patientName = TextView(this).apply {
            text = request.patientName.ifBlank { "Patient sans nom" }
            textSize = 19f
            setTextColor(Color.parseColor(green))
            setTypeface(null, Typeface.BOLD)
        }
        card.addView(patientName)

        addInfo(card, "Téléphone", request.patientPhone)
        addInfo(card, "Type de demande", request.type.toString())

        val statusLabel = TextView(this).apply {
            text = "  ${statusLabel(request.status)}  "
            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor(statusTextColor(request.status)))
            background = roundedBackground(
                statusBackgroundColor(request.status),
                10
            )
            setPadding(dp(8), dp(7), dp(8), dp(7))
        }

        card.addView(
            statusLabel,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(10)
                bottomMargin = dp(12)
            }
        )
        addReservationCountdown(card, request)

        if (request.items.isNotEmpty()) {
            val itemsTitle = TextView(this).apply {
                text = "Médicaments demandés"
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor(textColor))
            }
            card.addView(itemsTitle)

            request.items.forEach { item ->
                val itemText = TextView(this).apply {
                    text = "• ${item.medicineName} — Quantité : ${item.quantity}"
                    textSize = 14f
                    setTextColor(Color.parseColor(mutedColor))
                    setPadding(dp(4), dp(6), 0, dp(4))
                }
                card.addView(itemText)
            }
        }



        if (request.prescriptionPhotoUrl.isNotBlank()) {
            val prescriptionButton = Button(this).apply {
                text = "Afficher l'ordonnance"
                setOnClickListener {
                    try {
                        val file = PrescriptionPhotoStorage.openStoredFile(
                            this@RequestInboxActivity,
                            request.prescriptionPhotoUrl
                        )

                        if (file == null) {
                            Toast.makeText(
                                this@RequestInboxActivity,
                                "Photo introuvable sur cet appareil.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@setOnClickListener
                        }

                        val bitmap = file.inputStream().use { input ->
                            BitmapFactory.decodeStream(input)
                        }

                        if (bitmap == null) {
                            Toast.makeText(
                                this@RequestInboxActivity,
                                "Impossible de lire cette image.",
                                Toast.LENGTH_LONG
                            ).show()
                            return@setOnClickListener
                        }

                        val imageView = ImageView(this@RequestInboxActivity).apply {
                            setImageBitmap(bitmap)
                            adjustViewBounds = true
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            setPadding(
                                dp(8), dp(8), dp(8), dp(8)
                            )
                        }

                        val scrollView = ScrollView(this@RequestInboxActivity).apply {
                            addView(
                                imageView,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.WRAP_CONTENT
                                )
                            )
                        }

                        AlertDialog.Builder(this@RequestInboxActivity)
                            .setTitle("Photo de l'ordonnance")
                            .setView(scrollView)
                            .setPositiveButton("Fermer", null)
                            .show()

                    } catch (e: Exception) {
                        Toast.makeText(
                            this@RequestInboxActivity,
                            "Erreur d'ouverture : ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }

            card.addView(
                prescriptionButton,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    topMargin = dp(8)
                }
            )
        }


        if (request.note.isNotBlank()) {
            val note = TextView(this).apply {
                text = "Note : ${request.note}"
                textSize = 14f
                setTextColor(Color.parseColor(textColor))
                setPadding(0, dp(10), 0, dp(4))
            }
            card.addView(note)
        }

        val dateText = if (request.createdAt > 0L) {
            SimpleDateFormat(
                "dd/MM/yyyy à HH:mm",
                Locale.getDefault()
            ).format(Date(request.createdAt))
        } else {
            "Date inconnue"
        }

        val date = TextView(this).apply {
            text = "Reçue le $dateText"
            textSize = 12f
            setTextColor(Color.parseColor(mutedColor))
            setPadding(0, dp(12), 0, dp(14))
        }
        card.addView(date)

        when (request.status) {
            RequestStatus.SENT -> {
                addStatusButton(
                    card,
                    request,
                    "Commencer la préparation",
                    RequestStatus.PREPARING,
                    primary = true
                )
                addStatusButton(
                    card,
                    request,
                    "Annuler la demande",
                    RequestStatus.CANCELLED,
                    primary = false
                )
            }

            RequestStatus.PREPARING -> {
                addStatusButton(
                    card,
                    request,
                    "Marquer comme prête",
                    RequestStatus.READY,
                    primary = true
                )
                addStatusButton(
                    card,
                    request,
                    "Annuler la demande",
                    RequestStatus.CANCELLED,
                    primary = false
                )
            }

            RequestStatus.READY -> {
                addStatusButton(
                    card,
                    request,
                    "Marquer comme récupérée",
                    RequestStatus.PICKED_UP,
                    primary = true
                )
            }

            RequestStatus.PICKED_UP,
            RequestStatus.EXPIRED,
            RequestStatus.CANCELLED -> {
                val completed = TextView(this).apply {
                    text = "Cette demande est terminée."
                    textSize = 13f
                    setTextColor(Color.parseColor(mutedColor))
                    setPadding(0, dp(8), 0, 0)
                }
                card.addView(completed)
            }
        }

        requestContainer.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(16)
            }
        )
    }
    private fun addReservationCountdown(
        card: LinearLayout,
        request: PharmacyRequest
    ) {
        if (request.type != RequestType.RESERVATION ||
            request.holdUntil <= 0L
        ) return

        if (request.status !in setOf(
                RequestStatus.SENT,
                RequestStatus.PREPARING,
                RequestStatus.READY
            )
        ) return

        val countdownText = TextView(this).apply {
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#9A5700"))
            setPadding(0, dp(4), 0, dp(12))
        }

        card.addView(countdownText)

        countdownJobs.remove(request.id)?.cancel()

        countdownJobs[request.id] = lifecycleScope.launch {
            while (true) {
                val remaining = ReservationRules.remainingMillis(request)

                if (remaining <= 0L) {
                    countdownText.text = "Délai de réservation écoulé"
                    countdownText.setTextColor(
                        Color.parseColor("#B3261E")
                    )
                    break
                }

                val totalMinutes = remaining / 60_000L
                val days = totalMinutes / (24 * 60)
                val hours = (totalMinutes % (24 * 60)) / 60
                val minutes = totalMinutes % 60

                countdownText.text = when {
                    days > 0 -> "⏳ Temps restant : ${days}j ${hours}h"
                    hours > 0 -> "⏳ Temps restant : ${hours}h ${minutes}min"
                    else -> "⏳ Temps restant : ${minutes}min"
                }

                delay(60_000L)
            }

            countdownJobs.remove(request.id)
        }
    }

    private fun addInfo(
        card: LinearLayout,
        label: String,
        value: String
    ) {
        val text = TextView(this).apply {
            text = "$label : ${value.ifBlank { "Non renseigné" }}"
            textSize = 14f
            setTextColor(Color.parseColor(mutedColor))
            setPadding(0, dp(5), 0, 0)
        }
        card.addView(text)
    }

    private fun statusLabel(status: RequestStatus): String {
        return when (status) {
            RequestStatus.SENT -> "Nouvelle"
            RequestStatus.PREPARING -> "En préparation"
            RequestStatus.READY -> "Prête"
            RequestStatus.PICKED_UP -> "Récupérée"
            RequestStatus.EXPIRED -> "Expirée"
            RequestStatus.CANCELLED -> "Annulée"
        }
    }

    private fun statusBackgroundColor(status: RequestStatus): String {
        return when (status) {
            RequestStatus.SENT -> "#E8F0FE"
            RequestStatus.PREPARING -> "#FFF3E0"
            RequestStatus.READY -> "#E8F5EC"
            RequestStatus.PICKED_UP -> "#E0F2F1"
            RequestStatus.EXPIRED -> "#EEEEEE"
            RequestStatus.CANCELLED -> "#FCE8E6"
        }
    }

    private fun statusTextColor(status: RequestStatus): String {
        return when (status) {
            RequestStatus.SENT -> "#2457A7"
            RequestStatus.PREPARING -> "#9A5700"
            RequestStatus.READY -> "#176B45"
            RequestStatus.PICKED_UP -> "#00695C"
            RequestStatus.EXPIRED -> "#616161"
            RequestStatus.CANCELLED -> "#B3261E"
        }
    }

    private fun addStatusButton(
        card: LinearLayout,
        request: PharmacyRequest,
        buttonLabel: String,
        newStatus: RequestStatus,
        primary: Boolean
    ) {
        val button = Button(this).apply {
            text = buttonLabel
            textSize = 13f
            isAllCaps = false

            setTextColor(
                Color.parseColor(if (primary) "#FFFFFF" else green)
            )

            background = roundedBackground(
                if (primary) green else "#E8F5EC",
                12
            )

            setPadding(dp(8), dp(4), dp(8), dp(4))

            setOnClickListener {
                if (newStatus == RequestStatus.CANCELLED) {
                    AlertDialog.Builder(this@RequestInboxActivity)
                        .setTitle("Annuler la demande ?")
                        .setMessage(
                            "Voulez-vous vraiment annuler la demande de " +
                                    "${request.patientName} ?"
                        )
                        .setNegativeButton("Retour", null)
                        .setPositiveButton("Confirmer") { _, _ ->
                            updateRequestStatus(request, newStatus)
                        }
                        .show()
                } else {
                    updateRequestStatus(request, newStatus)
                }
            }
        }

        card.addView(
            button,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
        )
    }

    private fun updateRequestStatus(
        request: PharmacyRequest,
        newStatus: RequestStatus
    ) {
        lifecycleScope.launch {
            try {
                when (
                    val result = ServiceLocator.requestRepository.updateStatus(
                        request.id,
                        newStatus
                    )
                ) {
                    is AppResult.Success -> {
                        Toast.makeText(
                            this@RequestInboxActivity,
                            "Statut mis à jour : ${statusLabel(newStatus)}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    is AppResult.Failure -> {
                        Toast.makeText(
                            this@RequestInboxActivity,
                            "Impossible de modifier le statut : ${result.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@RequestInboxActivity,
                    "Erreur : ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}