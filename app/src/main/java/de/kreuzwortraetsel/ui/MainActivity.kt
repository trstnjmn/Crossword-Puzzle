package de.kreuzwortraetsel.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.kreuzwortraetsel.ui.theme.KreuzwortraetselTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: CrosswordViewModel = viewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val dunkel = when (state.dunkelModus) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            KreuzwortraetselTheme(dunkel = dunkel) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    BackHandler(enabled = state.screen != CrosswordUiState.Screen.HOME) {
                        viewModel.goHome()
                    }
                    when (state.screen) {
                        CrosswordUiState.Screen.HOME -> HomeScreen(state = state, viewModel = viewModel)
                        CrosswordUiState.Screen.GAME -> GameScreen(state = state, viewModel = viewModel)
                        CrosswordUiState.Screen.SETTINGS -> SettingsScreen(state = state, viewModel = viewModel)
                    }
                    UpdateDialoge(state = state, viewModel = viewModel)
                    ErfolgDialog(state = state, viewModel = viewModel)
                }
            }
        }
    }
}
