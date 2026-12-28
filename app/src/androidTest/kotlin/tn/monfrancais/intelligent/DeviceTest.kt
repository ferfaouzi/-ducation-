package tn.monfrancais.intelligent

import android.content.Context
import android.media.*
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.audio.*
import tn.monfrancais.intelligent.data.*
import java.io.ByteArrayOutputStream
import java.nio.ByteOrder

/** Ce qui ne peut se vérifier que sur un vrai Android : moteur vocal natif, codecs, PDF, coffre à clés. */
@RunWith(AndroidJUnit4::class)
class DeviceTest {
    private val ctx get() = ApplicationProvider.getApplicationContext<Context>()
    /** Décode un enregistrement de l'application en 16 kHz mono. */
    private fun pcm(text: String): FloatArray { val fd = ctx.assets.openFd("audio/${audioKey(text)}.ogg"); val ex = MediaExtractor().apply { setDataSource(fd.fileDescriptor, fd.startOffset, fd.length); selectTrack(0) }; val f = ex.getTrackFormat(0); val c = MediaCodec.createDecoderByType(f.getString(MediaFormat.KEY_MIME)!!).apply { configure(f, null, null, 0); start() }; val out = ArrayList<Float>(); val info = MediaCodec.BufferInfo(); var eos = false; var rate = f.getInteger(MediaFormat.KEY_SAMPLE_RATE); var ch = f.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
        while (true) { if (!eos) { val i = c.dequeueInputBuffer(10_000); if (i >= 0) { val n = ex.readSampleData(c.getInputBuffer(i)!!, 0); if (n < 0) { c.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); eos = true } else { c.queueInputBuffer(i, 0, n, ex.sampleTime, 0); ex.advance() } } }
            val o = c.dequeueOutputBuffer(info, 10_000); if (o == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) { rate = c.outputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE); ch = c.outputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT) } else if (o >= 0) { val b = c.getOutputBuffer(o)!!.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer(); while (b.remaining() >= ch) { out += b.get() / 32768f; repeat(ch - 1) { b.get() } }; c.releaseOutputBuffer(o, false); if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break } }
        c.release(); ex.release(); val k = rate / 16000; return FloatArray(out.size / k) { i -> var s = 0f; for (j in 0 until k) s += out[i * k + j]; s / k } }

    @Test fun reconnaissanceVocaleSurLAppareil() = runBlocking { val e = LocalEngine(ctx); assertNull(e.unavailableReason()); val coach = App::class.java.cast(ctx.applicationContext)!!.container.coach
        for (t in listOf("la pomme", "Mimi est un petit chat.")) { val x = pcm(t); val t0 = System.currentTimeMillis(); val o = coach.analyse(FloatArray(4800) + x + FloatArray(4800), t); val ms = System.currentTimeMillis() - t0; assertTrue("$t : $o", o is SpeechOutcome.Heard); val r = PronunciationScorer.score(t, (o as SpeechOutcome.Heard).recognition); android.util.Log.i("MFI", "« $t » → « ${r.recognized} » ${r.verdict} ${r.confidence} en $ms ms pour ${x.size / 16} ms de son"); assertEquals(t, Verdict.SUCCESS, r.verdict)
            assertNotEquals("Un autre mot ne doit pas être accepté", Verdict.SUCCESS, PronunciationScorer.score("la fourmi", o.recognition).verdict) }
        assertTrue(coach.analyse(FloatArray(32000), "la pomme") is SpeechOutcome.NoSpeech) }
    @Test fun rapportPdfEnFrancaisEtEnArabe() { for (rtl in listOf(false, true)) { val o = ByteArrayOutputStream(); ReportPdf.write(ctx, List(80) { ReportPdf.Style.P to if (rtl) "تقرير الطفل رقم $it" else "Ligne du rapport $it" }, rtl, o); val b = o.toByteArray(); assertEquals("%PDF", String(b, 0, 4)); assertTrue(b.size > 2000) } }
    @Test fun coffreACles() { val s = byteArrayOf(1, 2, 3, 4); val x = Vault.seal(s); assertFalse(x.contentEquals(s)); assertArrayEquals(s, Vault.open(x)); x[x.size - 1] = (x.last() + 1).toByte(); assertNull(Vault.open(x)) }
    @Test fun voixEnregistreeSeLit() = runBlocking { val sp = Speaker(ctx, this); assertTrue(withTimeout(60_000) { withContext(Dispatchers.Main) { sp.say("la pomme") } }); assertFalse(sp.unavailable.value) }
}
