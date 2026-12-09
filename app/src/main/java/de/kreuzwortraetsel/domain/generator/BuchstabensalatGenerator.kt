package de.kreuzwortraetsel.domain.generator

import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.SALAT_GROESSEN
import de.kreuzwortraetsel.domain.model.SALAT_STANDARD_GROESSE
import de.kreuzwortraetsel.domain.model.Spielmodus
import de.kreuzwortraetsel.domain.model.Suchrichtung
import de.kreuzwortraetsel.domain.model.Suchwort
import de.kreuzwortraetsel.domain.model.WordEntry
import java.util.UUID
import kotlin.random.Random

/**
 * Erzeugt einen Buchstabensalat: Wörter aus dem Wortpool liegen waagerecht,
 * senkrecht oder diagonal im Raster, der Rest wird mit zufälligen Buchstaben
 * aufgefüllt. Der Spieler verbindet Anfang und Ende eines Wortes mit dem Finger;
 * die gefundene Buchstabenfolge wird mit den [Suchwort]-Einträgen verglichen.
 */
class BuchstabensalatGenerator(private val random: Random = Random.Default) {

    fun generate(wordPool: List<WordEntry>, size: Int = SALAT_STANDARD_GROESSE): CrosswordPuzzle {
        require(size in SALAT_GROESSEN) { "Ungültige Rastergröße für den Buchstabensalat." }
        val eintraege = wordPool
            .asSequence()
            .map { WordEntry(it.word.trim().uppercase(), it.clue.trim()) }
            .filter { it.word.length in MIN_WORTLAENGE..minOf(MAX_WORTLAENGE, size) }
            .filter { it.word.all { ch -> ch in 'A'..'Z' } && it.clue.isNotEmpty() }
            .distinctBy { it.word }
            .shuffled(random)
            .take(SUBSET_GROESSE)
            .toList()
        require(eintraege.size >= 6) { "Der Wortpool enthält zu wenige gültige Wörter." }

        val buchstaben = Array(size) { arrayOfNulls<Char>(size) }
        val versteckt = mutableListOf<Suchwort>()
        val ziel = maxOf(6, size - 2)
        var schritte = 0
        while (versteckt.size < ziel && schritte < MAX_SCHRITTE) {
            schritte++
            val eintrag = eintraege.random(random)
            if (versteckt.any { it.wort == eintrag.word }) continue
            val richtung = Suchrichtung.entries.random(random)
            val laenge = eintrag.word.length
            val minRow = if (richtung.dr < 0) laenge - 1 else 0
            val maxRow = if (richtung.dr > 0) size - laenge else size - 1
            val minCol = if (richtung.dc < 0) laenge - 1 else 0
            val maxCol = if (richtung.dc > 0) size - laenge else size - 1
            if (minRow > maxRow || minCol > maxCol) continue
            val row = random.nextInt(minRow, maxRow + 1)
            val col = random.nextInt(minCol, maxCol + 1)
            val zellen = (0 until laenge).map { step ->
                (row + richtung.dr * step) to (col + richtung.dc * step)
            }
            if (zellen.withIndex().any { (index, position) ->
                    val vorhanden = buchstaben[position.first][position.second]
                    vorhanden != null && vorhanden != eintrag.word[index]
                }
            ) continue
            zellen.withIndex().forEach { (index, position) ->
                buchstaben[position.first][position.second] = eintrag.word[index]
            }
            versteckt += Suchwort(
                wort = eintrag.word,
                hinweis = eintrag.clue,
                startRow = row,
                startCol = col,
                richtung = richtung,
            )
        }

        // Freie Zellen erhalten Buchstaben aus dem Wortpool, damit der Salat
        // nach deutschen Wörtern aussieht und nicht nach einer Zufallsfolge.
        val vorrat = eintraege.flatMap { it.word.toList() }
        val zellen = ArrayList<CrosswordCell>(size * size)
        for (r in 0 until size) {
            for (c in 0 until size) {
                val zeichen = buchstaben[r][c] ?: vorrat.random(random)
                zellen += CrosswordCell(
                    row = r,
                    col = c,
                    solutionChar = zeichen,
                    isBlocked = false,
                )
            }
        }
        return CrosswordPuzzle(
            id = UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis(),
            size = size,
            cells = zellen,
            clues = emptyList(),
            mode = Spielmodus.BUCHSTABENSALAT,
            suchwoerter = versteckt,
        )
    }

    private companion object {
        const val MIN_WORTLAENGE = 3
        const val MAX_WORTLAENGE = 8
        const val SUBSET_GROESSE = 600
        const val MAX_SCHRITTE = 8000
    }
}
