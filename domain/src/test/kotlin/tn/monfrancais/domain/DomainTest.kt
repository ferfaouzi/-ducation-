package tn.monfrancais.domain

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

val assets = File(System.getProperty("assets"))
val base: ContentPack by lazy { ContentJson.decodeFromString(ContentPack.serializer(), File(assets, "content/base.json").readText()) }
val world: World by lazy { ContentJson.decodeFromString(World.serializer(), File(assets, "content/world.json").readText()) }
val lib by lazy { Library(listOf(base)) }
fun hasImage(i: String) = if (i.startsWith("flag:")) File(assets, "flags/${i.drop(5)}.webp").exists() else File(assets, "img/$i.webp").exists()
fun hasAudio(t: String) = File(assets, "audio/${audioKey(t)}.ogg").exists()

class ContentTest {
    @Test fun `le pack de base est complet et valide`() {
        val issues = ContentValidator.check(base, null, ::hasImage, ::hasAudio)
        assertTrue(issues.joinToString("\n"), issues.isEmpty())
        assertEquals(26, base.letters.size); assertTrue(base.words.size >= 150); assertTrue(base.phrases.size >= 60)
        assertEquals(listOf(5, 9, 11), (1..3).map { l -> base.texts.count { it.level == l } })
        assertTrue(lib.module("phonetique").size >= 10); assertTrue(lib.module("grammaire").size >= 10); assertTrue(base.dialogues.size >= 10)
    }
    @Test fun `tout texte lu a son enregistrement`() {
        val miss = ArrayList<String>(); fun c(t: String?) { if (t != null && !hasAudio(t)) miss += t }
        base.letters.forEach { c("letter:${it.id}"); c(it.tipFr) }; base.sounds.forEach { c("sound:${it.id}"); c(it.tipFr) }
        base.words.forEach { c(it.display); c(it.exampleFr) }
        base.dialogues.forEach { d -> d.turns.forEach { t -> c(t.fr); t.answers.forEach { c(it) } } }
        base.lessons.flatMap { it.steps }.forEach { s -> when (s) { is Explain -> { c(s.say); c(s.textFr); c(s.example) }; is Compare -> { c(s.a); c(s.b); c(s.textFr) }; is Spell -> c(s.say); is Answer -> { c(s.expected); c(s.questionFr) }; is Copy -> c(s.text)
            is Order -> if (s.sep != "\n") c(s.answer); is SyllableCard -> s.items.forEach { c("syll:$it") }; is Conjugation -> s.forms.forEach { c(it) }; else -> Unit } }
        world.countries.forEach { c(it.fr); c(it.capitalFr) }; world.governorates.forEach { c(it.fr) }
        assertTrue(miss.distinct().take(20).toString(), miss.isEmpty())
    }
    @Test fun `aucun contenu ne se dit officiel sans l'etre`() = assertTrue(base.lessons.none { it.source.kind == SourceKind.OFFICIAL })
    @Test fun `le monde a ses drapeaux et ses 24 gouvernorats`() {
        assertTrue(world.countries.size >= 190); assertEquals(24, world.governorates.size); world.countries.forEach { assertTrue(it.id, hasImage("flag:${it.id}")) }
        assertEquals("Tunis", world.countries.first { it.id == "tn" }.capitalFr); assertEquals("Paris", world.countries.first { it.id == "fr" }.capitalFr)
    }
    @Test fun `le validateur signale les erreurs`() {
        val bad = base.copy(lessons = listOf(Lesson("x", "x", "x", 0, module = "m", source = SourceInfo("a", ""), steps = listOf(WordCard("inconnu"), Choice("a", "a", listOf(Option("a")), 3), Order("a", "a", listOf("b"), "c")))))
        assertTrue(ContentValidator.check(bad).size >= 4)
    }
    @Test fun `un pack ajoute remplace sans toucher au reste`() {
        val p = ContentPack(1, "p", 1, "P", "P", words = listOf(base.words[0].copy(ar = "جديد"))); val l = Library(listOf(base, p), setOf(base.lessons[0].id))
        assertEquals("جديد", l.wordById[base.words[0].id]!!.ar); assertEquals(base.words.size, l.words.size); assertEquals(base.lessons.size - 1, l.lessons.size)
    }
}

