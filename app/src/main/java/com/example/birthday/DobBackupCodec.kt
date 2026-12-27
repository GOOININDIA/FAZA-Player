package com.example.birthday

import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale

data class DobBackupPayload(
    val version: Int = BACKUP_VERSION,
    val displayName: String? = null,
    val dobIso: String? = null,
    val changesUsed: Int = 0,
    val lastBirthdayCelebratedYear: Int = 0,
    val exportedAtMs: Long = 0L
) {
    companion object {
        const val BACKUP_VERSION = 2
        const val LEGACY_DOB_VERSION = 1
        const val MAX_DISPLAY_NAME_LENGTH = 36
    }
}

sealed interface DobRestoreResult {
    data class Valid(val payload: DobBackupPayload) : DobRestoreResult
    data class Error(val message: String) : DobRestoreResult
}

/**
 * Serializes and verifies private on-device Profile (Name & DOB) backup files (no server required).
 * Uses a SHA-256 integrity tag to catch corrupted or manually altered backup files.
 * Remains backwards-compatible with legacy v1 `dob_device_backup` files.
 */
object DobBackupCodec {
    private const val PROFILE_SALT = "faza_private_profile_backup_v2"
    private const val LEGACY_DOB_SALT = "faza_private_dob_backup_v1"

    fun encode(payload: DobBackupPayload): String {
        val safeName = sanitizeDisplayName(payload.displayName)
        val safeDob = payload.dobIso?.trim()?.takeIf { it.isNotEmpty() }
        val safeChanges = payload.changesUsed.coerceIn(0, BirthdayLogic.MAX_DOB_CHANGES)
        val safeYear = payload.lastBirthdayCelebratedYear.coerceAtLeast(0)
        val checksum = computeProfileChecksum(
            version = DobBackupPayload.BACKUP_VERSION,
            displayName = safeName,
            dobIso = safeDob.orEmpty(),
            changesUsed = safeChanges,
            lastCelebratedYear = safeYear,
            exportedAtMs = payload.exportedAtMs
        )
        return JSONObject().apply {
            put("app", "FAZA")
            put("type", "profile_device_backup")
            put("version", DobBackupPayload.BACKUP_VERSION)
            put("displayName", safeName)
            put("dobIso", safeDob.orEmpty())
            put("changesUsed", safeChanges)
            put("lastBirthdayCelebratedYear", safeYear)
            put("exportedAtMs", payload.exportedAtMs)
            put("checksum", checksum)
        }.toString(2)
    }

    fun decode(rawJson: String, today: LocalDob = BirthdayLogic.currentToday()): DobRestoreResult {
        if (rawJson.isBlank()) {
            return DobRestoreResult.Error("Backup file is empty.")
        }
        val obj = runCatching { JSONObject(rawJson) }.getOrNull()
            ?: return DobRestoreResult.Error("Selected file is not a valid Profile backup.")

        return when (obj.optString("type")) {
            "profile_device_backup" -> decodeProfileBackupV2(obj, today)
            "dob_device_backup" -> decodeLegacyDobBackupV1(obj, today)
            else -> DobRestoreResult.Error("This file is not a FAZA Profile backup.")
        }
    }

    private fun decodeProfileBackupV2(obj: JSONObject, today: LocalDob): DobRestoreResult {
        val version = obj.optInt("version", -1)
        if (version != DobBackupPayload.BACKUP_VERSION) {
            return DobRestoreResult.Error("Unsupported Profile backup version.")
        }
        val rawName = obj.optString("displayName", "").trim()
        if (rawName.length > DobBackupPayload.MAX_DISPLAY_NAME_LENGTH) {
            return DobRestoreResult.Error("Backup contains an invalid profile name.")
        }
        val safeName = sanitizeDisplayName(rawName)

        val rawDob = obj.optString("dobIso", "").trim()
        val normalizedDob = if (rawDob.isNotEmpty()) {
            val parsedDob = BirthdayLogic.parseIsoDate(rawDob)
                ?: return DobRestoreResult.Error("Backup contains an invalid Date of Birth.")
            BirthdayLogic.validateDob(parsedDob, today)?.let { err ->
                return DobRestoreResult.Error(err)
            }
            BirthdayLogic.formatIsoDate(parsedDob.year, parsedDob.month, parsedDob.day)
        } else {
            null
        }

        val changesUsed = obj.optInt("changesUsed", -1)
        if (changesUsed !in 0..BirthdayLogic.MAX_DOB_CHANGES) {
            return DobRestoreResult.Error("Backup contains an invalid DOB change counter.")
        }

        val lastYear = obj.optInt("lastBirthdayCelebratedYear", 0).coerceAtLeast(0)
        val exportedAtMs = obj.optLong("exportedAtMs", 0L).coerceAtLeast(0L)
        val storedChecksum = obj.optString("checksum", "").trim().lowercase(Locale.ROOT)
        val expectedChecksum = computeProfileChecksum(
            version = version,
            displayName = safeName,
            dobIso = normalizedDob.orEmpty(),
            changesUsed = changesUsed,
            lastCelebratedYear = lastYear,
            exportedAtMs = exportedAtMs
        )

        if (storedChecksum.isEmpty() || !constantTimeEquals(storedChecksum, expectedChecksum)) {
            return DobRestoreResult.Error("Backup integrity check failed. File may be corrupted or modified.")
        }

        return DobRestoreResult.Valid(
            DobBackupPayload(
                version = version,
                displayName = safeName,
                dobIso = normalizedDob,
                changesUsed = changesUsed,
                lastBirthdayCelebratedYear = lastYear,
                exportedAtMs = exportedAtMs
            )
        )
    }

