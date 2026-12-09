package de.kreuzwortraetsel.domain.model

import kotlinx.serialization.Serializable

/**
 * Eine einzelne Zelle des Rasters. Blockierte Zellen besitzen weder Lösungsbuchstaben
 * noch eine Nummer. [userChar] ist die Eingabe des Spielers, [isHintRevealed] markiert
 * Buchstaben, die durch einen Hinweis aufgedeckt wurden.
 */
@Serializable
data class CrosswordCell(
    val row: Int,
    val col: Int,
    val solutionChar: Char? = null,
    val userChar: Char? = null,
    val number: Int? = null,
    val isBlocked: Boolean = true,
    val isHintRevealed: Boolean = false,
)
