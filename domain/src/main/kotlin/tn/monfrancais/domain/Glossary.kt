package tn.monfrancais.domain

import kotlinx.serialization.Serializable

/** Un mot tel qu'il est écrit dans un texte (« mangent ») ou un groupe de mots (« il y a »), avec son sens. */
@Serializable data class Gloss(val fr: String, val ar: String, val tn: String? = null, val cls: String = "expr", val base: String? = null, val note: String? = null)
/** Mots liés, écrits à la main. Un mot sans lien connu n'a simplement pas d'entrée. */
@Serializable data class Relation(val fr: String, val opposite: String? = null, val synonym: String? = null, val feminine: String? = null, val family: List<String> = emptyList())
@Serializable data class VerbTable(val verb: String, val ar: String, val forms: List<String>)

/** Nature d'un mot, avec une explication courte pour l'enfant. */
enum class WordClass(val codes: Set<String>, val fr: String, val ar: String, val roleFr: String, val roleAr: String) {
    NOUN(setOf("nom", "nm", "nf"), "nom", "اسم", "Il nomme une personne, un animal, une chose ou un lieu.", "يسمي شخصا أو حيوانا أو شيئا أو مكانا."),
    VERB(setOf("verbe"), "verbe", "فعل", "Il dit ce qu'on fait ou ce qu'on est.", "يقول ماذا نفعل أو كيف نكون."),
    ADJECTIVE(setOf("adj", "adjectif"), "adjectif", "صفة", "Il dit comment est la personne ou la chose.", "تصف الشخص أو الشيء."),
    ADVERB(setOf("adv"), "adverbe", "ظرف", "Il précise comment, quand, où ou combien.", "يوضح كيف أو متى أو أين أو كم."),
    ARTICLE(setOf("art"), "article", "أداة", "Petit mot placé devant un nom.", "كلمة صغيرة نضعها قبل الاسم."),
    PRONOUN(setOf("pron"), "pronom", "ضمير", "Il remplace un nom.", "يعوض اسما."),
    PREPOSITION(setOf("prep"), "préposition", "حرف جر", "Petit mot qui relie : où, quand, avec qui.", "كلمة صغيرة تربط: أين، متى، مع من."),
    CONJUNCTION(setOf("conj"), "mot de liaison", "أداة ربط", "Il relie deux mots ou deux phrases.", "تربط بين كلمتين أو جملتين."),
    INTERJECTION(setOf("int"), "mot pour s'exprimer", "كلمة تعبير", "On le dit tout seul.", "نقولها وحدها."),
    NUMBER(setOf("num", "nombre"), "nombre", "عدد", "Il dit combien.", "يقول كم."),
    OWNER(setOf("poss"), "mot qui dit à qui", "كلمة تدل على الملكية", "Il dit à qui est la chose.", "تقول لمن الشيء."),
    SHOWING(setOf("dem"), "mot qui montre", "اسم إشارة", "Il montre une personne ou une chose.", "تشير إلى شخص أو شيء."),
    EXPRESSION(setOf("expr"), "expression", "عبارة", "Ces mots vont ensemble : on ne traduit pas mot à mot.", "هذه الكلمات تأتي معا: لا نترجمها كلمة كلمة.");
    companion object { fun of(code: String) = entries.find { code in it.codes } ?: NOUN }
}

/** Sens d'un mot dans sa phrase. [word] est la fiche illustrée, quand il y en a une. */
data class Sense(val fr: String, val ar: String, val tn: String?, val cls: WordClass, val gender: String?, val base: String?, val note: String?, val word: Word?)
/** Morceau d'un texte : un mot, un groupe de mots, ou de la ponctuation. [sense] est vide pour une lettre ou une syllabe isolée. */
data class Piece(val start: Int, val end: Int, val text: String, val sense: Sense?, val isWord: Boolean)

