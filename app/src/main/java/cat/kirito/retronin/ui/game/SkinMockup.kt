package cat.kirito.retronin.ui.game

import android.os.Build
import android.view.WindowManager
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.skins.ConsoleSkin
import cat.kirito.retronin.skins.SkinGeometry

/** Mida real de la pantalla del mòbil (en dp, amb la proporció exacta). */
@Composable
private fun rememberDeviceSizeDp(): Pair<Float, Float> {
    val context = LocalContext.current
    return remember {
        val dm = context.resources.displayMetrics
        var w = dm.widthPixels.toFloat(); var h = dm.heightPixels.toFloat()
        if (Build.VERSION.SDK_INT >= 30) {
            runCatching {
                val b = (context.getSystemService(WindowManager::class.java)).maximumWindowMetrics.bounds
                w = b.width().toFloat(); h = b.height().toFloat()
            }
        }
        val shortSide = minOf(w, h); val longSide = maxOf(w, h)
        (shortSide / dm.density) to (longSide / dm.density)
    }
}

/**
 * Miniatura del mòbil amb la skin aplicada. És exactament el mateix dibuix que
 * dins del joc: mateixa proporció de pantalla, mateixa geometria i la mateixa
 * distribució de botons (la desada per l'usuari, si n'hi ha).
 */
@Composable
fun SkinMockup(
    skin: ConsoleSkin,
    modifier: Modifier = Modifier,
    landscape: Boolean = false,
    deviceSizeDp: Pair<Float, Float>? = null,   // per a proves; per defecte, el mòbil real
) {
    val real = rememberDeviceSizeDp()
    val (shortDp, longDp) = deviceSizeDp ?: real
    val virtualW = if (landscape) longDp else shortDp
    val virtualH = if (landscape) shortDp else longDp
    val corner = if (landscape) 10.dp else 14.dp
    val context = LocalContext.current
    val settings = remember { SettingsRepository.get(context) }

    BoxWithConstraints(
        modifier
            .aspectRatio(virtualW / virtualH)
            .clip(RoundedCornerShape(corner))
            .background(Color.Black)
            .border(1.5.dp, Color(0x40FFFFFF), RoundedCornerShape(corner)),
    ) {
        val outer = LocalDensity.current
        val scale = maxWidth.value / virtualW
        CompositionLocalProvider(LocalDensity provides Density(outer.density * scale, outer.fontScale)) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val d = LocalDensity.current
                val wPx = with(d) { maxWidth.toPx() }
                val hPx = with(d) { maxHeight.toPx() }
                val sideBySide = settings.settings.value.let {
                    (if (landscape) it.landscapeScreens else it.portraitScreens) == "left-right"
                }
                val geometry = remember(wPx, hPx, sideBySide) { SkinGeometry.compute(wPx, hPx, d.density, sideBySide = sideBySide) }
                val layout = remember(geometry, skin.id) {
                    val key = "v3_" + (if (landscape) "landscape" else "portrait") + if (sideBySide) "_lr" else ""
                    PadLayout.fromJson(settings.loadPadLayout(key), geometry.defaultLayout(skin))
                }

                FakeGameScreens(geometry)
                ConsoleBody(skin, geometry, layout)
                GamePadOverlay(
                    layout = layout, skin = skin, opacity = settings.settings.value.padOpacity, haptics = false,
                    fastForwardOn = false, listener = null, geometry = geometry,
                )
            }
        }
    }
}

/** Pantalles de mostra per a la previsualització (un paisatge i un menú). */
@Composable
private fun FakeGameScreens(g: SkinGeometry) {
    Canvas(Modifier.fillMaxSize()) {
        val s = g.screen
        val half = s.height / 2
        clipRect(s.left, s.top, s.right, s.bottom) {
            drawRect(
                Brush.verticalGradient(listOf(Color(0xFF6EC6FF), Color(0xFFBFE9FF)), s.top, s.top + half),
                Offset(s.left, s.top), Size(s.width, half),
            )
            drawCircle(Color(0xFF7BC67B), s.width * 0.35f, Offset(s.left + s.width * 0.25f, s.top + half * 1.05f))
            drawCircle(Color(0xFF5FAF6A), s.width * 0.4f, Offset(s.left + s.width * 0.8f, s.top + half * 1.15f))
            drawRect(Color(0xFFD9B77E), Offset(s.left, s.top + half * 0.82f), Size(s.width, half * 0.18f))
            drawRect(Color(0xFF2E8B57), Offset(s.left, s.top + half), Size(s.width, half))
            val cell = s.width / 5
            for (r in 0..2) for (c in 0..1) {
                drawRoundRect(
                    Color(0x55FFFFFF),
                    Offset(s.left + cell * (0.7f + c * 2.1f), s.top + half + half * (0.12f + r * 0.29f)),
                    Size(cell * 1.6f, half * 0.22f),
                    CornerRadius(cell * 0.15f),
                )
            }
        }
    }
}
