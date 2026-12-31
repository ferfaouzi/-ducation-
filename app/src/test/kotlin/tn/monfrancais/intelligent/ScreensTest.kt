package tn.monfrancais.intelligent

import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.data.*
import tn.monfrancais.intelligent.ui.screens.Gate

private val FIELD = SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText)
private val ROUTES = listOf("home", "hub/lettres", "hub/prononciation", "hub/ecriture", "hub/comprehension", "hub/conversation", "lessons/lecture", "programme", "path", "letters", "sounds", "sound/ou", "hard", "words", "words/animaux", "word/chat", "speak", "speak/saluer", "say/le%20chat", "compare/le%20chat", "teacher", "classe", "classroom/classe_ou", "classroom/classe_presentation", "classroom/classe_on", "classroom/classe_lecture", "classroom/classe_ecrire", "classroom/auto_voc_animaux_1", "notebook", "classparent", "games", "world", "map/tunisie", "map/monde", "country/tn", "flags", "translate", "progress", "rewards", "review", "settings", "mic", "companion", "help", "about", "parent", "profiles", "report", "recordings", "backup", "privacy", "admin", "admin/packs", "admin/lessons", "admin/add/mot", "admin/add/lecon", "admin/import")
private val STEPS = listOf("lettre_a", "session/game/LETTER/1", "session/game/MEMORY/1", "session/game/PUZZLE/1", "session/game/BINGO/1", "session/game/SENTENCE/1", "session/game/DICTATION/2", "session/game/FLAGS/1", "session/game/DIALOGUE/1")

