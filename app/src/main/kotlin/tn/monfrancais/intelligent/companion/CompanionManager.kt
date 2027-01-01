package tn.monfrancais.intelligent.companion

import android.content.Context
import android.net.ConnectivityManager
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import tn.monfrancais.domain.Recognition
import tn.monfrancais.domain.companion.*
import tn.monfrancais.intelligent.audio.SpeechOutcome
import tn.monfrancais.intelligent.data.*
import java.net.*

data class FoundTv(val name: String, val host: String, val port: Int)
sealed interface LinkState {
    data object Off : LinkState
    data class Waiting(val qr: String?, val host: String?, val port: Int) : LinkState
    data object Connecting : LinkState
    /** Même code sur les deux écrans : chaque personne confirme. */
    data class Verify(val code: String, val peer: String) : LinkState
    data class Connected(val peer: String) : LinkState
    data class Lost(val message: String) : LinkState
}

/** Les deux rôles : la TV écoute sur le réseau local, le téléphone s'y connecte. */
class CompanionManager(private val context: Context, private val dao: AppDao, private val settings: SettingsStore, private val scope: CoroutineScope, private val seal: (ByteArray) -> ByteArray = Vault::seal, private val open: (ByteArray) -> ByteArray? = Vault::open) {
    private val _tv = MutableStateFlow<LinkState>(LinkState.Off); val tv: StateFlow<LinkState> = _tv
    private val _phone = MutableStateFlow<LinkState>(LinkState.Off); val phone: StateFlow<LinkState> = _phone
    val found = MutableStateFlow<List<FoundTv>>(emptyList())
    /** Ce que la TV demande de dire, vu du téléphone. */
    val prompt = MutableStateFlow<Prompt?>(null); val command = MutableStateFlow<String?>(null)
    val tvConnected get() = _tv.value is LinkState.Connected
    private val nsd get() = context.getSystemService(NsdManager::class.java)
    private var server: ServerSocket? = null; private var serverJob: Job? = null; private var tvChannel: SecureChannel? = null; private var qr: Pairing.QrLink? = null
    private var reg: NsdManager.RegistrationListener? = null; private var disc: NsdManager.DiscoveryListener? = null
    private var phoneJob: Job? = null; private var phoneChannel: SecureChannel? = null; private var decision: CompletableDeferred<Boolean>? = null; private var tvDecision: CompletableDeferred<Boolean>? = null
    private val results = Channel<Msg>(64); private var nextId = 1

    fun localAddress(): String? { val cm = context.getSystemService(ConnectivityManager::class.java); val fromCm = cm.activeNetwork?.let { cm.getLinkProperties(it) }?.linkAddresses?.map { it.address }?.firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
        return fromCm ?: runCatching { NetworkInterface.getNetworkInterfaces().toList().filter { it.isUp }.flatMap { it.inetAddresses.toList() }.firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress }.getOrNull() }

    // ---------------- TV
    fun startTv(bind: InetAddress? = null) {
        if (serverJob?.isActive == true) return
        serverJob = scope.launch(Dispatchers.IO) {
            // Port fixe si possible : le téléphone retrouve la TV après un redémarrage.
            val ss = try { if (bind == null) runCatching { ServerSocket(PORT, 4) }.getOrElse { ServerSocket(0, 4) } else ServerSocket(0, 4, bind) } catch (e: Exception) { _tv.value = LinkState.Lost("Réseau indisponible"); return@launch }
            server = ss; val host = bind?.hostAddress ?: localAddress(); qr = host?.let { Pairing.QrLink.create(it, ss.localPort) }
            _tv.value = LinkState.Waiting(qr?.toString(), host, ss.localPort); register(ss.localPort); val id = settings.deviceId()
            while (isActive && !ss.isClosed) {
                val sock = try { ss.accept() } catch (e: Exception) { break }
                try { val known = dao.companionsNow().associateBy { it.deviceId }
                    val ch = Pairing.server(sock, id, deviceName()) { mode, dev -> when (mode) { PairMode.QR -> qr?.secret; PairMode.RESUME -> known[dev]?.let { open(it.secret) }; PairMode.CODE -> null } }
                    serveTv(ch)
                } catch (e: CancellationException) { throw e } catch (e: Exception) { runCatching { sock.close() } }
                if (isActive && !ss.isClosed) { val h = bind?.hostAddress ?: localAddress(); qr = h?.let { Pairing.QrLink.create(it, ss.localPort) }; _tv.value = LinkState.Waiting(qr?.toString(), h, ss.localPort) }
            }
        }
    }
    private suspend fun serveTv(ch: SecureChannel) = coroutineScope {
        // Prouve que le téléphone possède bien la clé avant d'afficher quoi que ce soit.
        ch.send(Ping); val peerOk = CompletableDeferred<Boolean>(); val d = CompletableDeferred<Boolean>(); tvDecision = d
        val reader = launch(Dispatchers.IO) { try { while (isActive) when (val m = ch.receive()) { is Confirm -> peerOk.complete(m.accepted); Bye -> break; Ping -> Unit; else -> results.trySend(m) } } catch (e: Exception) { } finally { peerOk.complete(false); d.complete(false); ch.close(); results.trySend(Bye) } }
        val pinger = launch(Dispatchers.IO) { runCatching { while (isActive) { delay(Pairing.PING_MS); ch.send(Ping) } } }
        try {
            if (ch.mode == PairMode.CODE) { _tv.value = LinkState.Verify(ch.code, ch.peerName); val ok = withTimeoutOrNull(120_000) { d.await() } == true; runCatching { ch.send(Confirm(ok)) }; if (!ok) return@coroutineScope } else ch.send(Confirm(true))
            if (withTimeoutOrNull(120_000) { peerOk.await() } != true) return@coroutineScope
            remember(ch, null, 0); while (results.tryReceive().isSuccess) Unit; tvChannel = ch; _tv.value = LinkState.Connected(ch.peerName); reader.join()
        } finally { tvChannel = null; pinger.cancel(); ch.close(); reader.cancel() }
    }
    fun confirmTv(ok: Boolean) { tvDecision?.complete(ok) }
    fun stopTv() { serverJob?.cancel(); runCatching { server?.close() }; tvChannel?.close(); reg?.let { r -> runCatching { nsd.unregisterService(r) } }; reg = null; _tv.value = LinkState.Off }
    fun stopListening() { val c = tvChannel ?: return; scope.launch(Dispatchers.IO) { runCatching { c.send(Command("stop")) } } }

