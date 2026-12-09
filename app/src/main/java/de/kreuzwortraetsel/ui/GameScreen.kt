package de.kreuzwortraetsel.ui

import android.view.KeyEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import de.kreuzwortraetsel.domain.model.ClueItem
import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.Direction

// Klare Farbcodierung: helle Zellen = beschreibbar, blaugrau = Hinweistext,
// dunkles Schieferblau = nicht beschreibbare Zellen, Grün = aktives Wort,
// Blau = ausgewählte Zelle, Rot = falsches Wort, Orange = aufgedeckter Hinweis.
private val Tastaturzeilen = listOf("QWERTZUIOP", "ASDFGHJKL", "YXCVBNM")
// Ab dieser Kachelgröße bleiben Buchstaben auf dem Handy gut lesbar.
private const val MIN_ZELLEN_DP = 22f

@Composable
fun GameScreen(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    val puzzle = state.puzzle
    val tastaturSteuerung = LocalSoftwareKeyboardController.current
    LaunchedEffect(state.systemTastatur) {
        if (!state.systemTastatur) tastaturSteuerung?.hide()
    }
    LaunchedEffect(state.meldung) {
        if (state.meldung != null) {
            delay(2500)
            viewModel.clearMeldung()
        }
    }
    Scaffold(
        bottomBar = {
            if (!state.systemTastatur) Tastatur(viewModel = viewModel)
        },
    ) { innereAbstaende ->
        Box(
            modifier = Modifier
                .padding(innereAbstaende)
                .fillMaxSize()
                .imePadding()
                .onPreviewKeyEvent { ereignis ->
                    if (ereignis.type != KeyEventType.KeyUp) return@onPreviewKeyEvent false
                    val code = ereignis.key.keyCode.toInt()
                    when {
                        code in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z -> {
                            viewModel.onLetter(('A'.code + code - KeyEvent.KEYCODE_A).toChar())
                            true
                        }
                        code == KeyEvent.KEYCODE_DEL -> {
                            viewModel.onBackspace()
                            true
                        }
                        code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            viewModel.confirmWord()
                            true
                        }
                        else -> false
                    }
                },
        ) {
            if (state.systemTastatur) {
                SystemtastaturEingabe(viewModel = viewModel, anfrage = state.tastaturAnfrage)
            }
            if (puzzle == null) {
                Text("Rätsel wird geladen …", modifier = Modifier.align(Alignment.Center))
            } else {
                // Der obere Bereich bleibt stehen und verhält sich wie ein Header:
                // Status und aktiver Hinweis verschwinden beim Scrollen nicht.
                Column(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Statuszeile(state = state, viewModel = viewModel)
                        state.meldung?.let { text ->
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        AktiveFrage(state = state, puzzle = puzzle, viewModel = viewModel)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Raster(state = state, puzzle = puzzle, viewModel = viewModel)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Button(
                                onClick = { viewModel.revealLetterHint() },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.Lightbulb, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Hinweis: Buchstabe aufdecken")
                            }
                            TextButton(onClick = { viewModel.resetAnsicht() }) {
                                Text("Ganzes Raster", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        if (state.fragelisteAnzeigen) {
                            Fragenlisten(state = state, puzzle = puzzle, viewModel = viewModel)
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
        }
    }

    if (state.showCompletionDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissCompletionDialog() },
            title = { Text("Glückwunsch! Rätsel gelöst!", fontWeight = FontWeight.Bold) },
            text = {
                Text("Du hast alle Wörter gefunden. Hinweise verwendet: ${puzzle?.hintsUsed ?: 0}")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissCompletionDialog()
                    viewModel.goHome()
                }) { Text("Zur Übersicht") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissCompletionDialog() }) { Text("Weiterspielen") }
            },
        )
    }
}

