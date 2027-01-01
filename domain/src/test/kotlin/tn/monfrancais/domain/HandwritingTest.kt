package tn.monfrancais.domain

import ai.onnxruntime.*
import java.awt.*
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.awt.image.ConvolveOp
import java.awt.image.Kernel
import java.io.File
import java.nio.FloatBuffer
import java.util.Random
import kotlin.test.*

/** Photos de cahier fabriquées : papier, lignes Seyès, écriture cursive irrégulière, ombre, perspective, flou. Ce ne sont pas des photos d'enfants. */
class HandwritingTest {
    private val assets = File("../app/src/main/assets/asr/lecture"); private val codec = ReaderCodec(File(assets, "lecteur.txt").readText())
    private val reader by lazy { val env = OrtEnvironment.getEnvironment(); val s = env.createSession(File(assets, "lecteur.onnx").path); HandwritingReader { l -> val (x, w) = codec.input(l); OnnxTensor.createTensor(env, FloatBuffer.wrap(x), longArrayOf(1, 3, 48, w.toLong())).use { t -> s.run(mapOf(s.inputNames.first() to t)).use { r -> val b = (r[0] as OnnxTensor).floatBuffer; codec.decode(FloatArray(b.remaining()).also(b::get)) } } } }
    private val font = Font.createFont(Font.TRUETYPE_FONT, File("../app/src/main/res/font/cursive.ttf"))

