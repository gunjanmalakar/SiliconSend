package com.silicondreams.send.core

import android.util.Base64
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/**
 * Drives one file transfer over a [Transport], for either role, using [Crypto].
 * Streams the file chunk-by-chunk so files of any size work without loading them into memory.
 */
object TransferEngine {

    private const val CHUNK = 256 * 1024 // 256 KiB plaintext per frame

    data class Meta(val name: String, val size: Long, val mime: String)

    fun interface Progress {
        fun update(done: Long, total: Long, bytesPerSec: Double)
    }

    private fun b64(b: ByteArray) = Base64.encodeToString(b, Base64.NO_WRAP)
    private fun unb64(s: String) = Base64.decode(s, Base64.NO_WRAP)
    private fun hex(b: ByteArray) = StringBuilder(b.size * 2).apply {
        for (x in b) { append("0123456789abcdef"[(x.toInt() shr 4) and 0xF]); append("0123456789abcdef"[x.toInt() and 0xF]) }
    }.toString()

    /** SENDER. Streams [input] ([size] bytes) to the peer, fully encrypted. */
    fun send(
        transport: Transport,
        input: InputStream,
        meta: Meta,
        cancelled: () -> Boolean,
        progress: Progress,
    ) {
        transport.open()
        val kp = Crypto.newKeyPair()
        val prefix = Crypto.randomPrefix()

        // 1) handshake
        transport.sendFrame(FrameType.HELLO, JSONObject()
            .put("pub", b64(Crypto.exportPublic(kp.public)))
            .put("noncePrefix", b64(prefix))
            .toString().toByteArray(Charsets.UTF_8))
        val peerHello = transport.recvFrame() ?: throw TransferException("Peer disconnected during handshake")
        val peerPub = Crypto.importPublic(unb64(JSONObject(String(peerHello.payload, Charsets.UTF_8)).getString("pub")))
        val key = Crypto.deriveKey(Crypto.sharedSecret(kp.private, peerPub))

        var counter = 0L
        // 2) encrypted header
        val header = JSONObject().put("name", meta.name).put("size", meta.size).put("mime", meta.mime)
        transport.sendFrame(FrameType.CTRL, Crypto.seal(key, prefix, counter++, header.toString().toByteArray(Charsets.UTF_8)))

        // 3) stream file chunks
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(CHUNK)
        var done = 0L
        val start = System.nanoTime()
        while (true) {
            if (cancelled()) throw TransferException("Cancelled")
            val r = input.read(buf)
            if (r <= 0) break
            digest.update(buf, 0, r)
            val chunk = if (r == buf.size) buf else buf.copyOf(r)
            transport.sendFrame(FrameType.DATA, Crypto.seal(key, prefix, counter++, chunk))
            done += r
            val secs = (System.nanoTime() - start) / 1e9
            progress.update(done, meta.size, if (secs > 0) done / secs else 0.0)
        }

        // 4) completion with integrity hash
        val done2 = JSONObject().put("type", "complete").put("sha256", hex(digest.digest()))
        transport.sendFrame(FrameType.CTRL, Crypto.seal(key, prefix, counter, done2.toString().toByteArray(Charsets.UTF_8)))
    }

    /**
     * RECEIVER. Reads an incoming transfer, writes it to the stream returned by [openOutput]
     * (called once the header with the real file name/size is known), and verifies integrity.
     */
    fun receive(
        transport: Transport,
        openOutput: (Meta) -> OutputStream,
        cancelled: () -> Boolean,
        progress: Progress,
    ): Meta {
        transport.open()

        // handshake: receive the sender's hello, reply with ours
        val senderHello = transport.recvFrame() ?: throw TransferException("Peer disconnected during handshake")
        val hj = JSONObject(String(senderHello.payload, Charsets.UTF_8))
        val prefix = unb64(hj.getString("noncePrefix"))
        val senderPub = Crypto.importPublic(unb64(hj.getString("pub")))
        val kp = Crypto.newKeyPair()
        val key = Crypto.deriveKey(Crypto.sharedSecret(kp.private, senderPub))
        transport.sendFrame(FrameType.HELLO, JSONObject().put("pub", b64(Crypto.exportPublic(kp.public))).toString().toByteArray(Charsets.UTF_8))

        var counter = 0L
        var meta: Meta? = null
        var out: OutputStream? = null
        val digest = MessageDigest.getInstance("SHA-256")
        var done = 0L
        val start = System.nanoTime()

        try {
            while (true) {
                if (cancelled()) throw TransferException("Cancelled")
                val f = transport.recvFrame() ?: throw TransferException("Connection closed before the file finished")
                when (f.type) {
                    FrameType.CTRL -> {
                        val msg = JSONObject(String(Crypto.open(key, prefix, counter++, f.payload), Charsets.UTF_8))
                        if (meta == null) {
                            meta = Meta(msg.getString("name"), msg.getLong("size"), msg.optString("mime", "application/octet-stream"))
                            out = openOutput(meta!!)
                        } else if (msg.optString("type") == "complete") {
                            out?.flush()
                            val got = hex(digest.digest())
                            if (got != msg.getString("sha256")) throw TransferException("Integrity check failed — the file was corrupted in transit")
                            if (done != meta!!.size) throw TransferException("Size mismatch — transfer incomplete")
                            return meta!!
                        }
                    }
                    FrameType.DATA -> {
                        val pt = Crypto.open(key, prefix, counter++, f.payload) // throws if tampered
                        out!!.write(pt)
                        digest.update(pt)
                        done += pt.size
                        val secs = (System.nanoTime() - start) / 1e9
                        progress.update(done, meta?.size ?: 0L, if (secs > 0) done / secs else 0.0)
                    }
                }
            }
        } finally {
            runCatching { out?.close() }
        }
    }
}

class TransferException(message: String) : Exception(message)
