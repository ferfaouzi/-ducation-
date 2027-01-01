package tn.monfrancais.domain

import kotlinx.serialization.Serializable
import kotlin.math.*

/** Image en niveaux de gris : 0 noir, 255 blanc. */
class Gray(val w: Int, val h: Int, val px: IntArray = IntArray(w * h) { 255 }) {
    operator fun get(x: Int, y: Int) = px[y * w + x]; operator fun set(x: Int, y: Int, v: Int) { px[y * w + x] = v }
    fun at(x: Float, y: Float): Int { if (x < 0 || y < 0 || x > w - 1 || y > h - 1) return 255; val x0 = x.toInt(); val y0 = y.toInt(); val x1 = min(x0 + 1, w - 1); val y1 = min(y0 + 1, h - 1); val fx = x - x0; val fy = y - y0
        return ((this[x0, y0] * (1 - fx) + this[x1, y0] * fx) * (1 - fy) + (this[x0, y1] * (1 - fx) + this[x1, y1] * fx) * fy).roundToInt() }
    fun crop(x0: Int, y0: Int, x1: Int, y1: Int): Gray { val a = x0.coerceIn(0, w - 1); val b = y0.coerceIn(0, h - 1); val c = x1.coerceIn(a + 1, w); val d = y1.coerceIn(b + 1, h); return Gray(c - a, d - b, IntArray((c - a) * (d - b)) { this[a + it % (c - a), b + it / (c - a)] }) }
    fun resize(nw: Int, nh: Int): Gray { val r = Gray(max(1, nw), max(1, nh)); val sx = w / r.w.toFloat(); val sy = h / r.h.toFloat(); val k = max(1, sx.roundToInt()); val l = max(1, sy.roundToInt())
        for (y in 0 until r.h) for (x in 0 until r.w) { if (k == 1 && l == 1) { r[x, y] = at(((x + .5f) * sx - .5f).coerceIn(0f, w - 1f), ((y + .5f) * sy - .5f).coerceIn(0f, h - 1f)); continue }; var s = 0; var n = 0; val x0 = (x * sx).toInt(); val y0 = (y * sy).toInt(); for (j in y0 until min(h, y0 + l)) for (i in x0 until min(w, x0 + k)) { s += this[i, j]; n++ }; r[x, y] = if (n == 0) 255 else s / n }; return r }
}

/** Raison de demander une autre photo. Le message parle de la photo, jamais de l'enfant. */
enum class Retake(val fr: String, val ar: String) {
    DARK("La photo est trop sombre. Approche-toi d'une lampe ou d'une fenêtre.", "الصورة مظلمة. اقترب من مصباح أو نافذة."),
    BLUR("La photo est floue. Tiens le téléphone sans bouger.", "الصورة غير واضحة. أمسك الهاتف دون حركة."),
    CUT("L'écriture est coupée au bord de la photo. Recule un peu.", "الكتابة مقطوعة عند حافة الصورة. ابتعد قليلا."),
    FAR("L'écriture est trop petite sur la photo. Approche le téléphone.", "الكتابة صغيرة جدا في الصورة. قرّب الهاتف."),
    EMPTY("Je ne vois pas d'écriture sur la photo. Montre la page bien à plat.", "لا أرى كتابة في الصورة. ضع الورقة مستوية أمام الكاميرا.")
}
data class InkWord(val x0: Int, val x1: Int, val bottom: Float, val height: Float)
/** Une ligne écrite. [image] : la ligne nettoyée, prête à être lue. [slope] : pente par rapport aux lignes du cahier. */
class InkLine(val x0: Int, val y0: Int, val x1: Int, val y1: Int, val baseline: Float, val xHeight: Float, val slope: Float, val words: List<InkWord>, val image: Gray)
/** Page redressée. [rules] : position des lignes imprimées du cahier, vide si on ne les distingue pas. */
class PageScan(val page: Gray, val rules: List<Float>, val lines: List<InkLine>) { val spacing get() = rules.zipWithNext { a, b -> b - a }.sorted().let { if (it.isEmpty()) 0f else it[it.size / 2] } }
sealed interface ScanResult { data class Again(val why: Retake) : ScanResult; data class Ok(val scan: PageScan) : ScanResult }

/** Prépare une photo de cahier : qualité, page, perspective, lignes imprimées, encre, lignes écrites et mots. Aucun avis sur l'enfant ici. */
object PageReader {
    private fun percentile(v: IntArray, p: Float): Int { val c = IntArray(256); v.forEach { c[it.coerceIn(0, 255)]++ }; var n = 0; val t = v.size * p; for (i in 0..255) { n += c[i]; if (n >= t) return i }; return 255 }

