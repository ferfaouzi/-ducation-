package tn.monfrancais.domain

import kotlin.random.Random

enum class GameType(val fr: String, val ar: String, val image: String, val goalFr: String, val goalAr: String) {
    LETTER("Trouver la lettre", "جد الحرف", "1f524", "Reconnaître une lettre entendue", "التعرف على الحرف المسموع"),
    SOUND("Trouver le son", "جد الصوت", "1f442", "Reconnaître un son dans un mot", "التعرف على الصوت في الكلمة"),
    MEMORY("Memory", "لعبة الذاكرة", "1f9e0", "Associer image et mot", "ربط الصورة بالكلمة"),
    PUZZLE("Puzzle", "أحجية الصور", "1f9e9", "Reconstituer une image et lire son nom", "تركيب صورة وقراءة اسمها"),
    IMAGE_WORD("Image et mot", "الصورة والكلمة", "1f4d6", "Lire le mot de l'image", "قراءة كلمة الصورة"),
    LISTEN("Écoute et choisis", "اسمع واختر", "1f3a7", "Comprendre un mot entendu", "فهم كلمة مسموعة"),
    MYSTERY("Mot mystère", "الكلمة السرية", "1f50d", "Écrire un mot à partir d'un indice", "كتابة كلمة من خلال دليل"),
    LETTERS("Lettres mélangées", "حروف مختلطة", "270f", "Remettre les lettres en ordre", "ترتيب الحروف"),
    SYLLABLES("Syllabes mélangées", "مقاطع مختلطة", "1f4ac", "Remettre les syllabes en ordre", "ترتيب المقاطع"),
    SENTENCE("Phrase mélangée", "جملة مختلطة", "1f4dd", "Construire une phrase", "بناء جملة"),
    ODD("Trouver l'intrus", "جد الدخيل", "1f98a", "Classer les mots par thème", "تصنيف الكلمات"),
    TRUE_FALSE("Vrai ou faux", "صحيح أم خطأ", "2705", "Vérifier le nom d'une image", "التحقق من اسم الصورة"),
    RIDDLE("Devinettes", "ألغاز", "2753", "Comprendre une petite description", "فهم وصف قصير"),
    FLAGS("Les drapeaux", "الأعلام", "flag_tn", "Reconnaître un pays", "التعرف على بلد"),
    CAPITALS("Les capitales", "العواصم", "1f5fa", "Associer pays et capitale", "ربط البلد بالعاصمة"),
    DIALOGUE("Dialogue à compléter", "أكمل الحوار", "1f4ac", "Choisir la bonne réponse", "اختيار الإجابة المناسبة"),
    DICTATION("Dictée ludique", "إملاء ممتع", "270d", "Écrire un mot entendu", "كتابة كلمة مسموعة"),
    BINGO("Bingo des mots", "بينغو الكلمات", "1f3af", "Reconnaître vite des mots entendus", "التعرف على كلمات مسموعة"),
    ALPHABET("L'ordre de l'alphabet", "ترتيب الأبجدية", "1f4da", "Connaître l'ordre des lettres", "معرفة ترتيب الحروف"),
    COLORS("Les couleurs", "الألوان", "1f3a8", "Nommer les couleurs", "تسمية الألوان"),
    NUMBERS("Les nombres", "الأعداد", "n7", "Reconnaître les nombres", "التعرف على الأعداد"),
    ANIMALS("Les animaux", "الحيوانات", "1f981", "Nommer les animaux", "تسمية الحيوانات"),
}

