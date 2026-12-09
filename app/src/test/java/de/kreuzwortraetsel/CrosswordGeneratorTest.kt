package de.kreuzwortraetsel

import de.kreuzwortraetsel.domain.generator.CrosswordGenerator
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.Direction
import de.kreuzwortraetsel.domain.model.WordEntry
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class CrosswordGeneratorTest {

    private val json = Json { ignoreUnknownKeys = true }

    private fun ladeWortpool(): List<WordEntry> {
        val datei = listOf(
            File("src/main/assets/words.json"),
            File("app/src/main/assets/words.json"),
            File("../app/src/main/assets/words.json"),
        ).firstOrNull { it.exists() } ?: error("words.json wurde nicht gefunden")
        return json.decodeFromString<List<WordEntry>>(datei.readText(Charsets.UTF_8))
    }

    @Test
    fun `words json enthaelt 200 saubere deutsche Eintraege`() {
        val eintraege = ladeWortpool()
        assertEquals(2000, eintraege.size)
        assertEquals(2000, eintraege.map { it.word }.toSet().size)
        for (eintrag in eintraege) {
            assertTrue("${eintrag.word} muss aus A-Z bestehen", eintrag.word.all { it in 'A'..'Z' })
            assertTrue("${eintrag.word} muss 3 bis 9 Buchstaben haben", eintrag.word.length in 3..9)
            assertTrue("${eintrag.word} braucht eine deutsche Frage", eintrag.clue.isNotBlank())
            assertEquals(eintrag.word, eintrag.word.uppercase())
        }
        assertTrue(eintraege.any { it.word.length == 3 })
        assertTrue(eintraege.any { it.word.length == 9 })
        val buchstaben = eintraege.flatMap { it.word.toList() }
        val haeufig = buchstaben.count { it == 'E' }
        assertTrue("Häufige Buchstaben sollen überwiegen", haeufig > buchstaben.size / 10)
    }

    @Test
    fun `fuenfzehn aufeinanderfolgende Raetsel verletzen keine Regel`() {
        val pool = ladeWortpool()
        val generator = CrosswordGenerator(Random(2026))
        val ids = mutableSetOf<String>()
        repeat(15) { durchlauf ->
            val groesse = listOf(10, 12, 14, 16, 20, 24, 28, 32)[durchlauf % 8]
            val raetsel = runBlocking { generator.generate(pool, size = groesse) }
            assertTrue("Rätsel-IDs müssen eindeutig sein", ids.add(raetsel.id))
            pruefeRegeln(raetsel, pool)
        }
    }

    private fun pruefeRegeln(raetsel: CrosswordPuzzle, pool: List<WordEntry>) {
        val groesse = raetsel.size
        val woerter = pool.associateBy { it.word }
        assertTrue(
            "Rastergröße muss zwischen 10 und 32 liegen",
            groesse in listOf(10, 12, 14, 16, 20, 24, 28, 32),
        )
        assertEquals(groesse * groesse, raetsel.cells.size)
        assertEquals(0, raetsel.hintsUsed)
        assertFalse(raetsel.isCompleted)
        assertTrue("Am Anfang sind keine Wörter bestätigt", raetsel.confirmedClues.isEmpty())
        assertTrue("Mindestens zwei Wörter", raetsel.clues.size >= 2)
        assertEquals(
            "Jede Frage braucht einen eindeutigen Bestätigungsschlüssel",
            raetsel.clues.size,
            raetsel.clues.map { it.key }.toSet().size,
        )

        // Alle Zellen liegen zeilenweise in der richtigen Reihenfolge vor.
        for (zeile in 0 until groesse) {
            for (spalte in 0 until groesse) {
                val zelle = raetsel.cell(zeile, spalte)
                assertNotNull(zelle)
                assertEquals(zeile, zelle!!.row)
                assertEquals(spalte, zelle.col)
                if (zelle.isBlocked) {
                    assertNull(zelle.solutionChar)
                    assertNull(zelle.userChar)
                    assertNull(zelle.number)
                    assertFalse(zelle.isHintRevealed)
                } else {
                    assertNotNull(zelle.solutionChar)
                    assertTrue(zelle.solutionChar in 'A'..'Z')
                    assertNull(zelle.userChar)
                    assertFalse(zelle.isHintRevealed)
                }
            }
        }

        val waagerecht = mutableSetOf<Pair<Int, Int>>()
        val senkrecht = mutableSetOf<Pair<Int, Int>>()
        for (frage in raetsel.clues) {
            val eintrag = woerter[frage.answer]
            assertNotNull("${frage.answer} muss im Wortpool stehen", eintrag)
            assertEquals(eintrag!!.clue, frage.text)
            assertEquals(frage.answer.length, frage.length)
            assertEquals(frage.number, raetsel.cell(frage.startRow, frage.startCol)!!.number)
            val ziel = if (frage.direction == Direction.ACROSS) waagerecht else senkrecht
            val zellen = frage.cells()
            assertEquals(frage.length, zellen.size)
            zellen.forEachIndexed { index, (zeile, spalte) ->
                val zelle = raetsel.cell(zeile, spalte)!!
                assertFalse("Wortzelle darf nicht blockiert sein", zelle.isBlocked)
                assertEquals(frage.answer[index], zelle.solutionChar)
                assertTrue("Keine Überlappung gleicher Richtung", ziel.add(zeile to spalte))
            }
            // Unmittelbar vor und nach jedem Wort muss eine leere/blockierte Zelle liegen.
            val (vorZeile, vorSpalte) = if (frage.direction == Direction.ACROSS) {
                frage.startRow to (frage.startCol - 1)
            } else {
                (frage.startRow - 1) to frage.startCol
            }
            val (nachZeile, nachSpalte) = if (frage.direction == Direction.ACROSS) {
                frage.startRow to (frage.startCol + frage.length)
            } else {
                (frage.startRow + frage.length) to frage.startCol
            }
            // Die Zelle vor dem Wort liegt im Raster und trägt den Hinweistext.
            val hinweisZelle = raetsel.cell(vorZeile, vorSpalte)
            assertNotNull("Hinweiszelle für ${frage.answer} fehlt", hinweisZelle)
            assertTrue("Hinweiszelle muss blockiert sein", hinweisZelle!!.isBlocked)
            raetsel.cell(nachZeile, nachSpalte)?.let { assertTrue("Freizelle nach dem Wort", it.isBlocked) }
        }

        // Jede Buchstabenzelle gehört zu einem Wort, Kreuzungen sind echte
        // orthogonale Schnittpunkte (ein waagerechtes und ein senkrechtes Wort).
        var kreuzungen = 0
        for (zelle in raetsel.cells) {
            if (zelle.isBlocked) continue
            val position = zelle.row to zelle.col
            val hatWaagerecht = position in waagerecht
            val hatSenkrecht = position in senkrecht
            assertTrue("Streubuchstabe bei ${zelle.row}/${zelle.col}", hatWaagerecht || hatSenkrecht)
            if (hatWaagerecht && hatSenkrecht) {
                kreuzungen++
                continue
            }
            // Nicht gekreuzte Zellen dürfen keine besetzten senkrechten Nachbarn
            // haben (keine parallelen Wörter ohne Kreuzung).
            val nachbarn = if (hatWaagerecht) {
                listOf((zelle.row - 1) to zelle.col, (zelle.row + 1) to zelle.col)
            } else {
                listOf(zelle.row to (zelle.col - 1), zelle.row to (zelle.col + 1))
            }
            for ((zeile, spalte) in nachbarn) {
                raetsel.cell(zeile, spalte)?.let { assertTrue("Verbotene Nachbarschaft", it.isBlocked) }
            }
        }
        assertTrue("Mindestens eine echte Kreuzung", kreuzungen >= 1)

        // Fortlaufende Nummerierung von oben nach unten, links nach rechts.
        val anfaenge = raetsel.clues.map { it.startRow to it.startCol }.toSet()
        var erwartet = 1
        for (position in 0 until groesse * groesse) {
            val zelle = raetsel.cells[position]
            if (zelle.row to zelle.col in anfaenge) {
                assertEquals("Nummerierung bei ${zelle.row}/${zelle.col}", erwartet, zelle.number)
                erwartet++
            } else {
                assertNull("Nur Wortanfänge haben Nummern", zelle.number)
            }
        }
        assertEquals(anfaenge.size + 1, erwartet)
    }
}
