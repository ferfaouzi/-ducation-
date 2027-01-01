package tn.monfrancais.intelligent.ui

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import tn.monfrancais.intelligent.Container
import tn.monfrancais.intelligent.R
import tn.monfrancais.intelligent.data.*

/** [tints] : fonds des grandes cartes. L'encre reste lisible (≥ 4,5:1) sur chacun, ce qu'un test vérifie. */
data class Palette(val id: String, val fr: String, val ar: String, val bg: Color, val surface: Color, val ink: Color, val soft: Color, val primary: Color, val onPrimary: Color, val accent: Color, val focus: Color, val tints: List<Color>, val dark: Boolean = false, val pattern: Boolean = true) {
    val good get() = if (dark) Color(0xFF7EDBA5) else Color(0xFF1B7347); val review get() = if (dark) Color(0xFFFFC078) else Color(0xFF9A4B00); val model get() = if (dark) Color(0xFF9CCBFF) else Color(0xFF1B5A96)
}
private fun c(v: Long) = Color(0xFF000000 or v)
private fun l(id: String, fr: String, ar: String, bg: Long, ink: Long, soft: Long, p: Long, a: Long, vararg t: Long, pattern: Boolean = true) = Palette(id, fr, ar, c(bg), Color.White, c(ink), c(soft), c(p), Color.White, c(a), c(0xD9480F), t.map(::c), pattern = pattern)
private fun d(id: String, fr: String, ar: String, bg: Long, sf: Long, ink: Long, soft: Long, p: Long, a: Long, vararg t: Long, on: Long = 0x0B1B2B, focus: Long = 0xFFD23F, pattern: Boolean = true) = Palette(id, fr, ar, c(bg), c(sf), c(ink), c(soft), c(p), c(on), c(a), c(focus), t.map(::c), true, pattern)
val Palettes = listOf(
    l("ecole", "École", "المدرسة", 0xEAF2FA, 0x10294A, 0x43597A, 0x1B5A96, 0xF2B632, 0xD3E5F7, 0xFFE9B8, 0xD5EFDF, 0xFBDCD3, 0xE4DDF6),
    d("tableau", "Tableau vert", "السبورة", 0x17382C, 0x204A3B, 0xF4F8F2, 0xBFD6C9, 0xF3E9C6, 0xF2B632, 0x2A5B49, 0x31544F, 0x3B5A3C, 0x55503A, 0x2C4F5C),
    l("animaux", "Monde des animaux", "عالم الحيوانات", 0xF1F5E6, 0x23331A, 0x51633F, 0x4A7023, 0xE58E26, 0xDCEBC2, 0xFFE3BC, 0xF8D9C4, 0xD2EBE3, 0xF1E6A9),
    d("espace", "Espace", "الفضاء", 0x0E1330, 0x1B2350, 0xF1F3FF, 0xB7BFE8, 0xA9B8FF, 0xFFD23F, 0x28326B, 0x3A2C66, 0x1F4263, 0x4A2F55, 0x25486B),
    l("nature", "Nature", "الطبيعة", 0xE8F5EC, 0x12351F, 0x44654F, 0x1E7A46, 0xF2B632, 0xC9EBD4, 0xE7F0B6, 0xCDE9EF, 0xFBE3C0, 0xE2EAD2),
    l("ocean", "Océan", "المحيط", 0xE3F4F7, 0x07303B, 0x3C5F69, 0x0B6E86, 0xFF8A5B, 0xBFE7EF, 0xCFE0F8, 0xD0F0E2, 0xFFE0D2, 0xF6EDC4),
    l("biblio", "Bibliothèque", "المكتبة", 0xF3ECE4, 0x3A2418, 0x6B5142, 0x7A3E22, 0xD9A441, 0xE9D5C1, 0xE3DDC3, 0xD9E0D3, 0xF0D3C9, 0xDAD7E3),
    d("nuit", "Mode nuit", "الوضع الليلي", 0x111418, 0x1D2228, 0xECEFF3, 0xAEB6C0, 0x9CCBFF, 0xF2B632, 0x26313D, 0x363020, 0x223529, 0x3B2926, 0x302B3D),
    d("contraste", "Contraste élevé", "تباين عال", 0x000000, 0x000000, 0xFFFFFF, 0xFFFFFF, 0xFFE900, 0xFFE900, 0x101010, 0x101010, 0x101010, 0x101010, 0x101010, on = 0x000000, focus = 0x00E5FF, pattern = false),
    l("mini", "Minimaliste", "بسيط", 0xFAFAFA, 0x1C1C1E, 0x55555B, 0x2B2B30, 0x1B5A96, 0xF0F0F2, 0xF0F0F2, 0xF0F0F2, 0xF0F0F2, 0xF0F0F2, pattern = false),
)

