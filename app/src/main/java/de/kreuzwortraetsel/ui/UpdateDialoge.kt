package de.kreuzwortraetsel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Update-Dialoge liegen auf App-Ebene und erscheinen auf jeder Seite. */
@Composable
fun UpdateDialoge(state: CrosswordUiState, viewModel: CrosswordViewModel) {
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
}

/** Belohnung bei einem neu freigeschalteten Erfolg. */
@Composable
fun ErfolgDialog(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    state.neuerErfolg?.let { erfolg ->
        AlertDialog(
            onDismissRequest = { viewModel.clearNeuerErfolg() },
            title = { Text("Erfolg freigeschaltet!", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(erfolg.titel, fontWeight = FontWeight.Bold)
                    Text(erfolg.beschreibung)
                    Text("Belohnung: +${erfolg.punkte} Punkte")
                    Text("Gesamtpunkte: ${state.punkte}")
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearNeuerErfolg() }) { Text("Super!") }
            },
        )
    }
}
