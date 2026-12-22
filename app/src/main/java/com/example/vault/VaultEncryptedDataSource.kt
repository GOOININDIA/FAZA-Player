package com.example.vault

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceException
import androidx.media3.datasource.DataSpec
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Arrays

/**
 * In-memory streaming Media3 DataSource for encrypted Private Vault files (`vault://<itemId>`).
 * Decrypts AES-256-GCM chunks on demand with O(1) random-access seeking so videos and audio
 * play smoothly inside Private Vault without ever writing unencrypted media files to disk.
 */
@OptIn(UnstableApi::class)
class VaultEncryptedDataSource(
    private val blobsDir: File,
    private val securityManager: VaultSecurityManager
) : BaseDataSource(/* isNetwork = */ false) {

    companion object {
        const val SCHEME = "vault"
        private val SAFE_ID_REGEX = Regex("^[a-fA-F0-9\\-]{8,64}$")
        private val SAFE_EXT_REGEX = Regex("^[a-zA-Z0-9]{1,10}$")

        fun buildUri(itemId: String, extension: String = ""): Uri {
            val cleanExt = extension.trim().lowercase().takeIf { SAFE_EXT_REGEX.matches(it) }
            return if (cleanExt != null) {
                Uri.parse("$SCHEME://$itemId/media.$cleanExt")
            } else {
                Uri.parse("$SCHEME://$itemId")
            }
        }
    }

    class Factory(
        private val blobsDir: File,
        private val securityManager: VaultSecurityManager
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource = VaultEncryptedDataSource(blobsDir, securityManager)
    }

    private var currentUri: Uri? = null
    private var raf: RandomAccessFile? = null
    private var header: VaultEncryptedFileHeader? = null
    private var position: Long = 0L
    private var bytesRemaining: Long = 0L
    private var cachedChunkIndex: Int = -1
    private var cachedChunkPlaintext: ByteArray? = null
    private var opened: Boolean = false

    override fun open(dataSpec: DataSpec): Long {
        transferInitializing(dataSpec)
        val uri = dataSpec.uri
        if (!SCHEME.equals(uri.scheme, ignoreCase = true)) {
            throw IOException("Unsupported vault URI scheme")
        }
        val itemId = uri.host?.takeIf { SAFE_ID_REGEX.matches(it) }
            ?: throw IOException("Invalid vault item identifier")

        val canonicalBase = blobsDir.canonicalFile
        val encryptedFile = File(canonicalBase, "$itemId.fvlt").canonicalFile
        if (!encryptedFile.path.startsWith(canonicalBase.path + File.separator) || !encryptedFile.exists()) {
            throw IOException("Encrypted vault file not found")
        }

        try {
            val parsedHeader = securityManager.readEncryptedFileHeader(encryptedFile)
            val totalLen = parsedHeader.plaintextLength
            val startPos = dataSpec.position
            if (startPos < 0L || startPos > totalLen) {
                parsedHeader.wipe()
                throw DataSourceException(PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE)
            }

            header = parsedHeader
            raf = RandomAccessFile(encryptedFile, "r")
            currentUri = uri
            position = startPos
            val available = totalLen - startPos
            bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                minOf(dataSpec.length, available)
            } else {
                available
            }
            opened = true
            transferStarted(dataSpec)
            return bytesRemaining
        } catch (t: Throwable) {
            close()
            if (t is IOException) throw t
            throw IOException("Failed to open encrypted vault media", t)
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining <= 0L) return C.RESULT_END_OF_INPUT

        val hdr = header ?: return C.RESULT_END_OF_INPUT
        val file = raf ?: return C.RESULT_END_OF_INPUT

        val chunkSize = hdr.chunkSize
        val targetChunkIndex = (position / chunkSize.toLong()).toInt()
        val offsetInChunk = (position % chunkSize.toLong()).toInt()

        val existingCached = cachedChunkPlaintext
        val plainChunk = if (cachedChunkIndex == targetChunkIndex && existingCached != null) {
            existingCached
        } else {
            cachedChunkPlaintext?.let { Arrays.fill(it, 0.toByte()) }
            val decrypted = try {
                securityManager.decryptChunk(file, hdr, targetChunkIndex)
            } catch (t: Throwable) {
                throw IOException("Encrypted media chunk verification failed", t)
            }
            cachedChunkIndex = targetChunkIndex
            cachedChunkPlaintext = decrypted
            decrypted
        }

        val availableInChunk = plainChunk.size - offsetInChunk
        if (availableInChunk <= 0) return C.RESULT_END_OF_INPUT

        val toCopy = minOf(length.toLong(), bytesRemaining, availableInChunk.toLong()).toInt()
        System.arraycopy(plainChunk, offsetInChunk, buffer, offset, toCopy)
        position += toCopy
        bytesRemaining -= toCopy
        bytesTransferred(toCopy)
        return toCopy
    }

    override fun getUri(): Uri? = currentUri

    override fun close() {
        currentUri = null
        cachedChunkIndex = -1
        cachedChunkPlaintext?.let { Arrays.fill(it, 0.toByte()) }
        cachedChunkPlaintext = null
        header?.wipe()
        header = null
        runCatching { raf?.close() }
        raf = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}
