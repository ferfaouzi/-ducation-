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
import tn.monfrancais.domain.Recognition
import tn.monfrancais.intelligent.audio.SpeechOutcome
import tn.monfrancais.intelligent.companion.*
import tn.monfrancais.intelligent.data.*
import java.net.InetAddress

/** Parcours complet : la TV affiche la leçon, un second appareil « entend » une phrase connue, la TV corrige. Seule la voix est remplacée. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
class SpeakingTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun laTvCorrigeCeQueLeTelephoneEntend() { val h = Harness(rule, TV_1080, Settings(onboarded = true, autoRead = false)); val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default); val db = AppDb.memory(h.ctx).dao(); val ph = CompanionManager(h.ctx, db, h.app.settings, scope, { it }, { it }); var heard: SpeechOutcome = SpeechOutcome.Heard(Recognition("la pomme", .9f), null, 800); ph.listen = { _, _, _ -> heard }
        h.app.companion.startTv(InetAddress.getLoopbackAddress()); fun until(c: () -> Boolean) { val t = System.currentTimeMillis(); while (!c()) { h.settle(100); check(System.currentTimeMillis() - t < 15_000) { "délai dépassé" } } }
        until { h.app.companion.tv.value is LinkState.Waiting }; val w = h.app.companion.tv.value as LinkState.Waiting; assertTrue(ph.connectQr(w.qr!!)); until { h.app.companion.tvConnected }
        fun say(route: String, o: SpeechOutcome, expect: String, shot: String) { heard = o; h.go("say/$route"); rule.onAllNodesWithContentDescription("Je parle").onFirst().performClick(); until { rule.onAllNodesWithText(expect, substring = true).fetchSemanticsNodes().isNotEmpty() }; h.settle(500); h.shot("parole_$shot"); rule.runOnUiThread { h.nav.home() }; h.settle(300) }
        say("la%20pomme", heard, "Bravo", "reussi"); say("la%20pomme", SpeechOutcome.Heard(Recognition("la bomme", .8f), null, 800), "Concentre-toi", "son"); say("le%20chat", SpeechOutcome.Heard(Recognition("xz", .1f), null, 800), "pas certain", "doute"); say("le%20chat", SpeechOutcome.NoSpeech(null), "pas bien entendu", "silence"); say("le%20chat", SpeechOutcome.NoMicrophone, "analyser ta voix", "sans_micro")
        val p = runBlocking { h.app.settings.now().profileId }; val a = runBlocking { h.app.dao.attempts(p, 0) }; assertEquals("un silence ou un micro absent ne compte pas comme un essai", 3, a.count { it.kind == "speech" }); assertEquals(1, a.count { it.kind == "speech" && it.ok })
        ph.disconnect(); h.app.companion.stopTv(); scope.cancel() }
}
