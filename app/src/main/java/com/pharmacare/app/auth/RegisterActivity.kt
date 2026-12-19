package com.pharmacare.app.auth

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.pharmacare.app.R
import com.pharmacare.app.common.AppResult
import com.pharmacare.app.common.ServiceLocator
import com.pharmacare.app.common.model.UserRole
import com.pharmacare.app.common.model.Pharmacy
import kotlinx.coroutines.launch

/** Create an account as a Patient or a Pharmacist. Owner: Emna. */
class RegisterActivity : AppCompatActivity() {

    private lateinit var nameLayout: TextInputLayout
    private lateinit var emailLayout: TextInputLayout
    private lateinit var phoneLayout: TextInputLayout
    private lateinit var passwordLayout: TextInputLayout
    private lateinit var confirmLayout: TextInputLayout
    private lateinit var nameInput: TextInputEditText
    private lateinit var emailInput: TextInputEditText
    private lateinit var phoneInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var confirmInput: TextInputEditText
    private lateinit var roleGroup: MaterialButtonToggleGroup
    private lateinit var registerButton: Button
    private lateinit var progress: CircularProgressIndicator

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.auth_activity_register)
        findViewById<View>(R.id.authRoot).applySystemBarInsets()

        nameLayout = findViewById(R.id.authNameLayout)
        emailLayout = findViewById(R.id.authEmailLayout)
        phoneLayout = findViewById(R.id.authPhoneLayout)
        passwordLayout = findViewById(R.id.authPasswordLayout)
        confirmLayout = findViewById(R.id.authConfirmLayout)
        nameInput = findViewById(R.id.authNameInput)
        emailInput = findViewById(R.id.authEmailInput)
        phoneInput = findViewById(R.id.authPhoneInput)
        passwordInput = findViewById(R.id.authPasswordInput)
        confirmInput = findViewById(R.id.authConfirmInput)
        roleGroup = findViewById(R.id.authRoleGroup)
        registerButton = findViewById(R.id.authRegisterButton)
        progress = findViewById(R.id.authProgress)

        registerButton.setOnClickListener { attemptRegister() }
        findViewById<View>(R.id.authGoLogin).setOnClickListener { finish() }  // back to login
    }

    private fun selectedRole(): UserRole =
        if (roleGroup.checkedButtonId == R.id.authRolePharmacist) UserRole.PHARMACIST
        else UserRole.PATIENT

    private fun attemptRegister() {
        val name = nameInput.text.toString().trim()
        val email = emailInput.text.toString().trim()
        val phone = phoneInput.text.toString().replace(Regex("[\\s-]"), "")
        val password = passwordInput.text.toString()
        val confirm = confirmInput.text.toString()

        val errors = listOf(
            nameLayout to AuthValidator.validateName(name),
            emailLayout to AuthValidator.validateEmail(email),
            phoneLayout to AuthValidator.validatePhone(phone),
            passwordLayout to AuthValidator.validatePassword(password),
            confirmLayout to AuthValidator.validateConfirm(password, confirm)
        )
        errors.forEach { (layout, error) ->
            layout.error = error?.let { getString(it.messageRes()) }
        }
        if (errors.any { it.second != null }) return

        setLoading(true)
        lifecycleScope.launch {
            val result = ServiceLocator.authRepository.register(
                name = name, email = email, password = password,
                phone = phone, role = selectedRole()
            )
            setLoading(false)
            when (result) {
                is AppResult.Success -> {
                    val user = result.data

                    if (user.role == UserRole.PHARMACIST) {
                        val existingPharmacy = ServiceLocator.pharmacyRepository
                            .getById(user.uid)

                        if (existingPharmacy == null) {
                            val pharmacy = Pharmacy(
                                id = user.uid,
                                name = user.name,
                                phone = user.phone,
                                updatedAt = System.currentTimeMillis()
                            )

                            when (val pharmacyResult =
                                ServiceLocator.pharmacyRepository.save(pharmacy)
                            ) {
                                is AppResult.Success -> Unit

                                is AppResult.Failure -> {
                                    Toast.makeText(
                                        this@RegisterActivity,
                                        "Compte créé, mais la pharmacie n'a pas pu être initialisée : ${pharmacyResult.message}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                    return@launch
                                }
                            }
                        }
                    }

                    Toast.makeText(
                        this@RegisterActivity,
                        getString(R.string.auth_welcome, user.name),
                        Toast.LENGTH_SHORT
                    ).show()

                    openMainScreen()
                    finish()
                }
                is AppResult.Failure ->
                    Toast.makeText(this@RegisterActivity, result.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        progress.visibility = if (loading) View.VISIBLE else View.GONE
        registerButton.isEnabled = !loading
    }
}
