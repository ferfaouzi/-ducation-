package tn.monfrancais.intelligent.ui.screens

import android.net.ConnectivityManager
import android.net.Network
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.map
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.companion.LinkState
import tn.monfrancais.intelligent.data.*
import tn.monfrancais.intelligent.ui.*

data class Card(val route: String, val image: String, val fr: String, val ar: String)
val HomeCards = listOf(
    Card("livre", "1f4d8", "Mon livre de lecture", "كتابي للقراءة"),     Card("hub/lettres", "1f524", "Lettres et sons", "الحروف والأصوات"), Card("hub/prononciation", "1f444", "Prononciation", "النطق الصحيح"), Card("speak", "1f399", "Je parle", "نتكلم"), Card("lessons/lecture", "1f4d6", "Lecture", "القراءة"), Card("cahier", "1f4dd", "Mon cahier", "كراسي الذكي"), Card("lessons/histoires", "1f4da", "Histoires", "قصص"), Card("lessons/reflexion", "1f4a1", "Je réfléchis", "أفكر"), Card("hub/ecriture", "270d", "Écriture", "الكتابة"),
    Card("hub/comprehension", "1f9e0", "Compréhension", "الفهم"), Card("hub/conversation", "1f4ac", "Conversation", "المحادثة"), Card("games", "1f3ae", "Jeux éducatifs", "ألعاب تعليمية"), Card("world", "1f30d", "Découvrir le monde", "نكتشف العالم"), Card("translate", "1f4d5", "Dictionnaire parlant", "القاموس الناطق"),
    Card("teacher", "1f468-200d-1f3eb", "Je demande au professeur", "أسأل الأستاذ"), Card("progress", "1f3c6", "Mon progrès", "تقدمي"), Card("review", "1f501", "Révision", "المراجعة"), Card("programme", "1f4c5", "Mon programme", "برنامجي"), Card("parent", "1f46a", "Espace parent", "فضاء الولي"), Card("settings", "2699", "Paramètres", "الإعدادات"))

/** Grille en rangées fixes : à la télécommande, chaque flèche va à la carte voisine. */
@Composable fun <T> Grid(items: List<T>, columns: Int, cell: @Composable RowScope.(Int, T) -> Unit) { items.chunked(columns).forEachIndexed { r, row -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(14.dp)) { row.forEachIndexed { i, x -> cell(r * columns + i, x) }; repeat(columns - row.size) { Spacer(Modifier.weight(1f)) } } } }
@Composable fun columns(wide: Int = 5, tablet: Int = 3, phone: Int = 2) = if (LocalWide.current) wide else if (LocalConfiguration.current.screenWidthDp >= 600) tablet else phone
/** Grande carte : les deux langues toujours visibles, celle de l'écran en premier. */
@Composable fun RowScope.BigCard(c: Card, i: Int, focus: Boolean = false, onClick: () -> Unit) { val p = LocalPalette.current; val ar = LocalSettings.current.lang == Lang.AR
    Tile(onClick, Modifier.weight(1f).fillMaxHeight().heightIn(min = 138.dp).then(if (focus) Modifier.startFocus() else Modifier), color = p.tints[i % p.tints.size], padding = PaddingValues(8.dp), label = if (ar) c.ar else c.fr) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Pic(c.image, null, Modifier.size(64.dp)); Text(if (ar) c.ar else c.fr, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center); if (ar) Fr(c.fr, style = MaterialTheme.typography.bodyMedium, color = p.soft) else Ar(c.ar) } } }

@Composable fun online(): Boolean { val ctx = LocalContext.current; val on by produceState(false) { val cm = ctx.getSystemService(ConnectivityManager::class.java); val cb = object : ConnectivityManager.NetworkCallback() { override fun onAvailable(n: Network) { value = true }; override fun onLost(n: Network) { value = cm.activeNetwork != null } }; value = cm.activeNetwork != null; val ok = runCatching { cm.registerDefaultNetworkCallback(cb) }.isSuccess; awaitDispose { if (ok) cm.unregisterNetworkCallback(cb) } }; return on }

