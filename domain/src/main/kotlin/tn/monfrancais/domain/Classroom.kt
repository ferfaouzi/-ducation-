package tn.monfrancais.domain

import kotlinx.serialization.Serializable
import kotlin.random.Random

// ---------- Contenu d'une séance de classe (décrit dans docs/AJOUTER_UNE_SEANCE.md)

enum class Phase(val fr: String, val ar: String) { WELCOME("Accueil", "الاستقبال"), DISCOVER("Découverte", "الاكتشاف"), LISTEN("Écoute", "الاستماع"), REPEAT("Répétition", "الإعادة"), UNDERSTAND("Compréhension", "الفهم"), GUIDED("Entraînement", "التدرب"), ALONE("Tout seul", "وحدي"), EVALUATION("Petit bilan", "تقييم صغير"), REMEDIATION("On revoit", "نراجع"), SUMMARY("Résumé", "الخلاصة") }
enum class Mood { NEUTRAL, SMILE, THINK, CHEER, CARE }
enum class Gesture { NONE, WAVE, POINT, EAR, CLAP, OPEN }
enum class Domain(val fr: String, val ar: String, val image: String) { LISTEN("Écouter", "الاستماع", "1f3a7"), UNDERSTAND("Comprendre", "الفهم", "1f9e0"), PRONOUNCE("Prononcer", "النطق", "1f444"), READ("Lire", "القراءة", "1f4d6"), SPEAK("Parler", "التحدث", "1f399"), WRITE("Écrire", "الكتابة", "270d"), VOCABULARY("Vocabulaire", "المفردات", "1f4da"), COMMUNICATE("Communication", "التواصل", "1f4ac") }

/** Ce qui est écrit au tableau. Dans [text], les parties entre crochets sont en couleur : « l[ou]p ». */
@Serializable data class Board(val text: String? = null, val images: List<String> = emptyList(), val ar: String? = null, val mouth: String? = null)
/** Une phrase du professeur. [say] remplace [fr] pour la voix (« sound:ou »). [tn] est l'explication en tunisien. */
@Serializable data class Line(val fr: String, val ar: String = "", val tn: String? = null, val say: String? = null, val mood: Mood = Mood.SMILE, val gesture: Gesture = Gesture.NONE, val board: Board? = null, val slow: Boolean = false) { val audio get() = say ?: fr }
/** Réponse libre qui commence par un modèle : « Je m'appelle … ». La suite n'est ni jugée ni gardée. */
@Serializable data class Frame(val start: String, val end: String? = null, val number: Boolean = false)
@Serializable data class Partial(val text: String, val line: Line)
@Serializable data class KnownError(val text: String, val kind: AnswerKind, val line: Line)

enum class Mode { SPEAK, CHOOSE, ORDER }
enum class QuizType(val fr: String) { LISTEN_REPEAT("Écoute et répète"), LISTEN_SHOW("Écoute et montre"), LOOK_SAY("Regarde et prononce"), PICK_IMAGE("Trouve la bonne image"), PICK_SOUND("Choisis le bon son"), FIND_LETTER("Retrouve la lettre"), FILL_SYLLABLE("Complète la syllabe"), FILL_WORD("Complète le mot"), MATCH("Associe"), ORDER_LETTERS("Remets les lettres dans l'ordre"), ORDER_WORDS("Remets les mots dans l'ordre"), FILL_SENTENCE("Complète la phrase"), ANSWER("Réponds oralement"), TEACHER_QUESTION("Question du professeur"), TRUE_FALSE("Vrai ou faux"), STORY("Histoire"), DIALOGUE("Dialogue"), FIND_ERROR("Trouve l'erreur"), DICTATION("Dictée guidée"), ROLE_PLAY("Jeu de rôle"), SPACED("Révision"), MEMORY("Mémoire"), CATEGORY("Range par famille"), OPEN("Question ouverte") }

@Serializable data class Activity(
    val id: String, val type: QuizType, val skill: String, val domain: Domain, val ask: Line, /** Consigne dite avant [ask], quand la question elle-même est un mot ou un son. */ val lead: Line? = null, val objectiveFr: String = "", val difficulty: Int = 1,
    /** Réponses orales justes : la première est le modèle. */
    val accept: List<String> = emptyList(), val frames: List<Frame> = emptyList(), val partial: List<Partial> = emptyList(), val errors: List<KnownError> = emptyList(), val open: Boolean = false,
    /** Choix, ou réponses à toucher quand le micro ne marche pas. */
    val options: List<Option> = emptyList(), val correct: Int = 0, val notes: List<Line?> = emptyList(),
    val pieces: List<String> = emptyList(), val answer: String? = null, val sep: String = " ",
    val model: Line? = null, val simple: Line? = null, val hints: List<Line> = emptyList(), val explain: List<Line> = emptyList(), val confirm: Line? = null,
    /** Même compétence, autre exemple : reposée plus tard après une difficulté. */
    val review: Activity? = null, val wordId: String? = null, val sound: String? = null,
) { val mode get() = when { accept.isNotEmpty() || frames.isNotEmpty() || open -> Mode.SPEAK; answer != null -> Mode.ORDER; else -> Mode.CHOOSE } }

