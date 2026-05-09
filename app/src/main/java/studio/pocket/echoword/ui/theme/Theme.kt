package studio.pocket.echoword.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF386A20),
    secondary = Color(0xFF55624C),
    tertiary = Color(0xFF386666),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9CD67D),
    secondary = Color(0xFFBDCBB0),
    tertiary = Color(0xFFA0D0D0),
)

@Composable
fun EchoWordTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        content = content,
    )
}
