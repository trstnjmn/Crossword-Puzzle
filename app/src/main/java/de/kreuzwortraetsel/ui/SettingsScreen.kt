package de.kreuzwortraetsel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    val kontext = LocalContext.current
    val version = androidx.compose.runtime.remember {
        runCatching {
            kontext.packageManager.getPackageInfo(kontext.packageName, 0).versionName ?: "–"
        }.getOrDefault("–")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { viewModel.goHome() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück")
                    }
                },
            )
        },
    ) { abstand ->
        Column(
            modifier = Modifier
                .padding(abstand)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Abschnitt("Updates") {
                Text("Installierte Version: $version", style = MaterialTheme.typography.bodyLarge)
                Button(
                    onClick = { viewModel.checkForUpdates() },
                    enabled = !state.isCheckingUpdate && !state.isDownloadingUpdate,
                ) {
                    if (state.isCheckingUpdate) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Jetzt nach Updates suchen")
                }
                Schalter(
                    text = "Beim Start automatisch prüfen",
                    an = state.automatischeUpdatePruefung,
                    onChanged = { viewModel.setAutomatischeUpdatePruefung(it) },
                )
                state.updateMessage?.let { text ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text, modifier = Modifier.padding(start = 12.dp).weight(1f))
                            TextButton(onClick = { viewModel.clearUpdateMessage() }) { Text("Schließen") }
                        }
                    }
                }
            }

            Abschnitt("Tastatur") {
                Auswahl(
                    text = "Eingebaute Tastatur (QWERTZ)",
                    gewaehlt = !state.systemTastatur,
                    onClick = { viewModel.setSystemTastatur(false) },
                )
                Auswahl(
                    text = "Android-Standardtastatur",
                    gewaehlt = state.systemTastatur,
                    onClick = { viewModel.setSystemTastatur(true) },
                )
                Text(
                    "Mit der Enter-Taste wird das aktive Wort bestätigt.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Abschnitt("Darstellung") {
                Auswahl(
                    text = "Wie vom System eingestellt",
                    gewaehlt = state.dunkelModus == 0,
                    onClick = { viewModel.setDunkelModus(0) },
                )
                Auswahl(
                    text = "Helles Design",
                    gewaehlt = state.dunkelModus == 1,
                    onClick = { viewModel.setDunkelModus(1) },
                )
                Auswahl(
                    text = "Dunkles Design",
                    gewaehlt = state.dunkelModus == 2,
                    onClick = { viewModel.setDunkelModus(2) },
                )
                Text(
                    "Das Raster selbst bleibt in beiden Designs hell, damit die Buchstaben lesbar bleiben.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Abschnitt("Spiel") {
                Text(
                    "Wörter werden beim letzten richtigen Buchstaben automatisch bestätigt.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Schalter(
                    text = "Bestätigte Wörter in der Übersicht ausblenden",
                    an = state.bestaetigteAusblenden,
                    onChanged = { viewModel.setBestaetigteAusblenden(it) },
                )
                Schalter(
                    text = "Falsche Wörter sofort rot markieren",
                    an = state.falscheWoerterMarkieren,
                    onChanged = { viewModel.setFalscheWoerterMarkieren(it) },
                )
                Schalter(
                    text = "Frageliste unter dem Rätsel anzeigen",
                    an = state.fragelisteAnzeigen,
                    onChanged = { viewModel.setFragelisteAnzeigen(it) },
                )
            }

            Abschnitt("Neue Rätsel") {
                Text("Rastergröße", style = MaterialTheme.typography.bodyLarge)
                Auswahl(
                    text = "Zufällig (10x10 oder 12x12)",
                    gewaehlt = state.rasterGroesse == 0,
                    onClick = { viewModel.setRasterGroesse(0) },
                )
                Auswahl(
                    text = "Immer 10x10",
                    gewaehlt = state.rasterGroesse == 10,
                    onClick = { viewModel.setRasterGroesse(10) },
                )
                Auswahl(
                    text = "Immer 12x12",
                    gewaehlt = state.rasterGroesse == 12,
                    onClick = { viewModel.setRasterGroesse(12) },
                )
                Auswahl(
                    text = "Immer 14x14",
                    gewaehlt = state.rasterGroesse == 14,
                    onClick = { viewModel.setRasterGroesse(14) },
                )
                Auswahl(
                    text = "Immer 16x16",
                    gewaehlt = state.rasterGroesse == 16,
                    onClick = { viewModel.setRasterGroesse(16) },
                )
                Auswahl(
                    text = "Immer 20x20",
                    gewaehlt = state.rasterGroesse == 20,
                    onClick = { viewModel.setRasterGroesse(20) },
                )
                Auswahl(
                    text = "Immer 24x24",
                    gewaehlt = state.rasterGroesse == 24,
                    onClick = { viewModel.setRasterGroesse(24) },
                )
                Auswahl(
                    text = "Immer 28x28",
                    gewaehlt = state.rasterGroesse == 28,
                    onClick = { viewModel.setRasterGroesse(28) },
                )
                Auswahl(
                    text = "Immer 32x32",
                    gewaehlt = state.rasterGroesse == 32,
                    onClick = { viewModel.setRasterGroesse(32) },
                )
                Text(
                    "Mit zwei Fingern zoomen, mit einem Finger verschieben. " +
                        "Bei Vergrößerung folgt das Raster dem aktuellen Buchstaben.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Abschnitt("Farben im Raster") {
                FarbLegende(Eingabefarbe, "Hell: hier darfst du Buchstaben eingeben")
                FarbLegende(Hinweiszellenfarbe, "Gelb: Hinweistext mit Pfeil")
                FarbLegende(Blockfarbe, "Blau: Zelle wird nicht beschrieben")
                FarbLegende(Aktivfarbe, "Grün: aktives Wort")
                FarbLegende(Auswahlfarbe, "Blau: ausgewählte Zelle")
                FarbLegende(Fehlerfarbe, "Rot: falsches Wort")
                FarbLegende(Hinweisfarbe, "Orange: aufgedeckter Hinweisbuchstabe")
            }
        }
    }
}

@Composable
private fun Abschnitt(titel: String, inhalt: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(titel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            inhalt()
        }
    }
}

@Composable
private fun Schalter(text: String, an: Boolean, onChanged: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = an, onCheckedChange = onChanged)
    }
}

@Composable
private fun Auswahl(text: String, gewaehlt: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = gewaehlt, onClick = onClick)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun FarbLegende(farbe: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(farbe, RoundedCornerShape(3.dp)),
        )
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodySmall)
    }
}