@Serializable data class Beat(val id: String, val phase: Phase, val lines: List<Line> = emptyList(), val activity: Activity? = null, val again: List<Line> = emptyList(), val wordId: String? = null, val sound: String? = null,
    /** Sauté dans une séance courte. */
    val optional: Boolean = false,
    /** « recall » : rappel de la séance précédente ; « remediation » : place des révisions. */
    val slot: String? = null)
@Serializable data class ClassSkill(val id: String, val fr: String, val ar: String)
@Serializable data class ClassSession(val id: String, val version: Int = 1, val titleFr: String, val titleAr: String, val level: Int, val grade: String = "TN_PRIMARY_3", val minutes: Int = 12, val image: String? = null, val objectiveFr: String, val objectiveAr: String, val prerequisites: List<String> = emptyList(), val source: SourceInfo, val skills: List<ClassSkill> = emptyList(), val beats: List<Beat>, val recall: List<Activity> = emptyList(), val learnedFr: List<String> = emptyList(), val canDoFr: List<String> = emptyList(), val practiseFr: List<String> = emptyList(), val learnedAr: String = "", val next: String? = null, val wordIds: List<String> = emptyList())

// ---------- Jugement d'une réponse orale

enum class AnswerKind { CORRECT, CORRECT_OTHER, PARTIAL, COMPREHENSION, VOCABULARY, GRAMMAR, READING, PRONUNCIATION, UNCERTAIN, NOISE, SILENCE, MIC_UNAVAILABLE;
    val good get() = this == CORRECT || this == CORRECT_OTHER
    /** Un problème technique n'est jamais une erreur de l'enfant. */
    val technical get() = this >= UNCERTAIN }

enum class ChildRequest(val fr: String, val ar: String, val phrases: List<String>) {
    REPEAT("Répète.", "أعد", listOf("Répète", "Répète s'il te plaît", "Tu peux répéter", "Répétez")), SLOWER("Plus lentement.", "ببطء", listOf("Plus lentement", "Moins vite", "Doucement", "Lentement")),
    NOT_UNDERSTOOD("Je n'ai pas compris.", "لم أفهم", listOf("Je n'ai pas compris", "J'ai pas compris", "Je comprends pas", "Je ne comprends pas", "Pas compris")), WHAT("C'est quoi ?", "ما هذا؟", listOf("C'est quoi", "Qu'est-ce que c'est", "Ça veut dire quoi")),
    HOW("Comment on prononce ?", "كيف ننطق؟", listOf("Comment on prononce", "Comment on dit", "Comment ça se prononce")), SHOW("Montre-moi.", "أرني", listOf("Montre-moi", "Je veux voir")), EXAMPLE("Donne-moi un exemple.", "أعطني مثالا", listOf("Donne-moi un exemple", "Un exemple", "Encore un exemple")),
    TRANSLATE("Traduis en arabe.", "ترجم إلى العربية", listOf("Traduis en arabe", "En arabe", "Traduis")), AGAIN("Encore une fois.", "مرة أخرى", listOf("Encore une fois", "Encore", "On recommence")), DONE("J'ai terminé.", "أكملت", listOf("J'ai terminé", "J'ai fini", "Terminé")),
    REVIEW("Je veux réviser.", "أريد أن أراجع", listOf("Je veux réviser", "On révise", "Revoir la leçon")), ASK_ME("Pose-moi une question.", "اطرح علي سؤالا", listOf("Pose-moi une question", "Une question"));
    companion object {
        /** Demande reconnue, et mot du dictionnaire si l'enfant en nomme un : « C'est quoi, un loup ? ». */
        fun detect(rec: Recognition, words: List<Word>): Pair<ChildRequest, Word?>? { val h = French.words(rec.text); if (h.isEmpty()) return null; val w = wordIn(h, words)
            for (r in entries) for (p in r.phrases) { val n = French.words(p).size; val extra = h.size - n; if (extra > (if (w != null) 3 else 2) || extra < -1) continue; if (PronunciationScorer.score(p, rec.copy(confidence = null)).verdict == Verdict.SUCCESS) return r to w }
            return null }
        fun wordIn(h: List<String>, words: List<Word>): Word? { val s = " " + h.joinToString(" ") + " "; return words.filter { it.fr.length > 1 && " " + French.words(it.fr).joinToString(" ") + " " in s }.maxByOrNull { it.fr.length } }
    }
}

data class Judgement(val kind: AnswerKind, val line: Line? = null, val heard: String = "", val scored: PronunciationResult? = null, val word: Word? = null)

