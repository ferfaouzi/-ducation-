package tn.monfrancais.domain

import java.text.Normalizer

/** Normalisation du français et passage approximatif des lettres aux sons (règles, sans modèle). */
object French {
    // Une seule fois : sur Android, créer une expression régulière coûte cher, et ces fonctions servent à des milliers de textes.
    private val apostrophes = Regex("[’`´]"); private val notWord = Regex("[^\\p{L}\\p{M}'\\- ]"); private val spaces = Regex("\\s+"); private val accents = Regex("\\p{M}+"); private val points = Regex("[.!?,;:]")
    fun words(text: String): List<String> = text.lowercase().replace(apostrophes, "'").replace("œ", "oe")
        .replace(notWord, " ").replace("-", " ").replace("'", "' ").split(spaces).filter { it.isNotBlank() && it != "'" }

    fun stripAccents(s: String) = Normalizer.normalize(s.replace("œ", "oe").replace("Œ", "Oe"), Normalizer.Form.NFD).replace(accents, "")

    /** Comparaison d'une réponse écrite : majuscules, espaces et ponctuation finale ne comptent pas, les accents comptent. */
    fun sameWriting(a: String, b: String) = clean(a) == clean(b)
    fun sameExceptAccents(a: String, b: String) = stripAccents(clean(a)) == stripAccents(clean(b))
    private fun clean(s: String) = s.lowercase().replace(apostrophes, "'").replace("œ", "oe").replace(points, " ").trim().replace(spaces, " ")

    // Sons : voyelles a i o u(=ou) y(=u) e(=é) E(=è) @(=e) 2(=eu) O~ A~ E~ ; consonnes S(=ch) Z(=j) J(=gn) j w H
    private val exceptions = mapOf(
        "est" to "E", "et" to "e", "les" to "l e", "des" to "d e", "mes" to "m e", "tes" to "t e", "ses" to "s e", "ces" to "s e", "un" to "E~",
        "monsieur" to "m @ s j 2", "femme" to "f a m", "six" to "s i s", "dix" to "d i s", "sept" to "s E t", "huit" to "H i t", "cinq" to "s E~ k", "neuf" to "n 2 f",
        "août" to "u t", "oeufs" to "2", "oeuf" to "2 f", "oeil" to "2 j", "yeux" to "j 2", "bus" to "b y s", "mars" to "m a R s", "ours" to "u R s", "lune" to "l y n",
        "fille" to "f i j", "ville" to "v i l", "village" to "v i l a Z", "mille" to "m i l", "hiver" to "i v E R", "mer" to "m E R", "fer" to "f E R", "taxi" to "t a k s i", "deux" to "d 2",
        "chez" to "S e", "nez" to "n e", "pied" to "p j e", "clef" to "k l e", "ai" to "e", "eu" to "y", "ont" to "O~", "sont" to "s O~", "font" to "f O~", "vont" to "v O~",
        "gars" to "g a", "fils" to "f i s", "tous" to "t u", "plus" to "p l y", "oignon" to "o J O~", "couscous" to "k u s k u s", "wagon" to "v a g O~", "kiwi" to "k i w i", "koala" to "k o a l a",
        "second" to "s @ g O~", "maîtresse" to "m E t R E s", "brosse" to "b R o s", "automne" to "o t o n", "sel" to "s E l", "miel" to "m j E l", "hier" to "j E R", "février" to "f e v R i j e", "janvier" to "Z A~ v j e",
        "avril" to "a v R i l", "bac" to "b a k", "juillet" to "Z H i j E", "dessert" to "d e s E R", "avec" to "a v E k", "sac" to "s a k", "lac" to "l a k", "parc" to "p a R k", "neige" to "n E Z", "c'" to "s", "aime" to "E m", "coeur" to "k 2 R", "soeur" to "s 2 R",
        "examen" to "e g z a m E~", "pyjama" to "p i Z a m a", "parasol" to "p a R a s o l", "chaussette" to "S o s E t", "radio" to "R a d j o", "photo" to "f o t o", "dessus" to "d @ s y", "dessous" to "d @ s u",
        "nous" to "n u", "vous" to "v u", "gens" to "Z A~", "temps" to "t A~", "printemps" to "p R E~ t A~", "corps" to "k o R", "faim" to "f E~", "parfum" to "p a R f E~", "pays" to "p e i",
    )
    private const val V = "aeiouyâàéèêëîïôöûùü"
    private fun isV(c: Char?) = c != null && c in V

