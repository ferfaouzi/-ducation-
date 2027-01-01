package tn.monfrancais.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.MessageDigest

/** Format des packs de contenu. Voir docs/CONTENT_SCHEMA.md. */
val ContentJson = Json { ignoreUnknownKeys = true; encodeDefaults = false; explicitNulls = false; classDiscriminator = "type" }

const val CONTENT_SCHEMA_VERSION = 1

@Serializable
data class ContentPack(
    val schema: Int, val id: String, val version: Int, val titleFr: String, val titleAr: String,
    val words: List<Word> = emptyList(), val phrases: List<Phrase> = emptyList(), val letters: List<Letter> = emptyList(),
    val sounds: List<Sound> = emptyList(), val themes: List<Theme> = emptyList(), val texts: List<ReadingText> = emptyList(),
    val dialogues: List<Dialogue> = emptyList(), val riddles: List<Riddle> = emptyList(), val lessons: List<Lesson> = emptyList(), val classes: List<ClassSession> = emptyList(), val classPhrases: Map<String, List<Line>> = emptyMap(),
    val book: List<BookUnit> = emptyList(),
    val glossary: List<Gloss> = emptyList(), val expressions: List<Gloss> = emptyList(), val relations: List<Relation> = emptyList(), val verbs: List<VerbTable> = emptyList(),
)

@Serializable data class SourceInfo(val status: String, val reference: String, val year: String? = null) {
    /** official_verified : contenu officiel vérifié ; aligned : aligné ; tout le reste : complémentaire. */
    val kind get() = when (status) { "official_verified" -> SourceKind.OFFICIAL; "aligned" -> SourceKind.ALIGNED; else -> SourceKind.COMPLEMENTARY }
}
enum class SourceKind { OFFICIAL, ALIGNED, COMPLEMENTARY }

@Serializable data class Word(
    val id: String, val fr: String, val display: String = fr, val ar: String, val tn: String? = null, val syllables: List<String> = listOf(fr),
    val theme: String, val image: String? = null, val exampleFr: String = "", val exampleAr: String = "", val level: Int = 1, val cls: String = "nom",
    val gender: String? = null, val plural: String? = null, val opposite: String? = null,
)
@Serializable data class Phrase(val id: String, val fr: String, val ar: String, val theme: String, val image: String? = null, val level: Int = 1)
@Serializable data class Letter(val id: String, val name: String, val vowel: Boolean, val words: List<String>, val tipFr: String, val tipAr: String)
@Serializable data class Mouth(val open: Float, val round: Float, val front: Float, val height: Float, val nasal: Boolean)
@Serializable data class Sound(
    val id: String, val ipa: String, val spellings: String, val mouth: Mouth, val words: List<String>, val contrast: String? = null,
    val tipFr: String, val tipAr: String, val tipTn: String? = null,
)
@Serializable data class Theme(val id: String, val fr: String, val ar: String, val image: String? = null, val trimester: Int = 1)
@Serializable data class Sentence(val fr: String, val ar: String, val wordStartsMs: List<Int>? = null)
@Serializable data class ReadingText(val id: String, val level: Int, val titleFr: String, val titleAr: String, val image: String? = null, val sentences: List<Sentence>, val vocab: List<String> = emptyList())
@Serializable data class Turn(val fr: String, val ar: String, val answers: List<String>, val wrong: String)
@Serializable data class Dialogue(val id: String, val titleFr: String, val titleAr: String, val image: String? = null, val turns: List<Turn>)
@Serializable data class Riddle(val fr: String, val ar: String, val answer: String, val wrong: List<String>)

@Serializable data class Lesson(
    val id: String, val titleFr: String, val titleAr: String, val level: Int, val grade: String = "TN_PRIMARY_3", val module: String, val theme: String = "",
    val trimester: Int = 1, val objectiveFr: String = "", val objectiveAr: String = "", val image: String? = null, val skill: String = "lesson:$id",
    val source: SourceInfo, val offline: Boolean = true, val steps: List<Step>,
)

@Serializable data class Option(val text: String? = null, val image: String? = null, val say: String? = null)

