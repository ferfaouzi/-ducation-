package tn.monfrancais.intelligent

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.data.*
import kotlin.random.Random

/** « Mon école » : chaque chapitre est ouvert et fait en entier, avec des erreurs volontaires, sur la vraie application. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
abstract class SchoolWalk {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun tap(t: String) = rule.onAllNodes((hasText(t) or hasContentDescription(t)) and hasClickAction() and isEnabled()).onLast().performSemanticsAction(SemanticsActions.OnClick)
    private fun has(t: String) = rule.onAllNodes(hasText(t, substring = true) or hasContentDescription(t, substring = true)).fetchSemanticsNodes().isNotEmpty()
    private fun focused(at: String, tv: Boolean) { if (tv) assertTrue("$at : rien de sélectionné", rule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty()) }
    private fun write(h: Harness, e: Exercise, t: String) { t.forEach { tap(when (it) { ' ' -> "espace"; ',' -> "virgule"; else -> "$it" }) }; h.settle(60) }
    private fun last(at: String, f: () -> Unit) = try { f() } catch (x: Throwable) { throw AssertionError("$at : ${x.message?.take(400)}", x) }

    protected fun walk(q: String, pick: (Int, Chapter) -> Boolean) { val h = Harness(rule, q, Settings(onboarded = true, reduceMotion = true)); val tv = "television" in q; val x = runBlocking { h.app.content.school() }; val who = runBlocking { h.app.settings.now().profileId }; val list = x.chapters.filterIndexed(pick); assertTrue(list.isNotEmpty())
        list.forEach { c -> last(c.id) { h.go("chapitre/${c.id}~0~11"); focused(c.id, tv); c.points.forEach { assertTrue(it.text, has(it.text)) }; tap("Voir un exemple"); h.settle(150); focused("${c.id} exemple", tv); c.examples.forEach { assertTrue(it.text, has(it.text)) }; if (c.makers.isNotEmpty()) { tap("Un autre exemple"); h.settle(80); assertTrue(has("الجواب الصحيح")) }
            tap("Je m'exerce"); h.settle(150); val l = c.series(Random(11)); val queue = l.indices.toMutableList(); var k = 0; var firstOk = 0
            while (k < queue.size) { val e = l[queue[k]]; val redo = k >= l.size; val miss = k % 3 == 0 && !redo; last("${e.ask} (${e.answer})") { focused("question", tv)
                if (miss) { queue += queue[k]; if (e.typed) { write(h, e, if (e.number) (if (e.answer == "1") "2" else "1") else e.answer.last().toString()); tap("Corriger") } else tap(e.options[1]); h.settle(100); val done = e.options.size == 2; assertTrue("indice absent", has(if (done) "Voici la correction" else "Voici un indice")) } else if (!redo) firstOk++
                if (!(miss && e.options.size == 2)) { if (e.typed) { write(h, e, e.answer); tap("Corriger") } else tap(e.answer); h.settle(100); assertTrue("bonne réponse refusée", has("Oui, c'est juste")) }
                assertTrue("correction absente", has("الجواب الصحيح")); tap(if (k == queue.lastIndex) "J'ai fini" else "Question suivante"); h.settle(120) }; k++ }
            assertTrue(has("Leçon terminée")); assertTrue(has("$firstOk bonnes réponses du premier coup sur ${l.size}")); rule.waitUntil(5000) { runBlocking { h.app.dao.lesson(who, ECOLE + c.id)?.done == true } }; rule.runOnUiThread { h.nav.home() }; h.settle(120) } }
        val kept = runBlocking { h.app.dao.attempts(who, 0) }; assertTrue(kept.isNotEmpty() && kept.all { it.kind == "school" }); assertTrue(runBlocking { h.app.progress.practices(who) }.isEmpty()) }
}
class SchoolMathsTest : SchoolWalk() { @Test fun debut() = walk(TV_1080) { _, c -> c.subject == Subject.MATHS && c.grade <= 2 }; @Test fun milieu() = walk(TV_1080) { _, c -> c.subject == Subject.MATHS && c.grade in 3..4 }; @Test fun fin() = walk(TV_1080) { _, c -> c.subject == Subject.MATHS && c.grade >= 5 } }
class SchoolArabeTest : SchoolWalk() { @Test fun debut() = walk(TV_1080) { _, c -> c.subject == Subject.ARABE && c.grade <= 3 }; @Test fun fin() = walk(TV_1080) { _, c -> c.subject == Subject.ARABE && c.grade > 3 } }
class SchoolLanguesTest : SchoolWalk() { @Test fun francais() = walk(TV_1080) { _, c -> c.subject == Subject.FRANCAIS }; @Test fun anglais() = walk(TV_1080) { _, c -> c.subject == Subject.ANGLAIS } }
class SchoolEveilTest : SchoolWalk() { @Test fun eveil() = walk(TV_1080) { _, c -> c.subject == Subject.EVEIL }; @Test fun societe() = walk(TV_1080) { _, c -> c.subject in listOf(Subject.HISTOIRE, Subject.GEO, Subject.CIVIQUE, Subject.ISLAM) } }
class SchoolPhoneTest : SchoolWalk() { @Test fun telephone() = walk(PHONE_SMALL) { i, _ -> i % 7 == 0 }
    /** Test d'une matière : deux réponses justes, le reste « je ne sais pas » ; puis année gardée et rapport pour les parents. */
    @Test fun testEtRapport() { val h = Harness(rule, PHONE, Settings(onboarded = true, reduceMotion = true)); rule.runOnUiThread { h.nav.go("ecole") }; h.settle(); fun t(s: String) = rule.onAllNodes((hasText(s) or hasContentDescription(s)) and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        t("5e année"); h.settle(); assertEquals(5, runBlocking { h.app.settings.now().grade }); t("Mathématiques"); h.settle(); t("Je me teste"); h.settle(); repeat(10) { t("Je ne sais pas"); h.settle(120) }; rule.onNodeWithText("0 réponses justes sur 10").assertExists(); assertEquals(10, rule.onAllNodesWithText("الجواب الصحيح:", useUnmergedTree = true).fetchSemanticsNodes().size)
        val id = runBlocking { h.app.settings.now().profileId }; rule.waitUntil(5000) { runBlocking { h.app.dao.lesson(id, "controle_maths_5")?.stars == 1 } }; val r = runBlocking { h.app.progress.report(h.app.dao.profilesNow()[0], h.app.content.lib()) }; assertEquals(0 to 10, r.school["maths_5"]); assertEquals(0, r.exerciseCount) } }
