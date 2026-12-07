package com.burhan.app.data.auth

import com.burhan.app.data.db.UserEntity
import java.util.Locale

enum class AuthError {
    NameEmpty, EmailInvalid, PasswordEmpty, PasswordShort, PasswordMismatch,
    EmailTaken, WrongCredentials, UseGoogle, GoogleEmailUsedByPassword,
    GoogleNoAccount, GoogleFailed, Unknown,
}

sealed interface AuthResult {
    data class Success(val user: UserEntity) : AuthResult
    data class Failure(val error: AuthError) : AuthResult
}

/** Pure validation rules (no Android dependencies) so they can be unit-tested. */
object AuthValidator {
    const val MIN_PASSWORD = 8
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun normalizeEmail(raw: String): String = raw.trim().lowercase(Locale.ROOT)

    fun isEmailValid(normalizedEmail: String): Boolean = EMAIL.matches(normalizedEmail)

    fun validateRegistration(name: String, email: String, password: String, confirm: String): AuthError? = when {
        name.isBlank() -> AuthError.NameEmpty
        !isEmailValid(normalizeEmail(email)) -> AuthError.EmailInvalid
        password.length < MIN_PASSWORD -> AuthError.PasswordShort
        password != confirm -> AuthError.PasswordMismatch
        else -> null
    }

    fun validateLogin(email: String, password: String): AuthError? = when {
        !isEmailValid(normalizeEmail(email)) -> AuthError.EmailInvalid
        password.isEmpty() -> AuthError.PasswordEmpty
        else -> null
    }
}
