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
                val mode = settings.settings.value.let { if (landscape) it.landscapeScreens else it.portraitScreens }
                val geometry = remember(wPx, hPx, mode) { SkinGeometry.compute(wPx, hPx, d.density, screenLayout = mode) }
                val layout = remember(geometry, skin.id) {
                    val key = PadLayout.storageKey(!landscape, mode)
                    PadLayout.fromJson(settings.loadPadLayout(key), geometry.defaultLayout(skin))
                }

                FakeGameScreens(geometry, mode)
                ConsoleBody(skin, geometry, layout)
                GamePadOverlay(
                    layout = layout, skin = skin, opacity = settings.settings.value.padOpacity, haptics = false,
                    fastForwardOn = false, listener = null, geometry = geometry,
                )
            }
        }
    }
}

/** Pantalles de mostra per a la previsualització, amb la mateixa disposició que el joc. */
@Composable
private fun FakeGameScreens(g: SkinGeometry, mode: String) {
    Canvas(Modifier.fillMaxSize()) {
        val s = g.screen
        // Rectangles de la pantalla de dalt i la de baix segons la disposició
        val (top, bottom, extra) = when (mode) {
            "left-right" -> Triple(
                androidx.compose.ui.geometry.Rect(s.left, s.top, s.left + s.width / 2, s.bottom),
                androidx.compose.ui.geometry.Rect(s.left + s.width / 2, s.top, s.right, s.bottom), null,
            )
            "hybrid-top" -> {
                val bigW = s.width * 2f / 3f
                Triple(
                    androidx.compose.ui.geometry.Rect(s.left, s.top, s.left + bigW, s.bottom),
                    androidx.compose.ui.geometry.Rect(s.left + bigW, s.top + s.height / 2, s.right, s.bottom),
                    androidx.compose.ui.geometry.Rect(s.left + bigW, s.top, s.right, s.top + s.height / 2),
                )
            }
            else -> Triple(
                androidx.compose.ui.geometry.Rect(s.left, s.top, s.right, s.top + s.height / 2),
                androidx.compose.ui.geometry.Rect(s.left, s.top + s.height / 2, s.right, s.bottom), null,
            )
        }
        listOfNotNull(top, extra).forEach { r ->
            clipRect(r.left, r.top, r.right, r.bottom) {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF6EC6FF), Color(0xFFBFE9FF)), r.top, r.bottom), r.topLeft, r.size)
                drawCircle(Color(0xFF7BC67B), r.width * 0.35f, Offset(r.left + r.width * 0.25f, r.top + r.height * 1.05f))
                drawCircle(Color(0xFF5FAF6A), r.width * 0.4f, Offset(r.left + r.width * 0.8f, r.top + r.height * 1.15f))
                drawRect(Color(0xFFD9B77E), Offset(r.left, r.top + r.height * 0.82f), Size(r.width, r.height * 0.18f))
            }
        }
        clipRect(bottom.left, bottom.top, bottom.right, bottom.bottom) {
            drawRect(Color(0xFF2E8B57), bottom.topLeft, bottom.size)
            val cell = bottom.width / 5
            for (r in 0..2) for (c in 0..1) {
                drawRoundRect(
                    Color(0x55FFFFFF),
                    Offset(bottom.left + cell * (0.7f + c * 2.1f), bottom.top + bottom.height * (0.12f + r * 0.29f)),
                    Size(cell * 1.6f, bottom.height * 0.22f),
                    CornerRadius(cell * 0.15f),
                )
            }
        }
    }
}