object Games {
    private const val LISTEN_FR = "Écoute et choisis."; private const val LISTEN_AR = "اسمع واختر."
    private fun mix(correct: Option, wrong: List<Option>, r: Random, make: (List<Option>, Int) -> Choice): Choice { val o = (listOf(correct) + wrong).shuffled(r); return make(o, o.indexOf(correct)) }
    private fun others(lib: Library, w: Word, n: Int, r: Random, pool: List<Word> = lib.words): List<Word> {
        val seen = hashSetOf(w.image); val names = hashSetOf(w.fr); val out = ArrayList<Word>()
        for (x in pool.shuffled(r)) { if (out.size == n) break; if (x.image != null && x.image !in seen && x.fr !in names) { out += x; seen += x.image; names += x.fr } }
        return out
    }
    fun letterByEar(lib: Library, l: Letter, r: Random, n: Int = 3) = mix(Option(l.id.uppercase()), lib.letters.filter { it.id != l.id }.shuffled(r).take(n).map { Option(it.id.uppercase()) }, r) { o, c -> Choice("Écoute et choisis la lettre.", "اسمع واختر الحرف.", o, c, say = "letter:${l.id}", skill = "letter:${l.id}") }
    fun listenImage(lib: Library, w: Word, r: Random, n: Int = 2, pool: List<Word> = lib.words) = mix(Option(image = w.image), others(lib, w, n, r, pool).map { Option(image = it.image) }, r) { o, c -> Choice(LISTEN_FR, LISTEN_AR, o, c, say = w.display, skill = "word:${w.id}") }
    fun readWord(lib: Library, w: Word, r: Random, n: Int = 2, pool: List<Word> = lib.words) = mix(Option(w.fr, say = w.display), others(lib, w, n, r, pool).map { Option(it.fr, say = it.display) }, r) { o, c -> Choice("Quel est le bon mot ?", "ما هي الكلمة الصحيحة؟", o, c, image = w.image, skill = "word:${w.id}") }
    fun contains(s: Sound, w: Word) = w.id in s.words || s.spellings.split(",").map { it.trim() }.any { it.isNotEmpty() && it in w.fr }
    fun soundInWord(lib: Library, s: Sound, r: Random): Choice {
        val good = lib.wordById[s.words.random(r)]!!; val bad = lib.words.filter { it.level == 1 && !contains(s, it) }.shuffled(r).take(2)
        return mix(Option(good.fr, say = good.display), bad.map { Option(it.fr, say = it.display) }, r) { o, c -> Choice("Quel mot contient le son « ${s.id} » ?", "أي كلمة فيها الصوت ${s.id}؟", o, c, say = "sound:${s.id}", skill = "sound:${s.id}") }
    }
    private val token = Regex("[^ ]+(?: [?!:;])?")
    private fun tokens(s: String) = token.findAll(s).map { it.value }.toList()

