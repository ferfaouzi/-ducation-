package tn.monfrancais.intelligent.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import tn.monfrancais.domain.Gesture
import tn.monfrancais.domain.Mood
import kotlin.math.PI
import kotlin.math.sin

/** Couleurs et traits d'un personnage dessiné. */
private data class Look(val skin: Color, val hair: Color, val top: Color, val top2: Color, val child: Boolean = false, val long: Boolean = false, val glasses: Boolean = false)
private val Looks = mapOf("lina" to Look(Color(0xFFE9B58C), Color(0xFF3B2417), Color(0xFF1F8A8A), Color(0xFFF6EEDC), long = true), "alex" to Look(Color(0xFFDDA57A), Color(0xFF2A1C14), Color(0xFF2F5D9B), Color(0xFFF7F3E8), glasses = true), "ami" to Look(Color(0xFFEBB98F), Color(0xFF4A2C18), Color(0xFFE0A21B), Color(0xFFFFF4D6), child = true))
private val Line = Color(0xFF3A2620)

/** Professeur dessiné à la volée, sans vidéo : la bouche suit la voix, le bras montre le tableau. [mouth] va de 0 à 1. */
@Composable fun TeacherFigure(id: String, mouth: Float, mood: Mood, asked: Gesture, moving: Boolean, description: String, modifier: Modifier = Modifier, round: Boolean = false) {
    var blink by remember { mutableStateOf(false) }; if (moving) LaunchedEffect(Unit) { while (true) { delay((2600..4800).random().toLong()); blink = true; delay(130); blink = false } }
    // Un salut ou un bravo dure moins de trois secondes, puis le bras se repose.
    var gesture by remember(asked) { mutableStateOf(asked) }; if (moving && (asked == Gesture.WAVE || asked == Gesture.CLAP)) LaunchedEffect(asked) { delay(2700); gesture = Gesture.NONE }
    // Le temps n'est lu que dans le dessin, et par pas : une TV box modeste ne redessine pas tout 60 fois par seconde.
    val time = remember { mutableFloatStateOf(.25f) }; val lively = gesture == Gesture.WAVE || gesture == Gesture.CLAP
    if (moving) LaunchedEffect(lively) { while (true) { delay(if (lively) 40 else 120); time.floatValue = (android.os.SystemClock.uptimeMillis() % 1800) / 1800f } }
    val open by animateFloatAsState(mouth, tween(if (moving) 60 else 0), label = "bouche"); val spec = tween<Offset>(if (moving) 380 else 0)
    val (l, r) = when (gesture) { Gesture.NONE -> Offset(24f, 142f) to Offset(76f, 142f); Gesture.WAVE -> Offset(24f, 142f) to Offset(90f, 52f); Gesture.POINT -> Offset(24f, 142f) to Offset(97f, 76f); Gesture.EAR -> Offset(24f, 142f) to Offset(80f, 56f); Gesture.CLAP -> Offset(44f, 112f) to Offset(56f, 112f); Gesture.OPEN -> Offset(6f, 104f) to Offset(94f, 104f) }
    val lh by animateOffsetAsState(l, spec, label = "main gauche"); val rh by animateOffsetAsState(r, spec, label = "main droite")
    Canvas(modifier.semantics { contentDescription = description }) {
        val t = time.floatValue; val wave = if (moving) sin(t * 4 * PI).toFloat() else 0f
        val s = minOf(size.width / 104f, size.height / 164f); val flip = layoutDirection == LayoutDirection.Rtl
        withTransform({ if (flip) scale(-1f, 1f); translate((size.width - 104f * s) / 2 + 2 * s, size.height - 162f * s); scale(s, s, Offset.Zero) }) {
            drawOval(Color.Black.copy(alpha = .16f), Offset(12f, 154f), Size(76f, 8f)); val breathe = if (moving) sin(t * 2 * PI).toFloat() * .5f else 0f
            val eyes = if (blink) .12f else 1f; val rr = if (gesture == Gesture.WAVE) rh + Offset(wave * 5f, 0f) else rh; val c = if (gesture == Gesture.CLAP) wave * 4f else 0f
            when (id) { "prof" -> owl(open, mood, eyes, gesture, lh, rr, breathe, c); "smart" -> robot(open, mood, eyes, lh + Offset(-c, 0f), rr + Offset(c, 0f), breathe); else -> person(Looks[id] ?: Looks.getValue("lina"), open, mood, eyes, lh + Offset(-c, 0f), rr + Offset(c, 0f), breathe, gesture, round) }
        }
    }
}
private fun path(f: Path.() -> Unit) = Path().apply(f)
private fun DrawScope.arm(from: Offset, to: Offset, sleeve: Color, hand: Color, out: Float, w: Float = 11f) { val mid = Offset((from.x + to.x) / 2 + out, (from.y + to.y) / 2 + 9f); val p = path { moveTo(from.x, from.y); quadraticTo(mid.x, mid.y, to.x, to.y) }; drawPath(p, sleeve, style = Stroke(w, cap = StrokeCap.Round)); drawCircle(hand, w * .55f, to) }
private fun DrawScope.stick(h: Offset) { drawLine(Color(0xFF8A5A33), h, h + Offset(12f, -20f), 2.4f, StrokeCap.Round); drawCircle(Color(0xFFD9480F), 2f, h + Offset(12f, -20f)) }
private fun DrawScope.mouth(c: Offset, open: Float, mood: Mood, round: Boolean, w: Float = 8f) {
    if (open > .12f) { val mw = if (round) w * .75f else w * (1.1f - .15f * open); val mh = 2f + 7.5f * open; drawOval(Color(0xFF7A2630), Offset(c.x - mw, c.y - mh * .4f), Size(mw * 2, mh)); if (open > .45f) drawOval(Color(0xFFE58A8A), Offset(c.x - mw * .55f, c.y - mh * .4f + mh * .58f), Size(mw * 1.1f, mh * .4f)); if (open > .3f && !round) drawRoundRect(Color.White, Offset(c.x - mw * .6f, c.y - mh * .36f), Size(mw * 1.2f, 1.6f), CornerRadius(.8f)) }
    else drawPath(path { val d = when (mood) { Mood.CHEER -> 6f; Mood.SMILE -> 4.5f; Mood.CARE -> 3f; Mood.THINK -> .6f; Mood.NEUTRAL -> 1.8f }; moveTo(c.x - w, c.y); quadraticTo(c.x, c.y + d * 1.7f, c.x + w, if (mood == Mood.THINK) c.y - 1.5f else c.y) }, Color(0xFF8E3038), style = Stroke(2f, cap = StrokeCap.Round)) }
