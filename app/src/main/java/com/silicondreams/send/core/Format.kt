package com.silicondreams.send.core

import java.util.Locale

object Format {
    fun size(bytes: Long): String {
        if (bytes < 0) return "—"
        if (bytes < 1024) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var v = bytes.toDouble() / 1024.0
        var i = 0
        while (v >= 1024.0 && i < units.size - 1) { v /= 1024.0; i++ }
        return String.format(Locale.US, if (v >= 100) "%.0f %s" else "%.1f %s", v, units[i])
    }

    fun speed(bytesPerSec: Double): String {
        if (bytesPerSec <= 0) return ""
        return size(bytesPerSec.toLong()) + "/s"
    }

    fun eta(done: Long, total: Long, bytesPerSec: Double): String {
        if (bytesPerSec <= 0 || total <= 0 || done >= total) return ""
        val secs = ((total - done) / bytesPerSec).toLong()
        return if (secs >= 60) "${secs / 60}m ${secs % 60}s left" else "${secs}s left"
    }
}