    /** [level] de 1 à 3 : plus de choix et des mots plus longs. */
    fun build(type: GameType, lib: Library, world: World?, level: Int, r: Random = Random.Default, count: Int = 6): List<Step> {
        val pic = lib.words.filter { it.image != null && it.level <= level && it.theme !in setOf("mois", "temps") }
        val n = level + 1; fun pick(k: Int = count, f: (Word) -> Boolean = { true }) = pic.filter(f).shuffled(r).take(k)
        return when (type) {
            GameType.LETTER -> lib.letters.shuffled(r).take(count).map { letterByEar(lib, it, r, n) }
            GameType.SOUND -> lib.sounds.shuffled(r).take(count).map { soundInWord(lib, it, r) }
            GameType.MEMORY -> listOf(Memory(distinctImages(pic.shuffled(r), 2 + level * 2).map { it.id }))
            GameType.PUZZLE -> pick(2).map { Puzzle(it.id, if (level == 1) 2 else 3) }
            GameType.IMAGE_WORD -> pick().map { readWord(lib, it, r, n) }
            GameType.LISTEN -> pick().map { listenImage(lib, it, r, n) }
            GameType.MYSTERY -> pick(4) { it.fr.length in 3..(4 + level) && ' ' !in it.fr }.map { Spell(it.fr, it.display, it.ar, it.image, "word:${it.id}") }
            GameType.LETTERS -> pick { it.fr.length in 3..(4 + level) && ' ' !in it.fr && it.fr.toSet().size > 1 }.map { w -> Order("Mets les lettres dans l'ordre.", "رتّب الحروف.", w.fr.map { it.toString() }, w.fr, "", w.image, w.ar, "word:${w.id}") }
            GameType.SYLLABLES -> pick { it.syllables.size in 2..(1 + level) && it.syllables.joinToString("") == it.fr && it.syllables.toSet().size > 1 }.map { w -> Order("Mets les syllabes dans l'ordre.", "رتّب المقاطع.", w.syllables, w.fr, "", w.image, w.ar, "word:${w.id}") }
            GameType.SENTENCE -> lib.phrases.filter { tokens(it.fr).size in 3..(3 + level) }.shuffled(r).take(count).map { Order("Mets les mots dans le bon ordre.", "رتّب الكلمات.", tokens(it.fr), it.fr, " ", it.image, it.ar) }
            GameType.ODD -> { val th = pic.groupBy { it.theme }.filter { distinctImages(it.value, 4).size >= 3 }
                (0 until count).map { val (a, b) = th.keys.shuffled(r).let { it[0] to it[1] }; val ok = distinctImages(th[a]!!.shuffled(r), 3); val odd = th[b]!!.first { x -> ok.none { it.image == x.image } }; val t = lib.themes.find { it.id == a }
                    mix(Option(odd.fr, odd.image, odd.display), ok.map { Option(it.fr, it.image, it.display) }, r) { o, c -> Choice("Trouve l'intrus.", "جد الدخيل.", o, c, explainFr = "Les autres sont dans le thème : ${t?.fr ?: a}.") } } }
            GameType.TRUE_FALSE -> pick().map { w -> val truth = r.nextBoolean(); val shown = if (truth) w else others(lib, w, 1, r).first(); Choice("Vrai ou faux ? C'est : ${shown.display}.", "صحيح أم خطأ؟", listOf(Option("Vrai"), Option("Faux")), if (truth) 0 else 1, say = shown.display, image = w.image, explainFr = "C'est : ${w.display}.", skill = "word:${w.id}") }
            GameType.RIDDLE -> lib.riddles.shuffled(r).take(count).map { q -> val a = lib.wordById[q.answer]!!; mix(Option(a.fr, a.image, a.display), q.wrong.shuffled(r).take(n.coerceAtMost(3)).mapNotNull { lib.wordById[it] }.map { Option(it.fr, it.image, it.display) }, r) { o, c -> Choice(q.fr, q.ar, o, c, say = q.fr, skill = "word:${a.id}") } }
            GameType.FLAGS -> known(world, level).shuffled(r).take(count).map { c -> mix(Option(image = "flag:${c.id}"), known(world, level).filter { it.id != c.id }.shuffled(r).take(n).map { Option(image = "flag:${it.id}") }, r) { o, k -> Choice("Trouve le drapeau : ${c.fr}.", "جد علم: ${c.ar}", o, k, say = c.fr, skill = "country:${c.id}") } }
            GameType.CAPITALS -> known(world, level).filter { it.id != "ps" }.let { all -> all.shuffled(r).take(count).map { c -> mix(Option(c.capitalFr, say = c.capitalFr), all.filter { it.id != c.id }.shuffled(r).take(n).map { Option(it.capitalFr, say = it.capitalFr) }, r) { o, k -> Choice("Quelle est la capitale ? ${c.fr}", "ما هي عاصمة ${c.ar}؟", o, k, image = "flag:${c.id}", explainFr = "${c.capitalFr} : ${c.fr}.", skill = "country:${c.id}") } } }
            GameType.DIALOGUE -> lib.dialogues.flatMap { d -> d.turns.map { d to it } }.shuffled(r).take(count).map { (d, t) -> val a = t.answers.random(r); val bad = listOf(t.wrong) + lib.dialogues.filter { it.id != d.id }.shuffled(r).take(n - 1).map { it.turns.first().wrong }
                mix(Option(a, say = a), bad.distinct().filter { it !in t.answers }.map { Option(it, say = it) }, r) { o, c -> Choice(t.fr, t.ar, o, c, say = t.fr, image = d.image) } }
            GameType.DICTATION -> pick(4) { it.fr.length in 2..(4 + level) && ' ' !in it.fr }.map { Spell(it.fr, it.display, null, null, "word:${it.id}") }
            GameType.BINGO -> listOf(Bingo(distinctImages(pic.shuffled(r), 9).map { it.id }))
            GameType.ALPHABET -> (0 until count).map { val s = r.nextInt(0, 26 - 3 - level); val l = ('A' + s..'A' + s + 2 + level).map { it.toString() }; Order("Mets les lettres dans l'ordre de l'alphabet.", "رتّب الحروف حسب الأبجدية.", l, l.joinToString(" ")) }
            GameType.COLORS -> theme(lib, "couleurs", r, count, n); GameType.NUMBERS -> theme(lib, "nombres", r, count, n); GameType.ANIMALS -> theme(lib, "animaux", r, count, n)
        }
    }
    private fun theme(lib: Library, t: String, r: Random, count: Int, n: Int): List<Step> { val p = lib.words.filter { it.theme == t }; return p.shuffled(r).take(count).mapIndexed { i, w -> if (i % 2 == 0) listenImage(lib, w, r, n, p) else readWord(lib, w, r, n, p) } }
    fun distinctImages(ws: List<Word>, n: Int) = ws.distinctBy { it.image }.take(n)
    private val EASY = "tn dz ma ly eg fr it es de gb be ch pt tr sa ps us ca br cn jp".split(" ")
    private val MID = EASY + "mr sn ml ne ci cm gr nl se no dk pl ro ua ru in kr au mx ar cl qa ae kw lb jo sy iq ye om sd za ng ke et mg".split(" ")
    fun known(w: World?, level: Int): List<Country> = w?.countries?.filter { level >= 3 || it.id in if (level == 1) EASY else MID } ?: emptyList()
}
