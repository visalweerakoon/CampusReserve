package com.example.campusreserve.util

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Provides salted SHA-256 hashing and constant-time verification for local user credentials.
 */
object PasswordHasher {

    private const val SALT_BYTES = 16

    /**
     * Generates a random hexadecimal salt string.
     */
    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return bytes.toHexString()
    }

    /**
     * Hashes [password] combined with [salt] using SHA-256.
     */
    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        return digest.digest(input).toHexString()
    }

    /**
     * Returns true when [rawPassword] hashed with [salt] matches [expectedHash].
     */
    fun verifyPassword(rawPassword: String, salt: String, expectedHash: String): Boolean {
        val actualHash = hashPassword(rawPassword, salt)
        return MessageDigest.isEqual(
            actualHash.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { "%02x".format(it) }
}
