package tn.monfrancais.domain

import kotlin.random.Random

enum class Mastery { NOT_STARTED, IN_PROGRESS, REINFORCE, MASTERED, TO_REVIEW }

/** Progression d'une compétence, par exemple « word:chat » ou « sound:ou ». Les jours sont des numéros de jour (epoch). */
data class SkillState(val skill: String, val box: Int = 0, val attempts: Int = 0, val successes: Int = 0, val streak: Int = 0, val lastDay: Long = 0, val dueDay: Long = 0) {
    val rate get() = if (attempts == 0) 0f else successes / attempts.toFloat()
}

/** Répétition espacée à boîtes : réussite, on espace ; échec, on revoit demain. Un échec ne supprime jamais les réussites. */
class SpacedRepetition(val intervals: List<Int> = listOf(1, 3, 7, 16, 35, 70)) {
    fun update(s: SkillState, success: Boolean, today: Long): SkillState {
        // Plusieurs réussites le même jour ne font monter que d'une boîte : c'est l'espacement qui compte.
        val advance = success && (s.box == 0 || today >= s.dueDay)
        val box = when { advance -> minOf(s.box + 1, intervals.size); success -> s.box; else -> maxOf(1, s.box - 1) }
        val due = when { advance -> today + intervals[box - 1]; success -> s.dueDay; else -> today + 1 }
        return s.copy(box = box, attempts = s.attempts + 1, successes = s.successes + if (success) 1 else 0, streak = if (success) s.streak + 1 else 0, lastDay = today, dueDay = due)
    }
    fun mastery(s: SkillState?, today: Long): Mastery = when {
        s == null || (s.attempts == 0 && (s.dueDay == 0L || today < s.dueDay)) -> Mastery.NOT_STARTED
        s.attempts >= 3 && s.rate < .6f -> Mastery.REINFORCE
        today >= s.dueDay -> Mastery.TO_REVIEW
        s.box >= 3 && s.rate >= .75f -> Mastery.MASTERED
        else -> Mastery.IN_PROGRESS
    }
}

enum class Feedback { CORRECT, HINT, REVEAL }

/**
 * Déroule une leçon. Premier échec : un indice et une version plus simple. Second échec : on montre la réponse,
 * puis l'exercice simplifié revient plus tard. L'enfant peut toujours avancer.
 */
class LessonRunner(steps: List<Step>, private val random: Random = Random.Default) {
    data class Item(val step: Step, val retry: Boolean = false)
    private val queue = steps.map { Item(it) }.toMutableList()
    var index = 0; private set
    var attemptsHere = 0; private set
    var correct = 0; private set
    var graded = 0; private set
    val missed = LinkedHashSet<String>()
    val size get() = queue.size
    val current get() = queue.getOrNull(index)
    val finished get() = index >= queue.size
    val stars get() = when { graded == 0 -> 3; correct >= graded * .85 -> 3; correct >= graded * .6 -> 2; else -> 1 }

    fun answer(ok: Boolean): Feedback {
        val item = current ?: return Feedback.CORRECT; attemptsHere++
        if (attemptsHere == 1 && !item.retry) { graded++; if (ok) correct++ else item.step.skill?.let { missed += it } }
        return when {
            ok -> Feedback.CORRECT
            attemptsHere == 1 -> { queue[index] = item.copy(step = simplify(item.step, random)); Feedback.HINT }
            else -> { if (!item.retry) queue.add(minOf(index + 3, queue.size), Item(simplify(item.step, random), true)); Feedback.REVEAL }
        }
    }
    fun next() { if (!finished) { index++; attemptsHere = 0 } }
    fun previous() { if (index > 0) { index--; attemptsHere = 0 } }
    fun restore(i: Int) { index = i.coerceIn(0, maxOf(0, queue.size - 1)) }

    companion object {
        fun simplify(s: Step, r: Random): Step = when (s) {
            is Choice -> if (s.options.size > 2) { val o = listOf(s.options[s.correct], s.options.filterIndexed { i, _ -> i != s.correct }.random(r)).shuffled(r); s.copy(options = o, correct = o.indexOf(s.options[s.correct])) } else s
            // Épeler devient remettre les lettres en ordre.
            is Spell -> if (s.answer.length in 2..9 && ' ' !in s.answer) Order("Mets les lettres dans l'ordre.", "رتّب الحروف.", s.answer.map { it.toString() }, s.answer, "", s.image, s.hintAr, s.skill) else s
            else -> s
        }
        /** Les bonnes réponses ne doivent pas toujours être à la même place. */
        fun shuffled(s: Step, r: Random): Step = if (s is Choice && s.options.map { it.text } != listOf("Vrai", "Faux")) { val o = s.options.shuffled(r); s.copy(options = o, correct = o.indexOf(s.options[s.correct])) } else s
    }
}

