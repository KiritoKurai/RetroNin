package cat.kirito.retronin.skins

import androidx.compose.ui.geometry.Rect
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.systems.GameSystem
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
    val system: GameSystem = GameSystem.NDS,
    /** Mode comandament: només el marc, sense botons ni decoracions. */
    val bare: Boolean = false,
    /** Alçada de la pantalla tàctil respecte de la gran (0.5 = meitat). */
    val smallScale: Float = 0.5f,
) {
    /** Disposicions amb pantalla principal gran i la tàctil petita al costat. */
    val isBigSmall: Boolean get() = mode == "hybrid-top" || mode == "largescreen-top" || mode == "large"

    /** Part de l'amplada per a la pantalla gran (DS 2/3; 3DS 5/7). */
    private val bigFraction: Float get() = splitAspects(system, mode)?.let { (big, small) -> big / (big + small * smallScale) }
        ?: 2f / 3f

    /** Pantalla principal (gran) dins de la imatge. */
    val bigScreen: Rect?
        get() = if (!isBigSmall) null else Rect(screen.left, screen.top, screen.left + screen.width * bigFraction, screen.bottom)

    /**
     * Pantalla tàctil petita. A "hybrid-top" (nucli actual) va a baix a la dreta;
     * a "largescreen-top" (versions noves de melonDS DS) va centrada verticalment.
     */
    val smallScreen: Rect?
        get() = when (mode) {
            // RetroNin redibuixa la tàctil a dalt a la dreta (LibretroDroid modificat)
            "hybrid-top", "large" -> Rect(screen.left + screen.width * bigFraction, screen.top, screen.right, screen.top + screen.height * smallScale)
            "largescreen-top" -> Rect(screen.left + screen.width * 2f / 3f, screen.top + screen.height / 4f, screen.right, screen.top + screen.height * 3f / 4f)
            else -> null
        }

    /** Racó buit de la columna dreta (fora de la pantalla petita): hi va la carcassa. */
    val deadZone: Rect?
        get() = smallScreen?.let {
            if (it.top > screen.top + 1f) Rect(it.left, screen.top, screen.right, it.top)
            else Rect(it.left, it.bottom, screen.right, screen.bottom)
        }

    /**
     * Zones que el motor redibuixa (pantalla gran + tàctil): on es dibuixa cadascuna i
     * d'on surt de la imatge del nucli. La tàctil s'amplia segons [smallScale].
     */
    fun splitQuads(): FloatArray? {
        if (!isBigSmall || mode == "largescreen-top") return null
        val k = bigFraction; val f = smallScale
        return when {
            system == GameSystem.NDS && mode == "hybrid-top" -> {
                // melonDS dona: gran a l'esquerra (2/3) i la tàctil a baix a la dreta
                val s = 2f / 3f
                floatArrayOf(0f, k, 0f, 1f, 0f, s, 0f, 1f, k, 1f, 0f, f, s, 1f, 0.5f, 1f)
            }
            system == GameSystem.N3DS && mode == "large" -> {
                // Citra dona les dues una al costat de l'altra (400 + 320)
                val s = 400f / 720f
                floatArrayOf(0f, k, 0f, 1f, 0f, s, 0f, 1f, k, 1f, 0f, f, s, 1f, 0f, 1f)
            }
            else -> null
        }
    }

    /** Marge del marc negre al voltant de les pantalles. */
    val pad: Float get() = if (portrait) width * 0.022f else height * 0.03f

    /** Rectangle del joc normalitzat (0..1), per al viewport de LibretroDroid. */
    val normalizedScreen: android.graphics.RectF
        get() = android.graphics.RectF(
            screen.left / width, screen.top / height, screen.right / width, screen.bottom / height,
        )

    /** Cert si el punt (px) cau sobre el marc negre (per triar l'estil del botó d'avançar). */
    fun isOnHousing(x: Float, y: Float): Boolean =
        if (portrait) y < screen.bottom
        else if (deadZone?.contains(androidx.compose.ui.geometry.Offset(x, y)) == true) false
        else x > screen.left - pad && x < screen.right + pad && y < screen.bottom


    fun defaultLayout(skin: ConsoleSkin? = null): PadLayout {
        val pills = skin?.pillStyle == PillStyle.PILLS
        val base = adaptToSystem(if (portrait) portraitLayout(pills) else landscapeLayout(pills))
        val twoButtons = !system.has(PadControl.X)
        val tilt = if (twoButtons) 0f else skin?.abxyTilt ?: 0f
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

    /**
     * Ajusta la distribució de 4 botons + L/R a la consola: A/B en diagonal (Game Boy,
     * NES), sense L/R si no en té, i L2/R2 per a PlayStation.
     */
    private fun adaptToSystem(base: PadLayout): PadLayout {
        val items = base.items.toMutableList()
        val byControl = { c: PadControl -> items.firstOrNull { it.control == c } }

        if (!system.has(PadControl.X)) {
            val a = byControl(PadControl.A); val b = byControl(PadControl.B)
            val x = byControl(PadControl.X); val y = byControl(PadControl.Y)
            if (a != null && b != null && x != null && y != null) {
                // centre i distància del rombe original
                val cx = (a.x + y.x) / 2 * width
                val cy = (x.y + b.y) / 2 * height
                val d = (a.x * width - cx)
                val btnW = a.control.baseSizeDp * a.scale * density
                // espai màxim a cada costat del centre (en horitzontal, el lateral és estret)
                val limit = if (portrait) width * 0.24f else (screen.left - pad) * 0.47f
                fun place(item: PadItem, dx: Float, dy: Float, scale: Float) =
                    item.copy(x = (cx + dx) / width, y = (cy + dy) / height, scale = scale)
                when {
                    system.has(PadControl.C_UP) -> {
                        // N64: A gran a baix, B a l'esquerra i els quatre C grocs a dalt a la dreta
                        val k = min(1f, limit / (1.75f * d + btnW * 0.1f))
                        val dd = d * k
                        items.remove(x); items.remove(a)
                        items[items.indexOf(b)] = place(b, -0.35f * dd, 0.85f * dd, b.scale * 1.15f * k)
                        items[items.indexOf(y)] = place(y, -1.15f * dd, 0.05f * dd, y.scale * 0.95f * k)
                        val ccx = 0.55f * dd; val ccy = -0.55f * dd; val sp = 0.6f * dd
                        val cs = a.scale * 0.55f * k
                        items += place(a.copy(control = PadControl.C_UP), ccx, ccy - sp, cs)
                        items += place(a.copy(control = PadControl.C_DOWN), ccx, ccy + sp, cs)
                        items += place(a.copy(control = PadControl.C_LEFT), ccx - sp, ccy, cs)
                        items += place(a.copy(control = PadControl.C_RIGHT), ccx + sp, ccy, cs)
                    }
                    system.has(PadControl.Y) -> {
                        // Mega Drive: A B C en fila, lleugerament en diagonal
                        val k = min(1f, limit / (1.4f * d + btnW * 0.6f))
                        val sc = a.scale * 1.15f * k; val dd = d * k
                        items.remove(x)
                        items[items.indexOf(y)] = place(y, -1.4f * dd, 0.35f * dd, sc)
                        items[items.indexOf(b)] = place(b, 0f, 0f, sc)
                        items[items.indexOf(a)] = place(a, 1.4f * dd, -0.35f * dd, sc)
                    }
                    system.has(PadControl.A) -> {
                        // dos botons en diagonal (Game Boy, NES...)
                        val sc = a.scale * 1.22f
                        items.remove(x); items.remove(y)
                        items[items.indexOf(a)] = place(a, d * 0.8f, -d * 0.4f, sc)
                        items[items.indexOf(b)] = place(b, -d * 0.8f, d * 0.4f, sc)
                    }
                    else -> {
                        // un sol botó gran (Atari 2600)
                        items.remove(x); items.remove(y); items.remove(a)
                        items[items.indexOf(b)] = place(b, 0f, 0f, b.scale * 1.4f)
                    }
                }
            }
        }
        // Palanca analògica: on hi havia la creu; la creu puja i es fa petita
        // (a la N64 la creu queda amagada: es pot activar a l'editor de controls)
        if (system.hasStick) {
            val dp = byControl(PadControl.DPAD)
            if (dp != null) {
                val dSize = dp.control.baseSizeDp * dp.scale * density
                val n64 = system.has(PadControl.C_UP)
                val (dpadDy, stickDy, stickSize) = when {
                    n64 -> Triple(-0.55f * dSize, 0f, dSize * 0.92f)
                    portrait -> Triple(-0.42f * dSize, 0.45f * dSize, dSize * 0.8f)
                    else -> Triple(-0.5f * dSize, 0.32f * dSize, dSize * 0.78f)
                }
                items[items.indexOf(dp)] = dp.copy(
                    y = dp.y + dpadDy / height, scale = dp.scale * (if (n64) 0.6f else 0.62f), visible = !n64,
                )
                items += PadItem(
                    PadControl.STICK_L, dp.x, dp.y + stickDy / height,
                    stickSize / (PadControl.STICK_L.baseSizeDp * density),
                )
            }
        }
        // sense SELECT, el botó de menú ocupa el seu lloc (fila simètrica)
        if (!system.has(PadControl.SELECT)) {
            val sel = byControl(PadControl.SELECT); val menu = byControl(PadControl.MENU)
            if (sel != null && menu != null) items[items.indexOf(menu)] = menu.copy(x = sel.x, y = sel.y)
        }
        if (!system.has(PadControl.L)) items.removeAll { it.control == PadControl.L || it.control == PadControl.R }
        if (system.has(PadControl.L2)) {
            val l = byControl(PadControl.L); val r = byControl(PadControl.R)
            if (l != null && r != null) {
                if (portrait) {
                    // a la mateixa fila, cap a dins
                    val shrink = 0.9f
                    items += l.copy(control = PadControl.L2, x = l.x + 0.235f, scale = l.scale * shrink)
                    items += r.copy(control = PadControl.R2, x = r.x - 0.235f, scale = r.scale * shrink)
                } else {
                    // a sota de L / R
                    val wPx = l.control.baseSizeDp * l.scale * density
                    val hPx = wPx * l.effectiveAspect
                    val dy = hPx * 1.45f / height
                    items += l.copy(control = PadControl.L2, y = l.y + dy)
                    items += r.copy(control = PadControl.R2, y = r.y + dy)
                }
            }
        }
        return PadLayout(items.filter { system.has(it.control) })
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
        if (mode == "hybrid-top" || mode == "large") hybridLayout(pills, side, lx, rx, cy, tabW, tabY, small, rowY)?.let { return it }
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
                item(PadControl.FAST, rx - side * 0.2f, rowY, small * 1.1f),
                item(PadControl.START, rx + side * 0.2f, rowY, small),
            )
        )
    }

    /**
     * Híbrida amb la tàctil a dalt: X/Y/A/B grans al racó de sota la tàctil
     * (i el lateral dret), on el polze hi arriba bé. RÀPID i START pugen sota R.
     */
    private fun hybridLayout(
        pills: Boolean, side: Float, lx: Float, rx: Float, cy: Float,
        tabW: Float, tabY: Float, small: Float, rowY: Float,
    ): PadLayout? {
        val big = bigScreen ?: return null
        val touch = smallScreen ?: return null
        val h = height
        val margin = h * 0.03f
        // zona lliure: de la vora de la pantalla gran fins a la dreta, sota la tàctil
        val regionLeft = big.right + pad
        val regionTop = touch.bottom + pad
        val regionW = width - regionLeft
        val dOld = min(side * 0.24f, h * 0.14f)
        val btnRatio = 1.2f
        // El rombe (encara que la skin l'inclini) cap dins un cercle de radi R = d + btn/2:
        // aquest cercle no pot tocar el marc de la tàctil ni sortir de la consola.
        val gap = h * 0.02f
        val frameRight = touch.right + pad
        val frameBottom = touch.bottom + pad
        var d = min(min(regionW * 0.88f, (h - regionTop) * 1.25f) / 3.2f, dOld * 1.45f)
        var cx = 0f; var cyB = 0f; var ok = false
        while (d > dOld * 1.05f) {
            val r = d * (1f + btnRatio / 2f)
            cx = width - margin - r
            val lowest = h - margin - r
            val dx = cx - frameRight
            val needed = when {
                dx >= r + gap -> 0f
                dx <= 0f -> frameBottom + r + gap
                else -> frameBottom + kotlin.math.sqrt((r + gap) * (r + gap) - dx * dx)
            }
            if (needed <= lowest && cx - r >= big.right + pad + gap) {
                cyB = max(needed, lowest - d * 0.35f)
                ok = true
                break
            }
            d *= 0.97f
        }
        if (!ok) return null                        // no hi cap bé: disposició normal
        val btn = d * btnRatio
        // RÀPID i START: entre la pestanya R i el botó X
        // si hi ha una segona fila (L2/R2) sota L/R, RÀPID i START van per sota d'aquesta
        val tabBottom = tabY + tabW * 0.3f / 2 + if (system.has(PadControl.L2)) tabW * 0.3f * 1.45f else 0f
        val xTop = cyB - d - btn / 2
        val upY = (tabBottom + xTop) / 2
        val dpad = min(side * 0.74f, h * 0.44f)
        return PadLayout(
            listOf(
                item(PadControl.DPAD, lx, cy, dpad),
                item(PadControl.X, cx, cyB - d, btn),
                item(PadControl.Y, cx - d, cyB, btn),
                item(PadControl.A, cx + d, cyB, btn),
                item(PadControl.B, cx, cyB + d, btn),
                item(PadControl.L, lx, tabY, tabW, aspect = 0.3f),
                item(PadControl.R, rx, tabY, tabW, aspect = 0.3f),
                item(PadControl.SELECT, lx - side * 0.2f, rowY, small),
                item(PadControl.MENU, lx + side * 0.2f, rowY, small * 1.1f),
                item(PadControl.FAST, rx - side * 0.2f, upY, small * 1.1f),
                item(PadControl.START, rx + side * 0.2f, upY, small),
            )
        )
    }

    companion object {
        /** Proporcions (amplada/alçada) de la pantalla gran i de la tàctil, si n'hi ha dues. */
        fun splitAspects(system: GameSystem, mode: String): Pair<Float, Float>? = when {
            system == GameSystem.NDS && mode == "hybrid-top" -> 4f / 3f to 4f / 3f
            system == GameSystem.N3DS && mode == "large" -> 5f / 3f to 4f / 3f
            else -> null
        }

        /** @param screenLayout disposició del nucli: "top-bottom", "left-right" o "hybrid-top". */
        fun compute(
            width: Float, height: Float, density: Float, screenLayout: String = "top-bottom",
            system: GameSystem = GameSystem.NDS,
            bare: Boolean = false,
        ): SkinGeometry {
            val portrait = height >= width
            var aspect = system.aspectFor(screenLayout)
            val split = if (portrait) null else splitAspects(system, screenLayout)
            if (bare) {
                // Mode comandament: les pantalles tan grans com es pugui, amb un marc fi al voltant
                val pad = if (portrait) width * 0.022f else height * 0.03f
                val margin = pad + min(width, height) * 0.004f
                var smallScale = 0.5f
                if (split != null) {
                    // la tàctil creix fins a aprofitar tota l'amplada que sobra
                    val avail = (width - 2 * margin) / (height - 2 * margin)
                    smallScale = ((avail - split.first) / split.second).coerceIn(0.5f, 0.8f)
                    aspect = split.first + split.second * smallScale
                }
                var w = width - 2 * margin
                var h = w / aspect
                val maxH = height - 2 * margin
                if (h > maxH) { h = maxH; w = h * aspect }
                val screen = Rect((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
                return SkinGeometry(width, height, screen, portrait, density, screenLayout, system, bare = true, smallScale = smallScale)
            }

            val screen = if (portrait) {
                // Tan ample com es pugui; deixem un terç llarg per als controls
                // La pantalla arriba fins al marc de la consola (sense franja buida a dalt)
                var w = width * 0.96f
                var h = w / aspect
                val maxH = height * 0.64f
                if (h > maxH) { h = maxH; w = h * aspect }
                val top = width * 0.02f + width * 0.022f
                Rect((width - w) / 2, top, (width + w) / 2, top + h)
            } else if (screenLayout == "hybrid-top" || screenLayout == "largescreen-top" || screenLayout == "large") {
                // Híbrida: laterals una mica més estrets que la resta (la pantalla tàctil
                // és petita i el racó buit de la imatge es tapa amb la carcassa)
                val side = min(max(width * 0.17f, 140 * density), width * 0.3f)
                val pad = height * 0.03f
                var w = width - 2 * (side + pad)
                var h = w / aspect
                val maxH = height * 0.94f
                if (h > maxH) { h = maxH; w = h * aspect }
                val top = (height - h) / 2
                Rect((width - w) / 2, top, (width + w) / 2, top + h)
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
            return SkinGeometry(width, height, screen, portrait, density, screenLayout, system)
        }
    }
}
