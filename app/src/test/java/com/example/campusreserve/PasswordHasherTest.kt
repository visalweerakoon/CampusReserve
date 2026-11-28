package com.example.campusreserve

import com.example.campusreserve.util.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {

    @Test
    fun `hashPassword produces identical hash for same password and salt`() {
        val salt = PasswordHasher.generateSalt()
        val hash1 = PasswordHasher.hashPassword("Campus@2026", salt)
        val hash2 = PasswordHasher.hashPassword("Campus@2026", salt)
        assertEquals(hash1, hash2)
    }

    @Test
    fun `hashPassword produces different hashes for different salts`() {
        val salt1 = PasswordHasher.generateSalt()
        val salt2 = PasswordHasher.generateSalt()
        val hash1 = PasswordHasher.hashPassword("Campus@2026", salt1)
        val hash2 = PasswordHasher.hashPassword("Campus@2026", salt2)
        assertNotEquals(hash1, hash2)
    }

    @Test
    fun `verifyPassword validates matching password and rejects wrong password`() {
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword("pass123", salt)
        assertTrue(PasswordHasher.verifyPassword("pass123", salt, hash))
        assertFalse(PasswordHasher.verifyPassword("wrongpass", salt, hash))
    }
}
