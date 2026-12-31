package tn.monfrancais.intelligent

import android.os.Looper
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.audio.SpeechOutcome
import tn.monfrancais.intelligent.companion.*
import tn.monfrancais.intelligent.data.*
import tn.monfrancais.intelligent.ui.*
import java.net.InetAddress
import java.time.Duration

/** La classe virtuelle dans la vraie application, écran et base compris. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
class ClassTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun Harness.pump(ms: Long = 1500) { repeat((ms / 250).toInt()) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(250)); rule.mainClock.advanceTimeBy(250) }; Thread.sleep(8); rule.waitForIdle() }
    private fun key(k: Int) = rule.runOnUiThread { rule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, k)); rule.activity.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, k)) }
    private fun has(t: String) = rule.onAllNodesWithText(t, substring = true).fetchSemanticsNodes().isNotEmpty()
    private fun focused() = rule.onAllNodes(isFocused()).fetchSemanticsNodes().firstOrNull()?.config?.let { it.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: it.getOrNull(SemanticsProperties.Text)?.joinToString() }
    private fun Harness.profile() = runBlocking { app.settings.now().profileId }
    /** Phrases du professeur vues à l'écran, pour comprendre un échec. */
    private val said = ArrayList<String>()
    private fun note() { rule.onAllNodes(hasText(" ", substring = true)).fetchSemanticsNodes().mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString() }.joinToString(" / ").let { if (said.lastOrNull() != it) said += it } }
    private fun Harness.until(what: String, c: () -> Boolean) { var n = 0; val end = System.nanoTime() + 40_000_000_000; while (!c()) { if (app.coach.phase.value != tn.monfrancais.intelligent.audio.CoachPhase.IDLE) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20)); rule.mainClock.advanceTimeBy(20); Thread.sleep(20); rule.waitForIdle() } else pump(250); note(); if (n++ > 80) Thread.sleep(60); check(n < 160 || System.nanoTime() < end) { "délai dépassé : $what ; sélection : ${focused()} ; vu : ${said.takeLast(12)}" } } } // la liaison et la base tournent en temps réel : une machine lente a le droit de prendre son temps. Pendant l'écoute, l'horloge simulée n'avance donc presque pas, sinon l'attente du micro expire avant la réponse

    private fun texts() = rule.onAllNodes(hasText("", substring = true)).fetchSemanticsNodes().mapNotNull { it.config.getOrNull(SemanticsProperties.Text)?.joinToString() }
    /** Attend que le professeur ait fini de parler : écran inchangé pendant 9 s simulées, plus long que sa plus longue phrase. Parler avant l'interrompt, et ce n'est alors pas une réponse. */
    private fun Harness.quiet() { var same = 0; var last = texts(); var n = 0; while (same < 9) { pump(1000); Thread.sleep(40); val t = texts(); if (t == last) same++ else { same = 0; last = t }; check(n++ < 90) { "le professeur ne s'arrête pas : $last" } } }

    /** Une séance entière avec la seule touche OK d'une télécommande, sur une TV sans micro : jamais bloqué, toujours une sélection. */
    @Test fun seanceEntiereSurUneTvSansMicro() { ClassroomViewModel.chance = { kotlin.random.Random(6) }; shadowOf(androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()).denyPermissions(android.Manifest.permission.RECORD_AUDIO); val h = Harness(rule, TV_1080, Settings(onboarded = true, reduceMotion = true, shortClass = true)); h.go("classroom/classe_ou"); val seen = LinkedHashSet<String>(); var n = 0; var lost = 0
        while (!has("Diplôme de la séance")) { h.pump(4000); val f = focused(); if (f == null) { h.pump(1500); if (focused() == null) lost++ } else seen += f; if (f == "Parler") { key(KeyEvent.KEYCODE_DPAD_CENTER); h.pump(500); rule.runOnUiThread { rule.activity.onRequestPermissionsResult(shadowOf(rule.activity).lastRequestedPermission?.requestCode ?: 0, arrayOf(android.Manifest.permission.RECORD_AUDIO), intArrayOf(-1)) }; h.pump(1000) } else key(KeyEvent.KEYCODE_DPAD_CENTER); assertTrue("séance trop longue : $seen", n++ < 260) }
        assertEquals("moments sans sélection", 0, lost); assertTrue("des réponses ont été choisies : $seen", seen.size > 8); h.pump(1000)
        val p = h.profile(); val l = runBlocking { h.app.dao.lesson(p, "classe_ou") }!!; assertTrue(l.done && l.stars >= 1); val a = runBlocking { h.app.dao.attempts(p, 0) }.filter { it.kind == "class" }; assertTrue("${a.size}", a.size >= 15); assertEquals(0, runBlocking { h.app.dao.attempts(p, 0) }.count { it.kind == "speech" }); h.shot("classe_fin_tv")
        h.go("notebook"); h.pump(500); assertTrue(has("Mon carnet de progrès") && has("activités sur")); h.shot("classe_carnet_tv") }

    @Test fun quitterPuisReprendre() { val h = Harness(rule, PHONE, Settings(onboarded = true, reduceMotion = true)); h.go("classe"); h.pump(500); rule.onNodeWithText("Entrer en classe").performClick(); h.pump(800); repeat(12) { h.until("bouton Continuer") { rule.onAllNodesWithContentDescription("Continuer").fetchSemanticsNodes().isNotEmpty() }; rule.onAllNodesWithContentDescription("Continuer").onFirst().performClick(); h.pump(250) }; val p = h.profile(); h.until("étape gardée") { (runBlocking { h.app.dao.lesson(p, "classe_ou") }?.step ?: 0) > 2 }
        rule.onNodeWithContentDescription("Pause").performClick(); h.pump(500); assertTrue(has("Ta place est gardée")); rule.onNodeWithText("Quitter la classe").performClick(); h.pump(800); h.until("proposition de reprise") { has("Reprendre la classe") }; rule.onNodeWithText("Reprendre la classe").performClick(); h.until("reprise") { has("On reprend où on") } }

    /** Le micro est celui d'un second appareil : seule la voix est remplacée, le reste est la vraie chaîne. */
    @Test fun corrigerAVoixHaute() { val h = Harness(rule, TV_1080, Settings(onboarded = true, reduceMotion = true)); val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default); val ph = CompanionManager(h.ctx, AppDb.memory(h.ctx).dao(), h.app.settings, scope, { it }, { it }); var heard: SpeechOutcome = SpeechOutcome.NoSpeech(null); ph.listen = { _, _, _ -> heard }; h.app.companion.startTv(InetAddress.getLoopbackAddress())
        h.until("attente") { h.app.companion.tv.value is LinkState.Waiting }; assertTrue(ph.connectQr((h.app.companion.tv.value as LinkState.Waiting).qr!!)); h.until("appairage") { h.app.companion.tvConnected }; val p = h.profile(); val c = h.app.content.library.value!!.classById["classe_ou"]!!
        runBlocking { h.app.dao.save(LessonProgress(p, c.id, c.beats.indexOfFirst { it.id == "bilan_oral" }, false, 0, 1)) }; h.go("classroom/classe_ou")
        fun say(t: String?, expect: String) { heard = if (t == null) SpeechOutcome.NoSpeech(null) else SpeechOutcome.Heard(Recognition(t, .9f), null, 700); h.until("mon tour avant « $t »") { focused() == "Parler" && !has("On reprend") && h.app.coach.phase.value == tn.monfrancais.intelligent.audio.CoachPhase.IDLE }; h.quiet(); rule.onAllNodesWithContentDescription("Parler").onFirst().performClick(); h.until("réponse à « $t » : $expect") { has(expect) }; h.shot("classe_dit_" + (t ?: "silence").replace(Regex("[^a-z]"), "_")) }
        say(null, "Je n'ai rien entendu"); say("je n'ai pas compris", "Voici une autre façon"); say("un poule", "On dit : une poule"); say("poule", "C'est un bon début"); say("c'est une poule", "Juste")
        h.until("résultat gardé") { runBlocking { h.app.dao.attempts(p, 0) }.any { it.kind == "class" && it.ok } }; val a = runBlocking { h.app.dao.attempts(p, 0) }.first { it.kind == "class" }; assertTrue(a.detail!!, a.detail!!.startsWith("classe_ou;LOOK_SAY;SPEAK;1;graded")); ph.disconnect(); h.app.companion.stopTv(); scope.cancel() }

    @Test fun unPrenomNestJamaisGarde() = runBlocking { val c = Container(androidx.test.core.app.ApplicationProvider.getApplicationContext(), AppDb.memory(androidx.test.core.app.ApplicationProvider.getApplicationContext())); val id = c.dao.save(Profile(name = "S", avatar = "1f98a")); val s = c.content.base.classes.first { it.id == "classe_presentation" }; val a = s.beats.mapNotNull { it.activity }.first { it.id == "toi_nom" }
        c.progress.classroom(id, s.id, ClassResult(a, true, 0, AnswerKind.CORRECT, Phase.ALONE, "je m'appelle Yasmine")); val x = c.dao.attempts(id, 0).single(); assertNull(x.given); assertFalse(c.backup.export().contains("Yasmine")); assertEquals(Domain.COMMUNICATE, c.progress.practices(id).single().domain)
        c.progress.saveStep(id, s.id, 4); c.progress.saveStep(id, "lettre_a", 2); c.progress.reset(id, true); assertTrue(c.progress.practices(id).isEmpty()); assertNull(c.dao.lesson(id, s.id)); assertNotNull(c.dao.lesson(id, "lettre_a")); c.progress.reset(id, false); assertNull(c.dao.lesson(id, "lettre_a")) }
}
