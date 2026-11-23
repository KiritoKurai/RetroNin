package cat.kirito.retronin.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.skins.ConsoleSkin
import cat.kirito.retronin.skins.SkinGeometry

/**
 * Miniatura d'un mòbil amb la skin aplicada. Fa servir exactament el mateix
 * dibuix que dins del joc, renderitzat a una "pantalla virtual" i escalat.
 */
@Composable
fun SkinMockup(skin: ConsoleSkin, modifier: Modifier = Modifier, landscape: Boolean = false) {
    val phoneAspect = if (landscape) 2.17f else 1f / 2.17f
    BoxWithConstraints(
        modifier
            .aspectRatio(phoneAspect)
            .clip(RoundedCornerShape(if (landscape) 10.dp else 14.dp))
            .background(Color.Black)
            .border(2.dp, Color(0xFF3A3D48), RoundedCornerShape(if (landscape) 10.dp else 14.dp)),
    ) {
        val virtualWidthDp = if (landscape) 880f else 405f
        val outer = LocalDensity.current
        val scale = maxWidth.value / virtualWidthDp
        CompositionLocalProvider(LocalDensity provides Density(outer.density * scale, outer.fontScale)) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val d = LocalDensity.current
                val wPx = with(d) { maxWidth.toPx() }
                val hPx = with(d) { maxHeight.toPx() }
                val geometry = remember(wPx, hPx) { SkinGeometry.compute(wPx, hPx, d.density) }
                val layout = remember(geometry) { geometry.defaultLayout() }

                FakeGameScreens(geometry)
                ConsoleBody(skin, geometry, layout)
                GamePadOverlay(
                    layout = layout, skin = skin, opacity = 1f, haptics = false,
                    fastForwardOn = false, listener = null, geometry = geometry,
                )
            }
        }
    }
}

/** Pantalles de mostra per a la previsualització (un petit paisatge i un menú). */
@Composable
private fun FakeGameScreens(g: SkinGeometry) {
    Canvas(Modifier.fillMaxSize()) {
        val s = g.screen
        val half = s.height / 2
        // Pantalla de dalt: cel, muntanyes i terra
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF6EC6FF), Color(0xFFBFE9FF)), s.top, s.top + half),
            Offset(s.left, s.top), Size(s.width, half),
        )
        drawCircle(Color(0xFF7BC67B), s.width * 0.35f, Offset(s.left + s.width * 0.25f, s.top + half * 1.05f))
        drawCircle(Color(0xFF5FAF6A), s.width * 0.4f, Offset(s.left + s.width * 0.8f, s.top + half * 1.15f))
        drawRect(Color(0xFFD9B77E), Offset(s.left, s.top + half * 0.82f), Size(s.width, half * 0.18f))
        // Pantalla de baix: menú
        drawRect(Color(0xFF2E8B57), Offset(s.left, s.top + half), Size(s.width, half))
        val cell = s.width / 5
        for (r in 0..2) for (c in 0..1) {
            drawRoundRect(
                Color(0x55FFFFFF),
                Offset(s.left + cell * (0.7f + c * 2.1f), s.top + half + half * (0.12f + r * 0.29f)),
                Size(cell * 1.6f, half * 0.22f),
                androidx.compose.ui.geometry.CornerRadius(cell * 0.15f),
            )
        }
    }
}
