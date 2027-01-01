package tn.monfrancais.domain

import kotlinx.serialization.Serializable

/** Parties d'une page de « Mon livre », dans l'ordre d'un manuel de lecture. */
enum class BookKind(val fr: String, val ar: String) {
    READ("Je lis des mots", "أقرأ الكلمات"), REPEAT("Je répète les syllabes", "أعيد المقاطع"), RETAIN("Je retiens", "أحفظ"), SENTENCE("Je lis une phrase", "أقرأ جملة"), TEXT("Je lis un texte", "أقرأ نصا"),
    COUNT("Je compte les lettres", "أعد الحروف"), NUMBERS("Je lis des nombres", "أقرأ الأعداد"), FIND("Je cherche", "أبحث"), PATH("Je joue avec les syllabes", "ألعب بالمقاطع"), NEED("Ce qu'il faut", "ما نحتاجه"), MAKE("Je fabrique", "أصنع"), WRITE("J'écris", "أكتب")
}
@Serializable data class BookPart(val text: String, val ar: String, val tip: Line)
/** Un mot, une syllabe, une phrase ou un nombre. Entre crochets : les lettres à mettre en couleur. */
@Serializable data class BookItem(val text: String, val ar: String? = null, val image: String? = null, val tip: Line? = null, val say: String? = null, val parts: List<BookPart> = emptyList(), val n: Int? = null) {
    val plain get() = text.replace("[", "").replace("]", ""); val audio get() = say ?: plain; val letters get() = plain.filter { it.isLetter() }
}
/** Question : la bonne réponse est la première, l'écran mélange les choix. */
@Serializable data class BookQuiz(val ask: Line, val options: List<Option>, val why: Line, val say: String? = null, val image: String? = null, val skill: String? = null)
@Serializable data class BookSection(val kind: BookKind, val help: Line, val items: List<BookItem> = emptyList(), val quiz: List<BookQuiz> = emptyList(), val note: Line? = null, val trace: List<String> = emptyList(), val copy: String? = null)
@Serializable data class BookPage(val id: String, val titleFr: String, val titleAr: String, val targets: List<String> = emptyList(), val image: String? = null, val sound: String? = null, val goal: Line, val sections: List<BookSection>)
@Serializable data class BookUnit(val id: String, val number: Int, val titleFr: String, val titleAr: String, val image: String? = null, val tint: Int = 0, val source: SourceInfo, val pages: List<BookPage>)

fun bookTexts(units: List<BookUnit>, f: (String, String?) -> Unit) { fun line(l: Line) = f(l.fr, l.ar)
    units.forEach { u -> f(u.titleFr, u.titleAr); u.pages.forEach { p -> f(p.titleFr, p.titleAr); line(p.goal); p.sections.forEach { s -> line(s.help); s.note?.let(::line); s.copy?.let { f(it, null) }
        s.items.forEach { i -> if (i.say == null) f(i.plain, i.ar); i.tip?.let(::line); i.parts.forEach { line(it.tip) } }; s.quiz.forEach { q -> line(q.why); if ("..." !in q.ask.fr) line(q.ask) } } } } }

fun checkBook(units: List<BookUnit>, letters: Set<String>, hasImage: (String) -> Boolean, hasAudio: (String) -> Boolean): List<ContentValidator.Issue> { val out = ArrayList<ContentValidator.Issue>(); fun bad(at: String, m: String) { out += ContentValidator.Issue(at, m) }
    units.flatMap { it.pages }.groupingBy { it.id }.eachCount().filter { it.value > 1 }.keys.forEach { bad("page $it", "Identifiant en double") }
    units.forEach { u -> if (u.source.reference.isBlank()) bad("unité ${u.id}", "Source non renseignée"); u.pages.forEach { p -> p.sections.forEach { s -> val at = "page ${p.id}, ${s.kind}"
        fun img(i: String?) { if (i != null && !hasImage(i)) bad(at, "Image manquante : $i") }; fun aud(t: String) { if (!hasAudio(t)) bad(at, "Audio manquant : $t") }; fun line(l: Line, voiced: Boolean = true) { if (l.ar.isBlank() || l.tn.isNullOrBlank()) bad(at, "Explication à compléter : ${l.fr}"); if (voiced) aud(l.audio) }
        line(s.help); s.note?.let { line(it) }; s.copy?.let(::aud); s.trace.forEach { if (it !in letters) bad(at, "Lettre inconnue : $it") }
        s.items.forEach { i -> img(i.image); aud(i.audio); i.tip?.let { line(it) }; if (i.say == null && i.ar.isNullOrBlank()) bad(at, "Traduction manquante : ${i.text}"); i.parts.forEach { aud(it.text); line(it.tip) } }
        if (s.kind == BookKind.SENTENCE && s.items.any { it.parts.isEmpty() }) bad(at, "Phrase non découpée"); if (s.kind != BookKind.WRITE && s.items.isEmpty() && s.quiz.isEmpty()) bad(at, "Partie vide")
        s.quiz.forEach { q -> img(q.image); line(q.ask, "..." !in q.ask.fr); line(q.why); q.say?.let(::aud); if (q.options.size < 2 || q.options.distinct().size != q.options.size) bad(at, "Choix invalide : ${q.ask.fr}"); q.options.forEach { o -> img(o.image); (o.say ?: o.text)?.let(::aud) ?: bad(at, "Choix sans voix") } } } } }
    return out }
