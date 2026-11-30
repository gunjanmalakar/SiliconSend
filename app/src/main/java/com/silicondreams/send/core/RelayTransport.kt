package com.silicondreams.send.core

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * Transfer over the internet through the relay (see /relay). Both phones open a WebSocket to the
 * relay and "join" the same 6-digit room code; the relay then blindly forwards ciphertext between
 * them. The relay never holds the encryption key, so it cannot read the files.
 */
class RelayTransport(
    private val url: String,
    private val code: String,
    private val role: String, // "send" or "recv"
) : Transport {

    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private lateinit var ws: WebSocket
    private val ready = CountDownLatch(1)
    private val incoming = LinkedBlockingQueue<Any>() // Frame or CLOSED sentinel
    private val error = AtomicReference<String?>(null)
    @Volatile private var closed = false

    private val CLOSED = Any()

    override fun open() {
        val req = Request.Builder().url(url).build()
        ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val join = JSONObject().put("op", "join").put("code", code).put("role", role)
                webSocket.send(join.toString())
            }
            override fun onMessage(webSocket: WebSocket, text: String) {
                val op = runCatching { JSONObject(text).optString("op") }.getOrNull()
                when (op) {
                    "ready" -> ready.countDown()
                    "waiting" -> { /* the other phone hasn't joined yet */ }
                    "error" -> {
                        error.set(runCatching { JSONObject(text).optString("reason") }.getOrNull() ?: "relay error")
                        ready.countDown()
                        incoming.offer(CLOSED)
                    }
                }
            }
            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val b = bytes.toByteArray()
                if (b.size < 5) return
                val type = b[0].toInt() and 0xFF
                val len = ((b[1].toInt() and 0xFF) shl 24) or
                    ((b[2].toInt() and 0xFF) shl 16) or
                    ((b[3].toInt() and 0xFF) shl 8) or
                    (b[4].toInt() and 0xFF)
                if (b.size < 5 + len) return
                incoming.offer(Frame(type, b.copyOfRange(5, 5 + len)))
            }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                closed = true; incoming.offer(CLOSED)
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (error.get() == null) error.set(t.message ?: "connection failed")
                closed = true; ready.countDown(); incoming.offer(CLOSED)
            }
        })

        if (!ready.await(90, TimeUnit.SECONDS)) throw RuntimeException("Timed out waiting for the other phone")
        error.get()?.let { throw RuntimeException(relayReason(it)) }
    }

    override fun sendFrame(type: Int, payload: ByteArray) {
        ws.send(buildFrame(type, payload).toByteString())
    }

    override fun recvFrame(): Frame? {
        val item = incoming.take()
        return if (item === CLOSED) null else item as Frame
    }

    override fun close() {
        closed = true
        runCatching { ws.close(1000, "done") }
        runCatching { client.dispatcher.executorService.shutdown() }
    }

    private fun relayReason(code: String) = when (code) {
        "role-taken" -> "That code is already in use. Ask the other person for a fresh code."
        "bad-join" -> "Invalid pairing code."
        else -> "Relay error: $code"
    }
}
