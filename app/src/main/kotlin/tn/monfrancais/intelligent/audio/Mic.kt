package tn.monfrancais.intelligent.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.*
import android.os.Build
import kotlinx.coroutines.*
import tn.monfrancais.domain.AudioAnalysis
import tn.monfrancais.domain.EndOfSpeech
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class MicDevice(val id: Int, val type: Int, val name: String) {
    val kind get() = when (type) { AudioDeviceInfo.TYPE_BUILTIN_MIC -> "Intégré"; AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_ACCESSORY -> "USB"; AudioDeviceInfo.TYPE_BLUETOOTH_SCO, 26 -> "Bluetooth"; AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Casque"; else -> "Autre ($type)" }
}
sealed interface Capture { data class Ok(val samples: FloatArray, val source: String) : Capture; data object NoPermission : Capture; data object NoMicrophone : Capture; data class Busy(val message: String) : Capture }

class Mic(private val context: Context) {
    fun hasPermission() = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    fun devices(): List<MicDevice> = context.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_INPUTS).filter { it.type != AudioDeviceInfo.TYPE_TELEPHONY && it.type != AudioDeviceInfo.TYPE_FM_TUNER && it.type != AudioDeviceInfo.TYPE_TV_TUNER && it.type != 25 && it.type != AudioDeviceInfo.TYPE_HDMI }.map { MicDevice(it.id, it.type, it.productName?.toString() ?: "") }

    /** Enregistre jusqu'à la fin de la parole, [stop] ou la durée maximale. Rien n'est écrit sur le disque. */
    @SuppressLint("MissingPermission")
    suspend fun record(deviceId: Int = 0, end: EndOfSpeech? = EndOfSpeech(), maxMs: Int = 12_000, stop: () -> Boolean = { false }, onLevel: (Float) -> Unit = {}): Capture = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext Capture.NoPermission
        if (devices().isEmpty() && !context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) return@withContext Capture.NoMicrophone
        val rate = AudioAnalysis.SAMPLE_RATE; val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT); if (min <= 0) return@withContext Capture.NoMicrophone
        var rec: AudioRecord? = null
        for (src in intArrayOf(MediaRecorder.AudioSource.VOICE_RECOGNITION, MediaRecorder.AudioSource.MIC)) { rec = runCatching { AudioRecord(src, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min * 2, rate)) }.getOrNull(); if (rec?.state == AudioRecord.STATE_INITIALIZED) break; rec?.release(); rec = null }
        val r = rec ?: return@withContext Capture.NoMicrophone
        try {
            if (deviceId != 0) context.getSystemService(AudioManager::class.java).getDevices(AudioManager.GET_DEVICES_INPUTS).find { it.id == deviceId }?.let { r.preferredDevice = it }
            r.startRecording(); if (r.recordingState != AudioRecord.RECORDSTATE_RECORDING) return@withContext Capture.Busy("Microphone occupé")
            val chunk = ShortArray(rate / 50); val out = FloatArray(rate * maxMs / 1000); var n = 0
            while (isActive && !stop() && n < out.size) {
                val k = r.read(chunk, 0, chunk.size); if (k < 0) return@withContext Capture.Busy("Microphone perdu ($k)"); if (k == 0) continue
                val from = n; for (i in 0 until k) if (n < out.size) out[n++] = chunk[i] / 32768f
                val l = AudioAnalysis.rms(out, from, n); onLevel(l); if (end?.feed(l, k * 1000 / rate) == true) break
            }
            ensureActive(); val name = if (Build.VERSION.SDK_INT >= 24) r.routedDevice?.productName?.toString() ?: "" else ""
            Capture.Ok(out.copyOf(n), name)
        } catch (e: CancellationException) { throw e } catch (e: Exception) { Capture.Busy(e.message ?: "Microphone indisponible") } finally { runCatching { r.stop() }; r.release(); onLevel(0f) }
    }
}

object Wav {
    fun write(f: File, x: FloatArray, rate: Int = 16000) { f.parentFile?.mkdirs(); val b = ByteBuffer.allocate(44 + x.size * 2).order(ByteOrder.LITTLE_ENDIAN); b.put("RIFF".toByteArray()).putInt(36 + x.size * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(1).putInt(rate).putInt(rate * 2).putShort(2).putShort(16).put("data".toByteArray()).putInt(x.size * 2); for (v in x) b.putShort((v.coerceIn(-1f, 1f) * 32767).toInt().toShort()); f.writeBytes(b.array()) }
    fun read(f: File): FloatArray = RandomAccessFile(f, "r").use { r -> val b = ByteArray((r.length() - 44).coerceAtLeast(0).toInt()); r.seek(44); r.readFully(b); val s = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer(); FloatArray(s.remaining()) { s.get(it) / 32768f } }
}
