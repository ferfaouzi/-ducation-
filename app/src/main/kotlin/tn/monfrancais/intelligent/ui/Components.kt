package tn.monfrancais.intelligent.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import tn.monfrancais.intelligent.data.Help
import tn.monfrancais.intelligent.data.Translation
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

private object Images { val cache = object : LruCache<String, ImageBitmap>(24 * 1024) { override fun sizeOf(k: String, v: ImageBitmap) = v.width * v.height * 4 / 1024 } }

/** Image du contenu (« 1f408 ») ou drapeau (« flag:tn »). */
@Composable fun Pic(id: String?, description: String?, modifier: Modifier = Modifier, scale: ContentScale = ContentScale.Fit) {
    if (id == null) return; val ctx = LocalContext.current
    // key : sans lui, l'ancienne image resterait affichée quand l'identifiant change au même endroit.
    val bmp by key(id) { produceState(Images.cache.get(id), id) { if (value == null) value = withContext(Dispatchers.IO) { runCatching { ctx.assets.open(if (id.startsWith("flag:")) "flags/${id.drop(5)}.webp" else "img/$id.webp").use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull()?.also { Images.cache.put(id, it) } } } }
    val sem = if (description == null) Modifier.clearAndSetSemantics { } else Modifier.semantics { contentDescription = description; role = Role.Image }
    bmp?.let { Image(it, null, modifier.then(sem), contentScale = scale) } ?: Box(modifier.then(sem))
}

/** Donne le focus à l'arrivée sur l'écran : sur TV, il y a toujours un élément sélectionné. */
@Composable fun Modifier.startFocus(key: Any? = Unit): Modifier { val fr = remember { FocusRequester() }; LaunchedEffect(key) { repeat(6) { if (runCatching { fr.requestFocus() }.getOrDefault(false)) return@LaunchedEffect; delay(40) } }; return this.focusRequester(fr) }

/** Élément sélectionnable de toute l'application : même focus au doigt, à la télécommande et au clavier. */
@Composable fun Tile(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = LocalPalette.current.surface, contentColor: Color = LocalPalette.current.ink, radius: Dp = 18.dp, border: Color? = null, padding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp), align: Alignment = Alignment.Center, onFocus: (() -> Unit)? = null, label: String? = null, content: @Composable BoxScope.() -> Unit) {
    val p = LocalPalette.current; val src = remember { MutableInteractionSource() }; val focused by src.collectIsFocusedAsState(); val still = LocalSettings.current.reduceMotion; val shape = RoundedCornerShape(radius)
    val scale by animateFloatAsState(if (focused && !still) 1.035f else 1f, tween(130), label = "focus"); if (onFocus != null) LaunchedEffect(focused) { if (focused) onFocus() }
    Box(modifier.graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f).defaultMinSize(minHeight = if (LocalTv.current) 44.dp else 52.dp, minWidth = 39.dp).clip(shape).background(if (enabled) color else color.copy(alpha = .45f))
        .border(if (focused) 5.dp else 1.5.dp, if (focused) p.focus else border ?: if (p.id == "contraste") p.ink else if (color == p.surface && LocalOnPaper.current) p.soft.copy(alpha = .4f) else Color.Transparent, shape)
        .clickable(src, ripple(), enabled, role = Role.Button, onClick = onClick).then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier).padding(padding), contentAlignment = align) { CompositionLocalProvider(LocalContentColor provides if (enabled) contentColor else contentColor.copy(alpha = .6f), LocalInTile provides true) { content() } }
}
@Composable fun Btn(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: Ic? = null, primary: Boolean = false, enabled: Boolean = true) { val p = LocalPalette.current
    Tile(onClick, modifier, enabled, if (primary) p.primary else p.surface, if (primary) p.onPrimary else p.ink, 26.dp, if (primary) null else p.soft.copy(alpha = .45f)) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { icon?.let { Glyph(it, 24.dp) }; Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) } } }
@Composable fun IconBtn(icon: Ic, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = LocalPalette.current.surface, tint: Color = LocalPalette.current.ink, size: Dp = 56.dp, enabled: Boolean = true) = Tile(onClick, modifier.size(size), enabled, color, tint, size / 2, LocalPalette.current.soft.copy(alpha = .45f), PaddingValues(0.dp), label = label) { Glyph(icon, size * .46f) }

