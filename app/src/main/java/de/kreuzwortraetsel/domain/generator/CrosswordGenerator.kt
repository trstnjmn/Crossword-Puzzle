package de.kreuzwortraetsel.domain.generator

import de.kreuzwortraetsel.domain.model.ClueItem
import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.Direction
import de.kreuzwortraetsel.domain.model.WordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.random.Random

/**
 * Erzeugt vollständig dynamische Kreuzworträtsel aus einem Wortpool.
 *
 * Es gibt keine vordefinierten Raster: Jeder Aufruf wählt eine zufällige Teilmenge des
 * Wortpools und ein zufälliges 10x10- oder 12x12-Raster. Wörter werden ausschließlich
 * an echten orthogonalen Kreuzungen platziert. Die Platzierungsregeln verbieten
 * Überlappungen gleicher Richtung, fehlende Freizellen vor/nach einem Wort und
 * parallele Nachbarwörter ohne Kreuzung. Alle Schleifen sind durch Schrittzahlen und
 * eine Zeitgrenze begrenzt, die Arbeit läuft auf [Dispatchers.Default].
 */
class CrosswordGenerator(private val random: Random = Random.Default) {

    suspend fun generate(
        wordPool: List<WordEntry>,
        size: Int = if (random.nextBoolean()) 10 else 12,
        maxDurationMs: Long = DEFAULT_MAX_DURATION_MS,
    ): CrosswordPuzzle = withContext(Dispatchers.Default) {
        require(size in erlaubteGroessen) { "Ungültige Rastergröße. Erlaubt sind 10 bis 32." }
        val entries = wordPool
            .asSequence()
            .map { WordEntry(it.word.trim().uppercase(), it.clue.trim()) }
            .filter { it.word.length in MIN_WORD_LENGTH..MAX_WORD_LENGTH }
            .filter { it.word.all { ch -> ch in 'A'..'Z' } && it.clue.isNotEmpty() }
            .distinctBy { it.word }
            .toList()
        require(entries.size >= 12) { "Der Wortpool enthält zu wenige gültige Wörter." }

        val deadline = System.nanoTime() + maxDurationMs.coerceIn(50L, 5_000L) * 1_000_000L
        var best: Grid? = null
        var attempt = 0
        while (attempt < MAX_ATTEMPTS && System.nanoTime() < deadline) {
            attempt++
            val attemptDeadline = minOf(deadline, System.nanoTime() + ATTEMPT_MS * 1_000_000L)
            val grid = buildGrid(entries, size, attemptDeadline)
            if (isValidGrid(grid)) {
                val current = best
                if (current == null || grid.placements.size > current.placements.size) best = grid
                if (grid.placements.size >= targetWordCount(size)) break
            }
        }
        buildPuzzle(best ?: buildInitialGrid(entries, size))
    }

    /** Baut ein Raster mit möglichst vielen sich kreuzenden Wörtern. */
    private fun buildGrid(entries: List<WordEntry>, size: Int, deadline: Long): Grid {
        val grid = buildInitialGrid(entries, size)
        val subset = entries.shuffled(random).take(minOf(SUBSET_SIZE, entries.size))
        // Vorsortierung nach Buchstaben: so wird gezielt ein Wort gesucht, das
        // an der gewählten Kreuzung wirklich passen kann.
        val nachBuchstabe = HashMap<Char, MutableList<WordEntry>>()
        for (eintrag in subset) {
            for (buchstabe in eintrag.word.toSet()) {
                nachBuchstabe.getOrPut(buchstabe) { mutableListOf() }.add(eintrag)
            }
        }
        val target = targetWordCount(size)
        var steps = 0
        while (grid.placements.size < target && steps < MAX_STEPS && System.nanoTime() < deadline) {
            steps++
            val anchor = grid.placements.random(random)
            val direction = opposite(anchor.direction)
            val anchorIndex = anchor.entry.word.indices.random(random)
            val letter = anchor.entry.word[anchorIndex]
            val moegliche = nachBuchstabe[letter] ?: continue
            val entry = moegliche.random(random)
            val word = entry.word
            if (word in grid.usedWords) continue
            for (wordIndex in word.indices.filter { word[it] == letter }.shuffled(random)) {
                val row: Int
                val col: Int
                if (direction == Direction.DOWN) {
                    col = anchor.col + anchorIndex
                    row = anchor.row - wordIndex
                } else {
                    row = anchor.row + anchorIndex
                    col = anchor.col - wordIndex
                }
                if (grid.canPlace(word, row, col, direction, true) > 0) {
                    grid.place(entry, row, col, direction)
                    break
                }
            }
        }
        return grid
    }