/** Compare une réponse écrite et explique la différence sans juger. */
object WritingChecker {
    enum class Kind { EXACT, ACCENT, ONE_LETTER, DIFFERENT }
    data class Result(val kind: Kind, val firstDifference: Int, val messageFr: String, val messageAr: String)
    fun check(answer: String, typed: String): Result {
        if (French.sameWriting(answer, typed)) return Result(Kind.EXACT, -1, "Très bien !", "ممتاز!")
        val i = answer.lowercase().commonPrefixWith(typed.lowercase()).length
        if (French.sameExceptAccents(answer, typed)) return Result(Kind.ACCENT, i, "Presque ! Regarde bien l'accent.", "تقريبا! انتبه إلى العلامة فوق الحرف.")
        val d = distance(answer.lowercase(), typed.lowercase())
        return if (d == 1) Result(Kind.ONE_LETTER, i, "Presque ! Il y a une lettre à revoir.", "تقريبا! هناك حرف واحد للمراجعة.")
        else Result(Kind.DIFFERENT, i, "Écoute encore une fois.", "اسمع مرة أخرى.")
    }
    fun distance(a: String, b: String): Int {
        var p = IntArray(b.length + 1) { it }
        for (i in 1..a.length) { val c = IntArray(b.length + 1); c[0] = i; for (j in 1..b.length) c[j] = minOf(p[j] + 1, c[j - 1] + 1, p[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1); p = c }
        return p[b.length]
    }
}

class Recommender(private val lib: Library, private val srs: SpacedRepetition = SpacedRepetition()) {
    /** Prochaine leçon : la première non terminée à partir du niveau de départ, puis celles laissées avant. */
    fun nextLesson(done: Set<String>, startLevel: Int = 0): Lesson? {
        val path = path(); return path.firstOrNull { it.id !in done && it.level >= startLevel } ?: path.firstOrNull { it.id !in done } ?: path.firstOrNull()
    }
    /** Parcours mêlé : lettres, mots, phrases et sons avancent ensemble, au lieu de 26 lettres d'affilée. */
    fun path(): List<Lesson> {
        val tracks = listOf(
            lib.module("decouverte"), lib.module("alphabet"), lib.module("vocabulaire").sortedBy { it.trimester }, lib.module("phrases").sortedBy { it.trimester },
            lib.module("syllabes"), lib.module("phonetique").sortedBy { it.trimester }, lib.module("conversation").sortedBy { it.trimester }, lib.module("lecture"), lib.module("grammaire", "conjugaison"), lib.module("ecriture"), lib.module("histoires"), lib.module("reflexion"))
        val cursors = IntArray(tracks.size); val out = LinkedHashSet<Lesson>(); val start = intArrayOf(0, 1, 2, 2, 4, 5, 6, 8, 9, 10, 7, 6)
        var round = 0
        while (out.size < lib.lessons.size && round < 400) {
            tracks.forEachIndexed { t, l -> val take = if (t == 0) 1 else if (t == 1) 2 else 1; if (round >= start[t]) repeat(take) { l.getOrNull(cursors[t])?.let { out += it; cursors[t]++ } } }
            round++
        }
        out += lib.lessons
        return out.toList()
    }
    fun due(states: Collection<SkillState>, today: Long, limit: Int = 12): List<SkillState> =
        states.filter { srs.mastery(it, today).let { m -> m == Mastery.TO_REVIEW || m == Mastery.REINFORCE } }.sortedWith(compareBy({ it.rate }, { it.dueDay })).take(limit)

    /** Transforme des compétences à revoir en une courte séance d'exercices. */
    fun revision(skills: List<String>, r: Random = Random.Default): List<Step> = skills.flatMap { exercisesFor(it, r) }