/** Une étape de leçon. Les jeux et les tests produisent les mêmes étapes, donc un seul moteur les affiche toutes. */
@Serializable sealed class Step { open val skill: String? get() = null; val graded get() = this is Choice || this is Order || this is Spell || this is Answer || this is Copy }

@Serializable @SerialName("explain") data class Explain(val textFr: String, val textAr: String, val textTn: String? = null, val image: String? = null, val say: String? = null, val sound: String? = null, val example: String? = null) : Step()
@Serializable @SerialName("word") data class WordCard(val wordId: String) : Step()
@Serializable @SerialName("letter") data class LetterCard(val letter: String) : Step()
@Serializable @SerialName("syllables") data class SyllableCard(val consonant: String, val items: List<String>) : Step()
@Serializable @SerialName("conjugation") data class Conjugation(val verb: String, val ar: String, val forms: List<String>) : Step()
@Serializable @SerialName("repeat") data class Repeat(val expected: String, val ar: String? = null, val image: String? = null, val target: String? = null) : Step()
@Serializable @SerialName("compare") data class Compare(val a: String, val b: String, val soundA: String, val soundB: String, val textFr: String, val textAr: String) : Step()
@Serializable @SerialName("choice") data class Choice(val promptFr: String, val promptAr: String, val options: List<Option>, val correct: Int, val say: String? = null, val image: String? = null, val explainFr: String? = null, override val skill: String? = null) : Step()
@Serializable @SerialName("order") data class Order(val promptFr: String, val promptAr: String, val pieces: List<String>, val answer: String, val sep: String = " ", val image: String? = null, val hintAr: String? = null, override val skill: String? = null) : Step()
@Serializable @SerialName("spell") data class Spell(val answer: String, val say: String = answer, val hintAr: String? = null, val image: String? = null, override val skill: String? = null) : Step()
@Serializable @SerialName("copy") data class Copy(val text: String, val ar: String? = null) : Step()
@Serializable @SerialName("answer") data class Answer(val questionFr: String, val questionAr: String, val expected: String, override val skill: String? = null) : Step()
/** Question ouverte : l'enfant parle librement, rien n'est noté. [starters] aide à commencer, [exampleFr] est un exemple parmi d'autres. */
@Serializable @SerialName("open") data class Open(val promptFr: String, val promptAr: String, val image: String? = null, val starters: List<String> = emptyList(), val exampleFr: String, val exampleAr: String) : Step()
enum class PaperKind { COPY, DICTATION }
/** Travail au stylo, sur le vrai cahier. */
@Serializable @SerialName("paper") data class Paper(val text: String, val ar: String? = null, val kind: PaperKind = PaperKind.COPY) : Step()
@Serializable @SerialName("trace") data class Trace(val letter: String) : Step()
@Serializable @SerialName("read") data class Read(val textId: String) : Step()
@Serializable @SerialName("dialogue") data class Talk(val dialogueId: String) : Step()
@Serializable @SerialName("memory") data class Memory(val wordIds: List<String>) : Step()
@Serializable @SerialName("bingo") data class Bingo(val wordIds: List<String>) : Step()
@Serializable @SerialName("puzzle") data class Puzzle(val wordId: String, val size: Int = 3) : Step()

@Serializable data class Country(
    val id: String, val fr: String, val ar: String, val capitalFr: String, val capitalAr: String? = null, val continent: String,
    val languagesFr: List<String> = emptyList(), val languagesAr: List<String> = emptyList(), val currencyFr: String? = null, val currencyAr: String? = null,
    val lat: Float, val lon: Float,
)
@Serializable data class Shape(val id: String, val rings: List<List<Int>>)
@Serializable data class Governorate(val id: String, val fr: String, val ar: String, val lat: Float, val lon: Float, val rings: List<List<Int>>)
@Serializable data class World(val updated: String, val scale: Int, val tunisiaScale: Int, val countries: List<Country>, val shapes: List<Shape>, val governorates: List<Governorate>)

/** Nom du fichier audio d'un texte : tout texte connu a son enregistrement, retrouvé sans table de correspondance. */
fun audioKey(text: String): String =
    MessageDigest.getInstance("SHA-1").digest(text.trim().toByteArray()).joinToString("") { "%02x".format(it) }.take(12)

