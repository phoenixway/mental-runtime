package ua.mentalruntime.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val AccentLight = Color(0xFFE4CEFF)
internal val AccentMiddle = Color(0xFFC48AFF)
internal val AccentDeep = Color(0xFF9161E8)
internal val AccentInk = Color(0xFF21102E)

private val Dark = darkColorScheme(
    primary = Color(0xFFD6B4FF), onPrimary = AccentInk,
    primaryContainer = Color(0xFF352846), onPrimaryContainer = Color(0xFFEBD8FF),
    secondary = Color(0xFFCAB4E8), background = Color(0xFF121119),
    onBackground = Color(0xFFF5F1FA), surface = Color(0xFF191821),
    onSurface = Color(0xFFF5F1FA), surfaceVariant = Color(0xFF242230),
    onSurfaceVariant = Color(0xFFC8C1D3), outline = Color(0xFF82788E),
    outlineVariant = Color(0xFF40394D), error = Color(0xFFFFB4AB)
)
private val Light = lightColorScheme(
    primary = Color(0xFF713AB3), onPrimary = Color.White,
    primaryContainer = Color(0xFFEBD9FF), onPrimaryContainer = Color(0xFF311450),
    background = Color(0xFFF9F6FC), onBackground = Color(0xFF221C2B),
    surface = Color(0xFFFFFBFF), onSurface = Color(0xFF221C2B),
    surfaceVariant = Color(0xFFF0E9F5), onSurfaceVariant = Color(0xFF584F63),
    outline = Color(0xFF82758E), outlineVariant = Color(0xFFD8CDDF)
)

@Composable internal fun MentalRuntimeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
