package tn.monfrancais.intelligent.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.Container
import tn.monfrancais.intelligent.data.ECOLE
import tn.monfrancais.intelligent.ui.*
import kotlin.random.Random

/** « Mon école » : toutes les matières, de la 1re à la 6e année. Textes dans assets/ecole, moteur dans domain/School.kt. */
@Composable private fun WithSchool(content: @Composable (School) -> Unit) { val app = LocalApp.current; val nav = LocalNav.current; val x by produceState(app.content.schoolReady) { value = app.content.school() }; x?.let { content(it) } ?: Screen(tr("Mon école", "مدرستي"), { nav.back() }) { Text(tr("J'ouvre les cahiers…", "نفتح الكراسات…")) } }
/** Une matière arabe s'écrit de droite à gauche, marge rouge à droite ; le français et l'anglais de gauche à droite, marge à gauche. */
@Composable private fun Direction(s: Subject, content: @Composable () -> Unit) = CompositionLocalProvider(LocalLayoutDirection provides if (s.lang == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr) { content() }
@Composable private fun yearName(g: Int) = tr(yearFr(g), "السنة ${YEARS_AR[g - 1]}")

@Composable private fun Body(text: String, lang: String, style: TextStyle = MaterialTheme.typography.titleLarge, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) { val ink = LocalContentColor.current; when (lang) {
    "ar" -> Ar(School.show(text), modifier, style, ink, align)
    "fr" -> Fr(text, modifier, style.copy(fontFamily = Andika), ink, align)
    else -> Text(text, modifier, ink, style = style.copy(fontFamily = Andika, textDirection = TextDirection.Ltr), textAlign = align) } }
private fun tag(lang: String) = when (lang) { "ar" -> "ar"; "fr" -> "fr-FR"; else -> "en-GB" }
/** Le texte dans sa langue, puis l'explication en arabe. */
private fun Container.read(lang: String, speed: Float, text: String?, vararg arabic: String?) = speaker.playAll(listOfNotNull(text?.let { School.spoken(it, lang) to tag(lang) }) + arabic.filterNotNull().map { School.spoken(it, "ar") to "ar" }, speed)
@Composable private fun VoiceNote() { val off by LocalApp.current.speaker.unavailable.collectAsState(); if (off) Text(tr("Cet appareil n'a pas de voix pour lire ce texte. Un adulte peut ajouter la voix arabe dans les réglages Android, « Synthèse vocale ».", "لا يوجد في هذا الجهاز صوت لقراءة هذا النص. يمكن لشخص كبير إضافة الصوت العربي من إعدادات أندرويد."), style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.soft) }

@Composable fun SchoolScreen() = WithSchool { x -> val app = LocalApp.current; val nav = LocalNav.current; val s = LocalSettings.current; val p = LocalPalette.current; val scope = rememberCoroutineScope(); val pm = progressMap(); val g = s.grade
    Screen(tr("Mon école", "مدرستي"), { nav.back() }, subtitle = tr("Toutes les matières, de la 1re à la 6e année", "كل المواد، من السنة الأولى إلى السادسة")) {
        Picker((1..6).map { it to yearName(it) }, g) { v -> scope.launch { app.settings.update { it.copy(grade = v) } } }
        Grid(x.subjects(g), columns(4, 3, 2)) { i, sub -> val l = x.of(g, sub); val done = l.count { pm[ECOLE + it.id]?.done == true }
            Tile({ nav.go("ecole/$g/${sub.file}") }, Modifier.weight(1f).fillMaxHeight().heightIn(min = 150.dp).then(if (i == 0) Modifier.startFocus() else Modifier), color = p.tints[i % p.tints.size], padding = PaddingValues(10.dp), label = tr(sub.fr, sub.ar)) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) { Pic(sub.image, null, Modifier.size(64.dp)); Text(tr(sub.fr, sub.ar), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center); if (sub == Subject.EVEIL) Text(tr("Physique et vivant", "فيزياء وعلوم الحياة"), style = MaterialTheme.typography.bodyMedium, color = p.soft); Text(tr("Leçons : ${ratio(done, l.size)}", "الدروس: ${ratio(done, l.size)}"), style = MaterialTheme.typography.bodyMedium, color = p.soft); Bar(done / l.size.toFloat(), Modifier.fillMaxWidth()) } } }
        Text(tr("Choisis l'année puis la matière. Chaque leçon : j'apprends, je regarde un exemple corrigé, je m'exerce.", "اختر السنة ثم المادة. في كل درس: أتعلم، ثم أرى مثالا محلولا، ثم أتمرّن."), style = MaterialTheme.typography.titleMedium)
        Text(tr("Leçons écrites pour l'application à partir des programmes publics trouvés. Elles n'ont pas été relues par un enseignant.", "دروس كتبت للتطبيق اعتمادا على البرامج المنشورة التي وجدناها. لم يراجعها معلم بعد."), style = MaterialTheme.typography.bodyMedium, color = p.soft) } }