/** Chaque écran, sur chaque type d'appareil et dans les deux langues. */
abstract class ScreensTest(private val name: String, private val q: String, private val lang: Lang) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val tv get() = "television" in q
    private fun harness() = Harness(rule, q, Settings(onboarded = true, lang = lang, autoRead = false, reduceMotion = true))
    private fun focused() = rule.onAllNodes(isFocused()).fetchSemanticsNodes()

    @Test fun tousLesEcransSaffichent() { val h = harness(); Gate.unlock(); val bad = ArrayList<String>()
        (ROUTES + STEPS.map { if ("/" in it) it else "session/lesson/$it/1" }).forEach { r -> h.go(r); val nodes = rule.onAllNodes(hasClickAction()).fetchSemanticsNodes(); if (nodes.isEmpty()) bad += "$r : rien à sélectionner"
            // Chaque bouton doit avoir un nom pour TalkBack.
            nodes.forEach { n -> val c = n.config; val label = c.getOrNull(SemanticsProperties.ContentDescription)?.joinToString("") ?: c.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }; if (label.isNullOrBlank() && c.getOrNull(SemanticsActions.SetText) == null) bad += "$r : bouton sans nom" }
            if (tv && focused().isEmpty()) bad += "$r : aucun élément sélectionné à la télécommande"; rule.runOnUiThread { h.nav.home() }; h.settle(200) }
        assertTrue(bad.joinToString("\n"), bad.isEmpty()) }

    private fun key(k: Int) = rule.runOnUiThread { rule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, k)); rule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, k)) }
    /** Trouvé sur un vrai Android TV : la sélection restait prisonnière du champ de saisie. */
    @Test fun lesFlechesSortentDesChampsDeSaisie() { org.junit.Assume.assumeTrue(tv); val h = harness(); Gate.unlock(); var fields = 0; val bad = ArrayList<String>()
        ROUTES.forEach { r -> h.go(r); val n = rule.onAllNodes(FIELD).fetchSemanticsNodes().size
            repeat(n) { i -> fields++; listOf(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_UP).forEach { k -> val f = rule.onAllNodes(FIELD)[i]; f.performScrollTo(); f.performSemanticsAction(SemanticsActions.RequestFocus); h.settle(300); val before = focused().map { it.id }; if (k == KeyEvent.KEYCODE_DPAD_DOWN) { key(KeyEvent.KEYCODE_DPAD_CENTER); h.settle(300); if (rule.onAllNodes(FIELD)[i].fetchSemanticsNode().config.getOrNull(SemanticsActions.SetText) == null) bad += "$r champ $i : OK n'ouvre pas la saisie" }; key(k); h.settle(300)
                if (focused().map { it.id } == before && (k == KeyEvent.KEYCODE_DPAD_UP || i < n - 1 || rule.onAllNodes(hasClickAction() and isEnabled()).fetchSemanticsNodes().any { it.boundsInRoot.top >= rule.onAllNodes(FIELD)[i].fetchSemanticsNode().boundsInRoot.bottom })) bad += "$r champ $i ${KeyEvent.keyCodeToString(k)}" } }
            rule.runOnUiThread { h.nav.home() }; h.settle(200) }
        assertTrue("aucun champ trouvé", fields > 0); assertTrue(bad.joinToString("\n"), bad.isEmpty()) }

    /** Suite de touches de télécommande tirée au sort : jamais d'écran sans sélection, jamais de blocage. */
    @Test fun telecommandeSansPiege() { org.junit.Assume.assumeTrue(tv); val h = harness(); Gate.lock(); val r = kotlin.random.Random(name.hashCode()); val keys = listOf(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_CENTER); val seen = HashSet<Int>(); val trail = ArrayList<String>()
        repeat(260) { i -> val k = keys.random(r); trail += KeyEvent.keyCodeToString(k).removePrefix("KEYCODE_DPAD_"); rule.runOnUiThread { rule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, k)); rule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, k)) }; h.settle(if (k == KeyEvent.KEYCODE_DPAD_CENTER) 600 else 80); val f = focused(); assertTrue("Plus de sélection après ${trail.takeLast(12)}", f.isNotEmpty()); seen += f.first().id; if (i % 45 == 44) { rule.runOnUiThread { h.nav.home() }; h.settle(400) } }
        assertTrue("seulement ${seen.size} éléments atteints", seen.size > 25) }

    @Test fun uneLeconDuDebutALaFin() { val h = harness(); h.go("session/lesson/lettre_a/1"); val next = if (lang == Lang.AR) "التالي" else "Suivant"; val skip = if (lang == Lang.AR) "تجاوز" else "Passer"; val end = if (lang == Lang.AR) "انتهت الحصة" else "Séance terminée"
        var n = 0; while (rule.onAllNodesWithText(end).fetchSemanticsNodes().isEmpty() && n++ < 30) { val x = rule.onAllNodesWithText(next).fetchSemanticsNodes().isNotEmpty(); rule.onAllNodesWithText(if (x) next else skip).onFirst().performClick(); h.settle(400) }; assertTrue("leçon non terminée", rule.onAllNodesWithText(end).fetchSemanticsNodes().isNotEmpty()); val p = runBlocking { h.app.settings.now().profileId }; rule.waitUntil(5000) { runBlocking { h.app.dao.lesson(p, "lettre_a")?.done == true } } }
}

@RunWith(ParameterizedRobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
class ScreensTvTest(n: String, q: String, l: Lang) : ScreensTest(n, q, l) { companion object { @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}") fun data() = listOf(arrayOf<Any>("tv1080-fr", TV_1080, Lang.FR), arrayOf<Any>("tv720-ar", TV_720, Lang.AR), arrayOf<Any>("tv4k-fr", TV_4K, Lang.FR)) } }
@RunWith(ParameterizedRobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
class ScreensTouchTest(n: String, q: String, l: Lang) : ScreensTest(n, q, l) { companion object { @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}") fun data() = listOf(arrayOf<Any>("telephone-fr", PHONE_SMALL, Lang.FR), arrayOf<Any>("telephone-ar", PHONE, Lang.AR), arrayOf<Any>("tablette-ar", TABLET, Lang.AR)) } }
