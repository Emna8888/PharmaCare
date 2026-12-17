package com.pharmacare.app.auth

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.pharmacare.app.MainActivity
import com.pharmacare.app.R

/** Small helpers shared by the login and register screens. */

/** Turns a validation error into the translated message shown under the field. */
fun AuthError.messageRes(): Int = when (this) {
    AuthError.REQUIRED -> R.string.auth_err_required
    AuthError.EMAIL_INVALID -> R.string.auth_err_email
    AuthError.PHONE_INVALID -> R.string.auth_err_phone
    AuthError.PASSWORD_TOO_SHORT -> R.string.auth_err_password_short
    AuthError.PASSWORDS_DIFFERENT -> R.string.auth_err_password_mismatch
}

/**
 * Keeps the content out from under the status bar, the navigation bar and the
 * keyboard (Android 15+ draws apps edge to edge).
 */
fun View.applySystemBarInsets() {
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
        )
        v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        insets
    }
}

/**
 * After login or registration. MainActivity is Amina's shell: it reads the role
 * from ServiceLocator.sessionManager and shows the right navigation.
 */
fun Context.openMainScreen() {
    val intent = Intent(this, MainActivity::class.java)
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    startActivity(intent)
}
