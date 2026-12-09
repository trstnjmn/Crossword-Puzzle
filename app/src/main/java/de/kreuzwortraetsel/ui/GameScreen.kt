package de.kreuzwortraetsel.ui

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kreuzwortraetsel.domain.model.ClueItem
import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.Direction

private val Blockfarbe = Color(0xFF1B1B1B)
private val Hinweisfarbe = Color(0xFFE65100)
private val Tastaturzeilen = listOf("QWERTZUIOP", "ASDFGHJKL", "YXCVBNM")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    val puzzle = state.puzzle
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Kreuzworträtsel", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.goHome() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
                actions = {
                    Text("Hinweise: ${puzzle?.hintsUsed ?: 0}", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = "Speicherstatus",
                            modifier = Modifier.size(16.dp),
                            tint = if (state.isSaving) {
                                MaterialTheme.colorScheme.outline
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (state.isSaving) "Speichert …" else "Gespeichert",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
        bottomBar = { Tastatur(viewModel = viewModel) },
    ) { innereAbstaende ->
        Box(
            modifier = Modifier
                .padding(innereAbstaende)
                .fillMaxSize()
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
                        else -> false
                    }
                },
        ) {
            if (puzzle == null) {
                Text("Rätsel wird geladen …", modifier = Modifier.align(Alignment.Center))
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AktiveFrage(state = state, puzzle = puzzle, viewModel = viewModel)
                    Raster(state = state, puzzle = puzzle, viewModel = viewModel)
                    Button(
                        onClick = { viewModel.revealLetterHint() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Hinweis: Buchstabe aufdecken")
                    }
                    Fragenlisten(state = state, puzzle = puzzle, viewModel = viewModel)
                    Spacer(Modifier.height(4.dp))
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
            modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { viewModel.previousClue() }) {
                Icon(Icons.Filled.ChevronLeft, contentDescription = "Vorheriger Hinweis")
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${frage?.number ?: "–"} ${state.direction.label} (${frage?.length ?: 0} Buchstaben)",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = frage?.text ?: "Kein Hinweis ausgewählt",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                TextButton(onClick = { viewModel.toggleDirection() }) {
                    Text("Richtung: ${state.direction.label} (wechseln)")
                }
            }
            IconButton(onClick = { viewModel.nextClue() }) {
                Icon(Icons.Filled.ChevronRight, contentDescription = "Nächster Hinweis")
            }
        }
    }
}

@Composable
private fun Raster(
    state: CrosswordUiState,
    puzzle: CrosswordPuzzle,
    viewModel: CrosswordViewModel,
) {
    val aktiveFrage = state.activeNumber?.let { puzzle.clue(it, state.direction) }
    val aktiveZellen = remember(aktiveFrage) { aktiveFrage?.cells()?.toSet() ?: emptySet() }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(MaterialTheme.colorScheme.outline),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (zeile in 0 until puzzle.size) {
                Row(modifier = Modifier.weight(1f)) {
                    for (spalte in 0 until puzzle.size) {
                        val zelle = puzzle.cell(zeile, spalte) ?: CrosswordCell(zeile, spalte)
                        Zelle(
                            zelle = zelle,
                            ausgewaehlt = state.selectedRow == zeile && state.selectedCol == spalte,
                            imAktivenWort = (zeile to spalte) in aktiveZellen,
                            onClick = { viewModel.selectCell(zeile, spalte) },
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
    ausgewaehlt: Boolean,
    imAktivenWort: Boolean,
    onClick: () -> Unit,
) {
    val hintergrund = when {
        zelle.isBlocked -> Blockfarbe
        ausgewaehlt -> MaterialTheme.colorScheme.primaryContainer
        imAktivenWort -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(1.dp)
            .background(hintergrund)
            .then(
                if (ausgewaehlt && !zelle.isBlocked) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary)
                } else {
                    Modifier
                },
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (!zelle.isBlocked) {
            zelle.number?.let { nummer ->
                Text(
                    text = nummer.toString(),
                    fontSize = 9.sp,
                    lineHeight = 9.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 2.dp, top = 1.dp),
                )
            }
            zelle.userChar?.let { buchstabe ->
                Text(
                    text = buchstabe.toString(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (zelle.isHintRevealed) {
                        Hinweisfarbe
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center,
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
    val fragen = puzzle.cluesFor(state.clueTab)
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
                        modifier = Modifier.weight(3f),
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