object AnswerJudge {
    private val numbers = setOf("quatre", "cinq", "six", "sept", "huit", "neuf", "dix", "onze", "douze", "treize")
    private val fillers = setOf("le", "la", "les", "un", "une", "euh", "heu", "ben", "oui", "l'", "des", "du", "de")
    /** Certains services écrivent « 8 » : on revient aux mots. */
    fun spell(t: String) = Regex("\\d+").replace(t) { m -> listOf("zéro", "un", "deux", "trois", "quatre", "cinq", "six", "sept", "huit", "neuf", "dix", "onze", "douze", "treize").getOrNull(m.value.toIntOrNull() ?: -1) ?: m.value }
    private fun said(text: String, r: Recognition) = PronunciationScorer.score(text, r)

    fun judge(a: Activity, rec0: Recognition, words: List<Word> = emptyList(), minConfidence: Float = .45f): Judgement {
        val rec = rec0.copy(text = spell(rec0.text)); val h = French.words(rec.text); val conf = rec.confidence
        if (h.isEmpty()) return Judgement(AnswerKind.UNCERTAIN)
        // Une faute de grammaire connue est cherchée au mot près, avant la ressemblance des sons : « un pomme » ressemble à « une pomme ».
        if (conf == null || conf >= .6f) a.errors.firstOrNull { French.words(it.text) == h }?.let { return Judgement(it.kind, it.line, rec.text) }
        // Le mot seul, prévu comme début de réponse : on félicite et on demande le reste, même s'il ressemble déjà à la réponse entière (« poisson » et « un poisson »).
        if (a.accept.none { French.words(it) == h }) a.partial.firstOrNull { it.text != "*" && French.words(it.text) == h }?.let { return Judgement(AnswerKind.PARTIAL, it.line, rec.text) }
        val best = a.accept.mapIndexed { i, t -> i to said(t, rec) }
        best.firstOrNull { it.second.verdict == Verdict.SUCCESS }?.let { (i, r) -> return Judgement(if (i == 0) AnswerKind.CORRECT else AnswerKind.CORRECT_OTHER, null, rec.text, r) }
        a.frames.forEach { f -> val s = French.words(f.start); if (h.size > s.size && said(f.start, rec).verdict == Verdict.SUCCESS && (f.end == null || said(f.end, rec).verdict == Verdict.SUCCESS) && (!f.number || h.any { it in numbers })) return Judgement(AnswerKind.CORRECT, null, rec.text) }
        if (a.open) return Judgement(AnswerKind.CORRECT_OTHER, null, rec.text)
        a.partial.firstOrNull { p -> if (p.text == "*") a.frames.any() && h.count { it !in fillers } in 1..2 && (conf == null || conf >= minConfidence) && a.frames.none { said(it.start, rec).similarity > .6f } else if (p.text == "#") h.any { it in numbers } else said(p.text, rec).verdict == Verdict.SUCCESS }?.let { return Judgement(AnswerKind.PARTIAL, it.line, rec.text) }
        val top = best.maxByOrNull { it.second.similarity }?.second
        if (top != null && top.verdict == Verdict.CLOSE) return Judgement(AnswerKind.PRONUNCIATION, null, rec.text, top)
        if (conf != null && conf < minConfidence) return Judgement(AnswerKind.UNCERTAIN, null, rec.text, top)
        val w = ChildRequest.wordIn(h, words); if (w != null && w.id != a.wordId && h.size <= 5) return Judgement(AnswerKind.VOCABULARY, null, rec.text, top, w)
        return Judgement(AnswerKind.UNCERTAIN, null, rec.text, top)
    }
    /** La différence entre deux réponses, pour la mettre en couleur : « [une] pomme ». */
    fun mark(expected: String, heard: String): String { val h = French.words(heard).toSet(); return expected.split(" ").joinToString(" ") { t -> if (French.words(t).all { it in h }) t else "[$t]" } }
}

// ---------- Séance : machine à états, sans Android ni horloge

