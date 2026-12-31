package tn.monfrancais.intelligent

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import tn.monfrancais.intelligent.data.*
import tn.monfrancais.intelligent.ui.*

/** Ouvre chaque écran sur le système Android réel : les tests sur ordinateur ne voient pas les différences entre versions d'Android. */
@RunWith(AndroidJUnit4::class)
class EveryScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    @Test fun tousLesEcransSouvrent() { val ctx = ApplicationProvider.getApplicationContext<android.content.Context>(); val app = Container(ctx, AppDb.memory(ctx)); lateinit var nav: Nav
        runBlocking { val id = app.dao.save(Profile(name = "Essai", avatar = "1f98a")); app.settings.update { Settings(ready = true, onboarded = true, profileId = id, lang = Lang.AR, reduceMotion = true) } }
        rule.setContent { val s by app.settings.flow.collectAsState(Settings()); CompositionLocalProvider(LocalApp provides app) { AppTheme(s) { if (s.ready) Root(s, null, { nav = it }) {} } } }
        rule.waitUntil(120_000) { app.content.library.value != null }; tn.monfrancais.intelligent.ui.screens.Gate.unlock(); rule.waitUntil(60_000) { rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        val bad = ArrayList<String>(); val lib = app.content.library.value!!; val routes = ROUTES + STEPS.map { if ("/" in it) it else "session/lesson/$it/1" } + "say/Bonjour%20!" + lib.lessons.map { it.module }.distinct().map { m -> "session/lesson/${lib.lessons.first { it.module == m }.id}/1" }
        routes.distinct().forEach { r -> Log.i("ECRAN", r); rule.runOnUiThread { nav.go(r) }; Thread.sleep(400); rule.waitForIdle(); if (rule.onAllNodes(hasClickAction()).fetchSemanticsNodes().isEmpty()) bad += r; rule.runOnUiThread { nav.home() }; rule.waitForIdle() }
        Log.i("ECRAN", "FINI ${routes.distinct().size}"); assertTrue(bad.joinToString(), bad.isEmpty()) }
}
