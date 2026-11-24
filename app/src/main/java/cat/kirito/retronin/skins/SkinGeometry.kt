package cat.kirito.retronin.skins

import androidx.compose.ui.geometry.Rect
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.systems.GameSystem

/**
 * Geometria de la consola dibuixada: on va la imatge del joc i on van els
 * controls per defecte, calculat a partir de la mida real de la pantalla (px).
 */
data class SkinGeometry(
    val width: Float,
    val height: Float,
    val screen: Rect,          // on es dibuixa el joc (px)
    val portrait: Boolean,
    val density: Float,
) {
    /** Marge del marc negre al voltant de les pantalles. */
    val pad: Float get() = if (portrait) width * 0.028f else height * 0.035f

    /** Rectangle del joc normalitzat (0..1), per al viewport de LibretroDroid. */
    val normalizedScreen: android.graphics.RectF
        get() = android.graphics.RectF(
            screen.left / width, screen.top / height, screen.right / width, screen.bottom / height,
        )

    /** Cert si el punt (px) cau sobre el marc negre (per triar l'estil del botó d'avançar). */
    fun isOnHousing(x: Float, y: Float): Boolean =
        if (portrait) y < screen.top + screen.height / 2 else x > screen.left - pad && x < screen.right + pad

    fun defaultLayout(skin: ConsoleSkin? = null): PadLayout {
        val base = if (portrait) portraitLayout() else landscapeLayout()
        val tilt = skin?.abxyTilt ?: 0f
        if (tilt == 0f) return base
        // Inclina el rombe ABXY al voltant del seu centre (estil portàtil clàssic)
        val face = base.items.filter { it.control.isFaceButton }
        val cx = face.map { it.x * width }.average().toFloat()
        val cy = face.map { it.y * height }.average().toFloat()
        val a = Math.toRadians(tilt.toDouble())
        val c = kotlin.math.cos(a).toFloat(); val sn = kotlin.math.sin(a).toFloat()
        return PadLayout(base.items.map { item ->
            if (!item.control.isFaceButton) item else {
                val dx = item.x * width - cx; val dy = item.y * height - cy
                item.copy(x = (cx + dx * c - dy * sn) / width, y = (cy + dx * sn + dy * c) / height)
            }
        })
    }

    /** Crea un element amb la mida desitjada en px (amplada). */
    private fun item(c: PadControl, x: Float, y: Float, widthPx: Float) =
        PadItem(c, (x / width), (y / height), widthPx / (c.baseSizeDp * density))

    private fun portraitLayout(): PadLayout {
        val w = width
        val regionTop = screen.bottom + pad
        val regionH = height - regionTop
        val cy = regionTop + regionH * 0.43f
        val d = w * 0.128f                 // distància del rombe ABXY
        val btn = w * 0.152f               // diàmetre (amb marge per a l'ombra)
        val acx = w * 0.735f
        val gy = height - regionH * 0.1f   // fila de SELECT / START
        val gw = w * 0.36f
        val tabW = w * 0.085f
        val tabY = screen.top + screen.height * 0.62f + tabW * 3.1f / 2
        return PadLayout(
            listOf(
                item(PadControl.DPAD, w * 0.255f, cy, w * 0.385f),
                item(PadControl.X, acx, cy - d, btn),
                item(PadControl.Y, acx - d, cy, btn),
                item(PadControl.A, acx + d, cy, btn),
                item(PadControl.B, acx, cy + d, btn),
                item(PadControl.L, -w * 0.016f + tabW / 2, tabY, tabW),
                item(PadControl.R, w + w * 0.016f - tabW / 2, tabY, tabW),
                item(PadControl.SELECT, w / 2 - gw * 0.33f, gy, w * 0.082f),
                item(PadControl.MENU, w / 2, gy, w * 0.094f),
                item(PadControl.START, w / 2 + gw * 0.33f, gy, w * 0.082f),
                item(PadControl.FAST, w * 0.9f, screen.top / 2, w * 0.085f),
            )
        )
    }

    private fun landscapeLayout(): PadLayout {
        val h = height
        val side = screen.left - pad
        val lx = side / 2
        val rx = width - side / 2
        val cy = h * 0.56f
        val d = minOf(side * 0.24f, h * 0.15f)
        val btn = d * 1.17f
        val tabW = minOf(side * 0.14f, h * 0.085f)
        return PadLayout(
            listOf(
                item(PadControl.DPAD, lx, cy, minOf(side * 0.72f, h * 0.46f)),
                item(PadControl.X, rx, cy - d, btn),
                item(PadControl.Y, rx - d, cy, btn),
                item(PadControl.A, rx + d, cy, btn),
                item(PadControl.B, rx, cy + d, btn),
                item(PadControl.L, -tabW * 0.2f + tabW / 2, h * 0.2f, tabW),
                item(PadControl.R, width + tabW * 0.2f - tabW / 2, h * 0.2f, tabW),
                item(PadControl.SELECT, lx - side * 0.12f, h * 0.91f, btn * 0.55f),
                item(PadControl.MENU, lx + side * 0.12f, h * 0.91f, btn * 0.62f),
                item(PadControl.FAST, rx - side * 0.12f, h * 0.91f, btn * 0.6f),
                item(PadControl.START, rx + side * 0.12f, h * 0.91f, btn * 0.55f),
            )
        )
    }

    companion object {
        fun compute(
            width: Float, height: Float, density: Float,
            system: GameSystem = GameSystem.NDS, sideBySide: Boolean = false,
        ): SkinGeometry {
            val portrait = height >= width
            // Amb les pantalles costat a costat la imatge és el doble d'ampla
            val aspect = if (sideBySide) system.screenAspect * 4f else system.screenAspect

            val screen = if (portrait) {
                var w = width * (if (sideBySide) 0.94f else 0.82f)
                var h = w / aspect
                val maxH = height * 0.56f
                if (h > maxH) { h = maxH; w = h * aspect }
                val top = height * 0.075f
                Rect((width - w) / 2, top, (width + w) / 2, top + h)
            } else {
                var h = height * 0.93f
                var w = h * aspect
                val maxW = width * 0.56f
                if (w > maxW) { w = maxW; h = w / aspect }
                val top = (height - h) / 2
                Rect((width - w) / 2, top, (width + w) / 2, top + h)
            }
            return SkinGeometry(width, height, screen, portrait, density)
        }
    }
}