/** Dictionnaire de tous les mots écrits dans l'application. Tout vient de listes écrites à la main : aucune traduction automatique. */
class Glossary(words: List<Word>, glosses: List<Gloss>, expressions: List<Gloss>, val relations: Map<String, Relation> = emptyMap(), val verbs: Map<String, VerbTable> = emptyMap()) {
    private val forms = LinkedHashMap<String, Sense>(); private val groups = HashMap<String, MutableList<Pair<List<String>, Sense>>>(); private val byBase = HashMap<String, MutableList<Sense>>()
    init {
        fun sense(g: Gloss, w: Word?) = Sense(g.fr, g.ar, g.tn, WordClass.of(g.cls), if (g.cls == "nm") "m" else if (g.cls == "nf") "f" else w?.gender, g.base, g.note, w)
        val wordOf = HashMap<String, Word>()
        words.forEach { w -> val own = Sense(w.fr, w.ar, w.tn, WordClass.of(w.cls), w.gender, null, null, w); add(w.fr, own); wordOf[w.fr] = w; w.plural?.let { p -> if (p != w.fr) add(p, own.copy(fr = p, ar = w.ar + " (جمع)", tn = w.tn?.let { it + " (جمع)" }, base = w.fr, note = "جمع: ${w.fr}")) } }
        glosses.forEach { g -> add(g.fr, sense(g, wordOf[g.base ?: g.fr])) }
        expressions.forEach { g -> val k = keys(g.fr); if (k.size > 1) groups.getOrPut(k[0]) { ArrayList() } += k to sense(g, words.find { it.fr == g.fr }) else add(g.fr, sense(g, null)) }
        groups.values.forEach { l -> l.sortByDescending { it.first.size } }
        forms.values.forEach { byBase.getOrPut(it.base ?: it.fr) { ArrayList() } += it }
    }
    private fun add(fr: String, s: Sense) { val k = keys(fr); if (k.size == 1) forms[k[0]] = s else if (k.size > 1) groups.getOrPut(k[0]) { ArrayList() } += k to s }

    val senses: List<Sense> = forms.values + groups.values.flatMap { l -> l.map { it.second } }.distinctBy { it.fr }
    fun sense(form: String): Sense? { val k = keys(form); return if (k.size == 1) forms[k[0]] else groups[k.firstOrNull()]?.find { it.first == k }?.second }
    /** Les autres formes du même mot : mange, manges, mangeons… */
    fun sameWord(s: Sense): List<Sense> = (byBase[s.base ?: s.fr] ?: emptyList()).filter { it.fr != s.fr }
    fun relation(s: Sense) = relations[s.base ?: s.fr] ?: relations[s.fr]
    fun verb(s: Sense) = verbs[s.base ?: s.fr]

