
package com.pharmacare.app.patient

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.pharmacare.app.auth.LoginActivity
import com.pharmacare.app.common.ServiceLocator


class PatientDashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = ServiceLocator.sessionManager.getCurrentUser()

        if (user == null) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 40, 40, 40)
        }

        val welcome = TextView(this).apply {
            text = "Welcome, ${user.name}!"
            textSize = 26f
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Your health, organized in one place."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 32)
        }

        root.addView(welcome)
        root.addView(subtitle)

        addDashboardButton(root, "My Treatments") {
            startActivity(
                Intent(this, PatientTreatmentsActivity::class.java)
            )
        }

        addDashboardButton(root, "Medication Reminders") {
            Toast.makeText(this, "Reminders coming next", Toast.LENGTH_SHORT).show()
        }

        addDashboardButton(root, "My Reservations") {
            Toast.makeText(this, "Reservations coming next", Toast.LENGTH_SHORT).show()
        }

        addDashboardButton(root, "My Profile") {
            startActivity(
                Intent(this, PatientProfileActivity::class.java)
            )
        }

        addDashboardButton(root, "Logout") {
            ServiceLocator.sessionManager.logout()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
        }

        setContentView(root)
    }

    private fun addDashboardButton(
        parent: LinearLayout,
        label: String,
        action: () -> Unit
    ) {
        val button = Button(this).apply {
            text = label
            setOnClickListener { action() }
        }

        parent.addView(button)
    }
}
