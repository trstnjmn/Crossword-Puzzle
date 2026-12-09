package de.kreuzwortraetsel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DunklesSchema = darkColorScheme(
    primary = Color(0xFF90CAF9),
    onPrimary = Color(0xFF0B2A3A),
    primaryContainer = Color(0xFF1B4965),
    secondaryContainer = Color(0xFF2C4A3B),
    tertiary = Color(0xFFFFB74D),
)

private val HellesSchema = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E8FF),
    secondaryContainer = Color(0xFFE2F0D9),
    tertiary = Color(0xFFE65100),
)

@Composable
fun KreuzwortraetselTheme(
    dunkel: Boolean = isSystemInDarkTheme(),
    inhalt: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dunkel) DunklesSchema else HellesSchema,
        content = inhalt,
    )
}
