package com.example.transfer

import android.content.Context
import android.net.Uri
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.util.UUID

/**
 * High-speed raw TCP socket client & zero-config offline LAN peer discovery (UDP + NSD)
 * for FAZA TRANSFER. Connects strictly to private local Wi-Fi / Hotspot LAN addresses.
 */
class FazaTransferClient(private val context: Context) {

    private var beaconScope: CoroutineScope? = null
    private var beaconJob: Job? = null
    private var discoveryScope: CoroutineScope? = null
    private var discoveryJob: Job? = null
    private var nsdRegistrationListener: NsdManager.RegistrationListener? = null
    private var nsdDiscoveryListener: NsdManager.DiscoveryListener? = null

    fun startServerBroadcast(
        deviceName: String,
        hostIp: String,
        port: Int,
        pin: String,
        getQueueSnapshot: () -> Pair<Int, Long>
    ) {
        stopServerBroadcast()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        beaconScope = scope

        // Register NSD mDNS service for reliable local discovery
        runCatching {
            val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
            if (nsd != null) {
                val info = NsdServiceInfo().apply {
                    serviceName = "FAZA-${deviceName.take(18)}"
                    serviceType = TransferNetworkUtils.NSD_SERVICE_TYPE
                    this.port = port
                }
                val listener = object : NsdManager.RegistrationListener {
                    override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
                    override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                    override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
                    override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                }
                nsdRegistrationListener = listener
                nsd.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
            }
        }

        // Periodic lightweight UDP LAN beacon (works on Wi-Fi routers & mobile hotspots)
        beaconJob = scope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket().apply {
                    broadcast = true
                }
                val broadcastAddr = InetAddress.getByName("255.255.255.255")
                val subnetBroadcast = computeSubnetBroadcast(hostIp)
                while (isActive) {
                    val (count, totalBytes) = getQueueSnapshot()
                    val payload = JSONObject()
                        .put("magic", "FAZA_TRANSFER_V1")
                        .put("deviceName", deviceName)
                        .put("host", hostIp)
                        .put("port", port)
                        .put("pin", pin)
                        .put("fileCount", count)
                        .put("totalBytes", totalBytes)
                        .toString()
                        .toByteArray(Charsets.UTF_8)

                    runCatching {
                        socket.send(
                            DatagramPacket(
                                payload,
                                payload.size,
                                broadcastAddr,
                                TransferNetworkUtils.DISCOVERY_UDP_PORT
                            )
                        )
                    }
                    if (subnetBroadcast != null && subnetBroadcast != broadcastAddr) {
                        runCatching {
                            socket.send(
                                DatagramPacket(
                                    payload,
                                    payload.size,
                                    subnetBroadcast,
                                    TransferNetworkUtils.DISCOVERY_UDP_PORT
                                )
                            )
                        }
                    }
                    delay(1500L)
                }
            } catch (_: Exception) {
                // Ignore if broadcast socket unavailable
            } finally {
                runCatching { socket?.close() }
            }
        }
    }

    fun stopServerBroadcast() {
        beaconJob?.cancel()
        beaconJob = null
        beaconScope?.cancel()
        beaconScope = null
        val listener = nsdRegistrationListener
        nsdRegistrationListener = null
        if (listener != null) {
            runCatching {
                val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
                nsd?.unregisterService(listener)
            }
        }
    }

    fun startPeerDiscovery(
        localIpProvider: () -> String,
        onPeerDiscovered: (DiscoveredTransferPeer) -> Unit
    ) {
        stopPeerDiscovery()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        discoveryScope = scope

        discoveryJob = scope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    soTimeout = 1500
                    bind(InetSocketAddress(TransferNetworkUtils.DISCOVERY_UDP_PORT))
                }
                val buf = ByteArray(2048)
                while (isActive) {
                    val packet = DatagramPacket(buf, buf.size)
                    try {
                        socket.receive(packet)
                        val text = String(packet.data, 0, packet.length, Charsets.UTF_8)
                        val json = JSONObject(text)
                        if (json.optString("magic") == "FAZA_TRANSFER_V1") {
                            val host = json.optString("host").ifBlank {
                                packet.address?.hostAddress.orEmpty()
                            }
                            val port = json.optInt("port", TransferNetworkUtils.DEFAULT_PORT)
                            if (TransferNetworkUtils.isPrivateLanIp(host) && host != localIpProvider()) {
                                onPeerDiscovered(
                                    DiscoveredTransferPeer(
                                        deviceName = json.optString("deviceName", "FAZA Device"),
                                        host = host,
                                        port = port,
                                        pin = json.optString("pin", ""),
                                        fileCount = json.optInt("fileCount", 0),
                                        totalBytes = json.optLong("totalBytes", 0L),
                                        lastSeenMs = System.currentTimeMillis()
                                    )
                                )
                            }
                        }
                    } catch (_: Exception) {
                        // Timeout or malformed packet; continue listening
                    }
                }
            } catch (_: Exception) {
                // UDP port unavailable
            } finally {
                runCatching { socket?.close() }
            }
        }
    }

    fun stopPeerDiscovery() {
        discoveryJob?.cancel()
        discoveryJob = null
        discoveryScope?.cancel()
        discoveryScope = null
        val listener = nsdDiscoveryListener
        nsdDiscoveryListener = null
        if (listener != null) {
            runCatching {
                val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
                nsd?.stopServiceDiscovery(listener)
            }
        }
    }

    suspend fun fetchPeerManifest(
        host: String,
        port: Int,
        pin: String
    ): Result<Pair<String, List<TransferQueueItem>>> = withContext(Dispatchers.IO) {
        runCatching {
            require(TransferNetworkUtils.isPrivateLanIp(host)) {
                "Only local offline LAN or Hotspot IP addresses are allowed"
            }
            openFastSocket(host, port).use { socket ->
                val out = BufferedOutputStream(socket.getOutputStream(), 8192)
                val encodedPin = URLEncoder.encode(pin.trim(), "UTF-8")
                val req = "GET /api/info?pin=$encodedPin HTTP/1.1\r\n" +
                    "Host: $host:$port\r\n" +
                    "X-Faza-Pin: ${pin.trim()}\r\n" +
                    "Connection: close\r\n\r\n"
                out.write(req.toByteArray(Charsets.UTF_8))
                out.flush()

                val input = BufferedInputStream(socket.getInputStream(), 32_768)
                val (statusCode, headers) = readHttpResponseHeaders(input)
                val bodyBytes = readHttpBody(input, headers["content-length"]?.toLongOrNull())
                val bodyStr = bodyBytes.toString(Charsets.UTF_8)

                if (statusCode == 403) {
                    error("Incorrect 4-digit PIN for $host:$port")
                }
                if (statusCode != 200) {
                    error("Server responded with HTTP $statusCode")
                }

                val json = JSONObject(bodyStr)
                val deviceName = json.optString("deviceName", host)
                val arr = json.optJSONArray("items")
                val items = mutableListOf<TransferQueueItem>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val cat = runCatching {
                            TransferCategory.valueOf(obj.optString("category", "FILE"))
                        }.getOrDefault(TransferCategory.FILE)
                        items.add(
                            TransferQueueItem(
                                id = obj.optString("id"),
                                name = obj.optString("name", "file"),
                                sizeBytes = obj.optLong("size", 0L),
                                mimeType = obj.optString("mime", "application/octet-stream"),
                                category = cat
                            )
                        )
                    }
                }
                deviceName to items
            }
        }
    }

    suspend fun downloadItem(
        host: String,
        port: Int,
        pin: String,
        item: TransferQueueItem,
        onProgress: (TransferProgressItem) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val transferId = "dl_${item.id}_${UUID.randomUUID().toString().take(6)}"
        val startedMs = System.currentTimeMillis()
        var receivedBytes = 0L

        runCatching {
            require(TransferNetworkUtils.isPrivateLanIp(host)) {
                "Only local offline LAN or Hotspot IP addresses are allowed"
            }
            val dest = FazaTransferServer.openDownloadOutput(context, item.name, item.mimeType)
                ?: error("Cannot create file in Downloads/FAZA Transfer")

            onProgress(
                TransferProgressItem(
                    id = transferId,
                    fileName = item.name,
                    category = item.category,
                    bytesTransferred = 0L,
                    totalBytes = item.sizeBytes.coerceAtLeast(0L),
                    speedBytesPerSec = 0L,
                    direction = TransferDirection.RECEIVE,
                    status = TransferStatus.TRANSFERRING,
                    savedLocationLabel = dest.displayLocation
                )
            )

            try {
                openFastSocket(host, port).use { socket ->
                    val out = BufferedOutputStream(socket.getOutputStream(), 8192)
                    val encodedPin = URLEncoder.encode(pin.trim(), "UTF-8")
                    val req = "GET /file/${item.id}?pin=$encodedPin HTTP/1.1\r\n" +
                        "Host: $host:$port\r\n" +
                        "X-Faza-Pin: ${pin.trim()}\r\n" +
                        "Connection: close\r\n\r\n"
                    out.write(req.toByteArray(Charsets.UTF_8))
                    out.flush()

                    val input = BufferedInputStream(socket.getInputStream(), TransferNetworkUtils.STREAM_BUFFER_SIZE)
                    val (statusCode, headers) = readHttpResponseHeaders(input)
                    if (statusCode != 200 && statusCode != 206) {
                        error("Transfer failed (HTTP $statusCode)")
                    }
                    val totalSize = headers["content-length"]?.toLongOrNull() ?: item.sizeBytes
                    var lastReportMs = startedMs

                    dest.outputStream.use { destOut ->
                        val buffer = ByteArray(TransferNetworkUtils.STREAM_BUFFER_SIZE)
                        var remaining = if (totalSize > 0L) totalSize else Long.MAX_VALUE
                        while (remaining > 0L) {
                            val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                            val read = input.read(buffer, 0, toRead)
                            if (read <= 0) break
                            destOut.write(buffer, 0, read)
                            receivedBytes += read
                            if (totalSize > 0L) remaining -= read

                            val now = System.currentTimeMillis()
                            if (now - lastReportMs >= 180L) {
                                val elapsedSec = ((now - startedMs).coerceAtLeast(1L)) / 1000.0
                                val speed = (receivedBytes / elapsedSec).toLong()
                                onProgress(
                                    TransferProgressItem(
                                        id = transferId,
                                        fileName = item.name,
                                        category = item.category,
                                        bytesTransferred = receivedBytes,
                                        totalBytes = totalSize.coerceAtLeast(receivedBytes),
                                        speedBytesPerSec = speed,
                                        direction = TransferDirection.RECEIVE,
                                        status = TransferStatus.TRANSFERRING,
                                        savedLocationLabel = dest.displayLocation
                                    )
                                )
                                lastReportMs = now
                            }
                        }
                        destOut.flush()
                    }
                }
                dest.onComplete()
                val elapsedSec = ((System.currentTimeMillis() - startedMs).coerceAtLeast(1L)) / 1000.0
                val finalSpeed = (receivedBytes / elapsedSec).toLong()
                onProgress(
                    TransferProgressItem(
                        id = transferId,
                        fileName = item.name,
                        category = item.category,
                        bytesTransferred = receivedBytes,
                        totalBytes = item.sizeBytes.coerceAtLeast(receivedBytes),
                        speedBytesPerSec = finalSpeed,
                        direction = TransferDirection.RECEIVE,
                        status = TransferStatus.COMPLETED,
                        savedLocationLabel = dest.displayLocation
                    )
                )
                dest.displayLocation
            } catch (e: Exception) {
                dest.onAbort()
                onProgress(
                    TransferProgressItem(
                        id = transferId,
                        fileName = item.name,
                        category = item.category,
                        bytesTransferred = receivedBytes,
                        totalBytes = item.sizeBytes.coerceAtLeast(receivedBytes),
                        speedBytesPerSec = 0L,
                        direction = TransferDirection.RECEIVE,
                        status = TransferStatus.FAILED,
                        errorMessage = e.message ?: "Download failed"
                    )
                )
                throw e
            }
        }
    }

    suspend fun uploadItemToPeer(
        host: String,
        port: Int,
        pin: String,
        item: TransferQueueItem,
        onProgress: (TransferProgressItem) -> Unit
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val transferId = "up_${item.id}_${UUID.randomUUID().toString().take(6)}"
        val startedMs = System.currentTimeMillis()
        var sentBytes = 0L

        runCatching {
            require(TransferNetworkUtils.isPrivateLanIp(host)) {
                "Only local offline LAN or Hotspot IP addresses are allowed"
            }
            val source = openSourceStream(item) ?: error("Unable to open ${item.name}")
            val totalSize = item.sizeBytes.takeIf { it > 0L }
                ?: item.filePath?.let { File(it).length() }
                ?: error("Unknown file size for ${item.name}")

            onProgress(
                TransferProgressItem(
                    id = transferId,
                    fileName = item.name,
                    category = item.category,
                    bytesTransferred = 0L,
                    totalBytes = totalSize,
                    speedBytesPerSec = 0L,
                    direction = TransferDirection.SEND,
                    status = TransferStatus.TRANSFERRING
                )
            )

            source.use { rawIn ->
                openFastSocket(host, port).use { socket ->
                    val out = BufferedOutputStream(socket.getOutputStream(), TransferNetworkUtils.STREAM_BUFFER_SIZE)
                    val encodedPin = URLEncoder.encode(pin.trim(), "UTF-8")
                    val encodedName = URLEncoder.encode(item.name, "UTF-8")
                    val encodedMime = URLEncoder.encode(item.mimeType.ifBlank { "application/octet-stream" }, "UTF-8")
                    val headers = "POST /api/upload?pin=$encodedPin&name=$encodedName&mime=$encodedMime HTTP/1.1\r\n" +
                        "Host: $host:$port\r\n" +
                        "X-Faza-Pin: ${pin.trim()}\r\n" +
                        "Content-Type: application/octet-stream\r\n" +
                        "Content-Length: $totalSize\r\n" +
                        "Connection: close\r\n\r\n"
                    out.write(headers.toByteArray(Charsets.UTF_8))

                    val buffer = ByteArray(TransferNetworkUtils.STREAM_BUFFER_SIZE)
                    var lastReportMs = startedMs
                    while (true) {
                        val read = rawIn.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        sentBytes += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportMs >= 180L) {
                            val elapsedSec = ((now - startedMs).coerceAtLeast(1L)) / 1000.0
                            val speed = (sentBytes / elapsedSec).toLong()
                            onProgress(
                                TransferProgressItem(
                                    id = transferId,
                                    fileName = item.name,
                                    category = item.category,
                                    bytesTransferred = sentBytes,
                                    totalBytes = totalSize,
                                    speedBytesPerSec = speed,
                                    direction = TransferDirection.SEND,
                                    status = TransferStatus.TRANSFERRING
                                )
                            )
                            lastReportMs = now
                        }
                    }
                    out.flush()

                    val input = BufferedInputStream(socket.getInputStream(), 8192)
                    val (statusCode, _) = readHttpResponseHeaders(input)
                    if (statusCode != 200) {
                        error("Receiver rejected upload (HTTP $statusCode)")
                    }
                }
            }

            val elapsedSec = ((System.currentTimeMillis() - startedMs).coerceAtLeast(1L)) / 1000.0
            val finalSpeed = (sentBytes / elapsedSec).toLong()
            onProgress(
                TransferProgressItem(
                    id = transferId,
                    fileName = item.name,
                    category = item.category,
                    bytesTransferred = sentBytes,
                    totalBytes = totalSize,
                    speedBytesPerSec = finalSpeed,
                    direction = TransferDirection.SEND,
                    status = TransferStatus.COMPLETED
                )
            )
        }.onFailure { err ->
            onProgress(
                TransferProgressItem(
                    id = transferId,
                    fileName = item.name,
                    category = item.category,
                    bytesTransferred = sentBytes,
                    totalBytes = item.sizeBytes.coerceAtLeast(sentBytes),
                    speedBytesPerSec = 0L,
                    direction = TransferDirection.SEND,
                    status = TransferStatus.FAILED,
                    errorMessage = err.message ?: "Upload failed"
                )
            )
        }
    }

    private fun openSourceStream(item: TransferQueueItem): InputStream? {
        return try {
            when {
                !item.filePath.isNullOrBlank() -> FileInputStream(File(item.filePath))
                !item.uriString.isNullOrBlank() -> context.contentResolver.openInputStream(Uri.parse(item.uriString))
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun openFastSocket(host: String, port: Int): Socket {
        return Socket().apply {
            tcpNoDelay = true
            receiveBufferSize = TransferNetworkUtils.SOCKET_BUFFER_SIZE
            sendBufferSize = TransferNetworkUtils.SOCKET_BUFFER_SIZE
            soTimeout = 30_000
            connect(InetSocketAddress(host.trim(), port), 6_000)
        }
    }

    private fun readHttpResponseHeaders(input: InputStream): Pair<Int, Map<String, String>> {
        val statusLine = readLine(input) ?: error("Empty response from server")
        val code = statusLine.split(" ").getOrNull(1)?.toIntOrNull() ?: 500
        val headers = mutableMapOf<String, String>()
        while (true) {
            val line = readLine(input) ?: break
            if (line.isEmpty()) break
            val idx = line.indexOf(':')
            if (idx > 0) {
                headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
            }
        }
        return code to headers
    }

    private fun readHttpBody(input: InputStream, contentLength: Long?): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var remaining = contentLength ?: Long.MAX_VALUE
        while (remaining > 0L) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val read = input.read(buf, 0, toRead)
            if (read <= 0) break
            out.write(buf, 0, read)
            if (contentLength != null) remaining -= read
        }
        return out.toByteArray()
    }

    private fun readLine(input: InputStream): String? {
        val sb = StringBuilder()
        var prev = -1
        while (true) {
            val b = input.read()
            if (b == -1) return if (sb.isEmpty()) null else sb.toString()
            if (b == '\n'.code) {
                if (prev == '\r'.code && sb.isNotEmpty()) sb.deleteCharAt(sb.length - 1)
                return sb.toString()
            }
            if (sb.length < 8192) sb.append(b.toChar())
            prev = b
        }
    }

    private fun computeSubnetBroadcast(ip: String): InetAddress? {
        val parts = ip.split(".")
        if (parts.size != 4) return null
        return runCatching {
            InetAddress.getByName("${parts[0]}.${parts[1]}.${parts[2]}.255")
        }.getOrNull()
    }
}