private fun DrawScope.eye(c: Offset, k: Float, mood: Mood) { if (mood == Mood.CHEER && k == 1f) { drawPath(path { moveTo(c.x - 3.6f, c.y + 1f); quadraticTo(c.x, c.y - 5f, c.x + 3.6f, c.y + 1f) }, Line, style = Stroke(1.9f, cap = StrokeCap.Round)); return }
    drawOval(Color.White, Offset(c.x - 4.2f, c.y - 4.6f * k), Size(8.4f, 9.2f * k)); val look = if (mood == Mood.THINK) Offset(1f, -1.3f) else Offset(.5f, 0f); drawOval(Line, Offset(c.x - 2.5f + look.x, c.y - 3f * k + look.y * k), Size(5f, 6f * k)); if (k > .5f) drawCircle(Color.White, .95f, c + look + Offset(1f, -1.3f)) }
private fun DrawScope.brows(l: Offset, r: Offset, mood: Mood, color: Color) { val up = when (mood) { Mood.CHEER -> 2f; Mood.THINK -> 1f; else -> 0f }; val tilt = if (mood == Mood.CARE) 1.6f else 0f
    drawPath(path { moveTo(l.x - 4.5f, l.y - up + tilt); quadraticTo(l.x, l.y - 2.6f - up, l.x + 4.5f, l.y - up - tilt) }, color, style = Stroke(1.9f, cap = StrokeCap.Round)); val k = if (mood == Mood.THINK) 2.4f else 0f; drawPath(path { moveTo(r.x - 4.5f, r.y - up - tilt - k); quadraticTo(r.x, r.y - 2.6f - up - k, r.x + 4.5f, r.y - up + tilt - k) }, color, style = Stroke(1.9f, cap = StrokeCap.Round)) }

