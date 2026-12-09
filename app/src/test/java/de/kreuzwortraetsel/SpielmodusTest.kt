package de.kreuzwortraetsel

import de.kreuzwortraetsel.domain.generator.BuchstabensalatGenerator
import de.kreuzwortraetsel.domain.generator.CodewortGenerator
import de.kreuzwortraetsel.domain.generator.CrosswordGenerator
import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.SALAT_GROESSEN
import de.kreuzwortraetsel.domain.model.SALAT_MIN_GROESSE
import de.kreuzwortraetsel.domain.model.Spielmodus
import de.kreuzwortraetsel.domain.model.Suchrichtung
import de.kreuzwortraetsel.domain.model.Suchwort
import de.kreuzwortraetsel.domain.model.WordEntry
import de.kreuzwortraetsel.domain.model.codeBelegung
import de.kreuzwortraetsel.domain.model.codeZahlen
import de.kreuzwortraetsel.domain.model.empfohleneSalatGroesse
import de.kreuzwortraetsel.domain.model.gegebeneCodes
import de.kreuzwortraetsel.domain.model.passendeSalatGroessen
import de.kreuzwortraetsel.domain.model.verfuegbareSalatSeiteDp
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class SpielmodusTest {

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
    fun `zahlenraetsel verschluesselt jeden Buchstaben eindeutig`() {
        val pool = ladeWortpool()
        val generator = CodewortGenerator(CrosswordGenerator(Random(7)), Random(11))
        repeat(5) {
            val raetsel = runBlocking { generator.generate(pool, size = 10) }
            assertEquals(Spielmodus.ZAHLENRAETSEL, raetsel.mode)
            assertTrue(raetsel.clues.isEmpty())
            val codes = raetsel.codeZahlen()
            assertTrue(codes.isNotEmpty() && codes.size <= 26)
            assertEquals(codes, codes.sorted())
            assertTrue(codes.all { it in 1..26 })

            val buchstabeZuCode = mutableMapOf<Char, Int>()
            val codeZuBuchstabe = mutableMapOf<Int, Char>()
            for (zelle in raetsel.cells) {
                if (zelle.isBlocked) {
                    assertNull(zelle.number)
                    assertNull(zelle.solutionChar)
                    continue
                }
                val code = zelle.number!!
                val buchstabe = zelle.solutionChar!!
                assertEquals("Eine Zahl darf nur für einen Buchstaben stehen",
                    codeZuBuchstabe.getOrPut(code) { buchstabe }, buchstabe)
                assertEquals("Ein Buchstabe darf nur eine Zahl haben",
                    buchstabeZuCode.getOrPut(buchstabe) { code }, code)
            }
            assertEquals(codes.size, buchstabeZuCode.size)

            val gegeben = raetsel.gegebeneCodes()
            assertEquals(3, gegeben.size)
            assertEquals(gegeben, raetsel.codeBelegung().keys)
            for (zelle in raetsel.cells) {
                if (!zelle.isBlocked && zelle.number in gegeben) {
                    assertEquals(zelle.solutionChar, zelle.userChar)
                    assertTrue(zelle.isHintRevealed)
                } else {
                    assertNull(zelle.userChar)
                    assertFalse(zelle.isHintRevealed)
                }
            }
        }
    }

    @Test
    fun `buchstabensalat versteckt auffindbare Woerter in allen Groessen`() {
        val pool = ladeWortpool()
        val woerterImPool = pool.associateBy { it.word.uppercase() }
        SALAT_GROESSEN.forEachIndexed { index, groesse ->
            val raetsel = BuchstabensalatGenerator(Random(100 + index))
                .generate(pool, size = groesse)
            assertEquals(Spielmodus.BUCHSTABENSALAT, raetsel.mode)
            assertEquals(groesse, raetsel.size)
            assertEquals(groesse * groesse, raetsel.cells.size)
            assertTrue(raetsel.clues.isEmpty())
            assertEquals(
                "Wortzahl bei ${groesse}x${groesse}",
                maxOf(6, groesse - 2),
                raetsel.suchwoerter.size,
            )
            assertEquals(
                raetsel.suchwoerter.size,
                raetsel.suchwoerter.map { it.wort }.toSet().size,
            )
            for (zelle in raetsel.cells) {
                assertFalse(zelle.isBlocked)
                assertTrue(zelle.solutionChar!! in 'A'..'Z')
                assertNull(zelle.userChar)
                assertNull(zelle.number)
            }
            for (wort in raetsel.suchwoerter) {
                assertTrue(wort.wort.length in 3..8)
                assertEquals(woerterImPool[wort.wort]?.clue, wort.hinweis)
                val zellen = wort.zellen()
                assertEquals(wort.wort.length, zellen.size)
                zellen.forEachIndexed { buchstabe, (row, col) ->
                    assertTrue(row in 0 until raetsel.size && col in 0 until raetsel.size)
                    assertEquals(wort.wort[buchstabe], raetsel.cell(row, col)!!.solutionChar)
                }
            }
            assertTrue(raetsel.gefundeneWoerter.isEmpty())
            assertFalse(raetsel.isSolved())
            assertEquals(0, raetsel.fortschrittProzent())
            val geloest = raetsel.copy(
                gefundeneWoerter = raetsel.suchwoerter.map { it.wort }.toSet(),
            )
            assertTrue(geloest.isSolved())
            assertEquals(100, geloest.fortschrittProzent())
        }
    }

    @Test
    fun `salatgroessen passen sich an den Bildschirm an`() {
        assertEquals(344, verfuegbareSalatSeiteDp(360, 800))
        assertEquals(listOf(8, 10), passendeSalatGroessen(360, 800))
        assertEquals(10, empfohleneSalatGroesse(360, 800))
        assertEquals(SALAT_GROESSEN, passendeSalatGroessen(800, 1280))
        assertEquals(20, empfohleneSalatGroesse(800, 1280))
        // Im Querformat begrenzt die Höhe, nicht die Breite.
        assertEquals(listOf(8, 10, 12), passendeSalatGroessen(1200, 700))
        assertEquals(12, empfohleneSalatGroesse(1200, 700))
        // Auf sehr kleinen Displays bleibt wenigstens die kleinste Größe.
        assertEquals(listOf(SALAT_MIN_GROESSE), passendeSalatGroessen(320, 480))
        // Alle angebotenen Größen bleiben ohne Zoomen bedienbar.
        val seite = verfuegbareSalatSeiteDp(360, 800)
        assertTrue(passendeSalatGroessen(360, 800).size >= 2)
        for (groesse in passendeSalatGroessen(360, 800)) {
            assertTrue("$groesse muss mindestens 32 dp pro Zelle bieten", seite / groesse >= 32)
        }
    }

    @Test
    fun `richtungen liefern benachbarte Zellen`() {
        assertEquals(
            listOf(2 to 3, 2 to 4, 2 to 5),
            Suchwort("ABC", "Frage", 2, 3, Suchrichtung.RECHTS).zellen(),
        )
        assertEquals(
            listOf(4 to 6, 3 to 5, 2 to 4),
            Suchwort("ABC", "Frage", 4, 6, Suchrichtung.LINKS_OBEN).zellen(),
        )
        assertEquals(Suchrichtung.RECHTS_UNTEN, Suchrichtung.ausDelta(1, 1))
        assertEquals(null, Suchrichtung.ausDelta(2, 0))
    }

    @Test
    fun `spielmodus und salonfortschritt ueberleben die Serialisierung`() {
        val serializer = Json { prettyPrint = true; encodeDefaults = true }
        val zellen = listOf(CrosswordCell(0, 0, 'A', null, null, false))
        val salat = CrosswordPuzzle(
            id = "salat",
            createdAt = 1L,
            size = 1,
            cells = zellen,
            clues = emptyList(),
            mode = Spielmodus.BUCHSTABENSALAT,
            suchwoerter = listOf(Suchwort("ABC", "Frage", 0, 0, Suchrichtung.RECHTS)),
            gefundeneWoerter = setOf("ABC"),
            enthuellteWoerter = setOf("ABC"),
        )
        val geladen = serializer.decodeFromString<CrosswordPuzzle>(
            serializer.encodeToString(CrosswordPuzzle.serializer(), salat),
        )
        assertEquals(Spielmodus.BUCHSTABENSALAT, geladen.mode)
        assertEquals(listOf("ABC"), geladen.suchwoerter.map { it.wort })
        assertEquals(setOf("ABC"), geladen.gefundeneWoerter)
        assertEquals(setOf("ABC"), geladen.enthuellteWoerter)
        assertTrue(geladen.isSolved())
    }
}
