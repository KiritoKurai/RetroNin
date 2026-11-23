package cat.kirito.retronin.skins

import androidx.compose.ui.geometry.Rect
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.systems.GameSystem

/**
 * Calcula on va la imatge del joc i on van els controls per defecte,
 * a partir de la mida real de la pantalla (en px) i la densitat.
 */
data class SkinGeometry(
    val width: Float,
    val height: Float,
    val screen: Rect,          // on es dibuixa el joc (px)
    val portrait: Boolean,
    val buttonScale: Float,    // escala per defecte dels botons
) {
    /** Rectangle del joc normalitzat (0..1), per al viewport de LibretroDroid. */
    val normalizedScreen: android.graphics.RectF
        get() = android.graphics.RectF(
            screen.left / width, screen.top / height, screen.right / width, screen.bottom / height,
        )

    fun defaultLayout(density: Float): PadLayout =
        if (portrait) portraitLayout(density) else landscapeLayout(density)

    private fun item(c: PadControl, xPx: Float, yPx: Float, scale: Float = buttonScale) =
        PadItem(c, (xPx / width).coerceIn(0f, 1f), (yPx / height).coerceIn(0f, 1f), scale)

    private fun portraitLayout(density: Float): PadLayout {
        val regionTop = screen.bottom
        val regionH = height - regionTop
        val cy = regionTop + regionH * 0.46f
        val face = PadControl.A.baseSizeDp * density * buttonScale
        val d = face * 0.95f                                    // separació del rombe ABXY
        val abxyX = width * 0.76f
        val bottomY = height - regionH * 0.11f
        return PadLayout(
            listOf(
                item(PadControl.DPAD, width * 0.25f, cy, buttonScale * 1.05f),
                item(PadControl.A, abxyX + d, cy),
                item(PadControl.B, abxyX, cy + d),
                item(PadControl.X, abxyX, cy - d),
                item(PadControl.Y, abxyX - d, cy),
                item(PadControl.L, width * 0.035f, screen.bottom - screen.height * 0.12f),
                item(PadControl.R, width * 0.965f, screen.bottom - screen.height * 0.12f),
                item(PadControl.SELECT, width * 0.37f, bottomY, buttonScale * 0.9f),
                item(PadControl.START, width * 0.63f, bottomY, buttonScale * 0.9f),
                item(PadControl.MENU, width * 0.5f, bottomY),
                item(PadControl.FAST, width * 0.5f, regionTop + regionH * 0.2f),
            )
        )
    }

    private fun landscapeLayout(density: Float): PadLayout {
        val sideW = screen.left
        val lx = sideW / 2
        val rx = width - sideW / 2
        val cy = height * 0.58f
        val face = PadControl.A.baseSizeDp * density * buttonScale
        val d = face * 0.95f
        return PadLayout(
            listOf(
                item(PadControl.DPAD, lx, cy, buttonScale * 1.05f),
                item(PadControl.A, rx + d, cy),
                item(PadControl.B, rx, cy + d),
                item(PadControl.X, rx, cy - d),
                item(PadControl.Y, rx - d, cy),
                item(PadControl.L, lx, height * 0.1f),
                item(PadControl.R, rx, height * 0.1f),
                item(PadControl.SELECT, lx - face * 0.6f, height * 0.92f, buttonScale * 0.9f),
                item(PadControl.START, rx + face * 0.6f, height * 0.92f, buttonScale * 0.9f),
                item(PadControl.MENU, lx + face * 0.9f, height * 0.92f),
                item(PadControl.FAST, rx - face * 0.9f, height * 0.92f),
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
                val margin = width * 0.03f
                var w = width - margin * 2
                var h = w / aspect
                val maxH = height * 0.62f
                if (h > maxH) { h = maxH; w = h * aspect }
                val top = height * 0.035f
                Rect((width - w) / 2, top, (width + w) / 2, top + h)
            } else {
                var h = height * 0.94f
                var w = h * aspect
                val maxW = width * 0.56f
                if (w > maxW) { w = maxW; h = w / aspect }
                val top = (height - h) / 2
                Rect((width - w) / 2, top, (width + w) / 2, top + h)
            }

            val dpWidth = (if (portrait) width else screen.left) / density
            val scale = if (portrait) (dpWidth / 400f).coerceIn(0.85f, 1.35f)
            else (dpWidth / 260f).coerceIn(0.75f, 1.3f)
            return SkinGeometry(width, height, screen, portrait, scale)
        }
    }
}
