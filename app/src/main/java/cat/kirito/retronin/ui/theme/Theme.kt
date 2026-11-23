package cat.kirito.retronin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import cat.kirito.retronin.data.SettingsRepository

val Ink = Color(0xFF0D0F14)
val Panel = Color(0xFF171A21)
val PanelHigh = Color(0xFF20242E)
val Cyan = Color(0xFF2DE2E6)
val Pink = Color(0xFFFF3D6E)

/** Colors principals que l'usuari pot triar a Ajustos → Aparença. */
data class Accent(val id: String, val name: String, val color: Color)

val Accents = listOf(
    Accent("menta", "Menta", Color(0xFF7EE0C3)),
    Accent("cian", "Cian", Cyan),
    Accent("sakura", "Sakura", Color(0xFFFF8FB1)),
    Accent("lila", "Lila", Color(0xFFB69CFF)),
    Accent("taronja", "Taronja", Color(0xFFFF9F4A)),
    Accent("or", "Or", Color(0xFFE6C15A)),
    Accent("vermell", "Vermell", Color(0xFFFF5A5F)),
)

fun accentColor(id: String) = (Accents.firstOrNull { it.id == id } ?: Accents.first()).color

@Composable
fun RetroNinTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository.get(context) }
    val settings by repo.settings.collectAsState()
    val accent = accentColor(settings.accent)

    val colors = darkColorScheme(
        primary = accent,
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
        surfaceContainerHighest = PanelHigh,
        secondaryContainer = accent.copy(alpha = 0.22f),
        onSecondaryContainer = accent,
        outline = Color(0xFF3A3E4E),
    )
    MaterialTheme(colorScheme = colors, typography = AppTypography) {
        // Surface: garanteix que tot el text tingui el color correcte sobre el fons fosc
        androidx.compose.material3.Surface(color = Ink, contentColor = colors.onBackground, content = content)
    }
}
