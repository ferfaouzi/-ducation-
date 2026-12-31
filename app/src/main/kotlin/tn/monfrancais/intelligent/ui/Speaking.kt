package tn.monfrancais.intelligent.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.audio.*
import tn.monfrancais.intelligent.data.Lang

/** Micro réutilisable : autorisation, écoute, analyse, puis [onOutcome]. */
/** [busy] : la réponse précédente n'est pas encore rendue, même si l'écoute est finie. */
class MicState(val phase: CoachPhase, val level: Float, val start: () -> Unit, val stop: () -> Unit, val busy: Boolean = false)
@Composable fun rememberMic(expected: String?, ar: String? = null, onOutcome: suspend (SpeechOutcome) -> Unit): MicState {
    val app = LocalApp.current; val scope = rememberCoroutineScope(); var mine by remember { mutableStateOf(false) }; val phase by app.coach.phase.collectAsState(); val level by app.coach.level.collectAsState(); val cb by rememberUpdatedState(onOutcome); val exp by rememberUpdatedState(expected)
    fun go() { if (mine) return; mine = true; scope.launch { try { app.speaker.stop(); cb(app.coach.listen(exp, ar)) } finally { mine = false } } }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) go() else scope.launch { cb(SpeechOutcome.NoPermission) } }
    DisposableEffect(Unit) { onDispose { if (mine) app.coach.stop() } }
    return MicState(if (mine) phase else CoachPhase.IDLE, level, { if (app.companion.tvConnected || app.mic.hasPermission()) go() else ask.launch(Manifest.permission.RECORD_AUDIO) }, { app.coach.stop() }, mine)
}

/** Gros bouton micro : l'anneau suit la voix, et le texte dit toujours ce qui se passe. */
@Composable fun MicButton(mic: MicState, modifier: Modifier = Modifier, focus: Boolean = false) {
    val p = LocalPalette.current; val listening = mic.phase == CoachPhase.LISTENING; val busy = mic.phase == CoachPhase.ANALYSING; val ring by animateFloatAsState(if (listening) (mic.level * 9f).coerceIn(.05f, 1f) else 0f, label = "voix"); val label = when { listening -> tr("J'écoute. Appuie pour finir.", "أنا أسمع. اضغط للإنهاء."); busy -> tr("Je réfléchis…", "أفكر…"); else -> tr("Je parle", "أتكلم") }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp).drawRing(ring, p.accent)) { Tile({ if (listening) mic.stop() else if (!busy) mic.start() }, Modifier.size(80.dp).then(if (focus) Modifier.startFocus() else Modifier), color = if (listening) p.review else p.primary, contentColor = if (listening) p.bg else p.onPrimary, radius = 40.dp, padding = PaddingValues(0.dp), label = label) { if (busy) CircularProgressIndicator(Modifier.size(34.dp), color = p.onPrimary) else Glyph(if (listening) Ic.STOP else Ic.MIC, 36.dp) } }
        Text(label, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium) }
}
private fun Modifier.drawRing(v: Float, c: Color) = drawBehind { if (v > 0f) { drawCircle(c.copy(alpha = .3f), (40 + 12 * v).dp.toPx()); drawCircle(c, (40 + 12 * v).dp.toPx(), style = Stroke(3.dp.toPx())) } }