enum class ClassState { IDLE, INTRODUCING, EXPLAINING, PLAYING_AUDIO, WAITING_FOR_ANSWER, LISTENING, PROCESSING_ANSWER, CORRECT_ANSWER, PARTIAL_ANSWER, INCORRECT_ANSWER, UNCERTAIN_RECOGNITION, GIVING_HINT, REMEDIATION, EXERCISE, EVALUATION, SUMMARY, PAUSED, ERROR, COMPLETED }
enum class MicIssue { NO_MICROPHONE, NO_PERMISSION, BUSY, ENGINE }
sealed interface ClassEvent {
    data object Start : ClassEvent; data class LineDone(val token: Int) : ClassEvent; data object MicPressed : ClassEvent; data object MicCancelled : ClassEvent; data object SpeechEnded : ClassEvent
    data class Heard(val rec: Recognition) : ClassEvent; data class Silence(val noise: Boolean = false) : ClassEvent; data class MicFailed(val issue: MicIssue) : ClassEvent
    data class Choose(val option: Int) : ClassEvent; data class Ordered(val text: String) : ClassEvent; data object SelfRepeated : ClassEvent
    data class Ask(val request: ChildRequest, val word: Word? = null) : ClassEvent; data object Help : ClassEvent; data object Continue : ClassEvent; data object Pause : ClassEvent; data object Resume : ClassEvent; data object Idle : ClassEvent; data object OpenQuestions : ClassEvent; data object CloseQuestions : ClassEvent
}
/** Résultat d'une activité. [ok] est null si l'enfant a seulement pratiqué ou passé : rien n'est alors compté comme faux. [help] : 0 seul, 1 indice, 2 modèle, 3 explication, 4 réponse donnée. */
data class ClassResult(val activity: Activity, val ok: Boolean?, val help: Int, val kind: AnswerKind?, val phase: Phase, val given: String = "", val scored: PronunciationResult? = null)
data class ClassView(val state: ClassState = ClassState.IDLE, val phase: Phase = Phase.WELCOME, val beat: Int = 0, val total: Int = 1, val token: Int = 0, val line: Line? = null, val slow: Boolean = false, val board: Board = Board(), val activity: Activity? = null, val order: List<Int> = emptyList(), val removed: Set<Int> = emptySet(), val picked: Int? = null, val help: Int = 0, val kind: AnswerKind? = null, val heard: String = "", val tiles: Boolean = false, val issue: MicIssue? = null, val questions: Boolean = false, val showArabic: Boolean = false) {
    val waiting get() = state == ClassState.WAITING_FOR_ANSWER || state == ClassState.EXERCISE || state == ClassState.EVALUATION
}

class ClassroomEngine(val session: ClassSession, private val phrases: Map<String, List<Line>>, private val words: List<Word> = emptyList(), private val recall: List<Activity> = emptyList(), private val extra: () -> Activity? = { null }, short: Boolean = false, private val startAt: String? = null, private val rnd: Random = Random(1)) {
    private class Run(val a: Activity) { var misses = 0; var unsure = 0; var help = 0; var partial = false; var simple = false }
    private data class Hold(val view: ClassView, val line: Line?, val queue: List<Line>, val after: () -> Unit, val accepting: Boolean)
    private val beats = session.beats.filter { !short || !it.optional }.toMutableList()
    private var at = -1; private var queue = ArrayDeque<Line>(); private var after: () -> Unit = {}; private var run: Run? = null; private var accepting = false; private var nudges = 0; private var turn = 0; private var micForAnswer = false
    private var paused: Hold? = null; private var asking: Hold? = null; private var failed = 0; private var lastModel: Line? = null
    val results = ArrayList<ClassResult>()
    var view = ClassView(total = beats.size); private set
    /** Dernière étape du contenu atteinte : c'est elle qu'on enregistre pour reprendre plus tard. */
    var checkpoint: String? = startAt; private set
    val beat: Beat? get() = beats.getOrNull(at)

    private fun bank(k: String): Line { val l = phrases[k]; return if (l.isNullOrEmpty()) Line("Continuons.", "لنواصل.") else l[(turn++) % l.size] }
    private fun set(f: ClassView.() -> ClassView) { view = view.f() }
    private fun speak(lines: List<Line>, state: ClassState, slow: Boolean = false, then: () -> Unit) { queue = ArrayDeque(lines); after = then; set { copy(state = state, slow = slow) }; nextLine() }
    private fun nextLine() { val l = queue.removeFirstOrNull(); if (l == null) { set { copy(line = null, token = token + 1) }; val f = after; after = {}; f() } else set { copy(line = l, token = token + 1, board = l.board ?: board, slow = slow) } }

