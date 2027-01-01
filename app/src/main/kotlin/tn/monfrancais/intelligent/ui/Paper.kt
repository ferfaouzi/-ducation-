package tn.monfrancais.intelligent.ui

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import tn.monfrancais.domain.*
import tn.monfrancais.domain.companion.PageLook
import tn.monfrancais.domain.companion.Shoot
import tn.monfrancais.intelligent.companion.CompanionManager
import tn.monfrancais.intelligent.companion.LinkState
import tn.monfrancais.intelligent.writing.NotebookReader
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.*

private val MainRule = Color(0xFFD88FE3); private val ThinRule = Color(0xFF9CE0EC); private val Margin = Color(0xFFEA4B4B); private val PaperColor = Color(0xFFFFFFFF); private val PenInk = Color(0xFF1F2F86)

/** Lignes du cahier. [em] : taille de la lettre ; [base] : hauteur de la première ligne d'écriture ; [margin] : position de la marge. */
fun DrawScope.ruled(kind: Ruled, em: Float, base: Float, margin: Float?) { val u = em * Lines.STEP; drawRect(PaperColor); val w = size.width; val h = size.height; val fine = max(1f, em / 130f)
    when (kind) { Ruled.SEYES -> { var k = -ceil(base / u).toInt(); while (base + k * u <= h) { val main = Math.floorMod(k, Lines.MAIN) == 0; drawLine(if (main) MainRule else ThinRule, Offset(0f, base + k * u), Offset(w, base + k * u), if (main) fine * 2 else fine); k++ }; val o = margin ?: 0f; var x = o % (u * 4); while (x <= w) { drawLine(MainRule.copy(alpha = .55f), Offset(x, 0f), Offset(x, h), fine); x += u * 4 } }
        Ruled.SMALL -> { val s = u * 2; var y = base % s; while (y <= h) { drawLine(MainRule.copy(alpha = .6f), Offset(0f, y), Offset(w, y), fine * 1.3f); y += s }; var x = (margin ?: 0f) % s; while (x <= w) { drawLine(MainRule.copy(alpha = .6f), Offset(x, 0f), Offset(x, h), fine * 1.3f); x += s } }
        Ruled.SIMPLE -> { var y = base % (u * 4); while (y <= h) { drawLine(MainRule, Offset(0f, y), Offset(w, y), fine * 2); y += u * 4 } } }
    margin?.let { drawLine(Margin, Offset(it, 0f), Offset(it, h), fine * 2.5f) } }

/** Feuille de cahier en plein écran : les lignes défilent avec le contenu, et l'écriture cursive se pose dessus. */
class Sheet(val em: Dp = 25.dp) { var content by mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }
/** Vrai dans le livre et le cahier : le fond de l'écran est une feuille. */
val LocalOnPaper = staticCompositionLocalOf { false }
val LocalSheet = compositionLocalOf<Sheet?> { null }
/** Grands carreaux : lignes violettes, interlignes bleu clair, marge rouge à droite. [top] : position d'une ligne principale. */
fun DrawScope.sheet(em: Float, top: Float, dark: Boolean, bg: Color) { val u = em * Lines.STEP; val big = u * Lines.MAIN; val fade = if (dark) .32f else 1f; val fine = max(1f, em / 34f); drawRect(if (dark) bg else PaperColor); val edge = if (size.width < 600.dp.toPx()) 20.dp.toPx() else big * .8f; val red = if (layoutDirection == LayoutDirection.Rtl) size.width - edge else edge // marge à gauche en français, à droite en arabe
    var k = 0; var y = top.mod(u); val shift = Math.round((y - top) / u); while (y <= size.height) { if (Math.floorMod(shift + k, Lines.MAIN) != 0) drawLine(ThinRule.copy(alpha = .75f * fade), Offset(0f, y), Offset(size.width, y), fine); y += u; k++ }
    y = top.mod(big); while (y <= size.height) { drawLine(MainRule.copy(alpha = .85f * fade), Offset(0f, y), Offset(size.width, y), fine * 1.3f); y += big }
    var x = red.mod(big); while (x <= size.width) { drawLine(MainRule.copy(alpha = .8f * fade), Offset(x, 0f), Offset(x, size.height), fine * 1.3f); x += big }
    drawLine(Margin.copy(alpha = if (dark) .6f else 1f), Offset(red, 0f), Offset(red, size.height), fine * 2.6f) }