    fun phones(word: String): List<String> {
        val w0 = word.lowercase().replace(apostrophes, "'").replace("œ", "oe")
        exceptions[w0]?.let { return it.split(" ") }
        val w = w0.trimEnd('\''); if (w.isEmpty()) return emptyList()
        if (w0.endsWith("'")) return when (w) { "qu" -> listOf("k"); "c", "s" -> listOf("s"); "j" -> listOf("Z"); else -> listOf(w) }
        val out = ArrayList<String>(); var i = 0
        // Terminaisons muettes
        var end = w.length
        val silentVerb = w in VERB_ENT
        if (silentVerb) end -= 3
        else {
            if (end > 2 && w[end - 1] in "sx" ) end--
            if (end > 1 && w[end - 1] == 'e' && end > 2) end-- // e muet final
            else if (end > 1 && w[end - 1] in "tdpsxz" && !(w[end - 1] == 'z' && w.getOrNull(end - 2) == 'e')) { end--; if (end > 2 && w[end - 1] in "s" ) end-- }
        }
        val finalE = !silentVerb && end < w.length && w[end] == 'e'
        fun at(k: Int): Char? = if (k in 0 until end) w[k] else null
        fun raw(k: Int): Char? = w.getOrNull(k)
        fun starts(s: String) = w.regionMatches(i, s, 0, s.length) && i + s.length <= end
        /** n ou m nasalise la voyelle si aucune voyelle ni n/m ne suit (en tenant compte du e final muet). */
        fun nasalAt(k: Int): Boolean { val c = raw(k); if (c != 'n' && c != 'm') return false; val nx = raw(k + 1); return !(isV(nx) || nx == 'n' || nx == 'm' || nx == 'h') && (c == 'n' || nx == null || nx in "pbs") }
        fun add(vararg p: String) { out.addAll(p) }
        while (i < end) {
            val c = w[i]; val n = at(i + 1); val rn = raw(i + 1)
            when {
                starts("eau") -> { add("o"); i += 3 }
                starts("oeu") -> { add("2"); i += 3 }
                starts("oin") && nasalAt(i + 2) -> { add("w", "E~"); i += 3 }
                starts("ain") && nasalAt(i + 2) || starts("ein") && nasalAt(i + 2) || starts("aim") && nasalAt(i + 2) -> { add("E~"); i += 3 }
                starts("ien") && nasalAt(i + 2) -> { add("j", "E~"); i += 3 }
                starts("ouill") -> { add("u", "j"); i += 5 }
                starts("eill") || starts("aill") -> { add(if (c == 'e') "E" else "a", "j"); i += 4 }
                (starts("eil") || starts("ail")) && i + 3 == end -> { add(if (c == 'e') "E" else "a", "j"); i += 3 }
                starts("euil") -> { add("2", "j"); i += if (starts("euill")) 5 else 4 }
                starts("oui") -> { add("w", "i"); i += 3 }
                starts("ou") || starts("où") || starts("oû") -> { if (isV(raw(i + 2)) && i + 2 < end && raw(i + 2) != 'e') add("w") else add("u"); i += 2 }
                starts("oi") || starts("oî") -> { add("w", "a"); i += 2 }
                starts("oy") -> { add("w", "a", "j"); i += 2 }
                starts("au") -> { add("o"); i += 2 }
                starts("ai") || starts("aî") || starts("ei") -> { add("E"); i += 2 }
                starts("ay") -> { add("E", "j"); i += 2 }
                starts("eu") -> { add("2"); i += 2 }
                starts("on") && nasalAt(i + 1) || starts("om") && nasalAt(i + 1) -> { add("O~"); i += 2 }
                (starts("an") || starts("am") || starts("en") || starts("em")) && nasalAt(i + 1) -> { add("A~"); i += 2 }
                (starts("in") || starts("im") || starts("un") || starts("um") || starts("yn") || starts("ym")) && nasalAt(i + 1) -> { add("E~"); i += 2 }
                starts("ch") -> { add("S"); i += 2 }
                starts("ph") -> { add("f"); i += 2 }
                starts("th") -> { add("t"); i += 2 }
                starts("gn") -> { add("J"); i += 2 }
                starts("qu") -> { add("k"); i += 2 }
                starts("gu") && rn == 'u' && raw(i + 2) in setOf('e', 'i', 'é', 'è', 'ê') -> { add("g"); i += 2 }
                starts("ge") && raw(i + 2) in setOf('o', 'a') -> { add("Z"); i += 2 }
                starts("ill") && i > 0 && !isV(raw(i - 1)) -> { add("i", "j"); i += 3 }
                starts("tion") -> { add("s", "j", "O~"); i += 4 }
                starts("sc") && raw(i + 2) in setOf('e', 'i', 'é') -> { add("s"); i += 2 }
                c == 'c' && n == null && out.lastOrNull()?.endsWith("~") == true -> i++
                c == 'c' -> { if (n == 'c' && raw(i + 2) !in setOf('e', 'i', 'é')) i++; add(if (raw(i + 1) in setOf('e', 'i', 'y', 'é', 'è', 'ê')) "s" else "k"); i++ }
                c == 'ç' -> { add("s"); i++ }
                c == 'g' -> { add(if (raw(i + 1) in setOf('e', 'i', 'y', 'é', 'è', 'ê')) "Z" else "g"); i++ }
                c == 'j' -> { add("Z"); i++ }
                c == 's' -> { if (n == 's') { add("s"); i += 2 } else { add(if (i > 0 && isV(raw(i - 1)) && isV(raw(i + 1))) "z" else "s"); i++ } }
                c == 'x' -> { add("k", "s"); i++ }
                c == 'h' -> i++
                c == 'q' -> { add("k"); i++ }
                c == 'w' -> { add("w"); i++ }
                c == 'y' -> { if (isV(raw(i + 1)) && i + 1 < end) add("j") else add("i"); i++ }
                c == 'é' -> { add("e"); i++ }
                c in "èêë" -> { add("E"); i++ }
                c == 'e' -> {
                    val doubled = n != null && !isV(n) && at(i + 2) == n
                    when {
                        i + 1 == end - 1 && end == w.length && n == 'r' && w.length > 3 -> { add("e"); i += 2 }
                        i + 1 == end - 1 && n == 'z' -> { add("e"); i += 2 }
                        doubled || (n != null && !isV(n) && raw(i + 2) != null && !isV(raw(i + 2)) && (n in "rlsx" || raw(i + 2) !in setOf('r', 'l', 'h'))) -> { add("E"); i++ }
                        n != null && !isV(n) && i + 2 >= end && (finalE || i + 2 == w.length) -> { add("E"); i++ }
                        end < w.length && i == end - 1 && !finalE -> { add(if (raw(end) == 't') "E" else "@"); i++ }
                        else -> { add("@"); i++ }
                    }
                }
                c in "iîï" -> { if (isV(raw(i + 1)) && i + 1 < end) add("j") else add("i"); i++ }
                c in "uûùü" -> { if (rn == 'i' && i + 1 < end) add("H") else add("y"); i++ }
                c in "aâà" -> { add("a"); i++ }
                c in "oôö" -> { add("o"); i++ }
                c == 'r' -> { add("R"); i++; while (at(i) == 'r') i++ }
                c.isLetter() -> { add(c.toString()); i++; while (at(i) == c) i++ }
                else -> i++
            }
        }
        // e caduc entre deux consonnes simples : on le garde, l'alignement le traite comme facultatif.
        return out
    }
    /** Verbes au pluriel où « ent » est muet, à ne pas confondre avec dent, vent, argent, content. */
    private val VERB_ENT = setOf("jouent", "mangent", "parlent", "aiment", "chantent", "regardent", "tombent", "arrivent", "coupent", "marchent", "donnent", "ramassent", "écoutent", "habitent", "travaillent", "finissent", "lisent", "disent", "boivent", "dorment", "courent", "viennent", "veulent")
}