val Andika = FontFamily(Font(R.font.andika), Font(R.font.andika_bold, FontWeight.Bold))
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class) val Baloo = FontFamily(Font(R.font.baloo, FontWeight.Bold, variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(androidx.compose.ui.text.font.FontVariation.weight(650))))
val Cursive = FontFamily(Font(R.font.cursive))
val LocalApp = staticCompositionLocalOf<Container> { error("Container") }; val LocalSettings = compositionLocalOf { Settings() }; val LocalPalette = compositionLocalOf { Palettes[0] }; val LocalTv = staticCompositionLocalOf { false }; val LocalWide = compositionLocalOf { false }

fun isTv(c: Context) = c.getSystemService(UiModeManager::class.java).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION || c.packageManager.hasSystemFeature("android.software.leanback")

/** Texte d'interface dans la langue choisie : les deux versions sont écrites côte à côte pour rester en phase. */
@Composable @ReadOnlyComposable fun tr(fr: String, ar: String) = if (LocalSettings.current.lang == Lang.AR) ar else fr
/** Aide pour l'enfant : arabe ou tunisien selon le choix du parent, null si désactivée. */
@Composable @ReadOnlyComposable fun aid(ar: String?, tn: String? = null): String? = if (LocalSettings.current.mode == Translation.IMMERSION && !LocalReveal.current) null else when (LocalSettings.current.help) { Help.NONE -> null; Help.TN -> tn ?: ar; Help.AR -> ar }

/** Garde l'élément sélectionné visible avec un peu de marge, sans déplacer la page quand il l'est déjà (la TV recentre sinon à chaque pas). */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class) private val Reveal = object : androidx.compose.foundation.gestures.BringIntoViewSpec { override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float { val m = minOf(containerSize * .12f, ((containerSize - size) / 2).coerceAtLeast(0f)); return when { offset < m -> offset - m; offset + size > containerSize - m -> offset + size - containerSize + m; else -> 0f } } }

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class) @Composable fun AppTheme(settings: Settings, content: @Composable () -> Unit) {
    val p = Palettes.find { it.id == settings.theme } ?: Palettes[0]; val ctx = LocalContext.current; val tv = remember(ctx) { isTv(ctx) }; val den = LocalDensity.current; val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val base = if (p.dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(primary = p.primary, onPrimary = p.onPrimary, background = p.bg, onBackground = p.ink, surface = p.surface, onSurface = p.ink, onSurfaceVariant = p.soft, outline = p.soft, surfaceContainerHigh = p.surface, secondaryContainer = p.tints[0], onSecondaryContainer = p.ink)
    val t = TextStyle(fontFamily = Andika, fontSize = 18.sp, lineHeight = 27.sp); val h = TextStyle(fontFamily = Baloo, fontWeight = FontWeight.Bold)
    val type = Typography(displayLarge = h.copy(fontSize = 60.sp, lineHeight = 72.sp, fontFamily = Andika), displayMedium = h.copy(fontSize = 42.sp, lineHeight = 54.sp, fontFamily = Andika), headlineLarge = h.copy(fontSize = 32.sp, lineHeight = 40.sp), headlineMedium = h.copy(fontSize = 26.sp, lineHeight = 34.sp), titleLarge = h.copy(fontSize = 21.sp, lineHeight = 28.sp), titleMedium = h.copy(fontSize = 18.sp, lineHeight = 24.sp), bodyLarge = t, bodyMedium = t.copy(fontSize = 16.sp, lineHeight = 24.sp), labelLarge = h.copy(fontSize = 18.sp, lineHeight = 24.sp))
    CompositionLocalProvider(androidx.compose.foundation.gestures.LocalBringIntoViewSpec provides Reveal, LocalSettings provides settings, LocalPalette provides p, LocalTv provides tv, LocalWide provides (cfg.screenWidthDp >= 720 && cfg.screenWidthDp > cfg.screenHeightDp), LocalLayoutDirection provides if (settings.lang == Lang.AR) LayoutDirection.Rtl else LayoutDirection.Ltr, LocalDensity provides Density(den.density * if (tv) .88f else 1f, den.fontScale * settings.textScale)) {
        MaterialTheme(scheme, typography = type) { CompositionLocalProvider(LocalContentColor provides p.ink, LocalTextStyle provides type.bodyLarge, content = content) } }
}