@Composable fun SubjectScreen(grade: Int, file: String) = WithSchool { x -> val nav = LocalNav.current; val p = LocalPalette.current; val pm = progressMap(); val sub = Subject.entries.firstOrNull { it.file == file } ?: return@WithSchool; val list = x.of(grade, sub); val next = list.firstOrNull { pm[ECOLE + it.id]?.done != true } ?: list.firstOrNull()
    Direction(sub) { Screen(tr(sub.fr, sub.ar), { nav.back() }, subtitle = yearName(grade)) {
        Grid(list, columns(4, 3, 2)) { i, c -> Tile({ nav.go("chapitre/${c.id}") }, Modifier.weight(1f).fillMaxHeight().heightIn(min = 140.dp).then(if (c == next) Modifier.startFocus() else Modifier), color = p.tints[i % p.tints.size], padding = PaddingValues(10.dp), label = tr(c.fr, c.ar)) { Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) { Pic(c.image, null, Modifier.size(56.dp)); Text(tr(c.fr, c.ar), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center); pm[ECOLE + c.id]?.takeIf { it.done }?.let { Stars(it.stars, 20.dp) } } } }
        Tile({ nav.go("controle/$grade/$file") }, Modifier.fillMaxWidth(), color = p.tints[1], align = Alignment.CenterStart, label = tr("Je me teste", "أختبر نفسي")) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { Pic("1f4cb", null, Modifier.size(52.dp)); Column(Modifier.weight(1f)) { Text(tr("Je me teste", "أختبر نفسي"), style = MaterialTheme.typography.titleLarge); Text(tr("10 questions sur toutes les leçons, la correction vient à la fin. Sans chronomètre.", "10 أسئلة من كل الدروس، والتصحيح في النهاية. بلا توقيت."), style = MaterialTheme.typography.bodyMedium, color = p.soft) }; pm["controle_${file}_$grade"]?.takeIf { it.done }?.let { Stars(it.stars, 20.dp) } } } } } }

private const val LEARN = 0; private const val EXAMPLE = 1; private const val DRILL = 2; private const val END = 3
private fun stars(good: Int, total: Int) = if (total == 0 || good >= total * .8f) 3 else if (good * 2 >= total) 2 else 1

