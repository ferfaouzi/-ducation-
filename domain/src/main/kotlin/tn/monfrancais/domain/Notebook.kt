package tn.monfrancais.domain

/** Une activité faite, telle que le carnet la relit. [ok] null : pratiquée sans être évaluée. */
data class Practice(val domain: Domain, val skill: String, val type: String, val ok: Boolean?, val help: Int, val day: Long)
enum class SkillStatus(val fr: String, val ar: String) { NEW("Pas encore découverte", "لم تكتشف بعد"), LEARNING("En cours", "في الطريق"), CONSOLIDATE("À consolider", "تحتاج إلى تدعيم"), ACQUIRED("Acquise", "مكتسبة") }

object Notebook {
    /** Acquise : au moins 3 réussites presque sans aide, dans 2 types d'activités et 2 jours différents, et la dernière réussie. Une seule bonne réponse ne suffit jamais. */
    fun status(all: List<Practice>): SkillStatus { if (all.isEmpty()) return SkillStatus.NEW; val e = all.filter { it.ok != null }.sortedBy { it.day }; if (e.isEmpty()) return SkillStatus.LEARNING; val good = e.filter { it.ok == true && it.help <= 1 }; val last = e.takeLast(3)
        return when { last.last().ok == true && good.size >= 3 && good.map { it.type }.distinct().size >= 2 && good.map { it.day }.distinct().size >= 2 -> SkillStatus.ACQUIRED
            last.last().ok == false || last.count { it.ok == false || it.help >= 2 } >= 2 -> SkillStatus.CONSOLIDATE; else -> SkillStatus.LEARNING } }
    data class Page(val domain: Domain, val evaluated: Int, val ok: Int, val practised: Int, val helped: Int, val toReview: List<String>, val lastDay: Long?)
    fun pages(all: List<Practice>): List<Page> { val by = all.groupBy { it.domain }; return Domain.entries.map { d -> val p = by[d].orEmpty(); val e = p.filter { it.ok != null }
        Page(d, e.size, e.count { it.ok == true }, p.size - e.size, e.count { it.help > 0 }, p.groupBy { it.skill }.filter { status(it.value) == SkillStatus.CONSOLIDATE }.keys.toList(), p.maxOfOrNull { it.day }) } }
    /** Domaine d'un exercice fait hors de la classe, d'après sa compétence. */
    fun domainOf(kind: String, skill: String?): Domain = when { kind == "speech" -> Domain.PRONOUNCE; kind == "writing" -> Domain.WRITE; skill == null -> Domain.UNDERSTAND; else -> when (skill.substringBefore(':')) { "letter", "syll" -> Domain.READ; "sound" -> Domain.LISTEN; "word" -> Domain.VOCABULARY; "text" -> Domain.UNDERSTAND; "lesson" -> if ("dial_" in skill || "phr_" in skill) Domain.COMMUNICATE else if ("dictee" in skill || "copie" in skill) Domain.WRITE else Domain.UNDERSTAND; else -> Domain.UNDERSTAND } }
}