    /** Platziert ein langes Startwort zufällig in der Mitte des leeren Rasters. */
    private fun buildInitialGrid(entries: List<WordEntry>, size: Int): Grid {
        val grid = Grid(size)
        val subset = entries.shuffled(random).take(minOf(SUBSET_SIZE, entries.size))
        val preferred = subset.filter { it.word.length in 5..minOf(MAX_WORD_LENGTH, size - 2) }
        val first = preferred.randomOrNull(random)
            ?: entries.filter { it.word.length <= size - 2 }.random(random)
        val direction = if (random.nextBoolean()) Direction.ACROSS else Direction.DOWN
        val along = random.nextInt(1, size - first.word.length)
        val cross = random.nextInt(1, size - 1)
        val row = if (direction == Direction.DOWN) along else cross
        val col = if (direction == Direction.ACROSS) along else cross
        if (grid.canPlace(first.word, row, col, direction, false) >= 0) {
            grid.place(first, row, col, direction)
        }
        return grid
    }

    /** Vollständige Regelprüfung, bevor ein Raster als Lösung akzeptiert wird. */
    private fun isValidGrid(grid: Grid): Boolean {
        if (grid.placements.size < 2) return false
        val derived = deriveClues(grid) ?: return false
        if (derived.first.size != grid.placements.size) return false
        if (grid.placements.distinctBy { it.entry.word }.size != grid.placements.size) return false

        val acrossCells = mutableSetOf<Pair<Int, Int>>()
        val downCells = mutableSetOf<Pair<Int, Int>>()
        for (placement in grid.placements) {
            val target = if (placement.direction == Direction.ACROSS) acrossCells else downCells
            for (step in placement.entry.word.indices) {
                val r = placement.row + if (placement.direction == Direction.DOWN) step else 0
                val c = placement.col + if (placement.direction == Direction.ACROSS) step else 0
                if (!target.add(r to c)) return false // Überlappung gleicher Richtung
                if (!grid.inBounds(r, c) || grid.letters[r][c] != placement.entry.word[step]) return false
            }
            val beforeR = placement.row - if (placement.direction == Direction.DOWN) 1 else 0
            val beforeC = placement.col - if (placement.direction == Direction.ACROSS) 1 else 0
            val afterR = beforeR + if (placement.direction == Direction.DOWN) placement.entry.word.length + 1 else 0
            val afterC = beforeC + if (placement.direction == Direction.ACROSS) placement.entry.word.length + 1 else 0
            if (!grid.inBounds(beforeR, beforeC) || !grid.inBounds(afterR, afterC)) return false
            if (grid.occupied(beforeR, beforeC) || grid.occupied(afterR, afterC)) return false
        }
        // Keine parallelen Nachbarwörter ohne Kreuzung: nicht gekreuzte Zellen
        // dürfen keine besetzten senkrechten Nachbarn haben.
        for (r in 0 until grid.size) {
            for (c in 0 until grid.size) {
                if (!grid.occupied(r, c)) continue
                val intersection = grid.across[r][c] && grid.down[r][c]
                if (intersection) continue
                val neighbours = if (grid.across[r][c]) {
                    listOf((r - 1) to c, (r + 1) to c)
                } else {
                    listOf(r to (c - 1), r to (c + 1))
                }
                for ((nr, nc) in neighbours) {
                    if (grid.inBounds(nr, nc) && grid.occupied(nr, nc)) return false
                }
            }
        }
        var filled = 0
        for (r in 0 until grid.size) {
            for (c in 0 until grid.size) {
                if (grid.occupied(r, c)) filled++
            }
        }
        return filled == (acrossCells union downCells).size
    }

