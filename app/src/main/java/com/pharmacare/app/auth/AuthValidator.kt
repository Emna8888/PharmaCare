package com.pharmacare.app.auth

/** What can be wrong in a form field. The screens turn these into translated messages. */
enum class AuthError { REQUIRED, EMAIL_INVALID, PHONE_INVALID, PASSWORD_TOO_SHORT, PASSWORDS_DIFFERENT }

/**
 * Pure Kotlin form checks (no Android code), so they are easy to test.
 * Every function returns null when the value is fine.
 */
object AuthValidator {
    const val MIN_PASSWORD_LENGTH = 6   // Firebase Authentication also requires at least 6

    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val PHONE = Regex("^(\\+216)?[0-9]{8}$")   // 8 digits, optional +216

    fun validateName(name: String): AuthError? =
        if (name.isBlank()) AuthError.REQUIRED else null

    fun validateEmail(email: String): AuthError? = when {
        email.isBlank() -> AuthError.REQUIRED
        !EMAIL.matches(email.trim()) -> AuthError.EMAIL_INVALID
        else -> null
    }

    fun validatePhone(phone: String): AuthError? {
        val cleaned = phone.replace(Regex("[\\s-]"), "")
        return when {
            cleaned.isEmpty() -> AuthError.REQUIRED
            !PHONE.matches(cleaned) -> AuthError.PHONE_INVALID
            else -> null
        }
    }

    fun validatePassword(password: String): AuthError? = when {
        password.isEmpty() -> AuthError.REQUIRED
        password.length < MIN_PASSWORD_LENGTH -> AuthError.PASSWORD_TOO_SHORT
        else -> null
    }

    fun validateConfirm(password: String, confirm: String): AuthError? = when {
        confirm.isEmpty() -> AuthError.REQUIRED
        confirm != password -> AuthError.PASSWORDS_DIFFERENT
        else -> null
    }
}
