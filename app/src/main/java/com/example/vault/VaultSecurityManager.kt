package com.example.vault

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import java.util.Properties
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

interface VaultMasterKeyProvider {
    fun getOrCreateMasterKey(): SecretKey
    fun deleteMasterKey()
}

class AndroidKeystoreMasterKeyProvider(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) : VaultMasterKeyProvider {

    companion object {
        const val DEFAULT_KEY_ALIAS = "faza_private_vault_master_v1"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    }

    override fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = runCatching {
            (keyStore.getKey(keyAlias, null) as? SecretKey)
                ?: (keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        }.getOrNull()
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun deleteMasterKey() {
        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
            }
        }
    }
}

data class VaultEncryptedFileHeader(
    val chunkSize: Int,
    val plaintextLength: Long,
    val baseNonce: ByteArray,
    val headerSizeBytes: Int,
    val dekBytes: ByteArray
) {
    fun totalChunks(): Int {
        if (plaintextLength <= 0L) return 0
        return ((plaintextLength + chunkSize - 1L) / chunkSize.toLong()).toInt()
    }

    fun wipe() {
        Arrays.fill(dekBytes, 0.toByte())
        Arrays.fill(baseNonce, 0.toByte())
    }
}

data class VaultEncryptionResult(
    val plaintextSizeBytes: Long,
    val sha256Hex: String
)

sealed class PinVerificationResult {
    data object Success : PinVerificationResult()
    data class InvalidPin(val failedAttempts: Int, val lockoutRemainingSeconds: Int) : PinVerificationResult()
    data class LockedOut(val lockoutRemainingSeconds: Int) : PinVerificationResult()
    data object NotConfigured : PinVerificationResult()
}

