package de.kreuzwortraetsel.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.kreuzwortraetsel.R
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import de.kreuzwortraetsel.domain.model.Spielmodus
import de.kreuzwortraetsel.domain.model.empfohleneSalatGroesse
import de.kreuzwortraetsel.domain.model.passendeSalatGroessen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RASTER_AUSWAHL = listOf(
    0 to "Zufällig (10x10 bis 32x32)",
    10 to "10x10",
    12 to "12x12",
    14 to "14x14",
    16 to "16x16",
    20 to "20x20",
    24 to "24x24",
    28 to "28x28",
    32 to "32x32",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    var zuLoeschendesRaetsel by remember { mutableStateOf<CrosswordPuzzle?>(null) }
    var groessenDialog by remember { mutableStateOf(false) }
    var groessenWahl by remember { mutableStateOf(0) }
    var salatGroessenWahl by remember { mutableStateOf(0) }
    var modusWahl by remember { mutableStateOf(Spielmodus.KLASSISCH) }
    var erfolgeDialog by remember { mutableStateOf(false) }
    val konfiguration = LocalConfiguration.current
    val salatOptionen = passendeSalatGroessen(
        konfiguration.screenWidthDp,
        konfiguration.screenHeightDp,
    )
    val salatEmpfehlung = empfohleneSalatGroesse(
        konfiguration.screenWidthDp,
        konfiguration.screenHeightDp,
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.logo),
                            contentDescription = "Logo",
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Kreuzworträtsel", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    if (state.isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    IconButton(onClick = { viewModel.openSettings() }) {
                        Icon(Icons.Filled.Settings, contentDescription = "Einstellungen")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        },
    ) { innereAbstaende ->
        Column(
            modifier = Modifier
                .padding(innereAbstaende)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    groessenWahl = 0
                    salatGroessenWahl = 0
                    modusWahl = Spielmodus.KLASSISCH
                    groessenDialog = true
                },
                enabled = !state.isGenerating && !state.isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                if (state.isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text("Rätsel wird generiert …")
                } else {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Neues Rätsel generieren")
                }
            }

            state.errorMessage?.let { meldung ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Fehler: $meldung", color = MaterialTheme.colorScheme.onErrorContainer)
                        TextButton(onClick = { viewModel.clearError() }) { Text("Schließen") }
                    }
                }
            }

            state.updateMessage?.let { meldung ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, top = 4.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(meldung, modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.clearUpdateMessage() }) { Text("Schließen") }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Erfolge", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Punkte: ${state.punkte}", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${state.freigeschalteteErfolge.size} von ${ERFOLGE.size} Erfolgen freigeschaltet",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    LinearProgressIndicator(
                        progress = { state.freigeschalteteErfolge.size / ERFOLGE.size.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(onClick = { erfolgeDialog = true }) { Text("Erfolge ansehen") }
                }
            }

            Text(
                text = "Gespeicherte Rätsel",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            if (state.savedPuzzles.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Noch keine Rätsel gespeichert. Generiere dein erstes Rätsel!",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            } else {
                state.savedPuzzles.forEach { raetsel ->
                    GespeichertesRaetsel(
                        raetsel = raetsel,
                        onWeiterspielen = { viewModel.openPuzzle(raetsel.id) },
                        onLoeschen = { zuLoeschendesRaetsel = raetsel },
                    )
                }
            }
        }
    }

    zuLoeschendesRaetsel?.let { raetsel ->
        AlertDialog(
            onDismissRequest = { zuLoeschendesRaetsel = null },
            title = { Text("Rätsel löschen?") },
            text = { Text("Möchtest du dieses Rätsel wirklich löschen? Der Fortschritt geht verloren.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deletePuzzle(raetsel.id)
                    zuLoeschendesRaetsel = null
                }) { Text("Löschen", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { zuLoeschendesRaetsel = null }) { Text("Abbrechen") }
            },
        )
    }

    // Auswahl vor dem Rätsel: Spielmodus und Größe für dieses eine Rätsel.
    if (groessenDialog) {
        AlertDialog(
            onDismissRequest = { groessenDialog = false },
            title = { Text("Neues Rätsel") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text("Spielmodus", fontWeight = FontWeight.Bold)
                    Spielmodus.entries.forEach { modus ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { modusWahl = modus; groessenWahl = 0 },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = modusWahl == modus,
                                onClick = { modusWahl = modus; groessenWahl = 0 },
                            )
                            Column(Modifier.padding(vertical = 4.dp)) {
                                Text(modus.titel, fontWeight = FontWeight.Bold)
                                Text(modus.beschreibung, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Rastergröße", fontWeight = FontWeight.Bold)
                    if (modusWahl == Spielmodus.BUCHSTABENSALAT) {
                        Text(
                            "Passend zu deinem Bildschirm – alle Größen sind ohne Zoomen bedienbar.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        GroessenZeile(
                            beschriftung = "Automatisch (${salatEmpfehlung}x$salatEmpfehlung empfohlen)",
                            gewaehlt = salatGroessenWahl == 0,
                            onClick = { salatGroessenWahl = 0 },
                        )
                        salatOptionen.forEach { groesse ->
                            GroessenZeile(
                                beschriftung = "${groesse}x$groesse",
                                gewaehlt = salatGroessenWahl == groesse,
                                onClick = { salatGroessenWahl = groesse },
                            )
                        }
                    } else {
                        RASTER_AUSWAHL
                            .filter { (wert, _) -> modusWahl != Spielmodus.ZAHLENRAETSEL || wert <= 16 }
                            .forEach { (wert, beschriftung) ->
                                GroessenZeile(
                                    beschriftung = if (wert == 0 && modusWahl == Spielmodus.ZAHLENRAETSEL) {
                                        "Zufällig (10x10 bis 16x16)"
                                    } else {
                                        beschriftung
                                    },
                                    gewaehlt = groessenWahl == wert,
                                    onClick = { groessenWahl = wert },
                                )
                            }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    groessenDialog = false
                    val gewaehlteGroesse = if (modusWahl == Spielmodus.BUCHSTABENSALAT) {
                        if (salatGroessenWahl == 0) salatEmpfehlung else salatGroessenWahl
                    } else {
                        groessenWahl
                    }
                    viewModel.generateNewPuzzle(gewaehlteGroesse, modusWahl)
                }) { Text("Rätsel erstellen") }
            },
            dismissButton = {
                TextButton(onClick = { groessenDialog = false }) { Text("Abbrechen") }
            },
        )
    }

    if (erfolgeDialog) {
        AlertDialog(
            onDismissRequest = { erfolgeDialog = false },
            title = { Text("Erfolge") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Punkte: ${state.punkte}", fontWeight = FontWeight.Bold)
                    ERFOLGE.forEach { erfolg ->
                        val frei = erfolg.id in state.freigeschalteteErfolge
                        Row(verticalAlignment = Alignment.Top) {
                            Text(
                                text = if (frei) "✓" else "○",
                                fontWeight = FontWeight.Bold,
                                color = if (frei) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.width(28.dp),
                            )
                            Column {
                                Text(erfolg.titel, fontWeight = FontWeight.Bold)
                                Text(erfolg.beschreibung, style = MaterialTheme.typography.bodySmall)
                                Text("+${erfolg.punkte} Punkte", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { erfolgeDialog = false }) { Text("Schließen") }
            },
        )
    }
}

@Composable
private fun GroessenZeile(beschriftung: String, gewaehlt: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = gewaehlt, onClick = onClick)
        Text(beschriftung)
    }
}

@Composable
private fun GespeichertesRaetsel(
    raetsel: CrosswordPuzzle,
    onWeiterspielen: () -> Unit,
    onLoeschen: () -> Unit,
) {
    val prozent = raetsel.fortschrittProzent()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = erstellungsdatum(raetsel.createdAt),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = raetsel.mode.titel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (raetsel.isCompleted) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                    ),
                ) {
                    Text(
                        text = if (raetsel.isCompleted) "Gelöst" else "Offen",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Text("Fortschritt: $prozent %", style = MaterialTheme.typography.bodyMedium)
            LinearProgressIndicator(
                progress = { prozent / 100f },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Hinweise: ${raetsel.hintsUsed}", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onWeiterspielen) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Weiterspielen")
                }
                TextButton(onClick = onLoeschen) {
                    Icon(Icons.Filled.Delete, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Löschen")
                }
            }
        }
    }
}

private fun erstellungsdatum(zeitpunkt: Long): String =
    Instant.ofEpochMilli(zeitpunkt)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm", Locale.GERMANY))
