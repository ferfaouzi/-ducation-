package tn.monfrancais.intelligent.audio

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.*
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.BuildConfig
import tn.monfrancais.intelligent.companion.CompanionManager
import tn.monfrancais.intelligent.data.MicMode
import tn.monfrancais.intelligent.data.SettingsStore
import kotlin.coroutines.resume

/** Moteur interchangeable : reçoit un son préparé (16 kHz, mono) et rend le texte entendu. */
interface SpeechRecognitionEngine {
    val name: String
    /** null si utilisable, sinon la raison. */
    fun unavailableReason(): String?
    suspend fun recognize(samples: FloatArray, expected: String?): Recognition
}

/** Zipformer français (Apache 2.0) exécuté sur l'appareil par sherpa-onnx, dans [VoiceService]. Aucun réseau. */
class LocalEngine(private val context: Context) : SpeechRecognitionEngine {
    override val name = "Zipformer FR (sur l'appareil)"
    private val lock = Mutex(); private var failure: String? = null; @Volatile private var remote: IBinder? = null; private var conn: ServiceConnection? = null
    /** Arrêts du moteur sur cet appareil, avec cette version : après deux arrêts on ne le relance plus tout seul. */
    private val prefs get() = context.getSharedPreferences("moteur", Context.MODE_PRIVATE); private val key = "arrets_${BuildConfig.VERSION_CODE}"
    override fun unavailableReason(): String? {
        failure?.let { return it }
        if (runCatching { context.assets.open("asr/tokens.txt").close() }.isFailure) return "Modèle vocal absent"
        val m = ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
        return if (m.totalMem < 1_400_000_000L) "Mémoire insuffisante sur cet appareil (${m.totalMem / 1_000_000} Mo)" else if (prefs.getInt(key, 0) >= 2) "Le moteur vocal s'est arrêté deux fois sur cet appareil" else null
    }
    /** Nouvel essai demandé depuis le diagnostic. */
    fun retry() { failure = null; prefs.edit().remove(key).apply() }
    /** Libère la mémoire du moteur quand l'application n'est plus à l'écran. */
    fun release() { if (lock.tryLock()) try { drop() } finally { lock.unlock() } }
    private fun drop() { conn?.let { runCatching { context.unbindService(it) } }; conn = null; remote = null }
    private suspend fun connect(): IBinder { remote?.takeIf { it.isBinderAlive }?.let { return it }; drop(); val got = CompletableDeferred<IBinder>()
        val c = object : ServiceConnection { override fun onServiceConnected(n: ComponentName?, b: IBinder) { remote = b; got.complete(b) }; override fun onServiceDisconnected(n: ComponentName?) { remote = null } }; conn = c
        if (!context.bindService(Intent(context, VoiceService::class.java), c, Context.BIND_AUTO_CREATE)) { drop(); error("service absent") }
        return withTimeoutOrNull(30_000) { got.await() } ?: run { drop(); error("service sans réponse") } }
    private suspend fun <T> call(code: Int, write: (Parcel) -> Unit, read: (Parcel) -> T): T { val b = connect(); val d = Parcel.obtain(); val r = Parcel.obtain()
        try { write(d); b.transact(code, d, r, 0); val e = r.readString(); if (e != "") { failure = "Moteur vocal : ${e ?: "sans réponse"}"; error(failure!!) }; prefs.edit().remove(key).apply(); return read(r) }
        catch (e: RemoteException) { prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply(); drop(); throw e } finally { d.recycle(); r.recycle() } }
    /** Prépare le moteur pendant que l'enfant parle. */
    suspend fun warmUp() = withContext(Dispatchers.IO) { lock.withLock { runCatching { call(VoiceService.LOAD, {}, {}) } } }

