package com.example.data

import java.security.MessageDigest

object ValidationUtils {
    private const val SALT_PREFIX = "masters_edu_v1:"
    private const val ADMIN_USERNAME = "admin"
    private const val SUBADMIN_USERNAME = "subadmin"

    // Precomputed salted SHA-256 digests so no plaintext staff passwords appear in code
    private const val ADMIN_DIGEST = "f73df06c1c81ac15b22f84b16c9a5b07f91116b107976974837b0c2c14f89802"
    private const val SUBADMIN_DIGEST = "1be21fbfe704bd7ca6d5bce99db62bea91421deb046344539d57e93943099601"

    private val FULL_NAME_REGEX = Regex("^[a-zA-Z0-9 ]+$")
    private val USERNAME_REGEX = Regex("^[a-zA-Z0-9]+$")

    const val FULL_NAME_MAX_LEN = 16
    const val USERNAME_MAX_LEN = 16
    const val PASSWORD_MAX_LEN = 12

    fun hashPassword(username: String, password: String): String {
        val input = "$SALT_PREFIX${username.lowercase()}:$password".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(input)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(hexA: String, hexB: String): Boolean =
        MessageDigest.isEqual(
            hexA.toByteArray(Charsets.UTF_8),
            hexB.toByteArray(Charsets.UTF_8)
        )

    fun verifyFixedStaffCredentials(username: String, password: String): UserRole? {
        val normalized = username.trim().lowercase()
        val computed = hashPassword(normalized, password)
        return when {
            normalized == ADMIN_USERNAME && constantTimeEquals(computed, ADMIN_DIGEST) -> UserRole.ADMIN
            normalized == SUBADMIN_USERNAME && constantTimeEquals(computed, SUBADMIN_DIGEST) -> UserRole.SUBADMIN
            else -> null
        }
    }

    fun isFixedStaffUsername(username: String): Boolean {
        val normalized = username.trim().lowercase()
        return normalized == ADMIN_USERNAME || normalized == SUBADMIN_USERNAME
    }

    fun validateFullName(value: String): String? {
        val trimmed = value.trim()
        return when {
            trimmed.isEmpty() -> "Full name is required."
            trimmed.length > FULL_NAME_MAX_LEN -> "Maximum $FULL_NAME_MAX_LEN characters allowed."
            !FULL_NAME_REGEX.matches(trimmed) -> "Letters, numbers, and spaces only — no symbols."
            else -> null
        }
    }

    fun sanitizeFullNameInput(raw: String): String =
        raw.filter { it.isLetterOrDigit() || it == ' ' }.take(FULL_NAME_MAX_LEN)

    fun validateUsername(value: String): String? {
        return when {
            value.isEmpty() -> "Username is required."
            value.length > USERNAME_MAX_LEN -> "Maximum $USERNAME_MAX_LEN characters allowed."
            !USERNAME_REGEX.matches(value) -> "Alphanumeric only — no spaces or symbols."
            else -> null
        }
    }

    fun sanitizeUsernameInput(raw: String): String =
        raw.filter { it.isLetterOrDigit() }.take(USERNAME_MAX_LEN)

    fun validatePassword(value: String): String? {
        return when {
            value.isEmpty() -> "Password is required."
            value.length > PASSWORD_MAX_LEN -> "Maximum $PASSWORD_MAX_LEN characters allowed."
            else -> null
        }
    }

    fun sanitizePasswordInput(raw: String): String = raw.take(PASSWORD_MAX_LEN)
}
