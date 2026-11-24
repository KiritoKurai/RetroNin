package cat.kirito.retronin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.SettingsRepository

val Ink = Color(0xFF07080F)
val Panel = Color(0xFF12141F)
val PanelHigh = Color(0xFF1B1E2E)
val Cyan = Color(0xFF2DE2E6)
val Pink = Color(0xFFFF3D6E)

/**
 * Colors principals que l'usuari pot triar a Ajustos → Aparença. [gradient] són els
 * colors dels degradats (botons, vores, resplendors); [onGradient], el text a sobre.
 */
data class Accent(
    val id: String, val name: String, val color: Color,
    val gradient: List<Color> = listOf(color, Pink),
    val onGradient: Color = Ink,
)

/** Neó: magenta → lila → blau (el color per defecte de l'app). */
val NeonGradient = listOf(Color(0xFFFF1FD2), Color(0xFFA21CF0), Color(0xFF2E1BFF))

val Accents = listOf(
    Accent("neo", "Neó", Color(0xFFC95BFF), NeonGradient, Color.White),
    Accent("posta", "Posta de sol", Color(0xFFFF7A59), listOf(Color(0xFFFF8A3D), Color(0xFFFF3D7F), Color(0xFF8A2BE2)), Color.White),
    Accent("ocea", "Oceà", Color(0xFF2EC5FF), listOf(Color(0xFF00E5D4), Color(0xFF00A6FB), Color(0xFF3A3FE0)), Color.White),
    Accent("aurora", "Aurora", Color(0xFF7CF5D0), listOf(Color(0xFF1DE9B6), Color(0xFF7C4DFF), Color(0xFFFF4FA3)), Color.White),
    Accent("toxic", "Tòxic", Color(0xFFB4FF4D), listOf(Color(0xFFC6FF3D), Color(0xFF2EE59D), Color(0xFF00897B)), Ink),
    Accent("brasa", "Brasa", Color(0xFFFF9F43), listOf(Color(0xFFFFD23F), Color(0xFFFF6B2C), Color(0xFFD7263D)), Ink),
    Accent("sucre", "Cotó de sucre", Color(0xFFE6B3FF), listOf(Color(0xFFFFB3E6), Color(0xFFC7A6FF), Color(0xFF9AD8FF)), Ink),
    Accent("menta", "Menta", Color(0xFF7EE0C3), listOf(Color(0xFF7EE0C3), Color(0xFF2DE2E6)), Ink),
    Accent("cian", "Cian", Cyan),
    Accent("vermell", "Vermell", Color(0xFFFF5A5F)),
)

fun accentOf(id: String) = Accents.firstOrNull { it.id == id } ?: Accents.first()
fun accentColor(id: String) = accentOf(id).color

/** Accent actual (degradat inclòs) per a qualsevol pantalla. */
val LocalAccent = androidx.compose.runtime.staticCompositionLocalOf { Accents.first() }

/** Degradat del color principal (horitzontal, per a botons i vores). */
@Composable
fun accentBrush(): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.Brush.horizontalGradient(LocalAccent.current.gradient)

@Composable
fun RetroNinTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository.get(context) }
    val settings by repo.settings.collectAsState()
    val accentDef = accentOf(settings.accent)
    val accent = accentDef.color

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
        androidx.compose.runtime.CompositionLocalProvider(LocalAccent provides accentDef) {
            androidx.compose.material3.Surface(color = Ink, contentColor = colors.onBackground, content = content)
        }
    }
}

/**
 * Fons arcade de tota l'app: negre blavós, dues resplendors de neó (el color
 * principal i rosa), una graella de perspectiva a baix i línies d'escaneig molt fines.
 */
@Composable
fun ArcadeBackground(modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) {
    val accent = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val grad = LocalAccent.current.gradient
    val glowA = grad.first(); val glowB = grad.last()
    androidx.compose.foundation.Canvas(modifier) {
        val w = size.width; val h = size.height
        drawRect(Ink)
        drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(glowA.copy(alpha = 0.20f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(w * 0.1f, h * 0.02f), radius = w * 0.95f,
            ),
            radius = w * 0.95f, center = androidx.compose.ui.geometry.Offset(w * 0.1f, h * 0.02f),
        )
        drawCircle(
            androidx.compose.ui.graphics.Brush.radialGradient(
                listOf(glowB.copy(alpha = 0.16f), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(w * 0.95f, h * 0.62f), radius = w * 0.9f,
            ),
            radius = w * 0.9f, center = androidx.compose.ui.geometry.Offset(w * 0.95f, h * 0.62f),
        )
        // trama de punts (semitò) que s'apaga cap al centre, com un cartell de neó
        val step0 = 13.dp.toPx()
        var py = step0 / 2
        while (py < h * 0.42f) {
            var px = step0 / 2
            val row = ((py / step0).toInt() % 2) * step0 / 2
            while (px < w) {
                val dx = (px + row) / w; val dy = py / (h * 0.42f)
                val k = (1f - kotlin.math.sqrt(dx * dx * 0.6f + dy * dy)).coerceIn(0f, 1f)
                if (k > 0.05f) drawCircle(glowA.copy(alpha = 0.10f * k), step0 * 0.32f * (0.4f + k * 0.6f),
                    androidx.compose.ui.geometry.Offset(px + row, py))
                px += step0
            }
            py += step0
        }
        // graella de perspectiva (estil sintetitzador dels 80): s'esvaeix cap a l'horitzó
        val horizon = h * 0.72f
        var y = horizon; var step = h * 0.012f
        while (y < h) {
            val k = ((y - horizon) / (h - horizon)).coerceIn(0f, 1f)
            drawLine(accent.copy(alpha = 0.08f * k), androidx.compose.ui.geometry.Offset(0f, y), androidx.compose.ui.geometry.Offset(w, y), 1.5f)
            step *= 1.28f; y += step
        }
        val cx = w / 2
        val fade = androidx.compose.ui.graphics.Brush.verticalGradient(
            listOf(Color.Transparent, accent.copy(alpha = 0.08f)), startY = horizon, endY = h,
        )
        for (i in -12..12) {
            drawLine(fade, androidx.compose.ui.geometry.Offset(cx + i * w * 0.05f, horizon), androidx.compose.ui.geometry.Offset(cx + i * w * 0.32f, h), 1.5f)
        }
        // línies d'escaneig
        val scan = Color.White.copy(alpha = 0.018f)
        var sy = 0f
        while (sy < h) { drawLine(scan, androidx.compose.ui.geometry.Offset(0f, sy), androidx.compose.ui.geometry.Offset(w, sy), 1f); sy += 6f }
    }
}
