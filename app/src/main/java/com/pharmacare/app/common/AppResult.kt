package com.pharmacare.app.common

/** Simple success / failure wrapper returned by repository write operations. */
sealed class AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>()
    data class Failure(val message: String, val cause: Throwable? = null) : AppResult<Nothing>()

    val isSuccess: Boolean get() = this is Success

    fun getOrNull(): T? = (this as? Success)?.data
}

/** Runs [block] and turns any exception into AppResult.Failure. */
inline fun <T> safeCall(block: () -> T): AppResult<T> =
    try {
        AppResult.Success(block())
    } catch (e: Exception) {
        AppResult.Failure(e.message ?: "Erreur inconnue", e)
    }
