package tn.monfrancais.domain

import java.math.BigDecimal
import kotlin.random.Random

/** « Mon école » : toutes les matières du primaire, de la 1re à la 6e année. Les chapitres sont des fichiers texte, voir docs/ECOLE.md. */
enum class Subject(val file: String, val ar: String, val fr: String, val image: String, val lang: String = "ar") {
    MATHS("maths", "الرياضيات", "Mathématiques", "1f9ee"), ARABE("arabe", "اللغة العربية", "Langue arabe", "1f4d7"), FRANCAIS("francais", "اللغة الفرنسية", "Français", "1f4d8", "fr"),
    EVEIL("eveil", "الإيقاظ العلمي", "Éveil scientifique", "1f52c"), ISLAM("islam", "التربية الإسلامية", "Éducation islamique", "1f54c"), HISTOIRE("histoire", "التاريخ", "Histoire", "1f3db"),
    GEO("geographie", "الجغرافيا", "Géographie", "1f5fa"), CIVIQUE("civique", "التربية المدنية", "Éducation civique", "1f91d"), ANGLAIS("anglais", "اللغة الإنقليزية", "Anglais", "1f4d9", "en")
}
val YEARS_AR = listOf("الأولى", "الثانية", "الثالثة", "الرابعة", "الخامسة", "السادسة")
fun yearFr(g: Int) = if (g == 1) "1re année" else "${g}e année"

class SchoolPoint(val text: String, val help: String?)
/** [options] : la bonne réponse est la première, l'écran mélange. Vide : l'enfant écrit [answer]. [steps] : la correction, pas à pas. */
class Exercise(val ask: String, val options: List<String>, val answer: String, val steps: List<String>, val help: String? = null, val picture: String? = null) { val typed get() = options.isEmpty(); val number get() = answer.all { it.isDigit() || it == ',' }
    /** « 12 500 », « 12500 » et « 012500 » sont la même réponse ; « 3,50 » et « 3,5 » aussi. */
    // Un choix se compare tel quel : « دَ » et « دُ » ne diffèrent que par la voyelle.
    fun accepts(given: String): Boolean { if (!typed) return given == answer; fun n(x: String) = x.filterNot { it.isWhitespace() }.replace(',', '.').toBigDecimalOrNull()?.stripTrailingZeros()
        val a = n(answer); return if (a != null) n(given)?.compareTo(a) == 0 else plain(given) == plain(answer) }
    private fun plain(x: String) = x.trim().filterNot { it in '\u064B'..'\u0652' }.lowercase().replace('’', '\'').replace(Regex("\\s+"), " ").trimEnd('.') }
private fun Exercise.hole() = '…' in ask || '_' in ask
/** Ce que la voix française ou anglaise dit pour la question, puis pour la bonne réponse (la phrase complétée). Même règle dans tools/build_content.py. */
val Exercise.heard get() = if (hole()) null else ask
val Exercise.done get() = if (hole()) ask.substringAfter(" : ").substringAfter(": ").replace("…", answer).replace("_", answer).substringBefore(" (").replace(" .", ".") else answer
class Chapter(val id: String, val subject: Subject, val grade: Int, val image: String, val ar: String, val fr: String, val points: List<SchoolPoint>, val examples: List<SchoolPoint>, val questions: List<Exercise>, val makers: List<String>) {
    /** Textes lus par la voix enregistrée, pour les chapitres de français. */
    val heard get() = if (subject.lang != "fr") emptyList() else (points.map { it.text } + examples.map { it.text } + questions.flatMap { listOfNotNull(it.heard, it.done) }).filter { t -> t.any { it.isLetterOrDigit() } }.distinct()
    /** Une série : des questions écrites et des exercices fabriqués, toujours nouveaux. */
    fun series(r: Random, size: Int = 8): List<Exercise> { val made = if (makers.isEmpty()) 0 else if (questions.isEmpty()) size else size / 2; val q = questions.shuffled(r).take(size - made); val out = ArrayList(q); var tries = 0; var k = r.nextInt(100)
        while (out.size < q.size + made && tries++ < 60) { val e = MathMaker.make(makers[k++ % makers.size], r); if (out.none { it.ask == e.ask && it.picture == e.picture }) out += e }; return out.shuffled(r) }
}

class School(val chapters: List<Chapter>) {
    val byId = chapters.associateBy { it.id }
    fun of(grade: Int, s: Subject) = chapters.filter { it.grade == grade && it.subject == s }
    fun subjects(grade: Int) = Subject.entries.filter { s -> chapters.any { it.grade == grade && it.subject == s } }
    /** Contrôle : des questions prises dans plusieurs chapitres d'une matière. */
    fun test(grade: Int, s: Subject, r: Random, size: Int = 10): List<Exercise> { val c = of(grade, s).shuffled(r); if (c.isEmpty()) return emptyList(); val sets = c.map { it.series(r, 6).toMutableList() }; val out = ArrayList<Exercise>(); while (out.size < size && sets.any { it.isNotEmpty() }) sets.forEach { if (it.isNotEmpty() && out.size < size) out += it.removeAt(0) }; return out }