    fun exercisesFor(skill: String, r: Random = Random.Default): List<Step> {
        val (kind, id) = skill.split(":", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        return when (kind) {
            "word" -> lib.wordById[id]?.let { w -> listOf(WordCard(id), Games.listenImage(lib, w, r), Repeat(w.display, w.ar, w.image)) }
            "sound" -> lib.soundById[id]?.let { s -> val w = lib.wordById[s.words.random(r)]!!
                listOf(Explain(s.tipFr, s.tipAr, s.tipTn, say = "sound:$id", sound = id), Repeat(w.display, w.ar, w.image, id), Games.soundInWord(lib, s, r)) }
            "letter" -> lib.letters.find { it.id == id }?.let { listOf(LetterCard(id), Games.letterByEar(lib, it, r)) }
            "write" -> if (lib.letters.any { it.id == id }) listOf(Trace(id)) else null
            "gloss" -> lib.glossary.sense(id)?.let { s -> listOfNotNull(meaning(s, r), lib.examples(s).firstOrNull()?.let { Explain(it.fr, it.ar) }) }
            "text", "syll" -> lib.lessons.firstOrNull { it.skill == skill }?.steps?.filter { it is SyllableCard || it is Read || it is Choice }?.take(4)
            else -> null
        } ?: emptyList()
    }
    /** Retrouver le sens d'un mot cherché par l'enfant, parmi des mots de même nature. */
    private fun meaning(s: Sense, r: Random): Choice { val others = lib.glossary.senses.filter { it.cls == s.cls && it.ar != s.ar && it.ar.length < 24 }.shuffled(r).distinctBy { it.ar }.take(2)
        val o = (others.map { Option(it.ar) } + Option(s.ar)).shuffled(r); return Choice("Que veut dire « ${s.fr} » ?", "ما معنى هذه الكلمة؟", o, o.indexOfFirst { it.text == s.ar }, s.fr, s.word?.image, skill = "gloss:${s.fr}") }
}

/** Test de départ, facultatif : questions de plus en plus difficiles, arrêt après deux erreurs dans un même palier. */
class PlacementTest(lib: Library, r: Random = Random.Default) {
    val steps: List<Pair<Int, Choice>> = run {
        val w1 = lib.words.filter { it.level == 1 && it.image != null && it.theme in setOf("animaux", "aliments", "maison") }
        val gr = lib.module("grammaire").flatMap { it.steps }.filterIsInstance<Choice>(); val tx = lib.module("lecture").filter { it.steps.any { s -> s is Read && lib.textById[s.textId]?.level == 1 } }
        val out = ArrayList<Pair<Int, Choice>>()
        lib.letters.filter { it.id in "amsr" }.shuffled(r).take(2).forEach { out += 1 to Games.letterByEar(lib, it, r) }
        w1.shuffled(r).take(2).forEach { out += 2 to Games.listenImage(lib, it, r) }
        lib.module("syllabes").take(3).flatMap { it.steps }.filterIsInstance<Choice>().shuffled(r).take(2).forEach { out += 3 to (LessonRunner.shuffled(it, r) as Choice) }
        w1.shuffled(r).take(2).forEach { out += 4 to Games.readWord(lib, it, r) }
        gr.shuffled(r).take(2).forEach { out += 5 to (LessonRunner.shuffled(it, r) as Choice) }
        tx.shuffled(r).take(2).forEach { l -> val t = lib.textById[(l.steps.first { it is Read } as Read).textId]!!; l.steps.filterIsInstance<Choice>().firstOrNull()?.let { q ->
            out += 6 to (LessonRunner.shuffled(q.copy(promptFr = t.sentences.joinToString(" ") { it.fr } + "\n" + q.promptFr, say = null), r) as Choice) } }
        out
    }
    private val ok = HashMap<Int, Int>(); private val ko = HashMap<Int, Int>()
    var index = 0; private set
    val finished get() = index >= steps.size || ko.values.any { it >= 2 }
    fun answer(correct: Boolean) { val l = steps[index].first; (if (correct) ok else ko).merge(l, 1, Int::plus); index++ }
    /** Niveau de la leçon de départ conseillée (0 = depuis le début). */
    val level: Int get() { var l = 0; for (k in 1..6) if ((ok[k] ?: 0) >= 2) l = k else break; return when (l) { 0, 1 -> l; 2 -> 2; 3 -> 3; 4 -> 4; 5 -> 5; else -> 6 } }
    val acquired get() = ok.filter { (k, v) -> v > (ko[k] ?: 0) }.keys.sorted(); val toWork get() = steps.map { it.first }.distinct() - acquired.toSet()
}
