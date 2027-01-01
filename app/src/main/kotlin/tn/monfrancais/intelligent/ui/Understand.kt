package tn.monfrancais.intelligent.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import kotlinx.coroutines.*
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.data.*

/** Textes français affichés par l'écran en cours : « أفهم » les explique tous, sans que chaque écran ait à s'en occuper. */
class ShownTexts { val all = androidx.compose.runtime.snapshots.SnapshotStateMap<Any, String>(); private var n = 0; private val rank = HashMap<Any, Int>()
    /** Texte ouvert (null : fermé) et mot touché dans ce texte. */
    var open by mutableStateOf(false); var touched by mutableStateOf<Pair<String, Sense>?>(null)
    fun put(k: Any, t: String) { rank.getOrPut(k) { n++ }; all[k] = t }
    fun drop(k: Any) { all.remove(k); rank.remove(k) }
    fun ordered() = all.entries.sortedBy { rank[it.key] ?: 0 }.map { it.value.trim() }.distinct() }
val LocalTexts = compositionLocalOf<ShownTexts?> { null }
/** Vrai à l'intérieur d'un bouton : le texte n'y est pas touchable pour lui-même. */
val LocalInTile = compositionLocalOf { false }
/** Vrai après une erreur ou à la demande : l'aide en arabe revient, même en mode immersion. */
val LocalReveal = compositionLocalOf { false }
/** Mots déjà bien sus : en traduction complète, leur sens s'efface peu à peu. */
val LocalKnown = compositionLocalOf<Set<String>> { emptySet() }

/** Signale un texte français à « أفهم ». À appeler quand le texte n'est pas affiché par [Fr]. */
@Composable fun Known(text: String) { val t = LocalTexts.current ?: return; val k = remember { Any() }; DisposableEffect(t, text) { if ('·' !in text && '[' !in text && text.any { it.isLetter() && it < '\u0600' }) t.put(k, text); onDispose { t.drop(k) } } }

private fun worth(lib: Library, text: String) = lib.glossary.read(text).any { it.sense != null }
/** Traduction naturelle : celle du texte entier, sinon celle de ses phrases, sinon celle d'un groupe connu. */
private fun natural(lib: Library, text: String): String? = lib.translations[text] ?: lib.glossary.sense(text)?.ar

/** Explication mot à mot sous le texte, pour le mode « traduction complète ». */
@Composable fun Interlinear(text: String, modifier: Modifier, style: TextStyle, color: Color) { val app = LocalApp.current; val lib = app.content.library.collectAsState().value ?: return; val p = LocalPalette.current; val known = LocalKnown.current; val shown = LocalTexts.current; val tv = LocalTv.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp)) { remember(text, lib) { groups(lib, text) }.forEach { (w, s) -> val sure = s != null && (s.base ?: s.fr) in known
        Column((if (tv || s == null) Modifier else Modifier.clickable { shown?.touched = text to s; shown?.open = true }), horizontalAlignment = Alignment.CenterHorizontally) { Text(w, color = color, style = style); if (s != null) Ar(if (sure) "·" else aid(s.ar.substringBefore(" /").substringBefore("،"), s.tn), style = MaterialTheme.typography.bodyMedium, color = p.soft) } } } } }
/** Mots d'un texte avec la ponctuation collée au mot voisin. */
private fun groups(lib: Library, text: String): List<Pair<String, Sense?>> { val out = ArrayList<Pair<String, Sense?>>(); var lead = ""; lib.glossary.read(text).forEach { x -> if (x.isWord) { out += (lead + x.text) to x.sense; lead = "" } else { val t = x.text.trim(); if (t.isNotEmpty()) { if (t.all { it in "«([“" } || out.isEmpty()) lead += t else { val l = out.removeAt(out.lastIndex); val open = t.takeLastWhile { it in "«([“" }; out += (l.first + (if (t[0] in "?!:;»") " " else "") + t.dropLast(open.length)) to l.second; lead += open } } } }; return out }