    /** Leitet Nummerierung und Fragen zeilenweise von links nach rechts aus dem Raster ab. */
    private fun deriveClues(grid: Grid): Pair<List<ClueItem>, Map<Pair<Int, Int>, Int>>? {
        val numbers = LinkedHashMap<Pair<Int, Int>, Int>()
        val starts = mutableListOf<Triple<Int, Int, Direction>>()
        var number = 0
        for (r in 0 until grid.size) {
            for (c in 0 until grid.size) {
                if (!grid.occupied(r, c)) continue
                val acrossStart = c + 1 < grid.size && grid.occupied(r, c + 1) &&
                    (c == 0 || !grid.occupied(r, c - 1))
                val downStart = r + 1 < grid.size && grid.occupied(r + 1, c) &&
                    (r == 0 || !grid.occupied(r - 1, c))
                if (acrossStart || downStart) {
                    number++
                    numbers[r to c] = number
                    if (acrossStart) starts += Triple(r, c, Direction.ACROSS)
                    if (downStart) starts += Triple(r, c, Direction.DOWN)
                }
            }
        }
        if (number == 0) return null
        val clues = mutableListOf<ClueItem>()
        for ((r, c, direction) in starts) {
            val answer = StringBuilder()
            var rr = r
            var cc = c
            while (grid.inBounds(rr, cc) && grid.occupied(rr, cc)) {
                answer.append(grid.letters[rr][cc])
                if (direction == Direction.ACROSS) cc++ else rr++
            }
            val text = answer.toString()
            if (text.length !in MIN_WORD_LENGTH..MAX_WORD_LENGTH) return null
            val placement = grid.placements.firstOrNull {
                it.entry.word == text && it.direction == direction && it.row == r && it.col == c
            } ?: return null
            clues += ClueItem(
                number = numbers.getValue(r to c),
                direction = direction,
                text = placement.entry.clue,
                answer = text,
                startRow = r,
                startCol = c,
                length = text.length,
            )
        }
        if (clues.size != grid.placements.size) return null
        return clues.sortedWith(compareBy({ it.number }, { it.direction })) to numbers
    }

    private fun buildPuzzle(grid: Grid): CrosswordPuzzle {
        val (clues, numbers) = deriveClues(grid)
            ?: throw IllegalStateException("Es konnte kein gültiges Raster erzeugt werden.")
        val cells = ArrayList<CrosswordCell>(grid.size * grid.size)
        for (r in 0 until grid.size) {
            for (c in 0 until grid.size) {
                val ch = grid.letters[r][c]
                cells += if (ch == null) {
                    CrosswordCell(row = r, col = c)
                } else {
                    CrosswordCell(
                        row = r,
                        col = c,
                        solutionChar = ch,
                        userChar = null,
                        number = numbers[r to c],
                        isBlocked = false,
                        isHintRevealed = false,
                    )
                }
            }
        }
        return CrosswordPuzzle(
            id = UUID.randomUUID().toString(),
            createdAt = System.currentTimeMillis(),
            size = grid.size,
            cells = cells,
            clues = clues,
            hintsUsed = 0,
            isCompleted = false,
        )
    }

    private fun opposite(direction: Direction): Direction = when (direction) {
        Direction.ACROSS -> Direction.DOWN
        Direction.DOWN -> Direction.ACROSS
    }

    /** Große Raster brauchen deutlich mehr Wörter, sonst wirken sie fast nur blockiert. */
    private fun targetWordCount(size: Int): Int =
        maxOf(10, (size * size) / 7).coerceAtMost(MAX_PLACEMENTS)