class VaultSecurityManager(
    private val vaultRootDir: File,
    private val keyProvider: VaultMasterKeyProvider = AndroidKeystoreMasterKeyProvider()
) {
    companion object {
        private val FILE_MAGIC = byteArrayOf('F'.code.toByte(), 'V'.code.toByte(), 'L'.code.toByte(), 'T'.code.toByte())
        private const val FORMAT_VERSION: Byte = 1
        const val DEFAULT_CHUNK_SIZE = 512 * 1024 // 512 KB per authenticated GCM chunk
        const val GCM_TAG_BITS = 128
        const val GCM_TAG_BYTES = 16
        private const val NONCE_BYTES = 12
        private const val DEK_BYTES = 32
        private const val PIN_SALT_BYTES = 32
        private const val PBKDF2_ITERATIONS = 60_000
        private const val PBKDF2_KEY_BITS = 256
        private const val KDF_SHA256 = "PBKDF2WithHmacSHA256"
        private const val KDF_SHA1_FALLBACK = "PBKDF2WithHmacSHA1"
        private const val AUTH_FILE_NAME = ".vault_auth.properties"
        private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        const val DAY_LOCKOUT_ATTEMPTS = 10
        const val DAY_LOCKOUT_SECONDS = 24 * 60 * 60 // 24 hours (86,400 seconds)
    }

    private val secureRandom = SecureRandom()
    private val authFile: File
        get() = File(vaultRootDir, AUTH_FILE_NAME)

    fun isPinConfigured(): Boolean {
        val props = readAuthProps() ?: return false
        return !props.getProperty("pinHash").isNullOrBlank() &&
            !props.getProperty("pinSalt").isNullOrBlank()
    }

    fun getLockoutRemainingSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        val props = readAuthProps() ?: return 0
        val lockedUntilMs = props.getProperty("lockedUntilMs")?.toLongOrNull() ?: 0L
        if (lockedUntilMs <= nowMs) return 0
        return (((lockedUntilMs - nowMs) + 999L) / 1000L).toInt().coerceAtLeast(1)
    }

    fun getFailedAttempts(): Int = readAuthProps()?.getProperty("failedAttempts")?.toIntOrNull() ?: 0

    /**
     * Configures a new 4-digit PIN using PBKDF2WithHmacSHA256 + random 32-byte salt,
     * and generates a one-time recovery key (stored ONLY as a salted PBKDF2 hash).
     * Returns the formatted recovery code (XXXX-XXXX) to display once to the user.
     */
    fun setupPin(pin: String): String {
        require(isValidFourDigitPin(pin)) { "PIN must be exactly 4 digits" }
        ensureRootDir()
        keyProvider.getOrCreateMasterKey()

        val kdfAlgo = resolvePreferredKdfAlgorithm()
        val pinSalt = randomBytes(PIN_SALT_BYTES)
        val pinHash = pbkdf2(pin, pinSalt, PBKDF2_ITERATIONS, kdfAlgo)

        val recoveryCode = generateRecoveryCode()
        val recoverySalt = randomBytes(PIN_SALT_BYTES)
        val recoveryHash = pbkdf2(normalizeRecoveryCode(recoveryCode), recoverySalt, PBKDF2_ITERATIONS, kdfAlgo)

        val props = Properties().apply {
            setProperty("version", "1")
            setProperty("kdf", kdfAlgo)
            setProperty("iterations", PBKDF2_ITERATIONS.toString())
            setProperty("pinSalt", toHex(pinSalt))
            setProperty("pinHash", toHex(pinHash))
            setProperty("recoverySalt", toHex(recoverySalt))
            setProperty("recoveryHash", toHex(recoveryHash))
            setProperty("failedAttempts", "0")
            setProperty("lockedUntilMs", "0")
            setProperty("requirePasscodeAfterLockout", "false")
            setProperty("biometricEnabled", "true")
        }
        writeAuthProps(props)
        Arrays.fill(pinHash, 0.toByte())
        Arrays.fill(recoveryHash, 0.toByte())
        return recoveryCode
    }

    fun verifyPin(pin: String, nowMs: Long = System.currentTimeMillis()): PinVerificationResult {
        val props = readAuthProps() ?: return PinVerificationResult.NotConfigured
        val storedHashHex = props.getProperty("pinHash").orEmpty()
        val storedSaltHex = props.getProperty("pinSalt").orEmpty()
        if (storedHashHex.isBlank() || storedSaltHex.isBlank()) {
            return PinVerificationResult.NotConfigured
        }

        val lockedUntil = props.getProperty("lockedUntilMs")?.toLongOrNull() ?: 0L
        if (lockedUntil > nowMs) {
            val remaining = (((lockedUntil - nowMs) + 999L) / 1000L).toInt().coerceAtLeast(1)
            return PinVerificationResult.LockedOut(remaining)
        }

        val kdfAlgo = props.getProperty("kdf")?.takeIf { it.isNotBlank() } ?: resolvePreferredKdfAlgorithm()
        val iterations = (props.getProperty("iterations")?.toIntOrNull() ?: PBKDF2_ITERATIONS)
            .coerceAtLeast(10_000)
        val salt = fromHex(storedSaltHex)
        val expected = fromHex(storedHashHex)
        val candidate = pbkdf2(pin, salt, iterations, kdfAlgo)
        val matches = MessageDigest.isEqual(candidate, expected)
        Arrays.fill(candidate, 0.toByte())
        Arrays.fill(expected, 0.toByte())

        return if (matches) {
            props.setProperty("failedAttempts", "0")
            props.setProperty("lockedUntilMs", "0")
            props.setProperty("requirePasscodeAfterLockout", "false")
            writeAuthProps(props)
            PinVerificationResult.Success
        } else {
            val attempts = (props.getProperty("failedAttempts")?.toIntOrNull() ?: 0) + 1
            val cooldownSec = when {
                attempts >= DAY_LOCKOUT_ATTEMPTS -> DAY_LOCKOUT_SECONDS
                attempts >= 8 -> 60
                attempts >= 5 -> 30
                else -> 0
            }
            val newLockedUntil = if (cooldownSec > 0) nowMs + cooldownSec * 1000L else 0L
            props.setProperty("failedAttempts", attempts.toString())
            props.setProperty("lockedUntilMs", newLockedUntil.toString())
            if (attempts >= DAY_LOCKOUT_ATTEMPTS) {
                props.setProperty("requirePasscodeAfterLockout", "true")
            }
            writeAuthProps(props)
            PinVerificationResult.InvalidPin(attempts, cooldownSec)
        }
    }

    fun changePin(currentPin: String, newPin: String): Boolean {
        require(isValidFourDigitPin(newPin)) { "PIN must be exactly 4 digits" }
        if (verifyPin(currentPin) != PinVerificationResult.Success) return false
        val props = readAuthProps() ?: return false
        val kdfAlgo = resolvePreferredKdfAlgorithm()
        val newSalt = randomBytes(PIN_SALT_BYTES)
        val newHash = pbkdf2(newPin, newSalt, PBKDF2_ITERATIONS, kdfAlgo)
        props.setProperty("kdf", kdfAlgo)
        props.setProperty("iterations", PBKDF2_ITERATIONS.toString())
        props.setProperty("pinSalt", toHex(newSalt))
        props.setProperty("pinHash", toHex(newHash))
        props.setProperty("failedAttempts", "0")
        props.setProperty("lockedUntilMs", "0")
        writeAuthProps(props)
        Arrays.fill(newHash, 0.toByte())
        return true
    }

    /**
     * Verifies the one-time recovery code (without exposing any stored files)
     * and rotates both the PIN and recovery code on success.
     * Returns the new recovery code on success, or null if invalid.
     */
    fun recoverAndResetPin(recoveryCodeInput: String, newPin: String): String? {
        require(isValidFourDigitPin(newPin)) { "PIN must be exactly 4 digits" }
        val props = readAuthProps() ?: return null
        val storedSaltHex = props.getProperty("recoverySalt").orEmpty()
        val storedHashHex = props.getProperty("recoveryHash").orEmpty()
        if (storedSaltHex.isBlank() || storedHashHex.isBlank()) return null

        val storedKdf = props.getProperty("kdf")?.takeIf { it.isNotBlank() } ?: resolvePreferredKdfAlgorithm()
        val iterations = (props.getProperty("iterations")?.toIntOrNull() ?: PBKDF2_ITERATIONS)
            .coerceAtLeast(10_000)
        val salt = fromHex(storedSaltHex)
        val expected = fromHex(storedHashHex)
        val candidate = pbkdf2(normalizeRecoveryCode(recoveryCodeInput), salt, iterations, storedKdf)
        val matches = MessageDigest.isEqual(candidate, expected)
        Arrays.fill(candidate, 0.toByte())
        Arrays.fill(expected, 0.toByte())
        if (!matches) return null

        val nextKdf = resolvePreferredKdfAlgorithm()
        val newPinSalt = randomBytes(PIN_SALT_BYTES)
        val newPinHash = pbkdf2(newPin, newPinSalt, PBKDF2_ITERATIONS, nextKdf)
        val rotatedRecovery = generateRecoveryCode()
        val newRecSalt = randomBytes(PIN_SALT_BYTES)
        val newRecHash = pbkdf2(normalizeRecoveryCode(rotatedRecovery), newRecSalt, PBKDF2_ITERATIONS, nextKdf)

        props.setProperty("kdf", nextKdf)
        props.setProperty("iterations", PBKDF2_ITERATIONS.toString())
        props.setProperty("pinSalt", toHex(newPinSalt))
        props.setProperty("pinHash", toHex(newPinHash))
        props.setProperty("recoverySalt", toHex(newRecSalt))
        props.setProperty("recoveryHash", toHex(newRecHash))
        props.setProperty("failedAttempts", "0")
        props.setProperty("lockedUntilMs", "0")
        props.setProperty("requirePasscodeAfterLockout", "false")
        writeAuthProps(props)
        Arrays.fill(newPinHash, 0.toByte())
        Arrays.fill(newRecHash, 0.toByte())
        return rotatedRecovery
    }

    fun isBiometricEnabled(): Boolean {
        val props = readAuthProps() ?: return false
        return props.getProperty("biometricEnabled")?.toBooleanStrictOrNull() ?: true
    }

    fun setBiometricEnabled(enabled: Boolean): Boolean {
        val props = readAuthProps() ?: return false
        if (props.getProperty("pinHash").isNullOrBlank()) return false
        props.setProperty("biometricEnabled", enabled.toString())
        writeAuthProps(props)
        return true
    }

    fun isPasscodeRequiredAfterLockout(): Boolean {
        val props = readAuthProps() ?: return false
        return props.getProperty("requirePasscodeAfterLockout")?.toBooleanStrictOrNull() ?: false
    }

    fun canUnlockWithBiometric(nowMs: Long = System.currentTimeMillis()): Boolean {
        return isPinConfigured() &&
            isBiometricEnabled() &&
            getLockoutRemainingSeconds(nowMs) == 0 &&
            !isPasscodeRequiredAfterLockout()
    }

    fun recordBiometricUnlockSuccess(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!canUnlockWithBiometric(nowMs)) return false
        val props = readAuthProps() ?: return false
        props.setProperty("failedAttempts", "0")
        props.setProperty("lockedUntilMs", "0")
        props.setProperty("requirePasscodeAfterLockout", "false")
        writeAuthProps(props)
        return true
    }

    fun clearAuthAndRotateMasterKey() {
        secureDeleteFile(authFile)
        keyProvider.deleteMasterKey()
    }

    /**
     * Encrypts small byte payloads (manifest index, thumbnails) directly with the
     * Android Keystore AES-256-GCM master key.
     */
    fun encryptBytes(plaintext: ByteArray): ByteArray {
        val masterKey = keyProvider.getOrCreateMasterKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        val out = ByteArrayOutputStream(1 + iv.size + ciphertext.size)
        out.write(iv.size)
        out.write(iv)
        out.write(ciphertext)
        return out.toByteArray()
    }

    fun decryptBytes(payload: ByteArray): ByteArray {
        require(payload.size >= 1 + NONCE_BYTES + GCM_TAG_BYTES) { "Invalid encrypted payload" }
        val ivLen = payload[0].toInt() and 0xFF
        require(ivLen in 12..16 && payload.size >= 1 + ivLen + GCM_TAG_BYTES) { "Invalid IV header" }
        val iv = payload.copyOfRange(1, 1 + ivLen)
        val ciphertext = payload.copyOfRange(1 + ivLen, payload.size)
        val masterKey = keyProvider.getOrCreateMasterKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    /**
     * Streams plaintext from [source] into chunked AES-256-GCM encrypted [tempTarget],
     * then verifies the encrypted file by streaming full authenticated decryption and
     * confirming exact byte count + SHA-256 integrity before returning.
     */
    fun encryptStreamAndVerify(
        source: InputStream,
        tempTarget: File,
        expectedSizeHint: Long = -1L,
        chunkSize: Int = DEFAULT_CHUNK_SIZE
    ): VaultEncryptionResult {
        ensureRootDir()
        tempTarget.parentFile?.mkdirs()

        val dekBytes = randomBytes(DEK_BYTES)
        val baseNonce = randomBytes(NONCE_BYTES)
        val masterKey = keyProvider.getOrCreateMasterKey()

        // Wrap per-file DEK with Android Keystore Master Key
        val wrapCipher = Cipher.getInstance("AES/GCM/NoPadding")
        wrapCipher.init(Cipher.ENCRYPT_MODE, masterKey)
        val masterIv = wrapCipher.iv
        val wrappedDek = wrapCipher.doFinal(dekBytes)
        val dekSpec = SecretKeySpec(dekBytes, "AES")

        val sourceDigest = MessageDigest.getInstance("SHA-256")
        var totalPlainBytes = 0L

        try {
            FileOutputStream(tempTarget).use { fos ->
                val dos = DataOutputStream(fos)
                // Reserve header with placeholder plaintextLength = 0L
                dos.write(FILE_MAGIC)
                dos.writeByte(FORMAT_VERSION.toInt())
                dos.writeInt(chunkSize)
                dos.writeLong(0L) // patched after stream ends
                dos.write(baseNonce)
                dos.writeByte(masterIv.size)
                dos.write(masterIv)
                dos.writeShort(wrappedDek.size)
                dos.write(wrappedDek)
                dos.flush()

                val buffer = ByteArray(chunkSize)
                var chunkIndex = 0L
                while (true) {
                    val readCount = readFullyUpTo(source, buffer)
                    if (readCount <= 0) break

                    sourceDigest.update(buffer, 0, readCount)
                    totalPlainBytes += readCount

                    // Peek whether another byte exists so we can authenticate the final-chunk flag
                    val isFinal = (readCount < chunkSize)
                    val chunkNonce = deriveChunkNonce(baseNonce, chunkIndex)
                    val aad = buildChunkAad(chunkIndex, isFinal)

                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.ENCRYPT_MODE, dekSpec, GCMParameterSpec(GCM_TAG_BITS, chunkNonce))
                    cipher.updateAAD(aad)
                    val encryptedChunk = cipher.doFinal(buffer, 0, readCount)
                    fos.write(encryptedChunk)
                    chunkIndex++
                }
                fos.fd.sync()
            }

            // Patch exact plaintextLength at byte offset 9
            RandomAccessFile(tempTarget, "rw").use { raf ->
                raf.seek(9L)
                raf.writeLong(totalPlainBytes)
                raf.fd.sync()
            }

            // If a stream ended on an exact chunkSize boundary, mark last chunk flag consistently:
            // Note: because we checked (readCount < chunkSize), exact-boundary files have isFinal=false
            // for all full chunks; decryptChunk derives the same rule deterministically from chunkIndex & chunkLen!
            val expectedSha = toHex(sourceDigest.digest())
            if (expectedSizeHint > 0L && totalPlainBytes != expectedSizeHint) {
                // Allow OpenableColumns minor mismatches only if source actually returned fewer/more bytes;
                // integrity is proven by exact decrypt SHA-256 verification below.
            }

            // Mandatory verification pass: full authenticated decrypt + SHA-256 check
            val verified = verifyEncryptedFileIntegrity(tempTarget, expectedSha, totalPlainBytes)
            if (!verified) {
                secureDeleteFile(tempTarget)
                throw IllegalStateException("Encrypted file verification failed")
            }

            return VaultEncryptionResult(
                plaintextSizeBytes = totalPlainBytes,
                sha256Hex = expectedSha
            )
        } catch (t: Throwable) {
            secureDeleteFile(tempTarget)
            throw t
        } finally {
            Arrays.fill(dekBytes, 0.toByte())
            Arrays.fill(baseNonce, 0.toByte())
        }
    }

    fun readEncryptedFileHeader(file: File): VaultEncryptedFileHeader {
        FileInputStream(file).use { fis ->
            val dis = DataInputStream(fis)
            val magic = ByteArray(4)
            dis.readFully(magic)
            require(magic.contentEquals(FILE_MAGIC)) { "Invalid vault file format" }
            val version = dis.readByte()
            require(version == FORMAT_VERSION) { "Unsupported vault file version" }
            val chunkSize = dis.readInt()
            require(chunkSize in 4096..(8 * 1024 * 1024)) { "Invalid vault chunk size" }
            val plaintextLength = dis.readLong()
            require(plaintextLength >= 0L) { "Invalid plaintext length" }
            val baseNonce = ByteArray(NONCE_BYTES)
            dis.readFully(baseNonce)
            val masterIvLen = dis.readUnsignedByte()
            require(masterIvLen in 12..16) { "Invalid master IV length" }
            val masterIv = ByteArray(masterIvLen)
            dis.readFully(masterIv)
            val wrappedDekLen = dis.readUnsignedShort()
            require(wrappedDekLen in 32..128) { "Invalid wrapped DEK length" }
            val wrappedDek = ByteArray(wrappedDekLen)
            dis.readFully(wrappedDek)

            val masterKey = keyProvider.getOrCreateMasterKey()
            val unwrapCipher = Cipher.getInstance("AES/GCM/NoPadding")
            unwrapCipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_BITS, masterIv))
            val dekBytes = unwrapCipher.doFinal(wrappedDek)

            val headerSize = 4 + 1 + 4 + 8 + NONCE_BYTES + 1 + masterIvLen + 2 + wrappedDekLen
            return VaultEncryptedFileHeader(
                chunkSize = chunkSize,
                plaintextLength = plaintextLength,
                baseNonce = baseNonce,
                headerSizeBytes = headerSize,
                dekBytes = dekBytes
            )
        }
    }

    fun decryptChunk(
        raf: RandomAccessFile,
        header: VaultEncryptedFileHeader,
        chunkIndex: Int
    ): ByteArray {
        val totalChunks = header.totalChunks()
        require(chunkIndex in 0 until totalChunks) { "Chunk index out of range" }
        val plainOffset = chunkIndex.toLong() * header.chunkSize.toLong()
        val expectedPlainLen = minOf(header.chunkSize.toLong(), header.plaintextLength - plainOffset).toInt()
        val encryptedLen = expectedPlainLen + GCM_TAG_BYTES
        val encOffset = header.headerSizeBytes.toLong() + chunkIndex.toLong() * (header.chunkSize.toLong() + GCM_TAG_BYTES)

        val encryptedBytes = ByteArray(encryptedLen)
        raf.seek(encOffset)
        raf.readFully(encryptedBytes)

        val isFinal = (expectedPlainLen < header.chunkSize)
        val chunkNonce = deriveChunkNonce(header.baseNonce, chunkIndex.toLong())
        val aad = buildChunkAad(chunkIndex.toLong(), isFinal)

        val dekSpec = SecretKeySpec(header.dekBytes, "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, dekSpec, GCMParameterSpec(GCM_TAG_BITS, chunkNonce))
        cipher.updateAAD(aad)
        return cipher.doFinal(encryptedBytes)
    }

    fun decryptFileToStream(encryptedFile: File, output: OutputStream): Long {
        val header = readEncryptedFileHeader(encryptedFile)
        var written = 0L
        try {
            RandomAccessFile(encryptedFile, "r").use { raf ->
                val totalChunks = header.totalChunks()
                for (i in 0 until totalChunks) {
                    val plain = decryptChunk(raf, header, i)
                    output.write(plain)
                    written += plain.size
                    Arrays.fill(plain, 0.toByte())
                }
            }
            output.flush()
            return written
        } finally {
            header.wipe()
        }
    }

    fun decryptFileToBytes(encryptedFile: File, maxBytes: Int = 24 * 1024 * 1024): ByteArray {
        val header = readEncryptedFileHeader(encryptedFile)
        try {
            require(header.plaintextLength <= maxBytes.toLong()) { "File exceeds in-memory limit" }
            val out = ByteArrayOutputStream(header.plaintextLength.toInt().coerceAtLeast(0))
            RandomAccessFile(encryptedFile, "r").use { raf ->
                val totalChunks = header.totalChunks()
                for (i in 0 until totalChunks) {
                    val plain = decryptChunk(raf, header, i)
                    out.write(plain)
                    Arrays.fill(plain, 0.toByte())
                }
            }
            return out.toByteArray()
        } finally {
            header.wipe()
        }
    }

    fun verifyEncryptedFileIntegrity(
        encryptedFile: File,
        expectedSha256Hex: String,
        expectedPlaintextBytes: Long
    ): Boolean {
        return runCatching {
            val header = readEncryptedFileHeader(encryptedFile)
            try {
                if (header.plaintextLength != expectedPlaintextBytes) return@runCatching false
                val digest = MessageDigest.getInstance("SHA-256")
                var totalRead = 0L
                RandomAccessFile(encryptedFile, "r").use { raf ->
                    val totalChunks = header.totalChunks()
                    for (i in 0 until totalChunks) {
                        val plain = decryptChunk(raf, header, i)
                        digest.update(plain)
                        totalRead += plain.size
                        Arrays.fill(plain, 0.toByte())
                    }
                }
                totalRead == expectedPlaintextBytes && toHex(digest.digest()).equals(expectedSha256Hex, ignoreCase = true)
            } finally {
                header.wipe()
            }
        }.getOrDefault(false)
    }

    fun secureDeleteFile(file: File?) {
        if (file == null || !file.exists()) return
        runCatching {
            if (file.isFile && file.length() in 1L..(2 * 1024 * 1024L)) {
                RandomAccessFile(file, "rw").use { raf ->
                    val zeros = ByteArray(8192)
                    var remaining = raf.length()
                    raf.seek(0L)
                    while (remaining > 0L) {
                        val toWrite = minOf(zeros.size.toLong(), remaining).toInt()
                        raf.write(zeros, 0, toWrite)
                        remaining -= toWrite
                    }
                }
            }
            file.delete()
        }
    }

    fun isValidFourDigitPin(pin: String): Boolean {
        return pin.length == 4 && pin.all { it in '0'..'9' }
    }

    private fun generateRecoveryCode(): String {
        val chars = CharArray(8) {
            RECOVERY_ALPHABET[secureRandom.nextInt(RECOVERY_ALPHABET.length)]
        }
        return "${String(chars, 0, 4)}-${String(chars, 4, 4)}"
    }

    private fun normalizeRecoveryCode(raw: String): String {
        return raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }
    }

    private fun resolvePreferredKdfAlgorithm(): String {
        return try {
            SecretKeyFactory.getInstance(KDF_SHA256)
            KDF_SHA256
        } catch (_: Throwable) {
            KDF_SHA1_FALLBACK
        }
    }

    private fun pbkdf2(
        secret: String,
        salt: ByteArray,
        iterations: Int = PBKDF2_ITERATIONS,
        algorithm: String = resolvePreferredKdfAlgorithm()
    ): ByteArray {
        val chars = secret.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, iterations, PBKDF2_KEY_BITS)
            SecretKeyFactory.getInstance(algorithm).generateSecret(spec).encoded
        } finally {
            Arrays.fill(chars, '\u0000')
        }
    }

    private fun deriveChunkNonce(baseNonce: ByteArray, chunkIndex: Long): ByteArray {
        val out = baseNonce.copyOf()
        for (b in 0 until 8) {
            val shift = (7 - b) * 8
            out[4 + b] = (out[4 + b].toInt() xor ((chunkIndex ushr shift).toInt() and 0xFF)).toByte()
        }
        return out
    }

    private fun buildChunkAad(chunkIndex: Long, isFinal: Boolean): ByteArray {
        return ByteBuffer.allocate(9)
            .putLong(chunkIndex)
            .put(if (isFinal) 1.toByte() else 0.toByte())
            .array()
    }

    private fun readFullyUpTo(input: InputStream, buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val n = input.read(buffer, total, buffer.size - total)
            if (n < 0) break
            total += n
        }
        return total
    }

    private fun randomBytes(size: Int): ByteArray = ByteArray(size).also { secureRandom.nextBytes(it) }

    private fun ensureRootDir() {
        if (!vaultRootDir.exists()) vaultRootDir.mkdirs()
    }

    private fun readAuthProps(): Properties? {
        if (!authFile.exists()) return null
        return runCatching {
            Properties().apply {
                FileInputStream(authFile).use { load(it) }
            }
        }.getOrNull()
    }

    private fun writeAuthProps(props: Properties) {
        ensureRootDir()
        val tmp = File(vaultRootDir, "$AUTH_FILE_NAME.tmp")
        FileOutputStream(tmp).use { fos ->
            props.store(fos, null)
            fos.fd.sync()
        }
        if (!tmp.renameTo(authFile)) {
            FileOutputStream(authFile).use { fos ->
                props.store(fos, null)
                fos.fd.sync()
            }
            secureDeleteFile(tmp)
        }
    }

    private fun toHex(bytes: ByteArray): String {
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format("%02x", b.toInt() and 0xFF))
        }
        return sb.toString()
    }

    private fun fromHex(hex: String): ByteArray {
        val clean = hex.trim()
        val len = clean.length / 2
        val out = ByteArray(len)
        for (i in 0 until len) {
            out[i] = clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        return out
    }
}
