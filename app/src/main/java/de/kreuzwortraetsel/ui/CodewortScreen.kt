package de.kreuzwortraetsel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kreuzwortraetsel.domain.model.CrosswordCell
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.codeBelegung
import de.kreuzwortraetsel.domain.model.codeZahlen
import de.kreuzwortraetsel.domain.model.gegebeneCodes
import kotlinx.coroutines.delay

/**
 * Zahlenkreuzworträtsel (Codeword): Jede Zahl steht für genau einen Buchstaben.
 * Ein Tipp auf eine Zelle wählt ihre Zahl, ein Buchstabe füllt alle Zellen
 * dieser Zahl. Vorgegebene Zahlen sind orange und lassen sich nicht ändern.
 */
@Composable
internal fun CodewortScreen(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    val puzzle = state.puzzle ?: return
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
            if (!state.systemTastatur) Tastatur(viewModel = viewModel, zeigeBestaetigen = false)
        },
    ) { innereAbstaende ->
        Box(
            modifier = Modifier
                .padding(innereAbstaende)
                .fillMaxSize()
                .imePadding()
                .spielTastenEingabe(viewModel),
        ) {
            if (state.systemTastatur) {
                SystemtastaturEingabe(viewModel = viewModel, anfrage = state.tastaturAnfrage)
            }
            Column(modifier = Modifier.fillMaxSize()) {
                SpielStatuszeile(state, viewModel, "Zahlenkreuzworträtsel")
                Meldungszeile(state.meldung)
                CodeKopf(state, puzzle, viewModel)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Zahlenleiste(state, puzzle, viewModel)
                    CodeRaster(state, puzzle, viewModel)
                    Button(
                        onClick = { viewModel.revealLetterHint() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Hinweis: Zahl auflösen")
                    }
                    AlphabetLegende(state, puzzle, viewModel)
                    Text(
                        "Jede Zahl steht für einen Buchstaben. Tippe eine Zahl an und wähle " +
                            "einen Buchstaben – alle Zellen mit dieser Zahl füllen sich mit.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
    LoesungsDialog(state, viewModel)
}

@Composable
private fun CodeKopf(state: CrosswordUiState, puzzle: CrosswordPuzzle, viewModel: CrosswordViewModel) {
    val code = state.aktiverCode
    val belegung = puzzle.codeBelegung()
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Zahl ${code ?: "–"}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(12.dp))
            Text("→", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(12.dp))
            Text(
                text = code?.let { belegung[it]?.toString() ?: "?" } ?: "?",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = if (code != null && code in puzzle.gegebeneCodes()) {
                    Hinweisfarbe
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "Hinweise: ${puzzle.hintsUsed}",
                style = MaterialTheme.typography.labelMedium,
            )
            TextButton(onClick = { viewModel.entferneCodeZuordnung() }) { Text("Löschen") }
        }
    }
}

/** Alle Codezahlen mit ihrem bisher zugeordneten Buchstaben. */
@Composable
private fun Zahlenleiste(state: CrosswordUiState, puzzle: CrosswordPuzzle, viewModel: CrosswordViewModel) {
    val belegung = puzzle.codeBelegung()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        puzzle.codeZahlen().forEach { code ->
            val aktiv = code == state.aktiverCode
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = if (aktiv) Auswahlfarbe else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                    )
                    .border(
                        width = 1.dp,
                        color = if (aktiv) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(8.dp),
                    )
                    .clickable { viewModel.selectCode(code) },
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$code", style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = belegung[code]?.toString() ?: "·",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (code in puzzle.gegebeneCodes()) Hinweisfarbe
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CodeRaster(state: CrosswordUiState, puzzle: CrosswordPuzzle, viewModel: CrosswordViewModel) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .background(Gitterfarbe),
    ) {
        val zellenDp = maxWidth.value / puzzle.size
        val schriftBuchstabe = (zellenDp * 0.52f).sp
        val schriftNummer = (zellenDp * 0.24f).sp
        Column(modifier = Modifier.fillMaxSize()) {
            for (zeile in 0 until puzzle.size) {
                Row(modifier = Modifier.weight(1f)) {
                    for (spalte in 0 until puzzle.size) {
                        val zelle = puzzle.cell(zeile, spalte) ?: CrosswordCell(zeile, spalte)
                        CodeZelle(
                            zelle = zelle,
                            ausgewaehlt = state.selectedRow == zeile && state.selectedCol == spalte,
                            imAktivenCode = zelle.number != null && zelle.number == state.aktiverCode,
                            schriftBuchstabe = schriftBuchstabe,
                            schriftNummer = schriftNummer,
                            onClick = { viewModel.selectCodeCell(zeile, spalte) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.CodeZelle(
    zelle: CrosswordCell,
    ausgewaehlt: Boolean,
    imAktivenCode: Boolean,
    schriftBuchstabe: TextUnit,
    schriftNummer: TextUnit,
    onClick: () -> Unit,
) {
    val hintergrund = when {
        zelle.isBlocked -> Blockfarbe
        ausgewaehlt -> Auswahlfarbe
        imAktivenCode -> Aktivfarbe
        else -> Eingabefarbe
    }
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(0.5.dp)
            .background(hintergrund)
            .then(
                if (ausgewaehlt && !zelle.isBlocked) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.primary)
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
                    fontSize = schriftNummer,
                    lineHeight = schriftNummer,
                    color = Zellentextfarbe,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 2.dp, top = 1.dp),
                )
            }
            zelle.userChar?.let { buchstabe ->
                Text(
                    text = buchstabe.toString(),
                    fontSize = schriftBuchstabe,
                    lineHeight = schriftBuchstabe,
                    fontWeight = FontWeight.Bold,
                    color = if (zelle.isHintRevealed) Hinweisfarbe else Zellentextfarbe,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.wrapContentSize(unbounded = true),
                )
            }
        }
    }
}

/** A–Z: ein Tipp ordnet den Buchstaben der aktiven Zahl zu. */
@Composable
private fun AlphabetLegende(state: CrosswordUiState, puzzle: CrosswordPuzzle, viewModel: CrosswordViewModel) {
    val belegung = puzzle.codeBelegung()
    val gegeben = puzzle.gegebeneCodes()
    val aktiverBuchstabe = state.aktiverCode?.let { belegung[it] }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Buchstaben", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            ('A'..'Z').chunked(7).forEach { zeile ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    zeile.forEach { buchstabe ->
                        val zugehoerig = belegung.entries.firstOrNull { it.value == buchstabe }?.key
                        val gesperrt = zugehoerig != null && zugehoerig != state.aktiverCode
                        BuchstabenTaste(
                            buchstabe = buchstabe,
                            aktiv = buchstabe == aktiverBuchstabe,
                            gesperrt = gesperrt || state.aktiverCode?.let { it in gegeben } == true,
                            onClick = { viewModel.weiseCodeZu(buchstabe) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.BuchstabenTaste(
    buchstabe: Char,
    aktiv: Boolean,
    gesperrt: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(36.dp)
            .background(
                color = when {
                    aktiv -> Aktivfarbe
                    gesperrt -> MaterialTheme.colorScheme.surfaceVariant
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(enabled = !gesperrt, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = buchstabe.toString(),
            fontWeight = FontWeight.Bold,
            color = if (gesperrt) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