    /** Internes Arbeitsraster: Buchstaben und Richtungszugehörigkeit pro Zelle. */
    private class Grid(val size: Int) {
        val letters = Array(size) { arrayOfNulls<Char>(size) }
        val across = Array(size) { BooleanArray(size) }
        val down = Array(size) { BooleanArray(size) }
        val placements = mutableListOf<Placement>()
        val usedWords = mutableSetOf<String>()

        fun inBounds(r: Int, c: Int): Boolean = r in 0 until size && c in 0 until size
        fun occupied(r: Int, c: Int): Boolean = letters[r][c] != null

        /** Liefert die Anzahl der Kreuzungen oder -1 bei Regelverstoß. */
        fun canPlace(word: String, row: Int, col: Int, direction: Direction, requireCrossing: Boolean): Int {
            val last = word.length - 1
            val endR = row + if (direction == Direction.DOWN) last else 0
            val endC = col + if (direction == Direction.ACROSS) last else 0
            if (!inBounds(row, col) || !inBounds(endR, endC)) return -1

            val beforeR = row - if (direction == Direction.DOWN) 1 else 0
            val beforeC = col - if (direction == Direction.ACROSS) 1 else 0
            val afterR = endR + if (direction == Direction.DOWN) 1 else 0
            val afterC = endC + if (direction == Direction.ACROSS) 1 else 0
            // Jedes Wort braucht eine echte, leere Zelle davor und danach: die
            // Zelle davor nimmt im Raster den Hinweistext mit Pfeil auf.
            if (!inBounds(beforeR, beforeC) || !inBounds(afterR, afterC)) return -1
            if (occupied(beforeR, beforeC) || occupied(afterR, afterC)) return -1

            var crossings = 0
            for (step in word.indices) {
                val r = row + if (direction == Direction.DOWN) step else 0
                val c = col + if (direction == Direction.ACROSS) step else 0
                val ch = word[step]
                if (occupied(r, c)) {
                    if (letters[r][c] != ch) return -1
                    // Kreuzungen nur mit genau einem Wort der anderen Richtung.
                    if (direction == Direction.ACROSS) {
                        if (across[r][c] || !down[r][c]) return -1
                    } else {
                        if (down[r][c] || !across[r][c]) return -1
                    }
                    crossings++
                } else {
                    // Freie Zellen dürfen keine senkrechten Nachbarn haben; sonst
                    // entstehen parallele Wörter ohne Kreuzung oder ungewollte Wortläufe.
                    val neighbours = if (direction == Direction.ACROSS) {
                        listOf((r - 1) to c, (r + 1) to c)
                    } else {
                        listOf(r to (c - 1), r to (c + 1))
                    }
                    for ((nr, nc) in neighbours) {
                        if (inBounds(nr, nc) && occupied(nr, nc)) return -1
                    }
                }
            }
            if (requireCrossing && crossings < 1) return -1
            if (crossings > MAX_CROSSINGS) return -1
            return crossings
        }

        fun place(entry: WordEntry, row: Int, col: Int, direction: Direction) {
            for (step in entry.word.indices) {
                val r = row + if (direction == Direction.DOWN) step else 0
                val c = col + if (direction == Direction.ACROSS) step else 0
                letters[r][c] = entry.word[step]
                if (direction == Direction.ACROSS) across[r][c] = true else down[r][c] = true
            }
            placements += Placement(entry, row, col, direction)
            usedWords += entry.word
        }
    }

    private data class Placement(
        val entry: WordEntry,
        val row: Int,
        val col: Int,
        val direction: Direction,
    )

    private companion object {
        const val MIN_WORD_LENGTH = 3
        const val MAX_WORD_LENGTH = 9
        const val SUBSET_SIZE = 600
        const val MAX_PLACEMENTS = 200
        const val MAX_ATTEMPTS = 6
        const val MAX_STEPS = 20000
        const val ATTEMPT_MS = 250L
        const val DEFAULT_MAX_DURATION_MS = 1800L
        const val MAX_CROSSINGS = 3
        val erlaubteGroessen = listOf(10, 12, 14, 16, 20, 24, 28, 32)
    }
}