    companion object {
        fun read(file: (Subject) -> String) = School(Subject.entries.flatMap { parse(it, file(it)) })
        private fun cut(s: String): Pair<String, String?> { val i = s.indexOf("||"); return if (i < 0) s.trim() to null else s.substring(0, i).trim() to s.substring(i + 2).trim() }
        fun parse(s: Subject, text: String): List<Chapter> { val out = ArrayList<Chapter>(); var h: List<String>? = null; var pts = ArrayList<SchoolPoint>(); var ex = ArrayList<SchoolPoint>(); var qs = ArrayList<Exercise>(); var mk = ArrayList<String>()
            fun end() { h?.let { out += Chapter(it[0], s, it[1].toInt(), it[2], it[3], it[4], pts, ex, qs, mk) }; pts = ArrayList(); ex = ArrayList(); qs = ArrayList(); mk = ArrayList() }
            text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.forEach { l -> when {
                l.startsWith("==") -> { end(); h = l.drop(2).split("|").map { it.trim() }.also { require(it.size == 5) { "En-tête : $l" } } }
                l.startsWith(". ") -> cut(l.drop(2)).let { (a, b) -> pts += SchoolPoint(a, b) }
                l.startsWith("> ") -> cut(l.drop(2)).let { (a, b) -> ex += SchoolPoint(a, b) }
                l.startsWith("@ ") -> l.drop(2).split(" ").filter { it.isNotBlank() }.forEach { mk += it }
                l.startsWith("? ") || l.startsWith("= ") -> { val (body, why) = cut(l.drop(2)); val p = body.split("|").map { it.trim() }; val ask = p[0].split(" ~ "); require(p.size >= 2 && why != null) { "Question : $l" }
                    qs += Exercise(ask[0], if (l[0] == '?') p.drop(1) else emptyList(), p[1], why.split(" ;; "), ask.getOrNull(1)) }
                else -> error("Ligne inconnue : $l") } }
            end(); return out }

        private const val CALC = "0123456789 ,+-×÷=<>/()%…"
        /** Un calcul se lit de gauche à droite, même dans une phrase arabe : on le protège, qu'il soit ou non entre accents graves ; la marque U+200F empêche deux calculs voisins de s'échanger. Court, il n'est jamais coupé en fin de ligne. */
        fun show(t: String): String { if (t.none { it in '\u0600'..'\u06FF' } && '`' !in t) return "\u202A$t\u202C"
            val out = StringBuilder(); fun put(x: String) { out.append("\u200F\u202A").append(if (x.length <= 18) x.replace(' ', '\u00A0') else x).append("\u202C\u200F") }; var i = 0
            while (i < t.length) { val c = t[i]
                if (c == '`') { val e = t.indexOf('`', i + 1); val x = t.substring(i + 1, e); if (x.length > 1 && x[0] in "×÷+=") { out.append(x[0]).append(' '); put(x.drop(1).trim()) } else put(x); i = e + 1; continue }
                if (c.isDigit() || c == '(') { var e = i; while (e < t.length && t[e] in CALC) e++; while (e > i && !(t[e - 1].isDigit() || t[e - 1] == ')' || t[e - 1] == '%')) e--; val x = t.substring(i, e); if (x.any { it.isDigit() } && x.count { it == '(' } == x.count { it == ')' }) { put(x); i = e; continue }
                    if (c.isDigit()) { e = i; while (e < t.length && (t[e].isDigit() || t[e] == ',' && t.getOrNull(e + 1)?.isDigit() == true)) e++; put(t.substring(i, e)); i = e; continue } }
                out.append(c); i++ }
            return out.toString() }
        /** Ce que dit la voix : les signes deviennent des mots. */
        fun spoken(t: String, lang: String): String { if (lang != "ar") return t.replace("`", ""); return t.replace("`", "").replace("×", " ضرب ").replace("÷", " قسمة ").replace(" + ", " زائد ").replace(" - ", " ناقص ").replace(" = ", " يساوي ").replace(" > ", " أكبر من ").replace(" < ", " أصغر من ").replace("…", " ") }
        fun check(x: School, hasImage: (String) -> Boolean): List<String> { val bad = ArrayList<String>(); x.chapters.groupingBy { it.id }.eachCount().filter { it.value > 1 }.keys.forEach { bad += "Identifiant en double : $it" }
            x.chapters.forEach { c -> if (c.points.size < 2) bad += "${c.id} : leçon trop courte"; if (c.questions.size < 5 && c.makers.isEmpty()) bad += "${c.id} : moins de 5 questions"; if (!hasImage(c.image)) bad += "${c.id} : image ${c.image}"; if (c.grade !in 1..6) bad += "${c.id} : année"
                (c.points + c.examples).forEach { if (c.subject.lang != "ar" && it.help.isNullOrBlank()) bad += "${c.id} : explication arabe manquante : ${it.text}"; if (it.text.count { k -> k == '`' } % 2 != 0) bad += "${c.id} : accent grave : ${it.text}" }
                c.questions.forEach { q -> if (!q.typed && (q.options.size < 2 || q.options.distinct().size != q.options.size)) bad += "${c.id} : choix : ${q.ask}"; if (c.subject.lang != "ar" && q.help.isNullOrBlank()) bad += "${c.id} : consigne arabe manquante : ${q.ask}"; if ((listOf(q.ask) + q.options + q.steps).any { it.isBlank() || it.count { k -> k == '`' } % 2 != 0 }) bad += "${c.id} : texte : ${q.ask}" } }
            return bad }
    }
}