    override suspend fun recognize(samples: FloatArray, expected: String?): Recognition = withContext(Dispatchers.IO) { lock.withLock {
        val first = decode(samples)
        // Un mot isolé est trop court pour ce modèle : s'il n'est pas reconnu, on le rejoue deux fois de suite pour lui donner du contexte.
        // On n'indique jamais au moteur ce qu'il devrait entendre.
        if (expected != null && French.words(expected).size <= 3 && PronunciationScorer.score(expected, first).verdict != Verdict.SUCCESS) {
            val second = decode(samples + samples); if (PronunciationScorer.score(expected, second).similarity > PronunciationScorer.score(expected, first).similarity) return@withLock second }
        first } }
    private suspend fun decode(x: FloatArray): Recognition { val (from, to) = ParcelFileDescriptor.createPipe()
        // La voix passe par un tube en mémoire entre les deux processus : rien n'est écrit sur le disque.
        val t = kotlin.concurrent.thread { runCatching { ParcelFileDescriptor.AutoCloseOutputStream(to).buffered(1 shl 15).use { o -> for (v in x) { val i = (v.coerceIn(-1f, 1f) * 32767).toInt(); o.write(i and 255); o.write(i shr 8 and 255) } } } }
        return try { call(VoiceService.DECODE, { it.writeInt(x.size); from.writeToParcel(it, 0) }) { Recognition(it.readString().orEmpty().trim().lowercase(), PronunciationScorer.confidenceFromLogProbs(it.createFloatArray()!!), it.createFloatArray()!!.toList(), name) } } finally { runCatching { from.close() }; t.join(2000) } }
}

/** Service vocal du téléphone ou de la TV. Il ouvre lui-même le micro et peut envoyer la voix à son fournisseur : accord parental exigé. */
class SystemRecognizer(private val context: Context) {
    val name = "Service vocal du système"
    fun available() = SpeechRecognizer.isRecognitionAvailable(context)
    suspend fun listen(onLevel: (Float) -> Unit, stop: () -> Boolean): SpeechOutcome = withContext(Dispatchers.Main) {
        if (!available()) return@withContext SpeechOutcome.EngineMissing("Aucun service vocal sur cet appareil", null)
        val onDevice = Build.VERSION.SDK_INT >= 31 && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
        val r = if (onDevice && Build.VERSION.SDK_INT >= 31) SpeechRecognizer.createOnDeviceSpeechRecognizer(context) else SpeechRecognizer.createSpeechRecognizer(context)
        try { withTimeoutOrNull(20_000) { coroutineScope { val watcher = launch { while (isActive) { delay(100); if (stop()) { r.stopListening(); break } } }
            val o = suspendCancellableCoroutine<SpeechOutcome> { c ->
                fun end(o: SpeechOutcome) { if (c.isActive) c.resume(o) }
                r.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(p: Bundle?) = Unit; override fun onBeginningOfSpeech() = Unit; override fun onRmsChanged(v: Float) = onLevel(((v + 2) / 12f).coerceIn(0f, 1f) * .3f); override fun onBufferReceived(b: ByteArray?) = Unit; override fun onEndOfSpeech() = Unit; override fun onPartialResults(p: Bundle?) = Unit; override fun onEvent(t: Int, p: Bundle?) = Unit
                    override fun onError(e: Int) = end(when (e) { SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechOutcome.NoSpeech(null); SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechOutcome.NoPermission; SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER -> SpeechOutcome.Error("Le service vocal a besoin d'Internet"); 12, 13 -> SpeechOutcome.EngineMissing("Le français n'est pas installé dans le service vocal", null); else -> SpeechOutcome.Error("Service vocal : erreur $e") })
                    override fun onResults(b: Bundle?) { val t = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull(); val k = b?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)?.firstOrNull()?.takeIf { it > 0f }; end(if (t.isNullOrBlank()) SpeechOutcome.NoSpeech(null) else SpeechOutcome.Heard(Recognition(t, k, engine = name), null)) }
                })
                r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true).putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)); c.invokeOnCancellation { r.cancel() }
            }; watcher.cancel(); o } } ?: SpeechOutcome.Error("Le service vocal ne répond pas") } finally { r.destroy(); onLevel(0f) }
    }
}

