package de.kreuzwortraetsel.domain.model

import kotlinx.serialization.Serializable

/** Eine Frage (Hinweis) zu einem platzierten Wort. */
@Serializable
data class ClueItem(
    val number: Int,
    val direction: Direction,
    val text: String,
    val answer: String,
    val startRow: Int,
    val startCol: Int,
    val length: Int,
) {
    /** Eindeutiger Schlüssel für bestätigte Wörter. */
    val key: String get() = "${direction.name}:$number"

    fun cells(): List<Pair<Int, Int>> = (0 until length).map { step ->
        when (direction) {
            Direction.ACROSS -> startRow to (startCol + step)
            Direction.DOWN -> (startRow + step) to startCol
        }
    }
}