/** Pose la première ligne d'écriture du texte sur la prochaine ligne violette de la feuille. */
fun Modifier.onLine(s: Sheet, drop: Dp): Modifier = this.layout { m, c -> val t = m.measure(c); val big = s.em.toPx() * Lines.STEP * Lines.MAIN; val b = t[androidx.compose.ui.layout.FirstBaseline].let { if (it == androidx.compose.ui.layout.AlignmentLine.Unspecified) t.height else it } + drop.toPx()
    val up = 14.dp.toPx(); layout(t.width, (t.height + big - up).toInt()) { val here = coordinates; val root = s.content; val y = if (here != null && root != null && root.isAttached) root.localPositionOf(here, Offset.Zero).y else 0f; t.place(0, ((big - (y + b - up).mod(big)).let { if (it >= big) 0f else it } - up).roundToInt()) } }

/** Modèle écrit sur une feuille de cahier, avec la police cursive de l'école. */
@Composable fun NotebookText(text: String, kind: Ruled, modifier: Modifier = Modifier, em: Dp = if (LocalWide.current) 46.dp else 36.dp, hidden: Boolean = false, cursive: Boolean = true) { val m = rememberTextMeasurer(); val den = LocalDensity.current; val e = with(den) { em.toPx() }; val u = e * Lines.STEP; val fs = with(den) { e.toSp() }
    BoxWithConstraints(modifier.fillMaxWidth()) { val w = constraints.maxWidth; val left = u * 4.5f; val l = remember(text, w, e, cursive) { m.measure(text, TextStyle(fontFamily = if (cursive) Cursive else Andika, fontSize = fs, lineHeight = with(den) { (u * 8).toSp() }, color = PenInk, textDirection = androidx.compose.ui.text.style.TextDirection.Ltr, textAlign = TextAlign.Left), constraints = Constraints(maxWidth = max(1, (w - left - u).toInt()))) }
        val lines = l.lineCount; val first = u * 4; val h = first + (lines - 1) * u * 8 + u * 3
        Canvas(Modifier.fillMaxWidth().height(with(den) { h.toDp() }).clip(RoundedCornerShape(14.dp)).border(1.5.dp, MainRule.copy(alpha = .5f), RoundedCornerShape(14.dp)).semantics { contentDescription = if (hidden) "Feuille de cahier" else "Modèle : $text" }) { ruled(kind, e, first, left - u * .6f); if (!hidden) drawText(l, topLeft = Offset(left, first - l.firstBaseline - Lines.BASE * e)) } } }

