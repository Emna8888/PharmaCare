
package com.pharmacare.app

import com.pharmacare.app.requests.PatientRequestsActivity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.pharmacare.app.common.model.DoseStatus
import com.pharmacare.app.common.model.TreatmentStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.pharmacare.app.auth.LoginActivity
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.UserRole
import com.pharmacare.app.patient.PatientProfileActivity
import com.pharmacare.app.pharmacy.PharmacyProfileActivity
import com.pharmacare.app.patient.PatientTreatmentsActivity
import com.pharmacare.app.pharmacy.StockActivity
import com.pharmacare.app.requests.RequestInboxActivity

class MainActivity : AppCompatActivity() {

    private val green = Color.rgb(23, 107, 69)          // #176B45
    private val darkGreen = Color.rgb(23, 107, 69)      // #176B45
    private val backgroundColor = Color.rgb(244, 247, 245) // #F4F7F5
    private val textColor = Color.rgb(36, 51, 43)       // #24332B
    private val mutedColor = Color.rgb(109, 123, 114)   // #6D7B72
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = ServiceLocator.sessionManager.getCurrentUser()

        if (user == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(backgroundColor)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            addView(
                root,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }

        // En-tete vert
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp(), 38.dp(), 24.dp(), 32.dp())
            background = roundedBackground(darkGreen, 0)
        }

        header.addView(TextView(this).apply {
            text = "✚  PharmaCare"
            textSize = 29f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })

        header.addView(TextView(this).apply {
            text = "Votre santé, notre priorité"
            textSize = 14f
            setTextColor(Color.rgb(220, 242, 230))
            setPadding(0, 8.dp(), 0, 24.dp())
        })

        header.addView(TextView(this).apply {
            text = "Bonjour, ${user.name} 👋"
            textSize = 23f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
        })

        header.addView(TextView(this).apply {
            text = if (user.role == UserRole.PHARMACIST) {
                "Espace pharmacien"
            } else {
                "Espace patient"
            }
            textSize = 14f
            setTextColor(Color.rgb(220, 242, 230))
            setPadding(0, 6.dp(), 0, 0)
        })

        root.addView(
            header,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp(), 24.dp(), 20.dp(), 28.dp())
        }

        content.addView(TextView(this).apply {
            text = "Votre espace"
            textSize = 21f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textColor)
        })

        content.addView(TextView(this).apply {
            text = "Accédez rapidement à vos fonctionnalités."
            textSize = 14f
            setTextColor(mutedColor)
            setPadding(0, 6.dp(), 0, 20.dp())
        })

        fun addMenuCard(
            icon: String,
            title: String,
            description: String,
            action: () -> Unit
        ) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(16.dp(), 18.dp(), 16.dp(), 18.dp())
                background = roundedBackground(Color.WHITE, 18)
                elevation = 3.dp().toFloat()
                isClickable = true
                isFocusable = true
                setOnClickListener { action() }
            }

            val iconView = TextView(this).apply {
                text = icon
                textSize = 27f
                gravity = Gravity.CENTER
                background = roundedBackground(
                    Color.rgb(231, 245, 237), 14
                )
            }

            card.addView(
                iconView,
                LinearLayout.LayoutParams(56.dp(), 56.dp())
            )

            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(14.dp(), 0, 0, 0)
            }

            texts.addView(TextView(this).apply {
                text = title
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(textColor)
            })

            texts.addView(TextView(this).apply {
                text = description
                textSize = 12f
                setTextColor(mutedColor)
                setPadding(0, 5.dp(), 0, 0)
            })

            card.addView(
                texts,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            )

            card.addView(TextView(this).apply {
                text = "›"
                textSize = 30f
                setTextColor(green)
                gravity = Gravity.CENTER
            })

            content.addView(
                card,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 14.dp()
                }
            )
        }

        if (user.role == UserRole.PHARMACIST) {
            addMenuCard(
                "🏥",
                "Profil de la pharmacie",
                "Informations et horaires"
            ) {
                startActivity(
                    Intent(this, PharmacyProfileActivity::class.java)
                )
            }

            addMenuCard(
                "💊",
                "Gestion du stock",
                "Médicaments et quantités disponibles"
            ) {
                startActivity(
                    Intent(this, StockActivity::class.java)
                )
            }

            addMenuCard(
                "📋",
                "Demandes des patients",
                "Consulter et gérer les demandes"
            ) {
                startActivity(
                    Intent(this, RequestInboxActivity::class.java)
                )
            }
        } else {
            content.addView(TextView(this).apply {
                text = "Bienvenue dans votre espace patient."
                textSize = 16f
                setTextColor(textColor)
                setPadding(0, 16.dp(), 0, 16.dp())
            })
            addPatientHealthOverview(content, user.uid)

            addMenuCard(
                "👤",
                "Mon profil",
                "Consulter et modifier mes informations"
            ) {
                startActivity(
                    Intent(this, PatientProfileActivity::class.java)
                )
            }

            addMenuCard(
                "💊",
                "Mes traitements",
                "Consulter et gérer mes traitements"
            ) {
                startActivity(
                    Intent(this, PatientTreatmentsActivity::class.java)
                )
            }

            addMenuCard(
                "📋",
                "Pharmacies et demandes",
                "Réserver des médicaments, envoyer une ordonnance et suivre les demandes"
            ) {
                startActivity(
                    Intent(this, PatientRequestsActivity::class.java)
                )
            }
        }



        val logout = TextView(this).apply {
            text = "↪   Se déconnecter"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.rgb(180, 55, 55))
            gravity = Gravity.CENTER
            setPadding(16.dp(), 16.dp(), 16.dp(), 16.dp())
            background = roundedBackground(Color.WHITE, 14)
            isClickable = true
            isFocusable = true

            setOnClickListener {
                ServiceLocator.sessionManager.logout()
                val intent = Intent(this@MainActivity, LoginActivity::class.java)
                intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                )
                startActivity(intent)
                finish()
            }
        }

        content.addView(
            logout,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 8.dp()
            }
        )

        root.addView(
            content,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        setContentView(scroll)
    }
    private fun addPatientHealthOverview(
        container: LinearLayout,
        patientId: String
    ) {
        val repository = ServiceLocator.treatmentRepository

        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 12.dp(), 0, 20.dp())
        }

        section.addView(TextView(this).apply {
            text = "Mon suivi santé"
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(textColor)
        })

        section.addView(TextView(this).apply {
            text = "Un aperçu de vos traitements et de vos prises"
            textSize = 13f
            setTextColor(mutedColor)
            setPadding(0, 5.dp(), 0, 16.dp())
        })

        val cardsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        fun createIndicatorCard(
            title: String,
            icon: String
        ): Pair<LinearLayout, TextView> {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16.dp(), 16.dp(), 16.dp(), 16.dp())
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = 18.dp().toFloat()
                    setStroke(1.dp(), Color.rgb(224, 233, 227))
                }
                elevation = 2.dp().toFloat()
            }

            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val iconView = TextView(this).apply {
                text = icon
                textSize = 18f
                gravity = Gravity.CENTER
                background = roundedBackground(
                    Color.rgb(232, 245, 236),
                    10
                )
            }

            header.addView(
                iconView,
                LinearLayout.LayoutParams(36.dp(), 36.dp())
            )

            header.addView(TextView(this).apply {
                text = title
                textSize = 12f
                setTypeface(null, Typeface.BOLD)
                setTextColor(mutedColor)
                setPadding(8.dp(), 0, 0, 0)
            })

            card.addView(header)

            val value = TextView(this).apply {
                text = "Chargement..."
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(darkGreen)
                setPadding(0, 14.dp(), 0, 0)
            }

            card.addView(value)

            return Pair(card, value)
        }

        val nextDose = createIndicatorCard("Prochaine dose", "⏰")
        val progress = createIndicatorCard("Progression", "📊")
        val today = createIndicatorCard("Doses prises aujourd'hui", "💊")
        val remaining = createIndicatorCard("Médicaments restants", "📦")

        fun addCardRow(
            first: LinearLayout,
            second: LinearLayout
        ) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            row.addView(
                first,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    1f
                ).apply {
                    marginEnd = 6.dp()
                }
            )

            row.addView(
                second,
                LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    1f
                ).apply {
                    marginStart = 6.dp()
                }
            )

            cardsContainer.addView(
                row,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = 12.dp()
                }
            )
        }

        addCardRow(nextDose.first, progress.first)
        addCardRow(today.first, remaining.first)

        section.addView(cardsContainer)

        container.addView(
            section,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        lifecycleScope.launch {
            combine(
                repository.observeTreatments(patientId),
                repository.observeDosesForPatient(patientId),
                flow {
                    while (true) {
                        emit(System.currentTimeMillis())
                        delay(60_000)
                    }
                }
            ) { treatments, doses, now ->
                Triple(treatments, doses, now)
            }.collect { (treatments, doses, now) ->

                val activeTreatments = treatments.filter {
                    it.status == TreatmentStatus.ACTIVE && !it.deleted
                }

                val activeIds = activeTreatments.map { it.id }.toSet()

                val activeDoses = doses.filter {
                    it.treatmentId in activeIds && !it.deleted
                }

                val takenDoses = activeDoses.filter {
                    it.status == DoseStatus.TAKEN
                }

                val pendingDose = activeDoses
                    .filter {
                        it.status == DoseStatus.PENDING &&
                                it.scheduledAt > 0L
                    }
                    .minByOrNull { it.scheduledAt }

                // 1. Prochaine dose
                nextDose.second.text = if (pendingDose == null) {
                    "Aucune dose prévue"
                } else {
                    val dateFormat = SimpleDateFormat(
                        "dd/MM à HH:mm",
                        Locale.FRENCH
                    )

                    val difference = pendingDose.scheduledAt - now

                    val countdown = if (difference <= 0L) {
                        "À prendre maintenant"
                    } else {
                        val totalMinutes = difference / 60_000
                        val hours = totalMinutes / 60
                        val minutes = totalMinutes % 60

                        when {
                            hours > 0 -> "Dans ${hours}h ${minutes}min"
                            else -> "Dans ${minutes}min"
                        }
                    }

                    "${dateFormat.format(Date(pendingDose.scheduledAt))}\n$countdown"
                }

                // 2. Progression des doses
                val totalDoses = activeDoses.size
                val takenCount = takenDoses.size

                progress.second.text = if (totalDoses == 0) {
                    "Aucune dose"
                } else {
                    "$takenCount / $totalDoses doses"
                }

                // 3. Doses prises aujourd'hui
                val calendar = Calendar.getInstance()
                calendar.timeInMillis = now
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)

                val startOfDay = calendar.timeInMillis
                val endOfDay = startOfDay + 24L * 60 * 60 * 1000

                val todayCount = takenDoses.count {
                    it.takenAt >= startOfDay && it.takenAt < endOfDay
                }

                today.second.text = "$todayCount dose(s)"

                // 4. Quantité restante
                val pillsRemaining = activeTreatments.sumOf {
                    it.pillsLeft.coerceAtLeast(0)
                }

                remaining.second.text = "$pillsRemaining comprimé(s)"
            }
        }
    }

    private fun roundedBackground(
        color: Int,
        radiusDp: Int
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp.dp().toFloat()
        }
    }

    private fun Int.dp(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
}
