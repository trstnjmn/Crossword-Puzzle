package de.kreuzwortraetsel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.Suchwort
import de.kreuzwortraetsel.domain.model.verfuegbareSalatSeiteDp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.max

private val Wortfarben = listOf(
    Color(0xFFA5D6A7), Color(0xFFFFDFA0), Color(0xFFBBD9F5),
    Color(0xFFE1BEE7), Color(0xFFFFAB91), Color(0xFFB0DFE5),
)

/**
 * Buchstabensalat: Mit dem Finger werden benachbarte Buchstaben in einer
 * geraden Linie (waagerecht, senkrecht oder diagonal) verbunden. Ergibt die
 * Folge ein gesuchtes Wort, wird es dauerhaft markiert.
 */
@Composable
internal fun BuchstabensalatScreen(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    val puzzle = state.puzzle ?: return
    LaunchedEffect(state.meldung) {
        if (state.meldung != null) {
            delay(2500)
            viewModel.clearMeldung()
        }
    }
    Scaffold { innereAbstaende ->
        Box(
            modifier = Modifier
                .padding(innereAbstaende)
                .fillMaxSize(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                SpielStatuszeile(state, viewModel, "Buchstabensalat")
                Meldungszeile(state.meldung)
                SalatKopf(puzzle)
                // Das Raster liegt außerhalb der Scrollansicht, damit senkrechte
                // Wischbewegungen nicht vom Scrollen der Seite verschluckt werden.
                // Es wird auf den verfügbaren Platz begrenzt: kein Zoomen nötig.
                SalatRaster(puzzle, viewModel, Modifier.align(Alignment.CenterHorizontally))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { viewModel.revealLetterHint() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Hinweis: Wort verraten")
                    }
                    Wortliste(puzzle)
                    Text(
                        "Wische vom ersten zum letzten Buchstaben – waagerecht, " +
                            "senkrecht oder diagonal. Auch rückwärts zählt.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
    LoesungsDialog(state, viewModel)
}

@Composable
private fun SalatKopf(puzzle: CrosswordPuzzle) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${puzzle.gefundeneWoerter.size} von ${puzzle.suchwoerter.size} Wörtern gefunden",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            LinearProgressIndicator(
                progress = {
                    if (puzzle.suchwoerter.isEmpty()) 0f
                    else puzzle.gefundeneWoerter.size / puzzle.suchwoerter.size.toFloat()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Hinweise: ${puzzle.hintsUsed}", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun SalatRaster(
    puzzle: CrosswordPuzzle,
    viewModel: CrosswordViewModel,
    modifier: Modifier = Modifier,
) {
    val konfiguration = LocalConfiguration.current
    val maximaleSeiteDp = verfuegbareSalatSeiteDp(
        konfiguration.screenWidthDp,
        konfiguration.screenHeightDp,
    ).coerceAtLeast(240)
    var pfad by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }
    val buchstaben = remember(puzzle.id) { puzzle.cells.map { it.solutionChar } }
    val gefundeneFarben = remember(puzzle.gefundeneWoerter) {
        val zuordnung = HashMap<Pair<Int, Int>, Color>()
        puzzle.suchwoerter.filter { it.wort in puzzle.gefundeneWoerter }
            .forEachIndexed { index, wort ->
                wort.zellen().forEach { zuordnung[it] = Wortfarben[index % Wortfarben.size] }
            }
        zuordnung
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = maximaleSeiteDp.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .aspectRatio(1f)
            .background(Gitterfarbe),
    ) {
        val rasterPx = with(LocalDensity.current) { maxWidth.toPx() }
        val zellenPx = rasterPx / puzzle.size
        val schrift = (maxWidth.value / puzzle.size * 0.5f).sp
        val groesse = puzzle.size

        val leseBuchstaben = { zellen: List<Pair<Int, Int>> ->
            zellen.mapNotNull { (r, c) -> buchstaben.getOrNull(r * groesse + c) }.joinToString("")
        }
        val gesten = Modifier.pointerInput(puzzle.id, rasterPx, groesse) {
            detectDragGestures(
                onDragStart = { position ->
                    pfad = listOfNotNull(positionZuZelle(position, zellenPx, groesse))
                },
                onDrag = { aenderung, _ ->
                    val start = pfad.firstOrNull() ?: return@detectDragGestures
                    val ziel = positionZuZelle(aenderung.position, zellenPx, groesse) ?: start
                    pfad = verbindung(start, ziel, groesse)
                    aenderung.consume()
                },
                onDragEnd = {
                    val text = leseBuchstaben(pfad)
                    if (text.length >= 3) viewModel.pruefeWortverbindung(text)
                    pfad = emptyList()
                },
                onDragCancel = { pfad = emptyList() },
            )
        }

        Column(modifier = Modifier.fillMaxSize().then(gesten)) {
            for (zeile in 0 until groesse) {
                Row(modifier = Modifier.weight(1f)) {
                    for (spalte in 0 until groesse) {
                        val position = zeile to spalte
                        SalatZelle(
                            buchstabe = buchstaben.getOrNull(zeile * groesse + spalte),
                            hintergrund = when {
                                position in pfad -> Auswahlfarbe
                                else -> gefundeneFarben[position] ?: Eingabefarbe
                            },
                            schrift = schrift,
                        )
                    }
                }
            }
        }
        if (pfad.isNotEmpty()) {
            Text(
                text = leseBuchstaben(pfad),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Zellentextfarbe,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(6.dp)
                    .background(Eingabefarbe, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
    }
}

private fun positionZuZelle(position: Offset, zellenPx: Float, groesse: Int): Pair<Int, Int>? {
    val zeile = (position.y / zellenPx).toInt()
    val spalte = (position.x / zellenPx).toInt()
    return if (zeile in 0 until groesse && spalte in 0 until groesse) zeile to spalte else null
}

/** Rastet die Wischbewegung auf eine der acht erlaubten Richtungen ein. */
private fun verbindung(start: Pair<Int, Int>, ziel: Pair<Int, Int>, groesse: Int): List<Pair<Int, Int>> {
    val dr = ziel.first - start.first
    val dc = ziel.second - start.second
    val (schrittR, schrittC) = when {
        abs(dr) > 2 * abs(dc) -> dr.vorzeichen() to 0
        abs(dc) > 2 * abs(dr) -> 0 to dc.vorzeichen()
        else -> dr.vorzeichen() to dc.vorzeichen()
    }
    if (schrittR == 0 && schrittC == 0) return listOf(start)
    val laenge = max(abs(dr), abs(dc)) + 1
    return (0 until laenge).map { step ->
        (start.first + schrittR * step) to (start.second + schrittC * step)
    }.filter { (r, c) -> r in 0 until groesse && c in 0 until groesse }
}

private fun Int.vorzeichen(): Int = when {
    this > 0 -> 1
    this < 0 -> -1
    else -> 0
}

@Composable
private fun RowScope.SalatZelle(buchstabe: Char?, hintergrund: Color, schrift: TextUnit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .padding(0.5.dp)
            .background(hintergrund),
        contentAlignment = Alignment.Center,
    ) {
        if (buchstabe != null) {
            Text(
                text = buchstabe.toString(),
                fontSize = schrift,
                lineHeight = schrift,
                fontWeight = FontWeight.Bold,
                color = Zellentextfarbe,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wrapContentSize(unbounded = true),
            )
        }
    }
}

@Composable
private fun Wortliste(puzzle: CrosswordPuzzle) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Gesuchte Wörter", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            puzzle.suchwoerter.forEach { wort -> Wortzeile(wort, puzzle) }
        }
    }
}

@Composable
private fun Wortzeile(wort: Suchwort, puzzle: CrosswordPuzzle) {
    val gefunden = wort.wort in puzzle.gefundeneWoerter
    val enthuellt = wort.wort in puzzle.enthuellteWoerter
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (gefunden) Aktivfarbe else MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (gefunden) "✓" else "○",
            fontWeight = FontWeight.Bold,
            color = if (gefunden) Color(0xFF1B5E20) else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (gefunden || enthuellt) wort.wort else wort.hinweis,
                fontWeight = if (gefunden || enthuellt) FontWeight.Bold else FontWeight.Normal,
                textDecoration = if (gefunden) TextDecoration.LineThrough else null,
            )
            if (!gefunden && enthuellt) {
                Text(wort.hinweis, style = MaterialTheme.typography.bodySmall)
            }
        }
        Text("(${wort.wort.length})", style = MaterialTheme.typography.labelSmall)
    }
}