/** Bouton « أفهم », présent en haut de chaque écran qui contient du français. */
@Composable fun UnderstandButton(t: ShownTexts) { if (t.all.isEmpty()) return; val p = LocalPalette.current; val open = { t.touched = null; t.open = true }
    if (LocalWide.current) Btn(tr("Je comprends", "أفهم"), open, icon = Ic.BOOK) else IconBtn(Ic.BOOK, tr("Tout comprendre", "أفهم كل كلمة"), open, color = p.tints[1]) }

/** « Tout comprendre » : textes de l'écran, traduction naturelle, puis chaque mot. */
@Composable fun UnderstandDialog(t: ShownTexts) { if (!t.open) return; val app = LocalApp.current; val lib = app.content.library.collectAsState().value ?: return; val list = remember { t.ordered().filter { worth(lib, it) }.take(24) }; var word by remember { mutableStateOf(t.touched) }; val first = remember { t.touched != null }
    val close = { app.speaker.stop(); t.open = false; t.touched = null }
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { CompositionLocalProvider(LocalTexts provides null, LocalHelpButton provides false, LocalReveal provides true) {
        val w = word; if (w == null) TextList(list, lib, close) { text, s -> word = text to s } else WordCardScreen(w.second, w.first, lib, { if (first && w == t.touched) close() else word = if (first) null.also { close() } else null }) { word = w.first to it } } } }

@Composable private fun TextList(list: List<String>, lib: Library, close: () -> Unit, pick: (String, Sense) -> Unit) { val app = LocalApp.current; val p = LocalPalette.current; val s = LocalSettings.current; val scope = rememberCoroutineScope()
    Screen(tr("Tout comprendre", "أفهم كل كلمة"), close, actions = { Btn(if (s.lang == Lang.AR) "Écran en français" else "الشاشة بالعربية", { scope.launch { app.settings.update { it.copy(lang = if (it.lang == Lang.AR) Lang.FR else Lang.AR) } } }) }) {
        if (list.isEmpty()) Text(tr("Il n'y a pas de phrase à expliquer sur cet écran.", "لا توجد جملة تحتاج شرحا في هذه الشاشة.")) else Text(tr("Choisis un mot pour voir sa fiche.", "اختر كلمة لترى شرحها."), color = p.soft)
        list.forEachIndexed { i, text -> Panel(Modifier.fillMaxWidth(), p.tints[i % 2]) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { IconBtn(Ic.SOUND, tr("Écouter", "اسمع"), { app.speaker.play(text, s.speed) }, if (i == 0) Modifier.startFocus() else Modifier, size = 46.dp); IconBtn(Ic.SLOW, tr("Lentement", "ببطء"), { app.speaker.play(text, .65f * s.speed) }, size = 46.dp); Column(Modifier.weight(1f)) { Fr(text, Modifier.fillMaxWidth(), MaterialTheme.typography.titleLarge, align = TextAlign.Start); Ar(natural(lib, text), Modifier.fillMaxWidth(), color = p.ink) } }
            WordTiles(text, lib) { pick(text, it) } } } } }

/** Les mots d'un texte, chacun avec son sens, à choisir avec la télécommande ou le doigt. */
@Composable fun WordTiles(text: String, lib: Library, pick: (Sense) -> Unit) { val p = LocalPalette.current; val help = LocalSettings.current.help
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { remember(text, lib) { lib.glossary.read(text).filter { it.sense != null } }.forEach { x -> val s = x.sense!!; val ar = if (help == Help.TN) s.tn ?: s.ar else s.ar
        Tile({ pick(s) }, border = p.soft.copy(alpha = .4f), padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), label = "${x.text}, $ar") { Column(horizontalAlignment = Alignment.CenterHorizontally) { Fr(x.text, style = MaterialTheme.typography.titleMedium.copy(fontFamily = Andika)); Ar(ar, style = MaterialTheme.typography.bodyMedium) } } } } } }

/** Fiche complète d'un mot. [from] : la phrase d'où il vient. */
@Composable fun WordCardScreen(s: Sense, from: String?, lib: Library, back: () -> Unit, other: (Sense) -> Unit) = Screen(s.fr, back) { WordCardBody(s, from, lib, true, other) }