/** Le stylo écrit la lettre : point de départ, flèches, un trait après l'autre. */
@Composable fun GestureBoard(letter: String, cursive: Boolean, kind: Ruled, modifier: Modifier = Modifier, side: Dp = 300.dp) { val app = LocalApp.current; val strokes = remember(letter, cursive) { app.gestures.of(letter, cursive) }; val p = LocalPalette.current; if (strokes == null) return
    val len = remember(strokes) { strokes.map { s -> s.zipWithNext { a, b -> hypot(a.x - b.x, a.y - b.y) }.sum().coerceAtLeast(.05f) } }; val t = remember(letter, cursive) { Animatable(0f) }; val scope = rememberCoroutineScope(); var job by remember { mutableStateOf<Job?>(null) }; var slow by remember { mutableStateOf(false) }; val still = LocalSettings.current.reduceMotion; val n = strokes.size
    fun go(from: Float, to: Float) { job?.cancel(); job = scope.launch { t.snapTo(from); var k = floor(from).toInt(); while (k + .001f < to) { val ms = len[k] * (if (slow) 2600 else 1300); t.animateTo(k + 1f, tween(ms.toInt().coerceIn(250, 9000), easing = LinearEasing)); delay(250); k++ } } }
    LaunchedEffect(letter, cursive) { if (still) t.snapTo(n.toFloat()) else { delay(500); go(0f, n.toFloat()) } }
    Column(modifier, Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        Canvas(Modifier.size(side).clip(RoundedCornerShape(20.dp)).border(2.dp, p.soft.copy(alpha = .4f), RoundedCornerShape(20.dp)).semantics { contentDescription = "Lettre $letter, ${n} traits" }) { val all = strokes.flatten(); val x0 = all.minOf { it.x }; val x1 = all.maxOf { it.x }; val up = max(.95f, -all.minOf { it.y } + .12f); val down = max(.5f, all.maxOf { it.y } + .12f); val e = min(size.height / (up + down), size.width * .8f / max(.3f, x1 - x0)); val base = (size.height - (up + down) * e) / 2 + up * e; ruled(kind, e, base, null)
            fun o(a: Pen) = Offset(size.width / 2 + (a.x - (x0 + x1) / 2) * e, base + (a.y - Lines.BASE) * e)
            val sw = e * .055f
            strokes.forEach { s -> drawPath(path(s, ::o), Color(0xFFCAC6BC), style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)); if (s.size == 1) drawCircle(Color(0xFFCAC6BC), sw * .8f, o(s[0])) }
            val now = t.value; strokes.forEachIndexed { i, s -> val f = (now - i).coerceIn(0f, 1f); if (f > 0) { if (s.size == 1) drawCircle(PenInk, sw * .8f, o(s[0])) else { val cut = upTo(s, f * len[i]); drawPath(path(cut, ::o), PenInk, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)); if (f < 1f) pen(o(cut.last()), e) } } }
            // Départ et sens du trait en cours, ou du premier trait à l'arrêt.
            val cur = min(n - 1, now.toInt()); val s = strokes[cur]; drawCircle(Color(0xFFD63B2F), sw * .75f, o(s[0])); if (s.size > 4) { val total = len[cur]; val k = max(1, (total / .55f).roundToInt()).coerceAtMost(6); for (j in 1..k) { val d = total * (j - .5f) / k; val a = upTo(s, d).last(); val b = upTo(s, d + .06f).last(); arrow(o(a), o(b), sw) } } }
        Text(tr("Point rouge : le départ. Trait ${min(n, t.value.toInt() + 1)} sur $n.", "النقطة الحمراء: البداية. الخط ${min(n, t.value.toInt() + 1)} من $n."), style = MaterialTheme.typography.bodyMedium, color = p.soft)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) { Btn(tr("Revoir", "أعد"), { slow = false; go(0f, n.toFloat()) }, Modifier.startFocus(letter), Ic.PLAY, primary = true); Btn(tr("Lentement", "ببطء"), { slow = true; go(0f, n.toFloat()) }, icon = Ic.SLOW); if (n > 1) Btn(tr("Trait suivant", "الخط التالي"), { val k = if (t.value >= n) 0 else t.value.toInt(); go(k.toFloat(), k + 1f) }, icon = Ic.NEXT) } } }
private fun path(s: List<Pen>, o: (Pen) -> Offset) = Path().apply { s.forEachIndexed { i, a -> val q = o(a); if (i == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) } }
private fun upTo(s: List<Pen>, d: Float): List<Pen> { val r = arrayListOf(s[0]); var left = d; for (i in 1 until s.size) { val l = hypot(s[i].x - s[i - 1].x, s[i].y - s[i - 1].y); if (l >= left) { val f = if (l == 0f) 0f else left / l; r += Pen(s[i - 1].x + (s[i].x - s[i - 1].x) * f, s[i - 1].y + (s[i].y - s[i - 1].y) * f); return r }; left -= l; r += s[i] }; return r }
private fun DrawScope.arrow(a: Offset, b: Offset, w: Float) { val g = atan2(b.y - a.y, b.x - a.x); val l = w * 1.5f; for (d in listOf(2.5f, -2.5f)) drawLine(Color(0xFFE07A1F), b, Offset(b.x + cos(g + d) * l, b.y + sin(g + d) * l), w * .38f, StrokeCap.Round) }
private fun DrawScope.pen(o: Offset, e: Float) { val q = Path().apply { moveTo(o.x, o.y); lineTo(o.x + e * .07f, o.y - e * .16f); lineTo(o.x + e * .36f, o.y - e * .52f); lineTo(o.x + e * .44f, o.y - e * .45f); lineTo(o.x + e * .15f, o.y - e * .09f); close() }; drawPath(q, Color(0xFFF2A93B)); drawPath(q, Color(0xFF5B3A12), style = Stroke(e * .012f)) }