/** Vue indexée sur l'ensemble des packs actifs. Un pack ajouté remplace les éléments de même identifiant. */
class Library(private val packs: List<ContentPack>, disabledLessons: Set<String> = emptySet()) {
    private fun <T> merge(get: (ContentPack) -> List<T>, id: (T) -> String) = LinkedHashMap<String, T>().apply { packs.forEach { p -> get(p).forEach { put(id(it), it) } } }
    val wordById = merge({ it.words }, { it.id }); val words = wordById.values.toList()
    val phrases = merge({ it.phrases }, { it.id }).values.toList()
    val letters = merge({ it.letters }, { it.id }).values.toList()
    val soundById = merge({ it.sounds }, { it.id }); val sounds = soundById.values.toList()
    val themes = merge({ it.themes }, { it.id }).values.toList()
    val textById = merge({ it.texts }, { it.id }); val texts = textById.values.toList()
    val dialogueById = merge({ it.dialogues }, { it.id }); val dialogues = dialogueById.values.toList()
    val riddles = packs.flatMap { it.riddles }
    val allLessons = merge({ it.lessons }, { it.id }).values.toList()
    val lessons = allLessons.filter { it.id !in disabledLessons }.sortedBy { MODULE_ORDER.indexOf(it.module).let { i -> if (i < 0) 99 else i } }
    val classById = merge({ it.classes }, { it.id }); val classes = classById.values.toList()
    val classPhrases: Map<String, List<Line>> = LinkedHashMap<String, List<Line>>().apply { packs.forEach { putAll(it.classPhrases) } }
    val book = merge({ it.book }, { it.id }).values.sortedBy { it.number }
    val bookPage = book.flatMap { u -> u.pages.map { it.id to (u to it) } }.toMap()
    val lessonById = allLessons.associateBy { it.id }
    /** Sens de chaque mot écrit dans l'application. */
    val glossary by lazy { Glossary(words, merge({ it.glossary }, { it.fr }).values.toList(), merge({ it.expressions }, { it.fr }).values.toList(), merge({ it.relations }, { it.fr }), merge({ it.verbs }, { it.verb })) }
    /** Traduction naturelle, écrite à la main, de chaque phrase du contenu. */
    val translations: Map<String, String> by lazy { HashMap<String, String>().apply { frenchTexts { fr, ar -> if (!ar.isNullOrBlank()) putIfAbsent(fr.trim(), ar) } } }
    /** Phrases traduites qui contiennent un mot, rangées par forme de base : elles servent d'exemples. */
    /** Textes et sens déjà simplifiés pour la recherche du professeur. */
    val phraseKeys: List<Pair<String, String>> by lazy { translations.keys.filter { ' ' in it && it.length > 6 }.map { it to Tutor.plain(it) } }
    val arabicKeys: List<Pair<Sense, String>> by lazy { glossary.senses.map { it to Tutor.plain(it.ar) } }
    /** À appeler en arrière-plan : construit d'avance les index longs à préparer. */
    fun warm() { glossary; sentencesByWord; phraseKeys; arabicKeys }
    private val sentencesByWord: Map<String, List<String>> by lazy { val out = HashMap<String, ArrayList<String>>(); translations.keys.filter { it.length in 8..70 && ' ' in it && it.last() in ".!?" }.sortedBy { kotlin.math.abs(it.length - 24) }.forEach { t -> glossary.read(t).mapNotNull { it.sense }.map { it.base ?: it.fr }.distinct().forEach { b -> out.getOrPut(b) { ArrayList() }.let { l -> if (l.size < 12) l += t } } }; out }
    /** Exemples pour un mot : d'abord ceux qui portent la même forme, du plus court au plus long. */
    fun examples(s: Sense, except: String? = null, limit: Int = 3): List<Line> { val own = s.word?.takeIf { it.exampleFr.isNotBlank() && !it.exampleAr.isNullOrBlank() }?.let { Line(it.exampleFr, it.exampleAr!!) }
        val others = (sentencesByWord[s.base ?: s.fr] ?: emptyList()).filter { it != except }.sortedBy { t -> if (glossary.read(t).any { it.sense?.fr == s.fr }) 0 else 1 }.map { Line(it, translations.getValue(it)) }
        return (listOfNotNull(own?.takeIf { it.fr != except }) + others).distinctBy { it.fr }.take(limit) }
    /** Passe sur chaque texte français montré à l'enfant, avec sa traduction quand elle existe. */
    /** Phrase à trou construite avec un exemple où le mot est écrit une seule fois, avec ce sens. */
    fun cloze(s: Sense, e: Line): Pair<String, Line>? { val r = glossary.read(e.fr); val hit = r.filter { it.sense?.let { x -> x.fr == s.fr || (x.base ?: x.fr) == (s.base ?: s.fr) } == true }; if (hit.size != 1 || r.count { it.isWord } < 3) return null; return r.joinToString("") { if (it === hit[0]) "_____" else it.text } to e }
    fun frenchTexts(f: (String, String?) -> Unit) {
        words.forEach { f(it.display, it.ar); f(it.fr, it.ar); if (it.exampleFr.isNotBlank()) f(it.exampleFr, it.exampleAr) }; phrases.forEach { f(it.fr, it.ar) }; letters.forEach { f(it.tipFr, it.tipAr) }; sounds.forEach { f(it.tipFr, it.tipAr) }; themes.forEach { f(it.fr, it.ar) }
        texts.forEach { t -> f(t.titleFr, t.titleAr); t.sentences.forEach { f(it.fr, it.ar) } }; riddles.forEach { f(it.fr, it.ar) }
        dialogues.forEach { d -> f(d.titleFr, d.titleAr); d.turns.forEach { t -> f(t.fr, t.ar); t.answers.forEach { f(it, null) }; f(t.wrong, null) } }
        allLessons.forEach { l -> f(l.titleFr, l.titleAr); f(l.objectiveFr, l.objectiveAr); l.steps.forEach { s -> when (s) {
            is Explain -> { f(s.textFr, s.textAr); s.example?.let { f(it, null) } }; is Repeat -> f(s.expected, s.ar); is Compare -> f(s.textFr, s.textAr); is Choice -> { f(s.promptFr, s.promptAr); s.options.forEach { o -> o.text?.let { f(it, null) } }; s.explainFr?.let { f(it, null) } }
            is Order -> { f(s.promptFr, s.promptAr); if (s.sep.isNotEmpty()) s.answer.lines().forEach { f(it, null) } }; is Spell -> f(s.answer, s.hintAr); is Copy -> f(s.text, s.ar); is Answer -> { f(s.questionFr, s.questionAr); f(s.expected, null) }; is Conjugation -> s.forms.forEach { f(it, null) }; is Open -> { f(s.promptFr, s.promptAr); f(s.exampleFr, s.exampleAr); s.starters.forEach { f(it, null) } }; is Paper -> f(s.text, s.ar); else -> Unit } } }
        bookTexts(book, f)
        fun line(l: Line) = f(l.fr, l.ar)
        fun act(a: Activity) { (listOfNotNull(a.lead, a.ask, a.simple, a.confirm, a.model) + a.hints + a.explain + a.notes.filterNotNull() + a.partial.map { it.line } + a.errors.map { it.line }).forEach(::line); a.options.forEach { o -> o.text?.let { f(it, null) } }; a.review?.let { act(it) } }
        classPhrases.values.flatten().forEach(::line); classes.forEach { c -> f(c.titleFr, c.titleAr); f(c.objectiveFr, c.objectiveAr); c.beats.forEach { b -> (b.lines + b.again).forEach(::line); b.activity?.let { act(it) } }; c.recall.forEach { act(it) } }
    }
    fun module(vararg m: String) = lessons.filter { it.module in m }

