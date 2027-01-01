package tn.monfrancais.intelligent.audio

import android.content.Context
import android.media.*
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import tn.monfrancais.domain.audioKey
import java.util.Locale
import kotlin.coroutines.resume

const val VOICE_F = "f"; const val VOICE_M = "m"; const val VOICE_SYSTEM = "s"
interface TextToSpeechEngine { suspend fun speak(text: String, languageTag: String, speed: Float): Boolean; fun stop() }

/** Synthèse du système : seulement pour les textes sans enregistrement (contenus importés, arabe). */
class SystemTts(context: Context) : TextToSpeechEngine {
    val ready = CompletableDeferred<Boolean>(); private var pending: CancellableContinuation<Boolean>? = null
    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { s -> ready.complete(s == TextToSpeech.SUCCESS) }
    init { tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() { override fun onStart(id: String?) = Unit; override fun onDone(id: String?) = end(true); @Deprecated("") override fun onError(id: String?) = end(false); override fun onError(id: String?, code: Int) = end(false) }) }
    private fun end(ok: Boolean) { val p = pending; pending = null; if (p?.isActive == true) p.resume(ok) }
    suspend fun supports(tag: String) = withTimeoutOrNull(4000) { ready.await() } == true && runCatching { tts.isLanguageAvailable(Locale.forLanguageTag(tag)) >= TextToSpeech.LANG_AVAILABLE }.getOrDefault(false)
    override suspend fun speak(text: String, languageTag: String, speed: Float): Boolean { if (!supports(languageTag)) return false; tts.language = Locale.forLanguageTag(languageTag); tts.setSpeechRate(speed)
        return suspendCancellableCoroutine { c -> pending = c; c.invokeOnCancellation { tts.stop() }; if (tts.speak(text, TextToSpeech.QUEUE_FLUSH, Bundle(), "u${System.nanoTime()}") != TextToSpeech.SUCCESS) end(false) } }
    override fun stop() { runCatching { tts.stop() }; end(false) }
}

/** Lit les enregistrements fournis avec l'application, sinon la voix du système. */
class Speaker(private val context: Context, private val scope: CoroutineScope) {
    val tts by lazy { SystemTts(context) }
    /** Texte en cours de lecture et position, pour surligner les mots. */
    val playing = MutableStateFlow<String?>(null); val positionMs = MutableStateFlow(0)
    /** Vrai si le dernier texte n'a pu être lu : l'écran affiche alors un message. */
    val unavailable = MutableStateFlow(false)
    private var job: Job? = null; private var player: MediaPlayer? = null

    fun play(text: String, speed: Float = 1f, lang: String = "fr-FR", voice: String = VOICE_F) { job?.cancel(); job = scope.launch { say(text, speed, lang, voice) } }
    fun playAll(texts: List<Pair<String, String>>, speed: Float = 1f) { job?.cancel(); job = scope.launch { texts.forEach { (t, l) -> say(t, speed, l) } } }
    fun stop() { job?.cancel(); player?.let { p -> runCatching { p.stop() } } }

    /** [voice] : voix féminine ou masculine enregistrée, ou voix française de l'appareil. Une voix absente est remplacée par la voix féminine. */
    suspend fun say(text: String, speed: Float = 1f, lang: String = "fr-FR", voice: String = VOICE_F): Boolean = withContext(Dispatchers.Main) {
        if (text.isBlank()) return@withContext true
        playing.value = text; positionMs.value = 0
        try { val ok = (voice == VOICE_SYSTEM && lang.startsWith("fr") && !text.matches(SPELLED) && tts.speak(text, lang, speed)) || (lang.startsWith("fr") && ((voice == VOICE_M && asset(text, speed, "audio_m")) || asset(text, speed, "audio"))) || tts.speak(text.substringAfter(':', text).takeIf { text.matches(SPELLED) } ?: text, lang, speed); unavailable.value = !ok; ok } finally { if (playing.value == text) playing.value = null }
    }
    private suspend fun asset(text: String, speed: Float, folder: String): Boolean {
        val fd = runCatching { context.assets.openFd("$folder/${audioKey(text)}.ogg") }.getOrNull() ?: return false
        val p = MediaPlayer(); player = p
        return try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            fd.use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            suspendCancellableCoroutine { c -> p.setOnPreparedListener { if (c.isActive) c.resume(true) }; p.setOnErrorListener { _, _, _ -> if (c.isActive) c.resume(false); true }; p.prepareAsync() } || return false
            if (speed != 1f) runCatching { p.playbackParams = PlaybackParams().setSpeed(speed) }
            val end = CompletableDeferred<Unit>(); p.setOnCompletionListener { end.complete(Unit) }; p.setOnErrorListener { _, _, _ -> end.complete(Unit); true }; p.start()
            val limit = System.currentTimeMillis() + (p.duration / speed).toLong() + 3000
            while (!end.isCompleted && System.currentTimeMillis() < limit) { positionMs.value = p.currentPosition; delay(40) }
            true
        } catch (e: CancellationException) { throw e } catch (e: Exception) { false } finally { runCatching { p.release() }; if (player === p) player = null }
    }

    /** Réécoute de la voix de l'enfant, depuis la mémoire. */
    suspend fun playPcm(x: FloatArray, rate: Int = 16000) = withContext(Dispatchers.IO) {
        if (x.isEmpty()) return@withContext; val s = ShortArray(x.size) { (x[it].coerceIn(-1f, 1f) * 32767).toInt().toShort() }
        val t = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(s.size * 2).build()
        try { t.write(s, 0, s.size); t.play(); delay(s.size * 1000L / rate + 150) } finally { t.release() }
    }
}

private val SPELLED = Regex("(letter|sound|syll):.*")
