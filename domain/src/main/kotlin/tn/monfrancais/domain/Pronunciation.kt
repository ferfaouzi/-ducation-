package tn.monfrancais.domain

import kotlin.math.exp
import kotlin.math.max

/** Ce que rend un moteur de reconnaissance. [confidence] vaut null si le moteur ne la fournit pas. */
data class Recognition(val text: String, val confidence: Float? = null, val tokenTimesSec: List<Float> = emptyList(), val engine: String = "")

enum class WordStatus { OK, REVIEW, NOT_HEARD }
data class WordResult(val text: String, val status: WordStatus)
enum class Verdict { SUCCESS, CLOSE, UNSURE, NO_SPEECH }

/** [similarity] mesure la ressemblance entre les sons du texte attendu et ceux du texte reconnu. Ce n'est pas une note phonétique. */
data class PronunciationResult(
    val expected: String, val recognized: String, val words: List<WordResult>, val verdict: Verdict, val similarity: Float,
    val confidence: Float?, val completeness: Float, val hints: List<SoundHint>, val engine: String, val pauses: Int = 0, val durationMs: Int = 0,
)
/** Deux sons que le moteur a échangés. À présenter comme une piste, jamais comme une certitude. */
data class SoundHint(val expected: String, val heard: String, val word: String)

object PronunciationScorer {
    private val soundName = mapOf("y" to "u", "u" to "ou", "e" to "é", "E" to "è", "O~" to "on", "A~" to "an", "E~" to "in", "S" to "ch", "Z" to "j", "2" to "eu", "J" to "gn", "R" to "r", "@" to "e")
    private val confusable = listOf("p b", "f v", "y u", "y i", "e E", "e i", "O~ A~", "E~ A~", "O~ o", "A~ a", "E~ E", "S Z", "s z", "t d", "k g", "2 o", "2 @", "2 y", "@ e", "J n", "R l", "S s", "o u", "@ y", "n m", "H w")
        .flatMap { val (a, b) = it.split(" "); listOf(a to b, b to a) }.toSet()
    private val teachable = setOf("p b", "f v", "y u", "e E", "O~ A~", "E~ A~", "S Z").flatMap { val (a, b) = it.split(" "); listOf(a to b, b to a) }.toSet()
    /** Échanges qui changent le sens d'un mot. é/è n'y est pas : la différence varie selon les accents et n'est pas pénalisée. */
    private val distinctive = teachable - setOf("e" to "E", "E" to "e")
    private val articles = setOf("le", "la", "l'", "les", "un", "une", "des", "de", "du", "d'")

    private fun sub(a: String, b: String) = when { a == b -> 0f; (a to b) in confusable -> .5f; else -> 1f }
    private fun del(p: String) = if (p == "@") .1f else 1f

    /** Aligne les sons attendus sur la meilleure fenêtre des sons reconnus : ce qui est dit avant ou après n'est pas pénalisé. */
    fun score(expected: String, rec: Recognition, minConfidence: Float = .45f, durationMs: Int = 0): PronunciationResult {
        val ew = French.words(expected); val ep = ew.flatMapIndexed { i, w -> French.phones(w).map { i to it } }
        val heardWords = French.words(rec.text).map { French.phones(it) }.filter { it.isNotEmpty() }; val rp = heardWords.flatten()
        // On peut commencer et finir n'importe où, mais seulement entre deux mots : « l'eau » n'est pas dans « stylo ».
        val head = FloatArray(rp.size + 1); val tail = FloatArray(rp.size + 1)
        var at = 0; for (hw in heardWords) { for (k in hw.indices) { head[at + k] = .7f * k; tail[at + k] = if (k == 0) 0f else .7f * (hw.size - k) }; at += hw.size }
        val n = ep.size; val m = rp.size
        val d = Array(n + 1) { FloatArray(m + 1) }
        for (j in 0..m) d[0][j] = head[j]
        for (i in 1..n) d[i][0] = d[i - 1][0] + del(ep[i - 1].second)
        for (i in 1..n) for (j in 1..m) d[i][j] = minOf(d[i - 1][j - 1] + sub(ep[i - 1].second, rp[j - 1]), d[i - 1][j] + del(ep[i - 1].second), d[i][j - 1] + if (rp[j - 1] == "@") .1f else .7f)
        val end = (0..m).minByOrNull { d[n][it] + tail[it] } ?: 0; val best = d[n][end] + tail[end]; var j = end; var i = n
        val cost = FloatArray(ew.size); val weight = FloatArray(ew.size); ep.forEach { (w, p) -> weight[w] += del(p) }
        val hints = ArrayList<SoundHint>(); val review = HashSet<Int>(); var matched = 0
        while (i > 0) {
            val (w, p) = ep[i - 1]
            if (j > 0 && d[i][j] == d[i - 1][j - 1] + sub(p, rp[j - 1])) {
                val c = sub(p, rp[j - 1]); cost[w] += c; if (c < 1f) matched++; if ((p to rp[j - 1]) in distinctive) review += w
                if ((p to rp[j - 1]) in teachable) hints += SoundHint(soundName[p] ?: p, soundName[rp[j - 1]] ?: rp[j - 1], ew[w])
                i--; j--
            } else if (d[i][j] == d[i - 1][j] + del(p)) { cost[w] += del(p); i-- }
            else { j-- }
        }
        val total = weight.sum(); val sim = if (total == 0f) 0f else (1f - best / total).coerceIn(0f, 1f)
        val results = ew.mapIndexed { k, w ->
            val r = if (weight[k] == 0f) 1f else 1f - cost[k] / weight[k]
            WordResult(w, when { r >= .8f && k !in review -> WordStatus.OK; r >= .45f -> WordStatus.REVIEW; else -> WordStatus.NOT_HEARD })
        }
        val content = results.filterIndexed { k, _ -> ew[k] !in articles || ew.size == 1 }
        val conf = rec.confidence
        val verdict = when {
            m == 0 -> Verdict.UNSURE
            sim >= .82f && content.all { it.status == WordStatus.OK } -> Verdict.SUCCESS
            sim < .5f || (conf != null && conf < minConfidence) -> Verdict.UNSURE
            else -> Verdict.CLOSE
        }
        return PronunciationResult(expected, rec.text, results, verdict, sim, conf, if (n == 0) 0f else matched / n.toFloat(),
            if (verdict == Verdict.CLOSE) hints.reversed().distinct() else emptyList(), rec.engine, pauses(rec.tokenTimesSec), durationMs)
    }