    fun scan(photo: Gray, maxSide: Int = 1400): ScanResult {
        val k = maxSide / max(photo.w, photo.h).toFloat(); var g = if (k < 1f) photo.resize((photo.w * k).roundToInt(), (photo.h * k).roundToInt()) else photo
        if (percentile(g.px, .9f) < 65) return ScanResult.Again(Retake.DARK)
        g = flatten(g) ?: g; var n = normalize(g); val angle = skew(n); if (abs(angle) > .15f) { n = rotate(n, angle) }
        val (rules, thick) = ruling(n); val ink = inkMask(n); erase(ink, n, rules, thick)
        val parts = components(ink, n.w, n.h).filter { it.area >= 12 }; val frame = parts.filter { border(it, n) }
        val tall = parts.filter { it !in frame && it.h > 7 }.map { it.h }.sorted(); if (tall.isEmpty()) return ScanResult.Again(nothing(g))
        val med = tall[tall.size / 2]; val good = parts.filter { it !in frame && it.h < med * 7 && !(it.h > med * 3.2f && it.w < max(5, it.h / 12)) && it.area >= max(12, med * med / 90) }
        val lines = group(good, med.toFloat()).mapNotNull { line(it, n, ink) }; if (lines.isEmpty()) return ScanResult.Again(nothing(g))
        if (sharp(g) < BLUR) return ScanResult.Again(Retake.BLUR)
        if (max(lines.maxOf { it.xHeight }, med * .5f) < 6.5f) return ScanResult.Again(Retake.FAR)
        // Un trait d'encre épais qui sort de la photo : la suite manque.
        if (frame.any { f -> f.h < med * 4 && f.w < med * 14 && f.area > med * med / 30 && lines.any { l -> f.cy in (l.y0 - med / 2f)..(l.y1 + med / 2f) } }) return ScanResult.Again(Retake.CUT)
        return ScanResult.Ok(PageScan(n, rules, lines))
    }
    private const val BLUR = .15f
    /** Rien trouvé : photo floue s'il y a bien du foncé, sinon page vide. */
    private fun nothing(g: Gray) = if (sharp(g) < BLUR && percentile(g.px, .5f) - percentile(g.px, .004f) > 95) Retake.BLUR else Retake.EMPTY
    /** Netteté : plus forte variation entre pixels voisins, rapportée au contraste de la photo. */
    internal fun sharp(g: Gray): Float { val d = IntArray(g.px.size); var i = 0; for (y in 1 until g.h - 1) for (x in 1 until g.w - 1) d[i++] = max(abs(g[x + 1, y] - g[x - 1, y]), abs(g[x, y + 1] - g[x, y - 1])) / 2; val v = d.copyOf(i); val contrast = percentile(g.px, .9f) - percentile(g.px, .004f); return if (contrast < 25) 0f else percentile(v, .9985f) / contrast.toFloat() }