    companion object { val MODULE_ORDER = listOf("decouverte", "alphabet", "syllabes", "phonetique", "vocabulaire", "phrases", "grammaire", "conjugaison", "lecture", "histoires", "ecriture", "conversation", "reflexion") }
}

object ContentValidator {
    data class Issue(val where: String, val message: String)

    fun check(pack: ContentPack, base: Library? = null, hasImage: (String) -> Boolean = { true }, hasAudio: (String) -> Boolean = { true }): List<Issue> {
        val out = ArrayList<Issue>()
        if (pack.schema != CONTENT_SCHEMA_VERSION) out += Issue(pack.id, "Version de schéma inconnue : ${pack.schema}")
        val words = pack.words.map { it.id }.toSet() + (base?.wordById?.keys ?: emptySet())
        val texts = pack.texts.map { it.id }.toSet() + (base?.textById?.keys ?: emptySet())
        val dialogues = pack.dialogues.map { it.id }.toSet() + (base?.dialogueById?.keys ?: emptySet())
        fun dup(kind: String, ids: List<String>) = ids.groupingBy { it }.eachCount().filter { it.value > 1 }.keys.forEach { out += Issue("$kind $it", "Identifiant en double") }
        dup("mot", pack.words.map { it.id }); dup("leçon", pack.lessons.map { it.id }); dup("texte", pack.texts.map { it.id })
        pack.words.forEach { w ->
            if (w.ar.isBlank()) out += Issue("mot ${w.id}", "Traduction manquante")
            if (w.image == null || !hasImage(w.image)) out += Issue("mot ${w.id}", "Image manquante")
            if (!hasAudio(w.display)) out += Issue("mot ${w.id}", "Audio manquant")
        }
        pack.phrases.forEach { if (!hasAudio(it.fr)) out += Issue("phrase ${it.id}", "Audio manquant") }
        pack.texts.forEach { t -> t.sentences.forEach { if (!hasAudio(it.fr)) out += Issue("texte ${t.id}", "Audio manquant : ${it.fr}") } }
        pack.lessons.forEach { l ->
            if (l.steps.isEmpty()) out += Issue("leçon ${l.id}", "Aucune étape")
            if (l.source.reference.isBlank()) out += Issue("leçon ${l.id}", "Source non renseignée")
            l.steps.forEachIndexed { i, s ->
                val at = "leçon ${l.id}, étape ${i + 1}"
                fun w(id: String) { if (id !in words) out += Issue(at, "Mot inconnu : $id") }
                when (s) {
                    is WordCard -> w(s.wordId); is Memory -> s.wordIds.forEach(::w); is Bingo -> s.wordIds.forEach(::w); is Puzzle -> w(s.wordId)
                    is Read -> if (s.textId !in texts) out += Issue(at, "Texte inconnu : ${s.textId}")
                    is Talk -> if (s.dialogueId !in dialogues) out += Issue(at, "Dialogue inconnu : ${s.dialogueId}")
                    is Choice -> {
                        if (s.correct !in s.options.indices || s.options.size < 2) out += Issue(at, "Choix invalide")
                        if (s.options.distinct().size != s.options.size) out += Issue(at, "Deux choix identiques")
                        s.options.forEach { o -> if (o.image != null && !hasImage(o.image)) out += Issue(at, "Image manquante : ${o.image}") }
                        s.say?.let { if (!hasAudio(it)) out += Issue(at, "Audio manquant : $it") }
                    }
                    is Order -> if (s.pieces.joinToString(s.sep) != s.answer) out += Issue(at, "Les morceaux ne forment pas la réponse")
                    is Repeat -> if (!hasAudio(s.expected)) out += Issue(at, "Audio manquant : ${s.expected}")
                    else -> Unit
                }
            }
        }
        out += checkBook(pack.book, pack.letters.map { it.id }.toSet() + (base?.letters?.map { it.id } ?: emptyList()), hasImage, hasAudio)
        val classes = pack.classes.map { it.id }.toSet() + (base?.classById?.keys ?: emptySet()); val lessons = pack.lessons.map { it.id }.toSet() + (base?.lessonById?.keys ?: emptySet()); val sounds = pack.sounds.map { it.id }.toSet() + (base?.soundById?.keys ?: emptySet())
        dup("séance", pack.classes.map { it.id })
        fun line(at: String, l: Line, translated: Boolean = true) { if (l.fr.isBlank()) out += Issue(at, "Phrase vide"); if (!hasAudio(l.audio)) out += Issue(at, "Audio manquant : ${l.audio}"); if (translated && l.ar.isBlank()) out += Issue(at, "Traduction manquante : ${l.fr}"); l.board?.let { b -> b.images.forEach { if (!hasImage(it)) out += Issue(at, "Image manquante : $it") }; if (b.mouth != null && b.mouth !in sounds) out += Issue(at, "Son inconnu : ${b.mouth}"); if (b.text != null && b.text.count { it == '[' } != b.text.count { it == ']' }) out += Issue(at, "Crochets non fermés : ${b.text}") } }
        fun activity(at: String, a: Activity, skills: Set<String>, depth: Int = 0) {
            a.model?.let { line(at, it, false) }; (listOfNotNull(a.lead, a.ask, a.simple, a.confirm) + a.hints + a.explain + a.notes.filterNotNull() + a.partial.map { it.line } + a.errors.map { it.line }).forEach { line(at, it) }
            a.accept.forEach { if (a.model == null && it == a.accept[0] && !hasAudio(it)) out += Issue(at, "Audio manquant : $it") }
            if (a.options.isNotEmpty() && (a.correct !in a.options.indices || a.options.size < 2 || a.options.distinct().size != a.options.size)) out += Issue(at, "Choix invalide")
            a.options.forEach { o -> if (o.image != null && !hasImage(o.image)) out += Issue(at, "Image manquante : ${o.image}"); if (o.image == null && o.text == null) out += Issue(at, "Choix vide") }
            if (a.notes.isNotEmpty() && a.notes.size != a.options.size) out += Issue(at, "Il faut une note par choix")
            when (a.mode) { Mode.CHOOSE -> if (a.options.isEmpty()) out += Issue(at, "Aucune réponse possible"); Mode.ORDER -> if (a.pieces.joinToString(a.sep) != a.answer) out += Issue(at, "Les morceaux ne forment pas la réponse"); Mode.SPEAK -> { a.accept.firstOrNull()?.let { if (!AnswerJudge.judge(a, Recognition(it)).kind.good) out += Issue(at, "Le modèle n'est pas accepté : $it") }; if (a.options.isEmpty() && a.type !in setOf(QuizType.LISTEN_REPEAT, QuizType.LOOK_SAY, QuizType.OPEN)) out += Issue(at, "Aucune réponse à toucher si le micro manque") } }
            if (a.hints.isEmpty() && a.mode != Mode.SPEAK) out += Issue(at, "Aucun indice"); if (a.wordId != null && a.wordId !in words) out += Issue(at, "Mot inconnu : ${a.wordId}"); if (skills.isNotEmpty() && a.skill !in skills) out += Issue(at, "Compétence non déclarée : ${a.skill}")
            a.review?.let { if (depth < 2) activity("$at, révision", it, skills, depth + 1) } }
        pack.classPhrases.forEach { (k, l) -> l.forEach { line("phrase du professeur $k", it) } }
        pack.classes.forEach { c -> val at = "séance ${c.id}"; val sk = c.skills.map { it.id }.toSet()
            if (c.version < 1) out += Issue(at, "Version invalide : ${c.version}"); if (c.source.reference.isBlank()) out += Issue(at, "Source non renseignée"); if (c.beats.isEmpty()) out += Issue(at, "Aucune étape"); if (c.minutes !in 5..30) out += Issue(at, "Durée invalide : ${c.minutes}")
            c.beats.groupingBy { it.id }.eachCount().filter { it.value > 1 }.keys.forEach { out += Issue(at, "Étape en double : $it") }; c.prerequisites.forEach { if (it !in classes && it !in lessons) out += Issue(at, "Prérequis inconnu : $it") }; if (c.id in c.prerequisites) out += Issue(at, "Une séance ne peut pas dépendre d'elle-même"); c.next?.let { if (it !in classes) out += Issue(at, "Séance suivante inconnue : $it") }; c.wordIds.forEach { if (it !in words) out += Issue(at, "Mot inconnu : $it") }
            c.beats.forEach { b -> val w = "$at, étape ${b.id}"; (b.lines + b.again).forEach { line(w, it) }; if (b.wordId != null && b.wordId !in words) out += Issue(w, "Mot inconnu : ${b.wordId}"); if (b.sound != null && b.sound !in sounds) out += Issue(w, "Son inconnu : ${b.sound}"); b.activity?.let { activity(w, it, sk) }; if (b.lines.isEmpty() && b.activity == null && b.slot == null) out += Issue(w, "Étape vide") }; c.recall.forEach { activity("$at, rappel ${it.id}", it, sk) } }
        return out
    }
}
