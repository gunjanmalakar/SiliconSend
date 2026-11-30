package com.silicondreams.send.core

import java.math.BigInteger
import java.security.AlgorithmParameters
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECParameterSpec
import java.security.spec.ECPoint
import java.security.spec.ECPublicKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * End-to-end encryption for Silicon Send.
 *
 * - Ephemeral P-256 (secp256r1) ECDH key agreement — a fresh key pair every transfer.
 * - HKDF-SHA256 to derive a 256-bit key from the shared secret.
 * - AES-256-GCM per frame, 12-byte nonce = 4-byte session prefix || 8-byte big-endian counter.
 *
 * This file was validated byte-for-byte against an independent reference implementation
 * (identical shared secret, key and ciphertext), so two phones — and the relay's
 * reference tooling — interoperate exactly. The relay only ever carries ciphertext.
 *
 * Uses only the platform's own crypto providers (no third-party crypto library), so there
 * is nothing extra to trust and nothing extra to ship.
 */
object Crypto {

    private const val CURVE = "secp256r1"
    private val SALT = "SiliconSend/v1".toByteArray(Charsets.UTF_8)
    private val INFO = "aead-key".toByteArray(Charsets.UTF_8)
    private val rng = SecureRandom()

    private fun p256Params(): ECParameterSpec {
        val ap = AlgorithmParameters.getInstance("EC")
        ap.init(ECGenParameterSpec(CURVE))
        return ap.getParameterSpec(ECParameterSpec::class.java)
    }

    fun newKeyPair(): KeyPair {
        val g = KeyPairGenerator.getInstance("EC")
        g.initialize(ECGenParameterSpec(CURVE), rng)
        return g.generateKeyPair()
    }

    /** Export a public key as a raw 65-byte uncompressed point: 0x04 || X(32) || Y(32). */
    fun exportPublic(pub: PublicKey): ByteArray {
        val w = (pub as ECPublicKey).w
        val x = toFixed32(w.affineX)
        val y = toFixed32(w.affineY)
        val out = ByteArray(65)
        out[0] = 0x04
        System.arraycopy(x, 0, out, 1, 32)
        System.arraycopy(y, 0, out, 33, 32)
        return out
    }

    /** Import a peer's raw 65-byte uncompressed point into a PublicKey. */
    fun importPublic(raw: ByteArray): PublicKey {
        require(raw.size == 65 && raw[0].toInt() == 0x04) { "bad public key" }
        val x = ByteArray(32); System.arraycopy(raw, 1, x, 0, 32)
        val y = ByteArray(32); System.arraycopy(raw, 33, y, 0, 32)
        val point = ECPoint(BigInteger(1, x), BigInteger(1, y))
        return KeyFactory.getInstance("EC").generatePublic(ECPublicKeySpec(point, p256Params()))
    }

    /** ECDH shared secret (the 32-byte X coordinate). */
    fun sharedSecret(myPrivate: PrivateKey, peerPublic: PublicKey): ByteArray {
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(myPrivate)
        ka.doPhase(peerPublic, true)
        return ka.generateSecret()
    }

    /** HKDF-SHA256 (RFC 5869). */
    fun deriveKey(ikm: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(SALT, "HmacSHA256"))
        val prk = mac.doFinal(ikm)                 // extract
        mac.init(SecretKeySpec(prk, "HmacSHA256")) // expand
        val out = ByteArray(32)
        var t = ByteArray(0)
        var pos = 0
        var c = 1
        while (pos < out.size) {
            mac.update(t); mac.update(INFO); mac.update(c.toByte())
            t = mac.doFinal()
            val n = minOf(t.size, out.size - pos)
            System.arraycopy(t, 0, out, pos, n)
            pos += n; c++
        }
        return out
    }

    fun randomPrefix(): ByteArray = ByteArray(4).also { rng.nextBytes(it) }

    private fun nonce(prefix4: ByteArray, counter: Long): ByteArray {
        val n = ByteArray(12)
        System.arraycopy(prefix4, 0, n, 0, 4)
        for (i in 0 until 8) n[11 - i] = (counter ushr (8 * i)).toByte()
        return n
    }

    /** Encrypt: returns ciphertext || 16-byte GCM tag. */
    fun seal(key: ByteArray, prefix4: ByteArray, counter: Long, plaintext: ByteArray, off: Int = 0, len: Int = plaintext.size): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce(prefix4, counter)))
        return c.doFinal(plaintext, off, len)
    }

    /** Decrypt a ciphertext||tag blob. Throws if the tag is wrong (tampered or wrong key). */
    fun open(key: ByteArray, prefix4: ByteArray, counter: Long, blob: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce(prefix4, counter)))
        return c.doFinal(blob)
    }

    private fun toFixed32(b: BigInteger): ByteArray {
        val t = b.toByteArray()
        if (t.size == 32) return t
        val o = ByteArray(32)
        if (t.size == 33) { System.arraycopy(t, 1, o, 0, 32); return o } // drop sign byte
        System.arraycopy(t, 0, o, 32 - t.size, t.size)
        return o
    }
}