@Composable fun WordCardBody(s: Sense, from: String?, lib: Library, focus: Boolean, other: (Sense) -> Unit) { val app = LocalApp.current; val set = LocalSettings.current; val p = LocalPalette.current; val scope = rememberCoroutineScope(); val key = s.fr; val hist by remember(set.profileId) { app.dao.lookups(set.profileId) }.collectAsState(emptyList()); val fav = hist.any { it.query == key && it.favorite }
    val ex by produceState(emptyList<Line>(), s) { value = withContext(Dispatchers.Default) { lib.examples(s, from) } }; val rel = lib.glossary.relation(s); val verb = lib.glossary.verb(s); val base = s.base?.takeIf { it != s.fr }?.let { lib.glossary.sense(it) }
    LaunchedEffect(s) { app.speaker.play(s.word?.takeIf { it.fr == s.fr }?.display ?: s.fr, set.speed); app.progress.looked(set.profileId, s) }
    TwoPane({ s.word?.image?.let { Pic(it, s.fr, Modifier.size(if (LocalWide.current) 170.dp else 130.dp)) }; Fr(s.word?.takeIf { it.fr == s.fr }?.display ?: s.fr, style = MaterialTheme.typography.displayMedium); Ar(s.ar, style = MaterialTheme.typography.headlineMedium, color = p.ink); s.tn?.takeIf { it != s.ar }?.let { Ar("بالتونسي: $it") }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) { Btn(tr("Écouter", "اسمع"), { app.speaker.play(s.fr, set.speed) }, if (focus) Modifier.startFocus(s) else Modifier, Ic.SOUND, primary = true); Btn(tr("Lentement", "ببطء"), { app.speaker.play(s.fr, .6f * set.speed) }, icon = Ic.SLOW); Btn("بالعربية", { app.speaker.play(s.ar, lang = "ar") }, icon = Ic.SOUND); IconBtn(Ic.STAR, if (fav) tr("Retirer des favoris", "حذف من المفضلة") else tr("Ajouter aux favoris", "أضف إلى المفضلة"), { scope.launch { app.progress.favorite(set.profileId, key, !fav) } }, color = if (fav) p.accent else p.surface, size = 50.dp) }
        val missing by app.speaker.unavailable.collectAsState(); if (missing) Text(tr("La voix arabe demande une voix installée dans l'appareil.", "الصوت العربي يحتاج إلى صوت مثبت في الجهاز."), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }) {
        Panel(Modifier.fillMaxWidth(), p.tints[1]) { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Chip(s.cls.fr + "  ·  " + s.cls.ar, p.surface); (s.gender)?.let { Chip(if (it == "f") "féminin · مؤنث" else "masculin · مذكر", p.surface) } }; Ar(s.cls.roleAr, Modifier.fillMaxWidth(), color = p.ink, align = TextAlign.Start); Fr(s.cls.roleFr, style = MaterialTheme.typography.bodyMedium, color = p.soft, align = TextAlign.Start); s.note?.let { Ar(it, Modifier.fillMaxWidth(), align = TextAlign.Start) } }
        @Composable fun link(label: String, fr: String?) { if (fr == null) return; val o = lib.glossary.sense(fr); Tile({ if (o != null) other(o) else app.speaker.play(fr) }, border = p.soft.copy(alpha = .4f), padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp), label = "$label $fr") { Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { Text(label, style = MaterialTheme.typography.bodyMedium, color = p.soft); Fr(fr, style = MaterialTheme.typography.titleMedium.copy(fontFamily = Andika)); Ar(o?.ar, style = MaterialTheme.typography.bodyMedium) } } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { link(tr("vient de", "أصلها"), base?.fr?.takeIf { s.cls !in setOf(WordClass.ARTICLE, WordClass.PRONOUN, WordClass.OWNER, WordClass.SHOWING, WordClass.PREPOSITION) }); link(tr("pluriel", "الجمع"), s.word?.plural?.takeIf { it != s.fr }); link(tr("féminin", "المؤنث"), rel?.feminine?.takeIf { it != s.fr }); link(tr("contraire", "العكس"), rel?.opposite ?: s.word?.opposite); link(tr("presque pareil", "مرادف"), rel?.synonym); rel?.family?.forEach { link(tr("même famille", "من نفس العائلة"), it) } }
        ex.forEach { e -> Tile({ app.speaker.play(e.fr, set.speed) }, Modifier.fillMaxWidth(), align = Alignment.CenterStart, label = e.fr) { Column { Fr(e.fr, style = MaterialTheme.typography.titleMedium.copy(fontFamily = Andika), align = TextAlign.Start); Ar(e.ar) } } }
        // Question de compréhension : la phrase de l'exemple avec un trou ; la réponse modèle est la phrase entière, lue à voix haute.
        ex.firstNotNullOfOrNull { e -> lib.cloze(s, e) }?.let { (q, e) -> var show by remember(s) { mutableStateOf(false) }; Panel(Modifier.fillMaxWidth(), p.tints[2 % p.tints.size]) { Text(tr("Question : complète la phrase.", "سؤال: أكمل الجملة."), style = MaterialTheme.typography.titleMedium); Text(q, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleLarge.copy(fontFamily = Andika, textDirection = androidx.compose.ui.text.style.TextDirection.Ltr), textAlign = TextAlign.Center); Ar(e.ar)
            if (!show) Btn(tr("Voir la réponse modèle", "أظهر الجواب النموذجي"), { show = true; app.speaker.play(e.fr, set.speed) }, icon = Ic.CHECK) else Fr(e.fr, style = MaterialTheme.typography.titleLarge.copy(fontFamily = Andika), color = p.good) } }
        verb?.let { v -> Panel(Modifier.fillMaxWidth()) { Text("${v.verb} · " + tr("au présent", "في الحاضر"), style = MaterialTheme.typography.titleMedium); CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { v.forms.forEach { f -> Tile({ app.speaker.play(f) }, color = p.tints[0], padding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Fr(f) } } } } } } } }

