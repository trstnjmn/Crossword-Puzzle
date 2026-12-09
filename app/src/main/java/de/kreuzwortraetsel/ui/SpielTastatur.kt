package de.kreuzwortraetsel.ui

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import de.kreuzwortraetsel.domain.model.Spielmodus

private val Tastaturzeilen = listOf("QWERTZUIOP", "ASDFGHJKL", "YXCVBNM")
internal const val ANKER = " "

/** Hardware-Tastatur: Buchstaben, Rücktaste und Enter für alle Spielmodi. */
internal fun Modifier.spielTastenEingabe(viewModel: CrosswordViewModel): Modifier =
    onPreviewKeyEvent { ereignis ->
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
    }

/** Unsichtbares Textfeld, das die Android-Standardtastatur (IME) öffnet. */
@Composable
internal fun SystemtastaturEingabe(viewModel: CrosswordViewModel, anfrage: Long) {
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

/** Eingebaute deutsche Bildschirmtastatur (QWERTZ, A–Z und Rücktaste). */
@Composable
internal fun Tastatur(viewModel: CrosswordViewModel, zeigeBestaetigen: Boolean = true) {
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
                    if (zeigeBestaetigen) {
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
                shape = RoundedCornerShape(5.dp),
            )
            .clickable(onClickLabel = beschreibung, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        inhalt()
    }
}

/** Schlanke Kopfzeile für die neuen Spielmodi mit Zurück, Hinweisen und Einstellungen. */
@Composable
internal fun SpielStatuszeile(state: CrosswordUiState, viewModel: CrosswordViewModel, titel: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = titel,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (state.isSaving) "Speichert …" else "Gespeichert",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { viewModel.goHome() }) {
            Text("Zurück", style = MaterialTheme.typography.labelSmall)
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

/** Glückwunsch-Dialog für alle Spielmodi. */
@Composable
internal fun LoesungsDialog(state: CrosswordUiState, viewModel: CrosswordViewModel) {
    if (!state.showCompletionDialog) return
    val titel = when (state.puzzle?.mode) {
        Spielmodus.ZAHLENRAETSEL -> "Glückwunsch! Code geknackt!"
        Spielmodus.BUCHSTABENSALAT -> "Glückwunsch! Alle Wörter gefunden!"
        else -> "Glückwunsch! Rätsel gelöst!"
    }
    val text = when (state.puzzle?.mode) {
        Spielmodus.BUCHSTABENSALAT -> "Du hast alle versteckten Wörter verbunden."
        else -> "Du hast alle Wörter gefunden."
    }
    AlertDialog(
        onDismissRequest = { viewModel.dismissCompletionDialog() },
        title = { Text(titel, fontWeight = FontWeight.Bold) },
        text = { Text("$text Hinweise verwendet: ${state.puzzle?.hintsUsed ?: 0}") },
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

/** Farbiger Hinweis-/Fehlertext unter der Statuszeile. */
@Composable
internal fun Meldungszeile(text: String?) {
    if (text != null) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

