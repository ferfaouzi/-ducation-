package tn.monfrancais.domain

import kotlinx.serialization.Serializable

/** Gestes d'écriture. Chaque trait est une suite de points, en millièmes de la taille de la lettre, origine sur la ligne d'écriture. */
@Serializable data class Gestures(val script: Map<String, List<List<List<Int>>>>, val cursive: Map<String, List<List<List<Int>>>>) {
    fun of(letter: String, isCursive: Boolean) = (if (isCursive) cursive else script)[letter]?.map { s -> s.map { (x, y) -> Pen(x / 1000f, y / 1000f) } }
}
data class Pen(val x: Float, val y: Float)

/** Repères des cahiers, en fractions de la taille de la lettre : un petit interligne vaut la hauteur d'un « a ». */
object Lines { const val STEP = .452f; const val BASE = -.036f; const val MAIN = 4 }
/** Cahiers proposés. Seyès : ligne principale tous les 8 mm, trois lignes fines de 2 mm entre elles, marge rouge. Petits carreaux : 5 mm sur 5 mm. */
enum class Ruled(val fr: String, val ar: String) { SEYES("Grands carreaux (Seyès)", "مربعات كبيرة"), SMALL("Petits carreaux", "مربعات صغيرة"), SIMPLE("Lignes simples", "أسطر عادية") }
