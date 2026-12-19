package com.pharmacare.app.pharmacy

import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.Medicine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

class StockActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private lateinit var searchInput: EditText
    private lateinit var categoryInput: EditText

    private var allMedicines: List<Medicine> = emptyList()
    private var currentPharmacyName: String? = null

    private val green = "#176B45"
    private val lightGreen = "#E8F5EC"
    private val backgroundColor = "#F4F7F5"
    private val textColor = "#24332B"
    private val mutedColor = "#6D7B72"
    private val redColor = "#C62828"
    private val orangeColor = "#EF8C22"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(12))
            setBackgroundColor(Color.parseColor(backgroundColor))
        }

        val title = TextView(this).apply {
            text = "Gestion du stock"
            textSize = 27f
            setTextColor(Color.parseColor(green))
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }

        val subtitle = TextView(this).apply {
            text = "Gérez vos médicaments et leurs quantités."
            textSize = 14f
            setTextColor(Color.parseColor(mutedColor))
            setPadding(0, 0, 0, dp(18))
        }

        val addButton = Button(this).apply {
            text = "+ Ajouter un médicament"
            textSize = 15f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = roundedBackground(green, 14f)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener {
                showAddMedicineDialog()
            }
        }

        searchInput = EditText(this).apply {
            hint = "Rechercher par nom ou catégorie"
            maxLines = 1
            inputType = InputType.TYPE_CLASS_TEXT
            styleInput(this)
        }

        categoryInput = EditText(this).apply {
            hint = "Filtrer par catégorie"
            maxLines = 1
            inputType = InputType.TYPE_CLASS_TEXT
            styleInput(this)
        }

        container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        searchInput.addTextChangedListener(simpleTextWatcher {
            renderMedicines()
        })

        categoryInput.addTextChangedListener(simpleTextWatcher {
            renderMedicines()
        })

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(
                container,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        root.addView(title)
        root.addView(subtitle)

        root.addView(
            addButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(18)
            }
        )

        root.addView(
            searchInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(10)
            }
        )

        root.addView(
            categoryInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(16)
            }
        )

        root.addView(
            scrollView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
        observeMedicines()
    }

    private fun observeMedicines() {
        lifecycleScope.launch {
            val pharmacist = ServiceLocator.sessionManager.getCurrentUser()

            if (pharmacist == null) {
                currentPharmacyName = null
                allMedicines = emptyList()
                renderEmptyMessage("Session introuvable.")
                return@launch
            }

            val pharmacy = ServiceLocator.pharmacyRepository
                .getById(pharmacist.uid)

            if (pharmacy == null) {
                currentPharmacyName = null
                allMedicines = emptyList()
                renderEmptyMessage("Aucune pharmacie disponible.")
                return@launch
            }

            currentPharmacyName = pharmacy.name

            ServiceLocator.medicineRepository
                .observeByPharmacy(pharmacy.id)
                .collectLatest { medicines ->
                    allMedicines = medicines
                    renderMedicines()
                }
        }
    }
    private fun renderMedicines() {
        container.removeAllViews()

        currentPharmacyName?.let { pharmacyName ->
            val pharmacyLabel = TextView(this).apply {
                text = "Pharmacie : $pharmacyName"
                textSize = 17f
                setTextColor(Color.parseColor(textColor))
                setTypeface(null, Typeface.BOLD)
                setPadding(0, dp(4), 0, dp(14))
            }
            container.addView(pharmacyLabel)
        }

        val search = searchInput.text.toString().trim()
        val category = categoryInput.text.toString().trim()

        val filtered = allMedicines.filter { medicine ->
            val matchesSearch =
                medicine.name.contains(search, ignoreCase = true) ||
                        medicine.category.contains(search, ignoreCase = true)

            val matchesCategory =
                category.isBlank() ||
                        medicine.category.contains(category, ignoreCase = true)

            matchesSearch && matchesCategory && !medicine.deleted
        }

        if (filtered.isEmpty()) {
            val message = if (allMedicines.none { !it.deleted }) {
                "Aucun médicament pour cette pharmacie."
            } else {
                "Aucun médicament correspondant."
            }

            renderEmptyMessage(message, preserveHeader = true)
            return
        }

        val summary = TextView(this).apply {
            text = "${filtered.size} médicament(s)"
            textSize = 14f
            setTextColor(Color.parseColor(mutedColor))
            setPadding(0, 0, 0, dp(12))
        }
        container.addView(summary)

        filtered.forEach { medicine ->
            addMedicineRow(medicine)
        }
    }

    private fun renderEmptyMessage(
        message: String,
        preserveHeader: Boolean = false
    ) {
        if (!preserveHeader) {
            container.removeAllViews()
        }

        val emptyCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(28), dp(20), dp(28))
            background = roundedBackground("#FFFFFF", 16f, "#E0E9E3")
        }

        val icon = TextView(this).apply {
            text = "📦"
            textSize = 32f
            gravity = Gravity.CENTER
        }

        val messageView = TextView(this).apply {
            text = message
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(mutedColor))
            setPadding(0, dp(10), 0, 0)
        }

        emptyCard.addView(icon)
        emptyCard.addView(messageView)

        container.addView(
            emptyCard,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(14)
            }
        )
    }

    private fun addMedicineRow(medicine: Medicine) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = roundedBackground("#FFFFFF", 18f, "#E0E9E3")
            elevation = dp(2).toFloat()
        }

        val name = TextView(this).apply {
            text = medicine.name
            textSize = 19f
            setTextColor(Color.parseColor(green))
            setTypeface(null, Typeface.BOLD)
        }

        val category = TextView(this).apply {
            text = "Catégorie : ${medicine.category}"
            textSize = 13f
            setTextColor(Color.parseColor(mutedColor))
            setPadding(0, dp(5), 0, dp(8))
        }

        val price = TextView(this).apply {
            text = "Prix : ${String.format(Locale.getDefault(), "%.2f", medicine.price)} DT"
            textSize = 15f
            setTextColor(Color.parseColor(textColor))
        }

        val quantity = TextView(this).apply {
            text = "Stock : ${medicine.quantity} / ${medicine.stockCapacity}"
            textSize = 15f
            setTextColor(Color.parseColor(textColor))
            setTypeface(null, Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(6))
        }

        val progress = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = medicine.stockCapacity.coerceAtLeast(1)
            progress = medicine.quantity.coerceIn(0, max)

            val ratio = medicine.quantity.toFloat() /
                    medicine.stockCapacity.coerceAtLeast(1)

            val barColor = when {
                medicine.quantity <= medicine.lowStockThreshold ->
                    redColor
                ratio < 0.5f ->
                    orangeColor
                else ->
                    green
            }

            progressTintList = android.content.res.ColorStateList.valueOf(
                Color.parseColor(barColor)
            )
            progressBackgroundTintList =
                android.content.res.ColorStateList.valueOf(
                    Color.parseColor("#E5ECE7")
                )

            minimumHeight = dp(8)
        }

        val isLowStock =
            medicine.quantity <= medicine.lowStockThreshold

        val warning = TextView(this).apply {
            text = if (isLowStock) {
                "⚠ Stock faible"
            } else {
                "✓ Stock suffisant"
            }

            textSize = 13f
            setTypeface(null, Typeface.BOLD)
            setTextColor(
                Color.parseColor(
                    if (isLowStock) redColor else green
                )
            )
            setPadding(0, dp(8), 0, dp(12))
        }

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val minus = Button(this).apply {
            text = "−"
            textSize = 22f
            isAllCaps = false
            contentDescription = "Diminuer le stock de ${medicine.name}"
            setTextColor(Color.parseColor(green))
            background = roundedBackground(lightGreen, 12f)
            setOnClickListener {
                changeStock(medicine.id, -1)
            }
        }

        val plus = Button(this).apply {
            text = "+"
            textSize = 22f
            isAllCaps = false
            contentDescription = "Augmenter le stock de ${medicine.name}"
            setTextColor(Color.WHITE)
            background = roundedBackground(green, 12f)
            setOnClickListener {
                changeStock(medicine.id, 1)
            }
        }

        val buttonParams = LinearLayout.LayoutParams(
            dp(54),
            dp(48)
        ).apply {
            marginEnd = dp(10)
        }

        buttons.addView(minus, buttonParams)
        buttons.addView(
            plus,
            LinearLayout.LayoutParams(dp(54), dp(48))
        )

        card.addView(name)
        card.addView(category)
        card.addView(price)
        card.addView(quantity)

        card.addView(
            progress,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(10)
            )
        )

        card.addView(warning)
        card.addView(buttons)

        container.addView(
            card,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(14)
            }
        )
    }

    private fun changeStock(medicineId: String, delta: Int) {
        lifecycleScope.launch {
            when (
                val result = ServiceLocator.medicineRepository
                    .adjustQuantity(medicineId, delta)
            ) {
                is AppResult.Success -> {
                    Toast.makeText(
                        this@StockActivity,
                        "Stock mis à jour",
                        Toast.LENGTH_SHORT
                    ).show()
                }

                is AppResult.Failure -> {
                    Toast.makeText(
                        this@StockActivity,
                        result.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun showAddMedicineDialog() {
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(8), dp(24), dp(8))
        }

        fun field(
            hintText: String,
            type: Int = InputType.TYPE_CLASS_TEXT
        ): EditText {
            return EditText(this).apply {
                hint = hintText
                inputType = type
                maxLines = 1
                styleInput(this)

                form.addView(
                    this,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(10)
                    }
                )
            }
        }

        val nameInput = field("Nom du médicament")
        val categoryField = field("Catégorie")

        val priceInput = field(
            "Prix (DT)",
            InputType.TYPE_CLASS_NUMBER or
                    InputType.TYPE_NUMBER_FLAG_DECIMAL
        )

        val quantityInput = field(
            "Quantité initiale",
            InputType.TYPE_CLASS_NUMBER
        )

        val capacityInput = field(
            "Capacité maximale du stock",
            InputType.TYPE_CLASS_NUMBER
        )

        val dialog = AlertDialog.Builder(this)
            .setTitle("Ajouter un médicament")
            .setView(form)
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Enregistrer", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val name = nameInput.text.toString().trim()
                    val category = categoryField.text.toString().trim()
                    val price = priceInput.text.toString()
                        .trim()
                        .toDoubleOrNull()
                    val quantity = quantityInput.text.toString()
                        .trim()
                        .toIntOrNull()
                    val capacity = capacityInput.text.toString()
                        .trim()
                        .toIntOrNull()

                    if (
                        name.isBlank() ||
                        category.isBlank() ||
                        price == null ||
                        !price.isFinite() ||
                        price < 0 ||
                        quantity == null ||
                        quantity < 0 ||
                        capacity == null ||
                        capacity <= 0 ||
                        quantity > capacity
                    ) {
                        Toast.makeText(
                            this,
                            "Vérifie les champs et les limites du stock.",
                            Toast.LENGTH_LONG
                        ).show()
                        return@setOnClickListener
                    }

                    lifecycleScope.launch {
                        val pharmacist = ServiceLocator.sessionManager.getCurrentUser()

                        if (pharmacist == null) {
                            Toast.makeText(
                                this@StockActivity,
                                "Session introuvable.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@launch
                        }

                        val pharmacy = ServiceLocator.pharmacyRepository
                            .getById(pharmacist.uid)

                        if (pharmacy == null) {
                            Toast.makeText(
                                this@StockActivity,
                                "Aucune pharmacie disponible.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@launch
                        }

                        val medicine = Medicine(
                            id = UUID.randomUUID().toString(),
                            pharmacyId = pharmacy.id,
                            name = name,
                            category = category,
                            price = price,
                            quantity = quantity,
                            stockCapacity = capacity,
                            lowStockThreshold = 5,
                            available = quantity > 0
                        )

                        when (
                            val result = ServiceLocator.medicineRepository
                                .save(medicine)
                        ) {
                            is AppResult.Success -> {
                                Toast.makeText(
                                    this@StockActivity,
                                    "Médicament ajouté.",
                                    Toast.LENGTH_SHORT
                                ).show()
                                dialog.dismiss()
                            }

                            is AppResult.Failure -> {
                                Toast.makeText(
                                    this@StockActivity,
                                    result.message,
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                }
        }

        dialog.show()
    }

    private fun styleInput(input: EditText) {
        input.setPadding(dp(14), dp(12), dp(14), dp(12))
        input.textSize = 14f
        input.setTextColor(Color.parseColor(textColor))
        input.setHintTextColor(Color.parseColor("#829087"))
        input.background = roundedBackground(
            "#FFFFFF",
            12f,
            "#DCE7DF"
        )
    }

    private fun roundedBackground(
        color: String,
        radius: Float = 16f,
        strokeColor: String? = null
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(color))
            cornerRadius = dp(radius.toInt()).toFloat()

            if (strokeColor != null) {
                setStroke(
                    dp(1),
                    Color.parseColor(strokeColor)
                )
            }
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun simpleTextWatcher(
        onChange: () -> Unit
    ): TextWatcher {
        return object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) = Unit

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                onChange()
            }

            override fun afterTextChanged(
                s: Editable?
            ) = Unit
        }
    }
}