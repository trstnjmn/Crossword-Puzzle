package de.kreuzwortraetsel.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.kreuzwortraetsel.data.repository.PuzzleRepository
import de.kreuzwortraetsel.data.update.UpdateRepository
import de.kreuzwortraetsel.domain.generator.BuchstabensalatGenerator
import de.kreuzwortraetsel.domain.generator.CodewortGenerator
import de.kreuzwortraetsel.domain.generator.CrosswordGenerator
import de.kreuzwortraetsel.domain.model.ClueItem
import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.Direction
import de.kreuzwortraetsel.domain.model.SALAT_GROESSEN
import de.kreuzwortraetsel.domain.model.SALAT_STANDARD_GROESSE
import de.kreuzwortraetsel.domain.model.Spielmodus
import de.kreuzwortraetsel.domain.model.UpdateInfo
import de.kreuzwortraetsel.domain.model.WordEntry
import de.kreuzwortraetsel.domain.model.codeBelegung
import de.kreuzwortraetsel.domain.model.codeZahlen
import de.kreuzwortraetsel.domain.model.gegebeneCodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/** Unveränderlicher UI-Zustand, der als [StateFlow] an Compose geliefert wird. */
data class CrosswordUiState(
    val screen: Screen = Screen.HOME,
    val savedPuzzles: List<CrosswordPuzzle> = emptyList(),
    val puzzle: CrosswordPuzzle? = null,
    val isGenerating: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val direction: Direction = Direction.ACROSS,
    val selectedRow: Int = 0,
    val selectedCol: Int = 0,
    val activeNumber: Int? = null,
    val clueTab: Direction = Direction.ACROSS,
    val showCompletionDialog: Boolean = false,
    val updateInfo: UpdateInfo? = null,
    val updateMessage: String? = null,
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateProgress: Int = 0,
    val falschesWort: FalschesWortEreignis? = null,
    val systemTastatur: Boolean = true,
    val punkte: Int = 0,
    val freigeschalteteErfolge: Set<String> = emptySet(),
    val erfolgStatistik: ErfolgStatistik = ErfolgStatistik(),
    val neuerErfolg: Erfolg? = null,
    val tastaturAnfrage: Long = 0L,
    val ansichtZuruecksetzen: Long = 0L,
    val dunkelModus: Int = 0,
    val meldung: String? = null,
    val automatischeUpdatePruefung: Boolean = true,
    val falscheWoerterMarkieren: Boolean = true,
    val bestaetigteAusblenden: Boolean = true,
    val fragelisteAnzeigen: Boolean = true,
    val bestaetigtesWort: BestaetigungsEreignis? = null,
    val aktiverCode: Int? = null,
) {
    enum class Screen { HOME, GAME, SETTINGS }
}

/** Ein gerade als richtig bestätigtes Wort für Animation und Herauszoomen. */
data class BestaetigungsEreignis(
    val id: Long,
    val zellen: Set<Pair<Int, Int>>,
)

/** Ein vollständig ausgefülltes, aber falsches Wort für die kurze Fehler-Animation. */
data class FalschesWortEreignis(
    val id: Long,
    val number: Int,
    val direction: Direction,
    val zellen: Set<Pair<Int, Int>>,
)

class CrosswordViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PuzzleRepository(application)
    private val updateRepository = UpdateRepository(application)
    private val generator = CrosswordGenerator()
    private val codewortGenerator = CodewortGenerator()
    private val salatGenerator = BuchstabensalatGenerator()
    private val poolJson = Json { ignoreUnknownKeys = true }
    private val wordPool: List<WordEntry> by lazy { loadWordPool() }

    private val einstellungen = application.getSharedPreferences("einstellungen", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        CrosswordUiState(
            systemTastatur = einstellungen.getBoolean(TASTATUR_SCHLUESSEL, true),
            punkte = einstellungen.getInt(PUNKTE_SCHLUESSEL, 0),
            freigeschalteteErfolge = einstellungen
                .getStringSet(ERFOLGE_SCHLUESSEL, emptySet())
                ?.toSet() ?: emptySet(),
            erfolgStatistik = ErfolgStatistik(
                geloesteRaetsel = einstellungen.getInt(GELOESTE_SCHLUESSEL, 0),
                bestaetigteWoerter = einstellungen.getInt(WOERTER_SCHLUESSEL, 0),
                groesstesRaster = einstellungen.getInt(GROESSTES_RASTER_SCHLUESSEL, 0),
                raetselOhneHinweise = einstellungen.getInt(OHNE_HILFE_SCHLUESSEL, 0),
                geloesteZahlenraetsel = einstellungen.getInt(ZAHLEN_GELOEST_SCHLUESSEL, 0),
                gefundeneSalatwoerter = einstellungen.getInt(SALAT_WOERTER_SCHLUESSEL, 0),
            ),
            automatischeUpdatePruefung = einstellungen.getBoolean(AUTO_UPDATE_SCHLUESSEL, true),
            falscheWoerterMarkieren = einstellungen.getBoolean(FALSCHE_WOERTER_SCHLUESSEL, true),
            bestaetigteAusblenden = einstellungen.getBoolean(AUSBLENDEN_SCHLUESSEL, true),
            fragelisteAnzeigen = einstellungen.getBoolean(FRAGELISTE_SCHLUESSEL, true),
            dunkelModus = einstellungen.getInt(DUNKEL_SCHLUESSEL, 0),
        ),
    )
    val state: StateFlow<CrosswordUiState> = _state.asStateFlow()

    /** Serieller Speicherauftrag: verhindert, dass sich Schreibvorgänge überholen. */
    private val saveChannel = Channel<CrosswordPuzzle>(Channel.UNLIMITED)
    private var falschZaehler = 0L
    private var bestaetigungsZaehler = 0L

    init {
        refreshSavedPuzzles()
        if (_state.value.automatischeUpdatePruefung) checkForUpdates(still = true)
        viewModelScope.launch(Dispatchers.IO) {
            for (puzzle in saveChannel) {
                _state.update { it.copy(isSaving = true) }
                runCatching { repository.savePuzzle(puzzle) }
                    .onFailure { _state.update { it.copy(errorMessage = "Rätsel konnte nicht gespeichert werden.") } }
                _state.update {
                    it.copy(isSaving = false, savedPuzzles = repository.listPuzzles())
                }
            }
        }
    }

    private fun loadWordPool(): List<WordEntry> = runCatching {
        val text = getApplication<Application>().assets.open(WORDS_FILE).bufferedReader().use { it.readText() }
        poolJson.decodeFromString<List<WordEntry>>(text)
    }.getOrDefault(emptyList())

    fun refreshSavedPuzzles() {
        viewModelScope.launch {
            runCatching { repository.listPuzzles() }
                .onSuccess { list -> _state.update { it.copy(savedPuzzles = list) } }
                .onFailure { _state.update { it.copy(errorMessage = "Gespeicherte Rätsel konnten nicht geladen werden.") } }
        }
    }

    fun generateNewPuzzle(groessenWunsch: Int? = null, modus: Spielmodus = Spielmodus.KLASSISCH) {
        if (_state.value.isGenerating) return
        viewModelScope.launch {
            _state.update { it.copy(isGenerating = true, errorMessage = null) }
            val result = runCatching {
                val pool = withContext(Dispatchers.IO) { wordPool }
                val groesse = if (groessenWunsch != null && groessenWunsch in RASTER_GROESSEN) {
                    groessenWunsch
                } else {
                    ZUFAELLIGE_GROESSEN.random()
                }
                when (modus) {
                    Spielmodus.KLASSISCH -> generator.generate(pool, size = groesse)
                    // Große Zahlenraster wären auf dem Handy unlesbar.
                    Spielmodus.ZAHLENRAETSEL -> codewortGenerator.generate(pool, size = groesse.coerceAtMost(16))
                    Spielmodus.BUCHSTABENSALAT -> withContext(Dispatchers.Default) {
                        salatGenerator.generate(
                            pool,
                            size = if (groessenWunsch != null && groessenWunsch in SALAT_GROESSEN) {
                                groessenWunsch
                            } else {
                                SALAT_STANDARD_GROESSE
                            },
                        )
                    }
                }
            }
            result.fold(
                onSuccess = { puzzle ->
                    repository.savePuzzle(puzzle)
                    enterPuzzle(puzzle)
                    _state.update { it.copy(isGenerating = false, savedPuzzles = repository.listPuzzles()) }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            isGenerating = false,
                            errorMessage = "Rätsel konnte nicht erzeugt werden: ${error.message ?: "Unbekannter Fehler"}",
                        )
                    }
                },
            )
        }
    }

    fun openPuzzle(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            val puzzle = runCatching { repository.loadPuzzle(id) }.getOrNull()
            if (puzzle == null) {
                _state.update { it.copy(isLoading = false, errorMessage = "Rätsel konnte nicht geladen werden.") }
            } else {
                enterPuzzle(puzzle)
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun deletePuzzle(id: String) {
        viewModelScope.launch {
            repository.deletePuzzle(id)
            _state.update { it.copy(savedPuzzles = repository.listPuzzles()) }
        }
    }

    fun goHome() {
        refreshSavedPuzzles()
        _state.update { it.copy(screen = CrosswordUiState.Screen.HOME, showCompletionDialog = false) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun dismissCompletionDialog() {
        _state.update { it.copy(showCompletionDialog = false) }
    }

    /** Automatische Prüfung beim Start (`still`) oder manuelle Prüfung über das Menü. */
    fun checkForUpdates(still: Boolean = false) {
        if (_state.value.isCheckingUpdate || _state.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _state.update { it.copy(isCheckingUpdate = true, updateMessage = null) }
            val ergebnis = runCatching { updateRepository.checkForUpdate() }
            _state.update {
                val neu = ergebnis.getOrNull()
                it.copy(
                    isCheckingUpdate = false,
                    updateInfo = neu ?: it.updateInfo,
                    updateMessage = when {
                        ergebnis.isFailure && !still -> "Updateprüfung fehlgeschlagen. Prüfe deine Internetverbindung."
                        neu == null && !still -> "Du nutzt bereits die aktuelle Version."
                        neu != null -> "Update ${neu.versionName} ist verfügbar."
                        else -> null
                    },
                )
            }
        }
    }

    fun startUpdate() {
        val info = _state.value.updateInfo ?: return
        if (_state.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateProgress = 0,
                    updateInfo = null,
                    updateMessage = null,
                )
            }
            val datei = updateRepository.downloadApk(info) { fortschritt ->
                _state.update { it.copy(updateProgress = fortschritt) }
            }
            val gestartet = datei?.let { updateRepository.installApk(it) } == true
            _state.update {
                it.copy(
                    isDownloadingUpdate = false,
                    updateInfo = if (gestartet) null else info,
                    updateMessage = when {
                        gestartet -> "Installation wird gestartet. Bitte bestätige den Dialog."
                        datei == null -> "Download fehlgeschlagen. Bitte später erneut versuchen."
                        else -> "Installation konnte nicht gestartet werden."
                    },
                )
            }
        }
    }

    fun dismissUpdate() {
        _state.update { it.copy(updateInfo = null, updateMessage = null) }
    }

    fun clearUpdateMessage() {
        _state.update { it.copy(updateMessage = null) }
    }

    fun openSettings() {
        _state.update { it.copy(screen = CrosswordUiState.Screen.SETTINGS) }
    }

    fun clearMeldung() {
        _state.update { it.copy(meldung = null) }
    }

    /** Wechselt zwischen eingebauter Tastatur und der Android-Standardtastatur. */
    fun setSystemTastatur(an: Boolean) {
        einstellungen.edit().putBoolean(TASTATUR_SCHLUESSEL, an).apply()
        _state.update { it.copy(systemTastatur = an) }
    }

    fun setAutomatischeUpdatePruefung(an: Boolean) {
        einstellungen.edit().putBoolean(AUTO_UPDATE_SCHLUESSEL, an).apply()
        _state.update { it.copy(automatischeUpdatePruefung = an) }
    }

    fun setFalscheWoerterMarkieren(an: Boolean) {
        einstellungen.edit().putBoolean(FALSCHE_WOERTER_SCHLUESSEL, an).apply()
        _state.update { it.copy(falscheWoerterMarkieren = an) }
    }

    fun setBestaetigteAusblenden(an: Boolean) {
        einstellungen.edit().putBoolean(AUSBLENDEN_SCHLUESSEL, an).apply()
        _state.update { it.copy(bestaetigteAusblenden = an) }
    }

    fun setFragelisteAnzeigen(an: Boolean) {
        einstellungen.edit().putBoolean(FRAGELISTE_SCHLUESSEL, an).apply()
        _state.update { it.copy(fragelisteAnzeigen = an) }
    }

    fun clearBestaetigung() {
        _state.update { it.copy(bestaetigtesWort = null) }
    }

    fun clearNeuerErfolg() {
        _state.update { it.copy(neuerErfolg = null) }
    }

    /** 0 = Systemeinstellung, 1 = hell, 2 = dunkel. */
    fun setDunkelModus(modus: Int) {
        val wert = modus.coerceIn(0, 2)
        einstellungen.edit().putInt(DUNKEL_SCHLUESSEL, wert).apply()
        _state.update { it.copy(dunkelModus = wert) }
    }

    /** Setzt Zoom und Verschiebung auf die Gesamtansicht zurück. */
    fun resetAnsicht() {
        _state.update { it.copy(ansichtZuruecksetzen = it.ansichtZuruecksetzen + 1) }
    }

    /** Fordert die Android-Tastatur erneut an (z. B. nach einem Tipp auf eine Zelle). */
    private fun fordereTastaturAn() {
        _state.update { it.copy(tastaturAnfrage = it.tastaturAnfrage + 1) }
    }

    /** Punkte und Statistik für ein bestätigtes Wort. */
    private fun notiereBestaetigtesWort() {
        val statistik = _state.value.erfolgStatistik
        val neu = statistik.copy(bestaetigteWoerter = statistik.bestaetigteWoerter + 1)
        einstellungen.edit()
            .putInt(WOERTER_SCHLUESSEL, neu.bestaetigteWoerter)
            .putInt(PUNKTE_SCHLUESSEL, _state.value.punkte + 10)
            .apply()
        _state.update { it.copy(punkte = it.punkte + 10, erfolgStatistik = neu) }
        pruefeErfolge()
    }

    /** Punkte und Statistik für ein im Buchstabensalat gefundenes Wort. */
    private fun notiereGefundenesSalatwort() {
        val statistik = _state.value.erfolgStatistik
        val neu = statistik.copy(gefundeneSalatwoerter = statistik.gefundeneSalatwoerter + 1)
        einstellungen.edit()
            .putInt(SALAT_WOERTER_SCHLUESSEL, neu.gefundeneSalatwoerter)
            .putInt(PUNKTE_SCHLUESSEL, _state.value.punkte + 10)
            .apply()
        _state.update { it.copy(punkte = it.punkte + 10, erfolgStatistik = neu) }
        pruefeErfolge()
    }

    /** Punkte und Statistik für ein gerade gelöstes Rätsel. */
    private fun notiereGeloestesRaetsel(puzzle: CrosswordPuzzle) {
        val statistik = _state.value.erfolgStatistik
        val ohneHilfe = puzzle.hintsUsed == 0
        val neu = statistik.copy(
            geloesteRaetsel = statistik.geloesteRaetsel + 1,
            // Nur klassische Rätsel zählen für "Großes Raster": große
            // Buchstabensalat-Raster sollen den Erfolg nicht auslösen.
            groesstesRaster = maxOf(
                statistik.groesstesRaster,
                if (puzzle.mode == Spielmodus.BUCHSTABENSALAT) 0 else puzzle.size,
            ),
            raetselOhneHinweise = statistik.raetselOhneHinweise + if (ohneHilfe) 1 else 0,
            geloesteZahlenraetsel = statistik.geloesteZahlenraetsel +
                if (puzzle.mode == Spielmodus.ZAHLENRAETSEL) 1 else 0,
        )
        val bonus = 50 + if (ohneHilfe) 25 else 0
        einstellungen.edit()
            .putInt(GELOESTE_SCHLUESSEL, neu.geloesteRaetsel)
            .putInt(GROESSTES_RASTER_SCHLUESSEL, neu.groesstesRaster)
            .putInt(OHNE_HILFE_SCHLUESSEL, neu.raetselOhneHinweise)
            .putInt(ZAHLEN_GELOEST_SCHLUESSEL, neu.geloesteZahlenraetsel)
            .putInt(PUNKTE_SCHLUESSEL, _state.value.punkte + bonus)
            .apply()
        _state.update { it.copy(punkte = it.punkte + bonus, erfolgStatistik = neu) }
        pruefeErfolge()
    }

    /** Schaltet alle neu erreichten Erfolge frei und zeigt die Belohnung. */
    private fun pruefeErfolge() {
        val naechster = ERFOLGE.firstOrNull {
            it.id !in _state.value.freigeschalteteErfolge && it.erreicht(_state.value.erfolgStatistik)
        } ?: return
        val gesamt = _state.value.freigeschalteteErfolge + naechster.id
        einstellungen.edit()
            .putStringSet(ERFOLGE_SCHLUESSEL, gesamt)
            .putInt(PUNKTE_SCHLUESSEL, _state.value.punkte + naechster.punkte)
            .apply()
        _state.update {
            it.copy(
                freigeschalteteErfolge = gesamt,
                punkte = it.punkte + naechster.punkte,
                neuerErfolg = it.neuerErfolg ?: naechster,
            )
        }
        pruefeErfolge()
    }

    /** Bestätigt das aktive Wort (Enter-Taste) und blendet es aus der Übersicht aus. */
    fun confirmWord() {
        val current = _state.value
        val puzzle = current.puzzle ?: return
        if (current.falschesWort != null) return
        val clue = activeClue(puzzle, current) ?: return
        val zellen = clue.cells()
        val belegt = zellen.map { puzzle.cell(it.first, it.second) ?: return }
        if (belegt.any { it.userChar == null }) {
            _state.update { it.copy(meldung = "Bitte zuerst alle Buchstaben eingeben.") }
            return
        }
        if (!belegt.all { it.userChar == it.solutionChar }) {
            _state.update {
                it.copy(
                    falschesWort = FalschesWortEreignis(
                        id = ++falschZaehler,
                        number = clue.number,
                        direction = clue.direction,
                        zellen = zellen.toSet(),
                    ),
                    meldung = "Das Wort ist noch nicht richtig.",
                )
            }
            return
        }
        val bestaetigt = puzzle.confirmedClues + clue.key
        val aktualisiert = puzzle.copy(confirmedClues = bestaetigt)
        val offen = puzzle.clues.filter { it.key !in bestaetigt }
        val naechste = offen.firstOrNull { it.number > clue.number }
            ?: offen.firstOrNull()
        _state.update {
            it.copy(
                puzzle = aktualisiert,
                meldung = "Wort bestätigt.",
                bestaetigtesWort = BestaetigungsEreignis(
                    id = ++bestaetigungsZaehler,
                    zellen = zellen.toSet(),
                ),
                direction = naechste?.direction ?: it.direction,
                clueTab = naechste?.direction ?: it.clueTab,
                activeNumber = naechste?.number ?: it.activeNumber,
                selectedRow = naechste?.startRow ?: it.selectedRow,
                selectedCol = naechste?.startCol ?: it.selectedCol,
            )
        }
        saveChannel.trySend(aktualisiert)
        notiereBestaetigtesWort()
    }

    private fun enterPuzzle(puzzle: CrosswordPuzzle) {
        when (puzzle.mode) {
            Spielmodus.KLASSISCH -> {
                val first = puzzle.cluesFor(Direction.ACROSS).firstOrNull() ?: puzzle.clues.firstOrNull()
                _state.update {
                    it.copy(
                        screen = CrosswordUiState.Screen.GAME,
                        puzzle = puzzle,
                        direction = first?.direction ?: Direction.ACROSS,
                        clueTab = first?.direction ?: Direction.ACROSS,
                        activeNumber = first?.number,
                        selectedRow = first?.startRow ?: 0,
                        selectedCol = first?.startCol ?: 0,
                        showCompletionDialog = false,
                        errorMessage = null,
                    )
                }
            }
            Spielmodus.ZAHLENRAETSEL -> {
                val erste = puzzle.cells.firstOrNull { !it.isBlocked && it.userChar == null }
                    ?: puzzle.cells.firstOrNull { !it.isBlocked }
                _state.update {
                    it.copy(
                        screen = CrosswordUiState.Screen.GAME,
                        puzzle = puzzle,
                        selectedRow = erste?.row ?: 0,
                        selectedCol = erste?.col ?: 0,
                        aktiverCode = erste?.number,
                        showCompletionDialog = false,
                        errorMessage = null,
                    )
                }
            }
            Spielmodus.BUCHSTABENSALAT -> {
                _state.update {
                    it.copy(
                        screen = CrosswordUiState.Screen.GAME,
                        puzzle = puzzle,
                        aktiverCode = null,
                        showCompletionDialog = false,
                        errorMessage = null,
                    )
                }
            }
        }
    }

    fun setClueTab(direction: Direction) {
        _state.update { it.copy(clueTab = direction) }
    }

    /** Auswahl einer Zelle; ein erneuter Tipps auf dieselbe Zelle wechselt die Richtung. */
    fun selectCell(row: Int, col: Int) {
        val puzzle = _state.value.puzzle ?: return
        val cell = puzzle.cell(row, col) ?: return
        if (cell.isBlocked) return
        val current = _state.value
        val across = clueContaining(puzzle, row, col, Direction.ACROSS)
        val down = clueContaining(puzzle, row, col, Direction.DOWN)
        val sameCell = current.selectedRow == row && current.selectedCol == col
        val direction = when {
            sameCell && across != null && down != null ->
                if (current.direction == Direction.ACROSS) Direction.DOWN else Direction.ACROSS
            current.direction == Direction.ACROSS && across != null -> Direction.ACROSS
            current.direction == Direction.DOWN && down != null -> Direction.DOWN
            across != null -> Direction.ACROSS
            down != null -> Direction.DOWN
            else -> current.direction
        }
        val clue = if (direction == Direction.ACROSS) across else down
        _state.update {
            it.copy(
                selectedRow = row,
                selectedCol = col,
                direction = direction,
                clueTab = direction,
                activeNumber = clue?.number ?: it.activeNumber,
            )
        }
        fordereTastaturAn()
    }

    fun toggleDirection() {
        val current = _state.value
        val puzzle = current.puzzle ?: return
        val other = if (current.direction == Direction.ACROSS) Direction.DOWN else Direction.ACROSS
        val clue = clueContaining(puzzle, current.selectedRow, current.selectedCol, other) ?: return
        _state.update {
            it.copy(direction = other, clueTab = other, activeNumber = clue.number)
        }
        fordereTastaturAn()
    }

    fun selectClue(clue: ClueItem) {
        _state.update {
            it.copy(
                selectedRow = clue.startRow,
                selectedCol = clue.startCol,
                direction = clue.direction,
                clueTab = clue.direction,
                activeNumber = clue.number,
            )
        }
        fordereTastaturAn()
    }

    fun nextClue() = stepClue(1)

    fun previousClue() = stepClue(-1)

    private fun stepClue(step: Int) {
        val current = _state.value
        val puzzle = current.puzzle ?: return
        val clues = puzzle.cluesFor(current.direction).filter { it.key !in puzzle.confirmedClues }
        if (clues.isEmpty()) return
        val index = clues.indexOfFirst { it.number == current.activeNumber }
        val target = clues[(index + step + clues.size) % clues.size]
        selectClue(target)
    }

    fun onLetter(letter: Char) {
        val ch = letter.uppercaseChar()
        if (ch !in 'A'..'Z' || _state.value.falschesWort != null) return
        if (_state.value.puzzle?.mode == Spielmodus.ZAHLENRAETSEL) {
            weiseCodeZu(ch)
            return
        }
        if (_state.value.puzzle?.mode == Spielmodus.BUCHSTABENSALAT) return
        val current = _state.value
        val puzzle = current.puzzle ?: return
        val clue = activeClue(puzzle, current) ?: return
        val positions = clue.cells()
        val index = positions.indexOf(current.selectedRow to current.selectedCol)
        if (index < 0) return
        val cell = puzzle.cell(current.selectedRow, current.selectedCol) ?: return
        if (cell.isHintRevealed) {
            // Aufgedeckte Buchstaben bleiben gesperrt: die Eingabe wandert in die
            // nächste freie Zelle des aktiven Wortes, statt verloren zu gehen.
            val naechste = ((index + 1)..positions.lastIndex).firstOrNull { i ->
                val zelle = puzzle.cell(positions[i].first, positions[i].second)
                zelle != null && !zelle.isHintRevealed
            } ?: positions.indices.firstOrNull { i ->
                val zelle = puzzle.cell(positions[i].first, positions[i].second)
                zelle != null && !zelle.isHintRevealed
            }
            if (naechste != null) {
                val (row, col) = positions[naechste]
                commit(puzzle.withCell(row, col) { it.copy(userChar = ch) }, positions, naechste + 1)
            } else {
                advanceInWord(positions, index)
            }
            return
        }
        val updated = puzzle.withCell(current.selectedRow, current.selectedCol) {
            it.copy(userChar = ch)
        }
        commit(updated, positions, index + 1)
    }

    fun onBackspace() {
        if (_state.value.falschesWort != null) return
        if (_state.value.puzzle?.mode == Spielmodus.ZAHLENRAETSEL) {
            entferneCodeZuordnung()
            return
        }
        if (_state.value.puzzle?.mode == Spielmodus.BUCHSTABENSALAT) return
        val current = _state.value
        val puzzle = current.puzzle ?: return
        val clue = activeClue(puzzle, current) ?: return
        val positions = clue.cells()
        val index = positions.indexOf(current.selectedRow to current.selectedCol)
        if (index < 0) return
        val cell = puzzle.cell(current.selectedRow, current.selectedCol)
        if (cell != null && !cell.isHintRevealed && cell.userChar != null) {
            commit(puzzle.withCell(current.selectedRow, current.selectedCol) {
                it.copy(userChar = null)
            }, positions, null)
            return
        }
        for (i in index - 1 downTo 0) {
            val (r, c) = positions[i]
            val previous = puzzle.cell(r, c)
            if (previous != null && !previous.isHintRevealed && previous.userChar != null) {
                commit(puzzle.withCell(r, c) { it.copy(userChar = null) }, positions, i)
                return
            }
        }
        // Leeres Wort: Auswahl eine Zelle zurückbewegen.
        if (index > 0) {
            val (r, c) = positions[index - 1]
            _state.update { it.copy(selectedRow = r, selectedCol = c) }
        }
    }

    /**
     * Deckt den Lösungsbuchstaben der ausgewählten Zelle auf. Ist diese bereits gelöst,
     * wird der nächste ungelöste Buchstabe des aktiven Wortes gewählt.
     */
    fun revealLetterHint() {
        if (_state.value.falschesWort != null) return
        when (_state.value.puzzle?.mode) {
            Spielmodus.ZAHLENRAETSEL -> {
                codeHinweis()
                return
            }
            Spielmodus.BUCHSTABENSALAT -> {
                salatHinweis()
                return
            }
            else -> Unit
        }
        val current = _state.value
        val puzzle = current.puzzle ?: return
        val clue = activeClue(puzzle, current)
        val positions = clue?.cells() ?: emptyList()
        val index = positions.indexOf(current.selectedRow to current.selectedCol)
        var target: Pair<Int, Int>? = null
        var targetClue = clue
        var targetIndex = index

        val selectedCell = puzzle.cell(current.selectedRow, current.selectedCol)
        if (selectedCell != null && !selectedCell.isBlocked && !isSolvedCell(selectedCell)) {
            target = current.selectedRow to current.selectedCol
        } else {
            for (offset in 1..positions.size) {
                val i = ((index.coerceAtLeast(0)) + offset) % positions.size
                val (r, c) = positions[i]
                val cell = puzzle.cell(r, c)
                if (cell != null && !cell.isBlocked && !isSolvedCell(cell)) {
                    target = r to c
                    targetIndex = i
                    break
                }
            }
        }
        if (target == null) {
            // Aktives Wort ist fertig: nächsten ungelösten Buchstaben im ganzen Raster finden.
            val next = puzzle.cells.firstOrNull { !it.isBlocked && !isSolvedCell(it) }
            if (next != null) {
                target = next.row to next.col
                targetClue = clueContaining(puzzle, next.row, next.col, current.direction)
                    ?: clueContaining(puzzle, next.row, next.col, opposite(current.direction))
                targetIndex = targetClue?.cells()?.indexOf(target) ?: -1
            }
        }
        val (row, col) = target ?: return
        val cell = puzzle.cell(row, col) ?: return
        if (cell.isBlocked || isSolvedCell(cell)) return
        val revealed = puzzle.withCell(row, col) {
            it.copy(userChar = it.solutionChar, isHintRevealed = true)
        }.copy(hintsUsed = puzzle.hintsUsed + 1)
        val positionsForAdvance = targetClue?.cells() ?: emptyList()
        commit(
            updated = revealed,
            positions = positionsForAdvance,
            advanceTo = targetIndex + 1,
            activeClue = targetClue,
        )
    }

    // ---------- Zahlenkreuzworträtsel (Codeword) ----------

    /** Wählt eine Buchstabenzelle und damit ihre Codezahl aus. */
    fun selectCodeCell(row: Int, col: Int) {
        val puzzle = _state.value.puzzle ?: return
        if (puzzle.mode != Spielmodus.ZAHLENRAETSEL) return
        val zelle = puzzle.cell(row, col) ?: return
        if (zelle.isBlocked) return
        _state.update { it.copy(selectedRow = row, selectedCol = col, aktiverCode = zelle.number) }
        fordereTastaturAn()
    }

    fun selectCode(code: Int) {
        val puzzle = _state.value.puzzle ?: return
        if (puzzle.mode != Spielmodus.ZAHLENRAETSEL) return
        val zelle = puzzle.cells.firstOrNull { !it.isBlocked && it.number == code } ?: return
        selectCodeCell(zelle.row, zelle.col)
    }

    /** Ordnet der aktiven Zahl einen Buchstaben zu; alle ihre Zellen füllen sich mit. */
    fun weiseCodeZu(buchstabe: Char) {
        val ch = buchstabe.uppercaseChar()
        if (ch !in 'A'..'Z') return
        val current = _state.value
        val puzzle = current.puzzle ?: return
        if (puzzle.mode != Spielmodus.ZAHLENRAETSEL) return
        val code = current.aktiverCode ?: return
        if (code in puzzle.gegebeneCodes()) {
            _state.update { it.copy(meldung = "Zahl $code ist vorgegeben.") }
            return
        }
        if (puzzle.codeBelegung().any { (andere, letter) -> andere != code && letter == ch }) {
            _state.update { it.copy(meldung = "$ch ist schon einer anderen Zahl zugeordnet.") }
            return
        }
        val index = current.selectedRow * puzzle.size + current.selectedCol
        val aktualisiert = setzeCodeBuchstabe(puzzle, code, ch)
        uebernehmeRaetsel(aktualisiert, "Zahl $code = $ch")
        springeZurNaechstenFreienZelle(aktualisiert, index)
    }

    /** Löscht die Zuordnung der aktiven Zahl (Rücktaste oder Schaltfläche). */
    fun entferneCodeZuordnung() {
        val current = _state.value
        val puzzle = current.puzzle ?: return
        if (puzzle.mode != Spielmodus.ZAHLENRAETSEL) return
        val code = current.aktiverCode ?: return
        if (code in puzzle.gegebeneCodes()) {
            _state.update { it.copy(meldung = "Zahl $code ist vorgegeben.") }
            return
        }
        if (code !in puzzle.codeBelegung()) {
            _state.update { it.copy(meldung = "Für Zahl $code ist nichts eingetragen.") }
            return
        }
        uebernehmeRaetsel(setzeCodeBuchstabe(puzzle, code, null), "Zuordnung von Zahl $code gelöscht.")
    }

    /** Deckt die Zuordnung einer noch nicht richtig gelösten Zahl auf. */
    fun codeHinweis() {
        val current = _state.value
        val puzzle = current.puzzle ?: return
        if (puzzle.mode != Spielmodus.ZAHLENRAETSEL) return
        val gegeben = puzzle.gegebeneCodes()
        val belegung = puzzle.codeBelegung()
        val richtigerBuchstabe = { code: Int ->
            puzzle.cells.firstOrNull { !it.isBlocked && it.number == code }?.solutionChar
        }
        val kandidat = listOfNotNull(current.aktiverCode).plus(puzzle.codeZahlen())
            .firstOrNull { code ->
                code !in gegeben && belegung[code] != richtigerBuchstabe(code)
            } ?: return
        val buchstabe = richtigerBuchstabe(kandidat) ?: return
        var aktualisiert = puzzle
        // Falsche Zuordnungen mit demselben Buchstaben werden entfernt.
        for ((andere, letter) in belegung) {
            if (andere != kandidat && andere !in gegeben && letter == buchstabe) {
                aktualisiert = setzeCodeBuchstabe(aktualisiert, andere, null)
            }
        }
        aktualisiert = setzeCodeBuchstabe(aktualisiert, kandidat, buchstabe)
        aktualisiert = aktualisiert.copy(
            cells = aktualisiert.cells.map { zelle ->
                if (!zelle.isBlocked && zelle.number == kandidat) zelle.copy(isHintRevealed = true) else zelle
            },
            hintsUsed = puzzle.hintsUsed + 1,
        )
        uebernehmeRaetsel(aktualisiert, "Zahl $kandidat steht für $buchstabe.")
        springeZurNaechstenFreienZelle(
            aktualisiert,
            current.selectedRow * puzzle.size + current.selectedCol,
        )
    }

    private fun setzeCodeBuchstabe(
        puzzle: CrosswordPuzzle,
        code: Int,
        buchstabe: Char?,
    ): CrosswordPuzzle {
        var aktuell = puzzle
        for (zelle in puzzle.cells) {
            if (!zelle.isBlocked && zelle.number == code) {
                aktuell = aktuell.withCell(zelle.row, zelle.col) { it.copy(userChar = buchstabe) }
            }
        }
        return aktuell
    }

    private fun springeZurNaechstenFreienZelle(puzzle: CrosswordPuzzle, vonIndex: Int) {
        val zellen = puzzle.cells
        if (zellen.isEmpty()) return
        for (offset in 1..zellen.size) {
            val zelle = zellen[(vonIndex + offset) % zellen.size]
            if (!zelle.isBlocked && zelle.userChar == null) {
                _state.update {
                    it.copy(selectedRow = zelle.row, selectedCol = zelle.col, aktiverCode = zelle.number)
                }
                return
            }
        }
    }

    // ---------- Buchstabensalat ----------

    /** Prüft die mit dem Finger verbundene Buchstabenfolge gegen die gesuchten Wörter. */
    fun pruefeWortverbindung(buchstaben: String) {
        val current = _state.value
        val puzzle = current.puzzle ?: return
        if (puzzle.mode != Spielmodus.BUCHSTABENSALAT || buchstaben.length < 3) return
        val text = buchstaben.uppercase()
        val treffer = puzzle.suchwoerter.firstOrNull {
            it.wort == text || it.wort == text.reversed()
        }
        if (treffer == null) {
            _state.update { it.copy(meldung = "$text ist nicht gesucht.") }
            return
        }
        if (treffer.wort in puzzle.gefundeneWoerter) {
            _state.update { it.copy(meldung = "${treffer.wort} ist schon gefunden.") }
            return
        }
        val aktualisiert = puzzle.copy(gefundeneWoerter = puzzle.gefundeneWoerter + treffer.wort)
        uebernehmeRaetsel(aktualisiert, "${treffer.wort} gefunden!")
        notiereGefundenesSalatwort()
    }

    /** Verrät ein noch nicht gefundenes Wort dauerhaft in der Wortliste. */
    fun salatHinweis() {
        val puzzle = _state.value.puzzle ?: return
        if (puzzle.mode != Spielmodus.BUCHSTABENSALAT) return
        val naechstes = puzzle.suchwoerter.firstOrNull {
            it.wort !in puzzle.gefundeneWoerter && it.wort !in puzzle.enthuellteWoerter
        } ?: return
        val aktualisiert = puzzle.copy(
            hintsUsed = puzzle.hintsUsed + 1,
            enthuellteWoerter = puzzle.enthuellteWoerter + naechstes.wort,
        )
        uebernehmeRaetsel(aktualisiert, "Gesucht wird: ${naechstes.wort}")
    }

    /** Gemeinsames Speichern, Fortschritt und Lösen für die neuen Spielmodi. */
    private fun uebernehmeRaetsel(aktualisiert: CrosswordPuzzle, meldung: String? = null) {
        val warGeloest = _state.value.puzzle?.isCompleted == true
        val geloest = aktualisiert.isSolved()
        val ergebnis = aktualisiert.copy(isCompleted = geloest)
        _state.update {
            it.copy(
                puzzle = ergebnis,
                showCompletionDialog = geloest && !warGeloest,
                meldung = meldung,
            )
        }
        saveChannel.trySend(ergebnis)
        if (geloest && !warGeloest) notiereGeloestesRaetsel(ergebnis)
    }

    private fun commit(
        updated: CrosswordPuzzle,
        positions: List<Pair<Int, Int>>,
        advanceTo: Int?,
        forceSelection: Pair<Int, Int>? = null,
        activeClue: ClueItem? = null,
    ) {
        val current = _state.value
        val wasCompleted = current.puzzle?.isCompleted == true
        val solved = updated.isSolved()
        val result = updated.copy(isCompleted = solved)
        val falsch = if (solved || !current.falscheWoerterMarkieren) {
            null
        } else {
            pruefeFalschesWort(updated, activeClue(updated, current))
        }
        val selection = if (forceSelection != null) {
            forceSelection
        } else if (advanceTo != null && advanceTo in positions.indices) {
            positions[advanceTo]
        } else if (advanceTo != null && advanceTo >= positions.size) {
            positions.withIndex().firstOrNull { (i, p) ->
                val cell = result.cell(p.first, p.second)
                cell != null && !isSolvedCell(cell) && i >= 0
            }?.value ?: positions.lastOrNull()
        } else {
            current.selectedRow to current.selectedCol
        }
        _state.update {
            it.copy(
                puzzle = result,
                selectedRow = selection?.first ?: it.selectedRow,
                selectedCol = selection?.second ?: it.selectedCol,
                showCompletionDialog = solved && !wasCompleted,
                direction = activeClue?.direction ?: it.direction,
                clueTab = activeClue?.direction ?: it.clueTab,
                activeNumber = activeClue?.number ?: it.activeNumber,
                falschesWort = falsch,
            )
        }
        saveChannel.trySend(result)
        if (solved && !wasCompleted) notiereGeloestesRaetsel(result)
        // Der letzte richtige Buchstabe bestätigt das Wort automatisch.
        val geradeAktiv = activeClue(result, current)
        if (geradeAktiv != null &&
            geradeAktiv.key !in result.confirmedClues &&
            istWortRichtig(result, geradeAktiv)
        ) {
            confirmWord()
        }
    }

    private fun istWortRichtig(puzzle: CrosswordPuzzle, clue: ClueItem): Boolean =
        clue.cells().all { (row, col) -> isSolvedCell(puzzle.cell(row, col) ?: return false) }

    /** Erkennt ein komplett ausgefülltes Wort, das nicht der Lösung entspricht. */
    private fun pruefeFalschesWort(
        puzzle: CrosswordPuzzle,
        clue: ClueItem?,
    ): FalschesWortEreignis? {
        val clueItem = clue ?: return null
        val zellen = clueItem.cells()
        val belegt = zellen.map { zelle ->
            puzzle.cell(zelle.first, zelle.second) ?: return null
        }
        if (belegt.any { it.userChar == null }) return null
        if (belegt.all { it.userChar == it.solutionChar }) return null
        return FalschesWortEreignis(
            id = ++falschZaehler,
            number = clueItem.number,
            direction = clueItem.direction,
            zellen = zellen.toSet(),
        )
    }

    /** Entfernt nach der Animation nur die falschen Buchstaben des Wortes. */
    fun clearFalschesWort() {
        val ereignis = _state.value.falschesWort ?: return
        val puzzle = _state.value.puzzle ?: return
        var aktuell = puzzle
        var ersteFreieZelle: Pair<Int, Int>? = null
        for ((row, col) in ereignis.zellen) {
            val zelle = aktuell.cell(row, col) ?: continue
            if (!zelle.isHintRevealed && zelle.userChar != zelle.solutionChar) {
                aktuell = aktuell.withCell(row, col) { it.copy(userChar = null) }
                if (ersteFreieZelle == null) ersteFreieZelle = row to col
            }
        }
        _state.update {
            it.copy(
                puzzle = aktuell,
                falschesWort = null,
                selectedRow = ersteFreieZelle?.first ?: it.selectedRow,
                selectedCol = ersteFreieZelle?.second ?: it.selectedCol,
            )
        }
        saveChannel.trySend(aktuell)
    }

    private fun advanceInWord(positions: List<Pair<Int, Int>>, index: Int) {
        val next = positions.getOrNull(index + 1) ?: positions.firstOrNull() ?: return
        _state.update { it.copy(selectedRow = next.first, selectedCol = next.second) }
    }

    private fun isSolvedCell(cell: CrosswordCell): Boolean =
        !cell.isBlocked && cell.userChar == cell.solutionChar

    private fun activeClue(puzzle: CrosswordPuzzle, state: CrosswordUiState): ClueItem? =
        state.activeNumber?.let { puzzle.clue(it, state.direction) }
            ?: clueContaining(puzzle, state.selectedRow, state.selectedCol, state.direction)

    private fun clueContaining(
        puzzle: CrosswordPuzzle,
        row: Int,
        col: Int,
        direction: Direction,
    ): ClueItem? = puzzle.clues.firstOrNull { clue ->
        clue.direction == direction && when (direction) {
            Direction.ACROSS -> clue.startRow == row && col in clue.startCol until (clue.startCol + clue.length)
            Direction.DOWN -> clue.startCol == col && row in clue.startRow until (clue.startRow + clue.length)
        }
    }

    private fun opposite(direction: Direction): Direction = when (direction) {
        Direction.ACROSS -> Direction.DOWN
        Direction.DOWN -> Direction.ACROSS
    }

    private companion object {
        const val WORDS_FILE = "words.json"
        const val TASTATUR_SCHLUESSEL = "system_tastatur"
        const val AUTO_UPDATE_SCHLUESSEL = "auto_update"
        const val FALSCHE_WOERTER_SCHLUESSEL = "falsche_woerter_markieren"
        const val AUSBLENDEN_SCHLUESSEL = "bestaetigte_ausblenden"
        const val FRAGELISTE_SCHLUESSEL = "frageliste_anzeigen"
        val RASTER_GROESSEN = listOf(10, 12, 14, 16, 20, 24, 28, 32)
        // Zufällig meist handliche Raster; sehr große nur auf ausdrücklichen Wunsch.
        val ZUFAELLIGE_GROESSEN =
            listOf(10, 10, 10, 12, 12, 12, 14, 14, 16, 16, 20, 24, 28, 32)
        const val PUNKTE_SCHLUESSEL = "punkte"
        const val ERFOLGE_SCHLUESSEL = "erfolge"
        const val GELOESTE_SCHLUESSEL = "geloeste_raetsel"
        const val WOERTER_SCHLUESSEL = "bestaetigte_woerter"
        const val GROESSTES_RASTER_SCHLUESSEL = "groesstes_raster"
        const val OHNE_HILFE_SCHLUESSEL = "ohne_hilfe"
        const val DUNKEL_SCHLUESSEL = "dunkel_modus"
        const val ZAHLEN_GELOEST_SCHLUESSEL = "zahlen_raetsel_geloest"
        const val SALAT_WOERTER_SCHLUESSEL = "salat_woerter_gefunden"
    }
}
