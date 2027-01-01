package tn.monfrancais.intelligent

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tn.monfrancais.domain.*
import tn.monfrancais.domain.companion.PageLook
import tn.monfrancais.intelligent.companion.*
import tn.monfrancais.intelligent.data.*
import java.net.InetAddress

/** « Tout comprendre », professeur, cahier et photo entre téléphone et TV. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
class ExtensionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun Harness.until(what: String, c: () -> Boolean) { val t = System.currentTimeMillis(); while (!c()) { settle(100); check(System.currentTimeMillis() - t < 25_000) { "délai : $what" } } }
    private fun Harness.profile() = runBlocking { app.settings.now().profileId }

    @Test fun unMotInconnuSOuvreEtRevientEnRevision() { val h = Harness(rule, TV_1080, Settings(onboarded = true, autoRead = false)); h.go("feuille/copie/Je%20mange%20une%20pomme."); rule.onNodeWithText("Je comprends").performClick(); h.until("fenêtre") { has("انقل في كراسك بالقلم") }
        rule.onAllNodes(hasContentDescription("mange,", substring = true) and hasClickAction()).onFirst().performClick(); h.until("fiche") { has("verbe") }; assertTrue(has("nous mangeons")); h.until("gardé") { runBlocking { h.app.dao.lookup(h.profile(), "mange") } != null }
        val all = runBlocking { h.app.dao.skillsNow(h.profile()) }; assertTrue(all.joinToString { it.skill }, all.isNotEmpty()); val sk = all.single { it.skill == "word:manger" || it.skill == "gloss:mange" }; assertEquals(today() + 1, sk.dueDay); val lib = h.app.content.library.value!!; assertTrue(Recommender(lib).due(listOf(sk.state()), today()).isEmpty()); assertEquals(1, Recommender(lib).due(listOf(sk.state()), today() + 1).size)
        rule.onAllNodesWithContentDescription("Retour").onLast().performClick(); h.until("retour à la liste") { has("Choisis un mot") }; rule.onAllNodesWithContentDescription("Retour").onLast().performClick(); h.until("retour à la leçon") { !has("Choisis un mot") }; assertTrue(has("Copie dans ton cahier")) }

    @Test fun immersionCacheLArabeMaisLeBoutonReste() { val h = Harness(rule, TV_1080, Settings(onboarded = true, autoRead = false, mode = Translation.IMMERSION)); h.go("feuille/copie/Je%20mange%20une%20pomme."); assertFalse(has("انقل في كراسك")); rule.onNodeWithText("Je comprends").performClick(); h.until("arabe") { has("انقل") } }
    @Test fun traductionCompleteSousChaqueMot() { val h = Harness(rule, PHONE, Settings(onboarded = true, autoRead = false, mode = Translation.FULL)); h.go("feuille/copie/Je%20mange%20une%20pomme."); assertTrue(has("كراس")); assertTrue(rule.onAllNodesWithText("cahier,", substring = true).fetchSemanticsNodes().isNotEmpty()) }

    @Test fun leProfesseurRepondSansInventer() { val h = Harness(rule, PHONE, Settings(onboarded = true, autoRead = false)); h.go("teacher"); rule.onNode(hasSetTextAction()).performTextInput("Que signifie maison ?"); h.settle(); rule.onNodeWithText("Demander").performClick(); h.until("réponse") { has("« maison »") }; rule.onNodeWithText("Comment écrire ce mot ?").performScrollTo().performClick(); h.until("épelé") { has("m · a · i · s · o · n") }
        rule.onNode(hasSetTextAction()).performTextReplacement("Que signifie xylotrope ?"); h.settle(); rule.onNodeWithText("Demander").performScrollTo().performClick(); h.until("inconnu") { has("maison") } }

    private val report = WritingReport("le chat", "le chat", true, listOf(WordLook("le", "le", WordState.GOOD), WordLook("chat", "chat", WordState.GOOD)), listOf(Tip(TipKind.PRAISE, "Bien", "جيد")), .9f)
    @Test fun uneEcritureNonLueNeCompteJamais() = runBlocking { val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>(); val a = Container(c, AppDb.memory(c)); val id = a.dao.save(Profile(name = "S", avatar = "x")); a.progress.writing(id, "a", report.copy(sure = false)); assertTrue(a.dao.attempts(id, 0).isEmpty() && a.dao.skillsNow(id).isEmpty()); a.progress.writing(id, "a", report); assertEquals(.9f, a.progress.lastRegularity(id)!!, .001f); assertEquals("write:a", a.dao.skillsNow(id).single().skill) }

    /** La TV demande, le téléphone refuse une photo floue, puis rend le résultat et l'image. */
    @Test fun laTvRecoitLaPageAnalyseeParLeTelephone() { val h = Harness(rule, TV_1080, Settings(onboarded = true, autoRead = false)); val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default); val ph = CompanionManager(h.ctx, AppDb.memory(h.ctx).dao(), h.app.settings, scope, { it }, { it })
        h.app.companion.startTv(InetAddress.getLoopbackAddress()); h.until("attente") { h.app.companion.tv.value is LinkState.Waiting }; assertTrue(ph.connectQr((h.app.companion.tv.value as LinkState.Waiting).qr!!)); h.until("lien") { h.app.companion.tvConnected }
        h.go("feuille/copie/le%20chat"); rule.onNodeWithText("Montrer mon cahier au téléphone").performScrollTo().performClick(); h.until("demande") { ph.shoot.value?.text == "le chat" }; runBlocking { ph.answerPage(ph.shoot.value!!, PageLook(0, again = "La photo est floue. Tiens le téléphone sans bouger."), null) }; h.until("nouvelle photo demandée") { has("La photo est floue") }
        h.until("nouvelle demande") { ph.shoot.value != null }; val old = ph.shoot.value!!.id; h.settle(800); val jpg = java.io.ByteArrayOutputStream().also { android.graphics.Bitmap.createBitmap(400, 120, android.graphics.Bitmap.Config.ARGB_8888).compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, it) }.toByteArray() + ByteArray(90_000)
        runBlocking { ph.answerPage(ph.shoot.value!!, PageLook(0, report = report), jpg) }; h.until("résultat") { has("✓ chat") }; assertTrue(has("Bien")); assertTrue(old > 0); h.until("progrès") { runBlocking { h.app.dao.attempts(h.profile(), 0) }.any { it.kind == "writing" && it.ok } }; scope.cancel(); h.app.companion.stopTv() }

    @Test fun chaqueLettreAUnGesteDansLesQuatreEcritures() { val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>(); val g = Container(c, AppDb.memory(c)).gestures; ('a'..'z').forEach { l -> listOf("$l", l.uppercase()).forEach { x -> listOf(true, false).forEach { k -> val s = g.of(x, k); assertTrue("$x $k", s != null && s.isNotEmpty() && s.all { it.isNotEmpty() }) } } } }

    /** Panne signalée sur la TV : taper lettre après lettre, effacer, passer d'un mot à l'autre. La fiche ne s'ouvre qu'après validation, et rien n'est gardé pendant la frappe. */
    @OptIn(ExperimentalTestApi::class) @Test fun taperDansLeDictionnaireLettreParLettre() { val h = Harness(rule, TV_1080, Settings(onboarded = true)); h.go("translate"); val field = rule.onNode(hasText("Un mot en français ou en arabe", substring = true)); field.requestFocus(); h.settle(); field.performKeyInput { pressKey(androidx.compose.ui.input.key.Key.DirectionCenter) }; h.settle(300)
        listOf("assiette", "avons", "est-ce que", "قط", "j'ai", "zzz", "pomme").forEach { w -> for (n in (1..w.length) + (w.length - 1 downTo 0)) { rule.onNode(hasSetTextAction()).performTextReplacement(w.take(n)); h.settle(60) } }
        assertTrue(runBlocking { h.app.dao.lookup(h.profile(), "a") } == null); rule.onNode(hasSetTextAction()).performTextReplacement("as"); h.until("proposition") { has("Choisis un mot") }; assertFalse(has("verbe")); rule.onNode(hasSetTextAction()).performImeAction(); h.until("fiche") { has("verbe") && has("avoir") }; assertTrue(rule.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()) }
    /** Les recherches doivent rester rapides : elles servent à chaque lettre, sur des TV peu puissantes. */
    @Test fun laRechercheResteLegere() { val c = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>(); val lib = runBlocking { Container(c, AppDb.memory(c)).content.lib() }; val d = tn.monfrancais.intelligent.ui.screens.Dictionary; d.search(lib, "a"); repeat(50) { d.search(lib, "as") }; val t = System.nanoTime(); repeat(50) { d.search(lib, "as") }; val ms = (System.nanoTime() - t) / 50e6; assertTrue("$ms ms", ms < 15) }
}