    fun on(e: ClassEvent): ClassView {
        val v = view
        when (e) {
            ClassEvent.Start -> if (v.state == ClassState.IDLE) { if (beats.isEmpty()) { set { copy(state = ClassState.ERROR) } } else { val i = beats.indexOfFirst { it.id == startAt }.coerceAtLeast(0); if (i > 0) { at = i - 1; set { copy(beat = i, phase = beats[i].phase) }; speak(listOf(bank("back")), ClassState.INTRODUCING) { go(i) } } else go(0) } }
            is ClassEvent.LineDone -> if (e.token == v.token && v.line != null && v.state != ClassState.PAUSED && v.state != ClassState.LISTENING) nextLine()
            ClassEvent.MicPressed -> if (v.state !in setOf(ClassState.IDLE, ClassState.PAUSED, ClassState.LISTENING, ClassState.PROCESSING_ANSWER, ClassState.COMPLETED, ClassState.ERROR)) { micForAnswer = accepting && run?.a?.mode == Mode.SPEAK && !v.questions; if (asking == null) asking = hold(); set { copy(state = ClassState.LISTENING, line = null, token = token + 1, kind = null, heard = "") } }
            ClassEvent.SpeechEnded -> if (v.state == ClassState.LISTENING) set { copy(state = ClassState.PROCESSING_ANSWER) }
            ClassEvent.MicCancelled -> if (micOn()) restore(replay = !micForAnswer)
            is ClassEvent.Heard -> if (micOn()) heard(e.rec)
            is ClassEvent.Silence -> if (micOn()) technical(if (e.noise) AnswerKind.NOISE else AnswerKind.SILENCE, bank(if (e.noise) "noise" else "silence"))
            is ClassEvent.MicFailed -> if (micOn()) { set { copy(issue = e.issue, tiles = true) }; val l = bank(when (e.issue) { MicIssue.NO_PERMISSION -> "micDenied"; MicIssue.BUSY -> "micBusy"; MicIssue.ENGINE -> "engineMissing"; MicIssue.NO_MICROPHONE -> "micMissing" }); val h = asking; asking = null; val back = { if (h != null) resume(h, !micForAnswer, keepTiles = true) else waitNow() }; set { copy(kind = AnswerKind.MIC_UNAVAILABLE) }; speak(listOf(l), ClassState.ERROR, then = back) }
            is ClassEvent.Choose -> if (accepting && !busy()) run?.let { r -> if (e.option !in v.removed && e.option in r.a.options.indices) { set { copy(picked = e.option) }; if (e.option == r.a.correct) good(r, if (r.a.mode == Mode.SPEAK) AnswerKind.CORRECT_OTHER else AnswerKind.CORRECT, r.a.options[e.option].text.orEmpty()) else wrong(r, kindOf(r.a), r.a.notes.getOrNull(e.option), r.a.options[e.option].text.orEmpty(), option = e.option) } }
            is ClassEvent.Ordered -> if (accepting && !busy()) run?.let { r -> if (r.a.answer != null) { if (French.sameWriting(e.text, r.a.answer)) good(r, AnswerKind.CORRECT, e.text) else wrong(r, kindOf(r.a), null, e.text) } }
            ClassEvent.SelfRepeated -> if (accepting && !busy()) run?.let { r -> if (r.a.mode == Mode.SPEAK) { results += ClassResult(r.a, null, r.help, AnswerKind.MIC_UNAVAILABLE, v.phase); accepting = false; speak(listOf(bank("practised")), ClassState.CORRECT_ANSWER) { next() } } }
            is ClassEvent.Ask -> if (!busy()) ask(e.request, e.word)
            ClassEvent.Help -> if (!busy()) run?.takeIf { accepting }?.let { hint(it) } ?: ask(ChildRequest.NOT_UNDERSTOOD, null)
            ClassEvent.Continue -> when { v.questions -> set { copy(questions = false) }; v.state == ClassState.PAUSED -> resumePause(); micOn() -> restore(replay = false); v.waiting -> skip(); v.state == ClassState.ERROR && v.line == null -> complete(); v.line != null -> nextLine() }
            ClassEvent.Pause -> if (v.state !in setOf(ClassState.IDLE, ClassState.PAUSED, ClassState.COMPLETED)) { if (micOn()) restore(replay = false); paused = hold(); set { copy(state = ClassState.PAUSED, line = null, token = token + 1, questions = false) } }
            ClassEvent.Resume -> if (v.state == ClassState.PAUSED) resumePause()
            ClassEvent.Idle -> if (v.waiting && !v.questions && nudges < 2) { nudges++; val h = hold(); speak(listOf(bank("nudge")), ClassState.PLAYING_AUDIO) { resume(h, false) } }
            ClassEvent.OpenQuestions -> if (!busy() && v.state != ClassState.PAUSED) set { copy(questions = true) }
            ClassEvent.CloseQuestions -> set { copy(questions = false) }
        }
        return view
    }

    private fun micOn() = view.state == ClassState.LISTENING || view.state == ClassState.PROCESSING_ANSWER
    private fun busy() = micOn() || view.state in setOf(ClassState.IDLE, ClassState.PAUSED, ClassState.COMPLETED, ClassState.ERROR)
    private fun hold() = Hold(view, view.line, queue.toList(), after, accepting)
    private fun resume(h: Hold, replay: Boolean, keepTiles: Boolean = false) { accepting = h.accepting; val keep = view; val lines = if (h.line != null) listOf(h.line) + h.queue else h.queue
        view = h.view.copy(token = keep.token + 1, line = null, board = h.view.board, questions = false, showArabic = keep.showArabic, issue = keep.issue ?: h.view.issue, tiles = h.view.tiles || keepTiles, help = maxOf(h.view.help, keep.help))
        if (lines.isEmpty() || (!replay && h.accepting)) { queue.clear(); if (h.accepting) waitNow() else h.after() } else speak(lines, h.view.state, h.view.slow, h.after) }
    private fun restore(replay: Boolean) { val h = asking; asking = null; if (h != null) resume(h, replay) else waitNow() }
    private fun resumePause() { val h = paused; paused = null; if (h != null) resume(h, true) else waitNow() }