/** Schlanke Statuszeile ohne Kopfzeile: Hinweise, Speicherstatus und Einstellungen. */
@Composable
private fun Statuszeile(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Hinweise: ${state.puzzle?.hintsUsed ?: 0}",
            style = MaterialTheme.typography.labelMedium,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (state.isSaving) "Speichert …" else "Gespeichert",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        TextButton(onClick = { viewModel.resetAnsicht() }) {
            Text("Übersicht", style = MaterialTheme.typography.labelSmall)
        }
        IconButton(onClick = { viewModel.openSettings() }, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Filled.Settings,
                contentDescription = "Einstellungen",
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AktiveFrage(
    state: CrosswordUiState,
    puzzle: CrosswordPuzzle,
    viewModel: CrosswordViewModel,
) {
    val frage = state.activeNumber?.let { puzzle.clue(it, state.direction) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { viewModel.previousClue() }, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.ChevronLeft,
                    contentDescription = "Vorheriger Hinweis",
                    modifier = Modifier.size(22.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${frage?.number ?: "–"} ${state.direction.label} (${frage?.length ?: 0} Buchstaben)",
                    style = MaterialTheme.typography.labelSmall,
                )
                Text(
                    text = frage?.text ?: "Kein Hinweis ausgewählt",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
            IconButton(onClick = { viewModel.toggleDirection() }, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.SwapHoriz,
                    contentDescription = "Richtung wechseln",
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = { viewModel.nextClue() }, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = "Nächster Hinweis",
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Unsichtbares Textfeld, das die Android-Standardtastatur (IME) öffnet. */
@Composable
private fun SystemtastaturEingabe(viewModel: CrosswordViewModel, anfrage: Long) {
    val fokus = remember { FocusRequester() }
    val tastaturSteuerung = LocalSoftwareKeyboardController.current
    var feld by remember {
        mutableStateOf(TextFieldValue(ANKER, androidx.compose.ui.text.TextRange(ANKER.length)))
    }

    // Beim Start und bei jedem Tipp auf eine Zelle/Hinweis wird Fokus und
    // Tastatur neu angefordert, falls die IME zwischendurch geschlossen wurde.
    LaunchedEffect(anfrage) {
        fokus.requestFocus()
        tastaturSteuerung?.show()
    }
    LaunchedEffect(feld) {
        val text = feld.text
        if (text != ANKER) {
            if (text.contains('\n')) {
                viewModel.confirmWord()
            } else if (text.length < ANKER.length) {
                viewModel.onBackspace()
            } else {
                text.removePrefix(ANKER).forEach { zeichen ->
                    if (zeichen.isLetter()) viewModel.onLetter(zeichen)
                }
            }
            feld = TextFieldValue(ANKER, androidx.compose.ui.text.TextRange(ANKER.length))
        }
    }
    BasicTextField(
        value = feld,
        onValueChange = { feld = it },
        modifier = Modifier
            .size(1.dp)
            .alpha(0f)
            .focusRequester(fokus),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { viewModel.confirmWord() }),
        singleLine = true,
    )
}

private const val ANKER = " "

@Composable
private fun Raster(
    state: CrosswordUiState,
    puzzle: CrosswordPuzzle,
    viewModel: CrosswordViewModel,
) {
    val aktiveFrage = state.activeNumber?.let { puzzle.clue(it, state.direction) }
    val aktiveZellen = remember(aktiveFrage) { aktiveFrage?.cells()?.toSet() ?: emptySet() }

    // Wie im klassischen Kreuzworträtsel steht die Frage in der Zelle direkt
    // vor dem Wort; ein Pfeil zeigt die Schreibrichtung an.
    val hinweisZellen = remember(puzzle) {
        val zuordnung = mutableMapOf<Pair<Int, Int>, MutableList<ClueItem>>()
        for (frage in puzzle.clues) {
            val zelle = if (frage.direction == Direction.ACROSS) {
                frage.startRow to (frage.startCol - 1)
            } else {
                (frage.startRow - 1) to frage.startCol
            }
            zuordnung.getOrPut(zelle) { mutableListOf() }.add(frage)
        }
        zuordnung
    }

    val falschesWort = state.falschesWort
    val falscheZellen = remember(falschesWort) { falschesWort?.zellen ?: emptySet() }
    val bestaetigung = state.bestaetigtesWort
    val bestaetigteZellen = remember(bestaetigung) { bestaetigung?.zellen ?: emptySet() }

    val wackeln = remember { Animatable(0f) }
    val puls = remember { Animatable(0f) }
    val massstab = remember { Animatable(1f) }
    val versatzX = remember { Animatable(0f) }
    val versatzY = remember { Animatable(0f) }
    var gezoomt by remember { mutableStateOf(false) }
    val animationsScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(Gitterfarbe)
            .clipToBounds(),
    ) {
        val rasterPx = with(LocalDensity.current) { maxWidth.toPx() }
        val zellenPx = rasterPx / puzzle.size
        // Alle Schriftgrößen richten sich nach der tatsächlichen Kachelgröße:
        // auf kleinen Displays und bei großen Rastern bleibt alles lesbar.
        val zellenDpWert = maxWidth.value / puzzle.size
        val schriftHinweis = (zellenDpWert * 0.19f).sp
        val zeilenHoehe = schriftHinweis * 1.02f
        val schriftPfeil = (zellenDpWert * 0.24f).sp
        val schriftBuchstabe = (zellenDpWert * 0.55f).sp
        val schriftNummer = (zellenDpWert * 0.22f).sp

        // Große Raster starten automatisch in einer lesbaren Vergrößerung;
        // mit "Übersicht" bzw. "Ganzes Raster" kommt man zur Gesamtansicht.
        val startZoom = (MIN_ZELLEN_DP / zellenDpWert).coerceIn(1f, 4f)
        LaunchedEffect(puzzle.id, rasterPx) {
            massstab.snapTo(startZoom)
            versatzX.snapTo(0f)
            versatzY.snapTo(0f)
            gezoomt = startZoom > 1.01f
        }

        // Kamerafahrt: bei Vergrößerung wandert der aktuelle Buchstabe in die Mitte.
        LaunchedEffect(state.selectedRow, state.selectedCol, gezoomt) {
            if (!gezoomt || state.bestaetigtesWort != null) return@LaunchedEffect
            val s = massstab.value
            val grenze = (s - 1f) * rasterPx / 2f
            val zielX = -((state.selectedCol + 0.5f) * zellenPx - rasterPx / 2f) * s
            val zielY = -((state.selectedRow + 0.5f) * zellenPx - rasterPx / 2f) * s
            coroutineScope {
                launch { versatzX.animateTo(zielX.coerceIn(-grenze, grenze), tween(220)) }
                launch { versatzY.animateTo(zielY.coerceIn(-grenze, grenze), tween(220)) }
            }
        }

        LaunchedEffect(falschesWort?.id) {
            if (falschesWort == null) return@LaunchedEffect
            for (wert in listOf(-7f, 7f, -6f, 6f, -3f, 3f, 0f)) {
                wackeln.animateTo(wert, tween(durationMillis = 55))
            }
            delay(220)
            viewModel.clearFalschesWort()
        }

        // Bestätigungsanimation und Herauszoomen, bis das ganze Wort sichtbar ist.
        LaunchedEffect(state.ansichtZuruecksetzen) {
            if (state.ansichtZuruecksetzen == 0L) return@LaunchedEffect
            coroutineScope {
                launch { massstab.animateTo(1f, tween(300)) }
                launch { versatzX.animateTo(0f, tween(300)) }
                launch { versatzY.animateTo(0f, tween(300)) }
            }
            gezoomt = false
        }

        LaunchedEffect(bestaetigung?.id) {
            val ereignis = bestaetigung ?: return@LaunchedEffect
            launch {
                puls.animateTo(1f, tween(180))
                puls.animateTo(0f, tween(420))
            }
            val zellen = ereignis.zellen
            val minR = zellen.minOf { it.first }
            val maxR = zellen.maxOf { it.first }
            val minC = zellen.minOf { it.second }
            val maxC = zellen.maxOf { it.second }
            val breite = (maxC - minC + 1) * zellenPx
            val hoehe = (maxR - minR + 1) * zellenPx
            val passt = (rasterPx * 0.88f / maxOf(breite, hoehe)).coerceIn(1f, 4f)
            val neu = minOf(massstab.value, passt).coerceAtLeast(1f)
            massstab.animateTo(neu, tween(380))
            val grenze = (neu - 1f) * rasterPx / 2f
            val mitteX = ((minC + maxC + 1) / 2f) * zellenPx - rasterPx / 2f
            val mitteY = ((minR + maxR + 1) / 2f) * zellenPx - rasterPx / 2f
            coroutineScope {
                launch { versatzX.animateTo((-mitteX * neu).coerceIn(-grenze, grenze), tween(300)) }
                launch { versatzY.animateTo((-mitteY * neu).coerceIn(-grenze, grenze), tween(300)) }
            }
            gezoomt = neu > 1.01f
            delay(160)
            viewModel.clearBestaetigung()
        }

        val gesten = Modifier
            .pointerInput(rasterPx) {
                // Zwei Finger zoomen immer; mit einem Finger wird nur bei
                // Vergrößerung verschoben. In der Gesamtansicht bleibt das
                // Wischen dem Scrollen der Seite überlassen, damit Tastatur
                // und Frageliste den Rest nicht unerreichbar machen.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var letzteDistanz = 0f
                    do {
                        val ereignis = awaitPointerEvent()
                        val gedrueckt = ereignis.changes.filter { it.pressed }
                        if (gedrueckt.isEmpty()) break
                        if (gedrueckt.size >= 2) {
                            val distanz = (gedrueckt[0].position - gedrueckt[1].position).getDistance()
                            if (letzteDistanz > 0f) {
                                val faktor = distanz / letzteDistanz
                                val neu = (massstab.value * faktor).coerceIn(1f, 4f)
                                val grenze = (neu - 1f) * rasterPx / 2f
                                animationsScope.launch {
                                    massstab.snapTo(neu)
                                    versatzX.snapTo(versatzX.value.coerceIn(-grenze, grenze))
                                    versatzY.snapTo(versatzY.value.coerceIn(-grenze, grenze))
                                }
                                gezoomt = neu > 1.01f
                            }
                            letzteDistanz = distanz
                            ereignis.changes.forEach { if (it.positionChanged()) it.consume() }
                        } else if (gezoomt) {
                            val aenderung = gedrueckt[0].positionChange()
                            val neu = massstab.value
                            val grenze = (neu - 1f) * rasterPx / 2f
                            animationsScope.launch {
                                versatzX.snapTo(
                                    (versatzX.value + aenderung.x * neu).coerceIn(-grenze, grenze),
                                )
                                versatzY.snapTo(
                                    (versatzY.value + aenderung.y * neu).coerceIn(-grenze, grenze),
                                )
                            }
                            ereignis.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (true)
                }
            }
            .pointerInput(rasterPx, state.direction, puzzle, hinweisZellen) {
                // Tipps werden unter Berücksichtigung von Zoom und Verschiebung
                // auf die richtige Zelle umgerechnet.
                detectTapGestures { position ->
                    val s = massstab.value
                    val lokalX = (position.x - rasterPx / 2f - versatzX.value) / s + rasterPx / 2f
                    val lokalY = (position.y - rasterPx / 2f - versatzY.value) / s + rasterPx / 2f
                    val spalte = (lokalX / zellenPx).toInt()
                    val zeile = (lokalY / zellenPx).toInt()
                    if (zeile !in 0 until puzzle.size || spalte !in 0 until puzzle.size) {
                        return@detectTapGestures
                    }
                    val hinweise = hinweisZellen[zeile to spalte] ?: emptyList()
                    if (hinweise.isNotEmpty()) {
                        val ziel = hinweise.firstOrNull { it.direction != state.direction }
                            ?: hinweise.first()
                        viewModel.selectClue(ziel)
                    } else {
                        viewModel.selectCell(zeile, spalte)
                    }
                }
            }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(gesten)
                .graphicsLayer {
                    scaleX = massstab.value
                    scaleY = massstab.value
                    translationX = versatzX.value
                    translationY = versatzY.value
                },
        ) {
            for (zeile in 0 until puzzle.size) {
                Row(modifier = Modifier.weight(1f)) {
                    for (spalte in 0 until puzzle.size) {
                        val zelle = puzzle.cell(zeile, spalte) ?: CrosswordCell(zeile, spalte)
                        val hinweise = hinweisZellen[zeile to spalte] ?: emptyList()
                        Zelle(
                            zelle = zelle,
                            hinweise = hinweise,
                            ausgewaehlt = state.selectedRow == zeile && state.selectedCol == spalte,
                            imAktivenWort = (zeile to spalte) in aktiveZellen,
                            istFalsch = (zeile to spalte) in falscheZellen,
                            bestaetigt = (zeile to spalte) in bestaetigteZellen,
                            puls = { puls.value },
                            wackelVersatz = { wackeln.value },
                            schriftHinweis = schriftHinweis,
                            zeilenHoehe = zeilenHoehe,
                            schriftPfeil = schriftPfeil,
                            schriftBuchstabe = schriftBuchstabe,
                            schriftNummer = schriftNummer,
                            aktiverHinweis = hinweise.any {
                                it.number == state.activeNumber && it.direction == state.direction
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.Zelle(
    zelle: CrosswordCell,
    hinweise: List<ClueItem>,
    ausgewaehlt: Boolean,
    imAktivenWort: Boolean,
    istFalsch: Boolean,
    bestaetigt: Boolean,
    puls: () -> Float,
    wackelVersatz: () -> Float,
    aktiverHinweis: Boolean,
    schriftHinweis: TextUnit,
    zeilenHoehe: TextUnit,
    schriftPfeil: TextUnit,
    schriftBuchstabe: TextUnit,
    schriftNummer: TextUnit,
) {
    val istHinweisZelle = zelle.isBlocked && hinweise.isNotEmpty()
    val hintergrund = when {
        istFalsch -> Fehlerfarbe
        istHinweisZelle -> Hinweiszellenfarbe
        zelle.isBlocked -> Blockfarbe
        ausgewaehlt -> Auswahlfarbe
        imAktivenWort -> Aktivfarbe
        else -> Eingabefarbe
    }
    val rahmen = when {
        istFalsch -> Modifier.border(1.dp, Color(0xFFB71C1C))
        aktiverHinweis -> Modifier.border(1.dp, MaterialTheme.colorScheme.primary)
        ausgewaehlt && !zelle.isBlocked -> Modifier.border(1.dp, MaterialTheme.colorScheme.primary)
        else -> Modifier
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(0.5.dp)
            .graphicsLayer { translationX = if (istFalsch) wackelVersatz() else 0f }
            .background(hintergrund)
            .then(rahmen),
        contentAlignment = Alignment.Center,
    ) {
        if (istHinweisZelle) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 2.dp, vertical = 1.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                val zeilenProHinweis = if (hinweise.size > 1) 2 else 4
                hinweise.take(2).forEach { hinweis ->
                    Text(
                        text = hinweis.text,
                        fontSize = schriftHinweis,
                        lineHeight = zeilenHoehe,
                        maxLines = zeilenProHinweis,
                        overflow = TextOverflow.Ellipsis,
                        color = Zellentextfarbe,
                        fontWeight = FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            hinweise.take(2).forEach { hinweis ->
                Text(
                    text = if (hinweis.direction == Direction.ACROSS) "▶" else "▼",
                    fontSize = schriftPfeil,
                    lineHeight = schriftPfeil,
                    color = Zellentextfarbe,
                    modifier = Modifier.align(
                        if (hinweis.direction == Direction.ACROSS) {
                            Alignment.CenterEnd
                        } else {
                            Alignment.BottomCenter
                        },
                    ),
                )
            }
        } else if (!zelle.isBlocked) {
            zelle.number?.let { nummer ->
                Text(
                    text = nummer.toString(),
                    fontSize = schriftNummer,
                    lineHeight = schriftNummer,
                    color = Zellentextfarbe,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 2.dp, top = 1.dp),
                )
            }
            zelle.userChar?.let { buchstabe ->
                // Unbegrenzte Messung verhindert, dass der Buchstabe in sehr
                // kleinen Kacheln von der Textzeile abgeschnitten wird.
                Text(
                    text = buchstabe.toString(),
                    fontSize = schriftBuchstabe,
                    lineHeight = schriftBuchstabe,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        istFalsch -> Color.White
                        zelle.isHintRevealed -> Hinweisfarbe
                        else -> Zellentextfarbe
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentSize(unbounded = true),
                )
            }
        }
        if (bestaetigt) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = puls() }
                    .background(Color(0xFFA5D6A7)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "✓",
                    fontSize = schriftBuchstabe,
                    lineHeight = schriftBuchstabe,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B5E20),
                    modifier = Modifier.wrapContentSize(unbounded = true),
                )
            }
        }
    }
}

@Composable
private fun Fragenlisten(
    state: CrosswordUiState,
    puzzle: CrosswordPuzzle,
    viewModel: CrosswordViewModel,
) {
    val reiter = if (state.clueTab == Direction.ACROSS) 0 else 1
    val fragen = puzzle.cluesFor(state.clueTab).filter {
        !state.bestaetigteAusblenden || it.key !in puzzle.confirmedClues
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        TabRow(selectedTabIndex = reiter) {
            Tab(
                selected = reiter == 0,
                onClick = { viewModel.setClueTab(Direction.ACROSS) },
                text = { Text("Waagerecht") },
            )
            Tab(
                selected = reiter == 1,
                onClick = { viewModel.setClueTab(Direction.DOWN) },
                text = { Text("Senkrecht") },
            )
        }
        if (fragen.isEmpty()) {
            Text(
                text = "Alle Wörter sind bestätigt.",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            LazyColumn(modifier = Modifier.height(168.dp).fillMaxWidth()) {
                items(fragen, key = { it.number }) { frage ->
                    Fragezeile(
                        frage = frage,
                        aktiv = frage.number == state.activeNumber && frage.direction == state.direction,
                        onClick = { viewModel.selectClue(frage) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Fragezeile(frage: ClueItem, aktiv: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (aktiv) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${frage.number}.",
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(32.dp),
        )
        Text(text = frage.text, modifier = Modifier.weight(1f))
        Text(
            text = "(${frage.length})",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Eingebaute deutsche Bildschirmtastatur (QWERTZ, A–Z und Rücktaste). */
@Composable
private fun Tastatur(viewModel: CrosswordViewModel) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 3.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Tastaturzeilen.forEachIndexed { index, zeile ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                zeile.forEach { buchstabe ->
                    Taste(
                        modifier = Modifier.weight(1f),
                        inhalt = { Text(buchstabe.toString(), fontWeight = FontWeight.Bold) },
                        beschreibung = "Buchstabe $buchstabe",
                        onClick = { viewModel.onLetter(buchstabe) },
                    )
                }
                if (index == Tastaturzeilen.lastIndex) {
                    Taste(
                        modifier = Modifier.weight(1.5f),
                        inhalt = {
                            Icon(
                                Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        beschreibung = "Buchstabe löschen",
                        onClick = { viewModel.onBackspace() },
                    )
                    Taste(
                        modifier = Modifier.weight(1.5f),
                        inhalt = {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        beschreibung = "Wort bestätigen",
                        onClick = { viewModel.confirmWord() },
                    )
                }
            }
        }
    }
}

@Composable
private fun RowScope.Taste(
    modifier: Modifier,
    inhalt: @Composable () -> Unit,
    beschreibung: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(5.dp),
            )
            .clickable(onClickLabel = beschreibung, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        inhalt()
    }
}
