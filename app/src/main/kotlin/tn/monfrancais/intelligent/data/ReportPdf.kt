package tn.monfrancais.intelligent.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.res.ResourcesCompat
import tn.monfrancais.intelligent.R
import java.io.OutputStream

/** Rapport d'une ou plusieurs pages A4. Chaque ligne : style (h1, h2, p) et texte déjà traduit. */
object ReportPdf {
    enum class Style { H1, H2, P }
    fun write(context: Context, lines: List<Pair<Style, String>>, rtl: Boolean, out: OutputStream) {
        val doc = PdfDocument(); val w = 595; val h = 842; val m = 48f; var page: PdfDocument.Page? = null; var y = m; var n = 0
        fun start(): Canvas { page?.let { doc.finishPage(it) }; page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, ++n).create()); y = m; return page!!.canvas }
        val title = ResourcesCompat.getFont(context, R.font.baloo); val body = ResourcesCompat.getFont(context, if (rtl) R.font.baloo else R.font.andika); var c = start()
        lines.forEach { (s, t) -> val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = if (s == Style.P) body else title; textSize = when (s) { Style.H1 -> 22f; Style.H2 -> 15f; Style.P -> 11f }; color = if (s == Style.P) 0xFF222222.toInt() else 0xFF1B5A96.toInt() }
            val l = StaticLayout.Builder.obtain(t, 0, t.length, p, (w - 2 * m).toInt()).setAlignment(Layout.Alignment.ALIGN_NORMAL).setTextDirection(if (rtl) TextDirectionHeuristics.RTL else TextDirectionHeuristics.LTR).build()
            if (s == Style.H2) y += 10; if (y + l.height > h - m) c = start(); c.save(); c.translate(m, y); l.draw(c); c.restore(); y += l.height + 4 }
        page?.let { doc.finishPage(it) }; doc.writeTo(out); doc.close()
    }
}
