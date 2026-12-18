package com.pharmacare.app.navigation

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.pharmacare.app.MainActivity
import com.pharmacare.app.auth.LoginActivity
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.UserRole
import com.pharmacare.app.pharmacy.PharmacyProfileActivity
import com.pharmacare.app.pharmacy.StockActivity
import com.pharmacare.app.requests.PatientRequestsActivity
import com.pharmacare.app.requests.RequestInboxActivity

/** Centralise la navigation Amina sans créer de nouvelle logique d'authentification. */
object RoleNavigator {
    fun openHome(context: Context) {
        val user = ServiceLocator.sessionManager.getCurrentUser()
        if (user == null) {
            navigate(context, LoginActivity::class.java, clearTask = context is Activity)
            return
        }
        navigate(context, MainActivity::class.java)
    }

    fun openPatientRequests(context: Context) = openForRole(
        context, UserRole.PATIENT, PatientRequestsActivity::class.java
    )

    fun openStock(context: Context) = openForRole(
        context, UserRole.PHARMACIST, StockActivity::class.java
    )

    fun openPharmacyProfile(context: Context) = openForRole(
        context, UserRole.PHARMACIST, PharmacyProfileActivity::class.java
    )

    fun openRequestInbox(context: Context) = openForRole(
        context, UserRole.PHARMACIST, RequestInboxActivity::class.java
    )

    private fun openForRole(
        context: Context,
        expectedRole: UserRole,
        destination: Class<out Activity>
    ) {
        val user = ServiceLocator.sessionManager.getCurrentUser()
        when {
            user == null -> {
                Toast.makeText(context, "Connectez-vous d'abord.", Toast.LENGTH_SHORT).show()
                navigate(context, LoginActivity::class.java, clearTask = context is Activity)
            }
            user.role != expectedRole -> {
                Toast.makeText(context, "Cette fonctionnalité n'est pas disponible pour votre rôle.", Toast.LENGTH_LONG).show()
            }
            else -> navigate(context, destination)
        }
    }

    private fun navigate(
        context: Context,
        destination: Class<out Activity>,
        clearTask: Boolean = false
    ) {
        val intent = Intent(context, destination)
        if (clearTask) {
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }
}
