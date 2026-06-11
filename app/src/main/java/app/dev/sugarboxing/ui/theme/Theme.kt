package app.dev.sugarboxing.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkSportsColorScheme = darkColorScheme(
    primary = SugarAccent,
    onPrimary = SugarText,
    primaryContainer = Color(0xFF4A121A),
    onPrimaryContainer = SugarText,
    secondary = SugarSubText,
    onSecondary = SugarBackground,
    secondaryContainer = SugarDivider,
    onSecondaryContainer = SugarText,
    tertiary = SugarPerformance,
    onTertiary = SugarBackground,
    background = SugarBackground,
    onBackground = SugarText,
    surface = SugarPanel,
    onSurface = SugarText,
    surfaceVariant = SugarDivider,
    onSurfaceVariant = SugarSubText,
    outline = SugarDivider,
    error = SugarChartDanger,
    onError = SugarText
)

@Composable
fun SugarBoxingTheme(
    darkTheme: Boolean = false,
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = DarkSportsColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
