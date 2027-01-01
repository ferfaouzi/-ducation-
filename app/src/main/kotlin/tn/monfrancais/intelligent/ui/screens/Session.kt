package tn.monfrancais.intelligent.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.*
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.data.*
import tn.monfrancais.intelligent.ui.*

@Composable fun SessionScreen(kind: String, id: String, level: Int) {
    val app = LocalApp.current; val nav = LocalNav.current; val p = LocalPalette.current; val vm: SessionViewModel = viewModel(factory = viewModelFactory { initializer { SessionViewModel(app, kind, id, level) } }); val scope = rememberCoroutineScope(); val s = LocalSettings.current
    LifecycleResumeEffect(Unit) { val j = scope.launch { while (isActive) { delay(1000); vm.second() } }; onPauseOrDispose { j.cancel() } }
    val back = { nav.back() }
    if (vm.empty) { Screen(tr(vm.titleFr, vm.titleAr), back) { Pic("1f31e", null, Modifier.size(140.dp)); Text(if (kind == "sounds") tr("Aucun son difficile pour le moment. Parle dans les leçons, et les sons à revoir apparaîtront ici.", "لا توجد أصوات صعبة الآن. تكلم في الدروس وستظهر هنا.") else tr("Rien à réviser aujourd'hui. Bravo !", "لا شيء للمراجعة اليوم. أحسنت!"), style = MaterialTheme.typography.titleLarge); Btn(tr("Faire une leçon", "درس جديد"), { nav.home() }, Modifier.startFocus(), Ic.NEXT, primary = true) }; return }
    if (vm.finished) { Finish(vm, kind, level); return }
    val r = vm.runner; val item = r?.current; if (item == null) { Screen("…", back) {}; return }
    var played by remember(vm.tick) { mutableStateOf(false) }; val f = vm.feedback; val answered = f == Feedback.CORRECT || f == Feedback.REVEAL; val step = item.step; val game = step is Memory || step is Bingo || step is Puzzle || step is Talk
    Screen(tr(vm.titleFr, vm.titleAr), back, scroll = false, subtitle = if (r.index == 0) vm.lesson?.let { tr("Objectif : ${it.objectiveFr}", "الهدف: ${it.objectiveAr}") } else null, actions = { if (LocalWide.current) StepTiles(r.index, r.size, Modifier.width(300.dp)) }) {
        if (!LocalWide.current) StepTiles(r.index, r.size, Modifier.fillMaxWidth())
        Column(Modifier.weight(1f).fillMaxWidth().dpadScroll(androidx.compose.runtime.key(vm.tick) { rememberScrollState() }, enabled = step !is Trace).padding(8.dp), Arrangement.spacedBy(14.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) { key(vm.tick) { CompositionLocalProvider(LocalReveal provides ((r.attemptsHere > 0) || f != null)) { StepView(vm, step) { played = true } } } }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconBtn(Ic.BACK, tr("Étape précédente", "الخطوة السابقة"), { vm.previous() }, enabled = r.index > 0)
            Row(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) { if (f != null || played) { teacher()?.let { Pic(it.image, null, Modifier.size(48.dp)) }; val (ic, t, c) = when { f == Feedback.HINT -> Triple(Ic.RETRY, tr("Presque ! Essaie encore, c'est plus facile.", "تقريبا! حاول مرة أخرى، صار أسهل."), p.review); f == Feedback.REVEAL -> Triple(Ic.EAR, tr("Voici la réponse. On la reverra.", "هذه هي الإجابة، وسنراجعها."), p.model); else -> Triple(Ic.CHECK, tr("Bravo !", "أحسنت!"), p.good) }; Glyph(ic, 24.dp, c); Text(t, color = c, style = MaterialTheme.typography.titleMedium) } }
            val auto = answered || played || step is Explain || step is WordCard || step is LetterCard || (step is Trace && LocalTv.current); val primary = answered || played || (!step.graded && !game)
            key(vm.tick, answered, played) { Btn(if (primary) tr("Suivant", "التالي") else tr("Passer", "تجاوز"), { vm.next() }, if (auto) Modifier.startFocus() else Modifier, Ic.NEXT, primary) } }
    }
}
@Composable private fun Finish(vm: SessionViewModel, kind: String, level: Int) { val nav = LocalNav.current; val app = LocalApp.current; val s = LocalSettings.current; val p = LocalPalette.current; val r = vm.runner!!; val days by remember { app.dao.days(s.profileId) }.collectAsState(emptyList()); val min = (days.firstOrNull { it.day == today() }?.seconds ?: 0) / 60
    Screen(tr("Séance terminée", "انتهت الحصة"), { nav.back() }) { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
        Pic("1f3c6", null, Modifier.size(120.dp)); if (r.graded > 0) Stars(r.stars, 48.dp); Text(tr("Bravo, tu progresses !", "أحسنت، أنت تتقدم!"), style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
        if (r.graded > 0) Text(tr("${r.correct} réussis du premier coup sur ${r.graded}", "${r.correct} من ${r.graded} من أول محاولة")); if (r.missed.isNotEmpty()) Text(tr("On reverra bientôt ce qui était difficile.", "سنراجع قريبا ما كان صعبا."), color = p.soft)
        vm.badges.forEach { b -> Panel(color = p.tints[1]) { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Pic(b.image, null, Modifier.size(56.dp)); Column { Text(tr("Nouvelle récompense", "مكافأة جديدة")); Text(tr(b.fr, b.ar), style = MaterialTheme.typography.titleLarge) } } } }
        if (min >= s.sessionMinutes) Text(tr("Tu as travaillé $min minutes aujourd'hui. Tu peux faire une pause.", "عملت $min دقيقة اليوم. يمكنك أن ترتاح."), textAlign = TextAlign.Center)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { if (kind == "lesson") { var next by remember { mutableStateOf<Lesson?>(null) }; LaunchedEffect(Unit) { delay(300); vm.lib?.let { l -> next = Recommender(l).nextLesson(app.dao.lessonsNow(vm.profile).filter { it.done }.map { it.lessonId }.toSet() + vm.id, app.dao.profilesNow().find { it.id == vm.profile }?.startLevel ?: 0) } }; next?.let { n -> Btn(tr("Leçon suivante", "الدرس التالي"), { nav.back(); nav.lesson(n.id) }, Modifier.startFocus(n.id), Ic.NEXT, primary = true) } }
            if (kind == "game" && level < 3) Btn(tr("Plus difficile", "أصعب"), { nav.back(); nav.game(vm.id, level + 1) }, icon = Ic.NEXT, primary = true); Btn(tr("Recommencer", "أعد"), { vm.restart() }, if (kind != "lesson") Modifier.startFocus() else Modifier, Ic.RETRY); Btn(tr("Accueil", "الرئيسية"), { nav.home() }, icon = Ic.HOME) } } }
}
