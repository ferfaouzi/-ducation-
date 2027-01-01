package tn.monfrancais.domain

import java.io.File
import kotlin.test.*

class TutorTest {
    private val lib = Library(listOf(ContentJson.decodeFromString(ContentPack.serializer(), File("../app/src/main/assets/content/base.json").readText()))); private val tutor = Tutor(lib)
    private fun ask(t: String, current: Sense? = null) = tutor.answer(tutor.understand(t, current))

    @Test fun `les neuf demandes sont comprises en français`() { listOf("Que signifie pomme ?" to Request.MEANING, "Comment on écrit maison" to Request.SPELL, "Comment prononcer oiseau ?" to Request.PRONOUNCE, "Pourquoi on utilise dans ?" to Request.WHY, "Donne-moi un exemple avec chat" to Request.EXAMPLE, "Explique plus simplement mange" to Request.SIMPLER, "Donne-moi un exercice sur chien" to Request.EXERCISE, "Fais-moi réviser" to Request.REVISE)
        .forEach { (t, r) -> val a = tutor.understand(t); assertEquals(r, a.request, t); if (r.needsWord) assertNotNull(a.sense, t) } }
    @Test fun `le mot demandé est le bon`() { assertEquals("pomme", tutor.understand("Que signifie pomme ?").sense!!.fr); assertEquals("dans", tutor.understand("Pourquoi on utilise dans ?").sense!!.fr); assertEquals("mange", tutor.understand("Explique plus simplement mange").sense!!.fr); assertEquals("chat", tutor.understand("شنوّة معناها chat ؟").sense!!.fr) }
    @Test fun `la question en tunisien sans mot porte sur le mot affiché`() { val s = lib.glossary.sense("maison"); val a = tutor.understand("شنوّة معناها الكلمة هاذي ؟", s); assertEquals(Request.MEANING, a.request); assertEquals("maison", a.sense!!.fr) }
    @Test fun `un mot inconnu n'est jamais inventé`() { val r = ask("Que signifie xylotrope ?"); assertFalse(r.understood); assertNull(r.sense) }
    @Test fun `traduire une phrase de l'application rend sa traduction écrite`() { val (fr, ar) = lib.translations.entries.first { it.key.startsWith("J'habite") }; val r = ask("Traduis cette phrase : $fr"); assertEquals(ar, r.lines.single().ar) }
    @Test fun `épeler un mot donne ses lettres et ses accents`() { assertEquals(listOf("letter:e", "letter:t", "letter:e"), Tutor.spelled("été").map { it.second }); assertTrue(Tutor.spelled("été")[0].first.contains("aigu")) }
    @Test fun `chaque mot du glossaire reçoit une réponse`() { lib.glossary.senses.forEach { s -> Request.entries.filter { it.needsWord && it != Request.TRANSLATE }.forEach { q -> val r = tutor.answer(Tutor.Asked(q, s, null)); assertTrue(r.understood && r.lines.isNotEmpty() && r.lines.all { it.ar.isNotBlank() }, s.fr + " " + q) } } }
    @Test fun `un mot cherché revient en révision avec son sens`() { val steps = Recommender(lib).exercisesFor("gloss:mangent"); val c = steps.first() as Choice; assertEquals(lib.glossary.sense("mangent")!!.ar, c.options[c.correct].text); assertEquals(3, c.options.size) }
    @Test fun `les exemples contiennent le mot et sont traduits`() { val s = lib.glossary.sense("maison")!!; val l = lib.examples(s); assertTrue(l.isNotEmpty()); l.forEach { assertTrue(lib.glossary.read(it.fr).any { p -> p.sense?.let { x -> (x.base ?: x.fr) == "maison" } == true }, it.fr); assertTrue(it.ar.isNotBlank()) } }
}