@Composable fun RuledPicker(value: Ruled, set: (Ruled) -> Unit) { Text(tr("Mon cahier", "كراسي"), style = MaterialTheme.typography.titleMedium); Picker(Ruled.entries.map { it to tr(it.fr, it.ar) }, value, set) }

/** Écrire pour de vrai, au stylo, dans son cahier : modèle, écriture, puis vérification par soi-même ou en photo. */
@Composable fun PaperStep(s: Paper, done: () -> Unit) { PaperWork(s.text, s.ar, s.kind == PaperKind.DICTATION, null, done) }
@Composable fun PaperWork(text: String, ar: String?, dictation: Boolean, letter: String?, done: () -> Unit) { val p = LocalPalette.current; var kind by rememberSaveable { mutableStateOf(Ruled.SEYES) }; var shown by rememberSaveable(text) { mutableStateOf(!dictation) }; auto(text, .8f)
    TwoPane({ val order = if (dictation) "Écoute, puis écris dans ton cahier." else "Copie dans ton cahier, avec ton stylo."; Fr(order, style = MaterialTheme.typography.headlineMedium.copy(fontFamily = Andika)); Ar(aid(if (dictation) "اسمع ثم اكتب في كراسك." else "انقل في كراسك بالقلم.")); Listen(text, focus = true); if (!dictation || shown) Ar(aid(ar)); RuledPicker(kind) { kind = it } }) {
        NotebookText(text, kind, hidden = !shown); if (!shown) Btn(tr("J'ai écrit, montre le modèle", "كتبت، أظهر النموذج"), { shown = true }, icon = Ic.CHECK) else { if (LocalSettings.current.help != tn.monfrancais.intelligent.data.Help.NONE || !dictation) Fr(text, style = MaterialTheme.typography.titleMedium.copy(fontFamily = Andika), color = p.soft); SelfCheck(done); PhotoCheck(text, ar, letter, done) } } }

@Composable private fun SelfCheck(done: () -> Unit) { val p = LocalPalette.current; val items = listOf("J'ai écrit tous les mots." to "كتبت كل الكلمات.", "Mes lettres sont posées sur la ligne." to "حروفي على السطر.", "J'ai mis les accents et le point." to "وضعت العلامات والنقطة."); val ok = remember { mutableStateListOf(false, false, false) }
    Text(tr("Je vérifie moi-même :", "أتحقق بنفسي:"), style = MaterialTheme.typography.titleMedium); items.forEachIndexed { i, (fr, ar) -> Tile({ ok[i] = !ok[i]; if (ok.all { it }) done() }, Modifier.fillMaxWidth().semantics { toggleableState = if (ok[i]) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }, color = if (ok[i]) p.good.copy(alpha = .22f) else p.surface, border = p.soft.copy(alpha = .4f), align = Alignment.CenterStart, label = fr) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Glyph(if (ok[i]) Ic.CHECK else Ic.PEN, 24.dp, if (ok[i]) p.good else p.soft); Column { Fr(fr, align = TextAlign.Start); Ar(aid(ar), style = MaterialTheme.typography.bodyMedium) } } } } }

