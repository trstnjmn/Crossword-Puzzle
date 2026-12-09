package de.kreuzwortraetsel.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SystemUpdate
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.kreuzwortraetsel.R
import de.kreuzwortraetsel.domain.model.CrosswordPuzzle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    var zuLoeschendesRaetsel by remember { mutableStateOf<CrosswordPuzzle?>(null) }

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
                    IconButton(
                        onClick = { viewModel.checkForUpdates() },
                        enabled = !state.isCheckingUpdate && !state.isDownloadingUpdate,
                    ) {
                        Icon(Icons.Filled.SystemUpdate, contentDescription = "Nach Updates suchen")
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
                onClick = { viewModel.generateNewPuzzle() },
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

    if (state.isDownloadingUpdate) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Update wird heruntergeladen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Die neue Version wird geladen: ${state.updateProgress} %")
                    LinearProgressIndicator(
                        progress = { state.updateProgress / 100f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Nach dem Download öffnet sich der Installationsdialog.")
                }
            },
            confirmButton = {},
        )
    } else {
        state.updateInfo?.let { info ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissUpdate() },
                title = { Text("Update verfügbar") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Version ${info.versionName} ist verfügbar.", fontWeight = FontWeight.Bold)
                        if (info.changes.isNotBlank()) Text(info.changes)
                        Text("Die APK wird heruntergeladen und anschließend von Android installiert.")
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.startUpdate() }) {
                        Text("Herunterladen & installieren")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissUpdate() }) { Text("Später") }
                },
            )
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
}

@Composable
private fun GespeichertesRaetsel(
    raetsel: CrosswordPuzzle,
    onWeiterspielen: () -> Unit,
    onLoeschen: () -> Unit,
) {
    val prozent = raetsel.completionPercent()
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
                Text(
                    text = erstellungsdatum(raetsel.createdAt),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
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