/** Texte arabe : toujours de droite à gauche, quelle que soit la langue de l'écran. */
@Composable fun Ar(text: String?, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.titleMedium, color: Color = LocalPalette.current.soft, align: TextAlign = TextAlign.Center) { if (!text.isNullOrBlank()) Text(text, modifier, color, style = style.copy(fontFamily = Baloo, textDirection = TextDirection.Rtl), textAlign = align) }
/** Texte français : toujours de gauche à droite. */
@Composable fun Fr(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.bodyLarge, color: Color = LocalContentColor.current, align: TextAlign = TextAlign.Center) { val shown = LocalTexts.current; val st = style.copy(textDirection = TextDirection.Ltr); if (shown == null) { Text(text, modifier, color, style = st, textAlign = align); return }
    Known(text); val tile = LocalInTile.current; val set = LocalSettings.current; val lib = LocalApp.current.content.library.collectAsState().value
    if (!tile && set.mode == Translation.FULL && set.help != Help.NONE && lib != null && text.length <= 110 && text.count { it == ' ' } >= 2 && ' ' in text.trim()) { Interlinear(text, modifier, st, color); return }
    if (tile || lib == null || LocalTv.current) { Text(text, modifier, color, style = st, textAlign = align); return }
    // Au doigt : toucher un mot ouvre sa fiche.
    val layout = remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }; Text(text, modifier.pointerInput(text, lib) { detectTapGestures { o -> layout.value?.getOffsetForPosition(o)?.let { i -> lib.glossary.read(text).find { i >= it.start && i <= it.end && it.sense != null }?.let { shown.touched = text to it.sense!!; shown.open = true } } } }, color, style = st, textAlign = align, onTextLayout = { layout.value = it }) }

/** « 6 / 26 » : l'ordre reste le même dans un texte arabe. */
fun ratio(a: Any, b: Any) = "\u2066$a / $b\u2069"

/** Étoile à huit branches des zelliges tunisiens : marque de l'application, sert à compter les étapes. */
fun DrawScope.zellige(center: Offset, r: Float, color: Color, stroke: Float? = null) { for (a in 0..1) { val path = Path(); for (k in 0..3) { val t = Math.toRadians(45.0 * a + 45 + 90 * k); val o = Offset(center.x + r * cos(t).toFloat(), center.y + r * sin(t).toFloat()); if (k == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }; path.close(); if (stroke == null) drawPath(path, color) else drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(stroke)) } }
@Composable fun StepTiles(current: Int, total: Int, modifier: Modifier = Modifier) { val p = LocalPalette.current; val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl; val d = tr("Étape ${minOf(current + 1, total)} sur $total", "الخطوة ${minOf(current + 1, total)} من $total")
    Canvas(modifier.height(26.dp).semantics { contentDescription = d }) { val step = minOf(size.width / total, 30.dp.toPx()); val r = minOf(step * .46f, 12.dp.toPx()); val x0 = (size.width - step * total) / 2
        for (i in 0 until total) { val k = if (rtl) total - 1 - i else i; val c = Offset(x0 + step * (k + .5f), size.height / 2); when { i < current -> zellige(c, r, p.primary); i == current -> { zellige(c, r * 1.15f, p.accent); zellige(c, r * 1.15f, p.ink, 1.5.dp.toPx()) }; else -> zellige(c, r * .8f, p.soft.copy(alpha = .35f)) } } } }
@Composable fun Stars(n: Int, size: Dp = 26.dp, max: Int = 3) { val p = LocalPalette.current; val d = tr("$n étoiles sur $max", "$n نجوم من $max"); Row(Modifier.semantics { contentDescription = d }, horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(max) { i -> Canvas(Modifier.size(size)) { if (i < n) zellige(center, this.size.minDimension * .48f, p.accent); zellige(center, this.size.minDimension * .48f, if (i < n) p.ink else p.soft.copy(alpha = .5f), 1.5.dp.toPx()) } } } }

/** Défilement utilisable à la télécommande : quand il n'y a plus rien à sélectionner plus bas ou plus haut, la page défile. */
/** Champ de saisie. À la télécommande : les flèches Haut et Bas en sortent toujours, OK ouvre le clavier (le champ n'est modifiable qu'à ce moment, pour qu'il ne s'ouvre pas au passage). */
@Composable fun Field(value: String, set: (String) -> Unit, label: String, modifier: Modifier = Modifier.fillMaxWidth(), minLines: Int = 1, ime: ImeAction = ImeAction.Default, onSearch: (() -> Unit)? = null) { val tv = LocalTv.current; val focus = LocalFocusManager.current; val board = LocalSoftwareKeyboardController.current; var editing by remember { mutableStateOf(!tv) }
    val keys = if (!tv) Modifier else Modifier.onFocusChanged { if (!it.hasFocus) editing = false }.onPreviewKeyEvent { e -> when (e.key) {
        Key.DirectionDown -> e.type == KeyEventType.KeyDown && focus.moveFocus(FocusDirection.Down)
        Key.DirectionUp -> e.type == KeyEventType.KeyDown && focus.moveFocus(FocusDirection.Up)
        Key.DirectionCenter -> { if (e.type == KeyEventType.KeyUp) { editing = true; board?.show() }; true }
        else -> false } }
    OutlinedTextField(value, set, modifier.then(keys), label = { Text(label) }, singleLine = minLines == 1, minLines = minLines, readOnly = !editing, keyboardOptions = KeyboardOptions(imeAction = ime), keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke(); board?.hide() })) }

