package com.example.campusreserve.util

/**
 * Represents the outcome of validating user-entered form fields.
 */
sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()
}

/**
 * Validates authentication, registration, password reset, and reservation inputs.
 */
object AuthValidator {

    private const val MIN_USER_ID_LENGTH = 3
    private const val MIN_PASSWORD_LENGTH = 6
    private const val MIN_NAME_LENGTH = 2
    private val USER_ID_REGEX = Regex("^[A-Za-z0-9/_-]{3,24}$")

    fun validateLogin(userId: String, password: String): ValidationResult {
        val trimmedId = userId.trim()
        if (trimmedId.isEmpty()) {
            return ValidationResult.Invalid("User ID is required.")
        }
        if (!USER_ID_REGEX.matches(trimmedId)) {
            return ValidationResult.Invalid("User ID must be 3–24 characters (letters, digits, /, _, -).")
        }
        if (password.isEmpty()) {
            return ValidationResult.Invalid("Password is required.")
        }
        if (password.length < MIN_PASSWORD_LENGTH) {
            return ValidationResult.Invalid("Password must be at least $MIN_PASSWORD_LENGTH characters.")
        }
        return ValidationResult.Valid
    }

    fun validateRegistration(
        fullName: String,
        userId: String,
        department: String,
        password: String,
        confirmPassword: String
    ): ValidationResult {
        if (fullName.trim().length < MIN_NAME_LENGTH) {
            return ValidationResult.Invalid("Please enter your full name.")
        }
        val loginValidation = validateLogin(userId, password)
        if (loginValidation is ValidationResult.Invalid) {
            return loginValidation
        }
        if (department.isBlank()) {
            return ValidationResult.Invalid("Please select a department.")
        }
        if (password != confirmPassword) {
            return ValidationResult.Invalid("Passwords do not match.")
        }
        return ValidationResult.Valid
    }

    fun validatePasswordReset(userId: String, newPassword: String, confirmPassword: String): ValidationResult {
        if (userId.trim().length < MIN_USER_ID_LENGTH) {
            return ValidationResult.Invalid("Please enter a valid User ID.")
        }
        if (newPassword.length < MIN_PASSWORD_LENGTH) {
            return ValidationResult.Invalid("New password must be at least $MIN_PASSWORD_LENGTH characters.")
        }
        if (newPassword != confirmPassword) {
            return ValidationResult.Invalid("Passwords do not match.")
        }
        return ValidationResult.Valid
    }

    fun validateReservation(
        subject: String,
        department: String,
        hallCode: String,
        dateIso: String,
        timeSlot: String
    ): ValidationResult {
        if (subject.trim().length < 2) {
            return ValidationResult.Invalid("Please enter a subject or session title.")
        }
        if (department.isBlank()) {
            return ValidationResult.Invalid("Please select a course or department.")
        }
        if (hallCode.isBlank()) {
            return ValidationResult.Invalid("Please select a lecture hall or lab.")
        }
        if (dateIso.isBlank()) {
            return ValidationResult.Invalid("Please choose a reservation date.")
        }
        if (timeSlot.isBlank()) {
            return ValidationResult.Invalid("Please choose a time slot.")
        }
        return ValidationResult.Valid
    }
}
