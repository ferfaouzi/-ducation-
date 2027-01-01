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
import tn.monfrancais.domain.BookKind
import tn.monfrancais.intelligent.data.*

/** « Mon livre » : toutes les pages, toutes les parties, avec les vrais textes et les vrais enregistrements. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
class BookTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun tap(t: String) = rule.onAllNodes((hasText(t) or hasContentDescription(t)) and hasClickAction()).onLast().performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
    private fun has(t: String) = rule.onAllNodes(hasText(t, substring = true) or hasContentDescription(t, substring = true)).fetchSemanticsNodes().isNotEmpty()

    private fun walk(q: String, pages: (Int) -> Boolean) { val h = Harness(rule, q, Settings(onboarded = true, reduceMotion = true)); val lib = h.app.content.library.value!!; val tv = "television" in q
        lib.book.flatMap { it.pages }.filterIndexed { i, _ -> pages(i) }.forEach { p -> h.go("livre/${p.id}"); p.sections.forEachIndexed { i, s -> val at = "${p.id} ${s.kind}"; assertTrue(at, has(s.kind.fr)); if (tv) assertTrue("$at : rien de sélectionné", rule.onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty())
            if (s.kind in listOf(BookKind.READ, BookKind.RETAIN, BookKind.TEXT, BookKind.MAKE, BookKind.NEED)) { s.items.forEach { x -> tap(x.plain); h.settle(120); assertTrue("$at ${x.plain}", has(x.tip!!.ar)) } }
            if (s.kind == BookKind.COUNT) s.items.forEachIndexed { k, x -> tap("${x.letters.length}"); h.settle(120); assertTrue("$at ${x.plain}", has(x.tip!!.fr)); if (k < s.items.lastIndex) { tap("Mot suivant"); h.settle(120) } }
            if (s.kind == BookKind.PATH) { var n = 0; while (!has("Rejouer") && n++ < 20) { tap("Lancer le dé"); h.settle(80) }; assertTrue(at, has("Rejouer")) }
            s.quiz.forEachIndexed { k, z -> val name = { j: Int -> val o = z.options[j]; o.text ?: o.say!! }; tap(name(1)); h.settle(120); assertTrue("$at : pas d'explication", has(z.why.ar)); tap(name(0)); h.settle(120); assertTrue(at, has("Oui, c'est ça")); if (k < s.quiz.lastIndex) { tap("Question suivante"); h.settle(120) } }
            tap(if (i == p.sections.lastIndex) "J'ai fini la page" else "Suite"); h.settle(150) }
            assertTrue(p.id, has("Très bien")); val id = runBlocking { h.app.settings.now().profileId }; rule.waitUntil(5000) { runBlocking { h.app.dao.lesson(id, p.id)?.done == true } }; rule.runOnUiThread { h.nav.home() }; h.settle(200) } }
    @Test fun surLaTeleDebut() = walk(TV_1080) { it < 4 }
    @Test fun surLaTeleSuite() = walk(TV_1080) { it in 4..7 }
    @Test fun surLaTeleFin() = walk(TV_1080) { it > 7 }
    @Test fun surLeTelephone() = walk(PHONE_SMALL) { it % 3 == 0 }
}