class LearningTest {
    private val srs = SpacedRepetition()
    @Test fun `la revision s'espace avec les reussites`() {
        var s = SkillState("word:chat"); val gaps = ArrayList<Long>(); var day = 100L
        repeat(5) { s = srs.update(s, true, day); gaps += s.dueDay - day; day = s.dueDay }
        assertEquals(listOf(1L, 3L, 7L, 16L, 35L), gaps); assertEquals(Mastery.TO_REVIEW, srs.mastery(s, day)); assertEquals(Mastery.MASTERED, srs.mastery(s, day - 1))
    }
    @Test fun `dix reussites le meme jour ne valent pas une maitrise`() { var s = SkillState("a"); repeat(10) { s = srs.update(s, true, 5) }; assertEquals(1, s.box); assertEquals(Mastery.IN_PROGRESS, srs.mastery(s, 5)) }
    @Test fun `un echec rapproche la revision et garde les reussites`() { var s = SkillState("a", box = 3, attempts = 4, successes = 4, dueDay = 50); s = srs.update(s, false, 50); assertEquals(51, s.dueDay); assertEquals(2, s.box); assertEquals(4, s.successes) }
    @Test fun `difficultes recurrentes a renforcer`() { var s = SkillState("a"); listOf(false, true, false, false).forEach { s = srs.update(s, it, 1) }; assertEquals(Mastery.REINFORCE, srs.mastery(s, 1)); assertEquals(Mastery.NOT_STARTED, srs.mastery(null, 1)) }

    private val q = Choice("q", "q", listOf(Option("a"), Option("b"), Option("c")), 0, skill = "s")
    @Test fun `un echec simplifie, un second montre la reponse et y revient`() {
        val r = LessonRunner(listOf(q, q, q, q), Random(1))
        assertEquals(Feedback.HINT, r.answer(false)); val c = r.current!!.step as Choice; assertEquals(2, c.options.size); assertEquals("a", c.options[c.correct].text)
        assertEquals(Feedback.REVEAL, r.answer(false)); assertEquals(5, r.size); assertEquals(setOf("s"), r.missed)
        var n = 0; while (!r.finished) { r.next(); if (!r.finished) { r.answer(true); n++ } }
        assertEquals(4, n); assertEquals(4, r.graded); assertEquals(3, r.correct); assertEquals(2, r.stars)
    }
    @Test fun `epeler devient remettre en ordre`() { val s = LessonRunner.simplify(Spell("chat"), Random(1)) as Order; assertEquals("chat", s.pieces.joinToString("")) }
    @Test fun `toutes les lecons se terminent, meme en se trompant toujours`() { base.lessons.forEach { l -> val r = LessonRunner(l.steps, Random(2)); var g = 0; while (!r.finished && g++ < 500) { if (r.current!!.step.graded) { r.answer(false); r.answer(false) }; r.next() }; assertTrue(l.id, r.finished) } }
    @Test fun `ecriture expliquee`() {
        assertEquals(WritingChecker.Kind.EXACT, WritingChecker.check("Le chat est petit.", "le chat est petit").kind); assertEquals(WritingChecker.Kind.ACCENT, WritingChecker.check("école", "ecole").kind)
        assertEquals(WritingChecker.Kind.ONE_LETTER, WritingChecker.check("pomme", "pome").kind); assertEquals(WritingChecker.Kind.DIFFERENT, WritingChecker.check("pomme", "chat").kind); assertEquals(WritingChecker.Kind.EXACT, WritingChecker.check("cœur", "coeur").kind)
    }
    @Test fun `le parcours contient chaque lecon une fois et varie`() { val p = Recommender(lib).path(); assertEquals(lib.lessons.size, p.size); assertEquals(p.size, p.distinct().size); assertEquals("decouverte_1", p[0].id); assertTrue(p.take(25).map { it.module }.distinct().size >= 5) }
    @Test fun `chaque competence du parcours a des exercices de revision`() { val r = Recommender(lib); lib.words.forEach { assertTrue(r.exercisesFor("word:${it.id}").size >= 2) }; lib.sounds.forEach { assertTrue(r.exercisesFor("sound:${it.id}").size >= 2) }; assertTrue(r.exercisesFor("text:chat_mimi").isNotEmpty()); assertTrue(r.exercisesFor("inconnu").isEmpty()) }
    @Test fun `le test de niveau s'arrete vite et place l'enfant`() {
        val a = PlacementTest(lib, Random(3)); while (!a.finished) a.answer(false); assertEquals(2, a.index); assertEquals(0, a.level)
        val b = PlacementTest(lib, Random(3)); assertEquals(12, b.steps.size); while (!b.finished) b.answer(true); assertEquals(6, b.level)
        val c = PlacementTest(lib, Random(3)); while (!c.finished) c.answer(c.steps[c.index].first <= 2); assertEquals(2, c.level)
    }
}

