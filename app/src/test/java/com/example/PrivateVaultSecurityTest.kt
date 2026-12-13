package com.example

import com.example.vault.PinVerificationResult
import com.example.vault.VaultMasterKeyProvider
import com.example.vault.VaultSecurityManager
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.file.Files
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class PrivateVaultSecurityTest {

    private lateinit var tempVaultDir: File
    private lateinit var keyProvider: InMemoryMasterKeyProvider
    private lateinit var security: VaultSecurityManager

    private class InMemoryMasterKeyProvider : VaultMasterKeyProvider {
        private var key: SecretKey? = null
        var deleteCount: Int = 0

        override fun getOrCreateMasterKey(): SecretKey {
            val existing = key
            if (existing != null) return existing
            val gen = KeyGenerator.getInstance("AES")
            gen.init(256)
            return gen.generateKey().also { key = it }
        }

        override fun deleteMasterKey() {
            key = null
            deleteCount++
        }
    }

    @Before
    fun setUp() {
        tempVaultDir = Files.createTempDirectory("faza_vault_test_").toFile()
        keyProvider = InMemoryMasterKeyProvider()
        security = VaultSecurityManager(tempVaultDir, keyProvider)
    }

    @After
    fun tearDown() {
        tempVaultDir.deleteRecursively()
    }

    @Test
    fun pinSetupHashesWithSaltAndNeverStoresPlaintext() {
        assertFalse(security.isPinConfigured())
        val recovery = security.setupPin("4829")
        assertTrue(security.isPinConfigured())
        assertTrue(recovery.matches(Regex("[A-Z2-9]{4}-[A-Z2-9]{4}")))

        val authFile = File(tempVaultDir, ".vault_auth.properties")
        assertTrue(authFile.exists())
        val rawContent = authFile.readText(Charsets.UTF_8)
        assertFalse("Plaintext PIN must never be stored", rawContent.contains("4829"))
        assertFalse(
            "Plaintext recovery code must never be stored",
            rawContent.contains(recovery.replace("-", ""))
        )

        assertEquals(PinVerificationResult.Success, security.verifyPin("4829"))
        assertTrue(security.verifyPin("0000") is PinVerificationResult.InvalidPin)
    }

    @Test
    fun progressiveLockoutActivatesAfterFiveFailedAttempts() {
        security.setupPin("1357")
        val t0 = 1_700_000_000_000L

        for (attempt in 1..4) {
            val res = security.verifyPin("9999", nowMs = t0)
            assertTrue(res is PinVerificationResult.InvalidPin)
            val invalid = res as PinVerificationResult.InvalidPin
            assertEquals(attempt, invalid.failedAttempts)
            assertEquals(0, invalid.lockoutRemainingSeconds)
        }

        val fifth = security.verifyPin("9999", nowMs = t0) as PinVerificationResult.InvalidPin
        assertEquals(5, fifth.failedAttempts)
        assertEquals(30, fifth.lockoutRemainingSeconds)

        // Even the correct PIN is blocked during active lockout
        val blocked = security.verifyPin("1357", nowMs = t0 + 10_000L)
        assertTrue(blocked is PinVerificationResult.LockedOut)
        assertEquals(20, (blocked as PinVerificationResult.LockedOut).lockoutRemainingSeconds)

        // Succeeds once cooldown expires
        assertEquals(PinVerificationResult.Success, security.verifyPin("1357", nowMs = t0 + 31_000L))
        assertEquals(0, security.getFailedAttempts())
    }

    @Test
    fun changePinAndOneTimeRecoveryCodeRotationWorkSecurely() {
        val initialRecovery = security.setupPin("2468")

        // Wrong current PIN cannot change PIN
        assertFalse(security.changePin("1111", "8642"))
        // Correct current PIN changes PIN
        assertTrue(security.changePin("2468", "8642"))
        assertTrue(security.verifyPin("2468") is PinVerificationResult.InvalidPin)
        assertEquals(PinVerificationResult.Success, security.verifyPin("8642"))

        // Invalid recovery code fails
        assertNull(security.recoverAndResetPin("AAAA-BBBB", "9012"))

        // Valid recovery code resets PIN and rotates the recovery code
        val rotatedRecovery = security.recoverAndResetPin(initialRecovery.lowercase(), "9012")
        assertNotNull(rotatedRecovery)
        assertNotEquals(initialRecovery, rotatedRecovery)
        assertEquals(PinVerificationResult.Success, security.verifyPin("9012"))

        // Old one-time recovery code is now rejected
        assertNull(security.recoverAndResetPin(initialRecovery, "3456"))

        // Wipe clears auth and deletes master key
        security.clearAuthAndRotateMasterKey()
        assertFalse(security.isPinConfigured())
        assertEquals(1, keyProvider.deleteCount)
    }

    @Test
    fun chunkedAesGcmEncryptsMultiChunkFilesAndDetectsTampering() {
        val random = SecureRandom()
        // 1.25 MB payload spans 3 chunks at 512 KB chunk size
        val plaintext = ByteArray(1_310_720 + 7_777).also { random.nextBytes(it) }
        val encryptedFile = File(tempVaultDir, "blobs/multi.fvlt")

        val result = security.encryptStreamAndVerify(
            source = ByteArrayInputStream(plaintext),
            tempTarget = encryptedFile,
            expectedSizeHint = plaintext.size.toLong()
        )
        assertEquals(plaintext.size.toLong(), result.plaintextSizeBytes)
        assertTrue(encryptedFile.exists())
        assertTrue(
            security.verifyEncryptedFileIntegrity(
                encryptedFile = encryptedFile,
                expectedSha256Hex = result.sha256Hex,
                expectedPlaintextBytes = plaintext.size.toLong()
            )
        )

        // Full stream decryption matches exact plaintext bytes
        val restored = ByteArrayOutputStream()
        val written = security.decryptFileToStream(encryptedFile, restored)
        assertEquals(plaintext.size.toLong(), written)
        assertArrayEquals(plaintext, restored.toByteArray())

        // Random-access decryption of chunk 2 (last chunk) matches exact slice
        val header = security.readEncryptedFileHeader(encryptedFile)
        try {
            assertEquals(3, header.totalChunks())
            RandomAccessFile(encryptedFile, "r").use { raf ->
                val chunk2 = security.decryptChunk(raf, header, 2)
                val expectedSlice = plaintext.copyOfRange(2 * VaultSecurityManager.DEFAULT_CHUNK_SIZE, plaintext.size)
                assertArrayEquals(expectedSlice, chunk2)
            }
        } finally {
            header.wipe()
        }

        // Flip 1 byte in ciphertext and confirm GCM integrity fails
        RandomAccessFile(encryptedFile, "rw").use { raf ->
            val targetPos = encryptedFile.length() - 25L
            raf.seek(targetPos)
            val originalByte = raf.readByte()
            raf.seek(targetPos)
            raf.writeByte((originalByte.toInt() xor 0xFF))
        }
        assertFalse(
            security.verifyEncryptedFileIntegrity(
                encryptedFile = encryptedFile,
                expectedSha256Hex = result.sha256Hex,
                expectedPlaintextBytes = plaintext.size.toLong()
            )
        )
    }

    @Test
    fun chunkedAesGcmHandlesExactChunkBoundarySize() {
        val random = SecureRandom()
        val exactTwoChunks = ByteArray(VaultSecurityManager.DEFAULT_CHUNK_SIZE * 2).also { random.nextBytes(it) }
        val encryptedFile = File(tempVaultDir, "blobs/exact_boundary.fvlt")

        val result = security.encryptStreamAndVerify(
            source = ByteArrayInputStream(exactTwoChunks),
            tempTarget = encryptedFile
        )
        assertEquals(exactTwoChunks.size.toLong(), result.plaintextSizeBytes)

        val restored = security.decryptFileToBytes(encryptedFile)
        assertArrayEquals(exactTwoChunks, restored)
    }

    @Test
    fun encryptAndDecryptBytesRoundTripProtectsManifestPayloads() {
        val secretManifest = """{"version":1,"items":[{"id":"abc123","displayName":"Private.mp4"}]}"""
            .toByteArray(Charsets.UTF_8)
        val encrypted = security.encryptBytes(secretManifest)
        assertFalse(encrypted.toString(Charsets.UTF_8).contains("Private.mp4"))

        val decrypted = security.decryptBytes(encrypted)
        assertArrayEquals(secretManifest, decrypted)
    }

    @Test
    fun biometricAuthenticationRespectsToggleAndLockoutRules() {
        // Cannot use biometric before PIN is set up
        assertFalse(security.isBiometricEnabled())
        assertFalse(security.canUnlockWithBiometric())
        assertFalse(security.recordBiometricUnlockSuccess())

        security.setupPin("7531")
        assertTrue(security.isBiometricEnabled())
        assertTrue(security.canUnlockWithBiometric())

        // Disabling biometric blocks biometric unlock while PIN still works
        assertTrue(security.setBiometricEnabled(false))
        assertFalse(security.isBiometricEnabled())
        assertFalse(security.canUnlockWithBiometric())
        assertFalse(security.recordBiometricUnlockSuccess())
        assertEquals(PinVerificationResult.Success, security.verifyPin("7531"))

        // Re-enabling works, but active PIN lockout still blocks biometric bypass
        assertTrue(security.setBiometricEnabled(true))
        val t0 = 1_700_000_000_000L
        repeat(5) { security.verifyPin("0000", nowMs = t0) }
        assertFalse(security.canUnlockWithBiometric(nowMs = t0 + 5_000L))
        assertFalse(security.recordBiometricUnlockSuccess(nowMs = t0 + 5_000L))

        // After lockout expires, biometric unlock succeeds and resets failed attempts
        assertTrue(security.canUnlockWithBiometric(nowMs = t0 + 31_000L))
        assertTrue(security.recordBiometricUnlockSuccess(nowMs = t0 + 31_000L))
        assertEquals(0, security.getFailedAttempts())
    }

    @Test
    fun emptyPayloadAndZeroByteFileEncryptAndDecryptCleanly() {
        val emptyBytes = ByteArray(0)
        val encrypted = security.encryptBytes(emptyBytes)
        assertArrayEquals(emptyBytes, security.decryptBytes(encrypted))

        val emptyFile = File(tempVaultDir, "blobs/empty.fvlt")
        val res = security.encryptStreamAndVerify(ByteArrayInputStream(emptyBytes), emptyFile)
        assertEquals(0L, res.plaintextSizeBytes)
        assertArrayEquals(emptyBytes, security.decryptFileToBytes(emptyFile))
    }

    @Test
    fun tenFailedAttemptsTrigger24HourLockoutAndRequirePasscodeAfterExpiry() {
        security.setupPin("4927")
        var now = 1_700_000_000_000L

        // Fail 9 times, stepping past shorter intermediate cooldowns
        for (attempt in 1..9) {
            val res = security.verifyPin("0000", nowMs = now) as PinVerificationResult.InvalidPin
            assertEquals(attempt, res.failedAttempts)
            assertFalse(security.isPasscodeRequiredAfterLockout())
            if (res.lockoutRemainingSeconds > 0) {
                now += (res.lockoutRemainingSeconds + 1) * 1000L
            }
        }

        // 10th wrong attempt locks Private Vault for 24 hours (86,400 seconds)
        val tenth = security.verifyPin("0000", nowMs = now) as PinVerificationResult.InvalidPin
        assertEquals(10, tenth.failedAttempts)
        assertEquals(VaultSecurityManager.DAY_LOCKOUT_SECONDS, tenth.lockoutRemainingSeconds)
        assertTrue(security.isPasscodeRequiredAfterLockout())

        // Both correct PIN and biometric are blocked during the 24-hour window
        val halfDayLater = now + 12L * 3600L * 1000L
        val blocked = security.verifyPin("4927", nowMs = halfDayLater) as PinVerificationResult.LockedOut
        assertEquals(12 * 3600, blocked.lockoutRemainingSeconds)
        assertFalse(security.canUnlockWithBiometric(nowMs = halfDayLater))

        // After 24 hours complete, lockout expires, passcode is still required (biometric stays gated)
        val after24Hours = now + 24L * 3600L * 1000L + 1000L
        assertEquals(0, security.getLockoutRemainingSeconds(nowMs = after24Hours))
        assertTrue(security.isPasscodeRequiredAfterLockout())
        assertFalse(security.canUnlockWithBiometric(nowMs = after24Hours))
        assertFalse(security.recordBiometricUnlockSuccess(nowMs = after24Hours))

        // Unlocking with the correct 4-digit passcode succeeds and clears the post-lockout flag
        assertEquals(PinVerificationResult.Success, security.verifyPin("4927", nowMs = after24Hours))
        assertEquals(0, security.getFailedAttempts())
        assertFalse(security.isPasscodeRequiredAfterLockout())
        assertTrue(security.canUnlockWithBiometric(nowMs = after24Hours))
    }
}