    private fun go(i: Int) { at = i; run = null; accepting = false; nudges = 0; asking = null
        val b = beats.getOrNull(i); if (b == null) { complete(); return }
        if (session.beats.any { it.id == b.id }) checkpoint = b.id
        if (b.slot == "recall" && recall.isNotEmpty()) { beats.removeAt(i); recall.take(3).forEachIndexed { k, a -> beats.add(i + k, Beat("recall_$k", Phase.WELCOME, if (k == 0) listOf(bank("recall")) else emptyList(), a)) }; set { copy(total = beats.size) }; go(i); return }
        if (b.slot == "remediation" && failed == 0) { go(i + 1); return }
        set { copy(phase = b.phase, beat = i, activity = null, order = emptyList(), removed = emptySet(), picked = null, help = 0, kind = null, heard = "", tiles = issue != null, questions = false, showArabic = false) }
        speak(b.lines, when (b.phase) { Phase.WELCOME -> ClassState.INTRODUCING; Phase.SUMMARY -> ClassState.SUMMARY; Phase.REMEDIATION -> ClassState.REMEDIATION; else -> ClassState.EXPLAINING }) { if (b.activity != null) begin(b.activity) else next() } }
    private fun next() = go(at + 1)
    private fun complete() { accepting = false; run = null; queue.clear(); after = {}; checkpoint = null; set { copy(state = ClassState.COMPLETED, line = null, token = token + 1, activity = null, beat = total) } }
    private fun begin(a: Activity) { run = Run(a); accepting = true; lastModel = null; set { copy(activity = a, board = a.ask.board ?: Board(), order = if (a.type == QuizType.TRUE_FALSE) a.options.indices.toList() else a.options.indices.shuffled(rnd)) }; speak(listOfNotNull(a.lead, a.ask), if (view.phase == Phase.EVALUATION) ClassState.EVALUATION else ClassState.EXERCISE) { waitNow() } }
    private fun waitNow() { val a = run?.a; if (a == null) { next(); return }; accepting = true; val s = when { view.phase == Phase.EVALUATION -> ClassState.EVALUATION; a.mode == Mode.SPEAK -> ClassState.WAITING_FOR_ANSWER; else -> ClassState.EXERCISE }; set { copy(state = s, line = null, token = token + 1, board = if (a.ask.board != null && kind?.technical != false) a.ask.board else board) } }

    private fun heard(rec: Recognition) { val r = run; val h = asking
        if (!micForAnswer || r == null) { val q = ChildRequest.detect(rec, words); asking = null; if (h != null) { accepting = h.accepting; view = h.view.copy(token = view.token + 1); queue = ArrayDeque(h.queue); after = h.after }
            when { q != null -> ask(q.first, q.second); else -> { val w = ChildRequest.wordIn(French.words(rec.text), words); if (w != null) ask(ChildRequest.WHAT, w) else interject(listOf(bank("unknown")), panel = true) } }; return }
        val j = AnswerJudge.judge(r.a, rec, words)
        if (!j.kind.good && j.kind != AnswerKind.PARTIAL) ChildRequest.detect(rec, words)?.let { (q, w) -> asking = null; if (h != null) view = h.view.copy(token = view.token + 1, line = null); queue.clear(); after = { waitNow() }; ask(q, w); return }
        asking = null; set { copy(heard = j.heard) }
        when (j.kind) { AnswerKind.CORRECT, AnswerKind.CORRECT_OTHER -> good(r, j.kind, j.heard, j.scored)
            AnswerKind.PARTIAL -> if (r.partial) good(r, AnswerKind.PARTIAL, j.heard) else { r.partial = true; accepting = false; set { copy(kind = AnswerKind.PARTIAL) }; speak(listOfNotNull(j.line ?: bank("partial"), model(r.a)), ClassState.PARTIAL_ANSWER) { waitNow() } }
            AnswerKind.UNCERTAIN -> technical(AnswerKind.UNCERTAIN, bank("uncertain"))
            else -> wrong(r, j.kind, j.line, j.heard, j.scored) } }
    /** Silence, bruit ou doute du moteur : on réessaie, puis on propose de répondre autrement. Jamais compté comme une erreur. */
    private fun technical(k: AnswerKind, l: Line) { val h = asking; asking = null; val r = run; if (!micForAnswer || r == null) { if (h != null) { accepting = h.accepting; queue = ArrayDeque(h.queue); after = h.after; view = h.view.copy(token = view.token + 1) }; interject(listOf(l)); return }
        r.unsure++; accepting = false; val more = if (r.unsure >= 2) listOf(bank(if (r.a.options.isNotEmpty()) "tiles" else "selfRepeat")) else emptyList(); set { copy(kind = k, tiles = tiles || r.unsure >= 2) }; speak(listOf(l) + more, ClassState.UNCERTAIN_RECOGNITION) { waitNow() } }