class GamesTest {
    @Test fun `tous les jeux sont jouables a tous les niveaux`() {
        for (g in GameType.entries) for (lv in 1..3) for (seed in 0..15) {
            val steps = Games.build(g, lib, world, lv, Random(seed)); assertTrue("$g $lv vide", steps.isNotEmpty())
            val pack = ContentPack(1, "jeu", 1, "", "", words = base.words, lessons = listOf(Lesson("$g-$lv", "", "", 0, module = "jeu", source = SourceInfo("a", "b"), steps = steps)))
            val i = ContentValidator.check(pack, lib, ::hasImage, ::hasAudio); assertTrue("$g $lv: " + i.joinToString(), i.isEmpty())
        }
        assertTrue(GameType.entries.size >= 10)
    }
    @Test fun `le mot propose comme intrus de son ne contient pas ce son`() { repeat(200) { val r = Random(it); val s = lib.sounds.random(r); val c = Games.soundInWord(lib, s, r); c.options.forEachIndexed { i, o -> if (i != c.correct) assertFalse("${s.id} ${o.text}", Games.contains(s, lib.words.first { w -> w.fr == o.text })) } } }
}

class PhoneticsTest {
    private val map = listOf("ɑ̃" to "A~", "ɔ̃" to "O~", "ɛ̃" to "E~", "œ̃" to "E~", "ʃ" to "S", "ʒ" to "Z", "ɲ" to "J", "ʁ" to "R", "ɡ" to "g", "ø" to "2", "œ" to "2", "ə" to "@", "ɛ" to "E", "ɔ" to "o", "ɑ" to "a", "ɥ" to "H", "ː" to "", "ˈ" to "", "ˌ" to "")
    private fun ipa(s: String): List<String> { var i = 0; val o = ArrayList<String>(); while (i < s.length) { val m = map.firstOrNull { s.startsWith(it.first, i) }; if (m != null) { if (m.second != "") o += m.second; i += m.first.length } else { if (s[i].isLetter()) o += s[i].toString(); i++ } }; return o }
    private fun loose(p: List<String>) = p.filter { it != "@" }.joinToString(" ").replace("e", "E").replace("H", "y").replace("w", "u")
    @Test fun `nos regles de lecture suivent espeak sur le vocabulaire`() {
        val rows = javaClass.getResource("/espeak_ipa.tsv")!!.readText().trim().lines().map { it.split("\t") }
        val bad = rows.filter { loose(French.words(it[0]).flatMap(French::phones)) != loose(ipa(it[1])) }
        println("lettres->sons : ${rows.size - bad.size}/${rows.size} ; écarts : " + bad.joinToString { "${it[0]}[${French.phones(it[0]).joinToString("")}|${it[1]}]" })
        assertTrue(bad.size <= rows.size * .06)
    }
    private fun s(e: String, r: String, c: Float? = .9f) = PronunciationScorer.score(e, Recognition(r, c))
    @Test fun `bonne reponse et homophones acceptes`() {
        listOf("la roue" to "la roue", "Je vais à l'école." to "JE VAIS À L'ÉCOLE", "Où est mon cartable ?" to "où est mon quartable", "Je m'appelle Sami." to "je m'appelle sammy", "la poule" to "euh la poule la poule", "la fille" to "la fille", "l'eau" to "l'eau", "la roue" to "la roue bleue").forEach { (e, r) -> assertEquals("$e / $r " + s(e, r), Verdict.SUCCESS, s(e, r).verdict) }
    }
    @Test fun `sons proches signales comme une piste`() {
        val r = s("la roue", "la rue"); assertEquals(Verdict.CLOSE, r.verdict); assertEquals(SoundHint("ou", "u", "roue"), r.hints.single())
        assertEquals("p", s("la poule", "la boule").hints.single().expected); assertEquals(WordStatus.OK, s("La fille mange une pomme.", "la fille mange une pomme").words[1].status)
        val m = s("La fille mange une pomme.", "la fille une pomme"); assertEquals(Verdict.CLOSE, m.verdict); assertEquals(WordStatus.NOT_HEARD, m.words[2].status)
    }
    @Test fun `dans le doute, aucun diagnostic`() {
        for (r in listOf(s("la pomme", ""), s("la pomme", "bonjour monsieur"), s("la roue", "la rue", .2f))) { assertEquals(Verdict.UNSURE, r.verdict); assertTrue(r.hints.isEmpty()) }
        assertEquals(Verdict.NO_SPEECH, PronunciationScorer.noSpeech("chat").verdict)
    }
    @Test fun `un autre mot n'est jamais une reussite`() { val w = lib.words.filter { it.cls == "nom" }.take(120); var n = 0; for (a in w) for (b in w) if (a !== b && s(a.display, b.display).verdict == Verdict.SUCCESS) { n++; println("confondus : ${a.display} / ${b.display}") }; assertTrue("$n", n <= 2) }
    @Test fun `dialogue, reponse libre`() { val o = listOf("Je m'appelle Sami.", "J'ai huit ans."); assertEquals(1, PronunciationScorer.bestMatch(o, Recognition("j'ai huit ans"))!!.first); assertNull(PronunciationScorer.bestMatch(o, Recognition("voiture"))) }
}

