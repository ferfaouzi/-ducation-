package tn.monfrancais.domain

import java.io.File
import kotlin.test.*

class GlossaryTest {
    private val lib by lazy { Library(listOf(ContentJson.decodeFromString(ContentPack.serializer(), File("../app/src/main/assets/content/base.json").readText()))) }
    private val g get() = lib.glossary
    private fun ar(t: String) = g.read(t).filter { it.isWord }.map { it.text to it.sense?.ar }

    @Test fun phraseDuCahierDesCharges() { val r = g.read("Le petit garçon mange une pomme.").filter { it.isWord }; assertEquals(listOf("Le", "petit", "garçon", "mange", "une", "pomme"), r.map { it.text }); assertTrue(r.all { it.sense != null }); assertEquals("ولد", r[2].sense!!.ar); assertEquals(WordClass.VERB, r[3].sense!!.cls); assertEquals("manger", r[3].sense!!.base); assertEquals("pomme", r[5].sense!!.word!!.id) }
    /** Chaque consigne française écrite directement dans un écran a son sens complet, pas seulement ses mots. */
    @Test fun lesConsignesDesEcransSontTraduites() { val seen = ArrayList<String>(); val bad = ArrayList<String>(); File("../app/src/main/kotlin").walk().filter { it.name.endsWith(".kt") }.forEach { f -> val t = f.readText()
        val inFr = Regex("\\bFr\\(([^;{}]*)").findAll(t).map { it.groupValues[1].substringBefore(", style").substringBefore(", Modifier") }.filter { !it.startsWith("tr(") } + Regex("val order = ([^;]*)").findAll(t).map { it.groupValues[1] }
        inFr.flatMap { Regex("\"([^\"$]{8,}[.!?])\"").findAll(it).map { m -> m.groupValues[1] } }.forEach { seen += it; if (lib.translations[it] == null) bad += it } }; assertTrue(seen.size >= 6); assertEquals(emptyList<String>(), bad.distinct()) }
    @Test fun laQuestionCacheSeulementLeMot() { val s = g.sense("pomme")!!; val (q, e) = lib.cloze(s, Line("La fille mange une pomme.", "البنت تأكل تفاحة."))!!; assertEquals("La fille mange une _____.", q); assertEquals("La fille mange une pomme.", e.fr); assertEquals(null, lib.cloze(s, Line("Une pomme et une pomme.", "")))
        lib.words.forEach { w -> val x = g.sense(w.fr); if (x != null) lib.examples(x, null).forEach { l -> lib.cloze(x, l)?.let { assertEquals(2, it.first.split("_____").size) } } } }
    /** Le verbe arabe suit son sujet, l'impératif reste un ordre. */
    @Test fun leVerbeSuitSonSujet() { fun v(t: String, w: String) = g.read(t).first { it.text == w }.sense!!.ar
        mapOf("Je parle." to "أتكلم", "Il parle." to "يتكلم", "Lina parle." to "تتكلم", "Sami parle." to "يتكلم", "La maîtresse parle." to "تتكلم", "On parle." to "نتكلم", "Je ne te parle pas." to "أتكلم").forEach { (t, a) -> assertEquals(a, v(t, "parle"), t) }
        assertEquals("آكل", v("Je mange.", "mange")); assertEquals("أغلق", v("Ferme les lèvres.", "Ferme")); assertEquals("اقرأ", v("Lis avec moi.", "Lis")); assertEquals("أقرأ", v("Je lis.", "lis")); assertEquals("تضع", v("Tu mets tes livres.", "mets")) }
    @Test fun lettreADeuxSens() { assertEquals("حرف", ar("La lettre A a").first { it.first == "lettre" }.second); assertEquals("رسالة", ar("J'écris une lettre.").last().second); assertEquals("حروف", ar("Lettres et sons")[0].second); assertEquals("و", ar("Lettres et sons")[1].second); assertTrue("مساعدة" in ar("J'ai besoin d'aide.").last().second!!) }
    @Test fun leTexteResteIntact() = lib.frenchTexts { t, _ -> assertEquals(t, g.read(t).joinToString("") { it.text }) }
    @Test fun lesGroupesPassentAvantLesMots() { assertEquals(listOf("Il y a", "du", "sel", "sur", "la", "table"), g.read("Il y a du sel sur la table.").filter { it.isWord }.map { it.text }); assertEquals("أنا جائع", ar("J'ai faim.")[0].second); assertEquals("هل", ar("Est-ce que tu viens ?")[0].second); assertEquals("إلى اللقاء", ar("Au revoir !")[0].second) }
    @Test fun leSensSuitLaPhrase() { assertTrue("صوت" in ar("Écoute le son OU.").first { "son" in it.first }.second!!); assertTrue("ـه" in ar("Il prend son livre.").first { it.first == "son" }.second!!); assertTrue("تقرأ" in ar("Maman lit un livre.")[0].second!!); assertEquals("سرير", ar("Le chat dort sur le lit.").last().second); assertTrue("مزرعة" in ar("Il y a un lion à la ferme.").last().second!!.replace("الم", "م")) }
    @Test fun lettresEtSyllabesNeSontPasTraduites() { assertNull(ar("La lettre A").last().second); assertNull(ar("Écoute le son AN.").last().second); assertTrue(ar("Les syllabes : la, le, li, lo, lu").drop(1).drop(1).all { it.second == null }) }
    /** Aucun mot du contenu ne laisse l'enfant sans explication, sauf les lettres et syllabes étudiées pour elles-mêmes. */
    @Test fun chaqueMotEstExplique() { val miss = sortedMapOf<String, String>(); lib.frenchTexts { t, _ -> if ('_' !in t && '[' !in t) g.unknown(t).forEach { w -> if (w.length > 3 && w[0] < '\u0600') miss.putIfAbsent(w.lowercase(), t) } }; val allowed = setOf("medecin", "fenetre", "elephant", "etoile", "mezon", "velo", "hein", "dais", "ment"); assertEquals(emptyMap(), miss.filterKeys { it !in allowed }) }
    @Test fun chaquePhraseATraductionOuMots() { var n = 0; var k = 0; lib.frenchTexts { _, ar -> n++; if (ar != null) k++ }; assertTrue(k > n * .6, "$k / $n") }
    @Test fun formesLieesEtVerbes() { val s = g.sense("mangeons")!!; assertTrue(g.sameWord(s).any { it.fr == "mange" }); assertEquals("nous mangeons", g.verb(s)!!.forms[3]); assertEquals("petit", g.relation(g.sense("grande")!!)!!.opposite); assertTrue(g.verbs.values.all { it.forms.size == 6 }) }
    @Test fun lesListesSontPropres() { g.senses.forEach { assertTrue(it.ar.isNotBlank() && it.ar.any { c -> c in '\u0600'..'\u06FF' }, it.fr); assertTrue(it.ar.none { c -> c in 'a'..'z' }, it.fr) }; assertTrue(g.senses.size > 900, "${g.senses.size}") }
}
