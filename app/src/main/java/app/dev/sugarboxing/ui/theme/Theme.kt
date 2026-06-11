package app.dev.sugarboxing.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = SugarBlack,
    onPrimary = Color.White,
    primaryContainer = SugarGoldSoft,
    onPrimaryContainer = SugarInk,
    secondary = SugarGray,
    tertiary = SugarGold,
    background = SugarCream,
    surface = SugarSurface,
    surfaceVariant = Color(0xFFECE4D5),
    onBackground = SugarInk,
    onSurface = SugarInk,
    onSurfaceVariant = SugarGray
)

@Composable
fun SugarBoxingTheme(
    darkTheme: Boolean = false,
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
