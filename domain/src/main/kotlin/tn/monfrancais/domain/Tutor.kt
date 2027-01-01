package tn.monfrancais.domain

/** Ce que l'enfant peut demander au professeur, à l'oral, au clavier ou avec un bouton. */
enum class Request(val fr: String, val ar: String, val tn: String, val needsWord: Boolean = true) {
    MEANING("Que signifie ce mot ?", "ما معنى هذه الكلمة؟", "شنوّة معناها الكلمة هاذي؟"),
    SPELL("Comment écrire ce mot ?", "كيف نكتب هذه الكلمة؟", "كيفاش نكتبو الكلمة هاذي؟"),
    PRONOUNCE("Comment prononcer ce mot ?", "كيف ننطق هذه الكلمة؟", "كيفاش ننطقو الكلمة هاذي؟"),
    WHY("Pourquoi utilise-t-on ce mot ?", "لماذا نستعمل هذه الكلمة؟", "علاش نستعملو الكلمة هاذي؟"),
    EXAMPLE("Donne-moi un exemple.", "أعطني مثالا.", "أعطيني مثال."),
    TRANSLATE("Traduis cette phrase.", "ترجم هذه الجملة.", "ترجملي الجملة هاذي."),
    SIMPLER("Explique plus simplement.", "اشرح لي ببساطة.", "فسّرلي بالساهل."),
    EXERCISE("Donne-moi un exercice.", "أعطني تمرينا.", "أعطيني تمرين."),
    REVISE("Fais-moi réviser.", "ساعدني على المراجعة.", "راجع معايا.", false)
}

/** Réponse du professeur. [audio] : ce qui est lu, dans l'ordre. [practice] : compétence à travailler. [review] : ouvrir la révision du jour. */
data class TutorReply(val request: Request, val lines: List<Line>, val sense: Sense? = null, val audio: List<String> = emptyList(), val practice: String? = null, val review: Boolean = false, val understood: Boolean = true)

/** Répond uniquement avec le glossaire et les textes de l'application : pas de règle inventée, pas de texte généré. */
class Tutor(private val lib: Library) {
    data class Asked(val request: Request?, val sense: Sense?, val phrase: String?)

    fun understand(heard: String, current: Sense? = null): Asked {
        val t = plain(heard); val request = ASKS.firstOrNull { (k, _) -> k.any { it in t } }?.second; val sense = subject(heard, request != null)
        val phrase = lib.translations.keys.filter { ' ' in it && it.length > 6 }.let { all -> val k = phraseKey(heard.substringAfter(':')); all.find { phraseKey(it) == k } ?: if (request == Request.TRANSLATE) all.filter { phraseKey(it).let { p -> p.length > 8 && p in phraseKey(heard) } }.maxByOrNull { it.length } else null }
        return Asked(request ?: if (phrase != null && sense == null) Request.TRANSLATE else if (sense != null || phrase != null) Request.MEANING else null, sense ?: current, phrase)
    }
    /** Mot dont parle l'enfant : entre guillemets, sinon le plus long mot qui ne fait pas partie de la question. */
    private fun subject(heard: String, asked: Boolean): Sense? {
        Regex("[«\"“]\\s*([^»\"”]+?)\\s*[»\"”]").find(heard)?.let { m -> lib.glossary.sense(m.groupValues[1])?.let { return it } }
        if (heard.any { it in '\u0600'..'\u06FF' } && heard.none { it in 'a'..'z' || it in 'A'..'Z' }) { val ws = plain(heard).split(' ').filter { it.length > 2 && it !in AR_CARRIER }; return lib.glossary.senses.firstOrNull { s -> val a = plain(s.ar); ws.any { it == a || it == "ال$a" } } }
        val ps = lib.glossary.read(heard).filter { it.sense != null }
        val rest = if (!asked) ps else ps.filter { it.text.split(' ').any { w -> plain(w).trimEnd('\'') !in CARRIER } }
        return (rest.filter { it.sense!!.cls !in SMALL }.ifEmpty { rest }).maxByOrNull { it.text.length }?.sense }

