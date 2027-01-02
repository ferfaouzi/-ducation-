package tn.monfrancais.domain

import java.io.File
import java.math.BigDecimal
import java.math.MathContext
import kotlin.random.Random
import kotlin.test.*

class SchoolTest {
    private val assets = File("../app/src/main/assets"); private val school = School.read { File(assets, "ecole/${it.file}.txt").readText() }
    private val specs = school.chapters.flatMap { it.makers }.distinct()
    private fun v(x: String): BigDecimal { val t = x.filterNot { it.isWhitespace() }.replace(',', '.'); return if ('/' in t) t.split("/").let { (a, b) -> BigDecimal(a).divide(BigDecimal(b), MathContext(12)) } else BigDecimal(t) }
    /** Recalcule « 3 + 4 × 2 » sans passer par le code qui a fabriqué l'exercice. */
    private fun calc(x: String): BigDecimal { fun split(s: String, ops: String): List<String> { val out = ArrayList<String>(); var b = ""; s.split(" ").let { l -> l.forEach { w -> if (w.length == 1 && w in ops) { out += b.trim(); out += w; b = "" } else b += " $w" } }; return out + b.trim() }
        val sum = split(x, "+-"); fun prod(s: String): BigDecimal { val p = split(s, "×÷"); var r = v(p[0]); for (i in 1 until p.size step 2) r = if (p[i] == "×") r * v(p[i + 1]) else r.divide(v(p[i + 1]), MathContext(12)); return r }
        var r = prod(sum[0]); for (i in 1 until sum.size step 2) r = if (sum[i] == "+") r + prod(sum[i + 1]) else r - prod(sum[i + 1]); return r }
    private fun near(a: BigDecimal, b: BigDecimal) = (a - b).abs() < BigDecimal("0.000001")
    private val math = Regex("`([^`]*)`"); private val plain = Regex("[0-9 ,/+\\-×÷]+")

    @Test fun lesChapitresSontComplets() { assertEquals(emptyList(), School.check(school) { File(assets, "img/$it.webp").exists() }); assertTrue(school.chapters.size >= 120, "${school.chapters.size}"); (1..6).forEach { g -> assertTrue(Subject.MATHS in school.subjects(g) && Subject.ARABE in school.subjects(g) && Subject.EVEIL in school.subjects(g), "$g") } }

    @Test fun chaqueCalculEcritEstJuste() { var n = 0
        fun line(where: String, t: String) = math.findAll(t).forEach { m -> val sides = m.groupValues[1].split(" = ", " > ", " < "); val op = Regex(" [=><] ").findAll(m.groupValues[1]).map { it.value.trim() }.toList(); if (sides.size < 2 || sides.any { !plain.matches(it) }) return@forEach
            sides.zipWithNext().forEachIndexed { i, (a, b) -> val p = calc(a); val q = calc(b); n++; assertTrue(when (op[i]) { "=" -> near(p, q); ">" -> p > q; else -> p < q }, "$where : ${m.groupValues[1]}") } }
        school.chapters.forEach { c -> (c.points + c.examples).forEach { line(c.id, it.text); it.help?.let { h -> line(c.id, h) } }; c.questions.forEach { q -> q.steps.forEach { line(c.id, it) } } }
        specs.forEach { s -> repeat(400) { k -> MathMaker.make(s, Random(k)).steps.forEach { line("$s n°$k", it) } } }; assertTrue(n > 20_000, "$n") }

    @Test fun chaqueExerciceFabriqueAUneSeuleBonneReponse() { specs.forEach { s -> repeat(400) { k -> val e = MathMaker.make(s, Random(k)); val at = "$s n°$k : ${e.ask}"; assertTrue(e.ask.isNotBlank() && e.steps.isNotEmpty() && e.steps.none { it.isBlank() }, at)
        if (e.typed) { assertTrue(e.accepts(e.answer), at); assertTrue(e.number, "$at ${e.answer}"); assertTrue(e.answer.length <= 9, "$at ${e.answer}"); assertFalse(e.accepts(e.answer + "1"), at); assertFalse(e.accepts(""), at) } else { assertEquals(e.options.size, e.options.distinct().size, at); assertTrue(e.options.size in 2..4, "$at ${e.options}"); assertEquals(e.answer, e.options[0], at)
            val nums = e.options.map { it.replace("`", "") }; if (nums.all { plain.matches(it) && it.any { c -> c.isDigit() } } && s != "frac:simp") nums.drop(1).forEach { assertFalse(near(v(it), v(nums[0])), "$at $nums") } } } } }