/** [route] : identifiant du chapitre, suivi si besoin de « ~n » pour ouvrir la partie n, puis de « ~graine » pour retrouver la même série. */
@Composable fun ChapterScreen(route: String) = WithSchool { x -> val id = route.substringBefore('~'); val c = x.byId[id] ?: return@WithSchool; val app = LocalApp.current; val nav = LocalNav.current; val p = LocalPalette.current; val s = LocalSettings.current; val scope = rememberCoroutineScope(); val lang = c.subject.lang
    var at by rememberSaveable(id) { mutableIntStateOf(route.split('~').getOrNull(1)?.toIntOrNull() ?: 0) }; var seed by rememberSaveable(id) { mutableIntStateOf(route.split('~').getOrNull(2)?.toIntOrNull() ?: Random.nextInt(1 shl 20)) }; var good by rememberSaveable(id) { mutableIntStateOf(0) }; var total by rememberSaveable(id) { mutableIntStateOf(0) }
    DisposableEffect(Unit) { onDispose { app.speaker.stop() } }
    val names = listOf(tr("J'apprends", "أتعلم"), tr("Exemple corrigé", "مثال محلول"), tr("Je m'exerce", "أتمرّن"), tr("Bravo", "أحسنت"))
    Direction(c.subject) { Screen(tr(c.fr, c.ar), { if (at == EXAMPLE || at == DRILL) at-- else nav.back() }, subtitle = tr(c.subject.fr, c.subject.ar) + " · " + yearName(c.grade) + " · " + names[at], actions = { if (LocalWide.current) { Pic(c.image, null, Modifier.size(48.dp)) } }) {
        when (at) {
            LEARN -> { c.points.forEachIndexed { i, k -> Point(k, i + 1, lang, i == 0) }; VoiceNote(); Next { Btn(tr("Voir un exemple", "أرى مثالا"), { app.speaker.stop(); at = EXAMPLE }, icon = Ic.NEXT, primary = true) } }
            EXAMPLE -> { c.examples.forEachIndexed { i, k -> Point(k, null, lang, i == 0) }; if (c.makers.isNotEmpty()) Worked(c, seed, c.examples.isEmpty()); VoiceNote()
                Next { Btn(tr("Revoir la leçon", "أراجع الدرس"), { at = LEARN }, icon = Ic.BACK); Btn(tr("Je m'exerce", "أتمرّن"), { app.speaker.stop(); good = 0; total = 0; at = DRILL }, icon = Ic.NEXT, primary = true) } }
            DRILL -> { val list = remember(id, seed) { c.series(Random(seed)) }; key(seed) { Drill(list, lang, seed, { e, ok, given -> total++; if (ok) good++; scope.launch { app.progress.school(s.profileId, c.id, ok, e.answer, given) } }) { scope.launch { app.progress.finish(s.profileId, ECOLE + c.id, stars(good, total)) }; at = END } } }
            else -> { val l = x.of(c.grade, c.subject); val nx = l.getOrNull(l.indexOf(c) + 1); Stars(stars(good, total), 54.dp); Text(tr("Leçon terminée !", "أكملت الدرس!"), style = MaterialTheme.typography.displayMedium); Text(tr("$good bonnes réponses du premier coup sur $total. Les autres ont été refaites avec la correction.", "$good إجابات صحيحة من أول محاولة من $total. والبقية أعدناها مع التصحيح."), style = MaterialTheme.typography.titleLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { if (nx != null) Btn(tr("Leçon suivante", "الدرس التالي"), { nav.back(); nav.go("chapitre/${nx.id}") }, Modifier.startFocus(), Ic.NEXT, primary = true); Btn(tr("D'autres exercices", "تمارين أخرى"), { seed++; good = 0; total = 0; at = DRILL }, if (nx == null) Modifier.startFocus() else Modifier, Ic.RETRY); Btn(tr("Relire la leçon", "أعيد الدرس"), { seed++; at = LEARN }, icon = Ic.BOOK); Btn(tr("Les leçons", "الدروس"), { nav.back() }, icon = Ic.BACK) } }
        } } } }

@Composable private fun Next(content: @Composable RowScope.() -> Unit) = FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(10.dp)) { content() }
@Composable private fun Number(t: String) { val p = LocalPalette.current; Box(Modifier.size(36.dp).clip(CircleShape).background(p.primary), Alignment.Center) { Text(t, color = p.onPrimary, style = MaterialTheme.typography.titleMedium) } }

/** Une idée de la leçon : toucher la carte la fait lire. */
@Composable private fun Point(k: SchoolPoint, n: Int?, lang: String, first: Boolean) { val app = LocalApp.current; val s = LocalSettings.current; val p = LocalPalette.current; val help = if (lang == "ar") k.help else aid(k.help)
    Tile({ app.read(lang, s.speed, k.text, k.help) }, Modifier.fillMaxWidth().then(if (first) Modifier.startFocus() else Modifier), color = if (n == null) p.tints[1] else p.surface.copy(alpha = .6f), border = p.soft.copy(alpha = .4f), align = Alignment.CenterStart, label = k.text) { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { if (n != null) Number("$n") else Pic("1f4a1", null, Modifier.size(36.dp)); Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { Body(k.text, lang, MaterialTheme.typography.titleLarge, Modifier.fillMaxWidth()); help?.let { Body(it, "ar", MaterialTheme.typography.titleMedium.copy(color = p.soft), Modifier.fillMaxWidth()) } }; Glyph(Ic.SOUND, 26.dp, p.primary) } } }

/** Exemple fabriqué et résolu pas à pas ; un autre à chaque demande. */
@Composable private fun Worked(c: Chapter, seed: Int, first: Boolean) { val p = LocalPalette.current; var n by rememberSaveable { mutableIntStateOf(0) }; val e = remember(c.id, seed, n) { MathMaker.make(c.makers[n % c.makers.size], Random(seed * 31 + n)) }
    Panel(Modifier.fillMaxWidth(), p.surface) { Body(e.ask, "ar", MaterialTheme.typography.headlineMedium, Modifier.fillMaxWidth()); Picture(e); Steps(e, "ar") }
    Btn(tr("Un autre exemple", "مثال آخر"), { n++ }, if (first) Modifier.startFocus() else Modifier, Ic.RETRY) }