    /** Redresse la feuille quand ses quatre coins sont visibles sur un fond plus sombre. */
    internal fun flatten(g: Gray): Gray? {
        val s = 8; val t = g.resize(g.w / s, g.h / s); val th = otsu(t.px); val bright = BooleanArray(t.px.size) { t.px[it] > th }; val lo = t.px.filter { it <= th }; val hi = t.px.filter { it > th }; if (lo.size < t.px.size * .06f || hi.average() - lo.average() < 45) return null
        val c = components(bright, t.w, t.h).maxByOrNull { it.area } ?: return null; if (c.area < t.px.size * .2f) return null
        fun ends(f: (Int, Int) -> Int) = c.cells.minByOrNull { f(it % t.w, it / t.w) }!!.let { it % t.w to it / t.w }
        val q = listOf(ends { x, y -> x + y }, ends { x, y -> y - x }, ends { x, y -> -x - y }, ends { x, y -> x - y }) // haut gauche, haut droite, bas droite, bas gauche
        if (q.any { (x, y) -> x < 1 || y < 1 || x > t.w - 2 || y > t.h - 2 }) return null
        val a = abs((0..3).sumOf { i -> val (x1, y1) = q[i]; val (x2, y2) = q[(i + 1) % 4]; x1 * y2 - x2 * y1 }) / 2f; if (a < t.px.size * .2f || c.area < a * .82f || c.area > a * 1.15f) return null
        val p = q.map { (x, y) -> (x + .5f) * s to (y + .5f) * s }; fun d(i: Int, j: Int) = hypot(p[i].first - p[j].first, p[i].second - p[j].second)
        val w = max(d(0, 1), d(3, 2)).toInt(); val h = max(d(0, 3), d(1, 2)).toInt(); if (w < 120 || h < 120) return null; val m = s * 1.2f
        return warp(g, p, w, h).let { it.crop(m.toInt(), m.toInt(), w - m.toInt(), h - m.toInt()) }
    }
    /** Projette le quadrilatère [q] sur un rectangle w × h. */
    internal fun warp(g: Gray, q: List<Pair<Float, Float>>, w: Int, h: Int): Gray {
        val (x0, y0) = q[0]; val (x1, y1) = q[1]; val (x2, y2) = q[2]; val (x3, y3) = q[3]; val dx1 = x1 - x2; val dx2 = x3 - x2; val sx = x0 - x1 + x2 - x3; val dy1 = y1 - y2; val dy2 = y3 - y2; val sy = y0 - y1 + y2 - y3; val det = dx1 * dy2 - dx2 * dy1
        val gg = (sx * dy2 - dx2 * sy) / det; val hh = (dx1 * sy - sx * dy1) / det; val a = x1 - x0 + gg * x1; val b = x3 - x0 + hh * x3; val d = y1 - y0 + gg * y1; val e = y3 - y0 + hh * y3; val r = Gray(w, h)
        for (y in 0 until h) for (x in 0 until w) { val u = x / (w - 1f); val v = y / (h - 1f); val z = gg * u + hh * v + 1; r[x, y] = g.at((a * u + b * v + x0) / z, (d * u + e * v + y0) / z) }; return r
    }
    /** Enlève les ombres : chaque pixel est rapporté à la couleur du papier autour de lui. */
    internal fun normalize(g: Gray): Gray { val s = 16; val bw = (g.w + s - 1) / s; val bh = (g.h + s - 1) / s; val bg = Gray(bw, bh); val buf = IntArray(s * s)
        for (by in 0 until bh) for (bx in 0 until bw) { var n = 0; for (y in by * s until min(g.h, by * s + s)) for (x in bx * s until min(g.w, bx * s + s)) buf[n++] = g[x, y]; bg[bx, by] = percentile(buf.copyOf(n), .8f) }
        val wide = Gray(bw, bh); for (y in 0 until bh) for (x in 0 until bw) { val v = ArrayList<Int>(25); for (j in -2..2) for (i in -2..2) v += bg[(x + i).coerceIn(0, bw - 1), (y + j).coerceIn(0, bh - 1)]; v.sort(); wide[x, y] = v[v.size * 7 / 10] }
        val r = Gray(g.w, g.h); for (y in 0 until g.h) for (x in 0 until g.w) { val b = wide.at(((x + .5f) / s - .5f).coerceIn(0f, bw - 1f), ((y + .5f) / s - .5f).coerceIn(0f, bh - 1f)); r[x, y] = (g[x, y] * 255 / max(30, b)).coerceAtMost(255) }; return r }
    /** Penche la page de -6° à 6° et garde l'angle où les lignes sont les plus nettes. */
    private fun skew(n: Gray): Float { val t = n.resize(n.w / 2, n.h / 2); val pts = ArrayList<Int>(); for (i in t.px.indices) if (t.px[i] < 232) pts += i; if (pts.size < 50) return 0f; val step = max(1, pts.size / 30000)
        fun score(a: Float): Double { val c = cos(a * PI / 180); val s = sin(a * PI / 180); val off = t.w; val rows = IntArray(t.h + 2 * off); var i = 0; while (i < pts.size) { val p = pts[i]; rows[((p / t.w) * c - (p % t.w - t.w / 2) * s).roundToInt() + off]++; i += step }; return rows.sumOf { it.toDouble() * it } }
        var best = (-12..12).map { it * .5f }.maxByOrNull(::score)!!; best = (-4..4).map { best + it * .1f }.maxByOrNull(::score)!!; return if (score(best) > score(0f) * 1.02) best else 0f }
    internal fun rotate(g: Gray, deg: Float): Gray { val c = cos(deg * PI / 180).toFloat(); val s = sin(deg * PI / 180).toFloat(); val cx = g.w / 2f; val r = Gray(g.w, g.h); for (y in 0 until g.h) for (x in 0 until g.w) { val dx = x - cx; r[x, y] = g.at(cx + dx * c - y * s, dx * s + y * c) }; return r }
    /** Lignes imprimées : rangées sombres sur presque toute la largeur. Rend leurs positions et leur épaisseur. */
    private fun ruling(n: Gray): Pair<List<Float>, Int> { val cov = FloatArray(n.h); for (y in 0 until n.h) { var c = 0; for (x in 0 until n.w) if (min(n[x, y], min(n[x, max(0, y - 1)], n[x, min(n.h - 1, y + 1)])) < 238) c++; cov[y] = c / n.w.toFloat() }
        val out = ArrayList<Float>(); var y = 0; var thick = 1; while (y < n.h) { if (cov[y] > .55f) { val a = y; while (y < n.h && cov[y] > .55f) y++; if (y - a < max(14, n.h / 60)) { out += (a + y - 1) / 2f; thick = max(thick, y - a - 1) } } else y++ }; return (if (out.size >= 3) out else emptyList()) to thick.coerceAtMost(7) }
    private fun otsu(v: IntArray): Int { val c = IntArray(256); v.forEach { c[it.coerceIn(0, 255)]++ }; val sum = (0..255).sumOf { it.toDouble() * c[it] }; var wb = 0.0; var sb = 0.0; var best = 0.0; var t = 128; for (i in 0..255) { wb += c[i]; if (wb == 0.0) continue; val wf = v.size - wb; if (wf == 0.0) break; sb += i * c[i].toDouble(); val d = sb / wb - (sum - sb) / wf; val s = wb * wf * d * d; if (s > best) { best = s; t = i } }; return t }
    /** Encre : nettement plus sombre que le papier, et que les lignes pâles du cahier. */
    private fun inkMask(n: Gray): BooleanArray { val dark = n.px.filter { it < 225 }.toIntArray(); val t = if (dark.size < 40) 150 else otsu(dark).coerceIn(95, 185); return BooleanArray(n.px.size) { n.px[it] < t } }
    /** Efface les restes de lignes imprimées, sans couper les traits de stylo qui les croisent. */
    private fun erase(ink: BooleanArray, n: Gray, rules: List<Float>, thick: Int) { rules.forEach { r -> val c = r.roundToInt(); for (x in 0 until n.w) { var y = -1; for (d in 0..thick) { if (c - d >= 0 && ink[(c - d) * n.w + x]) { y = c - d; break }; if (c + d < n.h && ink[(c + d) * n.w + x]) { y = c + d; break } }; if (y < 0) continue; var a = y; while (a > 0 && ink[(a - 1) * n.w + x]) a--; var b = y; while (b < n.h - 1 && ink[(b + 1) * n.w + x]) b++; if (b - a <= thick && run(ink, n.w, x, y) > 14) for (j in a..b) ink[j * n.w + x] = false } } }
    private fun run(ink: BooleanArray, w: Int, x: Int, y: Int): Int { var a = x; while (a > 0 && x - a < 20 && ink[y * w + a - 1]) a--; var b = x; while (b < w - 1 && b - x < 20 && ink[y * w + b + 1]) b++; return b - a + 1 }

