package com.silicondreams.send.core

import java.io.BufferedInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket

/**
 * Direct device-to-device transfer on the same Wi-Fi or a phone hotspot. No server, fully offline.
 * The sender hosts a [ServerSocket] and shows a QR code with its IP and port; the receiver connects.
 */
class LanTransport private constructor(
    private val hosting: Boolean,
    private val host: String?,
    private val port: Int,
) : Transport {

    private var server: ServerSocket? = null
    private var socket: Socket? = null
    private lateinit var input: BufferedInputStream
    private lateinit var output: DataOutputStream

    override fun open() {
        val s: Socket = if (hosting) {
            val ss = ServerSocket(port).also { server = it }
            ss.soTimeout = 60_000 // give the other phone a minute to connect
            ss.accept()
        } else {
            Socket(host, port)
        }
        s.tcpNoDelay = true
        socket = s
        input = BufferedInputStream(s.getInputStream(), 1 shl 16)
        output = DataOutputStream(s.getOutputStream().buffered(1 shl 16))
    }

    override fun sendFrame(type: Int, payload: ByteArray) {
        output.write(buildFrame(type, payload))
        output.flush()
    }

    override fun recvFrame(): Frame? {
        val header = readFully(input, 5) ?: return null
        val type = header[0].toInt() and 0xFF
        val len = ((header[1].toInt() and 0xFF) shl 24) or
            ((header[2].toInt() and 0xFF) shl 16) or
            ((header[3].toInt() and 0xFF) shl 8) or
            (header[4].toInt() and 0xFF)
        val payload = readFully(input, len) ?: return null
        return Frame(type, payload)
    }

    override fun close() {
        runCatching { socket?.close() }
        runCatching { server?.close() }
    }

    companion object {
        const val DEFAULT_PORT = 8977

        fun host(port: Int = DEFAULT_PORT): LanTransport = LanTransport(true, null, port)
        fun connect(ip: String, port: Int = DEFAULT_PORT): LanTransport = LanTransport(false, ip, port)

        private fun readFully(input: InputStream, n: Int): ByteArray? {
            if (n < 0 || n > 64 * 1024 * 1024) return null // sanity guard
            val buf = ByteArray(n)
            var read = 0
            while (read < n) {
                val r = input.read(buf, read, n - read)
                if (r < 0) return null
                read += r
            }
            return buf
        }

        /** Best-effort local IPv4 address (Wi-Fi / hotspot) to put in the QR code. */
        fun localIpv4(): String? {
            try {
                for (nif in NetworkInterface.getNetworkInterfaces()) {
                    if (!nif.isUp || nif.isLoopback) continue
                    for (addr in nif.inetAddresses) {
                        if (!addr.isLoopbackAddress && addr is InetAddress && addr.hostAddress?.contains(':') == false) {
                            val ip = addr.hostAddress ?: continue
                            if (ip.startsWith("169.254")) continue // link-local, not useful
                            return ip
                        }
                    }
                }
            } catch (_: Exception) {}
            return null
        }
    }
}