@Composable fun Modifier.dpadScroll(state: ScrollState, enabled: Boolean = true): Modifier { val focus = androidx.compose.ui.platform.LocalFocusManager.current; val scope = rememberCoroutineScope(); val step = with(androidx.compose.ui.platform.LocalDensity.current) { 180.dp.toPx() }; var inside by remember { mutableStateOf(false) }
    return onKeyEvent { e -> if (e.type != KeyEventType.KeyDown) return@onKeyEvent false; when (e.key) { Key.DirectionDown -> { if (!focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)) scope.launch { state.animateScrollBy(step) } else if (!inside) scope.launch { state.animateScrollTo(state.maxValue) }; true }; Key.DirectionUp -> { if (!focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Up)) scope.launch { state.animateScrollBy(-step) }; true }; else -> false } }
        .onFocusChanged { inside = it.hasFocus }.verticalScroll(state, enabled) }

/** Cadre des écrans : zone de sécurité TV, titre, retour toujours visible. */
@Composable fun Screen(title: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier, scroll: Boolean = true, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    val paper = LocalOnPaper.current; val sheet = remember(paper) { if (paper) Sheet() else null }
    val state = rememberScrollState(); var frame by remember { mutableStateOf<androidx.compose.ui.layout.LayoutCoordinates?>(null) }; val p = LocalPalette.current; val tv = LocalTv.current; if (onBack != null) BackHandler(onBack = onBack); val parent = LocalTexts.current; val texts = remember { ShownTexts() }; val help = LocalHelpButton.current
    CompositionLocalProvider(LocalTexts provides if (help) texts else parent, LocalSheet provides sheet) { Column(modifier.fillMaxSize().then(if (help) Modifier.onPreviewKeyEvent { e -> if (e.key in HELP_KEYS) { if (e.type == KeyEventType.KeyUp) { texts.touched = null; texts.open = true }; true } else false } else Modifier).onGloballyPositioned { frame = it }.background(p.bg).then(if (sheet != null) Modifier.drawBehind { val f = frame; val c = sheet.content; state.value; sheet(sheet.em.toPx(), if (f != null && c != null && f.isAttached && c.isAttached) f.localPositionOf(c, Offset.Zero).y else 0f, p.dark, p.bg) }.then(if (LocalWide.current) Modifier else Modifier.padding(start = 14.dp)) else if (p.pattern) Modifier.drawBehind { val r = 46.dp.toPx(); val rtl = layoutDirection == LayoutDirection.Rtl; for (i in 0..3) for (j in 0..(3 - i)) zellige(Offset(if (rtl) i * r * 1.9f else size.width - i * r * 1.9f, size.height - j * r * 1.9f), r, p.primary.copy(alpha = .055f)) } else Modifier)
        .then(if (tv) Modifier.padding(horizontal = 48.dp, vertical = 26.dp) else Modifier.safeDrawingPadding().padding(horizontal = 16.dp, vertical = 10.dp))) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) { if (onBack != null) IconBtn(Ic.BACK, tr("Retour", "رجوع"), onBack); Column(Modifier.weight(1f)) { Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis); subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.soft) } }; actions(); if (help) UnderstandButton(texts) }
        Column(Modifier.weight(1f).fillMaxWidth().then(if (scroll) Modifier.dpadScroll(state).padding(6.dp) else Modifier).then(if (sheet != null) Modifier.onGloballyPositioned { sheet.content = it } else Modifier), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
    if (help) UnderstandDialog(texts) }
}
/** Touches de la télécommande qui ouvrent « أفهم » : bouton bleu, INFO ou AIDE. */
private val HELP_KEYS = setOf(Key.ProgramBlue, Key.Info, Key.Help)
/** Faux dans la fiche d'un mot elle-même. */
val LocalHelpButton = compositionLocalOf { true }
@Composable fun Panel(modifier: Modifier = Modifier, color: Color = LocalPalette.current.surface, content: @Composable ColumnScope.() -> Unit) = Column(modifier.clip(RoundedCornerShape(20.dp)).background(color).then(LocalPalette.current.let { if (it.id == "contraste") Modifier.border(1.5.dp, it.ink, RoundedCornerShape(20.dp)) else if (color == it.surface && LocalOnPaper.current) Modifier.border(1.5.dp, it.soft.copy(alpha = .4f), RoundedCornerShape(20.dp)) else Modifier }).padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
@Composable fun Chip(text: String, color: Color = LocalPalette.current.tints[0], ink: Color = LocalPalette.current.ink) = Text(text, Modifier.clip(CircleShape).background(color).padding(horizontal = 12.dp, vertical = 4.dp), color = ink, style = MaterialTheme.typography.bodyMedium)
@Composable fun Ask(title: String, text: String, yes: String, no: String, onYes: () -> Unit, onNo: () -> Unit) = Dialog(onNo) { Panel(Modifier.widthIn(max = 520.dp)) { Text(title, style = MaterialTheme.typography.headlineMedium); Text(text); FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Btn(no, onNo, Modifier.startFocus()); Btn(yes, onYes, primary = true) } } }
@Composable fun <T> Picker(options: List<Pair<T, String>>, value: T, onPick: (T) -> Unit) { val p = LocalPalette.current; FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { options.forEach { (v, l) -> val on = v == value; Tile({ onPick(v) }, Modifier.semantics { selected = on }, color = if (on) p.primary else p.surface, contentColor = if (on) p.onPrimary else p.ink, border = p.soft.copy(alpha = .45f)) { Text((if (on) "✓ " else "") + l, style = MaterialTheme.typography.titleMedium) } } } }
@Composable fun Toggle(label: String, on: Boolean, detail: String? = null, onChange: (Boolean) -> Unit) { val p = LocalPalette.current; Tile({ onChange(!on) }, Modifier.fillMaxWidth().semantics { toggleableState = if (on) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }, align = Alignment.CenterStart) { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(label, style = MaterialTheme.typography.titleMedium); detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.soft) } }; Text(if (on) tr("Oui", "نعم") else tr("Non", "لا"), Modifier.clip(CircleShape).background(if (on) p.primary else p.tints[0]).padding(horizontal = 16.dp, vertical = 6.dp), color = if (on) p.onPrimary else p.ink, style = MaterialTheme.typography.titleMedium) } } }
@Composable fun Bar(fraction: Float, modifier: Modifier = Modifier, color: Color = LocalPalette.current.primary) { val p = LocalPalette.current; Box(modifier.height(12.dp).clip(CircleShape).background(p.soft.copy(alpha = .22f))) { Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).clip(CircleShape).background(color)) } }

