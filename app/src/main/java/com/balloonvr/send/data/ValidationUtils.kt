package com.balloonvr.send.data

sealed class ValidationResult {
    object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()
}

object AuthValidator {
    fun validateCredentials(email: String, password: String): ValidationResult {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            return ValidationResult.Invalid("Informe o e-mail.")
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches() && !isValidEmailSimple(trimmedEmail)) {
            return ValidationResult.Invalid("E-mail inválido.")
        }
        if (password.isEmpty()) {
            return ValidationResult.Invalid("Informe a senha.")
        }
        if (password.length < 6) {
            return ValidationResult.Invalid("A senha deve ter pelo menos 6 caracteres.")
        }
        return ValidationResult.Valid
    }

    /**
     * Pure regex validation for JVM unit tests where android.util.Patterns is not stubbed.
     */
    fun isValidEmailSimple(email: String): Boolean {
        val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
        return email.matches(emailRegex)
    }
}