    private fun decodeLegacyDobBackupV1(obj: JSONObject, today: LocalDob): DobRestoreResult {
        val version = obj.optInt("version", -1)
        if (version != DobBackupPayload.LEGACY_DOB_VERSION) {
            return DobRestoreResult.Error("Unsupported DOB backup version.")
        }
        val dobIso = obj.optString("dobIso", "").trim()
        val parsedDob = BirthdayLogic.parseIsoDate(dobIso)
            ?: return DobRestoreResult.Error("Backup contains an invalid Date of Birth.")
        BirthdayLogic.validateDob(parsedDob, today)?.let { err ->
            return DobRestoreResult.Error(err)
        }
        val normalizedDob = BirthdayLogic.formatIsoDate(parsedDob.year, parsedDob.month, parsedDob.day)
        val changesUsed = obj.optInt("changesUsed", -1)
        if (changesUsed !in 0..BirthdayLogic.MAX_DOB_CHANGES) {
            return DobRestoreResult.Error("Backup contains an invalid change counter.")
        }
        val lastYear = obj.optInt("lastBirthdayCelebratedYear", 0).coerceAtLeast(0)
        val exportedAtMs = obj.optLong("exportedAtMs", 0L).coerceAtLeast(0L)
        val storedChecksum = obj.optString("checksum", "").trim().lowercase(Locale.ROOT)
        val expectedChecksum = computeLegacyDobChecksum(
            version = version,
            dobIso = normalizedDob,
            changesUsed = changesUsed,
            lastCelebratedYear = lastYear,
            exportedAtMs = exportedAtMs
        )
        if (storedChecksum.isEmpty() || !constantTimeEquals(storedChecksum, expectedChecksum)) {
            return DobRestoreResult.Error("Backup integrity check failed. File may be corrupted or modified.")
        }
        return DobRestoreResult.Valid(
            DobBackupPayload(
                version = version,
                displayName = null,
                dobIso = normalizedDob,
                changesUsed = changesUsed,
                lastBirthdayCelebratedYear = lastYear,
                exportedAtMs = exportedAtMs
            )
        )
    }

    /**
     * Merges a restored backup monotonically so restoring an older backup never resets
     * or lowers the already-used DOB change counter on this device.
     */
    fun mergeChangesUsed(currentChangesUsed: Int, backupChangesUsed: Int): Int =
        maxOf(
            currentChangesUsed.coerceIn(0, BirthdayLogic.MAX_DOB_CHANGES),
            backupChangesUsed.coerceIn(0, BirthdayLogic.MAX_DOB_CHANGES)
        )

    fun sanitizeDisplayName(raw: String?): String =
        raw?.trim()?.take(DobBackupPayload.MAX_DISPLAY_NAME_LENGTH)?.ifEmpty { "FAZA User" } ?: "FAZA User"

    internal fun computeProfileChecksum(
        version: Int,
        displayName: String,
        dobIso: String,
        changesUsed: Int,
        lastCelebratedYear: Int,
        exportedAtMs: Long
    ): String {
        val canonical = "$PROFILE_SALT|$version|$displayName|$dobIso|$changesUsed|$lastCelebratedYear|$exportedAtMs"
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    internal fun computeLegacyDobChecksum(
        version: Int,
        dobIso: String,
        changesUsed: Int,
        lastCelebratedYear: Int,
        exportedAtMs: Long
    ): String {
        val canonical = "$LEGACY_DOB_SALT|$version|$dobIso|$changesUsed|$lastCelebratedYear|$exportedAtMs"
        val digest = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) {
            diff = diff or (a[i].code xor b[i].code)
        }
        return diff == 0
    }
}
