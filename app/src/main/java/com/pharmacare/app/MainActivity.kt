
package com.pharmacare.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.UserRole
import com.pharmacare.app.patient.PatientProfileActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val user = ServiceLocator.sessionManager.getCurrentUser()

        if (user == null) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        when (user.role) {
            UserRole.PATIENT -> {
                startActivity(
                    Intent(this, PatientProfileActivity::class.java)
                )
                finish()
            }

            UserRole.PHARMACIST -> {
                Toast.makeText(
                    this,
                    "Pharmacist area is coming next",
                    Toast.LENGTH_LONG
                ).show()
                finish()
            }
        }
    }
}
