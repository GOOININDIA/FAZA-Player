package com.example.transfer

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Multi-threaded high-speed offline HTTP/1.1 LAN server for FAZA TRANSFER.
 * Streams multi-GB videos, photos, APKs, audio, and arbitrary files directly over local Wi-Fi
 * or Mobile Hotspot using 256 KB buffers and tuned 512 KB TCP windows with zero RAM bloat.
 */
class FazaTransferServer(
    private val context: Context,
    private val getQueueItems: () -> List<TransferQueueItem>,
    private val onStatsChanged: (activeConnections: Int, totalBytesServed: Long, speedBytesPerSec: Long) -> Unit,
    private val onProgressUpdate: (TransferProgressItem) -> Unit
) {
    private var scope: CoroutineScope? = null
    private var acceptJob: Job? = null
    private var serverSocket: ServerSocket? = null

    private val activeConnections = AtomicInteger(0)
    private val totalBytesServed = AtomicLong(0L)

    @Volatile
    var currentPin: String = ""
        private set

    @Volatile
    var currentDeviceName: String = "FAZA Device"
        private set

    @Volatile
    var boundPort: Int = TransferNetworkUtils.DEFAULT_PORT
        private set

    fun start(deviceName: String, pin: String): Result<Pair<String, Int>> {
        stop()
        return runCatching {
            currentDeviceName = deviceName.ifBlank { Build.MODEL ?: "FAZA Device" }
            currentPin = pin

            val sock = openFastServerSocket()
            serverSocket = sock
            boundPort = sock.localPort
            activeConnections.set(0)
            totalBytesServed.set(0L)

            val hostIp = TransferNetworkUtils.resolveLocalLanIp()
            val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            scope = newScope

            acceptJob = newScope.launch {
                while (isActive && !sock.isClosed) {
                    val client = try {
                        sock.accept()
                    } catch (_: Exception) {
                        break
                    }
                    newScope.launch {
                        handleClient(client)
                    }
                }
            }
            hostIp to boundPort
        }
    }

    fun stop() {
        runCatching { serverSocket?.close() }
        serverSocket = null
        acceptJob?.cancel()
        acceptJob = null
        scope?.cancel()
        scope = null
        activeConnections.set(0)
        onStatsChanged(0, totalBytesServed.get(), 0L)
    }

    private fun openFastServerSocket(): ServerSocket {
        for (candidatePort in TransferNetworkUtils.DEFAULT_PORT..(TransferNetworkUtils.DEFAULT_PORT + 15)) {
            try {
                return ServerSocket().apply {
                    reuseAddress = true
                    receiveBufferSize = TransferNetworkUtils.SOCKET_BUFFER_SIZE
                    bind(InetSocketAddress("0.0.0.0", candidatePort), 64)
                }
            } catch (_: Exception) {
                // Try next port
            }
        }
        return ServerSocket().apply {
            reuseAddress = true
            receiveBufferSize = TransferNetworkUtils.SOCKET_BUFFER_SIZE
            bind(InetSocketAddress("0.0.0.0", 0), 64)
        }
    }

    private fun handleClient(socket: Socket) {
        val active = activeConnections.incrementAndGet()
        onStatsChanged(active, totalBytesServed.get(), 0L)
        try {
            socket.tcpNoDelay = true
            socket.sendBufferSize = TransferNetworkUtils.SOCKET_BUFFER_SIZE
            socket.receiveBufferSize = TransferNetworkUtils.SOCKET_BUFFER_SIZE
            socket.soTimeout = 30_000

            val input = BufferedInputStream(socket.getInputStream(), TransferNetworkUtils.STREAM_BUFFER_SIZE)
            val output = BufferedOutputStream(socket.getOutputStream(), TransferNetworkUtils.STREAM_BUFFER_SIZE)

            val requestLine = readHttpLine(input) ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val fullTarget = parts[1]

            val headers = mutableMapOf<String, String>()
            while (true) {
                val line = readHttpLine(input) ?: break
                if (line.isEmpty()) break
                val idx = line.indexOf(':')
                if (idx > 0) {
                    val key = line.substring(0, idx).trim().lowercase()
                    val value = line.substring(idx + 1).trim()
                    headers[key] = value
                }
            }

            val qIndex = fullTarget.indexOf('?')
            val path = if (qIndex >= 0) fullTarget.substring(0, qIndex) else fullTarget
            val queryParams = parseQueryParams(if (qIndex >= 0) fullTarget.substring(qIndex + 1) else "")
            val suppliedPin = queryParams["pin"] ?: headers["x-faza-pin"].orEmpty()

            if (path == "/api/ping") {
                writeJsonResponse(output, 200, "OK", JSONObject().put("status", "ok").toString())
                return
            }

            if (path == "/" || path == "/index.html") {
                val authorized = suppliedPin == currentPin
                val html = if (authorized) {
                    buildWebPortalHtml(currentDeviceName, currentPin, getQueueItems())
                } else {
                    buildPinGateHtml(currentDeviceName, invalidAttempt = suppliedPin.isNotEmpty())
                }
                writeHtmlResponse(output, 200, "OK", html)
                return
            }

            if (suppliedPin != currentPin) {
                writeJsonResponse(
                    output,
                    403,
                    "Forbidden",
                    JSONObject().put("error", "Invalid session PIN").toString()
                )
                return
            }

            when {
                method == "GET" && path == "/api/info" -> {
                    val items = getQueueItems()
                    val array = JSONArray()
                    items.forEach { item ->
                        array.put(
                            JSONObject()
                                .put("id", item.id)
                                .put("name", item.name)
                                .put("size", item.sizeBytes)
                                .put("mime", item.mimeType)
                                .put("category", item.category.name)
                        )
                    }
                    val body = JSONObject()
                        .put("deviceName", currentDeviceName)
                        .put("port", boundPort)
                        .put("items", array)
                        .toString()
                    writeJsonResponse(output, 200, "OK", body)
                }

                (method == "GET" || method == "HEAD") && path.startsWith("/file/") -> {
                    val requestedId = path.removePrefix("/file/").substringBefore('/')
                    val item = getQueueItems().firstOrNull { it.id == requestedId }
                    if (item == null) {
                        writeJsonResponse(
                            output,
                            404,
                            "Not Found",
                            JSONObject().put("error", "File not found").toString()
                        )
                        return
                    }
                    serveQueuedFile(
                        item = item,
                        headOnly = method == "HEAD",
                        rangeHeader = headers["range"],
                        output = output
                    )
                }

                method == "POST" && (path == "/api/upload" || path == "/upload") -> {
                    val contentLength = headers["content-length"]?.toLongOrNull() ?: -1L
                    val rawName = queryParams["name"] ?: headers["x-file-name"] ?: "received_file"
                    val mime = queryParams["mime"] ?: headers["x-file-mime"] ?: "application/octet-stream"
                    receiveUploadedFile(
                        rawName = rawName,
                        mimeType = mime,
                        contentLength = contentLength,
                        input = input,
                        output = output
                    )
                }

                else -> {
                    writeJsonResponse(
                        output,
                        404,
                        "Not Found",
                        JSONObject().put("error", "Unknown endpoint").toString()
                    )
                }
            }
        } catch (_: Exception) {
            // Client closed connection or timed out
        } finally {
            runCatching { socket.close() }
            val remaining = activeConnections.decrementAndGet().coerceAtLeast(0)
            onStatsChanged(remaining, totalBytesServed.get(), 0L)
        }
    }

    private fun serveQueuedFile(
        item: TransferQueueItem,
        headOnly: Boolean,
        rangeHeader: String?,
        output: BufferedOutputStream
    ) {
        val sourceStream = openItemInputStream(item)
        if (sourceStream == null) {
            writeJsonResponse(
                output,
                404,
                "Not Found",
                JSONObject().put("error", "Unable to read local file").toString()
            )
            return
        }

        val totalSize = resolveActualSize(item)
        var startByte = 0L
        var endByte = if (totalSize > 0L) totalSize - 1L else -1L
        var isPartial = false

        if (!rangeHeader.isNullOrBlank() && rangeHeader.startsWith("bytes=") && totalSize > 0L) {
            val spec = rangeHeader.removePrefix("bytes=").substringBefore(',').trim()
            val dash = spec.indexOf('-')
            if (dash >= 0) {
                val startStr = spec.substring(0, dash).trim()
                val endStr = spec.substring(dash + 1).trim()
                val parsedStart = startStr.toLongOrNull()
                val parsedEnd = endStr.toLongOrNull()
                if (parsedStart != null && parsedStart in 0L until totalSize) {
                    startByte = parsedStart
                    endByte = parsedEnd?.coerceIn(startByte, totalSize - 1L) ?: (totalSize - 1L)
                    isPartial = true
                }
            }
        }

        val contentLength = if (totalSize > 0L && endByte >= startByte) {
            (endByte - startByte + 1L)
        } else {
            totalSize
        }

        val transferId = "send_${item.id}_${UUID.randomUUID().toString().take(6)}"
        val safeFileName = TransferNetworkUtils.sanitizeFileName(item.name)
        val encodedName = URLEncoder.encode(safeFileName, "UTF-8").replace("+", "%20")

        sourceStream.use { rawIn ->
            if (startByte > 0L) {
                skipFully(rawIn, startByte)
            }

            val headerBuilder = StringBuilder()
            if (isPartial) {
                headerBuilder.append("HTTP/1.1 206 Partial Content\r\n")
                headerBuilder.append("Content-Range: bytes $startByte-$endByte/$totalSize\r\n")
            } else {
                headerBuilder.append("HTTP/1.1 200 OK\r\n")
            }
            headerBuilder.append("Content-Type: ${item.mimeType.ifBlank { "application/octet-stream" }}\r\n")
            if (contentLength >= 0L) {
                headerBuilder.append("Content-Length: $contentLength\r\n")
            }
            headerBuilder.append("Content-Disposition: attachment; filename=\"$safeFileName\"; filename*=UTF-8''$encodedName\r\n")
            headerBuilder.append("Accept-Ranges: bytes\r\n")
            headerBuilder.append("Cache-Control: no-store\r\n")
            headerBuilder.append("Connection: close\r\n\r\n")

            output.write(headerBuilder.toString().toByteArray(Charsets.UTF_8))
            output.flush()
            if (headOnly) return

            onProgressUpdate(
                TransferProgressItem(
                    id = transferId,
                    fileName = item.name,
                    category = item.category,
                    bytesTransferred = 0L,
                    totalBytes = contentLength.coerceAtLeast(0L),
                    speedBytesPerSec = 0L,
                    direction = TransferDirection.SEND,
                    status = TransferStatus.TRANSFERRING
                )
            )

            val buffer = ByteArray(TransferNetworkUtils.STREAM_BUFFER_SIZE)
            var sentBytes = 0L
            var remaining = if (contentLength > 0L) contentLength else Long.MAX_VALUE
            val startedMs = System.currentTimeMillis()
            var lastReportMs = startedMs

            try {
                while (remaining > 0L) {
                    val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                    val read = rawIn.read(buffer, 0, toRead)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    sentBytes += read
                    if (contentLength > 0L) remaining -= read
                    val totalServed = totalBytesServed.addAndGet(read.toLong())

                    val now = System.currentTimeMillis()
                    if (now - lastReportMs >= 200L) {
                        val elapsedSec = ((now - startedMs).coerceAtLeast(1L)) / 1000.0
                        val speed = (sentBytes / elapsedSec).toLong()
                        onStatsChanged(activeConnections.get(), totalServed, speed)
                        onProgressUpdate(
                            TransferProgressItem(
                                id = transferId,
                                fileName = item.name,
                                category = item.category,
                                bytesTransferred = sentBytes,
                                totalBytes = contentLength.coerceAtLeast(sentBytes),
                                speedBytesPerSec = speed,
                                direction = TransferDirection.SEND,
                                status = TransferStatus.TRANSFERRING
                            )
                        )
                        lastReportMs = now
                    }
                }
                output.flush()
                val elapsedSec = ((System.currentTimeMillis() - startedMs).coerceAtLeast(1L)) / 1000.0
                val finalSpeed = (sentBytes / elapsedSec).toLong()
                onProgressUpdate(
                    TransferProgressItem(
                        id = transferId,
                        fileName = item.name,
                        category = item.category,
                        bytesTransferred = sentBytes,
                        totalBytes = contentLength.coerceAtLeast(sentBytes),
                        speedBytesPerSec = finalSpeed,
                        direction = TransferDirection.SEND,
                        status = TransferStatus.COMPLETED
                    )
                )
            } catch (e: Exception) {
                onProgressUpdate(
                    TransferProgressItem(
                        id = transferId,
                        fileName = item.name,
                        category = item.category,
                        bytesTransferred = sentBytes,
                        totalBytes = contentLength.coerceAtLeast(sentBytes),
                        speedBytesPerSec = 0L,
                        direction = TransferDirection.SEND,
                        status = TransferStatus.FAILED,
                        errorMessage = e.message ?: "Connection interrupted"
                    )
                )
            }
        }
    }

    private fun receiveUploadedFile(
        rawName: String,
        mimeType: String,
        contentLength: Long,
        input: BufferedInputStream,
        output: BufferedOutputStream
    ) {
        if (contentLength <= 0L) {
            writeJsonResponse(
                output,
                400,
                "Bad Request",
                JSONObject().put("error", "Missing or invalid Content-Length").toString()
            )
            return
        }

        val safeName = TransferNetworkUtils.sanitizeFileName(rawName, "received_file")
        val category = TransferNetworkUtils.inferCategory(safeName, mimeType)
        val transferId = "recv_${UUID.randomUUID().toString().take(8)}"

        val target = openDownloadOutput(context, safeName, mimeType)
        if (target == null) {
            writeJsonResponse(
                output,
                500,
                "Internal Server Error",
                JSONObject().put("error", "Could not open Downloads/FAZA Transfer destination").toString()
            )
            return
        }

        val startedMs = System.currentTimeMillis()
        var lastReportMs = startedMs
        var receivedBytes = 0L

        onProgressUpdate(
            TransferProgressItem(
                id = transferId,
                fileName = safeName,
                category = category,
                bytesTransferred = 0L,
                totalBytes = contentLength,
                speedBytesPerSec = 0L,
                direction = TransferDirection.RECEIVE,
                status = TransferStatus.TRANSFERRING,
                savedLocationLabel = target.displayLocation
            )
        )

        try {
            target.outputStream.use { destOut ->
                val buffer = ByteArray(TransferNetworkUtils.STREAM_BUFFER_SIZE)
                var remaining = contentLength
                while (remaining > 0L) {
                    val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                    val read = input.read(buffer, 0, toRead)
                    if (read <= 0) break
                    destOut.write(buffer, 0, read)
                    receivedBytes += read
                    remaining -= read

                    val now = System.currentTimeMillis()
                    if (now - lastReportMs >= 200L) {
                        val elapsedSec = ((now - startedMs).coerceAtLeast(1L)) / 1000.0
                        val speed = (receivedBytes / elapsedSec).toLong()
                        onProgressUpdate(
                            TransferProgressItem(
                                id = transferId,
                                fileName = safeName,
                                category = category,
                                bytesTransferred = receivedBytes,
                                totalBytes = contentLength,
                                speedBytesPerSec = speed,
                                direction = TransferDirection.RECEIVE,
                                status = TransferStatus.TRANSFERRING,
                                savedLocationLabel = target.displayLocation
                            )
                        )
                        lastReportMs = now
                    }
                }
                destOut.flush()
            }
            target.onComplete()
            val elapsedSec = ((System.currentTimeMillis() - startedMs).coerceAtLeast(1L)) / 1000.0
            val finalSpeed = (receivedBytes / elapsedSec).toLong()
            onProgressUpdate(
                TransferProgressItem(
                    id = transferId,
                    fileName = safeName,
                    category = category,
                    bytesTransferred = receivedBytes,
                    totalBytes = contentLength,
                    speedBytesPerSec = finalSpeed,
                    direction = TransferDirection.RECEIVE,
                    status = TransferStatus.COMPLETED,
                    savedLocationLabel = target.displayLocation
                )
            )
            writeJsonResponse(
                output,
                200,
                "OK",
                JSONObject()
                    .put("status", "saved")
                    .put("fileName", safeName)
                    .put("bytes", receivedBytes)
                    .toString()
            )
        } catch (e: Exception) {
            target.onAbort()
            onProgressUpdate(
                TransferProgressItem(
                    id = transferId,
                    fileName = safeName,
                    category = category,
                    bytesTransferred = receivedBytes,
                    totalBytes = contentLength,
                    speedBytesPerSec = 0L,
                    direction = TransferDirection.RECEIVE,
                    status = TransferStatus.FAILED,
                    errorMessage = e.message ?: "Receive failed"
                )
            )
            runCatching {
                writeJsonResponse(
                    output,
                    500,
                    "Internal Server Error",
                    JSONObject().put("error", e.message ?: "Upload failed").toString()
                )
            }
        }
    }

    private fun openItemInputStream(item: TransferQueueItem): InputStream? {
        return try {
            when {
                !item.filePath.isNullOrBlank() -> {
                    val file = File(item.filePath)
                    if (file.exists() && file.canRead()) FileInputStream(file) else null
                }
                !item.uriString.isNullOrBlank() -> {
                    context.contentResolver.openInputStream(Uri.parse(item.uriString))
                }
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveActualSize(item: TransferQueueItem): Long {
        if (!item.filePath.isNullOrBlank()) {
            val file = File(item.filePath)
            if (file.exists()) return file.length()
        }
        if (item.sizeBytes > 0L) return item.sizeBytes
        if (!item.uriString.isNullOrBlank()) {
            runCatching {
                context.contentResolver.openAssetFileDescriptor(Uri.parse(item.uriString), "r")?.use { afd ->
                    if (afd.length >= 0L) return afd.length
                }
            }
        }
        return -1L
    }

    private fun skipFully(stream: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val discard = ByteArray(8192)
        while (remaining > 0L) {
            val skipped = stream.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                val read = stream.read(discard, 0, minOf(discard.size.toLong(), remaining).toInt())
                if (read <= 0) break
                remaining -= read
            }
        }
    }

    private fun writeJsonResponse(output: BufferedOutputStream, code: Int, reason: String, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val headers = "HTTP/1.1 $code $reason\r\n" +
            "Content-Type: application/json; charset=utf-8\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Connection: close\r\n\r\n"
        output.write(headers.toByteArray(Charsets.UTF_8))
        output.write(bytes)
        output.flush()
    }

    private fun writeHtmlResponse(output: BufferedOutputStream, code: Int, reason: String, html: String) {
        val bytes = html.toByteArray(Charsets.UTF_8)
        val headers = "HTTP/1.1 $code $reason\r\n" +
            "Content-Type: text/html; charset=utf-8\r\n" +
            "Content-Length: ${bytes.size}\r\n" +
            "Cache-Control: no-store\r\n" +
            "Connection: close\r\n\r\n"
        output.write(headers.toByteArray(Charsets.UTF_8))
        output.write(bytes)
        output.flush()
    }

    private fun readHttpLine(input: InputStream): String? {
        val sb = StringBuilder()
        var prev = -1
        while (true) {
            val b = input.read()
            if (b == -1) {
                return if (sb.isEmpty()) null else sb.toString()
            }
            if (b == '\n'.code) {
                if (prev == '\r'.code && sb.isNotEmpty()) {
                    sb.deleteCharAt(sb.length - 1)
                }
                return sb.toString()
            }
            if (sb.length < 8192) {
                sb.append(b.toChar())
            }
            prev = b
        }
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        query.split('&').forEach { pair ->
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val k = runCatching { URLDecoder.decode(pair.substring(0, eq), "UTF-8") }.getOrDefault(pair.substring(0, eq))
                val v = runCatching { URLDecoder.decode(pair.substring(eq + 1), "UTF-8") }.getOrDefault(pair.substring(eq + 1))
                map[k] = v
            }
        }
        return map
    }

    private fun escapeHtml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    private fun buildPinGateHtml(deviceName: String, invalidAttempt: Boolean): String {
        val safeDevice = escapeHtml(deviceName)
        val errHtml = if (invalidAttempt) {
            "<p style='color:#fb7185;font-size:13px;margin:8px 0 0'>Incorrect 4-digit PIN. Please check FAZA TRANSFER on the sender device.</p>"
        } else {
            ""
        }
        return """
            <!doctype html>
            <html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>FAZA TRANSFER</title>
            <style>
            body{margin:0;background:#0b0f17;color:#f4f6fb;font-family:system-ui,-apple-system,sans-serif;display:flex;min-height:100vh;align-items:center;justify-content:center;padding:20px;box-sizing:border-box}
            .card{width:100%;max-width:380px;background:#151b26;border:1px solid #263145;border-radius:22px;padding:26px;text-align:center}
            h1{margin:0 0 6px;font-size:22px;letter-spacing:.4px}
            p{margin:0 0 18px;color:#9aa6bc;font-size:14px}
            input{width:100%;padding:14px;border-radius:14px;border:1px solid #32405a;background:#0d121c;color:#fff;font-size:22px;text-align:center;letter-spacing:8px;box-sizing:border-box}
            button{margin-top:14px;width:100%;padding:14px;border:none;border-radius:14px;background:#e11d48;color:#fff;font-size:15px;font-weight:700;cursor:pointer}
            </style></head><body>
            <div class="card">
              <h1>FAZA TRANSFER</h1>
              <p>Connect offline to <b>$safeDevice</b></p>
              <form method="GET" action="/">
                <input name="pin" type="tel" maxlength="4" placeholder="PIN" autofocus required />
                <button type="submit">Connect Fast Server</button>
              </form>
              $errHtml
            </div></body></html>
        """.trimIndent()
    }

    private fun buildWebPortalHtml(deviceName: String, pin: String, items: List<TransferQueueItem>): String {
        val safeDevice = escapeHtml(deviceName)
        val safePin = escapeHtml(pin)
        val rowsHtml = if (items.isEmpty()) {
            "<div class='empty'>No files queued on sender yet. You can upload files below straight to $safeDevice!</div>"
        } else {
            items.joinToString("\n") { item ->
                val safeName = escapeHtml(item.name)
                val safeCat = escapeHtml(item.category.label)
                val sizeLabel = formatBytesSimple(item.sizeBytes)
                """
                <div class="item">
                  <div class="meta">
                    <span class="tag">$safeCat</span>
                    <div class="name">$safeName</div>
                    <div class="sub">$sizeLabel</div>
                  </div>
                  <a class="dl" href="/file/${escapeHtml(item.id)}?pin=$safePin">Download</a>
                </div>
                """.trimIndent()
            }
        }
        return """
            <!doctype html>
            <html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
            <title>FAZA TRANSFER · $safeDevice</title>
            <style>
            body{margin:0;background:#0b0f17;color:#f4f6fb;font-family:system-ui,-apple-system,sans-serif;padding:20px}
            .wrap{max-width:720px;margin:0 auto}
            .hero{background:#151b26;border:1px solid #263145;border-radius:20px;padding:20px;margin-bottom:16px}
            .badge{display:inline-block;background:#e11d4826;color:#fb7185;border:1px solid #e11d4866;padding:4px 10px;border-radius:999px;font-size:12px;font-weight:700}
            h1{margin:10px 0 4px;font-size:24px}
            .muted{color:#9aa6bc;font-size:13px;margin:0}
            .card{background:#151b26;border:1px solid #263145;border-radius:18px;padding:16px;margin-bottom:16px}
            .item{display:flex;align-items:center;justify-content:space-between;gap:12px;padding:12px 0;border-bottom:1px solid #222c3d}
            .item:last-child{border-bottom:none}
            .meta{min-width:0;flex:1}
            .tag{display:inline-block;font-size:11px;font-weight:700;padding:2px 8px;border-radius:999px;background:#222c3d;color:#cbd5e1;margin-bottom:4px}
            .name{font-weight:600;word-break:break-word}
            .sub{font-size:12px;color:#9aa6bc;margin-top:2px}
            .dl{background:#e11d48;color:#fff;text-decoration:none;padding:10px 16px;border-radius:12px;font-weight:700;font-size:13px;white-space:nowrap}
            .empty{color:#9aa6bc;padding:14px 4px;font-size:14px}
            .upBtn{background:#2563eb;color:#fff;border:none;padding:12px 18px;border-radius:12px;font-weight:700;cursor:pointer;margin-top:10px}
            #status{margin-top:10px;font-size:13px;color:#34d399}
            </style></head><body>
            <div class="wrap">
              <div class="hero">
                <span class="badge">OFFLINE HIGH-SPEED LAN SERVER</span>
                <h1>FAZA TRANSFER</h1>
                <p class="muted">Connected to $safeDevice · ${items.size} file(s) ready</p>
              </div>
              <div class="card">
                <h3 style="margin:0 0 8px">Available Files</h3>
                $rowsHtml
              </div>
              <div class="card">
                <h3 style="margin:0 0 8px">Send Files to $safeDevice</h3>
                <p class="muted" style="margin-bottom:10px">Videos, photos, APKs &amp; any files saved directly into Downloads/FAZA Transfer.</p>
                <input id="picker" type="file" multiple style="color:#cbd5e1" />
                <br><button class="upBtn" onclick="uploadFiles()">Upload Fast</button>
                <div id="status"></div>
              </div>
            </div>
            <script>
            async function uploadFiles(){
              const files = document.getElementById('picker').files;
              const st = document.getElementById('status');
              if(!files.length){ st.textContent='Please pick at least one file.'; return; }
              for(let i=0;i<files.length;i++){
                const f = files[i];
                st.textContent = 'Sending ' + (i+1) + '/' + files.length + ': ' + f.name + '...';
                const url = '/api/upload?pin=$safePin&name=' + encodeURIComponent(f.name) + '&mime=' + encodeURIComponent(f.type || 'application/octet-stream');
                const res = await fetch(url, { method:'POST', body:f });
                if(!res.ok){ st.textContent = 'Failed sending ' + f.name; return; }
              }
              st.textContent = 'Sent ' + files.length + ' file(s) at full LAN speed!';
            }
            </script></body></html>
        """.trimIndent()
    }

    private fun formatBytesSimple(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(java.util.Locale.US, "%.1f MB", mb)
        return String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
    }

    companion object {
        internal data class DownloadDestination(
            val outputStream: OutputStream,
            val displayLocation: String,
            val onComplete: () -> Unit,
            val onAbort: () -> Unit
        )

        /**
         * Opens a zero-permission destination inside Downloads/FAZA Transfer using MediaStore (API 29+)
         * or app external Downloads directory (API 24-28).
         */
        internal fun openDownloadOutput(
            context: Context,
            fileName: String,
            mimeType: String
        ): DownloadDestination? {
            val safeName = TransferNetworkUtils.sanitizeFileName(fileName)
            val resolvedMime = mimeType.ifBlank { "application/octet-stream" }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/FAZA Transfer")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
                val rawOut = resolver.openOutputStream(uri) ?: run {
                    resolver.delete(uri, null, null)
                    return null
                }
                return DownloadDestination(
                    outputStream = BufferedOutputStream(rawOut, TransferNetworkUtils.STREAM_BUFFER_SIZE),
                    displayLocation = "Downloads/FAZA Transfer/$safeName",
                    onComplete = {
                        val doneValues = ContentValues().apply {
                            put(MediaStore.Downloads.IS_PENDING, 0)
                        }
                        runCatching { resolver.update(uri, doneValues, null, null) }
                    },
                    onAbort = {
                        runCatching { resolver.delete(uri, null, null) }
                    }
                )
            } else {
                val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                    ?: context.filesDir
                val folder = File(baseDir, "FAZA Transfer").apply { mkdirs() }
                var outFile = File(folder, safeName)
                var suffix = 1
                val baseName = safeName.substringBeforeLast('.', safeName)
                val ext = safeName.substringAfterLast('.', "")
                while (outFile.exists() && suffix < 1000) {
                    val candidate = if (ext.isNotEmpty() && ext != safeName) {
                        "${baseName}_$suffix.$ext"
                    } else {
                        "${baseName}_$suffix"
                    }
                    outFile = File(folder, candidate)
                    suffix++
                }
                val rawOut = FileOutputStream(outFile)
                return DownloadDestination(
                    outputStream = BufferedOutputStream(rawOut, TransferNetworkUtils.STREAM_BUFFER_SIZE),
                    displayLocation = "FAZA Transfer/${outFile.name}",
                    onComplete = {},
                    onAbort = { runCatching { outFile.delete() } }
                )
            }
        }
    }
}