    fun noSpeech(expected: String, engine: String = "") = PronunciationResult(expected, "", French.words(expected).map { WordResult(it, WordStatus.NOT_HEARD) }, Verdict.NO_SPEECH, 0f, null, 0f, emptyList(), engine)
    private fun pauses(t: List<Float>) = t.zipWithNext().count { (a, b) -> b - a > .7f }
    fun confidenceFromLogProbs(lp: FloatArray?): Float? = if (lp == null || lp.isEmpty()) null else exp(lp.average()).toFloat().coerceIn(0f, 1f)

    /** Réponse libre dans un dialogue : la proposition la plus proche, ou null si rien ne ressemble assez. */
    fun bestMatch(options: List<String>, rec: Recognition): Pair<Int, PronunciationResult>? =
        options.mapIndexed { i, o -> i to score(o, rec) }.maxByOrNull { it.second.similarity }?.takeIf { it.second.similarity >= .6f }
}

/** Analyse du signal brut, avant toute reconnaissance. */
object AudioAnalysis {
    const val SAMPLE_RATE = 16000
    data class Quality(val peak: Float, val rms: Float, val noiseFloor: Float, val clipped: Boolean, val speechStart: Int, val speechEnd: Int) {
        val hasSpeech get() = speechEnd - speechStart > SAMPLE_RATE / 8
        val tooQuiet get() = !hasSpeech && rms < .004f
        val noisy get() = noiseFloor > .03f
    }
    fun rms(x: FloatArray, from: Int = 0, to: Int = x.size): Float { if (to <= from) return 0f; var s = 0.0; for (i in from until to) s += x[i] * x[i]; return kotlin.math.sqrt(s / (to - from)).toFloat() }

    fun analyse(x: FloatArray): Quality {
        val f = SAMPLE_RATE / 50; val n = x.size / f
        if (n == 0) return Quality(0f, 0f, 0f, false, 0, 0)
        val e = FloatArray(n) { rms(x, it * f, (it + 1) * f) }; val sorted = e.sorted(); val floor = sorted[n / 10]
        val thr = max(.008f, floor * 3f); val peak = x.maxOf { kotlin.math.abs(it) }
        val clip = x.count { kotlin.math.abs(it) > .985f } > x.size / 500
        var a = -1; var b = -1
        for (i in e.indices) if (e[i] > thr && ((i > 0 && e[i - 1] > thr) || (i + 1 < n && e[i + 1] > thr))) { if (a < 0) a = i; b = i }
        return Quality(peak, rms(x), floor, clip, max(0, a * f), if (b < 0) 0 else minOf(x.size, (b + 1) * f))
    }

    /** Garde la parole avec une marge, ramène le niveau, et ajoute du silence dont le moteur a besoin. */
    fun prepare(x: FloatArray, q: Quality): FloatArray {
        val m = SAMPLE_RATE / 4; val a = max(0, q.speechStart - m); val b = minOf(x.size, q.speechEnd + m)
        val g = if (q.peak > 0.01f) minOf(8f, .7f / q.peak) else 1f; val pad = SAMPLE_RATE * 2 / 5
        val out = FloatArray(pad + (b - a) + pad); for (i in a until b) out[pad + i - a] = x[i] * g
        return out
    }
}

/** Détecte la fin de la parole pendant l'enregistrement. */
class EndOfSpeech(private val silenceMs: Int = 1400, private val maxMs: Int = 12000, private val noSpeechMs: Int = 7000) {
    private var elapsed = 0; private var voiced = 0; private var silent = 0; private var floor = .01f
    fun feed(level: Float, ms: Int): Boolean {
        elapsed += ms; floor = if (level < floor) level * .5f + floor * .5f else floor * .9995f + level * .0005f
        if (level > max(.012f, floor * 3f)) { voiced += ms; silent = 0 } else silent += ms
        return elapsed >= maxMs || (voiced >= 160 && silent >= silenceMs) || (voiced < 160 && elapsed >= noSpeechMs)
    }
}
