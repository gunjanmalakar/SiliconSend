package com.silicondreams.send.core

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** QR generation and the compact pairing payload used for same-Wi-Fi transfers. */
object Qr {

    /** LAN pairing text embedded in the QR, e.g. "SSLAN|192.168.1.7|8977". */
    fun lanPayload(ip: String, port: Int): String = "SSLAN|$ip|$port"

    data class Lan(val ip: String, val port: Int)

    fun parseLan(text: String): Lan? {
        val p = text.trim().split("|")
        if (p.size == 3 && p[0] == "SSLAN") {
            val port = p[2].toIntOrNull() ?: return null
            if (p[1].isNotBlank()) return Lan(p[1], port)
        }
        return null
    }

    fun bitmap(text: String, sizePx: Int = 720): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8",
        )
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            val offset = y * w
            for (x in 0 until w) {
                pixels[offset + x] = if (matrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, w, 0, 0, w, h)
        }
    }
}
