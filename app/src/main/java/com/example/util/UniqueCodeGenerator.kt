package com.example.util

import com.example.data.model.AppRole
import com.example.data.model.AuthAccountEntity
import com.example.data.model.ClientEntity
import com.example.data.model.MemberDetails
import com.example.data.model.OrganizationEntity
import com.example.data.model.ProjectEntity
import com.example.data.model.WorkerEntity
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Generates and deterministically resolves human-readable Unique Codes / IDs
 * across Organizations (ORG-...), Projects (PRJ-...), Contractors (CTR-...),
 * Supervisors (SUP-...), Workers (WRK-...), and Clients (CLT-...).
 */
object UniqueCodeGenerator {

    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    private const val CODE_LENGTH = 6
    private val secureRandom = SecureRandom()

    fun generateCode(prefix: String): String {
        val sb = StringBuilder(CODE_LENGTH)
        repeat(CODE_LENGTH) {
            sb.append(ALPHABET[secureRandom.nextInt(ALPHABET.length)])
        }
        return "${prefix.uppercase()}-$sb"
    }

    fun deterministicCode(prefix: String, seed: String): String {
        val cleanSeed = seed.trim().ifBlank { "default" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$prefix:$cleanSeed".toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(CODE_LENGTH)
        for (i in 0 until CODE_LENGTH) {
            val unsigned = digest[i].toInt() and 0xFF
            sb.append(ALPHABET[unsigned % ALPHABET.length])
        }
        return "${prefix.uppercase()}-$sb"
    }

    fun resolveCode(storedCode: String, prefix: String, seedId: String): String {
        val trimmed = storedCode.trim()
        return if (trimmed.isNotBlank()) trimmed else deterministicCode(prefix, seedId)
    }

    fun swapPrefixPreservingSuffix(
        existingCode: String,
        newPrefix: String,
        seedId: String
    ): String {
        val cleanPrefix = newPrefix.trim().uppercase()
        val trimmed = existingCode.trim().uppercase()
        val dashIndex = trimmed.indexOf('-')
        val suffix = if (dashIndex >= 0 && dashIndex < trimmed.length - 1) {
            trimmed.substring(dashIndex + 1).trim()
        } else {
            ""
        }
        return if (suffix.isNotEmpty()) {
            "$cleanPrefix-$suffix"
        } else {
            deterministicCode(cleanPrefix, seedId)
        }
    }
}

fun OrganizationEntity.effectiveUniqueCode(): String =
    UniqueCodeGenerator.resolveCode(uniqueCode, "ORG", id)

fun OrganizationEntity.effectiveContractorCode(): String =
    UniqueCodeGenerator.resolveCode(
        contractorUniqueCode,
        "CTR",
        contractorEmail.ifBlank { contractorMobile.ifBlank { id } }
    )

fun ProjectEntity.effectiveUniqueCode(): String =
    UniqueCodeGenerator.resolveCode(uniqueCode, "PRJ", id)

fun WorkerEntity.effectiveUniqueCode(): String =
    UniqueCodeGenerator.resolveCode(uniqueCode, if (isSupervisor) "SUP" else "WRK", id)

fun ClientEntity.effectiveUniqueCode(): String =
    UniqueCodeGenerator.resolveCode(uniqueCode, "CLT", id)

fun AuthAccountEntity.effectiveUniqueCode(): String {
    val prefix = when (role) {
        AppRole.CONTRACTOR -> "CTR"
        AppRole.SUPERVISOR -> "SUP"
        AppRole.WORKER -> "WRK"
        AppRole.CLIENT -> "CLT"
    }
    val seed = linkedEntityId.ifBlank { email.ifBlank { mobile.ifBlank { id } } }
    return UniqueCodeGenerator.resolveCode(uniqueCode, prefix, seed)
}

fun MemberDetails.effectiveUniqueCode(): String =
    UniqueCodeGenerator.resolveCode(
        uniqueCode,
        if (role == "supervisor") "SUP" else "WRK",
        id
    )