    /** Demande au téléphone d'écouter ; rend son analyse. */
    suspend fun ask(expected: String?, ar: String?, level: MutableStateFlow<Float>, onAnalysing: () -> Unit): SpeechOutcome {
        val ch = tvChannel ?: return SpeechOutcome.Error("Téléphone non connecté"); val id = nextId++; while (results.tryReceive().isSuccess) Unit
        try { withContext(Dispatchers.IO) { ch.send(Prompt(id, expected, ar)) }
            return withTimeoutOrNull(90_000) { while (true) when (val m = results.receive()) { is Level -> level.value = m.value; is Listening -> if (!m.on) onAnalysing(); Bye -> return@withTimeoutOrNull SpeechOutcome.Error("Connexion perdue avec le téléphone")
                is SpeechResult -> if (m.id == id) return@withTimeoutOrNull if (!m.speech) SpeechOutcome.NoSpeech(null) else if (m.engine.startsWith("!")) SpeechOutcome.EngineMissing(m.engine.drop(1), null) else SpeechOutcome.Heard(Recognition(m.text, m.confidence, m.times, m.engine), null, m.durationMs); else -> Unit }; @Suppress("UNREACHABLE_CODE") null } ?: SpeechOutcome.Error("Le téléphone n'a pas répondu")
        } catch (e: java.io.IOException) { return SpeechOutcome.Error("Connexion perdue avec le téléphone") } finally { level.value = 0f; withContext(NonCancellable + Dispatchers.IO) { runCatching { ch.send(Prompt(0, null)) } } }
    }