    private fun good(r: Run, k: AnswerKind, given: String, scored: PronunciationResult? = null) { accepting = false; val a = r.a
        results += ClassResult(a, true, r.help, k, view.phase, given, scored); set { copy(kind = k) }
        val c = a.confirm ?: if (a.mode == Mode.SPEAK && a.accept.isNotEmpty()) model(a)?.copy(slow = false) else null
        speak(listOfNotNull(bank(if (r.misses > 0) "praiseEffort" else "praise").copy(gesture = if (r.misses == 0) Gesture.CLAP else Gesture.OPEN, mood = Mood.CHEER), c), ClassState.CORRECT_ANSWER) { next() } }

    /** Cinq niveaux d'aide : indice, modèle, explication, exercice simplifié, puis révision plus tard avec un autre exemple. */
    private fun wrong(r: Run, k: AnswerKind, special: Line?, given: String, scored: PronunciationResult? = null, option: Int? = null) { accepting = false; r.misses++; val a = r.a; set { copy(kind = k, heard = given) }
        val first = special ?: bank("encourage"); val mark = if (k == AnswerKind.PRONUNCIATION && scored != null) Board(AnswerJudge.mark(scored.expected, scored.recognized), a.ask.board?.images.orEmpty(), a.ask.board?.ar) else null
        when (r.misses) {
            1 -> { r.help = maxOf(r.help, 1); set { copy(help = maxOf(help, 1)) }; speak(listOf(first), ClassState.INCORRECT_ANSWER) { speak(listOfNotNull(if (a.mode == Mode.SPEAK && k == AnswerKind.PRONUNCIATION) model(a)?.copy(board = mark) else a.hints.firstOrNull() ?: bank(if (a.ask.board?.images?.isNotEmpty() == true) "hintImage" else "hintListen"), if (a.mode == Mode.CHOOSE && a.ask.say != null) a.ask else null), ClassState.GIVING_HINT) { waitNow() } } }
            2 -> { r.help = maxOf(r.help, 2); option?.let { o -> set { copy(removed = removed + o) } }; set { copy(help = maxOf(help, 2)) }; speak(listOf(first), ClassState.INCORRECT_ANSWER) { speak(modelLines(a) + listOfNotNull(a.hints.getOrNull(1)), ClassState.GIVING_HINT) { waitNow() } } }
            3 -> { r.help = maxOf(r.help, 3); r.simple = true; val drop = a.options.indices.filter { it != a.correct && it !in view.removed }.drop(1); set { copy(help = maxOf(help, 3), removed = (removed + drop + listOfNotNull(option)).let { x -> if (a.options.size - x.size < 2) x.filter { it != option }.toSet().let { y -> if (a.options.size - y.size < 2) a.options.indices.filter { it != a.correct }.drop(1).toSet() else y } else x }) }
                speak(listOf(bank("otherWay")) + a.explain.ifEmpty { beat?.again.orEmpty() }.ifEmpty { modelLines(a) } + listOfNotNull(a.simple), ClassState.REMEDIATION) { waitNow() } }
            else -> { r.help = 4; results += ClassResult(a, false, 4, k, view.phase, given, scored); schedule(a); set { copy(help = 4, removed = a.options.indices.filter { it != a.correct }.toSet()) }; speak(listOf(bank("reveal")) + modelLines(a, false) + bank("later"), ClassState.REMEDIATION) { next() } } } }
    private fun schedule(a: Activity) { val v = a.review ?: return; if (beats.any { it.id == "later_${v.id}" }) return; failed++; val slot = beats.indexOfFirst { it.slot == "remediation" }; val end = beats.indexOfFirst { it.phase == Phase.SUMMARY }.let { if (it < 0) beats.size else it }
        val pos = if (slot > at) slot + 1 else minOf(at + 2, maxOf(end, at + 1)); beats.add(pos, Beat("later_${v.id}", Phase.REMEDIATION, listOf(bank("reviewNow")), v)); set { copy(total = beats.size) } }
    private fun model(a: Activity): Line? = a.model ?: a.accept.firstOrNull()?.let { Line(it, slow = true, gesture = Gesture.POINT, board = Board(it, a.ask.board?.images.orEmpty(), a.ask.board?.ar)) }
    private fun modelLines(a: Activity, turn: Boolean = true): List<Line> = when (a.mode) { Mode.SPEAK -> listOfNotNull(bank("listenMe"), model(a), if (turn) bank("yourTurn") else null)
        Mode.CHOOSE -> if (turn) listOfNotNull(bank("hintListen"), a.ask) else listOfNotNull(a.confirm ?: a.model ?: a.options[a.correct].let { o -> (o.say ?: o.text)?.let { Line(it, board = Board(o.text, listOfNotNull(o.image))) } })
        Mode.ORDER -> listOf(bank("listenMe"), a.model ?: Line(a.answer!!, slow = true, board = if (turn) null else Board(a.answer))) }
    private fun hint(r: Run) { r.help = maxOf(r.help, minOf(3, r.help + 1)); val a = r.a; set { copy(help = r.help) }; val l = when (r.help) { 1 -> listOf(a.hints.firstOrNull() ?: bank("hintListen"), a.ask); 2 -> modelLines(a) + listOfNotNull(a.hints.getOrNull(1)); else -> a.explain.ifEmpty { modelLines(a) } }; val drop = if (r.help >= 2 && a.mode == Mode.CHOOSE) a.options.indices.filter { it != a.correct && it !in view.removed }.drop(1).take(1) else emptyList(); set { copy(removed = removed + drop) }; accepting = false; speak(l, ClassState.GIVING_HINT) { waitNow() } }
    private fun skip() { val r = run; if (r != null) results += ClassResult(r.a, null, r.help, null, view.phase); accepting = false; next() }
    private fun kindOf(a: Activity) = when (a.type) { QuizType.FILL_SENTENCE, QuizType.ORDER_WORDS, QuizType.FIND_ERROR -> AnswerKind.GRAMMAR; QuizType.FIND_LETTER, QuizType.FILL_SYLLABLE, QuizType.FILL_WORD, QuizType.ORDER_LETTERS, QuizType.MATCH, QuizType.DICTATION -> AnswerKind.READING; QuizType.LISTEN_SHOW, QuizType.PICK_IMAGE, QuizType.CATEGORY -> AnswerKind.VOCABULARY; else -> AnswerKind.COMPREHENSION }

