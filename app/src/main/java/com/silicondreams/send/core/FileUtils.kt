package com.silicondreams.send.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.InputStream

/** Helpers for reading a picked file and writing a received one. No storage permission needed. */
object FileUtils {

    fun queryMeta(context: Context, uri: Uri): TransferEngine.Meta {
        var name = "file"
        var size = -1L
        context.contentResolver.query(uri, null, null, null, null)?.use { c ->
            val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val si = c.getColumnIndex(OpenableColumns.SIZE)
            if (c.moveToFirst()) {
                if (ni >= 0) c.getString(ni)?.let { name = it }
                if (si >= 0 && !c.isNull(si)) size = c.getLong(si)
            }
        }
        if (size < 0) {
            // fall back to stream length (slower, but correct for providers that don't report SIZE)
            runCatching { context.contentResolver.openInputStream(uri)?.use { it.available().toLong() } }
                .getOrNull()?.let { if (it > 0) size = it }
        }
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        return TransferEngine.Meta(sanitize(name), if (size < 0) 0L else size, mime)
    }

    fun openInput(context: Context, uri: Uri): InputStream =
        context.contentResolver.openInputStream(uri) ?: throw TransferException("Could not open the selected file")

    /** A fresh file under the app's own external storage; no permission required. */
    fun uniqueReceivedFile(context: Context, name: String): File {
        val dir = File(context.getExternalFilesDir(null), "Received").apply { mkdirs() }
        val safe = sanitize(name)
        var out = File(dir, safe)
        if (out.exists()) {
            val dot = safe.lastIndexOf('.')
            val base = if (dot > 0) safe.substring(0, dot) else safe
            val ext = if (dot > 0) safe.substring(dot) else ""
            var i = 1
            while (out.exists()) { out = File(dir, "$base ($i)$ext"); i++ }
        }
        return out
    }

    fun shareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    private fun sanitize(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|\u0000-\u001F]"), "_").ifBlank { "file" }.take(200)
}
