package com.silicondreams.send.core

import java.io.Closeable

/**
 * A framed, ordered, reliable byte channel between two phones.
 *
 * Frame on the wire: [1-byte type][4-byte big-endian length][payload].
 *   HELLO (0x10) — plaintext handshake JSON
 *   DATA  (0x20) — AES-GCM encrypted file chunk
 *   CTRL  (0x21) — AES-GCM encrypted control JSON (header, then "complete")
 *
 * Two implementations:
 *   - [LanTransport]   : a direct TCP socket on the same Wi-Fi / hotspot (no server).
 *   - [RelayTransport] : a WebSocket to the relay server for transfers over the internet.
 */
object FrameType {
    const val HELLO = 0x10
    const val DATA = 0x20
    const val CTRL = 0x21
}

class Frame(val type: Int, val payload: ByteArray)

interface Transport : Closeable {
    /** Connect and block until both peers are present and ready to exchange frames. */
    fun open()
    fun sendFrame(type: Int, payload: ByteArray)
    /** Next frame, or null when the channel closes. */
    fun recvFrame(): Frame?
}

/** Build the on-wire bytes for one frame. */
fun buildFrame(type: Int, payload: ByteArray): ByteArray {
    val out = ByteArray(5 + payload.size)
    out[0] = type.toByte()
    out[1] = (payload.size ushr 24).toByte()
    out[2] = (payload.size ushr 16).toByte()
    out[3] = (payload.size ushr 8).toByte()
    out[4] = payload.size.toByte()
    System.arraycopy(payload, 0, out, 5, payload.size)
    return out
}