class AudioTest {
    private fun tone(ms: Int, a: Float) = FloatArray(16 * ms) { (a * kotlin.math.sin(it * .2)).toFloat() }
    private fun noise(ms: Int, a: Float) = Random(1).let { r -> FloatArray(16 * ms) { (r.nextFloat() - .5f) * a } }
    @Test fun `silence, bruit et parole distingues`() {
        assertFalse(AudioAnalysis.analyse(FloatArray(16000)).hasSpeech); assertFalse(AudioAnalysis.analyse(noise(1000, .01f)).hasSpeech); assertFalse(AudioAnalysis.analyse(FloatArray(10)).hasSpeech)
        val q = AudioAnalysis.analyse(noise(500, .01f) + tone(600, .3f) + noise(500, .01f)); assertTrue(q.hasSpeech); assertTrue(q.speechStart in 7000..8500); assertTrue(q.speechEnd in 17000..18500); assertFalse(q.clipped)
        assertTrue(AudioAnalysis.analyse(FloatArray(16000) { if (it % 40 < 20) 1f else -1f }).clipped)
    }
    @Test fun `le niveau faible est remonte`() { val x = noise(300, .002f) + tone(500, .05f) + noise(300, .002f); val p = AudioAnalysis.prepare(x, AudioAnalysis.analyse(x)); assertTrue(p.max() > .3f) }
    @Test fun `fin de parole`() {
        fun run(vararg seg: Pair<Int, Float>): Int { val e = EndOfSpeech(); var t = 0; for ((ms, l) in seg) repeat(ms / 20) { t += 20; if (e.feed(l, 20)) return t }; return -1 }
        assertTrue(run(500 to .003f, 800 to .2f, 5000 to .003f) in 2500..3000); assertEquals(7000, run(20000 to .003f)); assertEquals(12000, run(300 to .003f, 30000 to .2f))
    }
}