@Composable private fun Picture(e: Exercise) { e.picture?.let { Text(it, Modifier.fillMaxWidth(), style = MaterialTheme.typography.headlineLarge.copy(textDirection = TextDirection.Ltr), textAlign = TextAlign.Center) } }

/** La correction : chaque étape numérotée, puis la bonne réponse. */
@Composable private fun Steps(e: Exercise, lang: String) { val p = LocalPalette.current; CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) { e.steps.forEachIndexed { i, t -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { if (e.steps.size > 1) Number("${i + 1}"); Body(t, "ar", MaterialTheme.typography.titleLarge, Modifier.weight(1f)) } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) { Ar("الجواب الصحيح:", color = p.ink); CompositionLocalProvider(LocalContentColor provides p.primary) { Body(e.done.ifBlank { e.answer }, if (e.number) "en" else lang, MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) } } } } }

/** Questions une par une. Une erreur donne un indice, puis la correction complète ; la question revient à la fin de la série. */
@Composable private fun ColumnScope.Drill(list: List<Exercise>, lang: String, seed: Int, mark: (Exercise, Boolean, String) -> Unit, done: () -> Unit) { val app = LocalApp.current; val p = LocalPalette.current; val s = LocalSettings.current
    var pos by rememberSaveable { mutableIntStateOf(0) }; var again by rememberSaveable { mutableStateOf("") }; val queue = list.indices.toList() + again.split(',').mapNotNull { it.toIntOrNull() }; val e = list[queue[pos]]; val redo = pos >= list.size
    var wrong by rememberSaveable(pos) { mutableStateOf("") }; var tries by rememberSaveable(pos) { mutableIntStateOf(0) }; var won by rememberSaveable(pos) { mutableStateOf(false) }; val end = won || tries >= 2 || (tries == 1 && e.options.size == 2)
    fun answer(given: String) { if (end) return; val ok = e.accepts(given); if (tries == 0 && !redo) { mark(e, ok, given); if (!ok) again += ",${queue[pos]}" }; if (ok) { won = true; if (lang == "fr") app.speaker.play(e.done, s.speed) } else { tries++; wrong += "\n$given" } }
    LaunchedEffect(pos) { if (s.autoRead && !end) app.read(lang, s.speed, if (lang == "ar") e.ask else e.heard, if (lang == "ar") null else e.help) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Bar((pos + 1) / queue.size.toFloat(), Modifier.weight(1f)); Text(ratio(pos + 1, queue.size), color = p.soft) }
    if (redo) Text(tr("On refait ensemble les questions difficiles.", "نعيد معا الأسئلة الصعبة."), style = MaterialTheme.typography.titleMedium, color = p.primary)
    Question(e, lang)
    Answers(e, lang, seed + queue[pos], pos, wrong.split('\n').filter { it.isNotEmpty() }, end, won, null) { answer(it) }
    if (tries > 0 || won) Panel(Modifier.fillMaxWidth(), if (won) p.tints[2] else p.tints[1]) { Text(if (won) tr("Oui, c'est juste !", "نعم، صحيح!") else if (end) tr("Voici la correction. Lis chaque étape.", "هذا هو التصحيح. اقرأ كل مرحلة.") else tr("Presque. Voici un indice, essaie encore.", "تقريبا. هذه مساعدة، حاول مرة أخرى."), style = MaterialTheme.typography.titleLarge, color = if (won) p.primary else p.ink); if (end) Steps(e, lang) else Body(e.steps[0], "ar", modifier = Modifier.fillMaxWidth()) }
    if (end) { Next { Btn(tr("Écouter la correction", "اسمع التصحيح"), { app.read(lang, s.speed, e.done, *e.steps.toTypedArray()) }, icon = Ic.SOUND); Btn(if (pos == queue.lastIndex) tr("J'ai fini", "أنهيت") else tr("Question suivante", "السؤال التالي"), { app.speaker.stop(); if (pos == queue.lastIndex) done() else pos++ }, Modifier.startFocus(pos), Ic.NEXT, primary = true) }; VoiceNote() } }

