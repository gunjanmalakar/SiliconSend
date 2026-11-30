package com.silicondreams.send

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.silicondreams.send.core.FileUtils
import com.silicondreams.send.core.LanTransport
import com.silicondreams.send.core.Prefs
import com.silicondreams.send.core.Qr
import com.silicondreams.send.core.RelayTransport
import com.silicondreams.send.core.Transport
import com.silicondreams.send.core.TransferEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class Route { SPLASH, TERMS, HOME, SEND, RECEIVE, TRANSFER }
enum class Phase { SETUP, PAIRING, TRANSFERRING, DONE, ERROR }
enum class Method { WIFI, INTERNET }

class SendViewModel(app: Application) : AndroidViewModel(app) {

    val prefs = Prefs(app)

    var route by mutableStateOf(Route.SPLASH); private set
    var phase by mutableStateOf(Phase.SETUP); private set
    var incoming by mutableStateOf(false); private set
    var method by mutableStateOf(Method.WIFI); private set

    // pairing display
    var qrText by mutableStateOf<String?>(null); private set
    var pairingCode by mutableStateOf<String?>(null); private set
    var pairingHint by mutableStateOf(""); private set

    // transfer display
    var fileName by mutableStateOf(""); private set
    var fileSize by mutableStateOf(0L); private set
    var bytesDone by mutableStateOf(0L); private set
    var bytesTotal by mutableStateOf(0L); private set
    var speed by mutableStateOf(0.0); private set
    var errorMessage by mutableStateOf<String?>(null); private set
    var receivedShareUri by mutableStateOf<Uri?>(null); private set
    var receivedMime by mutableStateOf<String?>(null); private set

    private var pickedUri: Uri? = null
    private var pickedMeta: TransferEngine.Meta? = null
    private var transport: Transport? = null
    private var job: Job? = null
    @Volatile private var cancelled = false

    // ---- navigation ----
    fun splashDone() { route = if (prefs.termsAccepted) Route.HOME else Route.TERMS }
    fun acceptTerms() { prefs.acceptedTermsVersion = Prefs.TERMS_VERSION; route = Route.HOME }
    fun goHome() { cancel(); reset(); route = Route.HOME }
    fun openReceive() { reset(); incoming = true; phase = Phase.SETUP; route = Route.RECEIVE }

    fun filePicked(uri: Uri) {
        reset(); incoming = false
        pickedUri = uri
        val m = FileUtils.queryMeta(getApplication(), uri)
        pickedMeta = m
        fileName = m.name; fileSize = m.size
        phase = Phase.SETUP; route = Route.SEND
    }

    // ---- SEND ----
    fun startWifiSend() {
        val uri = pickedUri ?: return
        val meta = pickedMeta ?: return
        method = Method.WIFI; incoming = false
        val ip = LanTransport.localIpv4()
        if (ip == null) { fail("You don't seem to be on Wi-Fi. Connect to Wi-Fi (or turn on a hotspot) and try again."); return }
        val port = LanTransport.DEFAULT_PORT
        qrText = Qr.lanPayload(ip, port)
        pairingCode = null
        pairingHint = "On the other phone: open Silicon Send → Receive → Scan QR."
        phase = Phase.PAIRING; route = Route.TRANSFER
        val t = LanTransport.host(port); transport = t
        runSend(t, uri, meta)
    }

    fun startInternetSend() {
        val uri = pickedUri ?: return
        val meta = pickedMeta ?: return
        method = Method.INTERNET; incoming = false
        val code = (Random.nextInt(0, 1_000_000)).toString().padStart(6, '0')
        pairingCode = code; qrText = null
        pairingHint = "On the other phone: open Silicon Send → Receive → Enter code."
        phase = Phase.PAIRING; route = Route.TRANSFER
        val t = RelayTransport(prefs.relayUrl, code, "send"); transport = t
        runSend(t, uri, meta)
    }

    private fun runSend(t: Transport, uri: Uri, meta: TransferEngine.Meta) {
        fileName = meta.name; fileSize = meta.size; bytesTotal = meta.size; bytesDone = 0
        cancelled = false
        job = viewModelScope.launch(Dispatchers.IO) {
            try {
                FileUtils.openInput(getApplication(), uri).use { input ->
                    TransferEngine.send(t, input, meta, { cancelled }) { done, total, bps ->
                        bytesDone = done; bytesTotal = total; speed = bps
                        if (phase != Phase.TRANSFERRING) phase = Phase.TRANSFERRING
                    }
                }
                phase = Phase.DONE
            } catch (e: Exception) {
                if (!cancelled) fail(friendly(e))
            } finally { runCatching { t.close() } }
        }
    }

    // ---- RECEIVE ----
    fun receiveFromQr(scanned: String) {
        val lan = Qr.parseLan(scanned)
        if (lan == null) { fail("That QR code isn't a Silicon Send code."); return }
        method = Method.WIFI; incoming = true
        pairingHint = "Connecting…"
        phase = Phase.PAIRING; route = Route.TRANSFER
        val t = LanTransport.connect(lan.ip, lan.port); transport = t
        runReceive(t)
    }

    fun receiveFromCode(code: String) {
        if (!code.matches(Regex("\\d{6}"))) { fail("Enter the 6-digit code shown on the other phone."); return }
        method = Method.INTERNET; incoming = true
        pairingHint = "Connecting…"
        phase = Phase.PAIRING; route = Route.TRANSFER
        val t = RelayTransport(prefs.relayUrl, code, "recv"); transport = t
        runReceive(t)
    }

    private fun runReceive(t: Transport) {
        cancelled = false
        job = viewModelScope.launch(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                var file: java.io.File? = null
                val meta = TransferEngine.receive(t, { m ->
                    fileName = m.name; fileSize = m.size; bytesTotal = m.size
                    val f = FileUtils.uniqueReceivedFile(app, m.name); file = f
                    phase = Phase.TRANSFERRING
                    java.io.FileOutputStream(f)
                }, { cancelled }) { done, total, bps ->
                    bytesDone = done; bytesTotal = total; speed = bps
                }
                file?.let { receivedShareUri = FileUtils.shareUri(app, it) }
                receivedMime = meta.mime
                phase = Phase.DONE
            } catch (e: Exception) {
                if (!cancelled) fail(friendly(e))
            } finally { runCatching { t.close() } }
        }
    }

    fun cancel() {
        cancelled = true
        job?.cancel()
        runCatching { transport?.close() }
        transport = null
    }

    private fun fail(msg: String) { errorMessage = msg; phase = Phase.ERROR }

    private fun friendly(e: Exception): String = when {
        e.message?.contains("ECONNREFUSED") == true -> "Couldn't connect. Make sure both phones are on the same Wi-Fi and try again."
        e.message?.contains("timed out", true) == true -> "The other phone didn't connect in time. Try again."
        else -> e.message ?: "Transfer failed."
    }

    private fun reset() {
        cancelled = false
        qrText = null; pairingCode = null; pairingHint = ""
        bytesDone = 0; bytesTotal = 0; speed = 0.0
        errorMessage = null; receivedShareUri = null; receivedMime = null
        fileName = ""; fileSize = 0
        phase = Phase.SETUP
    }

    override fun onCleared() { cancel(); super.onCleared() }
}