private fun DrawScope.person(k: Look, open: Float, mood: Mood, eyes: Float, lh: Offset, rh: Offset, b: Float, g: Gesture, round: Boolean) {
    val head = Offset(50f, 47f + b); val R = if (k.child) 27f else 24f; val darker = Color(k.top.red * .82f, k.top.green * .82f, k.top.blue * .82f)
    if (k.long) drawPath(path { moveTo(24f, 40f + b); cubicTo(20f, 8f + b, 80f, 8f + b, 76f, 40f + b); cubicTo(80f, 62f, 80f, 78f, 72f, 88f); lineTo(28f, 88f); cubicTo(20f, 78f, 20f, 62f, 24f, 40f + b); close() }, k.hair)
    drawRoundRect(darker, Offset(33f, 140f), Size(34f, 17f), CornerRadius(4f))
    drawPath(path { moveTo(24f, 98f); cubicTo(28f, 85f, 72f, 85f, 76f, 98f); lineTo(79f, 148f); quadraticTo(50f, 155f, 21f, 148f); close() }, k.top)
    drawRoundRect(k.skin, Offset(43f, 66f), Size(14f, 21f), CornerRadius(6f)); drawOval(Color.Black.copy(alpha = .1f), Offset(43f, 71f), Size(14f, 6f))
    drawPath(path { moveTo(38f, 86f); lineTo(50f, 101f); lineTo(62f, 86f); lineTo(57f, 82f); quadraticTo(50f, 89f, 43f, 82f); close() }, k.top2)
    if (k.glasses) { drawPath(path { moveTo(48f, 95f); lineTo(52f, 95f); lineTo(54f, 122f); lineTo(50f, 128f); lineTo(46f, 122f); close() }, Color(0xFFD9563B)) }
    if (k.child) { for (y in listOf(112f, 126f)) drawRect(k.top2.copy(alpha = .75f), Offset(23f, y), Size(54f, 5f)) }
    if (k.long) drawPath(path { moveTo(40f, 88f); quadraticTo(50f, 102f, 60f, 88f) }, Color(0xFFF2B632), style = Stroke(1.6f)) 
    // Tête
    drawCircle(k.skin, 5.5f, head + Offset(-R + 1f, 3f)); drawCircle(k.skin, 5.5f, head + Offset(R - 1f, 3f)); drawOval(k.skin, Offset(head.x - R, head.y - R), Size(R * 2, R * 2 + 4f))
    drawCircle(Color(0xFFE2725B).copy(alpha = .28f), 4.6f, head + Offset(-14f, 11f)); drawCircle(Color(0xFFE2725B).copy(alpha = .28f), 4.6f, head + Offset(14f, 11f))
    val y = head.y
    if (k.long) { drawPath(path { moveTo(25f, y + 2f); cubicTo(22f, y - 32f, 78f, y - 32f, 75f, y + 2f); cubicTo(72f, y - 9f, 66f, y - 15f, 58f, y - 17f); cubicTo(48f, y - 9f, 34f, y - 9f, 25f, y + 2f); close() }, k.hair); drawCircle(Color(0xFFF2B632), 2f, head + Offset(-R + 1f, 10f)); drawCircle(Color(0xFFF2B632), 2f, head + Offset(R - 1f, 10f)) }
    else if (k.child) { drawPath(path { moveTo(22f, y + 1f); cubicTo(18f, y - 36f, 82f, y - 38f, 78f, y + 1f); cubicTo(75f, y - 8f, 72f, y - 12f, 68f, y - 14f); lineTo(60f, y - 9f); lineTo(54f, y - 16f); lineTo(45f, y - 9f); lineTo(39f, y - 15f); cubicTo(30f, y - 12f, 25f, y - 7f, 22f, y + 1f); close() }, k.hair); drawPath(path { moveTo(50f, y - 27f); quadraticTo(56f, y - 37f, 62f, y - 33f) }, k.hair, style = Stroke(4f, cap = StrokeCap.Round)) }
    else { drawPath(path { moveTo(25f, y - 1f); cubicTo(22f, y - 32f, 78f, y - 33f, 75f, y - 1f); lineTo(73f, y - 8f); cubicTo(66f, y - 16f, 44f, y - 10f, 33f, y - 17f); quadraticTo(28f, y - 12f, 27f, y - 8f); close() }, k.hair) }
    eye(head + Offset(-9.5f, 0f), eyes, mood); eye(head + Offset(9.5f, 0f), eyes, mood); brows(head + Offset(-9.5f, -8f), head + Offset(9.5f, -8f), mood, k.hair)
    if (k.glasses) { val st = Stroke(1.7f); drawCircle(Color(0xFF26364D), 7.2f, head + Offset(-9.5f, 0f), style = st); drawCircle(Color(0xFF26364D), 7.2f, head + Offset(9.5f, 0f), style = st); drawLine(Color(0xFF26364D), head + Offset(-2.4f, 0f), head + Offset(2.4f, 0f), 1.7f) }
    drawPath(path { moveTo(49f, y + 5f); quadraticTo(51.5f, y + 9f, 48.5f, y + 9f) }, Color(0xFF9C5B3B), style = Stroke(1.4f, cap = StrokeCap.Round)); mouth(head + Offset(0f, 15f), open, mood, round)
    if (g == Gesture.POINT) stick(rh); arm(Offset(28f, 99f), lh, k.top, k.skin, -9f); arm(Offset(72f, 99f), rh, k.top, k.skin, if (g == Gesture.EAR) 16f else 9f)
}
private fun DrawScope.owl(open: Float, mood: Mood, eyes: Float, g: Gesture, lh: Offset, rh: Offset, b: Float, c: Float) { val body = Color(0xFF8A6242); val light = Color(0xFFE9CFA8); val gold = Color(0xFFF2B632)
    drawOval(body, Offset(18f, 62f), Size(64f, 90f)); drawOval(light, Offset(30f, 86f), Size(40f, 60f)); for (i in 0..2) for (j in 0..2) drawPath(path { val x = 37f + j * 11f + (i % 2) * 4f; val y = 100f + i * 13f; moveTo(x - 3f, y); quadraticTo(x, y + 5f, x + 3f, y) }, body.copy(alpha = .55f), style = Stroke(1.8f, cap = StrokeCap.Round))
    val y = 46f + b; drawPath(path { moveTo(20f, y - 26f); lineTo(38f, y - 20f); lineTo(24f, y - 2f); close(); moveTo(80f, y - 26f); lineTo(62f, y - 20f); lineTo(76f, y - 2f); close() }, body); drawOval(body, Offset(19f, y - 26f), Size(62f, 54f)); for (s in listOf(-13f, 13f)) { drawCircle(light, 14f, Offset(50f + s, y)); eye2(Offset(50f + s, y), eyes, mood) }
    val gap = 7f * open; drawPath(path { moveTo(44f, y + 8f); lineTo(56f, y + 8f); lineTo(50f, y + 15f); close() }, gold); if (gap > 1f) drawPath(path { moveTo(45.5f, y + 11f); lineTo(54.5f, y + 11f); lineTo(50f, y + 13f + gap); close() }, Color(0xFFC98512))
    drawRect(Color(0xFF26364D), Offset(30f, y - 31f), Size(40f, 7f)); drawPath(path { moveTo(50f, y - 44f); lineTo(80f, y - 32f); lineTo(50f, y - 22f); lineTo(20f, y - 32f); close() }, Color(0xFF26364D)); drawLine(gold, Offset(76f, y - 32f), Offset(78f, y - 18f), 1.8f); drawCircle(gold, 2.4f, Offset(78f, y - 17f))
    if (g == Gesture.POINT) stick(rh); arm(Offset(24f, 96f), lh + Offset(-c, -8f), Color(0xFF6E4B30), Color(0xFF6E4B30), -8f, 15f); arm(Offset(76f, 96f), rh + Offset(c, if (g == Gesture.POINT) 0f else -4f), Color(0xFF6E4B30), Color(0xFF6E4B30), 8f, 15f); for (x in listOf(38f, 62f)) drawLine(gold, Offset(x - 5f, 153f), Offset(x + 5f, 153f), 5f, StrokeCap.Round) }
