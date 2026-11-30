package com.silicondreams.send.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.silicondreams.send.ui.SiliconLogo

private val TERMS: List<Pair<String, String>> = listOf(
    "" to "These Terms govern your use of Silicon Send, a file-sharing app by Silicon Dreams (the \"App\"). By using the App you agree to these Terms. If you do not agree, please do not use the App.",
    "1. No account required" to "The App is free and works without registration, login or payment. We never ask for your name, email or phone number to use it.",
    "2. How your files are handled" to "Files are sent directly between the two phones. On the same Wi-Fi the phones connect to each other with no server at all. Over the internet, the phones connect through a relay server only to pass data along; every file is encrypted end-to-end on your device first, so the relay carries ciphertext and cannot read your files. We do not store your files. You are responsible for the files you choose to send and for sending them to the right person.",
    "3. Encryption" to "Each transfer sets up a fresh encryption key on the two devices (ECDH key agreement) and encrypts the data with AES-256-GCM. No encryption is perfect; keep your device secure and only pair with people you trust. Verify the pairing code or QR with the other person over a channel you trust.",
    "4. Acceptable use" to "You agree not to use the App to send malware or illegal content, to infringe anyone's intellectual property or privacy, or to break any applicable law. Do not use it to harass or harm others.",
    "5. Your content belongs to you" to "You keep all rights to the files you send. You confirm you have the right to send them. The Silicon Dreams and Silicon Send names, logo and design belong to Silicon Dreams and may not be used without permission.",
    "6. No warranty" to "The App is provided \"as is\" and \"as available\", without warranties of any kind. We do not promise it will be uninterrupted or error-free. Transfer speed depends on your network and devices.",
    "7. Limitation of liability" to "To the fullest extent permitted by law, Silicon Dreams is not liable for any loss of data or files, or for any indirect or consequential damages arising from your use of the App.",
    "8. Changes" to "We may update these Terms or change the App at any time. Continued use after a change means you accept the updated Terms.",
    "9. Governing law" to "These Terms are governed by the laws of India. Any dispute will be subject to the jurisdiction of the courts at Guwahati, Assam.",
    "10. Contact" to "Questions about these Terms can be sent to the Silicon Dreams team through the contact details published on the Silicon Dreams website.",
)

@Composable
fun TermsScreen(onAccept: () -> Unit, onDecline: () -> Unit, gate: Boolean = true) {
    Scaffold { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SiliconLogo(Modifier.size(40.dp), animated = false)
                    Spacer(Modifier.size(12.dp))
                    Column {
                        Text("Terms & Conditions", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        Text("Silicon Send • Silicon Dreams", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(16.dp))
                TERMS.forEach { (h, b) ->
                    if (h.isNotEmpty()) {
                        Spacer(Modifier.height(14.dp))
                        Text(h, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                    }
                    Text(b, fontSize = 14.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.onBackground)
                }
                Spacer(Modifier.height(24.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (gate) {
                    OutlinedButton(onClick = onDecline, modifier = Modifier.weight(1f)) { Text("Decline") }
                }
                Button(onClick = onAccept, modifier = Modifier.weight(1f)) {
                    Text(if (gate) "Accept & Continue" else "Close")
                }
            }
        }
    }
}
