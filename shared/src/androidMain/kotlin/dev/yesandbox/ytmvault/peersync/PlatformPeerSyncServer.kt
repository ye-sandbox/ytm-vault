package dev.yesandbox.ytmvault.peersync

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

/**
 * Android JVM [ServerSocket]-backed ephemeral LAN HTTP/1.1 server.
 */
actual class PlatformPeerSyncServer actual constructor(
    private val handler: PeerSyncServerHandler,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var currentEndpoint: PeerEndpoint? = null

    actual val isRunning: Boolean
        get() = serverSocket?.let { !it.isClosed } == true

    actual val endpoint: PeerEndpoint?
        get() = currentEndpoint

    actual fun start(
        bindHost: String,
        port: Int,
    ): PeerEndpoint {
        stop()
        val bindAddress = InetAddress.getByName(bindHost)
        val socket = ServerSocket(port, 50, bindAddress)
        val exposedHost =
            if (bindHost == "0.0.0.0" || bindHost == "::") {
                discoverLanIpv4() ?: "127.0.0.1"
            } else {
                bindHost
            }
        val boundEndpoint = PeerEndpoint(host = exposedHost, port = socket.localPort)
        serverSocket = socket
        currentEndpoint = boundEndpoint

        acceptJob =
            scope.launch {
                while (!socket.isClosed) {
                    val client =
                        try {
                            socket.accept()
                        } catch (_: Exception) {
                            break
                        }
                    launch {
                        handleClient(client)
                    }
                }
            }
        return boundEndpoint
    }

    actual fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        try {
            serverSocket?.close()
        } catch (_: IOException) {
            // Ignore socket close error during shutdown.
        }
        serverSocket = null
        currentEndpoint = null
        handler.revokeAllSessions()
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun handleClient(client: Socket) {
        client.use { socket ->
            socket.soTimeout = SOCKET_TIMEOUT_MS
            val input = BufferedInputStream(socket.getInputStream())
            val request = readHttpRequest(input) ?: return
            val response =
                try {
                    handler.handle(request)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val msg = (e.message ?: "Internal server error").encodeToByteArray()
                    PeerHttpResponse(
                        statusCode = 500,
                        statusText = "Internal Server Error",
                        headers = mapOf("Content-Length" to msg.size.toString()),
                        body = msg,
                    )
                }
            val output = socket.getOutputStream()
            val headerBytes =
                buildString {
                    append("HTTP/1.1 ${response.statusCode} ${response.statusText}\r\n")
                    response.headers.forEach { (key, value) ->
                        append("$key: $value\r\n")
                    }
                    if (!response.headers.keys.any { it.equals("Content-Length", ignoreCase = true) }) {
                        append("Content-Length: ${response.body.size}\r\n")
                    }
                    append("Connection: close\r\n\r\n")
                }.encodeToByteArray()
            output.write(headerBytes)
            if (response.body.isNotEmpty()) {
                output.write(response.body)
            }
            output.flush()
        }
    }

    private fun readHttpRequest(input: InputStream): PeerHttpRequest? {
        val headerBlock = readHeaderBlock(input)
        val lines = headerBlock?.split("\r\n").orEmpty()
        val requestLine = lines.firstOrNull()?.takeIf { it.isNotBlank() }
        val parts = requestLine?.split(' ').orEmpty()
        if (parts.size < 2) return null

        val method = parts[0].trim().uppercase()
        val rawTarget = parts[1].trim()
        val path = rawTarget.substringBefore('?')
        val queryParams = parseQueryParams(rawTarget.substringAfter('?', ""))
        val headers = parseHeaders(lines.drop(1))
        val contentLength =
            headers.entries
                .firstOrNull { it.key.equals("Content-Length", ignoreCase = true) }
                ?.value
                ?.toIntOrNull()
                ?.coerceAtLeast(0)
                ?: 0

        val body = readBodyBytes(input, contentLength)
        return PeerHttpRequest(
            method = method,
            path = path,
            queryParams = queryParams,
            headers = headers,
            body = body,
        )
    }

    private fun parseHeaders(lines: List<String>): Map<String, String> {
        val headers = linkedMapOf<String, String>()
        lines.forEach { line ->
            val colonIdx = line.indexOf(':')
            if (colonIdx > 0) {
                headers[line.substring(0, colonIdx).trim()] = line.substring(colonIdx + 1).trim()
            }
        }
        return headers
    }

    private fun readBodyBytes(
        input: InputStream,
        contentLength: Int,
    ): ByteArray {
        if (contentLength <= 0) return ByteArray(0)
        val buf = ByteArray(contentLength)
        var readTotal = 0
        while (readTotal < contentLength) {
            val readNow = input.read(buf, readTotal, contentLength - readTotal)
            if (readNow < 0) break
            readTotal += readNow
        }
        return if (readTotal == contentLength) buf else buf.copyOf(readTotal)
    }

    private fun readHeaderBlock(input: InputStream): String? {
        val out = ByteArrayOutputStream()
        var window = 0
        var complete = false
        while (out.size() < MAX_HEADER_BYTES && !complete) {
            val b = input.read()
            if (b == -1) break
            out.write(b)
            window = (window shl 8) or (b and 0xFF)
            complete = window == CRLF_CRLF_MASK
        }
        return if (complete) out.toByteArray().decodeToString() else null
    }

    private fun parseQueryParams(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query
            .split('&')
            .mapNotNull { part ->
                val eq = part.indexOf('=')
                if (eq <= 0) null else part.substring(0, eq) to part.substring(eq + 1)
            }.toMap()
    }

    private fun discoverLanIpv4(): String? =
        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching null
            for (iface in interfaces.toList()) {
                if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                for (addr in iface.inetAddresses.toList()) {
                    if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                        return@runCatching addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()

    companion object {
        private const val SOCKET_TIMEOUT_MS = 15_000
        private const val MAX_HEADER_BYTES = 32_768
        private const val CRLF_CRLF_MASK = 0x0D0A0D0A
    }
}