    internal class Part(val x0: Int, val y0: Int, val x1: Int, val y1: Int, val area: Int, val cells: IntArray) { val w get() = x1 - x0 + 1; val h get() = y1 - y0 + 1; val cy get() = (y0 + y1) / 2f }
    internal fun components(m: BooleanArray, w: Int, h: Int): List<Part> { val seen = BooleanArray(m.size); val q = IntArray(m.size); val out = ArrayList<Part>()
        for (s in m.indices) { if (!m[s] || seen[s]) continue; var a = 0; var b = 0; q[b++] = s; seen[s] = true; var x0 = w; var x1 = 0; var y0 = h; var y1 = 0
            while (a < b) { val p = q[a++]; val x = p % w; val y = p / w; if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y; for (j in -1..1) for (i in -1..1) { val u = x + i; val v = y + j; if (u in 0 until w && v in 0 until h) { val c = v * w + u; if (m[c] && !seen[c]) { seen[c] = true; q[b++] = c } } } }
            out += Part(x0, y0, x1, y1, b, q.copyOf(b)) }; return out }
    private fun border(p: Part, n: Gray) = p.x0 <= 2 || p.y0 <= 2 || p.x1 >= n.w - 3 || p.y1 >= n.h - 3

    /** Rassemble les morceaux d'encre en lignes ; accents et points rejoignent la ligne la plus proche. */
    private fun group(parts: List<Part>, med: Float): List<List<Part>> { class Row(var a: Float, var b: Float) { val p = ArrayList<Part>() }
        val rows = ArrayList<Row>(); val (big, small) = parts.partition { it.h >= med * .55f }
        big.sortedBy { it.x0 }.forEach { p -> val r = rows.filter { r -> val last = r.p.last(); val o = min(p.y1.toFloat(), r.b) - max(p.y0.toFloat(), r.a); o > .35f * min(p.h.toFloat(), r.b - r.a) && p.x0 - last.x1 < med * 12 }.maxByOrNull { min(p.y1.toFloat(), it.b) - max(p.y0.toFloat(), it.a) }
            if (r == null) rows += Row(p.y0.toFloat(), p.y1.toFloat()).apply { this.p += p } else { r.p += p; val l = r.p.takeLast(5); r.a = l.map { it.y0 }.sorted()[l.size / 2].toFloat(); r.b = l.map { it.y1 }.sorted()[l.size / 2].toFloat() } }
        small.forEach { s -> rows.filter { r -> r.p.any { s.x0 < it.x1 + med && s.x1 > it.x0 - med } }.minByOrNull { r -> val near = r.p.minByOrNull { abs((it.x0 + it.x1) / 2 - (s.x0 + s.x1) / 2) }!!; if (s.cy < near.y0) near.y0 - s.cy else if (s.cy > near.y1) (s.cy - near.y1) * 1.5f else 0f }?.let { r -> val near = r.p.minByOrNull { abs((it.x0 + it.x1) / 2 - (s.x0 + s.x1) / 2) }!!; if (s.cy > near.y0 - med * 1.3f && s.cy < near.y1 + med) r.p += s } }
        return rows.map { it.p }.sortedBy { r -> r.map { it.cy }.average() } }

