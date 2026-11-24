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

val Ink = Color(0xFF07080F)
val Panel = Color(0xFF12141F)
val PanelHigh = Color(0xFF1B1E2E)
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
        outline = Color(0xFF2E3248),
        outlineVariant = Color(0xFF23263A),
    )
    MaterialTheme(colorScheme = colors, typography = AppTypography) {
        // Surface: garanteix que tot el text tingui el color correcte sobre el fons fosc
        androidx.compose.material3.Surface(color = Ink, contentColor = colors.onBackground, content = content)
    }
}

/**
 * Fons arcade de tota l'app: negre blavós, dues resplendors de neó (el color
 * principal i rosa), una graella de perspectiva a baix i línies d'escaneig molt fines.
 */
@Composable
fun ArcadeBackground(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val accent = androidx.compose.material3.MaterialTheme.colorScheme.primary
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRect(Ink)
        drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(accent.copy(alpha = 0.16f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(w * 0.1f, h * 0.02f), radius = w * 0.95f,
            ),
            radius = w * 0.95f, center = androidx.compose.ui.geometry.Offset(w * 0.1f, h * 0.02f),
        )
        drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(Pink.copy(alpha = 0.11f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(w * 0.95f, h * 0.62f), radius = w * 0.9f,
            ),
            radius = w * 0.9f, center = androidx.compose.ui.geometry.Offset(w * 0.95f, h * 0.62f),
        )
        // graella de perspectiva (estil sintetitzador dels 80)
        val horizon = h * 0.72f
        val grid = accent.copy(alpha = 0.07f)
        var y = horizon; var step = h * 0.012f
        while (y < h) { drawLine(grid, androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), 1.5f); step *= 1.28f; y += step }
        val cx = w / 2
        for (i in -12..12) {
            drawLine(grid, androidx.compose.ui.geometry.Offset(cx + i * w * 0.05f, horizon), androidx.compose.ui.geometry.Offset(cx + i * w * 0.32f, h), 1.5f)
        }
        // esvaïment de la graella cap amunt
        drawRect(
            androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Ink, Color.Transparent), horizon - 2f, horizon + h * 0.12f),
            topLeft = androidx.compose.ui.geometry.Offset(0f, horizon - 2f), size = androidx.compose.ui.geometry.Size(w, h * 0.12f),
        )
        // línies d'escaneig
        val scan = Color.White.copy(alpha = 0.018f)
        var sy = 0f
        while (sy < h) { drawLine(scan, androidx.compose.ui.geometry.Offset(0f, sy), androidx.compose.ui.geometry.Offset(w, sy), 1f); sy += 6f }
    }
}
