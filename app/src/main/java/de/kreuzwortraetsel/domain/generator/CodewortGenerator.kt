package de.kreuzwortraetsel.domain.generator

import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.Spielmodus
import de.kreuzwortraetsel.domain.model.WordEntry
import kotlin.random.Random

/**
 * Erzeugt ein Zahlenkreuzworträtsel (Codeword) aus einem gelösten Kreuzwortraster.
 *
 * Jeder vorkommende Buchstabe bekommt eine zufällige Codezahl von 1 bis 26.
 * Die Fragen entfallen: Der Spieler erschließt die Zuordnung aus den Wörtern.
 * Ein paar Zahlen werden als Starthilfe vorgegeben; ihre Zellen sind bereits
 * mit dem richtigen Buchstaben gefüllt und als Hinweis markiert.
 */
class CodewortGenerator(
    private val crosswordGenerator: CrosswordGenerator = CrosswordGenerator(),
    private val random: Random = Random.Default,
) {

    suspend fun generate(wordPool: List<WordEntry>, size: Int): CrosswordPuzzle =
        verschluessle(crosswordGenerator.generate(wordPool, size = size))

    fun verschluessle(basis: CrosswordPuzzle): CrosswordPuzzle {
        val buchstaben = basis.cells.mapNotNull { it.solutionChar }.distinct().shuffled(random)
        require(buchstaben.isNotEmpty() && buchstaben.size <= 26) {
            "Die Lösung muss zwischen 1 und 26 verschiedenen Buchstaben enthalten."
        }
        val codeZahl = buchstaben.mapIndexed { index, buchstabe -> buchstabe to index + 1 }.toMap()
        val starter = codeZahl.values.shuffled(random).take(START_BUCHSTABEN)
        val zellen = basis.cells.map { zelle ->
            if (zelle.isBlocked) {
                CrosswordCell(row = zelle.row, col = zelle.col)
            } else {
                val code = codeZahl.getValue(zelle.solutionChar!!)
                val gegeben = code in starter
                CrosswordCell(
                    row = zelle.row,
                    col = zelle.col,
                    solutionChar = zelle.solutionChar,
                    userChar = if (gegeben) zelle.solutionChar else null,
                    number = code,
                    isBlocked = false,
                    isHintRevealed = gegeben,
                )
            }
        }
        return CrosswordPuzzle(
            id = basis.id,
            createdAt = basis.createdAt,
            size = basis.size,
            cells = zellen,
            clues = emptyList(),
            mode = Spielmodus.ZAHLENRAETSEL,
        )
    }

    private companion object {
        const val START_BUCHSTABEN = 3
    }
}
