package cat.kirito.retronin.skins

import androidx.compose.ui.geometry.Rect
import cat.kirito.retronin.emu.MelonDs
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.input.PadLayout
import kotlin.math.max
import kotlin.math.min

/**
 * Geometria de la consola dibuixada: on va la imatge del joc i on van els
 * controls per defecte, calculat a partir de la mida real de la pantalla (px).
 * Prioritat: que la imatge del joc sigui tan gran com es pugui.
 */
data class SkinGeometry(
    val width: Float,
    val height: Float,
    val screen: Rect,          // on es dibuixa el joc (px)
    val portrait: Boolean,
    val density: Float,
    val mode: String = "top-bottom",
) {
    /**
     * En la disposició híbrida el nucli mostra la pantalla de dalt dues vegades (gran i
     * petita). Tapem la petita amb el marc i hi posem un panell decoratiu.
     */
    val deadZone: Rect?
        get() = if (mode == "hybrid-top") Rect(
            screen.left + screen.width * 2f / 3f, screen.top, screen.right, screen.top + screen.height / 2f,
        ) else null

    /** Marge del marc negre al voltant de les pantalles. */
    val pad: Float get() = if (portrait) width * 0.022f else height * 0.03f

    /** Rectangle del joc normalitzat (0..1), per al viewport de LibretroDroid. */
    val normalizedScreen: android.graphics.RectF
        get() = android.graphics.RectF(
            screen.left / width, screen.top / height, screen.right / width, screen.bottom / height,
        )

    /** Cert si el punt (px) cau sobre el marc negre (per triar l'estil del botó d'avançar). */
    fun isOnHousing(x: Float, y: Float): Boolean =
        if (portrait) y < screen.bottom else x > screen.left - pad && x < screen.right + pad && y < screen.bottom


    fun defaultLayout(skin: ConsoleSkin? = null): PadLayout {
        val pills = skin?.pillStyle == PillStyle.PILLS
        val base = if (portrait) portraitLayout(pills) else landscapeLayout(pills)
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
    private fun item(c: PadControl, x: Float, y: Float, widthPx: Float, aspect: Float? = null) =
        PadItem(c, x / width, y / height, widthPx / (c.baseSizeDp * density), aspect = aspect)

    private fun portraitLayout(pills: Boolean): PadLayout {
        val w = width
        val dp = density
        val regionTop = screen.bottom + pad
        val regionH = height - regionTop

        // Pestanyes L / R: amples, a les cantonades superiors de la zona de controls
        val tabW = w * 0.22f
        val tabH = tabW * 0.32f
        val tabY = regionTop + max(10 * dp, regionH * 0.03f) + tabH / 2

        // amb càpsules, el nom va a sota: cal deixar-hi lloc
        val bottomY = height - if (pills) max(regionH * 0.17f, 46 * dp) else max(regionH * 0.09f, 24 * dp)
        val top = tabY + tabH / 2
        val bottom = bottomY - 22 * dp
        val avail = bottom - top
        val cy = (top + bottom) / 2
        val dpadSize = min(w * 0.37f, avail * 0.95f)
        val d = min(w * 0.125f, avail * 0.31f)
        val btn = d * 1.2f
        val acx = w * 0.74f
        val gw = w * 0.36f

        return PadLayout(
            listOf(
                item(PadControl.DPAD, w * 0.255f, cy, dpadSize),
                item(PadControl.X, acx, cy - d, btn),
                item(PadControl.Y, acx - d, cy, btn),
                item(PadControl.A, acx + d, cy, btn),
                item(PadControl.B, acx, cy + d, btn),
                item(PadControl.L, w * 0.15f, tabY, tabW, aspect = 0.32f),
                item(PadControl.R, w * 0.85f, tabY, tabW, aspect = 0.32f),
                item(PadControl.SELECT, w / 2 - gw * 0.33f, bottomY, w * 0.08f),
                item(PadControl.MENU, w / 2, bottomY, w * 0.092f),
                item(PadControl.START, w / 2 + gw * 0.33f, bottomY, w * 0.08f),
                // a la cantonada de la pantalla, semitransparent
                item(PadControl.FAST, screen.right - w * 0.065f, screen.top + w * 0.065f, w * 0.085f),
            )
        )
    }

    private fun landscapeLayout(pills: Boolean): PadLayout {
        deadZone?.let { return hybridLayout(it, pills) }
        val h = height
        val side = screen.left - pad
        val lx = side / 2
        val rx = width - side / 2
        val cy = h * 0.56f
        val d = min(side * 0.24f, h * 0.14f)
        val btn = d * 1.2f
        val tabW = side * 0.62f
        val tabY = h * 0.05f + tabW * 0.3f / 2
        val small = min(btn * 0.62f, side * 0.17f)
        val rowY = if (pills) h * 0.86f else h * 0.9f
        return PadLayout(
            listOf(
                item(PadControl.DPAD, lx, cy, min(side * 0.74f, h * 0.44f)),
                item(PadControl.X, rx, cy - d, btn),
                item(PadControl.Y, rx - d, cy, btn),
                item(PadControl.A, rx + d, cy, btn),
                item(PadControl.B, rx, cy + d, btn),
                item(PadControl.L, lx, tabY, tabW, aspect = 0.3f),
                item(PadControl.R, rx, tabY, tabW, aspect = 0.3f),
                item(PadControl.SELECT, lx - side * 0.2f, rowY, small),
                item(PadControl.MENU, lx + side * 0.2f, rowY, small * 1.1f),
                deadZone?.let { z -> item(PadControl.FAST, z.right - z.width * 0.18f, z.top + z.height * 0.2f, min(z.height * 0.28f, small * 1.2f)) }
                    ?: item(PadControl.FAST, rx - side * 0.2f, rowY, small * 1.1f),
                item(PadControl.START, rx + side * 0.2f, rowY, small),
            )
        )
    }

    /**
     * Horitzontal híbrid: la creu a l'esquerra, i els botons ABXY al racó de la consola
     * que queda al costat de la pantalla gran (on hi hauria la còpia petita). Així els
     * laterals poden ser estrets i la pantalla és més gran.
     */
    private fun hybridLayout(z: Rect, pills: Boolean): PadLayout {
        val h = height
        val leftSide = screen.left - pad
        val rightSide = width - screen.right - pad
        val lx = leftSide / 2
        val rx = width - rightSide / 2
        val d = min(z.width, z.height) * 0.3f
        val btn = d * 1.2f
        val tabW = leftSide * 0.62f
        val small = min(btn * 0.6f, leftSide * 0.17f)
        val rowY = if (pills) h * 0.86f else h * 0.9f
        val acx = z.center.x; val acy = z.center.y + pad * 0.3f
        return PadLayout(
            listOf(
                item(PadControl.DPAD, lx, h * 0.55f, min(leftSide * 0.76f, h * 0.46f)),
                item(PadControl.X, acx, acy - d, btn),
                item(PadControl.Y, acx - d, acy, btn),
                item(PadControl.A, acx + d, acy, btn),
                item(PadControl.B, acx, acy + d, btn),
                item(PadControl.L, lx, h * 0.05f + tabW * 0.3f / 2, tabW, aspect = 0.3f),
                item(PadControl.R, rx, h * 0.22f, rightSide * 0.62f, aspect = 2.4f),
                item(PadControl.SELECT, lx - leftSide * 0.2f, rowY, small),
                item(PadControl.MENU, lx + leftSide * 0.2f, rowY, small * 1.1f),
                item(PadControl.FAST, rx, h * 0.62f, min(rightSide * 0.62f, small * 1.2f)),
                item(PadControl.START, rx, rowY, min(rightSide * 0.58f, small * 1.1f)),
            )
        )
    }

    companion object {
        /** @param screenLayout disposició del nucli: "top-bottom", "left-right" o "hybrid-top". */
        fun compute(width: Float, height: Float, density: Float, screenLayout: String = "top-bottom"): SkinGeometry {
            val portrait = height >= width
            val aspect = MelonDs.aspectFor(screenLayout)

            val screen = if (portrait) {
                // Tan ample com es pugui; deixem un terç llarg per als controls
                // La pantalla arriba fins al marc de la consola (sense franja buida a dalt)
                var w = width * 0.96f
                var h = w / aspect
                val maxH = height * 0.64f
                if (h > maxH) { h = maxH; w = h * aspect }
                val top = width * 0.02f + width * 0.022f
                Rect((width - w) / 2, top, (width + w) / 2, top + h)
            } else if (screenLayout == "hybrid-top") {
                // Híbrida: lateral esquerre per a la creu, dret molt estret (ABXY va al racó)
                val left = min(max(width * 0.15f, 130 * density), width * 0.22f)
                val right = max(width * 0.075f, 62 * density)
                val pad = height * 0.03f
                val x0 = left + pad; val x1 = width - right - pad
                var w = x1 - x0
                var h = w / aspect
                val maxH = height * 0.92f
                if (h > maxH) { h = maxH; w = h * aspect }
                val cx = (x0 + x1) / 2
                val top = (height - h) / 2
                Rect(cx - w / 2, top, cx + w / 2, top + h)
            } else {
                // Laterals justos per a la creu i els botons; la resta per al joc
                val side = min(max(width * 0.17f, 140 * density), width * 0.3f)
                val pad = height * 0.03f
                var w = width - 2 * (side + pad)
                var h = w / aspect
                val maxH = height * 0.94f
                if (h > maxH) { h = maxH; w = h * aspect }
                val top = (height - h) / 2
                Rect((width - w) / 2, top, (width + w) / 2, top + h)
            }
            return SkinGeometry(width, height, screen, portrait, density, screenLayout)
        }
    }
}