    // ---------- Demandes de l'enfant
    private fun interject(lines: List<Line>, slow: Boolean = false, panel: Boolean = false) { val h = hold(); accepting = false; speak(lines, ClassState.PLAYING_AUDIO, slow) { resume(h, true); if (panel) set { copy(questions = true) } } }
    /** Ce que l'enfant regarde ou écoute en ce moment. */
    private fun current(): Line? = view.line ?: run?.a?.ask ?: beat?.lines?.lastOrNull()
    private fun focus(w: Word?): Word? = w ?: (run?.a?.wordId ?: beat?.wordId)?.let { id -> words.find { it.id == id } }
    private fun ask(q: ChildRequest, named: Word?) { set { copy(questions = false) }; val w = focus(named); val b = { x: Word -> Board(x.display, listOfNotNull(x.image), x.ar) }; val r = run; val secret = named == null && r != null && accepting && r.a.mode == Mode.CHOOSE
        val replay = { slow: Boolean -> val l = current(); if (view.line != null) { val rest = listOf(view.line!!) + queue; speak(rest.map { if (slow) it.copy(slow = true) else it }, view.state, slow, after) } else if (l != null) interject(if (r != null && accepting && r.help >= 2 && r.a.mode == Mode.SPEAK) listOfNotNull(model(r.a)) else listOf(l), slow) else Unit }
        when (q) {
            ChildRequest.REPEAT -> replay(false); ChildRequest.SLOWER -> replay(true)
            ChildRequest.AGAIN -> { val i = at; if (r != null && accepting) replay(false) else if (beat != null) go(i) }
            ChildRequest.NOT_UNDERSTOOD -> { r?.let { it.help = maxOf(it.help, 1) }; set { copy(showArabic = true) }; interject(listOf(bank("otherWay")) + (r?.a?.explain ?: emptyList()).ifEmpty { beat?.again.orEmpty() }.ifEmpty { listOfNotNull(current()?.copy(slow = true)) }) ; set { copy(showArabic = true) } }
            ChildRequest.WHAT, ChildRequest.SHOW -> if (w == null || secret) replay(false) else interject(listOf(Line(w.display, w.ar, w.tn, gesture = Gesture.POINT, board = b(w)), Line(w.exampleFr, w.exampleAr, board = b(w))))
            ChildRequest.HOW -> if (w == null || secret) replay(true) else interject(listOf(bank("listenMe"), Line(w.display, w.ar, slow = true, board = b(w).copy(mouth = beat?.sound)), Line(w.display, w.ar, board = b(w).copy(mouth = beat?.sound))))
            ChildRequest.EXAMPLE -> if (w == null || secret) replay(false) else interject(listOf(Line(w.exampleFr, w.exampleAr, board = Board(w.exampleFr, listOfNotNull(w.image), w.exampleAr))))
            ChildRequest.TRANSLATE -> { set { copy(showArabic = true) }; replay(false); set { copy(showArabic = true) } }
            ChildRequest.DONE -> on(ClassEvent.Continue)
            ChildRequest.REVIEW -> { val i = beats.indexOfFirst { it.phase == Phase.DISCOVER }; if (i >= 0) { accepting = false; speak(listOf(bank("reviewLesson")), ClassState.PLAYING_AUDIO) { go(i) } } else replay(false) }
            ChildRequest.ASK_ME -> { val x = extra(); if (x == null || at < 0) replay(false) else { beats.add(at + 1, Beat("extra_${turn++}", view.phase, listOf(bank("askYou")), x)); set { copy(total = beats.size) }; accepting = false; go(at + 1) } }
        } }
}