/** Exercices de mathématiques fabriqués : le résultat est calculé, et la correction montre chaque étape du calcul. */
object MathMaker {
    private val PLACES = listOf("الآحاد", "العشرات", "المئات", "آحاد الآلاف", "عشرات الآلاف", "مئات الآلاف")
    private fun f(n: Number): String { val b = if (n is BigDecimal) n else BigDecimal(n.toString()); val t = b.stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }.toPlainString(); val i = t.substringBefore('.'); val d = t.substringAfter('.', ""); val g = if (i.length > 4) i.reversed().chunked(3).joinToString(" ").reversed() else i; return if (d.isEmpty()) g else "$g,$d" }
    private fun m(s: String) = "`$s`"
    /** Accord du nom après un nombre : 5 أقلام, 15 قلما, 100 قلم. */
    private class N(val one: String, val few: String, val many: String)
    private fun c(n: Int, w: N) = "${f(n)} " + when (n % 100) { in 3..10 -> w.few; in 11..99 -> w.many; else -> w.one }
    private val THINGS = listOf(N("قلم", "أقلام", "قلما"), N("كتاب", "كتب", "كتابا"), N("كرة", "كرات", "كرة"), N("برتقالة", "برتقالات", "برتقالة"), N("كراس", "كراسات", "كراسا"))
    private val CARD = N("بطاقة", "بطاقات", "بطاقة")
    private val NAMES = listOf("أحمد", "يوسف", "مهدي", "آدم")
    private fun near(r: Random, x: Int, gaps: List<Int>, n: Int = 3) = (gaps.shuffled(r).flatMap { listOf(x + it, x - it) }.filter { it >= 0 && it != x }.distinct().shuffled(r).take(n)).map { f(it) }
    private fun num(ask: String, v: Number, vararg steps: String, pic: String? = null) = Exercise(ask, emptyList(), f(v).replace(" ", ""), steps.toList(), picture = pic)
    private fun pick(ask: String, good: String, bad: List<String>, vararg steps: String, pic: String? = null) = Exercise(ask, (listOf(good) + bad).distinct(), good, steps.toList(), picture = pic)
    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    private fun fr(a: Int, b: Int) = "$a/$b"

    fun addSteps(a: Int, b: Int): List<String> { if (a < 10 && b < 10) return listOf("أبدأ من ${maxOf(a, b)} وأعد ${minOf(a, b)} إلى الأمام.", m("$a + $b = ${a + b}")); val out = ArrayList<String>(); var x = a; var y = b; var k = 0; var carry = 0
        while (x > 0 || y > 0) { val p = x % 10; val q = y % 10; val s = p + q + carry; val sum = if (carry > 0) "$p + $q + $carry = $s" else "$p + $q = $s"; val more = x / 10 > 0 || y / 10 > 0; out += "${PLACES[k]}: " + m(sum) + if (s >= 10 && more) "، أكتب ${s % 10} وأحتفظ بـ 1." else "، أكتب $s."; carry = if (s >= 10 && more) 1 else 0; x /= 10; y /= 10; k++ }
        return out + m("${f(a)} + ${f(b)} = ${f(a + b)}") }
    fun subSteps(a: Int, b: Int): List<String> { if (a < 10) return listOf("أبدأ من $a وأعد $b إلى الوراء.", m("$a - $b = ${a - b}")); val out = ArrayList<String>(); var x = a; var y = b; var k = 0; var carry = 0
        while (x > 0 || y > 0 || carry > 0) { val p = x % 10; val q = y % 10 + carry; if (x == 0 && q == 0) break; val lend = p < q; val top = if (lend) p + 10 else p; out += "${PLACES[k]}: " + (if (carry > 0) "أطرح الاحتفاظ أيضا، " else "") + (if (lend) "$p أصغر من $q، آخذ 10: " else "") + m("$top - $q = ${top - q}") + if (lend) " وأحتفظ بـ 1." else "."; carry = if (lend) 1 else 0; x /= 10; y /= 10; k++ }
        return out + m("${f(a)} - ${f(b)} = ${f(a - b)}") }
    private fun mulSteps(a: Int, b: Int): List<String> { if (a < 10 && b < 10) return listOf("$a مكررة $b مرات.", m(List(b.coerceAtLeast(1)) { "$a" }.joinToString(" + ") + " = ${a * b}"), m("$a × $b = ${a * b}"))
        val parts = ArrayList<String>(); val vals = ArrayList<Int>(); var y = b; var p = 1; while (y > 0) { val d = y % 10 * p; if (d > 0) { parts += m("${f(a)} × ${f(d)} = ${f(a * d)}"); vals += a * d }; y /= 10; p *= 10 }
        if (b < 10) { val t = a / 10 * 10; val u = a % 10; return if (u == 0) listOf(m("${f(a / 10)} × $b = ${f(a / 10 * b)}") + "، ثم أضع الصفر.", m("${f(a)} × $b = ${f(a * b)}")) else listOf(m("$u × $b = ${u * b}"), m("${f(t)} × $b = ${f(t * b)}"), m("${f(t * b)} + ${u * b} = ${f(a * b)}")) }
        return parts + if (vals.size > 1) listOf("أجمع: " + m(vals.joinToString(" + ") { f(it) } + " = ${f(a * b)}")) else emptyList() }

    fun make(spec: String, r: Random): Exercise { val a = spec.split(":"); fun i(k: Int, d: Int = 10) = a.getOrNull(k)?.toIntOrNull() ?: d
        fun n(from: Int, to: Int) = r.nextInt(from, to + 1)
        val max = i(1)
        return when (a[0]) {
            "count" -> { val x = n(1, max); val e = listOf("🍎", "⭐", "🐟", "🌸").random(r); pick("كم عدد العناصر؟", "$x", near(r, x, listOf(1, 2)).take(3), "أشير إلى كل عنصر مرة واحدة وأعد.", "آخر عدد أقوله هو الجواب: $x.", pic = (1..x).joinToString("") { k -> e + if (k % 5 == 0) "\n" else " " }.trim()) }
            "next" -> { val x = n(1, max - 1); if (r.nextBoolean()) num("ما العدد الذي يأتي مباشرة بعد ${f(x)}؟", x + 1, "أضيف 1.", m("${f(x)} + 1 = ${f(x + 1)}")) else num("ما العدد الذي يأتي مباشرة قبل ${f(x)}؟", x - 1, "أطرح 1.", m("${f(x)} - 1 = ${f(x - 1)}")) }
            "cmp" -> { val x = n(1, max); var y = if (r.nextInt(5) == 0) x else if (r.nextBoolean()) n(1, max) else (x + n(-9, 9)).coerceIn(1, max); if (max > 20 && r.nextInt(3) == 0) { val t = x.toString().reversed().trimStart('0').toIntOrNull() ?: y; y = t }; val s = if (x > y) ">" else if (x < y) "<" else "="
                val why = if (x == y) "العددان متساويان: لهما نفس الأرقام في نفس المنازل." else if (x.toString().length != y.toString().length) "العدد الذي له أرقام أكثر هو الأكبر: ${f(maxOf(x, y))}." else { val k = x.toString().zip(y.toString()).indexOfFirst { (p, q) -> p != q }; val l = x.toString().length - 1 - k; "أبدأ من اليسار. أول فرق في منزلة ${PLACES[l]}: ${maxOf(x.toString()[k], y.toString()[k])} أكبر من ${minOf(x.toString()[k], y.toString()[k])}." }
                pick("ضع العلامة المناسبة: " + m("${f(x)} … ${f(y)}"), s, listOf(">", "<", "=") - s, why, m("${f(x)} $s ${f(y)}"), "رأس العلامة يشير إلى العدد الأصغر.") }
            "big" -> { val l = generateSequence { n(max / 10, max) }.distinct().take(4).toList(); val up = r.nextBoolean(); val w = if (up) l.max() else l.min(); pick(if (up) "ما أكبر عدد؟" else "ما أصغر عدد؟", f(w), (l - w).map { f(it) }, "أقارن عدد الأرقام أولا، ثم الأرقام من اليسار إلى اليمين.", "الترتيب التصاعدي: " + m(l.sorted().joinToString(" < ") { f(it) })) }
            "place" -> { val x = n(max / 10, max - 1); val s = x.toString(); val k = n(0, s.length - 1); val d = s[s.length - 1 - k]; num("ما رقم ${PLACES[k]} في العدد ${f(x)}؟", d.digitToInt(), "أقرأ المنازل من اليمين: " + s.reversed().mapIndexed { j, q -> "${PLACES[j]} $q" }.joinToString("، ") + ".", "رقم ${PLACES[k]} هو $d.") }
            "split" -> { val x = n(max / 10 + 1, max - 1).let { if (it.toString().count { q -> q != '0' } < 2) it + 11 else it }; val parts = x.toString().reversed().mapIndexed { k, q -> q.digitToInt() * Math.pow(10.0, k.toDouble()).toInt() }.reversed().filter { it > 0 }; val k = r.nextInt(parts.size); num("أكمل التفكيك: " + m("${f(x)} = " + parts.mapIndexed { j, q -> if (j == k) "…" else f(q) }.joinToString(" + ")), parts[k], "أنظر إلى منزلة كل رقم.", m("${f(x)} = " + parts.joinToString(" + ") { f(it) })) }
            "add" -> { val x = n(max / 20 + 1, max - max / 20 - 1); val y = n(1, max - x); num("أحسب: " + m("${f(x)} + ${f(y)}"), x + y, *addSteps(x, y).toTypedArray()) }
            "sub" -> { val x = n(max / 5 + 1, max); val y = n(1, x); num("أحسب: " + m("${f(x)} - ${f(y)}"), x - y, *subSteps(x, y).toTypedArray(), "التثبت: " + m("${f(x - y)} + ${f(y)} = ${f(x)}")) }
            "hole" -> { val x = n(1, max - 1); val y = n(1, max - x); num("جد العدد الناقص: " + m("${f(x)} + … = ${f(x + y)}"), y, "العدد الناقص هو الفرق.", m("${f(x + y)} - ${f(x)} = ${f(y)}")) }
            "mul" -> { val x = n(2, max); val y = n(2, i(2, 9)); num("أحسب: " + m("${f(x)} × ${f(y)}"), x * y, *mulSteps(x, y).toTypedArray()) }
            "div" -> { val y = n(2, i(2, 9)); val q = n(2, max); val rest = if (a.getOrNull(3) == "r") n(1, y - 1) else 0; val x = q * y + rest
                if (rest == 0) num("أحسب: " + m("${f(x)} ÷ $y"), q, "أبحث عن العدد الذي إذا ضربته في $y أجد ${f(x)}.", m("${f(q)} × $y = ${f(x)}"), m("${f(x)} ÷ $y = ${f(q)}")) else num("ما باقي قسمة ${f(x)} على $y؟", rest, "أقرب مضاعف لـ $y لا يتجاوز ${f(x)} هو ${f(q * y)}: " + m("${f(q)} × $y = ${f(q * y)}"), m("${f(x)} - ${f(q * y)} = $rest"), "الباقي $rest أصغر من القاسم $y.") }
            "half" -> { val x = n(1, max); if (r.nextBoolean()) num("ما ضعف العدد $x؟", 2 * x, "الضعف يعني مرتين.", m("$x + $x = ${2 * x}")) else num("ما نصف العدد ${2 * x}؟", x, "أقسم على 2 إلى جزأين متساويين.", m("$x + $x = ${2 * x}")) }
            "word" -> word(r, max)
            "price" -> { val k = n(3, 6); val p = n(2, 19) * 50; num("اشترى ${NAMES.random(r)} ${c(k, THINGS[4])} ثمن الكراس الواحد ${f(p)} مليم. كم مليما دفع؟", k * p, "ثمن الكل هو ثمن الواحد ضرب العدد.", m("${f(p)} × ${k} = ${f(k * p)}"), "${f(1000)} مليم هي دينار واحد.") }
            "conv" -> conv(a[1], r)
            "time" -> { val h = n(7, 11); val mi = n(1, 11) * 5; val d = n(2, 11) * 5; val e = h * 60 + mi + d; val t = { x: Int -> "${x / 60}:" + (x % 60).toString().padStart(2, '0') }; pick("بدأ الدرس على الساعة " + m(t(h * 60 + mi)) + " ودام $d دقيقة. متى انتهى؟", m(t(e)), listOf(m(t(e + 10)), m(t(e - 5)), m(t(e + 60))), "أجمع الدقائق: " + m("$mi + $d = ${mi + d}") + ".", if (mi + d >= 60) "${mi + d} دقيقة هي ساعة و${mi + d - 60} دقيقة." else "لا تتجاوز 60 دقيقة.", "انتهى على الساعة " + m(t(e)) + ".") }
            "peri" -> { val x = n(3, max); val y = n(2, x); when (a.getOrNull(2)) { "c" -> num("مربع ضلعه ${f(x)} صم. ما محيطه بالصنتمتر؟", 4 * x, "للمربع 4 أضلاع متساوية: المحيط = الضلع `× 4`.", m("${f(x)} × 4 = ${f(4 * x)}")); else -> num("مستطيل طوله ${f(x)} صم وعرضه ${f(y)} صم. ما محيطه بالصنتمتر؟", 2 * (x + y), "المحيط = (الطول + العرض) `× 2`.", m("${f(x)} + ${f(y)} = ${f(x + y)}"), m("${f(x + y)} × 2 = ${f(2 * (x + y))}")) } }
            "area" -> area(a[1], i(2, 12), r)
            "vol" -> { val x = n(2, max); val y = n(2, max); val z = n(2, max); num("متوازي مستطيلات طوله $x صم وعرضه $y صم وارتفاعه $z صم. ما حجمه بالصنتمتر المكعب؟", x * y * z, "الحجم = الطول `×` العرض `×` الارتفاع.", m("$x × $y = ${x * y}"), m("${x * y} × $z = ${f(x * y * z)}")) }
            "dec" -> dec(a[1], r)
            "frac" -> frac(a[1], r)
            "pct" -> { val p = listOf(5, 10, 20, 25, 30, 50, 75).random(r); val x = n(2, 20) * 20; val v = x * p / 100; if (x * p % 100 != 0) return make("pct", r); if (r.nextBoolean()) num("كم يساوي $p% من $x؟", v, "$p% تعني $p من كل 100.", m("$x × $p = ${f(x * p)}"), m("${f(x * p)} ÷ 100 = ${f(v)}")) else num("ثمن لعبة $x دينارا. خفّض التاجر الثمن بـ $p%. كم دينارا أصبح الثمن؟", x - v, "مقدار التخفيض: " + m("$x × $p ÷ 100 = ${f(v)}"), "الثمن الجديد: " + m("$x - ${f(v)} = ${f(x - v)}")) }
            "speed" -> { val v = n(4, 12) * 10; val t = n(2, 6); val d = v * t; val h = c(t, N("ساعة", "ساعات", "ساعة")).let { if (t == 2) "ساعتين" else it }; when (r.nextInt(3)) { 0 -> num("تسير سيارة بسرعة $v كم في الساعة مدة $h. كم كيلومترا تقطع؟", d, "المسافة = السرعة `×` المدة.", m("$v × $t = $d")); 1 -> num("قطعت سيارة $d كم في $h. ما معدل سرعتها بالكيلومتر في الساعة؟", v, "السرعة = المسافة `÷` المدة.", m("$d ÷ $t = $v")); else -> num("تسير حافلة بسرعة $v كم في الساعة. كم ساعة تحتاج لتقطع $d كم؟", t, "المدة = المسافة `÷` السرعة.", m("$d ÷ $v = $t")) } }
            "scale" -> { val s = listOf(100, 1000, 10000, 100000).random(r); val x = n(2, 15); val real = x.toLong() * s; val (q, u) = if (s >= 100000) real / 100000 to "كم" else real / 100 to "م"; num("على تصميم سلّمه " + m("1/${f(s)}") + " قست طولا فوجدت $x صم. كم يساوي في الواقع بـ$u؟", q.toInt(), "1 صم على التصميم يمثل ${f(s)} صم في الواقع.", m("$x × ${f(s)} = ${f(real)}") + " صم", "${f(real)} صم = ${f(q)} $u") }
            "prop" -> { val k = n(3, 6); val u = n(2, 9); val t = (3..10).filter { it != k }.random(r); num("ثمن ${c(k, THINGS[1])} ${f(k * u)} دينارا. ما ثمن ${c(t, THINGS[1])} من نفس النوع بالدينار؟", t * u, "أبحث عن ثمن الواحد: " + m("${k * u} ÷ $k = $u"), "ثم أضرب: " + m("$u × $t = ${t * u}")) }
            "mean" -> { val k = n(3, 5); val avg = n(8, 17); val l = MutableList(k) { avg }; for (j in 0 until k - 1 step 2) { val g = n(0, 3); l[j] += g; l[j + 1] -= g }; num("أعداد تلميذ: " + l.joinToString("، ") + ". ما معدله؟", avg, "أجمع: " + m(l.joinToString(" + ") + " = ${l.sum()}"), "أقسم على عددها: " + m("${l.sum()} ÷ $k = $avg")) }
            "divis" -> { val d = listOf(2, 3, 4, 5, 9).random(r); val good = d * n(12, 120); val bad = generateSequence { n(50, 999) }.filter { it % d != 0 }.distinct().take(3).toList(); pick("أي عدد يقبل القسمة على $d؟", f(good), bad.map { f(it) }, when (d) { 2 -> "رقم آحاده 0 أو 2 أو 4 أو 6 أو 8."; 5 -> "رقم آحاده 0 أو 5."; 4 -> "العدد المكون من رقمي الآحاد والعشرات يقبل القسمة على 4."; else -> "أجمع أرقامه: " + m(good.toString().toList().joinToString(" + ") + " = ${good.toString().sumOf { it.digitToInt() }}") + "، وهذا المجموع يقبل القسمة على $d." }, m("${f(good)} ÷ $d = ${f(good / d)}")) }
            "lcm" -> { val x = n(2, 12); val y = (2..12).filter { it != x }.random(r); val v = x / gcd(x, y) * y; num("ما أصغر مضاعف مشترك للعددين $x و$y غير الصفر؟", v, "مضاعفات $x: " + (1..v / x).joinToString("، ") { "${it * x}" } + ".", "مضاعفات $y: " + (1..v / y).joinToString("، ") { "${it * y}" } + ".", "أول عدد في القائمتين: $v.") }
            "sumdiff" -> { val x = n(5, max); val y = x + n(2, 20); val who = NAMES.shuffled(r); num("عند ${who[0]} و${who[1]} معا ${c(x + y, CARD)}. عند ${who[0]} ${y - x} أكثر من ${who[1]}. كم بطاقة عند ${who[1]}؟", x, "أطرح الفرق: " + m("${x + y} - ${y - x} = ${2 * x}"), "أصبح النصيبان متساويين، أقسم على 2: " + m("${2 * x} ÷ 2 = $x"), "نصيب ${who[0]}: " + m("$x + ${y - x} = $y")) }
            "round" -> { val u = listOf(10, 100, 1000).filter { it < max }.random(r); val x = n(u + 1, max).let { if (it % u == 0) it + 1 else it }; val lo = x / u * u; val v = if (x - lo >= u / 2) lo + u else lo; num("ما القيمة التقريبية للعدد ${f(x)} إلى أقرب ${when (u) { 10 -> "عشرة"; 100 -> "مائة"; else -> "ألف" }}؟", v, "العدد بين ${f(lo)} و${f(lo + u)}.", "الفرق مع ${f(lo)} هو ${f(x - lo)}، ومع ${f(lo + u)} هو ${f(lo + u - x)}.", "الأقرب ${f(v)}." + if (x - lo == u / 2) " عند التساوي نختار الأكبر." else "") }
            else -> error("Exercice inconnu : $spec") } }

    private fun word(r: Random, max: Int): Exercise { val w = THINGS.random(r); val who = NAMES.random(r); val x = r.nextInt(maxOf(3, max / 5), max / 2 + 1); val y = r.nextInt(3.coerceAtMost(x - 1).coerceAtLeast(1), x)
        return if (r.nextBoolean()) num("عند $who ${c(x, w)}، ثم أخذ ${c(y.coerceAtLeast(3), w)} أخرى. كم أصبح عنده؟", x + y.coerceAtLeast(3), "أخذ أكثر، إذن أجمع.", *addSteps(x, y.coerceAtLeast(3)).toTypedArray()) else num("عند $who ${c(x, w)}، أعطى منها ${f(y)} لصديقه. كم بقي عنده؟", x - y, "أعطى، إذن أطرح.", *subSteps(x, y).toTypedArray()) }

    private fun conv(k: String, r: Random): Exercise { class U(val big: String, val small: String, val by: Int); val t = when (k) { "len" -> listOf(U("م", "صم", 100), U("كم", "م", 1000), U("صم", "مم", 10), U("م", "دسم", 10)); "mass" -> listOf(U("كغ", "غ", 1000), U("ق", "كغ", 100), U("ط", "كغ", 1000)); "cap" -> listOf(U("ل", "صل", 100), U("ل", "دسل", 10), U("هل", "ل", 100)); "min" -> listOf(U("ساعة", "دقيقة", 60), U("دقيقة", "ثانية", 60)); "money" -> listOf(U("دينار", "مليم", 1000)); else -> listOf(U("م²", "دسم²", 100), U("دسم²", "صم²", 100), U("هكتار", "م²", 10000)) }.random(r)
        val x = r.nextInt(2, if (k == "min") 10 else 30); return if (r.nextBoolean()) num("حوّل إلى ${t.small}: $x ${t.big}", x * t.by, "1 ${t.big} = ${f(t.by)} ${t.small}", m("$x × ${f(t.by)} = ${f(x * t.by)}")) else num("حوّل إلى ${t.big}: ${f(x * t.by)} ${t.small}", x, "${f(t.by)} ${t.small} = 1 ${t.big}", m("${f(x * t.by)} ÷ ${f(t.by)} = $x")) }

    private fun area(k: String, max: Int, r: Random): Exercise { val x = r.nextInt(3, max + 1); val y = r.nextInt(2, max + 1); return when (k) {
        "c" -> num("مربع ضلعه $x صم. ما مساحته بالصنتمتر المربع؟", x * x, "مساحة المربع = الضلع `×` الضلع.", m("$x × $x = ${f(x * x)}"))
        "r" -> { val l = maxOf(x, y) + 1; val w = minOf(x, y); num("مستطيل طوله $l صم وعرضه $w صم. ما مساحته بالصنتمتر المربع؟", l * w, "مساحة المستطيل = الطول `×` العرض.", m("$l × $w = ${f(l * w)}")) }
        "t" -> { val h = 2 * y; num("مثلث قاعدته $x صم وارتفاعه $h صم. ما مساحته بالصنتمتر المربع؟", x * h / 2, "مساحة المثلث = القاعدة `×` الارتفاع `÷ 2`.", m("$x × $h = ${f(x * h)}"), m("${f(x * h)} ÷ 2 = ${f(x * h / 2)}")) }
        "p" -> num("متوازي أضلاع قاعدته $x صم وارتفاعه $y صم. ما مساحته بالصنتمتر المربع؟", x * y, "مساحة متوازي الأضلاع = القاعدة `×` الارتفاع.", m("$x × $y = ${f(x * y)}"))
        "z" -> { val b = x + 2 * r.nextInt(1, 5); val h = r.nextInt(2, 11); num("شبه منحرف قاعدته الكبرى $b صم وقاعدته الصغرى $x صم وارتفاعه $h صم. ما مساحته بالصنتمتر المربع؟", (b + x) * h / 2, "المساحة = (القاعدة الكبرى + القاعدة الصغرى) `×` الارتفاع `÷ 2`.", m("$b + $x = ${b + x}"), m("${b + x} × $h = ${f((b + x) * h)}"), m("${f((b + x) * h)} ÷ 2 = ${f((b + x) * h / 2)}")) }
        "l" -> { val d = BigDecimal("3.14"); val v = d * BigDecimal(2 * x); num("دائرة شعاعها $x صم. ما محيطها بالصنتمتر؟ استعمل " + m("π = 3,14"), v, "القطر = `$x × 2 = ${2 * x}` صم.", "محيط الدائرة = القطر `× 3,14`.", m("${2 * x} × 3,14 = ${f(v)}")) }
        else -> { val v = BigDecimal("3.14") * BigDecimal(x * x); num("قرص شعاعه $x صم. ما مساحته بالصنتمتر المربع؟ استعمل " + m("π = 3,14"), v, "مساحة القرص = الشعاع `×` الشعاع `× 3,14`.", m("$x × $x = ${x * x}"), m("${x * x} × 3,14 = ${f(v)}")) } } }

    private fun dec(k: String, r: Random): Exercise { fun d(max: Int) = BigDecimal(r.nextInt(11, max * 10).let { if (it % 10 == 0) it + 1 else it }).movePointLeft(1)
        fun d2(max: Int) = BigDecimal(r.nextInt(101, max * 100).let { if (it % 10 == 0) it + 3 else it }).movePointLeft(2)
        return when (k) {
        "add" -> { val x = d(40); val y = d2(30); num("أحسب: " + m("${f(x)} + ${f(y)}"), x + y, "أضع الفاصل تحت الفاصل وأكمل بصفر: " + m("${f(x)}0") + " و" + m(f(y)) + ".", m("${f(x)} + ${f(y)} = ${f(x + y)}")) }
        "sub" -> { val p = d2(30); val q = d(40); val x = maxOf(p, q); val y = minOf(p, q); if (x.compareTo(y) == 0) return dec(k, r); num("أحسب: " + m("${f(x)} - ${f(y)}"), x - y, "أضع الفاصل تحت الفاصل، وأكمل بالأصفار حتى يتساوى عدد الأرقام بعد الفاصل.", m("${f(x)} - ${f(y)} = ${f(x - y)}"), "التثبت: " + m("${f(x - y)} + ${f(y)} = ${f(x)}")) }
        "ten" -> { val x = d2(50); val t = listOf(10, 100, 1000).random(r); if (r.nextBoolean()) num("أحسب: " + m("${f(x)} × ${f(t)}"), x * BigDecimal(t), "أنقل الفاصل إلى اليمين بعدد الأصفار: ${t.toString().length - 1}.", m("${f(x)} × ${f(t)} = ${f(x * BigDecimal(t))}")) else { val y = x.movePointRight(1); num("أحسب: " + m("${f(y)} ÷ ${f(t)}"), y.movePointLeft(t.toString().length - 1), "أنقل الفاصل إلى اليسار بعدد الأصفار: ${t.toString().length - 1}.", m("${f(y)} ÷ ${f(t)} = ${f(y.movePointLeft(t.toString().length - 1))}")) } }
        "mul" -> { val x = d(20); val y = d(6); val p = x.unscaledValue().toInt(); val q = y.unscaledValue().toInt(); num("أحسب: " + m("${f(x)} × ${f(y)}"), x * y, "أضرب دون الفاصل: " + m("$p × $q = ${f(p * q)}"), "في العددين رقمان بعد الفاصل، إذن أترك رقمين بعد الفاصل في الجداء.", m("${f(x)} × ${f(y)} = ${f(x * y)}")) }
        "cmp" -> { val x = d(10); val y = BigDecimal(x.unscaledValue().toInt() * 10 + listOf(-5, 5, 0, 12, -12).random(r)).movePointLeft(2); val s = when (x.compareTo(y)) { 1 -> ">"; -1 -> "<"; else -> "=" }; pick("ضع العلامة المناسبة: " + m("${f(x)} … " + y.toPlainString().replace('.', ',')), s, listOf(">", "<", "=") - s, "أكمل بالصفر لأقارن: " + m("${f(x)}0") + " و" + m(y.toPlainString().replace('.', ',')) + ".", "أقارن الجزء الصحيح أولا، ثم الأجزاء من عشرة، ثم الأجزاء من مائة.") }
        else -> { val y = r.nextInt(2, 6); val q = d(15); val x = q * BigDecimal(y); num("أحسب: " + m("${f(x)} ÷ $y"), q, "أقسم الجزء الصحيح، ثم أضع الفاصل في الخارج قبل أن أنزل الرقم الذي بعد الفاصل.", m("${f(q)} × $y = ${f(x)}"), m("${f(x)} ÷ $y = ${f(q)}")) } } }

    private fun frac(k: String, r: Random): Exercise { fun n(p: Int, q: Int) = r.nextInt(p, q + 1)
        fun simp(a: Int, b: Int): String { val g = gcd(a, b); return if (b / g == 1) "${a / g}" else fr(a / g, b / g) }
        fun opts(good: String, l: List<String>) = l.filter { it != good }.distinct().take(3).map { m(it) }
        return when (k) {
        "of" -> { val b = listOf(2, 3, 4, 5, 10).random(r); val a = n(1, b - 1); val x = b * n(2, 12); num("كم يساوي " + m(fr(a, b)) + " من $x؟", x / b * a, "أقسم على المقام: " + m("$x ÷ $b = ${x / b}"), "أضرب في البسط: " + m("${x / b} × $a = ${x / b * a}")) }
        "same" -> { val b = n(4, 12); val a = n(1, b - 2); val c = n(1, b - 1 - a); val g = fr(a + c, b); pick("أحسب: " + m("${fr(a, b)} + ${fr(c, b)}"), m(g), opts(g, listOf(fr(a + c, 2 * b), fr(a + c + 1, b), fr(a * c, b), fr(a + c, b + 1))), "المقام واحد: أجمع البسطين وأبقي المقام.", m("$a + $c = ${a + c}"), m("${fr(a, b)} + ${fr(c, b)} = $g")) }
        "diff" -> { val b = n(2, 6); val d = (2..8).filter { it != b }.random(r); val a = n(1, b - 1); val c = n(1, d - 1); val l = b / gcd(b, d) * d; val p = a * l / b; val q = c * l / d; val g = simp(p + q, l); val w = listOf(fr(a + c, b + d), fr(p + q + 1, l), fr(a + c, l), fr(p + q, 2 * l)).filter { val (u, v) = it.split("/").map { z -> z.toInt() }; u * l != (p + q) * v }; pick("أحسب: " + m("${fr(a, b)} + ${fr(c, d)}"), m(g), opts(g, w), "أوحّد المقامات: أصغر مضاعف مشترك لـ $b و$d هو $l.", m("${fr(a, b)} = ${fr(p, l)}") + " و" + m("${fr(c, d)} = ${fr(q, l)}"), m("${fr(p, l)} + ${fr(q, l)} = ${fr(p + q, l)}") + if (g != fr(p + q, l)) "، وأختزل: " + m(g) else "") }
        "equal" -> { val b = n(2, 7); val a = n(1, b - 1); val z = n(2, 5); num("أكمل: " + m("${fr(a, b)} = …/${b * z}"), a * z, "ضربت المقام في $z: " + m("$b × $z = ${b * z}"), "أضرب البسط في نفس العدد: " + m("$a × $z = ${a * z}")) }
        "simp" -> { var b = n(2, 9); var a = n(1, b - 1); val g = gcd(a, b); a /= g; b /= g; val z = n(2, 6); val t = fr(a, b); pick("اختزل الكسر " + m(fr(a * z, b * z)) + " إلى أقصى حد.", m(t), opts(t, listOf(fr(a + 1, b + 1), fr(a * z, b), fr(a, b * z), fr(b, a))), "أكبر قاسم مشترك للبسط والمقام هو $z.", m("${a * z} ÷ $z = $a") + " و" + m("${b * z} ÷ $z = $b"), m("${fr(a * z, b * z)} = $t")) }
        else -> { val b = n(3, 10); val a = n(1, b - 1); val c = (1 until b + 3).filter { it != a }.random(r); val s = if (a > c) ">" else "<"; pick("ضع العلامة المناسبة: " + m("${fr(a, b)} … ${fr(c, b)}"), s, listOf(">", "<", "=") - s, "المقام واحد: أقارن البسطين.", m("$a $s $c"), "إذن " + m("${fr(a, b)} $s ${fr(c, b)}")) } } }
}
