package de.kreuzwortraetsel.domain.model

import kotlinx.serialization.Serializable

/**
 * Vollständiges, serialisierbares Kreuzworträtsel. [cells] enthält alle [size] * [size]
 * Zellen in zeilenweiser Reihenfolge.
 */
@Serializable
data class CrosswordPuzzle(
    val id: String,
    val createdAt: Long,
    val size: Int,
    val cells: List<CrosswordCell>,
    val clues: List<ClueItem>,
    val hintsUsed: Int = 0,
    val isCompleted: Boolean = false,
    val confirmedClues: Set<String> = emptySet(),
) {
    fun cell(row: Int, col: Int): CrosswordCell? =
        if (row in 0 until size && col in 0 until size) cells[row * size + col] else null

    fun clue(number: Int, direction: Direction): ClueItem? =
        clues.firstOrNull { it.number == number && it.direction == direction }

    fun cluesFor(direction: Direction): List<ClueItem> =
        clues.filter { it.direction == direction }.sortedBy { it.number }

    fun completionPercent(): Int {
        val open = cells.filter { !it.isBlocked }
        if (open.isEmpty()) return 0
        val solved = open.count { it.userChar == it.solutionChar }
        return solved * 100 / open.size
    }

    fun isSolved(): Boolean {
        val open = cells.filter { !it.isBlocked }
        return open.isNotEmpty() && open.all { it.userChar == it.solutionChar }
    }

    fun withCell(row: Int, col: Int, transform: (CrosswordCell) -> CrosswordCell): CrosswordPuzzle {
        val index = row * size + col
        if (index !in cells.indices) return this
        return copy(cells = cells.toMutableList().also { it[index] = transform(it[index]) })
    }
}