/** Photo du cahier : avec l'appareil de cet écran, ou avec le téléphone relié quand on est sur la TV. */
@Composable fun PhotoCheck(text: String, ar: String?, letter: String?, done: () -> Unit) { val app = LocalApp.current; val nav = LocalNav.current; val s = LocalSettings.current; val p = LocalPalette.current; val scope = rememberCoroutineScope(); val tv by app.companion.tv.collectAsState(); var wait by remember { mutableStateOf<Job?>(null) }; var busy by remember { mutableStateOf(false) }; var result by remember(text) { mutableStateOf<Pair<WritingReport, ImageBitmap?>?>(null) }; var canRead by remember { mutableStateOf(true) }; var note by remember(text) { mutableStateOf<String?>(null) }; val isTv = LocalTv.current
    suspend fun finish(r: WritingReport, pic: ImageBitmap?, read: Boolean) { canRead = read; result = r to pic; app.progress.writing(s.profileId, letter, r); done() }
    val lost = tr("Le téléphone n'est plus relié. Relie-le, puis recommence.", "لم يعد الهاتف مرتبطا. اربطه ثم أعد."); val bad = tr("Cette photo n'a pas pu être ouverte. Essaie encore.", "تعذر فتح الصورة. حاول مرة أخرى.")
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
        if (isTv) { if (tv is LinkState.Connected) { if (wait?.isActive == true) { Text(tr("Prends la page en photo avec le téléphone.", "صوّر الصفحة بالهاتف."), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center); CircularProgressIndicator(); Btn(tr("Annuler", "إلغاء"), { wait?.cancel(); wait = null }) }
                else Btn(tr("Montrer mon cahier au téléphone", "أري كراسي للهاتف"), { note = null; wait = scope.launch { val before = app.progress.lastRegularity(s.profileId); while (true) { when (val a = app.companion.askPage(text, ar, before)) { CompanionManager.PageAnswer.Lost -> { note = lost; break }; is CompanionManager.PageAnswer.Done -> { val r = a.look.report; if (r == null) { note = a.look.again; continue }; note = null; finish(r, a.jpeg?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }?.asImageBitmap(), a.look.canRead); break } } }; wait = null } }, icon = Ic.CAMERA, primary = true) }
            else { Text(tr("La télévision n'a pas de caméra. Relie un téléphone pour montrer ton cahier.", "التلفاز ليس له كاميرا. اربط هاتفا لتري كراسك."), textAlign = TextAlign.Center, color = p.soft); Btn(tr("Relier un téléphone", "ربط هاتف"), { nav.go("companion") }, icon = Ic.LINK) } }
        else CameraButtons(!busy) { f -> scope.launch { busy = true; note = null; when (val o = app.notebook.analyse(f, text, app.progress.lastRegularity(s.profileId))) { is NotebookReader.Outcome.Again -> note = if (s.lang == tn.monfrancais.intelligent.data.Lang.AR) o.why.ar else o.why.fr; NotebookReader.Outcome.Unreadable -> note = bad; is NotebookReader.Outcome.Done -> finish(o.report, o.page.asImageBitmap(), o.canRead) }; busy = false } }
        if (busy) { CircularProgressIndicator(); Text(tr("Je regarde ta page…", "أنظر إلى صفحتك…")) }; note?.let { Panel(Modifier.fillMaxWidth(), p.tints[1]) { Text(it, Modifier.fillMaxWidth(), textAlign = TextAlign.Center) } }; result?.let { (r, pic) -> WritingResult(r, pic, canRead) } } }

/** Prend une photo avec l'application appareil photo : aucune permission caméra n'est demandée. La photo est effacée après l'analyse. */
@Composable fun CameraButtons(enabled: Boolean, onPhoto: (File) -> Unit) { val ctx = LocalContext.current; var path by rememberSaveable { mutableStateOf<String?>(null) }; var none by remember { mutableStateOf(false) }; fun fresh() = File(ctx.cacheDir, "cahier").let { d -> d.mkdirs(); d.listFiles()?.forEach { it.delete() }; File(d, "page.jpg") }
    val shot = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> path?.let { File(it) }?.takeIf { ok && it.length() > 0 }?.let(onPhoto) }; val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { u -> if (u != null) { val f = fresh(); if (runCatching { ctx.contentResolver.openInputStream(u)!!.use { i -> f.outputStream().use { i.copyTo(it) } } }.isSuccess) onPhoto(f) } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) { Btn(tr("Photographier mon cahier", "أصور كراسي"), { val f = fresh(); path = f.path; none = runCatching { shot.launch(androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".photos", f)) }.isFailure }, icon = Ic.CAMERA, primary = true, enabled = enabled); Btn(tr("Choisir une photo", "اختيار صورة"), { none = runCatching { pick.launch("image/*") }.isFailure }, enabled = enabled) }
    if (none) Text(tr("Aucune application appareil photo sur cet appareil.", "لا يوجد تطبيق كاميرا على هذا الجهاز."), color = LocalPalette.current.review); Text(tr("Pose le cahier à plat, près de la lumière. La photo reste sur l'appareil et elle est effacée après.", "ضع الكراس مستويا قرب الضوء. تبقى الصورة على الجهاز وتحذف بعد ذلك."), style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.soft, textAlign = TextAlign.Center) }

