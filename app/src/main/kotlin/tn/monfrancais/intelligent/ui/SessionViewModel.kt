package tn.monfrancais.intelligent.ui

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import tn.monfrancais.domain.*
import tn.monfrancais.intelligent.Container
import tn.monfrancais.intelligent.data.Badge
import kotlin.random.Random

/** Une séance : leçon, jeu, révision ou remédiation. Toutes utilisent les mêmes étapes et le même déroulement. */
class SessionViewModel(private val app: Container, val kind: String, val id: String, private val level: Int = 1) : ViewModel() {
    var lib by mutableStateOf<Library?>(null); private set
    var runner by mutableStateOf<LessonRunner?>(null); private set
    var titleFr by mutableStateOf(""); private set; var titleAr by mutableStateOf(""); private set; var lesson by mutableStateOf<Lesson?>(null); private set
    /** Change à chaque étape ou nouvel essai : les écrans d'étape repartent alors de zéro. */
    var tick by mutableIntStateOf(0); private set
    var feedback by mutableStateOf<Feedback?>(null); private set
    var finished by mutableStateOf(false); private set; var badges by mutableStateOf<List<Badge>>(emptyList()); private set; var empty by mutableStateOf(false); private set
    var profile = 0L; private set; var seconds = 0L; private set; private var stepStart = System.currentTimeMillis(); private var pendingSeconds = 0L; private var saving: Job? = null

    init { viewModelScope.launch { profile = app.settings.now().profileId; val l = app.content.lib(); lib = l; start(l, true) } }
    /** Préparer une séance peut être long sur une TV : pas sur le fil de l'affichage. */
    private suspend fun <T> off(f: () -> T): T = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { f() }
    private suspend fun start(l: Library, resume: Boolean) {
        val steps: List<Step> = when (kind) {
            "lesson" -> { val x = l.lessonById[id]; lesson = x; titleFr = x?.titleFr ?: ""; titleAr = x?.titleAr ?: ""; x?.steps?.map { LessonRunner.shuffled(it, Random) } ?: emptyList() }
            "game" -> { val g = GameType.valueOf(id); titleFr = g.fr; titleAr = g.ar; off { Games.build(g, l, app.content.world, level) } }
            "skill" -> { titleFr = "Je m'entraîne"; titleAr = "أتدرب"; off { Recommender(l).revision(id.split(",")) } }
            "sounds" -> { titleFr = "Mes sons difficiles"; titleAr = "الأصوات الصعبة"; val weak = app.dao.skillsNow(profile).map { it.state() }.filter { it.skill.startsWith("sound:") && it.rate < .75f }.sortedBy { it.rate }.take(3); off { Recommender(l).revision(weak.map { it.skill }) } }
            else -> { titleFr = "Révision du jour"; titleAr = "مراجعة اليوم"; val due = Recommender(l).due(app.dao.skillsNow(profile).map { it.state() }.filterNot { it.skill.startsWith("country:") || it.skill.startsWith("say:") }, tn.monfrancais.intelligent.data.today(), 6); off { Recommender(l).revision(due.map { it.skill }) } }
        }
        val r = LessonRunner(steps); if (steps.isEmpty()) { empty = true; return }
        if (kind == "lesson" && resume) app.dao.lesson(profile, id)?.takeIf { !it.done || it.step > 0 }?.let { r.restore(it.step) }
        runner = r; finished = false; feedback = null; stepStart = System.currentTimeMillis(); tick++
    }
    fun restart() { viewModelScope.launch { lib?.let { start(it, false) } } }

    fun answer(ok: Boolean, expected: String? = null, given: String? = null): Feedback {
        val r = runner!!; val step = r.current!!.step; val f = r.answer(ok); val ms = System.currentTimeMillis() - stepStart; feedback = f
        viewModelScope.launch { app.progress.practice(profile, step.skill, ok, expected, given, ms); if (app.settings.now().sounds && f == Feedback.CORRECT) app.speaker.play(listOf("Bravo, tu progresses !", "Très bien !", "Super !").random()) }
        if (f == Feedback.HINT) tick++; return f
    }
    fun speech(r: PronunciationResult, target: String?) { val w = lib?.words?.find { it.display == r.expected }?.id; viewModelScope.launch { app.progress.speech(profile, r, target, w) } }
    fun next() { val r = runner ?: return; app.speaker.stop(); r.next(); feedback = null; stepStart = System.currentTimeMillis(); tick++
        if (r.finished) { finished = true; viewModelScope.launch { saving?.join(); app.progress.finish(profile, lesson?.id, r.stars); lib?.let { badges = app.progress.checkBadges(profile, it) }; app.speaker.play("La séance est terminée. Bravo !") } }
        else if (kind == "lesson") saving = viewModelScope.launch { app.progress.saveStep(profile, id, r.index) } }
    fun previous() { val r = runner ?: return; app.speaker.stop(); r.previous(); feedback = null; tick++ }
    fun second() { seconds++; pendingSeconds++; if (pendingSeconds >= 15) flush() }
    private fun flush() { val s = pendingSeconds; pendingSeconds = 0; if (s > 0) app.scope.launch { app.progress.addTime(profile, s) } }
    override fun onCleared() { flush(); app.speaker.stop(); app.coach.stop() }
}