    fun answer(a: Asked): TutorReply {
        val q = a.request ?: return lost(Request.MEANING); if (q == Request.REVISE) return TutorReply(q, listOf(Line("D'accord, on révise ensemble.", "حسنا، نراجع معا.")), audio = listOf("D'accord, on révise ensemble."), review = true)
        if (q == Request.TRANSLATE && a.phrase != null) return TutorReply(q, listOf(Line(a.phrase, lib.translations.getValue(a.phrase))), a.sense, listOf(a.phrase))
        val s = a.sense ?: return lost(q); val ex = lib.examples(s, limit = 2); val w = "« ${s.fr} »"
        fun reply(vararg l: Line, audio: List<String> = listOf(s.fr), practice: String? = null) = TutorReply(q, l.toList(), s, audio, practice)
        val note = s.note?.let { Line(w, it) }; val role = Line(w + " : " + s.cls.fr + ". " + s.cls.roleFr, s.cls.ar + ": " + s.cls.roleAr); val sense = Line(w, s.ar, s.tn)
        return when (q) {
            Request.MEANING, Request.TRANSLATE -> reply(*listOfNotNull(sense, note, ex.firstOrNull()).toTypedArray(), audio = listOfNotNull(s.fr, ex.firstOrNull()?.fr))
            Request.SPELL -> reply(Line(spelled(s.fr).joinToString(" · ") { it.first }, "نكتبها حرفا حرفا."), sense, audio = spelled(s.fr).mapNotNull { it.second } + s.fr)
            Request.PRONOUNCE -> reply(*listOfNotNull(s.word?.syllables?.takeIf { it.size > 1 }?.let { Line(it.joinToString(" · "), "اسمعها ببطء ثم كررها.") } ?: Line(s.fr, "اسمعها ببطء ثم كررها.")).toTypedArray(), audio = listOf(s.fr, s.fr))
            Request.WHY -> reply(*listOfNotNull(role, note, ex.firstOrNull()).toTypedArray(), audio = listOfNotNull(s.fr, ex.firstOrNull()?.fr))
            Request.EXAMPLE -> if (ex.isEmpty()) reply(sense, Line("Je n'ai pas encore d'autre exemple pour ce mot.", "ليس عندي مثال آخر لهذه الكلمة بعد.")) else reply(*ex.toTypedArray(), audio = ex.map { it.fr })
            Request.SIMPLER -> reply(*listOfNotNull(sense, s.base?.takeIf { it != s.fr }?.let { b -> lib.glossary.sense(b)?.let { Line("« ${s.fr} » vient de « $b ».", "أصلها: $b (${it.ar})") } }, lib.glossary.relation(s)?.opposite?.let { o -> lib.glossary.sense(o)?.let { Line("Le contraire : « $o ».", "العكس: ${it.ar}") } }, note, ex.firstOrNull()).toTypedArray())
            Request.EXERCISE -> reply(Line("Voici un petit exercice avec $w.", "هذا تمرين صغير على هذه الكلمة."), practice = s.word?.let { "word:${it.id}" } ?: "gloss:${s.fr}")
            Request.REVISE -> error("traité plus haut") }
    }
    private fun lost(q: Request) = TutorReply(q, listOf(Line("Je ne connais pas encore ce mot. Montre-le ou écris-le.", "لا أعرف هذه الكلمة بعد. اخترها أو اكتبها.")), understood = false)

    companion object {
        /** Lettres d'un mot avec leur nom, et la clé audio de la lettre sans accent. */
        fun spelled(w: String): List<Pair<String, String?>> = w.map { c -> val b = French.stripAccents(c.toString()).lowercase(); when { c == ' ' -> "espace" to null; c == '-' -> "trait d'union" to null; c == '\'' || c == '’' -> "apostrophe" to null; else -> (c.toString() + when (c.lowercaseChar()) { 'é' -> " (accent aigu)"; 'è', 'à', 'ù' -> " (accent grave)"; 'ê', 'â', 'î', 'ô', 'û' -> " (accent circonflexe)"; 'ç' -> " (cédille)"; 'ë', 'ï' -> " (tréma)"; else -> "" }) to b.takeIf { it.length == 1 && it[0] in 'a'..'z' }?.let { "letter:$it" } } }
        private val MARKS = Regex("[\u064B-\u065F\u0670\u0640]")
        fun plain(s: String) = French.stripAccents(MARKS.replace(s, "").lowercase()).replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه').replace('’', '\'').map { if (it.isLetter() || it == '\'') it else ' ' }.joinToString("").replace(Regex(" +"), " ").trim()
        private fun phraseKey(s: String) = plain(s)
        private val ASKS = listOf(listOf("revis", "راجع", "مراجعه") to Request.REVISE, listOf("exercice", "تمرين") to Request.EXERCISE, listOf("exemple", "مثال") to Request.EXAMPLE, listOf("ecrire", "ecrit", "epelle", "نكتب", "تكتب", "يتكتب") to Request.SPELL, listOf("prononc", "ننطق", "تنطق", "يتنطق") to Request.PRONOUNCE, listOf("pourquoi", "علاش", "لماذا") to Request.WHY, listOf("tradui", "ترجم") to Request.TRANSLATE, listOf("explique", "اشرح", "فسر", "وضح") to Request.SIMPLER, listOf("signifie", "veut dire", "c'est quoi", "qu'est ce que", "معن") to Request.MEANING)
        private val CARRIER = setOf("que", "qu", "quoi", "signifie", "veut", "dire", "ce", "c", "est", "ca", "mot", "comment", "on", "ecrit", "ecrire", "s", "se", "prononce", "prononcer", "pourquoi", "utilise", "t", "dit", "donne", "moi", "un", "une", "exemple", "avec", "traduis", "traduire", "cette", "phrase", "explique", "plus", "simplement", "exercice", "sur", "le", "la", "l", "les", "pour", "de", "d", "du", "je", "tu", "peux", "fais", "s'il", "te", "plait", "qu'est", "c'est")
        private val AR_CARRIER = setOf("شنوه", "شنيه", "معناها", "معنى", "معني", "الكلمه", "كلمه", "هاذي", "هذه", "كيفاش", "كيف", "نكتب", "تتكتب", "ننطق", "علاش", "لماذا", "نستعمل", "اعطيني", "اعطني", "مثال", "تمرين", "ترجم", "ترجملي", "الجمله")
        private val SMALL = setOf(WordClass.ARTICLE, WordClass.PRONOUN, WordClass.PREPOSITION, WordClass.CONJUNCTION)
    }
}