    /** Demande une photo du cahier au téléphone et attend son analyse. L'image arrive en JPEG, déjà recadrée sur l'écriture. */
    sealed interface PageAnswer { data class Done(val look: PageLook, val jpeg: ByteArray?) : PageAnswer; data object Lost : PageAnswer }
    suspend fun askPage(text: String, ar: String?, before: Float?): PageAnswer { val ch = tvChannel ?: return PageAnswer.Lost; val id = nextId++; while (results.tryReceive().isSuccess) Unit; var done = false
        try { withContext(Dispatchers.IO) { ch.send(Shoot(id, text.take(300), ar?.take(300), before)) }; var look: PageLook? = null; val hex = StringBuilder(); var got = 0
            return withTimeoutOrNull(15 * 60_000L) { while (true) { when (val m = results.receive()) { Bye -> return@withTimeoutOrNull PageAnswer.Lost; is PageLook -> if (m.id == id) { look = m; if (m.parts == 0) return@withTimeoutOrNull PageAnswer.Done(m, null) }; is PagePart -> if (m.id == id && m.n == got && got < 20) { hex.append(m.hex); got++; val l = look; if (l != null && got >= l.parts) return@withTimeoutOrNull PageAnswer.Done(l, unhex(hex.toString())) }; else -> Unit } }; @Suppress("UNREACHABLE_CODE") null }.also { done = it is PageAnswer.Done } ?: PageAnswer.Lost
        } catch (e: java.io.IOException) { return PageAnswer.Lost } finally { if (!done) withContext(NonCancellable + Dispatchers.IO) { runCatching { ch.send(Shoot(0, "")) } } } }
    /** Photo demandée par la TV, vue du téléphone. */
    val shoot = MutableStateFlow<Shoot?>(null)
    suspend fun answerPage(q: Shoot, look: PageLook, jpeg: ByteArray?) = withContext(Dispatchers.IO) { val ch = phoneChannel ?: return@withContext false; val hex = jpeg?.joinToString("") { "%02x".format(java.util.Locale.ROOT, it) }.orEmpty().chunked(40_000).filter { it.isNotEmpty() }
        runCatching { ch.send(look.copy(id = q.id, parts = hex.size)); hex.forEachIndexed { i, h -> ch.send(PagePart(q.id, i, h)) }; if (look.again == null) shoot.value = null; true }.getOrDefault(false) }
    private fun unhex(s: String): ByteArray? = runCatching { ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() } }.getOrNull()

    // ---------------- Téléphone
    fun discover() { if (disc != null) return; found.value = emptyList()
        val l = object : NsdManager.DiscoveryListener { override fun onDiscoveryStarted(t: String?) = Unit; override fun onDiscoveryStopped(t: String?) = Unit; override fun onStartDiscoveryFailed(t: String?, e: Int) { disc = null }; override fun onStopDiscoveryFailed(t: String?, e: Int) { disc = null }
            override fun onServiceLost(i: NsdServiceInfo) { found.value = found.value.filter { it.name != i.serviceName } }
            @Suppress("DEPRECATION") override fun onServiceFound(i: NsdServiceInfo) { runCatching { nsd.resolveService(i, object : NsdManager.ResolveListener { override fun onResolveFailed(s: NsdServiceInfo?, e: Int) = Unit; override fun onServiceResolved(s: NsdServiceInfo) { val h = s.host?.takeIf { it is Inet4Address }?.hostAddress ?: return; found.value = (found.value.filter { it.name != s.serviceName } + FoundTv(s.serviceName, h, s.port)) } }) } } }
        disc = l; runCatching { nsd.discoverServices(Pairing.SERVICE, NsdManager.PROTOCOL_DNS_SD, l) }.onFailure { disc = null } }
    fun stopDiscovery() { disc?.let { d -> runCatching { nsd.stopServiceDiscovery(d) } }; disc = null }
    private fun register(port: Int) { val l = object : NsdManager.RegistrationListener { override fun onRegistrationFailed(i: NsdServiceInfo?, e: Int) = Unit; override fun onUnregistrationFailed(i: NsdServiceInfo?, e: Int) = Unit; override fun onServiceRegistered(i: NsdServiceInfo?) = Unit; override fun onServiceUnregistered(i: NsdServiceInfo?) = Unit }
        reg = l; runCatching { nsd.registerService(NsdServiceInfo().apply { serviceName = "MFI ${deviceName()}"; serviceType = Pairing.SERVICE; this.port = port }, NsdManager.PROTOCOL_DNS_SD, l) }.onFailure { reg = null } }

    fun connectQr(link: String): Boolean { val q = Pairing.QrLink.parse(link) ?: return false; connect(q.host, q.port, PairMode.QR, q.secret); return true }
    /** [listen] capte et analyse la voix sur ce téléphone. */
    var listen: suspend (expected: String?, level: (Float) -> Unit, analysing: () -> Unit) -> SpeechOutcome = { _, _, _ -> SpeechOutcome.Error("Micro non prêt") }
    fun connect(host: String, port: Int, mode: PairMode = PairMode.CODE, secret: ByteArray = ByteArray(0)) {
        disconnect(); stopDiscovery(); phoneJob = scope.launch(Dispatchers.IO) { var m = mode; var key = secret; var tries = 0; var h = host; var p = port
            while (isActive) {
                _phone.value = LinkState.Connecting
                var mine: SecureChannel? = null
                val ended = try { val sock = Socket(); sock.connect(InetSocketAddress(h, p), 5000); val ch = Pairing.client(sock, m, settings.deviceId(), deviceName(), key); mine = ch; phoneChannel = ch; tries = 0; val ok = servePhone(ch, h, p); if (ok) { if (m != PairMode.RESUME) key = ch.longTermSecret; m = PairMode.RESUME }; ok } catch (e: CancellationException) { throw e } catch (e: PairingException) { _phone.value = LinkState.Lost(e.message ?: "Refusé"); return@launch } catch (e: Exception) { true } finally { mine?.close(); if (phoneChannel === mine) { phoneChannel = null; prompt.value = null; shoot.value = null } }
                if (!ended) { _phone.value = LinkState.Lost("Appairage annulé"); return@launch }
                if (m != PairMode.RESUME && tries == 0 && mode != PairMode.RESUME) { _phone.value = LinkState.Lost("TV introuvable. Vérifiez que les deux appareils sont sur le même Wi-Fi."); return@launch }
                if (++tries > 8) { _phone.value = LinkState.Lost("Connexion perdue"); return@launch }
                _phone.value = LinkState.Connecting; delay(minOf(8000L, 700L * tries)); found.value.firstOrNull()?.let { h = it.host; p = it.port }
            } } }
    /** Vrai si la liaison a été établie (on peut donc la reprendre), faux si elle a été refusée. */
    private suspend fun servePhone(ch: SecureChannel, host: String, port: Int): Boolean = coroutineScope {
        val peerOk = CompletableDeferred<Boolean>(); val d = CompletableDeferred<Boolean>(); decision = d; ch.send(Ping); var listening: Job? = null
        val reader = launch(Dispatchers.IO) { try { while (isActive) when (val m = ch.receive()) { is Confirm -> peerOk.complete(m.accepted); is Prompt -> { prompt.value = m.takeIf { it.id != 0 } }; is Shoot -> shoot.value = m.takeIf { it.id != 0 }; is Command -> command.value = m.name + ":" + System.nanoTime(); Bye -> break; else -> Unit } } catch (e: Exception) { } finally { peerOk.complete(false); d.complete(false); ch.close() } }
        val pinger = launch(Dispatchers.IO) { runCatching { while (isActive) { delay(Pairing.PING_MS); ch.send(Ping) } } }
        try {
            if (ch.mode == PairMode.CODE) { _phone.value = LinkState.Verify(ch.code, ch.peerName); val ok = withTimeoutOrNull(120_000) { d.await() } == true; runCatching { ch.send(Confirm(ok)) }; if (!ok) return@coroutineScope false } else ch.send(Confirm(true))
            if (withTimeoutOrNull(120_000) { peerOk.await() } != true) return@coroutineScope false
            remember(ch, host, port); _phone.value = LinkState.Connected(ch.peerName)
            listening = launch { prompt.collect { q -> if (q != null) answer(ch, q) } }; reader.join(); true
        } finally { listening?.cancel(); pinger.cancel(); ch.close(); reader.cancel() }
    }
    /** Écoute dès que la TV le demande : l'enfant n'a rien à toucher sur le téléphone. */
    private suspend fun answer(ch: SecureChannel, q: Prompt) { withContext(Dispatchers.IO) { runCatching { ch.send(Listening(true)) }; var last = 0L
        val o = listen(q.expected, { l -> val now = System.currentTimeMillis(); if (now - last > 90) { last = now; scope.launch(Dispatchers.IO) { runCatching { ch.send(Level(l)) } } } }, { scope.launch(Dispatchers.IO) { runCatching { ch.send(Listening(false)) } } })
        val r = when (o) { is SpeechOutcome.Heard -> SpeechResult(q.id, o.recognition.text, o.recognition.confidence, o.recognition.tokenTimesSec, o.recognition.engine, true, o.durationMs); is SpeechOutcome.NoSpeech -> SpeechResult(q.id, "", speech = false); is SpeechOutcome.EngineMissing -> SpeechResult(q.id, "", engine = "!" + o.reason); SpeechOutcome.NoPermission -> SpeechResult(q.id, "", engine = "!Micro non autorisé sur le téléphone"); SpeechOutcome.NoMicrophone -> SpeechResult(q.id, "", engine = "!Pas de micro sur le téléphone"); is SpeechOutcome.Error -> SpeechResult(q.id, "", engine = "!" + o.message) }
        runCatching { ch.send(r) } } }
    fun confirmPhone(ok: Boolean) { decision?.complete(ok) }
    fun disconnect() { phoneJob?.cancel(); phoneChannel?.let { c -> scope.launch(Dispatchers.IO) { runCatching { c.send(Bye) }; c.close() } }; phoneChannel = null; prompt.value = null; shoot.value = null; _phone.value = LinkState.Off }
    suspend fun resumeLast(): Boolean { val d = dao.companionsNow().firstOrNull { it.host != null } ?: return false; val k = open(d.secret) ?: return false; connect(d.host!!, d.port, PairMode.RESUME, k); return true }
    private suspend fun remember(ch: SecureChannel, host: String?, port: Int) { if (ch.mode == PairMode.RESUME) return; runCatching { dao.save(CompanionDevice(ch.peerId, ch.peerName, seal(ch.longTermSecret), host, port, System.currentTimeMillis())) } }
    suspend fun forgetAll() { disconnect(); dao.forgetCompanions() }
    companion object { const val PORT = 47653 }
    private fun deviceName() = (Build.MODEL ?: "Android").take(24)
}
