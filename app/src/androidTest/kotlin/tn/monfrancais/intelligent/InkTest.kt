package tn.monfrancais.intelligent

import android.graphics.*
import androidx.core.content.res.ResourcesCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import tn.monfrancais.domain.Retake
import tn.monfrancais.intelligent.writing.NotebookReader

/** Lecture du cahier avec le vrai moteur, sur le vrai système. L'image est dessinée, ce n'est pas une photo. */
@RunWith(AndroidJUnit4::class)
class InkTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    private fun page(t: String): Bitmap { val b = Bitmap.createBitmap(1100, 500, Bitmap.Config.ARGB_8888); val c = Canvas(b); c.drawColor(Color.rgb(250, 249, 244)); val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = Color.rgb(185, 195, 230); p.strokeWidth = 1.5f; for (y in 60..480 step 20) c.drawLine(0f, y.toFloat(), 1100f, y.toFloat(), p); p.color = Color.rgb(35, 45, 120); p.typeface = ResourcesCompat.getFont(ctx, R.font.cursive); p.textSize = 60f; c.drawText(t, 130f, 260f, p); return b }
    @Test fun litUneLigne() = runBlocking { val t0 = System.currentTimeMillis(); val r = NotebookReader(ctx).analyse(page("Je mange une pomme."), "Je mange une pomme."); val ms = System.currentTimeMillis() - t0; r as NotebookReader.Outcome.Done; android.util.Log.i("ENCRE", "${r.report.read} en $ms ms"); assertTrue("moteur absent", r.canRead); assertEquals(r.report.toString(), 1f, r.report.match, 0f) }
    @Test fun refuseUnePageVide() = runBlocking { assertEquals(Retake.EMPTY, (NotebookReader(ctx).analyse(page(""), "le chat") as NotebookReader.Outcome.Again).why) }
}
