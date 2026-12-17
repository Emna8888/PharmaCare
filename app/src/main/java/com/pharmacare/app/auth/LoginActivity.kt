package com.pharmacare.app.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.pharmacare.app.R
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.Config
import com.pharmacare.app.common.ServiceLocator
import kotlinx.coroutines.launch

/** First screen of the app (launcher). Owner: Emna. */
class LoginActivity : AppCompatActivity() {

    private lateinit var emailLayout: TextInputLayout
    private lateinit var passwordLayout: TextInputLayout
    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var loginButton: Button
    private lateinit var progress: CircularProgressIndicator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Real login already saved on this phone: skip this screen.
        // With mocks we always show it, so we can test the screens.
        if (!Config.USE_MOCKS && ServiceLocator.sessionManager.isLoggedIn()) {
            openMainScreen()
            finish()
            return
        }

        setContentView(R.layout.auth_activity_login)
        findViewById<View>(R.id.authRoot).applySystemBarInsets()

        emailLayout = findViewById(R.id.authEmailLayout)
        passwordLayout = findViewById(R.id.authPasswordLayout)
        emailInput = findViewById(R.id.authEmailInput)
        passwordInput = findViewById(R.id.authPasswordInput)
        loginButton = findViewById(R.id.authLoginButton)
        progress = findViewById(R.id.authProgress)

        loginButton.setOnClickListener {
            Toast.makeText(
                this,
                "Bouton Login cliqué",
                Toast.LENGTH_SHORT
            ).show()

            attemptLogin()
        }
        findViewById<View>(R.id.authGoRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
        findViewById<View>(R.id.authForgotPassword).setOnClickListener { sendPasswordReset() }
    }

    private fun attemptLogin() {
        val email = emailInput.text.toString().trim()
        val password = passwordInput.text.toString()

        val emailError = AuthValidator.validateEmail(email)
        val passwordError = AuthValidator.validatePassword(password)
        emailLayout.error = emailError?.let { getString(it.messageRes()) }
        passwordLayout.error = passwordError?.let { getString(it.messageRes()) }
        if (emailError != null || passwordError != null) return

        setLoading(true)
        lifecycleScope.launch {
            val result = ServiceLocator.authRepository.login(email, password)
            setLoading(false)
            when (result) {
                is AppResult.Success -> {
                    Toast.makeText(
                        this@LoginActivity,
                        getString(R.string.auth_welcome, result.data.name),
                        Toast.LENGTH_SHORT
                    ).show()

                    openMainScreen()
                    finish()
                }

                is AppResult.Failure ->
                    Toast.makeText(
                        this@LoginActivity,
                        result.message,
                        Toast.LENGTH_LONG
                    ).show()
            }
        }
    }

    private fun sendPasswordReset() {
        val email = emailInput.text.toString().trim()
        val emailError = AuthValidator.validateEmail(email)
        emailLayout.error = emailError?.let { getString(it.messageRes()) }
        if (emailError != null) return

        lifecycleScope.launch {
            ServiceLocator.authRepository.sendPasswordReset(email)
            // Same message whether or not the account exists (does not leak who has an account).
            Toast.makeText(this@LoginActivity, R.string.auth_reset_sent, Toast.LENGTH_LONG).show()
        }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        loginButton.isEnabled = !loading
    }
}
