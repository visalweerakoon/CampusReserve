package com.example.campusreserve

import com.example.campusreserve.util.AuthValidator
import com.example.campusreserve.util.ValidationResult
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun `validateLogin fails when user id is blank`() {
        val result = AuthValidator.validateLogin("   ", "pass123")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `validateLogin fails when user id has spaces or invalid chars`() {
        val result = AuthValidator.validateLogin("STU 001!", "pass123")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `validateLogin fails when password is shorter than 6 characters`() {
        val result = AuthValidator.validateLogin("STU001", "12345")
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `validateLogin passes with valid credentials`() {
        val result = AuthValidator.validateLogin("ICT/21/001", "secret123")
        assertTrue(result is ValidationResult.Valid)
    }

    @Test
    fun `validateRegistration fails when passwords do not match`() {
        val result = AuthValidator.validateRegistration(
            fullName = "Amal Perera",
            userId = "STU002",
            department = "Software Engineering",
            password = "password1",
            confirmPassword = "password2"
        )
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun `validateReservation fails when subject is too short`() {
        val result = AuthValidator.validateReservation(
            subject = "A",
            department = "Computer Science",
            hallCode = "SF 01",
            dateIso = "2026-11-28",
            timeSlot = "8:00 AM - 10:00 AM"
        )
        assertTrue(result is ValidationResult.Invalid)
    }
}
