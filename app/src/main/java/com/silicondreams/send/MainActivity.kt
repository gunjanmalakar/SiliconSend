package com.silicondreams.send

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.silicondreams.send.core.SignatureGuard
import com.silicondreams.send.ui.screens.HomeScreen
import com.silicondreams.send.ui.screens.ReceiveScreen
import com.silicondreams.send.ui.screens.SendScreen
import com.silicondreams.send.ui.screens.SplashScreen
import com.silicondreams.send.ui.screens.TermsScreen
import com.silicondreams.send.ui.screens.TransferScreen
import com.silicondreams.send.ui.theme.SiliconSendTheme

class MainActivity : ComponentActivity() {

    private var pendingShare: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingShare = extractSharedUri(intent)

        // Anti-tamper: refuse to run a re-signed (cloned) build once a release cert is configured.
        if (!SignatureGuard.isAuthentic(this)) {
            setContent {
                SiliconSendTheme {
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                            Text("This copy of Silicon Send has been modified and cannot run. Please install the official app.")
                        }
                    }
                }
            }
            return
        }

        setContent {
            SiliconSendTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    App()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractSharedUri(intent)?.let { pendingShare = it }
    }

    private fun extractSharedUri(intent: Intent?): Uri? {
        if (intent == null) return null
        if (intent.action == Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            return intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        return null
    }

    @Composable
    private fun App() {
        val vm: SendViewModel = viewModel()
        var relayDialog by remember { mutableStateOf(false) }
        var showTerms by remember { mutableStateOf(false) }

        val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                vm.filePicked(uri)
            }
        }
        val scanQr = rememberLauncherForActivityResult(ScanContract()) { result ->
            val contents = result.contents
            if (contents != null) vm.receiveFromQr(contents)
        }

        fun launchScanner() {
            val opts = ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("Scan the sender's QR code")
                .setBeepEnabled(false)
                .setOrientationLocked(false)
            scanQr.launch(opts)
        }

        // A file shared into the app from elsewhere ("Share → Silicon Send").
        LaunchedEffect(vm.route) {
            if (vm.route == Route.HOME && pendingShare != null) {
                val u = pendingShare!!; pendingShare = null
                vm.filePicked(u)
            }
        }

        when (vm.route) {
            Route.SPLASH -> SplashScreen(onDone = { vm.splashDone() })
            Route.TERMS -> TermsScreen(onAccept = { vm.acceptTerms() }, onDecline = { finish() }, gate = true)
            Route.HOME -> HomeScreen(
                onSend = { pickFile.launch(arrayOf("*/*")) },
                onReceive = { vm.openReceive() },
                onOpenTerms = { showTerms = true },
                onRelaySettings = { relayDialog = true },
            )
            Route.SEND -> SendScreen(
                fileName = vm.fileName, fileSize = vm.fileSize,
                onWifi = { vm.startWifiSend() }, onInternet = { vm.startInternetSend() },
                onBack = { vm.goHome() },
            )
            Route.RECEIVE -> ReceiveScreen(
                onScan = { launchScanner() },
                onCode = { code -> vm.receiveFromCode(code) },
                onBack = { vm.goHome() },
            )
            Route.TRANSFER -> TransferScreen(
                phase = vm.phase, incoming = vm.incoming, method = vm.method,
                qrText = vm.qrText, pairingCode = vm.pairingCode, pairingHint = vm.pairingHint,
                fileName = vm.fileName, fileSize = vm.fileSize,
                bytesDone = vm.bytesDone, bytesTotal = vm.bytesTotal, speed = vm.speed,
                errorMessage = vm.errorMessage,
                receivedShareUri = vm.receivedShareUri, receivedMime = vm.receivedMime,
                onCancel = { vm.goHome() }, onDone = { vm.goHome() },
                onOpen = { uri, mime -> openFile(uri, mime) },
                onShare = { uri, mime -> shareFile(uri, mime) },
            )
        }

        if (showTerms) {
            TermsScreen(onAccept = { showTerms = false }, onDecline = { showTerms = false }, gate = false)
        }

        if (relayDialog) {
            var text by remember { mutableStateOf(vm.prefs.relayUrl) }
            AlertDialog(
                onDismissRequest = { relayDialog = false },
                title = { Text("Relay server") },
                text = {
                    androidx.compose.foundation.layout.Column {
                        Text("Phones use this server to reach each other over the internet. Leave the default unless you host your own.")
                        androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
                        OutlinedTextField(value = text, onValueChange = { text = it }, singleLine = true, label = { Text("wss://…") })
                    }
                },
                confirmButton = { TextButton(onClick = { vm.prefs.relayUrl = text.trim(); relayDialog = false }) { Text("Save") } },
                dismissButton = { TextButton(onClick = { relayDialog = false }) { Text("Cancel") } },
            )
        }
    }

    private fun openFile(uri: Uri, mime: String?) {
        val i = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime ?: "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(Intent.createChooser(i, "Open with")) }
            .onFailure { Toast.makeText(this, "No app can open this file", Toast.LENGTH_SHORT).show() }
    }

    private fun shareFile(uri: Uri, mime: String?) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = mime ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(Intent.createChooser(i, "Share")) }
    }
}
