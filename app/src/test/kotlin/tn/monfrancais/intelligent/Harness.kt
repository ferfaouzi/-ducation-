package tn.monfrancais.intelligent

import android.app.UiModeManager
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.rules.ActivityScenarioRule
import kotlinx.coroutines.runBlocking
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowMediaPlayer
import tn.monfrancais.intelligent.data.*
import tn.monfrancais.intelligent.data.Settings
import tn.monfrancais.intelligent.ui.*
import java.io.File

const val PHONE = "w411dp-h891dp-port-420dpi"; const val PHONE_LAND = "w800dp-h360dp-land-xhdpi"; const val PHONE_SMALL = "w360dp-h640dp-port-xhdpi"; const val TABLET = "w1280dp-h800dp-land-hdpi"
const val TV_1080 = "w960dp-h540dp-land-television-xhdpi"; const val TV_720 = "w960dp-h540dp-land-television-tvdpi"; const val TV_4K = "w960dp-h540dp-land-television-xxxhdpi"
typealias Rule = AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

/** Démarre la vraie application (vraie navigation, vraie base en mémoire) sur un écran simulé. */
class Harness(private val rule: Rule, qualifiers: String, settings: Settings = Settings(), seed: suspend (Container, Long) -> Unit = { _, _ -> }) {
    val ctx get() = ApplicationProvider.getApplicationContext<android.app.Application>(); val app: Container; lateinit var nav: Nav
    init {
        RuntimeEnvironment.setQualifiers(qualifiers); val tv = "television" in qualifiers; androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(!tv); shadowOf(ctx.packageManager).setSystemFeature("android.software.leanback", tv); shadowOf(ctx.getSystemService(UiModeManager::class.java)).currentModeType = if (tv) Configuration.UI_MODE_TYPE_TELEVISION else Configuration.UI_MODE_TYPE_NORMAL
        ShadowMediaPlayer.setMediaInfoProvider { ShadowMediaPlayer.MediaInfo(600, 0) }
        app = Container(ctx, AppDb.memory(ctx)); runBlocking { val id = if (settings.onboarded) app.dao.save(Profile(name = "Yasmine", avatar = "1f98a")) else 0L; app.settings.update { settings.copy(profileId = id) }; if (id != 0L) seed(app, id) }
        rule.activityRule.scenario.recreate()
        rule.setContent { val s by app.settings.flow.collectAsState(Settings()); CompositionLocalProvider(LocalApp provides app) { AppTheme(s) { if (s.ready) Root(s, null, { nav = it }) {} } } }
        rule.waitUntil(20_000) { ::nav.isInitialized && app.content.library.value != null }; rule.mainClock.advanceTimeBy(1500); settle()
    }
    fun settle(ms: Long = 600) { repeat(4) { rule.waitForIdle(); rule.mainClock.advanceTimeBy(ms / 4); Thread.sleep(25) }; rule.waitForIdle() }
    fun go(route: String) { rule.runOnUiThread { nav.go(route) }; settle(900) }
    fun shot(name: String, dialog: Boolean = false) { val dir = File(System.getProperty("shots") ?: "build/shots").apply { mkdirs() }; rule.runOnUiThread { val v = if (dialog) org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView else rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) } } }
}