@Composable fun WritingResult(r: WritingReport, pic: ImageBitmap?, canRead: Boolean) { val p = LocalPalette.current; Panel(Modifier.fillMaxWidth(), p.tints[2]) { pic?.let { Image(it, tr("Ton écriture", "كتابتك"), Modifier.fillMaxWidth().heightIn(max = 190.dp).clip(RoundedCornerShape(10.dp))) }
        if (!canRead) Text(tr("La lecture de l'écriture ne fonctionne pas sur cet appareil. Je regarde seulement la taille et la ligne.", "قراءة الخط لا تعمل على هذا الجهاز. أنظر فقط إلى الحجم والسطر."), style = MaterialTheme.typography.bodyMedium)
        if (r.sure) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { r.words.forEach { w -> Chip(when (w.state) { WordState.GOOD -> "✓ "; WordState.LOOK -> "? "; WordState.MISSING -> "… "; WordState.UNREAD -> "" } + w.expected, when (w.state) { WordState.GOOD -> p.good.copy(alpha = .25f); WordState.UNREAD -> p.surface; else -> p.tints[1] }) } } }
        r.tips.forEach { t -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Glyph(if (t.kind == TipKind.PRAISE) Ic.STAR else Ic.PEN, 24.dp, if (t.kind == TipKind.PRAISE) p.good else p.review); Column { Fr(t.fr, align = TextAlign.Start); Ar(aid(t.ar)) } } }
        Text(tr("Je peux me tromper en lisant une écriture à la main. Un adulte peut vérifier avec toi.", "قد أخطئ في قراءة الخط. يمكن لشخص كبير أن يتحقق معك."), style = MaterialTheme.typography.bodyMedium, color = p.soft) } }

/** Sur le téléphone relié : la TV attend une photo du cahier. */
@Composable fun PhoneShoot(q: Shoot) { val app = LocalApp.current; val s = LocalSettings.current; val p = LocalPalette.current; val scope = rememberCoroutineScope(); var busy by remember { mutableStateOf(false) }; var note by remember(q.id) { mutableStateOf<String?>(null) }; val bad = tr("Cette photo n'a pas pu être ouverte. Essaie encore.", "تعذر فتح الصورة. حاول مرة أخرى.")
    Panel(Modifier.fillMaxWidth(), p.tints[1]) { Text(tr("La télévision attend une photo de ton cahier.", "التلفاز ينتظر صورة كراسك."), style = MaterialTheme.typography.titleLarge); Fr(q.text, style = MaterialTheme.typography.titleLarge.copy(fontFamily = Andika)); if (busy) CircularProgressIndicator(); note?.let { Text(it, color = p.review) }
        CameraButtons(!busy) { f -> scope.launch { busy = true; note = null; when (val o = app.notebook.analyse(f, q.text, q.before)) { is NotebookReader.Outcome.Again -> { note = if (s.lang == tn.monfrancais.intelligent.data.Lang.AR) o.why.ar else o.why.fr; note += "" }; NotebookReader.Outcome.Unreadable -> note = bad
            is NotebookReader.Outcome.Done -> { val jpg = ByteArrayOutputStream().also { o.page.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, it) }.toByteArray(); app.companion.answerPage(q, PageLook(q.id, report = o.report, canRead = o.canRead), jpg.takeIf { it.size < 300_000 }) } }; busy = false } } } }