    /** Découpe un texte. Les groupes de mots l'emportent sur les mots, le plus long d'abord. */
    fun read(text: String): List<Piece> {
        val m = TOKEN.findAll(text).toList(); val out = ArrayList<Piece>(); var i = 0; var at = 0
        fun gap(to: Int) { if (to > at) out += Piece(at, to, text.substring(at, to), null, false); at = to }
        while (i < m.size) {
            gap(m[i].range.first); val k = key(m[i].value); var n = 1; var s: Sense? = null
            groups[k]?.firstOrNull { (g, _) -> i + g.size <= m.size && g.indices.all { key(m[i + it].value) == g[it] } && (1 until g.size).all { j -> text.substring(m[i + j - 1].range.last + 1, m[i + j].range.first).all { c -> c == ' ' || c == '-' || c == '\u00A0' } } }?.let { n = it.first.size; s = it.second }
            if (s == null) s = if (alone(text, m, i)) null else (alphabet(text, m, i, k) ?: forms[k])?.let { inSentence(it, out) }
            val a = m[i].range.first; val b = m[i + n - 1].range.last + 1; gap(a); out += Piece(a, b, text.substring(a, b), s, true); at = b; i += n
        }
        gap(text.length); return out
    }
    /** Le verbe arabe suit le sujet : « je parle » أتكلم, « elle parle » تتكلم, « il parle » يتكلم. Le glossaire donne la forme « il », toutes les autres s'en déduisent par la première lettre. */
    private fun inSentence(s: Sense, before: List<Piece>): Sense { if (s.cls != WordClass.VERB || s.base == null || s.base == s.fr) return s
        fun keep(t: String?, change: (String) -> String = { it }, ok: (String) -> Boolean): String? { val l = t?.split("،")?.map { it.trim() }?.filter(ok); return if (l.isNullOrEmpty()) t else l.joinToString("، ", transform = change) }
        fun person(t: String?, first: Char): String? = keep(t, { v -> v.split(' ').joinToString(" ") { w -> if (w.length > 2 && w.startsWith("ي")) (if (first == 'أ' && w[1] == 'أ') "آ" + w.drop(2) else first + w.drop(1)) else w } }) { it.startsWith("ي") }
        fun has(t: String?) = t != null && t.split("،").any { it.trim().startsWith("ي") }
        fun start(t: String?): String? { val l = t?.split("،")?.map { it.trim() }?.filter { it[0] !in "يت" } ?: return t; return if (l.isEmpty()) t else (l.filter { it[0] !in "أآن" }.ifEmpty { l }).joinToString("، ") }
        // Sujet : le mot d'avant, en sautant « ne », « me », « le »… Un signe de ponctuation coupe la recherche.
        var subject: Piece? = null; for (x in before.asReversed()) { if (!x.isWord) { if (x.text.any { it in ".!?,;:…«»" }) break else continue }; if (key(x.text) in BETWEEN) continue; subject = x; break }
        if (subject == null) return if (before.none { it.isWord } || before.last().let { !it.isWord && it.text.any { c -> c in ".!?:" } }) s.copy(ar = start(s.ar)!!, tn = start(s.tn)) else s
        val who = key(subject.text); val n = subject.sense; val girl = n != null && n.cls == WordClass.NOUN && (n.gender == "f" && (n.ar.endsWith("ة") || n.ar in GIRLS) || n.note == "اسم بنت")
        return when { who == "je" || who == "j'" -> s.copy(ar = if (has(s.ar)) person(s.ar, 'أ')!! else keep(s.ar) { it[0] in "أآ" }!!, tn = if (has(s.tn)) person(s.tn, 'ن') else keep(s.tn) { it.startsWith("ن") })
            who == "tu" || who == "t'" -> { fun you(t: String?) = if (t != null && t.split("،").any { it.trim()[0] == 'ت' }) keep(t) { it[0] == 'ت' } else person(t, 'ت')
                s.copy(ar = you(s.ar)!!, tn = you(s.tn)) }
            who == "on" -> s.copy(ar = person(s.ar, 'ن')!!, tn = person(s.tn, 'ن')); who == "elle" || girl -> s.copy(ar = person(s.ar, 'ت')!!, tn = person(s.tn, 'ت'))
            who == "il" || n?.cls == WordClass.NOUN -> s.copy(ar = person(s.ar, 'ي')!!, tn = person(s.tn, 'ي')); else -> s } }
    /** « lettre » : celle de l'alphabet (حرف) ou celle qu'on envoie (رسالة). */
    private fun alphabet(text: String, m: List<MatchResult>, i: Int, k: String): Sense? { if (k != "lettre" && k != "lettres" || m.size < 3) return null; val a = m.getOrNull(i - 1)?.let { key(it.value) }; val b = m.getOrNull(i + 1)?.let { key(it.value) }
        return if (a in SPELLING || b in setOf("et", "rare", "muette")) sense("$k (alphabet)") else null }
    /** Lettre ou son cité pour lui-même (« la lettre A », « le son AN ») et listes de syllabes : ce ne sont pas des mots. */
    private fun alone(text: String, m: List<MatchResult>, i: Int): Boolean { val w = m[i].value; if (w.length > 3) return false
        val before = m.getOrNull(i - 1)?.value?.lowercase(); if (before in CITED) return w !in LINKS; if (before in CITED_LETTER && w.length == 1) return true
        val list = text.substringAfter(':', "").ifEmpty { text.removePrefix("Lire ") }.split(','); return list.size >= 4 && list.all { it.trim().trimEnd('.').length <= 3 } }

    /** Mots que l'application ne sait pas expliquer. Sert au contrôle du contenu. */
    fun unknown(text: String) = read(text).filter { it.isWord && it.sense == null }.map { it.text }

    companion object {
        private val TOKEN = Regex("[\\p{L}\\p{M}]+(?:['’])?"); private val CITED = setOf("lettre", "son", "sons", "lettres"); private val CITED_LETTER = setOf("majuscule", "minuscule")
        private val SPELLING = setOf("la", "les", "mes", "tes", "quelle", "quelles", "dernière", "première")
        private val LINKS = setOf("et", "de", "du", "des", "qui", "que", "est"); private val BETWEEN = setOf("ne", "n'", "me", "m'", "te", "t'", "se", "s'", "le", "la", "l'", "les", "lui", "y", "en"); private val GIRLS = setOf("بنت", "أم", "أمي", "أخت", "ماما", "البنت")
        fun key(t: String) = t.lowercase().replace('’', '\'').replace("œ", "oe")
        fun keys(t: String) = TOKEN.findAll(t).map { key(it.value) }.toList()
    }
}