/** Clavier à l'écran avec les lettres accentuées, utilisable à la télécommande. */
@Composable fun Keyboard(onKey: (Char) -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier, letters: List<Char>? = null, digits: Boolean = false, focusFirst: Boolean = true) {
    val rows = when { digits -> listOf("123", "456", "789", "0"); letters != null -> letters.joinToString("").chunked(8); LocalWide.current || LocalTv.current -> listOf("azertyuiop", "qsdfghjklm", "wxcvbn'-éè", "êàùçôîâûëï", "œ ") ; else -> listOf("azertyui", "opqsdfgh", "jklmwxcv", "bnéèêàùç", "ôîâûëœ'-", "ï ") }; val wide = LocalWide.current || LocalTv.current; val h = if (LocalTv.current) 44.dp else if (wide) 52.dp else 48.dp; val kw = if (wide) 44.dp else 39.dp; val gap = if (wide) 6.dp else 4.dp; val p = LocalPalette.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), horizontalAlignment = Alignment.CenterHorizontally) { rows.forEachIndexed { i, r -> Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        r.forEachIndexed { j, ch -> Tile({ onKey(ch) }, (if (digits) Modifier.size(64.dp, h) else if (ch == ' ') Modifier.size(180.dp, h) else Modifier.size(kw, h)).then(if (focusFirst && i == 0 && j == 0) Modifier.startFocus() else Modifier), padding = PaddingValues(0.dp), radius = 12.dp, label = if (ch == ' ') "espace" else ch.toString()) { Text(if (ch == ' ') "␣" else ch.toString(), style = MaterialTheme.typography.titleLarge.copy(fontFamily = Andika)) } }
        if (i == rows.lastIndex) Tile(onDelete, Modifier.size(64.dp, h), color = p.tints[1], padding = PaddingValues(0.dp), radius = 12.dp, label = tr("Effacer", "حذف")) { Glyph(Ic.DELETE, 24.dp) } } } } }
}
