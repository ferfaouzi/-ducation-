package tn.monfrancais.intelligent.writing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tn.monfrancais.domain.*
import java.io.File
import kotlin.math.max

/** Moteur de lecture, en C (voir src/main/cpp/lecture.c). */
internal object Ink { external fun open(model: ByteArray): Long; external fun run(handle: Long, input: FloatArray, width: Int): FloatArray?; external fun close(handle: Long)
    val loaded by lazy { runCatching { System.loadLibrary("onnxruntime"); System.loadLibrary("lecture"); true }.getOrElse { false } } }

/** Analyse d'une photo de cahier, entièrement sur l'appareil. La photo est effacée tout de suite après. */
class NotebookReader(private val context: Context) {
    private val lock = Mutex()
    sealed interface Outcome { data class Again(val why: Retake) : Outcome; data class Done(val report: WritingReport, val page: Bitmap, val canRead: Boolean) : Outcome; data object Unreadable : Outcome }

    suspend fun analyse(photo: File, expected: String, before: Float? = null): Outcome = lock.withLock { withContext(Dispatchers.Default) {
        val bmp = load(photo) ?: return@withContext Outcome.Unreadable; photo.delete(); analyse(bmp, expected, before) } }
    suspend fun analyse(bmp: Bitmap, expected: String, before: Float? = null): Outcome = withContext(Dispatchers.Default) {
        when (val s = PageReader.scan(gray(bmp))) { is ScanResult.Again -> Outcome.Again(s.why)
            is ScanResult.Ok -> withReader { r -> Outcome.Done(WritingCoach.report(s.scan, r, expected, before), picture(s.scan), r != null) } } }

    private fun <T> withReader(f: (HandwritingReader?) -> T): T { val h = if (Ink.loaded) runCatching { Ink.open(context.assets.open("asr/lecture/lecteur.onnx").use { it.readBytes() }) }.getOrDefault(0L) else 0L; if (h == 0L) return f(null)
        val codec = ReaderCodec(context.assets.open("asr/lecture/lecteur.txt").use { it.readBytes().decodeToString() })
        try { return f { l -> val (x, w) = codec.input(l); Ink.run(h, x, w)?.let(codec::decode) } } finally { Ink.close(h) } }
    private fun gray(b: Bitmap): Gray { val px = IntArray(b.width * b.height); b.getPixels(px, 0, b.width, 0, 0, b.width, b.height); for (i in px.indices) { val c = px[i]; px[i] = ((c shr 16 and 255) * 77 + (c shr 8 and 255) * 151 + (c and 255) * 28) shr 8 }; return Gray(b.width, b.height, px) }
    /** Page redressée autour de l'écriture, pour montrer ce qui a été regardé. */
    private fun picture(s: PageScan): Bitmap { val m = (s.lines.maxOf { it.xHeight } * 1.6f).toInt(); val g = s.page.crop(s.lines.minOf { it.x0 } - m, s.lines.minOf { it.y0 } - m, s.lines.maxOf { it.x1 } + m, s.lines.maxOf { it.y1 } + m); val k = 900f / max(g.w, g.h); val r = if (k < 1) g.resize((g.w * k).toInt(), (g.h * k).toInt()) else g
        return Bitmap.createBitmap(IntArray(r.px.size) { val v = r.px[it].coerceIn(0, 255); -0x1000000 or (v shl 16) or (v shl 8) or v }, r.w, r.h, Bitmap.Config.ARGB_8888) }
    companion object {
        fun load(f: File, side: Int = 1700): Bitmap? = runCatching { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f.path, o); if (o.outWidth <= 0) return null; var n = 1; while (max(o.outWidth, o.outHeight) / (n * 2) >= side) n *= 2
            val b = BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = n }) ?: return null
            @Suppress("DEPRECATION") val a = when (ExifInterface(f.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) { 3 -> 180f; 6 -> 90f; 8 -> 270f; else -> 0f }; if (a == 0f) b else Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(a) }, true) }.getOrNull()
    }
}