    @Test fun calculsDemandes() { listOf("add:999", "sub:9999", "mul:99:99", "div:40:9", "dec:add", "dec:sub", "dec:mul", "dec:ten", "dec:div").forEach { s -> repeat(300) { k -> val e = MathMaker.make(s, Random(k)); val x = math.find(e.ask)!!.groupValues[1]; assertTrue(near(calc(x), v(e.answer)), "$s $x ${e.answer}") } } }
    @Test fun signesEtDivisibilite() { repeat(500) { k -> listOf("cmp:9999", "dec:cmp", "frac:cmp").forEach { s -> val e = MathMaker.make(s, Random(k)); val (a, b) = math.find(e.ask)!!.groupValues[1].split(" … "); val c = v(a).compareTo(v(b)); assertEquals(if (c > 0) ">" else if (c < 0) "<" else "=", e.answer, e.ask) }
        val d = MathMaker.make("divis", Random(k)); val by = d.ask.filter { it.isDigit() }.toInt(); assertEquals(0, d.answer.filter { it.isDigit() }.toInt() % by); d.options.drop(1).forEach { assertNotEquals(0, it.filter { c -> c.isDigit() }.toInt() % by, d.ask) } } }
    @Test fun seriesEtControles() { school.chapters.forEach { c -> val l = c.series(Random(3)); assertTrue(l.size >= 5, "${c.id} ${l.size}"); assertEquals(l.size, l.distinctBy { it.ask + it.picture + it.options }.size, c.id) }; (1..6).forEach { g -> school.subjects(g).forEach { s -> assertTrue(school.test(g, s, Random(1)).size >= 5, "$g $s") } } }
    @Test fun chaqueTexteFrancaisAUnSensEtUneVoix() { val lib = Library(listOf(ContentJson.decodeFromString(ContentPack.serializer(), File(assets, "content/base.json").readText()))); val miss = sortedMapOf<String, String>(); val mute = ArrayList<String>()
        school.chapters.forEach { c -> c.heard.forEach { t -> lib.glossary.unknown(t).forEach { w -> if (w.length > 1 && w[0] < '\u0600' && lib.glossary.sense(w.lowercase()) == null) miss.putIfAbsent(w.lowercase(), t) }; if (!File(assets, "audio/${audioKey(t)}.ogg").exists()) mute += t } }; assertEquals(emptyMap(), miss); assertEquals(emptyList(), mute) }
    @Test fun unMauvaisChoixEstToujoursRefuse() = school.chapters.forEach { c -> c.questions.filter { !it.typed }.forEach { q -> assertTrue(q.accepts(q.options[0])); q.options.drop(1).forEach { assertFalse(q.accepts(it), "${c.id} ${q.ask} $it") } } }
    @Test fun lesCalculsSeLisentDeGaucheADroite() { fun ok(t: String) { val x = School.show(t); val rest = Regex("\u202A[^\u202C]*\u202C").replace(x, "#"); assertTrue(rest.none { it == '×' || it == '÷' || it == '<' || it == '>' || it == '+' } || Regex("[0-9#] *[×÷<>+] *[0-9#]").find(rest) == null, "$t → $rest"); assertFalse(rest.any { it in '0'..'9' }, "$t → $rest"); assertEquals(t.filterNot { it == '`' }, x.filterNot { it == '\u202A' || it == '\u202C' || it == '\u200F' }.replace('\u00A0', ' ')) }
        assertEquals("\u202A>\u202C", School.show(">")); assertTrue("\u202A(6+4)×2=20\u202C" in School.show("المحيط (6+4)×2=20.")); assertTrue("(\u200F\u202A5\u202C" in School.show("عدد (5 أقلام)"))
        school.chapters.filter { it.subject.lang == "ar" }.forEach { c -> (c.points + c.examples).forEach { ok(it.text); it.help?.let(::ok) }; c.questions.forEach { q -> (listOf(q.ask) + q.options + q.steps).forEach(::ok) } }; specs.forEach { s -> repeat(60) { k -> MathMaker.make(s, Random(k)).let { e -> (listOf(e.ask) + e.options + e.steps).forEach(::ok) } } } }
    /** Les égalités écrites sans accents graves, dans les explications, sont recalculées aussi. */
    @Test fun lesCalculsDesExplicationsSontJustes() { var n = 0; val eq = Regex("[0-9(][0-9,+\\-×÷()/]*(?:=[0-9(][0-9,+\\-×÷()/]*)+"); school.chapters.filter { it.subject.lang == "ar" }.forEach { c -> (c.points + c.examples).flatMap { listOfNotNull(it.text, it.help) }.plus(c.questions.flatMap { it.steps }).forEach { t -> eq.findAll(t.replace(" ", "")).forEach { m -> val p = m.value.trimEnd(',').split("=").map { calcP(it) }; n++; p.forEach { assertTrue(near(it, p[0]), "${c.id} : ${m.value}") } } } }; assertTrue(n > 60, "$n") }
    private fun calcP(x: String): BigDecimal { var t = x; val g = Regex("\\(([^()]*)\\)"); while (true) { val m = g.find(t) ?: break; t = t.replaceRange(m.range, calcP(m.groupValues[1]).stripTrailingZeros().toPlainString().replace('.', ',')) }; return calc(Regex("([+\\-×÷])").replace(t, " $1 ")) }
    @Test fun reponsesEcrites() { val e = Exercise("", emptyList(), "12500", listOf("x")); assertTrue(e.accepts("12 500")); assertTrue(Exercise("", emptyList(), "3,5", listOf("x")).accepts("3,50")); assertTrue(Exercise("", emptyList(), "يذهبوا", listOf("x")).accepts("يَذْهَبُوا")); assertFalse(Exercise("", emptyList(), "يذهبوا", listOf("x")).accepts("يذهبو")) }
}