@Composable fun HomeScreen() { val app = LocalApp.current; val nav = LocalNav.current; val s = LocalSettings.current; val p = LocalPalette.current; val lib = app.content.library.collectAsState().value ?: return
    val profile by remember(s.profileId) { app.dao.profiles().map { l -> l.find { it.id == s.profileId } } }.collectAsState(null); val prog by remember(s.profileId) { app.dao.lessons(s.profileId) }.collectAsState(null); val days by remember(s.profileId) { app.dao.days(s.profileId) }.collectAsState(emptyList()); val rewards by remember(s.profileId) { app.dao.rewards(s.profileId) }.collectAsState(emptyList())
    val done = prog?.filter { it.done }?.map { it.lessonId }?.toSet(); val started = prog?.firstOrNull { !it.done && it.step > 0 && lib.lessonById.containsKey(it.lessonId) }
    val next = remember(lib, prog, profile) { if (prog == null || profile == null) null else started?.let { lib.lessonById[it.lessonId] } ?: Recommender(lib).nextLesson(done!!, profile!!.startLevel) }
    val min = ((days.firstOrNull { it.day == today() }?.seconds ?: 0) / 60).toInt(); val link by app.companion.tv.collectAsState(); val net = online(); val t = teacher()
    Screen("MON FRANÇAIS INTELLIGENT", null, subtitle = tr("J'apprends à mon rythme — نتعلم على راحتي", "نتعلم على راحتي — J'apprends à mon rythme"), actions = {
        if (LocalWide.current) { Chip(if (net) tr("En ligne", "متصل") else tr("Hors ligne", "بلا إنترنت"), p.surface); if (link is LinkState.Connected) Chip(tr("Micro du téléphone", "ميكروفون الهاتف"), p.accent.copy(alpha = .4f)) }
        if (LocalWide.current) IconBtn(Ic.EAR, tr("Aide à voix haute", "مساعدة صوتية"), { app.speaker.play("Écoute, regarde, puis parle.") }); IconBtn(Ic.HELP, tr("Aide", "مساعدة"), { nav.go("help") }) }) {
        val hello: @Composable (Modifier) -> Unit = { m -> Row(m, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Tile({ nav.go("profiles") }, Modifier.size(72.dp), padding = PaddingValues(6.dp), label = tr("Changer d'enfant", "تغيير الطفل")) { Pic(profile?.avatar, null, Modifier.size(56.dp)) }; Column(Modifier.weight(1f)) { Text(tr("Bonjour", "مرحبا") + " " + (profile?.name ?: ""), style = MaterialTheme.typography.titleLarge); Text(tr("$min / ${s.sessionMinutes} min aujourd'hui", "اليوم: $min / ${s.sessionMinutes} دق"), style = MaterialTheme.typography.bodyMedium); Bar(min / s.sessionMinutes.toFloat(), Modifier.fillMaxWidth()) }; rewards.firstOrNull()?.let { r -> Badge.entries.find { it.name == r.reward } }?.let { b -> Tile({ nav.go("rewards") }, Modifier.size(72.dp), padding = PaddingValues(6.dp), label = tr("Dernière récompense : ${b.fr}", "آخر مكافأة: ${b.ar}")) { Pic(b.image, null, Modifier.size(50.dp)) } } } }
        val cont: @Composable (Modifier) -> Unit = { m -> Tile({ next?.let { nav.lesson(it.id) } }, m.startFocus(next?.id), color = p.primary, contentColor = p.onPrimary, align = Alignment.CenterStart, enabled = next != null, label = tr("Continuer : ", "واصل: ") + (next?.let { tr(it.titleFr, it.titleAr) } ?: "")) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { Pic(next?.image ?: "1f4d6", null, Modifier.size(60.dp)); Column(Modifier.weight(1f)) { Text(if (started != null) tr("Je continue", "أواصل") else tr("Ma prochaine leçon", "درسي القادم"), style = MaterialTheme.typography.bodyMedium); Text(next?.let { tr(it.titleFr, it.titleAr) } ?: "…", style = MaterialTheme.typography.titleLarge) }; Glyph(Ic.PLAY, 32.dp) } } }
        if (LocalWide.current) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) { cont(Modifier.weight(1.25f)); hello(Modifier.weight(1f)); IconBtn(Ic.MIC, tr("Je parle", "نتكلم"), { nav.go("speak") }, color = p.accent, tint = if (p.dark) p.bg else p.ink, size = 72.dp) } else { hello(Modifier.fillMaxWidth()); cont(Modifier.fillMaxWidth()) }
        val room: @Composable (Modifier) -> Unit = { m -> Tile({ nav.go("classe") }, m, color = p.tints[2], align = Alignment.CenterStart, label = tr("Ma classe virtuelle", "قسمي الافتراضي")) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { TeacherFigure((t ?: Teachers[0]).id, 0f, Mood.SMILE, Gesture.NONE, false, "", Modifier.size(52.dp, 80.dp)); Column(Modifier.weight(1f)) { Text(tr("Ma classe virtuelle", "قسمي الافتراضي"), style = MaterialTheme.typography.titleLarge); Text(tr("Mon professeur m'attend au tableau", "أستاذي ينتظرني أمام السبورة"), style = MaterialTheme.typography.bodyMedium, color = p.soft) }; Glyph(Ic.PLAY, 28.dp, p.primary) } } }
        val school: @Composable (Modifier) -> Unit = { m -> Tile({ nav.go("ecole") }, m, color = p.tints[1], align = Alignment.CenterStart, label = tr("Mon école", "مدرستي")) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Pic("1f392", null, Modifier.size(64.dp)); Column(Modifier.weight(1f)) { Text(tr("Mon école", "مدرستي"), style = MaterialTheme.typography.titleLarge); Text(tr("Toutes les matières, 1re à 6e année", "كل المواد من الأولى إلى السادسة"), style = MaterialTheme.typography.bodyMedium, color = p.soft) }; Glyph(Ic.PLAY, 28.dp, p.primary) } } }
        if (LocalWide.current) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(16.dp)) { school(Modifier.weight(1f).fillMaxHeight()); room(Modifier.weight(1f).fillMaxHeight()) } else { school(Modifier.fillMaxWidth()); room(Modifier.fillMaxWidth()) }
        Grid(HomeCards, columns()) { i, c -> BigCard(c, i + i / columns()) { nav.go(c.route) } }
        if (t != null) Tile({ nav.go("teacher") }, Modifier.fillMaxWidth(), align = Alignment.CenterStart) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { Pic(t.image, null, Modifier.size(56.dp)); Text(tr("${t.fr} peut t'aider", "${t.ar} في خدمتك"), style = MaterialTheme.typography.titleMedium) } }
        if (!LocalWide.current) Text(if (net) tr("En ligne. L'application marche aussi sans Internet.", "متصل. التطبيق يعمل أيضا بلا إنترنت.") else tr("Hors ligne : tout fonctionne.", "بلا إنترنت: كل شيء يعمل."), style = MaterialTheme.typography.bodyMedium, color = p.soft) }
}
/** Le moteur vocal se charge une seule fois, après l'arrivée sur l'accueil. */