sealed interface SpeechOutcome {
    data class Heard(val recognition: Recognition, val audio: FloatArray?, val durationMs: Int = 0) : SpeechOutcome
    data class NoSpeech(val audio: FloatArray?, val tooQuiet: Boolean = false) : SpeechOutcome
    data object NoPermission : SpeechOutcome
    data object NoMicrophone : SpeechOutcome
    /** Le son est capté mais aucun moteur ne peut l'analyser : l'enfant s'écoute et compare. */
    data class EngineMissing(val reason: String, val audio: FloatArray?) : SpeechOutcome
    data class Error(val message: String) : SpeechOutcome
}
enum class CoachPhase { IDLE, LISTENING, ANALYSING }

/** Chaîne complète : micro, contrôle du signal, reconnaissance. Un seul usage à la fois. */
class SpeechCoach(private val mic: Mic, val local: LocalEngine, val system: SystemRecognizer, private val companion: CompanionManager, private val settings: SettingsStore, private val scope: CoroutineScope) {
    private val _phase = MutableStateFlow(CoachPhase.IDLE); val phase: StateFlow<CoachPhase> = _phase
    val level = MutableStateFlow(0f); private val busy = Mutex(); @Volatile private var stopAsked = false
    fun stop() { stopAsked = true; companion.stopListening() }

    /** Écoute puis analyse. [expected] ne sert qu'à juger la longueur attendue, jamais à influencer le moteur. */
    suspend fun listen(expected: String?, ar: String? = null, forceLocal: Boolean = false): SpeechOutcome {
        if (!busy.tryLock()) return SpeechOutcome.Error("Une écoute est déjà en cours")
        stopAsked = false; val s = settings.now()
        try {
            _phase.value = CoachPhase.LISTENING
            if (!forceLocal && s.micMode != MicMode.LOCAL && s.micMode != MicMode.SYSTEM && companion.tvConnected) return companion.ask(expected, ar, level) { _phase.value = CoachPhase.ANALYSING }
            if (!forceLocal && s.micMode == MicMode.COMPANION) return SpeechOutcome.Error("Le téléphone compagnon n'est pas connecté")
            if (!forceLocal && s.micMode == MicMode.SYSTEM && s.systemSpeechAllowed) return if (mic.hasPermission()) system.listen({ level.value = it }) { stopAsked } else SpeechOutcome.NoPermission
            if (mic.hasPermission() && local.unavailableReason() == null) scope.launch { local.warmUp() }
            val long = (expected?.split(" ")?.size ?: 0) > 12
            val cap = mic.record(s.micDevice, EndOfSpeech(s.silenceMs, if (long) 60_000 else 12_000), if (long) 60_000 else 12_000, { stopAsked }) { level.value = it }
            val x = when (cap) { is Capture.Ok -> cap.samples; Capture.NoPermission -> return SpeechOutcome.NoPermission; Capture.NoMicrophone -> return SpeechOutcome.NoMicrophone; is Capture.Busy -> return SpeechOutcome.Error(cap.message) }
            _phase.value = CoachPhase.ANALYSING
            return analyse(x, expected)
        } finally { level.value = 0f; _phase.value = CoachPhase.IDLE; busy.unlock() }
    }
    suspend fun analyse(x: FloatArray, expected: String?): SpeechOutcome {
        val q = AudioAnalysis.analyse(x); if (!q.hasSpeech) return SpeechOutcome.NoSpeech(x, q.tooQuiet || q.peak < .02f)
        val clean = AudioAnalysis.prepare(x, q); val speech = x.copyOfRange(maxOf(0, q.speechStart - 3200), minOf(x.size, q.speechEnd + 3200))
        local.unavailableReason()?.let { return SpeechOutcome.EngineMissing(it, speech) }
        return try { SpeechOutcome.Heard(local.recognize(clean, expected), speech, (q.speechEnd - q.speechStart) / 16) } catch (e: CancellationException) { throw e } catch (e: Throwable) { SpeechOutcome.EngineMissing(local.unavailableReason() ?: "Moteur vocal indisponible", speech) }
    }
}