    private fun line(ps: List<Part>, n: Gray, ink: BooleanArray): InkLine? { val x0 = ps.minOf { it.x0 }; val x1 = ps.maxOf { it.x1 }; val y0 = ps.minOf { it.y0 }; val y1 = ps.maxOf { it.y1 }; val (top, base) = band(ps, n.w, x0, x1, y0, y1); val xh = base - top; if (xh < 3) return null
        // Mots : un blanc nettement plus large que les blancs entre les lettres.
        val sorted = ps.filter { it.h >= xh * .5f }.sortedBy { it.x0 }; if (sorted.isEmpty()) return null; val words = ArrayList<MutableList<Part>>(); var end = Int.MIN_VALUE; sorted.forEach { p -> if (words.isEmpty() || p.x0 - end > xh * .65f) words += mutableListOf(p) else words.last() += p; end = max(end, p.x1) }
        val ws = words.map { w -> val a = w.minOf { it.x0 }; val b = w.maxOf { it.x1 }; val (t, bt) = band(w, n.w, a, b, w.minOf { it.y0 }, w.maxOf { it.y1 }); InkWord(a, b, bt, bt - t) }
        val slope = if (ws.size >= 2 && x1 - x0 > xh * 8) { val mx = ws.map { (it.x0 + it.x1) / 2f }.average(); val my = ws.map { it.bottom }.average(); val d = ws.sumOf { ((it.x0 + it.x1) / 2f - mx).pow(2) }; (ws.sumOf { ((it.x0 + it.x1) / 2f - mx) * (it.bottom - my) } / d).toFloat() } else 0f
        val m = (xh * .5f).toInt() + 3; val cells = HashSet<Int>(); val keep = BooleanArray(n.px.size); ps.forEach { p -> p.cells.forEach { c -> cells += c } }; cells.forEach { c -> val x = c % n.w; val y = c / n.w; for (j in -1..1) for (i in -1..1) { val u = x + i; val v = y + j; if (u in 0 until n.w && v in 0 until n.h) keep[v * n.w + u] = true } }
        val img = Gray(x1 - x0 + 1 + 2 * m, y1 - y0 + 1 + 2 * m); for (y in y0 - 1..y1 + 1) for (x in x0 - 1..x1 + 1) if (x in 0 until n.w && y in 0 until n.h && keep[y * n.w + x]) img[x - x0 + m, y - y0 + m] = n[x, y]
        return InkLine(x0, y0, x1, y1, base, xh, slope, ws, img) }
    /** Corps des lettres, sans les boucles hautes et basses : bande où il y a le plus d'encre. */
    private fun band(ps: List<Part>, w: Int, x0: Int, x1: Int, y0: Int, y1: Int): Pair<Float, Float> { val rows = IntArray(y1 - y0 + 1); ps.forEach { p -> p.cells.forEach { rows[it / w - y0]++ } }; val s = rows.sorted(); val peak = s[(s.size * .92f).toInt().coerceAtMost(s.lastIndex)]; val th = peak * .42f; var bestA = 0; var bestB = 0; var i = 0; var gain = -1
        while (i < rows.size) { if (rows[i] >= th) { val a = i; var miss = 0; var b = i; while (i < rows.size && miss <= rows.size / 12) { if (rows[i] >= th) { b = i; miss = 0 } else miss++; i++ }; val g = (a..b).sumOf { rows[it] }; if (g > gain) { gain = g; bestA = a; bestB = b } } else i++ }
        // Lettres isolées comme « t » ou « f » : pas de corps visible, on prend la moitié basse de la lettre.
        val hs = ps.map { it.h }.sorted(); val mh = hs[hs.size / 2]; if (bestB - bestA + 1 < mh * .3f) { val b = ps.map { it.y1 }.sorted()[ps.size / 2] + 1f; return b - mh * .5f to b }
        return (y0 + bestA).toFloat() to (y0 + bestB + 1).toFloat() }
}

