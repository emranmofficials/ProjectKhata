package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic password hashing and input validation helper for local Room authentication.
 * Uses PBKDF2WithHmacSHA256 with a cryptographically secure 16-byte random salt and
 * constant-time hash comparison. Uses pure Kotlin hex encoding for full API 24+ and JVM compatibility.
 * Never logs or exposes plaintext passwords.
 */
object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 65_536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class HashedPassword(
        val saltHex: String,
        val hashHex: String
    )

    fun hashPassword(password: String): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = deriveKey(password, salt)
        return HashedPassword(
            saltHex = salt.toHexString(),
            hashHex = hash.toHexString()
        )
    }

    fun deriveKeyHex(password: String, saltHex: String): String? {
        if (saltHex.isBlank()) return null
        return try {
            val salt = hexToBytes(saltHex)
            deriveKey(password, salt).toHexString()
        } catch (_: Exception) {
            null
        }
    }

    fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank()) return false
        return try {
            val salt = hexToBytes(saltHex)
            val expected = hexToBytes(expectedHashHex)
            val actual = deriveKey(password, salt)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun ByteArray.toHexString(): String = joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        require(hex.length % 2 == 0) { "Invalid hex length" }
        return ByteArray(hex.length / 2) { idx ->
            hex.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }

    /**
     * Normalizes Bengali digits and strips spaces/hyphens from a Bangladeshi mobile number.
     */
    fun normalizeBangladeshiMobile(raw: String): String {
        val bnToEn = mapOf(
            '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
            '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
        )
        val digitsOnly = raw.trim()
            .map { bnToEn[it] ?: it }
            .filter { it.isDigit() }
            .joinToString("")
        return if (digitsOnly.startsWith("880") && digitsOnly.length == 13) {
            "0" + digitsOnly.substring(3)
        } else {
            digitsOnly
        }
    }

    /**
     * Validates standard 11-digit Bangladeshi mobile numbers (013..019 + 8 digits).
     */
    fun isValidBangladeshiMobile(raw: String): Boolean {
        val normalized = normalizeBangladeshiMobile(raw)
        return Regex("^01[3-9]\\d{8}$").matches(normalized)
    }

    /**
     * Normalizes an email address for case-insensitive matching and storage.
     */
    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    /**
     * Validates a required email address (used for Contractor registration & email login).
     */
    fun isValidRequiredEmail(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return false
        return Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(trimmed)
    }

    /**
     * Validates optional email format (empty string is considered valid since email is optional).
     */
    fun isValidOptionalEmail(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        return isValidRequiredEmail(trimmed)
    }

    /**
     * Returns password strength score from 0 (too short) to 3 (strong).
     */
    fun passwordStrengthScore(password: String): Int {
        if (password.length < 6) return 0
        var score = 1
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecialOrMixedCase = password.any { !it.isLetterOrDigit() } ||
            (password.any { it.isUpperCase() } && password.any { it.isLowerCase() })
        if (password.length >= 8 && hasLetter && hasDigit) score++
        if (password.length >= 10 || (hasLetter && hasDigit && hasSpecialOrMixedCase)) score++
        return score.coerceIn(1, 3)
    }
}