/** Résultat d'une prise de parole, sans note chiffrée ni diagnostic. */
@Composable fun SpeechFeedback(r: PronunciationResult, audio: FloatArray?, onRetry: () -> Unit) {
    val app = LocalApp.current; val p = LocalPalette.current; val scope = rememberCoroutineScope(); val s = LocalSettings.current
    val (msg, ar, tn) = when (r.verdict) {
        Verdict.SUCCESS -> Triple("Bravo, tu progresses !", "ممتاز! أنت تتقدم.", "ممتاز، تقدمت.")
        Verdict.CLOSE -> Triple(if (r.hints.isNotEmpty()) "Concentre-toi sur ce son." else "Essayons plus lentement.", if (r.hints.isNotEmpty()) "ركز على هذا الصوت." else "لنحاول ببطء.", if (r.hints.isNotEmpty()) "ركّز على الصوت هذا." else "باهي، نعاودو مرة أخرى.")
        Verdict.UNSURE -> Triple("Je ne suis pas certain de ce son, écoutons-le ensemble.", "لست متأكدا من هذا الصوت، لنسمعه معا.", "اسمع مليح وعاود.")
        Verdict.NO_SPEECH -> Triple("Le micro n'a pas bien entendu, réessaie.", "الميكروفون لم يسمع جيدا، أعد المحاولة.", "ما فهمتش الصوت مليح، عاود قريب للميكرو.")
    }
    LaunchedEffect(r) { if (s.autoRead) { app.speaker.say(msg); if (r.verdict != Verdict.SUCCESS) app.speaker.say(r.expected, .75f) } }
    val tone = when (r.verdict) { Verdict.SUCCESS -> p.good; Verdict.CLOSE -> p.review; else -> p.model }
    Panel(Modifier.fillMaxWidth().border(2.dp, tone, RoundedCornerShape(20.dp)).semantics { liveRegion = LiveRegionMode.Polite }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) { Glyph(when (r.verdict) { Verdict.SUCCESS -> Ic.CHECK; Verdict.CLOSE -> Ic.RETRY; else -> Ic.EAR }, 28.dp, tone); Column { Text(tr(msg, ar), style = MaterialTheme.typography.titleLarge); if (s.lang == Lang.FR) Ar(aid(ar, tn)) } }
        if (r.verdict == Verdict.SUCCESS || r.verdict == Verdict.CLOSE) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { r.words.forEach { w -> val c = when (w.status) { WordStatus.OK -> p.good; WordStatus.REVIEW -> p.review; WordStatus.NOT_HEARD -> p.model }; val d = when (w.status) { WordStatus.OK -> tr("reconnu", "مفهوم"); WordStatus.REVIEW -> tr("à revoir", "للمراجعة"); WordStatus.NOT_HEARD -> tr("pas entendu", "غير مسموع") }
            Column(Modifier.clip(RoundedCornerShape(12.dp)).border(2.dp, c, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Fr(w.text, style = MaterialTheme.typography.titleLarge.copy(fontFamily = Andika)); Row(verticalAlignment = Alignment.CenterVertically) { Glyph(when (w.status) { WordStatus.OK -> Ic.CHECK; WordStatus.REVIEW -> Ic.RETRY; else -> Ic.EAR }, 16.dp, c); Text(" $d", style = MaterialTheme.typography.bodyMedium, color = c) } } } }
        r.hints.firstOrNull()?.let { h -> val snd = app.content.base.sounds.find { it.id == h.expected }; Text(tr("Dans « ${h.word} », j'ai peut-être entendu « ${h.heard} » au lieu de « ${h.expected} ».", "في «${h.word}» ربما سمعت «${h.heard}» بدل «${h.expected}»."), style = MaterialTheme.typography.bodyMedium); snd?.let { Text(tr(it.tipFr, it.tipAr), style = MaterialTheme.typography.titleMedium) } }
        if (r.recognized.isNotBlank()) Text(tr("Ce que j'ai compris : ", "ما فهمته: ") + r.recognized + "  ·  " + tr("Confiance : ", "الثقة: ") + when { r.confidence == null -> tr("non fournie", "غير متوفرة"); r.confidence!! > .75f -> tr("bonne", "جيدة"); r.confidence!! > .5f -> tr("moyenne", "متوسطة"); else -> tr("faible", "ضعيفة") }, style = MaterialTheme.typography.bodyMedium, color = p.soft)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Btn(tr("Modèle", "النموذج"), { app.speaker.play(r.expected) }, icon = Ic.SOUND); Btn(tr("Lentement", "ببطء"), { app.speaker.play(r.expected, .65f) }, icon = Ic.SLOW); if (audio != null) Btn(tr("Ma voix", "صوتي"), { app.speaker.stop(); scope.launch { app.speaker.playPcm(audio) } }, icon = Ic.PLAY); Btn(tr("Recommencer", "أعد"), onRetry, icon = Ic.RETRY) }
    }
}
/** Problème technique : on l'explique simplement et l'enfant peut continuer. */
@Composable fun SpeechProblem(o: SpeechOutcome, expected: String) {
    val app = LocalApp.current; val scope = rememberCoroutineScope()
    Panel(Modifier.fillMaxWidth()) { when (o) {
        is SpeechOutcome.NoPermission -> Text(tr("Le micro n'est pas autorisé. Un parent peut l'activer dans les réglages de l'appareil. Tu peux continuer sans micro.", "الميكروفون غير مسموح به. يمكن للولي تفعيله من إعدادات الجهاز. يمكنك المواصلة بدونه."))
        is SpeechOutcome.NoMicrophone -> Text(tr("Pas de micro sur cet appareil. Un téléphone peut servir de micro : Paramètres, puis Téléphone compagnon. Répète à voix haute et continue.", "لا يوجد ميكروفون في هذا الجهاز. يمكن استعمال الهاتف كميكروفون من الإعدادات. كرّر بصوت عال وواصل."))
        is SpeechOutcome.EngineMissing -> { Text(tr("Je ne peux pas analyser ta voix ici, mais tu peux t'écouter et comparer avec le modèle.", "لا يمكنني تحليل صوتك هنا، لكن يمكنك أن تسمع نفسك وتقارن مع النموذج.")); Text(o.reason, style = MaterialTheme.typography.bodyMedium, color = LocalPalette.current.soft); Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Btn(tr("Modèle", "النموذج"), { app.speaker.play(expected) }, icon = Ic.SOUND); if (o.audio != null) Btn(tr("Ma voix", "صوتي"), { scope.launch { app.speaker.playPcm(o.audio) } }, icon = Ic.PLAY) } }
        is SpeechOutcome.Error -> Text(tr("Petit problème de micro : ${o.message}. Réessaie ou continue.", "مشكلة صغيرة في الميكروفون. أعد المحاولة أو واصل.")); else -> Unit } }
}
/** Bloc complet « je parle » : bouton, retour, sauvegarde. */
@Composable fun SpeakBlock(vm: SessionViewModel?, expected: String, ar: String? = null, target: String? = null, focus: Boolean = false, onResult: (PronunciationResult) -> Unit = {}) {
    val app = LocalApp.current; val profile = LocalSettings.current.profileId; var result by remember(expected) { mutableStateOf<Pair<PronunciationResult, FloatArray?>?>(null) }; var problem by remember(expected) { mutableStateOf<SpeechOutcome?>(null) }
    val mic = rememberMic(expected, ar) { o -> result = null; problem = null
        when (o) { is SpeechOutcome.Heard -> { val r = PronunciationScorer.score(expected, o.recognition, durationMs = o.durationMs); result = r to o.audio; vm?.speech(r, target); app.keepRecording(profile, expected, o.audio); onResult(r) }; is SpeechOutcome.NoSpeech -> result = PronunciationScorer.noSpeech(expected) to null; else -> problem = o } }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) { MicButton(mic, focus = focus); result?.let { (r, a) -> SpeechFeedback(r, a) { mic.start() } }; problem?.let { SpeechProblem(it, expected) } }
}

