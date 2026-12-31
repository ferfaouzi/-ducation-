package tn.monfrancais.intelligent.audio

import android.app.Service
import android.content.Intent
import android.os.*
import com.k2fsa.sherpa.onnx.*
import tn.monfrancais.domain.AudioAnalysis
import java.io.DataInputStream

/** Le moteur vocal prend plus de 300 Mo et contient du code natif. Il vit dans son propre processus :
 *  s'il manque de mémoire ou s'arrête, la leçon continue et l'enfant garde ses réponses à toucher. */
class VoiceService : Service() {
    companion object { const val LOAD = 1; const val DECODE = 2 }
    private var rec: OnlineRecognizer? = null
    private fun load() = rec ?: OnlineRecognizer(assets, OnlineRecognizerConfig(modelConfig = OnlineModelConfig(transducer = OnlineTransducerModelConfig(encoder = "asr/encoder.onnx", decoder = "asr/decoder.onnx", joiner = "asr/joiner.onnx"), tokens = "asr/tokens.txt", numThreads = Runtime.getRuntime().availableProcessors().coerceIn(1, 4)), enableEndpoint = false)).also { rec = it }
    private val binder = object : Binder() {
        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            if (code != LOAD && code != DECODE || reply == null) return super.onTransact(code, data, reply, flags)
            try { synchronized(this) {
                if (code == LOAD) { load(); reply.writeString("") } else {
                    val n = data.readInt(); val x = FloatArray(n); val b = ByteArray(n * 2)
                    DataInputStream(ParcelFileDescriptor.AutoCloseInputStream(ParcelFileDescriptor.CREATOR.createFromParcel(data))).use { it.readFully(b) }
                    for (i in 0 until n) x[i] = ((b[2 * i].toInt() and 255) or (b[2 * i + 1].toInt() shl 8)) / 32768f
                    val r = load(); val s = r.createStream("")
                    try { s.acceptWaveform(x, AudioAnalysis.SAMPLE_RATE); s.acceptWaveform(FloatArray(12_800), AudioAnalysis.SAMPLE_RATE); s.inputFinished(); while (r.isReady(s)) r.decode(s); val o = r.getResult(s)
                        reply.writeString(""); reply.writeString(o.text); reply.writeFloatArray(o.ysProbs); reply.writeFloatArray(o.timestamps) } finally { s.release() }
                } } } catch (e: Throwable) { reply.setDataSize(0); reply.setDataPosition(0); reply.writeString(e.message ?: e.javaClass.simpleName) }
            return true
        }
    }
    override fun onBind(intent: Intent?): IBinder = binder
    /** Plus personne n'écoute : le processus rend sa mémoire tout de suite. */
    override fun onDestroy() { super.onDestroy(); Process.killProcess(Process.myPid()) }
}