private fun DrawScope.eye2(c: Offset, k: Float, mood: Mood) { if (mood == Mood.CHEER && k == 1f) drawPath(path { moveTo(c.x - 7f, c.y + 2f); quadraticTo(c.x, c.y - 9f, c.x + 7f, c.y + 2f) }, Line, style = Stroke(2.8f, cap = StrokeCap.Round)) else { drawOval(Color.White, Offset(c.x - 9f, c.y - 9f * k), Size(18f, 18f * k)); val o = if (mood == Mood.THINK) Offset(2f, -2f) else Offset(.8f, 0f); drawOval(Line, Offset(c.x - 5f + o.x, c.y - 5.5f * k + o.y * k), Size(10f, 11f * k)); if (k > .5f) drawCircle(Color.White, 1.9f, c + o + Offset(1.8f, -2.2f)) } }
private fun DrawScope.robot(open: Float, mood: Mood, eyes: Float, lh: Offset, rh: Offset, b: Float) { val m = Color(0xFFB9C8D8); val d = Color(0xFF5B7089); val glow = Color(0xFF7FE3E0); val y = 46f + b
    drawRoundRect(m, Offset(24f, 88f), Size(52f, 58f), CornerRadius(14f)); drawRoundRect(Color(0xFFEAF2FA), Offset(33f, 98f), Size(34f, 26f), CornerRadius(6f)); for (i in 0..2) drawCircle(listOf(Color(0xFFD9563B), Color(0xFFF2B632), Color(0xFF2E8B6F))[i], 3.4f, Offset(40f + i * 10f, 111f)); drawRect(d, Offset(44f, 76f), Size(12f, 13f))
    drawLine(d, Offset(50f, y - 27f), Offset(50f, y - 37f), 2.6f); drawCircle(Color(0xFFF2B632), 4f, Offset(50f, y - 39f)); drawRoundRect(m, Offset(20f, y - 27f), Size(60f, 56f), CornerRadius(16f)); drawRoundRect(Color(0xFF1C2B3D), Offset(26f, y - 18f), Size(48f, 40f), CornerRadius(11f))
    for (x in listOf(-11f, 11f)) if (mood == Mood.CHEER) drawPath(path { moveTo(50f + x - 5f, y - 1f); quadraticTo(50f + x, y - 9f, 50f + x + 5f, y - 1f) }, glow, style = Stroke(2.8f, cap = StrokeCap.Round)) else drawOval(glow, Offset(50f + x - 4.4f, y - 3f - 5.4f * eyes), Size(8.8f, 10.8f * eyes))
    if (open > .12f) drawRoundRect(glow, Offset(41f, y + 12f - 4f * open), Size(18f, 2f + 8f * open), CornerRadius(3f)) else drawPath(path { moveTo(42f, y + 11f); quadraticTo(50f, y + if (mood == Mood.THINK) 11f else 17f, 58f, y + 11f) }, glow, style = Stroke(2.4f, cap = StrokeCap.Round))
    arm(Offset(26f, 98f), lh, d, m, -9f, 9f); arm(Offset(74f, 98f), rh, d, m, 9f, 9f); for (x in listOf(38f, 62f)) drawRoundRect(d, Offset(x - 8f, 146f), Size(16f, 10f), CornerRadius(4f)) }