/** Ce que le moteur a lu sur une ligne. */
data class InkText(val text: String, val confidence: Float)
fun interface HandwritingReader { fun read(line: Gray): InkText? }

enum class WordState { GOOD, LOOK, MISSING, UNREAD }
@Serializable data class WordLook(val expected: String, val read: String?, val state: WordState)
enum class TipKind { PRAISE, TIP, NEUTRAL }
@Serializable data class Tip(val kind: TipKind, val fr: String, val ar: String)
/** Retour donné à l'enfant. [read] est vide quand le moteur n'est pas sûr : on ne le fait alors pas passer pour une faute. */
@Serializable data class WritingReport(val expected: String, val read: String, val sure: Boolean, val words: List<WordLook>, val tips: List<Tip>, val regularity: Float) { val match get() = if (words.isEmpty()) 0f else words.count { it.state == WordState.GOOD } / words.size.toFloat() }

/** Transforme une page lue en conseils simples. Seuls des faits mesurés sur l'image donnent un conseil. */
object WritingCoach {
    fun report(scan: PageScan, reader: HandwritingReader?, expected: String, before: Float? = null): WritingReport {
        val target = expected.trim(); val got = if (reader == null) emptyList() else scan.lines.mapNotNull { l -> reader.read(l.image)?.takeIf { it.text.isNotBlank() }?.let { l to it } }
        // Plusieurs lignes sur la page : on garde celles qui ressemblent au texte demandé.
        val ok = got.filter { it.second.confidence >= .5f }; val all = ok.joinToString(" ") { it.second.text }; val best = ok.minByOrNull { dist(key(it.second.text), key(target)) }; val one = best != null && dist(key(best.second.text), key(target)) <= dist(key(all), key(target)); val read = (if (one) best!!.second.text else all).trim(); val lines = if (one) listOf(best!!.first) else scan.lines
        val near = read.isNotEmpty() && dist(key(read), key(target)) <= max(1, (key(target).length * .5f).toInt()); val words = if (near) compare(target, read) else target.split(' ').filter { it.any(Char::isLetter) }.map { WordLook(it, null, WordState.UNREAD) }
        val tips = ArrayList<Tip>(); val single = key(target).length <= 2
        if (near) { val good = words.count { it.state == WordState.GOOD }; if (good == words.size) tips += if (single) Tip(TipKind.PRAISE, "La lettre est reconnaissable. Très bien !", "الحرف واضح. ممتاز!") else Tip(TipKind.PRAISE, "J'ai pu lire tout ton texte. Très bien !", "استطعت قراءة كل ما كتبته. ممتاز!") else if (good > 0) tips += Tip(TipKind.PRAISE, "J'ai pu lire $good mots sur ${words.size}.", "استطعت قراءة $good من ${words.size} كلمات.")
            words.filter { it.state == WordState.LOOK }.take(2).forEach { w -> tips += look(w) }; words.filter { it.state == WordState.MISSING }.take(2).forEach { tips += Tip(TipKind.TIP, "Je ne trouve pas le mot « ${it.expected} ». L'as-tu écrit ?", "لم أجد الكلمة « ${it.expected} ». هل كتبتها؟") }
            if (target.contains(' ') && !read.contains(' ') && key(read).length > 4) tips += Tip(TipKind.TIP, "Laisse un espace entre les mots.", "اترك فراغا بين الكلمات.") }
        else tips += Tip(TipKind.NEUTRAL, "Je n'arrive pas à lire cette écriture avec certitude. Compare toi-même avec le modèle.", "لم أتمكن من قراءة هذا الخط بثقة. قارنه بنفسك مع النموذج.")
        val ws = lines.flatMap { it.words }.filter { it.x1 - it.x0 > 3 }; val reg = regularity(ws)
        on(scan, lines)?.let { tips += it }
        if (ws.size >= 3 || ws.size == 2 && reg < .6f) { if (reg < .68f) tips += Tip(TipKind.TIP, "Attention à la taille : essaie de faire des lettres de la même hauteur.", "انتبه إلى الحجم: حاول أن تكون الحروف بنفس الارتفاع.") else if (reg > .85f) tips += Tip(TipKind.PRAISE, "Tes lettres ont une taille régulière.", "حروفك منتظمة الحجم.")
            if (before != null && reg > before + .06f) tips += Tip(TipKind.PRAISE, "Ton écriture devient plus régulière.", "خطك أصبح أكثر انتظاما.") }
        return WritingReport(target, if (near) read else "", near, words, tips.sortedBy { it.kind.ordinal }.let { t -> t.filter { it.kind == TipKind.PRAISE }.take(2) + t.filter { it.kind != TipKind.PRAISE }.let { x -> if (x.size <= 3) x else listOf(x[0]) + x.takeLast(2) } }, reg)
    }
    private fun look(w: WordLook): Tip { val e = w.expected.trim { !it.isLetter() && it != '\'' }; val r = w.read.orEmpty(); val miss = e.filter { c -> e.count { it.equals(c, true) } > r.count { it.equals(c, true) } }; val accent = French.stripAccents(e).equals(French.stripAccents(r), true)
        return when { accent -> Tip(TipKind.TIP, "Regarde bien les accents de « $e ».", "انظر جيدا إلى العلامات فوق حروف « $e »."); miss.isNotEmpty() -> Tip(TipKind.TIP, "Dans « $e », vérifie la lettre « ${miss.first()} ».", "في كلمة « $e » تحقق من الحرف « ${miss.first()} »."); else -> Tip(TipKind.TIP, "Compare « $e » avec le modèle, lettre par lettre.", "قارن « $e » مع النموذج حرفا حرفا.") } }
    /** Position par rapport aux lignes du cahier, seulement quand elles sont visibles. */
    private fun on(s: PageScan, lines: List<InkLine>): Tip? { val sp = s.spacing; if (s.rules.size >= 3 && sp > 0) { val off = lines.flatMap { l -> l.words.filter { it.x1 - it.x0 > l.xHeight * .8f }.map { w -> s.rules.minOf { abs(it - w.bottom) } / min(sp, l.xHeight * 2) } }; if (off.size >= 2) return if (off.average() < .17) Tip(TipKind.PRAISE, "Tu écris bien sur la ligne.", "تكتب جيدا على السطر.") else if (off.average() > .24) Tip(TipKind.TIP, "Essaie de poser les lettres sur la ligne.", "حاول أن تضع الحروف على السطر.") else null }
        val sl = lines.filter { it.words.size >= 2 }.maxByOrNull { abs(it.slope) }?.slope ?: return null; return if (sl < -.05f) Tip(TipKind.TIP, "Ta ligne monte un peu. Essaie de rester droit.", "سطرك يصعد قليلا. حاول أن تبقى مستقيما.") else if (sl > .05f) Tip(TipKind.TIP, "Ta ligne descend un peu. Essaie de rester droit.", "سطرك ينزل قليلا. حاول أن تبقى مستقيما.") else null }
    /** 1 : toutes les lettres ont la même hauteur. */
    private fun regularity(ws: List<InkWord>): Float { if (ws.size < 2) return 1f; val m = ws.map { it.height }.average(); val sd = sqrt(ws.sumOf { (it.height - m).pow(2) } / ws.size); return (1 - sd / m * 1.6).coerceIn(0.0, 1.0).toFloat() }

