package tn.monfrancais.intelligent.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.navigation.*
import androidx.navigation.compose.*
import kotlinx.coroutines.delay
import tn.monfrancais.intelligent.data.Settings
import tn.monfrancais.intelligent.ui.screens.*

/** Navigation : des chemins simples, tous listés ici. */
class Nav(private val c: NavHostController) {
    fun go(route: String) { c.navigate(route) { launchSingleTop = true } }
    fun back() { if (!c.popBackStack()) c.navigate("home") }
    fun home() { c.navigate("home") { popUpTo(0) } }
    fun lesson(id: String) = go("session/lesson/$id/1")
    fun game(id: String, level: Int) = go("session/game/$id/$level")
    fun session(kind: String, id: String = "-") = go("session/$kind/${android.net.Uri.encode(id)}/1")
}
val LocalNav = staticCompositionLocalOf<Nav> { error("Nav") }

@Composable fun Root(s: Settings, link: String?, onNav: (Nav) -> Unit = {}, linkDone: () -> Unit) {
    val c = rememberNavController(); val nav = remember { Nav(c) }; val still = s.reduceMotion; val lib by LocalApp.current.content.library.collectAsState()
    var splash by rememberSaveableFlag(); val p = LocalPalette.current
    val journal = LocalApp.current.journal; var stopped by remember { mutableStateOf(if (journal.fresh) journal.last() else null) }
    DisposableEffect(c) { val l = androidx.navigation.NavController.OnDestinationChangedListener { _, d, _ -> journal.screen(d.route ?: "") }; c.addOnDestinationChangedListener(l); onDispose { c.removeOnDestinationChangedListener(l) } }
    LaunchedEffect(Unit) { onNav(nav); delay(if (still) 300 else 900); splash = false }
    tn.monfrancais.intelligent.ui.screens.FullScreen(); if (splash || lib == null) { Splash(); return }
    val app = LocalApp.current; val sk by remember(s.profileId) { app.dao.skills(s.profileId) }.collectAsState(emptyList()); val known = remember(sk, lib) { sk.filter { it.box >= 4 && it.skill.startsWith("word:") }.mapNotNull { lib!!.wordById[it.skill.drop(5)]?.fr }.toSet() }
    CompositionLocalProvider(LocalNav provides nav, LocalKnown provides known) { Box(Modifier.fillMaxSize().background(p.bg)) {
        NavHost(c, if (s.onboarded) "home" else "start", enterTransition = { if (still) EnterTransition.None else fadeIn() }, exitTransition = { if (still) ExitTransition.None else fadeOut() }) {
            fun page(route: String, content: @Composable (Bundle) -> Unit) = composable(route) { e -> content(Bundle { e.arguments?.getString(it) ?: "" }) }
            fun sheet(route: String, content: @Composable (Bundle) -> Unit) = page(route) { b -> CompositionLocalProvider(LocalOnPaper provides true) { content(b) } }
            page("start") { StartScreen() }; page("level") { LevelScreen() }; page("placement") { PlacementScreen() }; sheet("home") { HomeScreen() }
            sheet("session/{kind}/{id}/{level}") { SessionScreen(it["kind"], it["id"], it["level"].toIntOrNull() ?: 1) }
            sheet("hub/{id}") { HubScreen(it["id"]) }; sheet("lessons/{module}") { LessonsScreen(it["module"]) }; sheet("programme") { ProgrammeScreen() }; sheet("path") { PathScreen() }
            sheet("letters") { LettersScreen() }; sheet("sounds") { SoundsScreen() }; sheet("sound/{id}") { SoundScreen(it["id"]) }; sheet("hard") { HardSoundsScreen() }; sheet("words") { ThemesScreen() }; sheet("words/{theme}") { WordsScreen(it["theme"]) }; sheet("word/{id}") { WordScreen(it["id"]) }
            sheet("speak") { SpeakScreen() }; sheet("speak/{theme}") { PhrasesScreen(it["theme"]) }; sheet("say/{text}") { SayScreen(it["text"]) }; sheet("compare/{text}") { RecordCompareScreen(it["text"]) }; sheet("teacher") { TeacherScreen() }
            sheet("ecole") { SchoolScreen() }; sheet("ecole/{grade}/{subject}") { SubjectScreen(it["grade"].toIntOrNull() ?: 1, it["subject"]) }; sheet("chapitre/{id}") { ChapterScreen(it["id"]) }; sheet("controle/{grade}/{subject}") { SchoolTestScreen(it["grade"].toIntOrNull() ?: 1, it["subject"]) }
            sheet("livre") { BookScreen() }; sheet("livre/{id}") { BookPageScreen(it["id"]) }; sheet("classe") { ClassHomeScreen() }; sheet("classroom/{id}") { ClassroomScreen(it["id"]) }; sheet("notebook") { NotebookScreen() }; sheet("classparent") { ParentGate { ClassParentScreen() } }
            sheet("cahier") { CahierScreen() }; sheet("cahier/lettres") { TraceListScreen() }; sheet("cahier/copie") { PaperListScreen("copie") }; sheet("cahier/dictee") { PaperListScreen("dictee") }; sheet("cahier/production") { ProductionScreen() }; sheet("tracer/{id}") { TraceScreen(it["id"]) }; sheet("feuille/{kind}/{text}") { PaperScreen(it["kind"], it["text"]) }
            sheet("games") { GamesScreen() }; sheet("world") { WorldScreen() }; sheet("map/{zone}") { MapScreen(it["zone"]) }; sheet("country/{id}") { CountryScreen(it["id"]) }; sheet("flags") { FlagsScreen() }
            sheet("translate") { TranslateScreen() }; sheet("progress") { ProgressScreen() }; sheet("rewards") { RewardsScreen() }; sheet("review") { ReviewScreen() }
            page("settings") { SettingsScreen() }; page("mic") { DiagnosticScreen() }; page("companion") { CompanionScreen() }; page("help") { HelpScreen() }; page("about") { AboutScreen() }
            page("parent") { ParentGate { ParentScreen() } }; page("profiles") { ParentGate { ProfilesScreen() } }; page("report") { ParentGate { ReportScreen() } }; page("recordings") { ParentGate { RecordingsScreen() } }; page("backup") { ParentGate { BackupScreen() } }; page("privacy") { ParentGate { PrivacyScreen() } }
            page("admin") { ParentGate { AdminScreen() } }; page("admin/packs") { ParentGate { PacksScreen() } }; page("admin/lessons") { ParentGate { LessonAdminScreen() } }; page("admin/add/{kind}") { ParentGate { AddContentScreen(it["kind"]) } }; page("admin/import") { ParentGate { ImportScreen() } }
        } }
        stopped?.let { t -> Ask(tr("L'application s'est arrêtée la dernière fois", "توقف التطبيق في المرة السابقة"), tr("Ce n'est pas la faute de l'enfant. Un adulte peut photographier ce message pour le signaler :\n", "ليس خطأ الطفل. يمكن لشخص كبير أن يصور هذه الرسالة للإبلاغ عنها:\n") + t.lines().take(9).joinToString("\n"), tr("Continuer", "متابعة"), tr("Fermer", "إغلاق"), { journal.seen(); stopped = null }) { journal.seen(); stopped = null } }
        val shoot by LocalApp.current.companion.shoot.collectAsState(); LaunchedEffect(shoot?.id) { if (shoot != null && s.onboarded) nav.go("companion") }
        LaunchedEffect(link) { if (link != null && s.onboarded) nav.go("companion") }
        if (link != null && s.onboarded) PairLink(link, linkDone)
    }
}
class Bundle(private val f: (String) -> String) { operator fun get(k: String) = f(k) }
@Composable private fun rememberSaveableFlag() = androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(true) }

@Composable fun Splash() { val p = LocalPalette.current; Column(Modifier.fillMaxSize().background(p.bg), Arrangement.Center, Alignment.CenterHorizontally) { Box(contentAlignment = Alignment.Center) { androidx.compose.foundation.Canvas(Modifier.size(190.dp)) { zellige(center, size.minDimension / 2, p.accent) }; Pic("1f468-200d-1f3eb", null, Modifier.size(110.dp)) }; Spacer(Modifier.height(18.dp)); Text("MON FRANÇAIS INTELLIGENT", style = MaterialTheme.typography.headlineLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center); Ar("نتعلم على راحتي", style = MaterialTheme.typography.headlineMedium) } }