    /** [wobble] : irrégularité de hauteur et de position, en points ; [off] : décalage par rapport à la ligne. */
    private fun sheet(vararg text: String, wobble: Float = 0f, off: Float = 0f, w: Int = 1100, h: Int = 700, rules: Boolean = true, size: Float = 60f, x: Float = 130f, sizes: (Int) -> Float = { 1f }, slope: Double = .0): BufferedImage { val im = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); val g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.color = Color(250, 249, 244); g.fillRect(0, 0, w, h); val r = Random(4)
        if (rules) { for (y in 60 until h step 20) { g.color = if ((y - 60) % 80 == 0) Color(150, 140, 200) else Color(200, 210, 240); g.stroke = BasicStroke(if ((y - 60) % 80 == 0) 2f else 1.2f); g.drawLine(0, y, w, y) }; for (xx in 110 until w step 80) { g.color = Color(190, 185, 225); g.drawLine(xx, 0, xx, h) }; g.color = Color(230, 120, 130); g.stroke = BasicStroke(2f); g.drawLine(110, 0, 110, h) }
        text.forEachIndexed { i, t -> var cx = x; val by = 220f + 160f * i + off; t.split(' ').forEachIndexed { k, word -> val f = font.deriveFont(size * sizes(k)); val old = g.transform; g.translate(cx.toDouble(), by + wobble * r.nextGaussian().coerceIn(-1.5, 1.5) - slope * (cx - x)); g.color = Color(35, 45, 120); g.font = f; g.drawString(word, 0, 0); g.transform = old; cx += g.getFontMetrics(f).stringWidth(word) + size * .55f } }; g.dispose(); return im }
    private fun photo(s: BufferedImage, angle: Double = 1.5, shade: Boolean = true, blur: Int = 0, table: Boolean = false, light: Float = 1f): Gray { val m = if (table) 160 else 0; val im = BufferedImage(s.width + 2 * m, s.height + 2 * m, BufferedImage.TYPE_INT_RGB); val g = im.createGraphics(); g.color = if (table) Color(90, 60, 40) else Color(250, 249, 244); g.fillRect(0, 0, im.width, im.height); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(s, AffineTransform().apply { translate(m.toDouble(), m.toDouble()); rotate(Math.toRadians(angle), s.width / 2.0, s.height / 2.0); if (table) shear(.04, .03) }, null); g.dispose()
        var b = im; repeat(blur) { val n = 7; b = ConvolveOp(Kernel(n, n, FloatArray(n * n) { 1f / (n * n) }), ConvolveOp.EDGE_NO_OP, null).filter(b, null) }; val r = Random(2); return Gray(b.width, b.height, IntArray(b.width * b.height) { i -> val c = b.getRGB(i % b.width, i / b.width); val v = .3 * (c shr 16 and 255) + .59 * (c shr 8 and 255) + .11 * (c and 255); val sh = if (shade) .72 + .28 * (i % b.width) / b.width else 1.0; (v * sh * light + r.nextGaussian() * 3).toInt().coerceIn(0, 255) }) }
    private fun ok(g: Gray) = (PageReader.scan(g) as? ScanResult.Ok)?.scan ?: fail("photo refusée : " + PageReader.scan(g))
    private fun again(g: Gray) = (PageReader.scan(g) as? ScanResult.Again)?.why

    @Test fun litUnePhraseSurLignesSeyes() { val s = ok(photo(sheet("Je mange une pomme."))); assertTrue(s.rules.size >= 5, "${s.rules.size}"); assertEquals(1, s.lines.size); val r = WritingCoach.report(s, reader, "Je mange une pomme."); println(r); assertEquals(1f, r.match, r.toString()); assertTrue(r.tips.any { it.kind == TipKind.PRAISE }) }
    @Test fun litSansLignesEtAvecUneTableAutour() { assertEquals(1f, WritingCoach.report(ok(photo(sheet("le petit chat", rules = false))), reader, "le petit chat").match); val t = photo(sheet("bonjour maman", h = 800), 4.0, table = true); assertNotNull(PageReader.flatten(t)); val r = WritingCoach.report(ok(t), reader, "Bonjour maman"); assertEquals(1f, r.match, r.toString()) }
    @Test fun signaleUneLettreOubliee() { val r = WritingCoach.report(ok(photo(sheet("Je mane une pomme."))), reader, "Je mange une pomme."); println(r); assertEquals(WordState.LOOK, r.words[1].state, r.toString()); assertTrue(r.tips.any { "« g »" in it.fr }, r.tips.toString()); assertEquals(3, r.words.count { it.state == WordState.GOOD }) }
    @Test fun signaleUnMotOublie() { val r = WritingCoach.report(ok(photo(sheet("Je mange pomme."))), reader, "Je mange une pomme."); assertEquals(listOf(WordState.GOOD, WordState.GOOD, WordState.MISSING, WordState.GOOD), r.words.map { it.state }, r.toString()) }
    @Test fun choisitLaBonneLigneDeLaPage() { val s = ok(photo(sheet("le soleil brille", "la maison est grande"))); assertEquals(2, s.lines.size); assertEquals(1f, WritingCoach.report(s, reader, "la maison est grande").match) }
    @Test fun refuseLesMauvaisesPhotos() { assertEquals(Retake.DARK, again(photo(sheet("le chat"), light = .2f))); assertEquals(Retake.BLUR, again(photo(sheet("le petit chat"), blur = 4))); assertEquals(Retake.EMPTY, again(photo(sheet()))); assertEquals(Retake.EMPTY, again(photo(sheet(rules = false)))); assertEquals(Retake.CUT, again(photo(sheet("le petit chat dort", x = -40f), 0.0))) }
    @Test fun jugeLaPositionSurLaLigne() { val on = WritingCoach.report(ok(photo(sheet("le petit chat dort"))), reader, "le petit chat dort"); assertTrue(on.tips.any { "sur la ligne" in it.fr && it.kind == TipKind.PRAISE }, on.toString()); val off = WritingCoach.report(ok(photo(sheet("le petit chat dort", off = 10f))), reader, "le petit chat dort"); assertTrue(off.tips.any { "sur la ligne" in it.fr && it.kind == TipKind.TIP }, off.toString()) }
    @Test fun jugeLaTailleDesLettres() { val a = WritingCoach.report(ok(photo(sheet("le petit chat dort"))), reader, "le petit chat dort"); val b = WritingCoach.report(ok(photo(sheet("le petit chat dort", sizes = { if (it % 2 == 0) 1f else 1.9f }))), reader, "le petit chat dort"); println("${a.regularity} ${b.regularity}"); assertTrue(a.regularity > .85f && b.regularity < .68f, "${a.regularity} ${b.regularity}"); assertTrue(b.tips.any { "taille" in it.fr }, b.toString()) }
    @Test fun uneEcritureIllisibleNEstPasUneFaute() { val r = WritingCoach.report(ok(photo(sheet("le petit chat dort"))), { InkText("xzqk", .2f) }, "le petit chat dort"); assertFalse(r.sure); assertTrue(r.words.all { it.state == WordState.UNREAD }); assertTrue(r.tips.none { "« " in it.fr }) }
    @Test fun lettresIsolees() { val good = "abdefghmnprst".count { c -> val r = WritingCoach.report(ok(photo(sheet("$c $c $c", size = 70f))), reader, "$c $c $c"); if (r.match < 1f) println("$c : ${r.read} ${r.words.map { it.state }}"); r.match == 1f }; println("lettres lues : $good / 13"); assertTrue(good >= 9) }
    @Test fun comparaisonDesMots() { assertEquals(listOf(WordState.GOOD, WordState.GOOD), WritingCoach.compare("le chat", "lechat").map { it.state }); assertEquals(listOf(WordState.LOOK), WritingCoach.compare("élève", "eleve").map { it.state }); assertEquals(3, WritingCoach.dist("chat", "x")+ -1) }
}