    fun key(s: String) = s.lowercase().replace('’', '\'').filter { it.isLetterOrDigit() }
    fun dist(a: String, b: String): Int { var p = IntArray(b.length + 1) { it }; for (i in 1..a.length) { val c = IntArray(b.length + 1); c[0] = i; for (j in 1..b.length) c[j] = minOf(p[j] + 1, c[j - 1] + 1, p[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1); p = c }; return p[b.length] }
    /** Aligne les mots attendus et les mots lus : un mot oublié ne décale pas les suivants. */
    fun compare(expected: String, read: String): List<WordLook> { val e = expected.split(' ').filter { key(it).isNotEmpty() }; val r = read.split(' ').filter { key(it).isNotEmpty() }
        if (key(expected) == key(read)) return e.map { WordLook(it, it, WordState.GOOD) }; if (r.isEmpty()) return e.map { WordLook(it, null, WordState.UNREAD) }
        // Mots collés ou coupés : on redécoupe le texte lu selon les mots attendus.
        if (r.size != e.size) split(e.map(::key), key(read))?.let { x -> val a = align(e, x); val b = align(e, r); return if (a.count { it.state == WordState.GOOD } > b.count { it.state == WordState.GOOD }) a else b }
        return align(e, r) }
    private fun align(e: List<String>, r: List<String>): List<WordLook> {
        val n = e.size; val m = r.size; val c = Array(n + 1) { FloatArray(m + 1) }; for (i in 0..n) for (j in 0..m) { if (i == 0 && j == 0) continue; var v = Float.MAX_VALUE; if (i > 0) v = min(v, c[i - 1][j] + 1f); if (j > 0) v = min(v, c[i][j - 1] + .8f); if (i > 0 && j > 0) v = min(v, c[i - 1][j - 1] + cost(e[i - 1], r[j - 1])); c[i][j] = v }
        val out = arrayOfNulls<WordLook>(n); var i = n; var j = m; while (i > 0 || j > 0) { if (i > 0 && j > 0 && c[i][j] == c[i - 1][j - 1] + cost(e[i - 1], r[j - 1])) { val same = key(e[i - 1]) == key(r[j - 1]); out[i - 1] = if (cost(e[i - 1], r[j - 1]) > 1.1f) WordLook(e[i - 1], null, WordState.MISSING) else WordLook(e[i - 1], r[j - 1], if (same) WordState.GOOD else WordState.LOOK); i--; j-- } else if (i > 0 && c[i][j] == c[i - 1][j] + 1f) { out[i - 1] = WordLook(e[i - 1], null, WordState.MISSING); i-- } else j-- }
        return out.map { it!! } }
    private fun cost(a: String, b: String): Float { val x = key(a); val y = key(b); val d = dist(x, y); return d * 1.7f / max(x.length, y.length) }
    private fun split(e: List<String>, r: String): List<String>? { val t = e.joinToString(""); if (dist(t, r) > max(1, t.length / 5)) return null; val out = ArrayList<String>(); var at = 0; e.forEachIndexed { i, w -> if (i == e.lastIndex) { out += r.substring(at.coerceAtMost(r.length)); return@forEachIndexed }; val end = (w.length - 2..w.length + 2).filter { it > 0 && at + it <= r.length }.minByOrNull { l -> dist(w, r.substring(at, at + l)) * 10 + abs(l - w.length) } ?: return null; out += r.substring(at, at + end); at += end }; return out.takeIf { it.all(String::isNotEmpty) } }
}

/** Entrée et sortie du modèle de lecture (PP-OCRv6) : image de 48 points de haut, puis une lettre probable par colonne. */
class ReaderCodec(private val chars: String) {
    val classes = chars.length + 1
    /** Valeurs rangées par plan de couleur (1 × 3 × 48 × largeur). */
    fun input(line: Gray): Pair<FloatArray, Int> { val w = (line.w * 48f / line.h).roundToInt().coerceIn(48, 1600); val s = line.resize(w, 48); val f = FloatArray(3 * 48 * w); for (c in 0..2) for (i in s.px.indices) f[c * 48 * w + i] = s.px[i] / 127.5f - 1f; return f to w }
    fun decode(out: FloatArray): InkText { val b = StringBuilder(); var p = 0; var sum = 0f; var n = 0; for (t in 0 until out.size / classes) { var k = 0; for (c in 1 until classes) if (out[t * classes + c] > out[t * classes + k]) k = c; if (k != 0 && k != p) { b.append(chars[k - 1]); sum += out[t * classes + k]; n++ }; p = k }; return InkText(b.toString().trim(), if (n == 0) 0f else sum / n) }
}
