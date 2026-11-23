package cat.kirito.retronin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF0E0F14)
val Panel = Color(0xFF171922)
val PanelHigh = Color(0xFF20232F)
val Cyan = Color(0xFF2DE2E6)
val Pink = Color(0xFFFF3D6E)

private val colors = darkColorScheme(
    primary = Cyan,
    onPrimary = Ink,
    secondary = Pink,
    onSecondary = Color.White,
    background = Ink,
    onBackground = Color(0xFFE9EAF0),
    surface = Panel,
    onSurface = Color(0xFFE9EAF0),
    surfaceVariant = PanelHigh,
    onSurfaceVariant = Color(0xFF9EA2B3),
    surfaceContainer = Panel,
    surfaceContainerHigh = PanelHigh,
    outline = Color(0xFF3A3E4E),
)

@Composable
fun RetroNinTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
