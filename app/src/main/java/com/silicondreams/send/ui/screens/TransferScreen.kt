package com.silicondreams.send.ui.screens

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.silicondreams.send.Method
import com.silicondreams.send.Phase
import com.silicondreams.send.core.Format
import com.silicondreams.send.core.Qr

@Composable
fun TransferScreen(
    phase: Phase,
    incoming: Boolean,
    method: Method,
    qrText: String?,
    pairingCode: String?,
    pairingHint: String,
    fileName: String,
    fileSize: Long,
    bytesDone: Long,
    bytesTotal: Long,
    speed: Double,
    errorMessage: String?,
    receivedShareUri: Uri?,
    receivedMime: String?,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    onOpen: (Uri, String?) -> Unit,
    onShare: (Uri, String?) -> Unit,
) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        when (phase) {
            Phase.SETUP, Phase.PAIRING -> Pairing(method, qrText, pairingCode, pairingHint, onCancel)
            Phase.TRANSFERRING -> Progress(incoming, fileName, fileSize, bytesDone, bytesTotal, speed, onCancel)
            Phase.DONE -> Done(incoming, fileName, fileSize, receivedShareUri, receivedMime, onDone, onOpen, onShare)
            Phase.ERROR -> Failure(errorMessage, onCancel)
        }
    }
}

@Composable
private fun Pairing(method: Method, qrText: String?, code: String?, hint: String, onCancel: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (qrText != null) {
            val bmp = remember(qrText) { Qr.bitmap(qrText, 720).asImageBitmap() }
            Surface(color = Color.White, shape = RoundedCornerShape(20.dp)) {
                Image(bmp, contentDescription = "Pairing QR code", modifier = Modifier.padding(16.dp).size(248.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text("Scan this with the other phone", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        } else if (code != null) {
            Text("Your code", fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(10.dp))
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
                Text(
                    code,
                    fontSize = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = 10.sp,
                    fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            Text("Enter this code on the other phone", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        } else {
            CircularProgressIndicator()
            Spacer(Modifier.height(20.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(hint.ifBlank { "Waiting for the other phone…" }, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        EncryptedBadge()
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun Progress(incoming: Boolean, name: String, size: Long, done: Long, total: Long, speed: Double, onCancel: () -> Unit) {
    val fraction = if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (fraction * 100).toInt()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(180.dp)) {
            CircularProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxSize(),
                strokeWidth = 10.dp,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$pct%", fontSize = 34.sp, fontWeight = FontWeight.Bold)
                Text(if (incoming) "Receiving" else "Sending", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(name, fontWeight = FontWeight.SemiBold, maxLines = 1, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        val detail = buildString {
            append(Format.size(done)); append(" / "); append(Format.size(if (total > 0) total else size))
            if (speed > 0) { append("  •  "); append(Format.speed(speed)) }
        }
        Text(detail, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        val eta = Format.eta(done, if (total > 0) total else size, speed)
        if (eta.isNotEmpty()) Text(eta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        EncryptedBadge()
        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onCancel) { Text("Cancel") }
    }
}

@Composable
private fun Done(
    incoming: Boolean, name: String, size: Long,
    shareUri: Uri?, mime: String?,
    onDone: () -> Unit, onOpen: (Uri, String?) -> Unit, onShare: (Uri, String?) -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(84.dp))
        Spacer(Modifier.height(16.dp))
        Text(if (incoming) "File received" else "File sent", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(name, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Text(Format.size(size), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (incoming) {
            Spacer(Modifier.height(4.dp))
            Text("Saved in the app's Received folder", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(24.dp))
        if (incoming && shareUri != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { onOpen(shareUri, mime) }) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null); Spacer(Modifier.size(8.dp)); Text("Open")
                }
                OutlinedButton(onClick = { onShare(shareUri, mime) }) {
                    Icon(Icons.Filled.Share, contentDescription = null); Spacer(Modifier.size(8.dp)); Text("Share")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth(0.7f).height(50.dp), shape = RoundedCornerShape(14.dp)) {
            Text("Done")
        }
    }
}

@Composable
private fun Failure(message: String?, onBack: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(16.dp))
        Text("Transfer failed", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(message ?: "Something went wrong.", color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onBack) { Text("Back") }
    }
}

@Composable
private fun EncryptedBadge() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
        Spacer(Modifier.size(5.dp))
        Text("Encrypted end-to-end", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
    }
}