@Composable private fun Question(e: Exercise, lang: String) { val app = LocalApp.current; val s = LocalSettings.current; val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Column(Modifier.weight(1f)) { Body(e.ask, lang, MaterialTheme.typography.headlineMedium, Modifier.fillMaxWidth()); if (lang != "ar") Ar(aid(e.help), Modifier.fillMaxWidth(), color = p.ink, align = TextAlign.Start) }; IconBtn(Ic.SOUND, tr("Écouter la question", "اسمع السؤال"), { app.read(lang, s.speed, if (lang == "ar") e.ask else e.heard, if (lang == "ar") null else e.help) }) }
    Picture(e) }

/** Choix, pavé de chiffres ou lettres. [chosen] : réponse déjà donnée pendant un test, sans dire si elle est juste. */
@Composable private fun Answers(e: Exercise, lang: String, seed: Int, pos: Int, wrong: List<String>, end: Boolean, won: Boolean, chosen: String?, give: (String) -> Unit) { val p = LocalPalette.current; val test = chosen != null
    if (!e.typed) { val opts = remember(pos, e) { e.options.shuffled(Random(seed)) }; val long = opts.maxOf { it.length }; Grid(opts, columns(if (long > 24) 2 else opts.size, if (long > 14) 1 else 2, if (long > 14) 1 else 2)) { i, o -> val good = o == e.answer; val on = if (test) o == chosen else end && good; val off = o in wrong
        Tile({ give(o) }, Modifier.weight(1f).fillMaxHeight().heightIn(min = 72.dp).then(if (i == 0) Modifier.startFocus(pos) else Modifier), color = if (on) p.tints[2] else if (off) p.bg else p.surface, border = if (on) p.primary else p.soft.copy(alpha = .5f), label = o, padding = PaddingValues(10.dp)) { Body(o, if (lang == "en" && o.any { it in '\u0600'..'\u06FF' }) "ar" else lang, MaterialTheme.typography.titleLarge, if (off) Modifier.alpha(.35f) else Modifier, TextAlign.Center) } }; return }
    var typed by rememberSaveable(pos) { mutableStateOf(chosen ?: "") }
    Box(Modifier.fillMaxWidth(), Alignment.Center) { Box(Modifier.widthIn(min = 200.dp).heightIn(min = 60.dp).clip(RoundedCornerShape(14.dp)).background(p.surface).border(2.dp, if (won) p.primary else p.soft, RoundedCornerShape(14.dp)).padding(horizontal = 18.dp, vertical = 8.dp), Alignment.Center) { Text(typed.ifEmpty { "…" }, style = MaterialTheme.typography.headlineLarge.copy(textDirection = if (e.number || lang != "ar") TextDirection.Ltr else TextDirection.Rtl)) } }
    if (end) return
    val key = { k: Char -> if (typed.length < 24) typed += k }; val back = { typed = typed.dropLast(1) }
    Box(Modifier.fillMaxWidth(), Alignment.Center) { if (e.number) Digits(pos, key, back) else key(pos) { val l = remember(e) { letters(e.answer, lang, Random(seed)) }; Keyboard(key, back, letters = l) } }
    Box(Modifier.fillMaxWidth(), Alignment.Center) { Btn(if (test) tr("Je valide", "أؤكد") else tr("Corriger", "صحّح"), { give(typed); if (!test) typed = "" }, icon = Ic.CHECK, primary = true, enabled = typed.isNotBlank()) } }

/** Les lettres de la réponse mélangées à quelques autres : pas besoin d'un clavier arabe sur la télévision. */
internal fun letters(answer: String, lang: String, r: Random): List<Char> { val own = answer.filter { it != ' ' }.toSet(); val more = (if (lang == "ar") "ابتدرسعلمنويةهكف" else "aeiousrtnldé").filter { it !in own }.toList().shuffled(r).take((12 - own.size).coerceAtLeast(3)); return (own + more).shuffled(r) + if (' ' in answer) listOf(' ') else emptyList() }

@Composable private fun Digits(pos: Int, key: (Char) -> Unit, back: () -> Unit) { val p = LocalPalette.current; val h = if (LocalTv.current) 46.dp else 52.dp; val wide = LocalWide.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { (if (wide) listOf("12345", "67890,") else listOf("123", "456", "789", "0,")).forEachIndexed { i, r -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { r.forEachIndexed { j, c -> Tile({ key(c) }, Modifier.size(72.dp, h).then(if (i == 0 && j == 0) Modifier.startFocus(pos) else Modifier), border = p.soft.copy(alpha = .5f), padding = PaddingValues(0.dp), radius = 12.dp, label = if (c == ',') tr("virgule", "فاصلة") else "$c") { Text("$c", style = MaterialTheme.typography.titleLarge) } }
        if (i == (if (wide) 0 else 3)) Tile(back, Modifier.size(72.dp, h), color = p.tints[1], padding = PaddingValues(0.dp), radius = 12.dp, label = tr("Effacer", "حذف")) { Glyph(Ic.DELETE, 24.dp) } } } } } }

