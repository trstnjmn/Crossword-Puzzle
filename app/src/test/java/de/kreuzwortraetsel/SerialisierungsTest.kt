package de.kreuzwortraetsel

import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SerialisierungsTest {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun buchstabenUeberlebenSpeichern() {
        val zellen = listOf(
            CrosswordCell(0, 0, 'A', 'A', 1, false, false),
            CrosswordCell(0, 1, 'B', null, null, false, false),
            CrosswordCell(0, 2),
        )
        val puzzle = CrosswordPuzzle("test", 1L, 2, zellen, emptyList(), 3, false)
        val text = json.encodeToString(CrosswordPuzzle.serializer(), puzzle)
        println("JSON: $text")
        val geladen = json.decodeFromString<CrosswordPuzzle>(text)
        assertEquals('A', geladen.cells[0].userChar)
        assertEquals('B', geladen.cells[1].solutionChar)
        assertEquals(null, geladen.cells[1].userChar)
        assertEquals(3, geladen.hintsUsed)
        val veraendert = geladen.withCell(0, 1) { it.copy(userChar = 'B') }
        val nochmal = json.decodeFromString<CrosswordPuzzle>(
            json.encodeToString(CrosswordPuzzle.serializer(), veraendert),
        )
        assertEquals('B', nochmal.cells[1].userChar)
    }
}