/** Les trois places de la traduction, au choix du parent. */
@Composable fun ModePicker(m: Translation, set: (Translation) -> Unit) { Picker(listOf(Translation.FULL to tr("1. Complète", "1. كاملة"), Translation.ASSISTED to tr("2. Assistée", "2. بمساعدة"), Translation.IMMERSION to tr("3. Immersion", "3. انغماس")), m, set)
    Text(when (m) { Translation.FULL -> tr("Le sens est écrit sous chaque mot. Il s'efface quand un mot est bien su.", "المعنى مكتوب تحت كل كلمة، ويختفي عندما يتقنها الطفل."); Translation.ASSISTED -> tr("La phrase est traduite en entier. Les mots s'expliquent à la demande.", "الجملة مترجمة كاملة، والكلمات تشرح عند الطلب."); Translation.IMMERSION -> tr("Le français seul. L'arabe revient après une erreur ou avec le bouton « Je comprends ».", "الفرنسية وحدها. تعود العربية بعد الخطأ أو بزر « أفهم ».") }, style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.soft)
    Text(tr("Le bouton « Je comprends » reste toujours là.", "زر « أفهم » موجود دائما."), style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.soft) }
/** Passage doux d'un mode au suivant, proposé au parent seulement : au moins 30 exercices en deux semaines, 80 % réussis, peu de mots cherchés. Jamais automatique. */
@Composable fun ModeAdvice() { val app = LocalApp.current; val s = LocalSettings.current; val p = LocalPalette.current; val scope = rememberCoroutineScope(); if (s.mode == Translation.IMMERSION) return
    val ready by produceState(false, s.profileId, s.mode) { val since = System.currentTimeMillis() - 14 * 86_400_000L; val a = app.dao.attempts(s.profileId, since).filter { it.kind == "exercise" }; value = a.size >= 30 && a.count { it.ok } >= a.size * .8 && app.dao.lookupsSince(s.profileId, since) < a.size / 3 }
    if (ready) Panel(Modifier.fillMaxWidth(), p.tints[1]) { Text(tr("Votre enfant réussit bien et cherche peu de mots. Vous pouvez essayer le mode suivant ; le retour est possible à tout moment.", "طفلكم ينجح ويبحث عن كلمات قليلة. يمكنكم تجربة الوضع التالي، والرجوع ممكن في أي وقت.")); Btn(tr("Essayer", "جرّب"), { scope.launch { app.settings.update { it.copy(mode = if (it.mode == Translation.FULL) Translation.ASSISTED else Translation.IMMERSION) } } }, icon = Ic.NEXT) } }