/** Schéma pédagogique : lèvres de face et bouche de profil. Il montre la position conseillée, jamais celle de l'enfant. */
@Composable fun MouthView(m: Mouth, modifier: Modifier = Modifier) {
    val p = LocalPalette.current; val still = LocalSettings.current.reduceMotion; val t = rememberInfiniteTransition(label = "bouche"); val a by t.animateFloat(.15f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "o"); val k = if (still) 1f else a
    val d = tr("Bouche ${if (m.open > .55f) "ouverte" else "peu ouverte"}, lèvres ${if (m.round > .5f) "arrondies" else "étirées"}${if (m.nasal) ", l'air passe aussi par le nez" else ""}", "الفم ${if (m.open > .55f) "مفتوح" else "شبه مغلق"} والشفاه ${if (m.round > .5f) "دائرية" else "ممدودة"}")
    Row(modifier.semantics { contentDescription = d }, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Canvas(Modifier.size(150.dp)) { val w = size.width; val o = m.open * k; val hw = w * (.40f - .20f * m.round * k); val lip = Color(0xFFD9605B); drawCircle(Color(0xFFF6CFA8), w * .5f); val hh = w * (.045f + .20f * o); val cy = w * .56f; val lipT = w * (.055f + .035f * m.round)
            drawOval(lip, Offset(w / 2 - hw - lipT, cy - hh - lipT), Size(2 * (hw + lipT), 2 * (hh + lipT))); drawOval(Color(0xFF5B1620), Offset(w / 2 - hw, cy - hh), Size(2 * hw, 2 * hh)); if (m.open > .15f) drawArc(Color.White, 200f, 140f, false, Offset(w / 2 - hw * .8f, cy - hh * .98f), Size(1.6f * hw, hh * .7f)); if (m.height > .3f || m.open > .5f) drawOval(Color(0xFFEE8E8E), Offset(w / 2 - hw * .62f, cy + hh * .25f), Size(1.24f * hw, hh * .7f)); drawCircle(Color(0xFFC98F62), w * .018f, Offset(w * .45f, w * .25f)); drawCircle(Color(0xFFC98F62), w * .018f, Offset(w * .55f, w * .25f)) }
        Canvas(Modifier.size(190.dp, 150.dp)) { val w = size.width; val h = size.height; val skin = Color(0xFFF6CFA8); val inside = Color(0xFF8E2F3A)
            // Profil tourné vers la gauche : nez, palais, langue, mâchoire.
            val o = m.open * k; val jaw = h * (.70f + .14f * o); val lx = w * (.14f - .07f * m.round * k)
            val face = Path().apply { moveTo(w * .98f, 0f); lineTo(w * .20f, 0f); lineTo(w * .05f, h * .30f); lineTo(w * .17f, h * .36f); lineTo(lx, h * .46f); lineTo(w * .20f, h * .52f); lineTo(w * .20f, jaw - h * .04f); lineTo(lx + w * .01f, jaw); lineTo(w * .18f, jaw + h * .14f); lineTo(w * .98f, h); close() }; drawPath(face, skin)
            val cav = Path().apply { moveTo(w * .17f, h * .50f); cubicTo(w * .30f, h * .36f, w * .60f, h * .34f, w * .74f, h * .50f); lineTo(w * .80f, h * .98f); lineTo(w * .62f, h * .98f); lineTo(w * .20f, jaw) ; close() }; drawPath(cav, inside)
            val top = h * (.80f - .34f * m.height + .04f * o); val px = w * (.62f - .28f * m.front); val tongue = Path().apply { moveTo(w * .66f, h * .98f); cubicTo(w * .74f, h * .7f, px + w * .16f, top - h * .02f, px, top); cubicTo(px - w * .10f, top + h * .03f, w * .24f, jaw - h * .06f, w * .23f, jaw - h * .02f); lineTo(w * .55f, h * .95f); close() }; drawPath(tongue, Color(0xFFEE8E8E))
            drawRect(Color.White, Offset(w * .185f, h * .49f), Size(w * .035f, h * .07f)); drawRect(Color.White, Offset(w * .19f, jaw - h * .06f), Size(w * .035f, h * .06f))
            if (m.nasal) { val y = h * .24f; val flow = Path().apply { moveTo(w * .78f, h * .55f); cubicTo(w * .78f, y, w * .4f, y, w * .04f, h * .36f) }; drawPath(flow, p.model, style = Stroke(4.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), if (still) 0f else -k * 60))) } }
    }
}