/** Test d'une matière : aucune indication pendant les questions, toute la correction à la fin. */
@Composable fun SchoolTestScreen(grade: Int, file: String) = WithSchool { x -> val sub = Subject.entries.firstOrNull { it.file == file } ?: return@WithSchool; val app = LocalApp.current; val nav = LocalNav.current; val p = LocalPalette.current; val s = LocalSettings.current; val scope = rememberCoroutineScope(); val lang = sub.lang
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt(1 shl 20)) }; val list = remember(seed) { x.test(grade, sub, Random(seed)) }; var pos by rememberSaveable(seed) { mutableIntStateOf(0) }; val given = rememberSaveable(seed, saver = androidx.compose.runtime.saveable.listSaver({ it.toList() }, { it.toMutableStateList() })) { List(list.size) { "" }.toMutableStateList() }
    DisposableEffect(Unit) { onDispose { app.speaker.stop() } }
    Direction(sub) { Screen(tr("Je me teste", "أختبر نفسي"), { if (pos in 1 until list.size) pos-- else nav.back() }, subtitle = tr(sub.fr, sub.ar) + " · " + yearName(grade)) { if (list.isEmpty()) return@Screen
        if (pos < list.size) { val e = list[pos]; LaunchedEffect(pos) { if (s.autoRead) app.read(lang, s.speed, if (lang == "ar") e.ask else e.heard, if (lang == "ar") null else e.help) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Bar((pos + 1) / list.size.toFloat(), Modifier.weight(1f)); Text(ratio(pos + 1, list.size), color = p.soft) }
            fun go() { app.speaker.stop(); pos++; if (pos == list.size) { val n = list.indices.count { list[it].accepts(given[it]) }; scope.launch { list.forEachIndexed { i, q -> app.progress.school(s.profileId, "${sub.file}_$grade", q.accepts(given[i]), q.answer, given[i]) }; app.progress.finish(s.profileId, "controle_${file}_$grade", stars(n, list.size)) } } }
            Question(e, lang); key(seed, pos) { Answers(e, lang, seed + pos, pos, emptyList(), false, false, given[pos]) { given[pos] = it; go() } }
            Next { Btn(tr("Je ne sais pas", "لا أعرف"), { given[pos] = ""; go() }, icon = Ic.NEXT) }
        } else { val n = list.indices.count { list[it].accepts(given[it]) }; Stars(stars(n, list.size), 48.dp); Text(tr("$n réponses justes sur ${list.size}", "$n إجابات صحيحة من ${list.size}"), style = MaterialTheme.typography.displayMedium); Text(tr("Ce résultat aide à choisir quoi revoir. Ce n'est pas une note d'école.", "هذه النتيجة تساعدنا على اختيار ما نراجعه. ليست عددا مدرسيا."), color = p.soft)
            Next { Btn(tr("Un autre test", "اختبار آخر"), { seed++ }, Modifier.startFocus(), Ic.RETRY, primary = true); Btn(tr("Les leçons", "الدروس"), { nav.back() }, icon = Ic.BOOK) }
            Text(tr("La correction", "التصحيح"), style = MaterialTheme.typography.headlineMedium)
            list.forEachIndexed { i, e -> val ok = e.accepts(given[i]); Tile({ app.read(lang, s.speed, e.done, *e.steps.toTypedArray()) }, Modifier.fillMaxWidth(), color = if (ok) p.tints[2] else p.tints[1], align = Alignment.CenterStart, label = e.ask) { Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Number("${i + 1}"); Body(e.ask, lang, MaterialTheme.typography.titleLarge, Modifier.weight(1f)); Glyph(if (ok) Ic.CHECK else Ic.RETRY, 28.dp, p.primary) }; Picture(e); if (!ok) { FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(tr("Ta réponse :", "جوابك:"), color = p.soft); Body(given[i].ifEmpty { "…" }, if (e.number) "en" else lang) } }; Steps(e, lang) } } } } } } }
