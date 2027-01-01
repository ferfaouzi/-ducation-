package tn.monfrancais.intelligent

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import tn.monfrancais.intelligent.data.*

/** Captures à regarder. Lancer avec -Pshots=... : « nom|écran|langue|chemin;… ». */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [35], application = android.app.Application::class)
class ShotsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun shots() { val spec = System.getProperty("shotSpec"); assumeTrue(!spec.isNullOrBlank()); val (q, lang, theme, routes) = spec!!.split("|")
        val h = Harness(rule, mapOf("phone" to PHONE, "small" to PHONE_SMALL, "land" to PHONE_LAND, "tablet" to TABLET, "tv" to TV_1080, "tv720" to TV_720)[q]!!, Settings(onboarded = !routes.startsWith("start"), lang = Lang.valueOf(lang), theme = theme, help = if (lang == "AR") Help.TN else Help.AR)) { c, id -> val t = today(); (0..5).forEach { d -> c.dao.save(StudyDay(id, t - d, 300L + d * 97, 1)) }; c.content.lib().lessons.take(9).forEach { c.dao.save(LessonProgress(id, it.id, 0, true, 2, 1)) }; c.dao.add(RewardRow(id, "FIRST", 1)); listOf("sound:u", "word:chat", "letter:b").forEach { c.dao.save(Skill(id, it, 0, 4, 2, 0, t - 3, t - 1)) } }
        if (routes.contains("parent") || routes.contains("admin") || routes.contains("report")) tn.monfrancais.intelligent.ui.screens.Gate.unlock()
        routes.split(";").forEach { r1 -> val r0 = r1.trimEnd('!'); val open = r1.length - r0.length // « ! » ouvre « أفهم », « !! » ouvre aussi la fiche du premier mot
            // « classroom/classe_ou@12+3 » : reprend à l'étape 12 puis avance de 3 phrases.
            val r = r0.substringBefore('@'); val at = r0.substringAfter('@', ""); if (at.isNotEmpty()) kotlinx.coroutines.runBlocking { h.app.dao.save(LessonProgress(h.app.settings.now().profileId, r.substringAfter('/'), at.substringBefore('+').toInt(), false, 0, 1)) }; if (r != "home" && r != "start") h.go(r)
            repeat(at.substringAfter('+', "0").toIntOrNull() ?: 0) { rule.onAllNodes(hasContentDescription(if (lang == "AR") "أواصل" else "Continuer") and hasClickAction()).onLast().performClick(); h.settle(300) }; if (open > 0) { rule.runOnUiThread { }; rule.onAllNodes(hasContentDescription(if (lang == "AR") "أفهم كل كلمة" else "Tout comprendre") or hasText(if (lang == "AR") "أفهم" else "Je comprends") and hasClickAction()).onFirst().performClick(); h.settle(1200); if (open > 1) { rule.onAllNodes(hasContentDescription("،", substring = true).not() and hasContentDescription(", ", substring = true) and hasClickAction()).onFirst().performClick(); h.settle(1500) } }; h.shot(dialog = open > 0, name = "${q}_${lang}_${theme}_" + r0.replace(Regex("[^A-Za-z0-9]+"), "_").take(40) + "_$open"); if (open > 0) { rule.runOnUiThread { org.robolectric.shadows.ShadowDialog.getLatestDialog().dismiss() } }; if (r != "home") rule.runOnUiThread { h.nav.home() }; h.settle(300) } }
}
