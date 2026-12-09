package de.kreuzwortraetsel.data.repository

import android.content.Context
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Speichert jedes Rätsel als eigene JSON-Datei in `context.filesDir/puzzles/`.
 * Geschrieben wird atomar: erst eine temporäre Datei, dann `renameTo` auf den
 * endgültigen Dateinamen. So bleibt bei einem Abbruch immer eine lesbare Datei übrig.
 */
class PuzzleRepository(context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val directory = File(context.applicationContext.filesDir, DIRECTORY_NAME)

    suspend fun listPuzzles(): List<CrosswordPuzzle> = withContext(Dispatchers.IO) {
        ensureDirectory()
        directory.listFiles { file -> file.isFile && file.name.endsWith(JSON_SUFFIX) }
            ?.mapNotNull { runCatching { json.decodeFromString<CrosswordPuzzle>(it.readText()) }.getOrNull() }
            ?.filter { it.cells.size == it.size * it.size }
            ?.sortedByDescending { it.createdAt }
            ?: emptyList()
    }

    suspend fun loadPuzzle(id: String): CrosswordPuzzle? = withContext(Dispatchers.IO) {
        val file = puzzleFile(id) ?: return@withContext null
        if (!file.exists()) return@withContext null
        runCatching { json.decodeFromString<CrosswordPuzzle>(file.readText()) }.getOrNull()
    }

    suspend fun savePuzzle(puzzle: CrosswordPuzzle) = withContext(Dispatchers.IO) {
        ensureDirectory()
        val target = puzzleFile(puzzle.id) ?: return@withContext
        val temporary = File(directory, "${puzzle.id}$TEMP_SUFFIX")
        temporary.writeText(json.encodeToString(CrosswordPuzzle.serializer(), puzzle), Charsets.UTF_8)
        if (target.exists()) target.delete()
        if (!temporary.renameTo(target)) {
            // Fallback für Dateisysteme, die das Überschreiben per renameTo verweigern.
            target.writeText(temporary.readText(), Charsets.UTF_8)
            temporary.delete()
        }
    }

    suspend fun deletePuzzle(id: String) = withContext(Dispatchers.IO) {
        puzzleFile(id)?.delete()
        File(directory, "$id$TEMP_SUFFIX").delete()
    }

    private fun ensureDirectory() {
        if (!directory.exists()) directory.mkdirs()
    }

    private fun puzzleFile(id: String): File? {
        if (!id.all { it.isLetterOrDigit() || it == '-' || it == '_' }) return null
        return File(directory, "$id$JSON_SUFFIX")
    }

    private companion object {
        const val DIRECTORY_NAME = "puzzles"
        const val JSON_SUFFIX = ".json"
        const val TEMP_SUFFIX = ".tmp"
    }
}
