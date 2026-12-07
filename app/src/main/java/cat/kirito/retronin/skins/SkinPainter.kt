package cat.kirito.retronin.skins

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import cat.kirito.retronin.R
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadLayout
import java.util.Random
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Dibuixa les skins amb el Canvas natiu d'Android: ombres difuses reals
 * (setShadowLayer), forats on s'encaixen els botons, parets laterals amb gruix,
 * reflexos i bisells. Les mesures fixes són en dp multiplicades per la densitat.
 */
class SkinPainter private constructor(context: Context) {

    private val light: Typeface = typeface(context, 300)
    private val medium: Typeface = typeface(context, 500)

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

    // =====================================================================
    // Carcassa
    // =====================================================================

    fun drawBody(cv: Canvas, skin: ConsoleSkin, g: SkinGeometry, layout: PadLayout?) {
        val d = g.density
        val w = g.width; val h = g.height
        val s = g.screen

        cv.save()
        // El joc queda visible per un forat amb les cantonades arrodonides (seguint el marc):
        // la carcassa tapa les puntes de la imatge.
        cv.clipOutPath(screenHole(g))

        // 1) Plàstic
        if (skin.circuit != null) {
            fill.shader = null; fill.color = 0xFF110306.toInt()
            cv.drawRect(0f, 0f, w, h, fill)
            drawCircuit(cv, w, h, d, skin.circuit.toArgb())
        }
        fill.color = OPAQUE; fill.shader = skin.bodyColors?.let { cols ->
            LinearGradient(0f, 0f, w, h, cols.map { it.toArgb() }.toIntArray(), null, Shader.TileMode.CLAMP)
        } ?: LinearGradient(0f, 0f, 0f, h, skin.bodyTop.toArgb(), skin.bodyBottom.toArgb(), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, w, h, fill)
        fill.shader = null
        drawPattern(cv, skin, w, h, d)
        if (skin.glass) {
            fill.color = OPAQUE; fill.shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(0x38FFFFFF, 0x00FFFFFF, 0x00FFFFFF, 0x14FFFFFF), floatArrayOf(0f, 0.4f, 0.7f, 1f),
                Shader.TileMode.CLAMP,
            )
            cv.drawRect(0f, 0f, w, h, fill)
            fill.shader = null
        }

        // 2) Marc negre de les pantalles, amb ombra
        val housing = housingPath(g)
        fill.color = skin.housing.toArgb()
        fill.setShadowLayer(10 * d, 0f, 2 * d, 0x59000000)
        cv.drawPath(housing, fill)
        fill.clearShadowLayer()
        fill.color = OPAQUE; fill.shader = LinearGradient(0f, 0f, 0f, s.top + s.height * 0.3f, 0x12FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
        cv.drawPath(housing, fill)
        fill.shader = null
        stroke.color = skin.rim.toArgb(); stroke.strokeWidth = 1.2f * d
        cv.drawPath(housing, stroke)
        // ombra interior suau al voltant de les pantalles (sensació de vidre enfonsat)
        cv.save()
        cv.clipPath(housing)
        stroke.color = 0xFF000000.toInt(); stroke.strokeWidth = 10 * d
        stroke.setShadowLayer(8 * d, 0f, 0f, 0x99000000.toInt())
        cv.drawPath(screenHole(g), stroke)
        stroke.clearShadowLayer()
        cv.restore()

        // Ratlles fines damunt la pantalla (portàtil clàssica)
        if (!g.bare && skin.housingStripes.isNotEmpty() && g.portrait && s.top - g.pad * 1.1f - 8 * d > g.width * 0.02f) {
            val y0 = s.top - g.pad * 1.1f
            val x0 = s.left; val x1 = s.left + s.width * 0.62f
            skin.housingStripes.forEachIndexed { i, c ->
                fill.color = c.toArgb()
                val y = y0 - i * 4.5f * d
                cv.drawRect(x0, y - 1.3f * d, x1, y + 1.3f * d, fill)
            }
        }

        // Placa fosca darrere dels controls (comandament de 8 bits)
        if (!g.bare && skin.panel != null) drawPanel(cv, skin, g)

        // Racó de carcassa al costat de la pantalla tàctil: reixeta d'altaveu integrada
        // (a "hybrid-top" aquest racó és per als botons X/Y/A/B)
        if (!g.bare && g.mode != "hybrid-top" && g.mode != "large") g.deadZone?.let { drawCornerGrill(cv, skin, g, it) }

        // 3) Canal de SELECT / START
        if (!g.bare && layout != null && skin.pillStyle == PillStyle.GROOVE) drawGroove(cv, skin, g, layout)

        // Reixeta d'altaveu
        if (!g.bare && skin.speakerSlots) drawSpeaker(cv, skin, g)

        // 4) Cantell de la consola
        val corner = (if (g.portrait) w else h) * 0.11f
        stroke.color = skin.rim.toArgb(); stroke.strokeWidth = 2 * d
        cv.drawRoundRect(RectF(d, d, w - d, h - d), corner, corner, stroke)
        stroke.color = 0x1F000000; stroke.strokeWidth = d
        cv.drawRoundRect(RectF(0f, 0f, w, h), corner, corner, stroke)

        cv.restore()
    }

    /** Radi del marc en horitzontal (el forat és concèntric: radi del marc - gruix). */
    private fun housingRadius(g: SkinGeometry) = g.height * 0.05f

    /** Forat de la pantalla: rectangle del joc amb les cantonades arrodonides com el marc. */
    fun screenHole(g: SkinGeometry): Path {
        val s = g.screen
        val (rt, rb) = if (g.portrait) {
            val top = (g.width * 0.1f - g.pad).coerceAtLeast(g.width * 0.03f)
            top to g.width * 0.025f
        } else {
            val r = max(housingRadius(g) - g.pad, 4 * g.density)
            r to r
        }
        val big = g.bigScreen; val small = g.smallScreen
        if (big != null && small != null) {
            // Dues pantalles dins el mateix vidre: cantonades rectes a la junta i una
            // separació fina, sense osques a dalt ni a baix
            val seam = 1.5f * g.density
            val bigTouchesTop = small.top <= big.top + 1f
            val p = Path().apply {
                val tr = if (bigTouchesTop) 0f else rt
                addRoundRect(
                    RectF(big.left, big.top, big.right - seam, big.bottom),
                    floatArrayOf(rt, rt, tr, tr, rb, rb, rb, rb), Path.Direction.CW,
                )
            }
            val sp = Path().apply {
                val tl = if (bigTouchesTop) 0f else rb
                addRoundRect(
                    RectF(small.left + seam, small.top, small.right, small.bottom),
                    floatArrayOf(tl, tl, rt, rt, rb, rb, 0f, 0f), Path.Direction.CW,
                )
            }
            p.op(sp, Path.Op.UNION)
            return p
        }
        return Path().apply {
            addRoundRect(RectF(s.left, s.top, s.right, s.bottom), floatArrayOf(rt, rt, rt, rt, rb, rb, rb, rb), Path.Direction.CW)
        }
    }

    private fun drawCornerGrill(cv: Canvas, skin: ConsoleSkin, g: SkinGeometry, z: androidx.compose.ui.geometry.Rect) {
        val d = g.density
        val cols = 6; val rows = 4
        val gap = min(z.width / (cols + 4), z.height / (rows + 4)).coerceAtMost(11 * d)
        val r = gap * 0.2f
        val x0 = z.center.x - gap * (cols - 1) / 2f
        val y0 = z.center.y + g.pad * 0.5f - gap * (rows - 1) / 2f
        val hole = opaque(shade(skin.bodyBottom.toArgb(), -0.35f))
        for (row in 0 until rows) for (c in 0 until cols) {
            val x = x0 + c * gap; val y = y0 + row * gap
            fill.color = 0x55FFFFFF; cv.drawCircle(x, y + 0.7f * d, r, fill)
            fill.color = hole; cv.drawCircle(x, y, r, fill)
        }
    }

    private fun housingPath(g: SkinGeometry): Path {
        val w = g.width; val h = g.height; val s = g.screen; val pad = g.pad
        val p = Path()
        if (g.portrait) {
            // Marc a tota l'amplada que segueix les cantonades del mòbil a dalt
            val x0 = min(w * 0.02f, s.left - pad); val x1 = w - x0
            val y0 = w * 0.02f; val y1 = s.bottom + pad
            val rt = w * 0.1f; val rb = w * 0.045f
            p.addRoundRect(RectF(x0, y0, x1, y1), floatArrayOf(rt, rt, rt, rt, rb, rb, rb, rb), Path.Direction.CW)
        } else {
            val r = housingRadius(g)
            val big = g.bigScreen; val small = g.smallScreen
            if (big == null || small == null) {
                p.addRoundRect(RectF(s.left - pad, s.top - pad, s.right + pad, s.bottom + pad), r, r, Path.Direction.CW)
            } else {
                // marc que segueix les dues pantalles (la gran i la tàctil) com una sola peça
                val joined = small.top <= big.top + 1f
                val tr = if (joined) 0f else r
                p.addRoundRect(
                    RectF(big.left - pad, big.top - pad, big.right + pad, big.bottom + pad),
                    floatArrayOf(r, r, tr, tr, r, r, r, r), Path.Direction.CW,
                )
                val sm = Path().apply {
                    val tl = if (joined) 0f else r
                    addRoundRect(
                        RectF(small.left - pad, small.top - pad, small.right + pad, small.bottom + pad),
                        floatArrayOf(tl, tl, r, r, r, r, r, r), Path.Direction.CW,
                    )
                }
                p.op(sm, Path.Op.UNION)
            }
        }
        return p
    }

    private fun drawPanel(cv: Canvas, skin: ConsoleSkin, g: SkinGeometry) {
        if (g.portrait) {
            val top = g.screen.bottom + g.pad * 2.2f
            panelRect(cv, skin, g, RectF(g.width * 0.04f, top, g.width * 0.96f, g.height - g.pad * 1.6f))
        } else {
            val side = g.screen.left - g.pad * 1.5f
            panelRect(cv, skin, g, RectF(g.pad, g.height * 0.08f, side, g.height * 0.92f))
            panelRect(cv, skin, g, RectF(g.width - side, g.height * 0.08f, g.width - g.pad, g.height * 0.92f))
        }
    }

    private fun panelRect(cv: Canvas, skin: ConsoleSkin, g: SkinGeometry, rect: RectF) {
        val d = g.density
        val rad = 10 * d
        // relleu: llum a sota (la placa està enfonsada)
        fill.color = 0x66FFFFFF
        cv.drawRoundRect(RectF(rect.left, rect.top + d, rect.right, rect.bottom + d), rad, rad, fill)
        fill.color = skin.panel!!.toArgb()
        cv.drawRoundRect(rect, rad, rad, fill)
        cv.save()
        cv.clipPath(Path().apply { addRoundRect(rect, rad, rad, Path.Direction.CW) })
        stroke.color = 0xFF000000.toInt(); stroke.strokeWidth = 8 * d
        stroke.setShadowLayer(5 * d, 0f, 2 * d, 0x80000000.toInt())
        cv.drawRoundRect(RectF(rect.left - 4 * d, rect.top - 4 * d, rect.right + 4 * d, rect.bottom + 4 * d), rad, rad, stroke)
        stroke.clearShadowLayer()
        // ratlles horitzontals característiques
        skin.panelStripes?.let { c ->
            fill.color = c.toArgb()
            for (i in 0..2) {
                val y = rect.top + 14 * d + i * 7 * d
                val inset = if (g.portrait) rect.width() * 0.3f else 12 * d   // entre les pestanyes L/R
                cv.drawRect(rect.left + inset, y, rect.right - inset, y + 2.2f * d, fill)
            }
        }
        cv.restore()
    }

    private fun drawSpeaker(cv: Canvas, skin: ConsoleSkin, g: SkinGeometry) {
        val d = g.density
        val side = g.screen.left - g.pad
        val cx = if (g.portrait) g.width * 0.84f else g.width - side / 2
        val cy = if (g.portrait) g.height - (g.height - g.screen.bottom) * 0.12f else g.height * 0.26f
        val slotL = (if (g.portrait) 30 else 20) * d; val gap = (if (g.portrait) 7f else 5.5f) * d
        cv.save(); cv.rotate(-28f, cx, cy)
        for (i in -2..3) {
            val x = cx + i * gap
            val r = RectF(x - 1.6f * d, cy - slotL / 2, x + 1.6f * d, cy + slotL / 2)
            fill.color = 0x66FFFFFF
            cv.drawRoundRect(RectF(r.left, r.top + d, r.right, r.bottom + d), 2 * d, 2 * d, fill)
            fill.color = opaque(shade(skin.bodyBottom.toArgb(), -0.35f))
            cv.drawRoundRect(r, 2 * d, 2 * d, fill)
        }
        cv.restore()
    }

    private fun drawGroove(cv: Canvas, skin: ConsoleSkin, g: SkinGeometry, layout: PadLayout) {
        val d = g.density
        val sel = layout.items.firstOrNull { it.control == PadControl.SELECT && it.visible } ?: return
        val st = layout.items.firstOrNull { it.control == PadControl.START && it.visible } ?: return
        val selW = sel.control.baseSizeDp * sel.scale * d
        val stW = st.control.baseSizeDp * st.scale * d
        val y1 = sel.y * g.height; val y2 = st.y * g.height
        if (abs(y1 - y2) > selW * 0.4f || st.x <= sel.x || st.x - sel.x > 0.5f) return
        val left = sel.x * g.width - selW * 0.75f
        val right = st.x * g.width + stW * 0.75f
        val gh = max(selW, stW) * 1.34f
        val cy = (y1 + y2) / 2
        val rect = RectF(left, cy - gh / 2, right, cy + gh / 2)
        val rad = gh / 2

        fill.color = opaque(skin.groove.toArgb())
        cv.drawRoundRect(rect, rad, rad, fill)
        // ombra interior: el canal està enfonsat
        cv.save()
        cv.clipPath(Path().apply { addRoundRect(rect, rad, rad, Path.Direction.CW) })
        stroke.color = 0xFF000000.toInt(); stroke.strokeWidth = 8 * d
        stroke.setShadowLayer(6 * d, 0f, 2 * d, 0x40000000)
        val o = 4 * d
        cv.drawRoundRect(RectF(rect.left - o, rect.top - o, rect.right + o, rect.bottom + o), rad + o, rad + o, stroke)
        stroke.clearShadowLayer()
        cv.restore()
        stroke.color = skin.rim.toArgb(); stroke.strokeWidth = d
        cv.drawRoundRect(rect, rad, rad, stroke)
    }

    // =====================================================================
    // Botons
    // =====================================================================

    /** A, B, X, Y: botó rodó amb forat, paret lateral, cara corbada i lletra gravada. */
    fun drawFaceButton(cv: Canvas, skin: ConsoleSkin, size: Float, d: Float, index: Int, label: String, pressed: Boolean) {
        val r = size * 0.462f
        val cx = size / 2; val cy = size / 2
        val (lt, dk) = skin.faceFor(index)
        val path = { grow: Float -> Path().apply { addCircle(cx, cy, r + grow, Path.Direction.CW) } }
        seat(cv, skin, path, r * 0.13f, d)
        solid(cv, skin, path, RectF(cx - r, cy - r, cx + r, cy + r), lt.toArgb(), dk.toArgb(), r * 0.12f, pressed, d)
        val ly = cy + if (pressed) r * 0.04f else 0f
        if (label in PS_SYMBOLS) drawPsSymbol(cv, label, cx, ly, r, readable(skin.labelFor(index).toArgb(), dk.toArgb()), d)
        else engravedText(
            cv, label, cx, ly, r * when (label.length) { 1 -> 1.0f; 2 -> 0.78f; else -> 0.5f },
            skin.labelFor(index), light, d, dk.toArgb(),
        )
    }

    /** Botó C de la N64: groc (o el color 5 de la skin) amb una fletxa. */
    fun drawCButton(cv: Canvas, skin: ConsoleSkin, size: Float, d: Float, control: PadControl, pressed: Boolean) {
        val r = size * 0.44f
        val cx = size / 2; val cy = size / 2
        val (lt, dk) = skin.faceFor(4)
        val path = { grow: Float -> Path().apply { addCircle(cx, cy, r + grow, Path.Direction.CW) } }
        seat(cv, skin, path, r * 0.12f, d)
        solid(cv, skin, path, RectF(cx - r, cy - r, cx + r, cy + r), lt.toArgb(), dk.toArgb(), r * 0.12f, pressed, d)
        val a = r * 0.42f
        val oy = if (pressed) r * 0.04f else 0f
        val tri = Path()
        when (control) {
            PadControl.C_UP -> { tri.moveTo(cx, cy - a + oy); tri.lineTo(cx + a * 0.9f, cy + a * 0.55f + oy); tri.lineTo(cx - a * 0.9f, cy + a * 0.55f + oy) }
            PadControl.C_DOWN -> { tri.moveTo(cx, cy + a + oy); tri.lineTo(cx + a * 0.9f, cy - a * 0.55f + oy); tri.lineTo(cx - a * 0.9f, cy - a * 0.55f + oy) }
            PadControl.C_LEFT -> { tri.moveTo(cx - a, cy + oy); tri.lineTo(cx + a * 0.55f, cy - a * 0.9f + oy); tri.lineTo(cx + a * 0.55f, cy + a * 0.9f + oy) }
            else -> { tri.moveTo(cx + a, cy + oy); tri.lineTo(cx - a * 0.55f, cy - a * 0.9f + oy); tri.lineTo(cx - a * 0.55f, cy + a * 0.9f + oy) }
        }
        tri.close()
        fill.shader = null
        fill.color = readable(skin.labelFor(4).toArgb(), dk.toArgb())
        cv.drawPath(tri, fill)
    }

    /** Palanca analògica: seient enfonsat i bola amb volum desplaçada segons el dit. */
    fun drawStick(cv: Canvas, skin: ConsoleSkin, size: Float, d: Float, x: Float, y: Float) {
        val cx = size / 2; val cy = size / 2
        val base = size * 0.47f
        val basePath = { grow: Float -> Path().apply { addCircle(cx, cy, base + grow, Path.Direction.CW) } }
        seat(cv, skin, basePath, base * 0.08f, d)
        // fons còncau del seient
        fill.shader = RadialGradient(cx, cy - base * 0.2f, base, opaque(shade(skin.faceDark.toArgb(), -0.25f)),
            opaque(shade(skin.faceDark.toArgb(), -0.05f)), Shader.TileMode.CLAMP)
        fill.color = OPAQUE
        cv.drawCircle(cx, cy, base, fill)
        fill.shader = null
        stroke.color = skin.faceBorder.toArgb(); stroke.strokeWidth = 1.2f * d
        cv.drawCircle(cx, cy, base, stroke)
        // bola
        val kr = size * 0.27f
        val kx = cx + x * size * 0.2f; val ky = cy + y * size * 0.2f
        val knob = { grow: Float -> Path().apply { addCircle(kx, ky, kr + grow, Path.Direction.CW) } }
        solid(cv, skin, knob, RectF(kx - kr, ky - kr, kx + kr, ky + kr), skin.faceLight.toArgb(), skin.faceDark.toArgb(),
            kr * 0.14f, x != 0f || y != 0f, d)
        // textura de goma: cercles concèntrics
        stroke.color = 0x22000000; stroke.strokeWidth = d
        cv.drawCircle(kx, ky, kr * 0.62f, stroke)
        cv.drawCircle(kx, ky, kr * 0.34f, stroke)
    }

    /** Símbols de comandament de PlayStation, dibuixats com a traç (sense dependre de la font). */
    private fun drawPsSymbol(cv: Canvas, label: String, cx: Float, cy: Float, r: Float, color: Int, d: Float) {
        val s = r * 0.42f
        val sw = r * 0.13f
        val path = Path()
        when (label) {
            "○" -> path.addCircle(cx, cy, s * 0.92f, Path.Direction.CW)
            "□" -> path.addRect(cx - s * 0.8f, cy - s * 0.8f, cx + s * 0.8f, cy + s * 0.8f, Path.Direction.CW)
            "△" -> {
                val h = s * 1.75f
                path.moveTo(cx, cy - h * 0.6f)
                path.lineTo(cx + s, cy + h * 0.4f)
                path.lineTo(cx - s, cy + h * 0.4f)
                path.close()
            }
            "✕" -> {
                val k = s * 0.85f
                path.moveTo(cx - k, cy - k); path.lineTo(cx + k, cy + k)
                path.moveTo(cx + k, cy - k); path.lineTo(cx - k, cy + k)
            }
        }
        stroke.strokeWidth = sw
        stroke.strokeJoin = Paint.Join.ROUND
        stroke.strokeCap = Paint.Cap.ROUND
        // relleu gravat: ombra fina a sota
        stroke.color = 0x40000000
        cv.save(); cv.translate(0f, 1.1f * d); cv.drawPath(path, stroke); cv.restore()
        stroke.color = color
        cv.drawPath(path, stroke)
        stroke.strokeCap = Paint.Cap.BUTT
        stroke.strokeJoin = Paint.Join.MITER
    }

    /** L / R: pestanya lateral. */
    fun drawTab(cv: Canvas, skin: ConsoleSkin, w: Float, h: Float, d: Float, label: String, left: Boolean, pressed: Boolean) {
        val m = min(w, h)
        val rad = m * 0.42f
        val path = { grow: Float ->
            Path().apply { addRoundRect(RectF(-grow, -grow, w + grow, h + grow), rad + grow, rad + grow, Path.Direction.CW) }
        }
        val tabSkin = if (skin.faceStyle == FaceStyle.CONCAVE) skin.copy(faceStyle = FaceStyle.CONVEX) else skin
        solid(cv, tabSkin, path, RectF(0f, 0f, w, h), skin.faceLight.toArgb(), skin.faceDark.toArgb(), m * 0.16f, pressed, d)
        engravedText(cv, label, w / 2, h / 2 + if (pressed) m * 0.05f else 0f, m * 0.7f, skin.label, medium, d, skin.faceDark.toArgb())
    }

    /** SELECT / START: botó petit amb el nom imprès al costat. MENÚ: engranatge. */
    fun drawSmallButton(
        cv: Canvas, skin: ConsoleSkin, size: Float, d: Float, control: PadControl, pressed: Boolean,
        labelBelow: Boolean = false, label: String = control.label,
    ) {
        if (skin.pillStyle == PillStyle.PILLS && control != PadControl.MENU) {
            drawPill(cv, skin, size, d, control, pressed, label); return
        }
        val r = size * 0.44f
        val cx = size / 2; val cy = size / 2
        val path = { grow: Float -> Path().apply { addCircle(cx, cy, r + grow, Path.Direction.CW) } }
        seat(cv, skin, path, r * 0.12f, d)
        solid(cv, skin, path, RectF(cx - r, cy - r, cx + r, cy + r), skin.faceLight.toArgb(), skin.faceDark.toArgb(), r * 0.14f, pressed, d)

        when (control) {
            PadControl.MENU -> drawGear(
                cv, cx, cy + if (pressed) r * 0.05f else 0f, r * 0.5f,
                readable(skin.label.toArgb(), skin.faceDark.toArgb()),
            )
            PadControl.SELECT, PadControl.START -> {
                text.typeface = medium
                text.textSize = size * 0.47f
                text.letterSpacing = 0.04f
                text.color = skin.text.toArgb()
                val fm = text.fontMetrics
                val baseline = cy - (fm.ascent + fm.descent) / 2
                val gap = size * 1.05f
                if (labelBelow) {
                    text.textSize = size * 0.36f
                    text.textAlign = Paint.Align.CENTER
                    cv.drawText(label, cx, cy + r + size * 0.42f, text)
                } else if (control == PadControl.SELECT) {
                    text.textAlign = Paint.Align.RIGHT; cv.drawText(label, cx - gap, baseline, text)
                } else {
                    text.textAlign = Paint.Align.LEFT; cv.drawText(label, cx + gap, baseline, text)
                }
                text.textAlign = Paint.Align.CENTER; text.letterSpacing = 0f
            }
            else -> Unit
        }
    }

    /** Càpsula de goma inclinada amb el nom imprès a sota (comandaments clàssics). */
    private fun drawPill(cv: Canvas, skin: ConsoleSkin, size: Float, d: Float, control: PadControl, pressed: Boolean, label: String) {
        val cx = size / 2; val cy = size * 0.42f
        val len = size * 1.15f; val th = size * 0.34f
        cv.save(); cv.rotate(-25f, cx, cy)
        val path = { grow: Float ->
            Path().apply {
                addRoundRect(RectF(cx - len / 2 - grow, cy - th / 2 - grow, cx + len / 2 + grow, cy + th / 2 + grow),
                    th / 2 + grow, th / 2 + grow, Path.Direction.CW)
            }
        }
        seat(cv, skin, path, th * 0.18f, d)
        val rubber = skin.copy(faceStyle = FaceStyle.RUBBER)
        val pl = if (skin.faceStyle == FaceStyle.CONVEX) skin.faceLight.toArgb() else 0xFF7A7A82.toInt()
        val pd = if (skin.faceStyle == FaceStyle.CONVEX) skin.faceDark.toArgb() else 0xFF5E5E66.toInt()
        solid(cv, rubber, path, RectF(cx - len / 2, cy - th / 2, cx + len / 2, cy + th / 2), pl, pd, th * 0.16f, pressed, d)
        cv.restore()
        text.typeface = medium
        text.textSize = size * 0.34f
        text.letterSpacing = 0.04f
        text.textAlign = Paint.Align.CENTER
        text.color = skin.text.toArgb()
        cv.save(); cv.rotate(-25f, cx, cy)
        cv.drawText(label, cx, cy + th / 2 + size * 0.36f, text)
        cv.restore()
        text.letterSpacing = 0f
    }

    /** Avançament ràpid: botó "fantasma" sobre el marc negre, o botó petit sobre la carcassa. */
    fun drawFastButton(cv: Canvas, skin: ConsoleSkin, size: Float, d: Float, pressed: Boolean, active: Boolean, accent: Int, onDark: Boolean) {
        val r = size * 0.4f
        val cx = size / 2; val cy = size / 2
        if (!onDark) {
            val rr = size * 0.44f
            val path = { grow: Float -> Path().apply { addCircle(cx, cy, rr + grow, Path.Direction.CW) } }
            seat(cv, skin, path, rr * 0.12f, d)
            solid(cv, skin, path, RectF(cx - rr, cy - rr, cx + rr, cy + rr), skin.faceLight.toArgb(), skin.faceDark.toArgb(), rr * 0.14f, pressed || active, d)
            fill.color = if (active) accent else skin.label.toArgb()
            for (k in 0..1) {
                val x0 = cx - rr * 0.36f + k * rr * 0.34f
                val p = Path().apply { moveTo(x0, cy - rr * 0.26f); lineTo(x0 + rr * 0.34f, cy); lineTo(x0, cy + rr * 0.26f); close() }
                cv.drawPath(p, fill)
            }
            return
        }
        if (active) {
            fill.color = OPAQUE; fill.shader = RadialGradient(cx, cy, r * 1.6f, (accent and 0x00FFFFFF) or 0x66000000, accent and 0x00FFFFFF, Shader.TileMode.CLAMP)
            cv.drawCircle(cx, cy, r * 1.6f, fill); fill.shader = null
        }
        // sobre la imatge del joc: discret perquè no molesti
        fill.color = if (pressed) 0x59000000 else 0x33000000
        cv.drawCircle(cx, cy, r, fill)
        stroke.color = if (active) accent else 0x4DFFFFFF; stroke.strokeWidth = 1.2f * d
        cv.drawCircle(cx, cy, r, stroke)
        fill.color = if (active) accent else 0x8CFFFFFF.toInt()
        for (k in 0..1) {
            val x0 = cx - r * 0.42f + k * r * 0.4f
            val p = Path().apply { moveTo(x0, cy - r * 0.3f); lineTo(x0 + r * 0.4f, cy); lineTo(x0, cy + r * 0.3f); close() }
            cv.drawPath(p, fill)
        }
    }

    // =====================================================================
    // Creu direccional
    // =====================================================================

    fun drawDPad(cv: Canvas, skin: ConsoleSkin, size: Float, d: Float, dirX: Float, dirY: Float) {
        val ds = size * 0.975f
        val off = (size - ds) / 2
        val a = ds / 3
        val rr = a * 0.16f
        val path = { grow: Float -> crossPath(off - grow, off - grow, a, grow, rr + grow) }
        val box = RectF(off, off, off + ds, off + ds)

        seat(cv, skin, path, a * 0.09f, d)
        val flat = skin.dpadStyle == DPadStyle.FLAT
        solid(
            cv, skin.copy(faceStyle = if (flat) FaceStyle.RUBBER else FaceStyle.CONVEX), path, box,
            skin.faceLight.toArgb(), skin.faceDark.toArgb(), a * (if (flat) 0.08f else 0.12f), false, d,
        )

        val cx = size / 2; val cy = size / 2
        // braç premut: s'enfonsa una mica
        if (dirX != 0f || dirY != 0f) {
            cv.save(); cv.clipPath(path(0f))
            fill.color = 0x1A000000
            if (dirX < 0) cv.drawRect(off, off + a, off + a, off + 2 * a, fill)
            if (dirX > 0) cv.drawRect(off + 2 * a, off + a, off + 3 * a, off + 2 * a, fill)
            if (dirY < 0) cv.drawRect(off + a, off, off + 2 * a, off + a, fill)
            if (dirY > 0) cv.drawRect(off + a, off + 2 * a, off + 2 * a, off + 3 * a, fill)
            cv.restore()
        }

        if (flat) {
            // fletxes en relleu i cercle central, com les creus de goma clàssiques
            listOf(0f to -1f, 0f to 1f, -1f to 0f, 1f to 0f).forEach { (dx, dy) ->
                val tipX = cx + dx * a * 1.22f; val tipY = cy + dy * a * 1.22f
                val bx = cx + dx * a * 0.92f; val by = cy + dy * a * 0.92f
                val px = -dy * a * 0.18f; val py = dx * a * 0.18f
                val p = Path().apply { moveTo(tipX, tipY); lineTo(bx + px, by + py); lineTo(bx - px, by - py); close() }
                fill.color = skin.markHighlight.toArgb(); cv.save(); cv.translate(0f, d); cv.drawPath(p, fill); cv.restore()
                fill.color = skin.mark.toArgb(); cv.drawPath(p, fill)
            }
            stroke.color = skin.mark.toArgb(); stroke.strokeWidth = 1.5f * d
            cv.drawCircle(cx, cy, a * 0.3f, stroke)
            return
        }
        // ranures gravades
        val ml = a * 0.36f; val inset = a * 0.32f
        mark(cv, skin, cx, off + inset, cx, off + inset + ml, d)
        mark(cv, skin, cx, off + 3 * a - inset - ml, cx, off + 3 * a - inset, d)
        mark(cv, skin, off + inset, cy, off + inset + ml, cy, d)
        mark(cv, skin, off + 3 * a - inset - ml, cy, off + 3 * a - inset, cy, d)
    }

    private fun crossPath(x: Float, y: Float, a: Float, g: Float, r: Float): Path = Path().apply {
        val e = 2 * g
        moveTo(x + a + r, y); lineTo(x + 2 * a + e - r, y); quadTo(x + 2 * a + e, y, x + 2 * a + e, y + r)
        lineTo(x + 2 * a + e, y + a)
        lineTo(x + 3 * a + e - r, y + a); quadTo(x + 3 * a + e, y + a, x + 3 * a + e, y + a + r)
        lineTo(x + 3 * a + e, y + 2 * a + e - r); quadTo(x + 3 * a + e, y + 2 * a + e, x + 3 * a + e - r, y + 2 * a + e)
        lineTo(x + 2 * a + e, y + 2 * a + e)
        lineTo(x + 2 * a + e, y + 3 * a + e - r); quadTo(x + 2 * a + e, y + 3 * a + e, x + 2 * a + e - r, y + 3 * a + e)
        lineTo(x + a + r, y + 3 * a + e); quadTo(x + a, y + 3 * a + e, x + a, y + 3 * a + e - r)
        lineTo(x + a, y + 2 * a + e)
        lineTo(x + r, y + 2 * a + e); quadTo(x, y + 2 * a + e, x, y + 2 * a + e - r)
        lineTo(x, y + a + r); quadTo(x, y + a, x + r, y + a)
        lineTo(x + a, y + a)
        lineTo(x + a, y + r); quadTo(x + a, y, x + a + r, y)
        close()
    }

    private fun mark(cv: Canvas, skin: ConsoleSkin, x1: Float, y1: Float, x2: Float, y2: Float, d: Float) {
        stroke.strokeCap = Paint.Cap.ROUND; stroke.strokeWidth = 2.2f * d
        stroke.color = skin.markHighlight.toArgb()
        cv.drawLine(x1 + 0.8f * d, y1 + d, x2 + 0.8f * d, y2 + d, stroke)
        stroke.color = skin.mark.toArgb()
        cv.drawLine(x1, y1, x2, y2, stroke)
        stroke.strokeCap = Paint.Cap.BUTT
    }

    // =====================================================================
    // Peces bàsiques del relleu
    // =====================================================================

    /** Forat a la carcassa on s'encaixa el botó (ombra interior). */
    private fun seat(cv: Canvas, skin: ConsoleSkin, path: (Float) -> Path, grow: Float, d: Float) {
        val hole = path(grow)
        fill.color = opaque(shade(skin.bodyBottom.toArgb(), -0.10f))
        cv.drawPath(hole, fill)
        cv.save()
        cv.clipPath(hole)
        stroke.color = 0xFF000000.toInt(); stroke.strokeWidth = 8 * d
        stroke.setShadowLayer(4 * d, 0f, 2 * d, 0x40000000)
        cv.drawPath(path(grow + 4 * d), stroke)
        stroke.clearShadowLayer()
        cv.restore()
        stroke.color = skin.rim.toArgb(); stroke.strokeWidth = d
        cv.drawPath(hole, stroke)
    }

    /** Peça sòlida: ombra difusa, paret amb gruix, cara amb degradat, reflex i bisell. */
    private fun solid(
        cv: Canvas, skin: ConsoleSkin, path: (Float) -> Path, box: RectF,
        light: Int, dark: Int, depth: Float, pressed: Boolean, d: Float,
    ) {
        val dd = if (pressed) depth * 0.35f else depth
        val shape = path(0f)

        // Ombres en dues capes, com la llum real:
        //  - ambient: àmplia i molt suau (llum difusa de l'habitació)
        //  - contacte: curta i més fosca, just sota la peça (on toca la carcassa)
        val sc = skin.shadow.toArgb()
        val lift = if (pressed) 0.35f else 1f
        fill.color = dark
        cv.save(); cv.translate(0f, dd * 0.6f)
        fill.setShadowLayer(depth * 4.5f * lift + d, 0f, depth * 1.8f * lift, withAlpha(sc, 0.55f))
        cv.drawPath(shape, fill)
        cv.restore()
        cv.save(); cv.translate(0f, dd * 0.9f)
        fill.setShadowLayer(depth * 1.1f + d * 0.5f, 0f, depth * 0.5f * lift, withAlpha(sc, 0.9f))
        cv.drawPath(shape, fill)
        cv.restore()
        fill.clearShadowLayer()

        // paret lateral (gruix del botó)
        cv.save(); cv.translate(0f, dd); fill.color = shade(dark, -0.18f); cv.drawPath(shape, fill); cv.restore()
        cv.save(); cv.translate(0f, dd * 0.5f); fill.color = shade(dark, -0.10f); cv.drawPath(shape, fill); cv.restore()

        // cara superior
        fill.color = OPAQUE; fill.shader = LinearGradient(
            0f, box.top, 0f, box.bottom,
            if (pressed) dark else light, if (pressed) shade(dark, -0.04f) else dark, Shader.TileMode.CLAMP,
        )
        cv.drawPath(shape, fill)
        fill.shader = null
        if (skin.faceStyle == FaceStyle.CONCAVE) {
            // còncau: el centre s'enfonsa (més fosc a dalt, llum a baix)
            val inner = RectF(box.left + box.width() * 0.12f, box.top + box.height() * 0.12f,
                box.right - box.width() * 0.12f, box.bottom - box.height() * 0.12f)
            fill.color = OPAQUE; fill.shader = LinearGradient(
                0f, inner.top, 0f, inner.bottom, shade(dark, -0.12f), shade(light, 0.06f), Shader.TileMode.CLAMP,
            )
            cv.drawOval(inner, fill); fill.shader = null
        }

        cv.save(); cv.clipPath(shape)
        // reflex especular
        val hx = box.left + box.width() * 0.35f; val hy = box.top + box.height() * 0.2f
        val hr = max(box.width(), box.height()) * 0.6f
        val spec = when {
            skin.faceStyle == FaceStyle.RUBBER -> 0x14FFFFFF          // goma: gairebé sense brillantor
            skin.faceStyle == FaceStyle.CONCAVE -> 0x33FFFFFF
            pressed -> 0x26FFFFFF
            luminance(dark) < 0.35f -> 0x33FFFFFF          // plàstic fosc: reflex més discret
            else -> 0x8CFFFFFF.toInt()
        }
        fill.color = OPAQUE; fill.shader = RadialGradient(hx, hy, hr, spec, 0x00FFFFFF, Shader.TileMode.CLAMP)
        cv.drawRect(box, fill)
        fill.shader = null
        // halo de les translúcides en prémer
        if (pressed && skin.glow != null) {
            val gc = skin.glow.toArgb()
            fill.color = OPAQUE; fill.shader = RadialGradient(box.centerX(), box.centerY(), hr, (gc and 0x00FFFFFF) or 0x59000000, gc and 0x00FFFFFF, Shader.TileMode.CLAMP)
            cv.drawRect(box, fill); fill.shader = null
        }
        // bisell: llum a dalt, ombra a baix
        stroke.strokeWidth = 2.4f * d
        stroke.color = OPAQUE; stroke.shader = LinearGradient(
            0f, box.top, 0f, box.bottom,
            intArrayOf(0xE6FFFFFF.toInt(), 0x00FFFFFF, 0x1A000000), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP,
        )
        cv.drawPath(path(-0.6f * d), stroke)
        stroke.shader = null
        cv.restore()

        stroke.color = skin.faceBorder.toArgb(); stroke.strokeWidth = d
        cv.drawPath(shape, stroke)
    }

    private val PS_SYMBOLS = setOf("○", "✕", "△", "□")

    private fun engravedText(cv: Canvas, label: String, x: Float, y: Float, size: Float, color: Color, tf: Typeface, d: Float, face: Int) {
        text.typeface = tf
        text.textSize = size
        text.textAlign = Paint.Align.CENTER
        val fm = text.fontMetrics
        val baseline = y - (fm.ascent + fm.descent) / 2
        val c = readable(color.toArgb(), face)
        // relleu gravat: una línia de llum (o d'ombra, si la lletra és clara) just a sota
        text.color = when {
            luminance(face) < 0.35f -> 0x10FFFFFF          // plàstic fosc: gairebé imperceptible
            luminance(c) > luminance(face) -> 0x33000000    // lletra clara sobre color: ombra
            else -> 0xCCFFFFFF.toInt()                      // plàstic clar: línia de llum
        }
        cv.drawText(label, x, baseline + 1.1f * d, text)
        text.color = c
        cv.drawText(label, x, baseline, text)
    }

    private fun drawGear(cv: Canvas, cx: Float, cy: Float, r: Float, color: Int) {
        stroke.color = color; stroke.strokeWidth = r * 0.28f
        cv.drawCircle(cx, cy, r * 0.55f, stroke)
        stroke.strokeCap = Paint.Cap.ROUND; stroke.strokeWidth = r * 0.3f
        for (i in 0 until 8) {
            val ang = Math.PI * 2 * i / 8
            val c1 = cos(ang).toFloat(); val s1 = sin(ang).toFloat()
            cv.drawLine(cx + c1 * r * 0.8f, cy + s1 * r * 0.8f, cx + c1 * r, cy + s1 * r, stroke)
        }
        stroke.strokeCap = Paint.Cap.BUTT
    }

    // =====================================================================
    // Textures
    // =====================================================================

    private fun drawCircuit(cv: Canvas, w: Float, h: Float, d: Float, color: Int) {
        val rnd = Random(7)
        val st = 12 * d
        stroke.color = color; stroke.strokeWidth = 1.3f * d; stroke.strokeCap = Paint.Cap.ROUND
        fill.color = color
        repeat(80) {
            var x = rnd.nextInt((w / st).toInt() + 1) * st
            var y = rnd.nextInt((h / st).toInt() + 1) * st
            val p = Path().apply { moveTo(x, y) }
            repeat(2 + rnd.nextInt(4)) {
                val l = (1 + rnd.nextInt(4)) * st
                when (rnd.nextInt(4)) { 0 -> x += l; 1 -> y += l; 2 -> { x += l; y += l }; else -> { x -= l; y += l } }
                p.lineTo(x, y)
            }
            cv.drawPath(p, stroke)
            cv.drawCircle(x, y, 2.4f * d, fill)
        }
        fill.color = 0xE6202024.toInt()
        repeat(6) {
            val x = rnd.nextFloat() * w; val y = rnd.nextFloat() * h
            cv.drawRoundRect(RectF(x, y, x + (30 + rnd.nextInt(30)) * d, y + (18 + rnd.nextInt(18)) * d), 2 * d, 2 * d, fill)
        }
        stroke.strokeCap = Paint.Cap.BUTT
    }

    private fun drawPattern(cv: Canvas, skin: ConsoleSkin, w: Float, h: Float, d: Float) {
        val c = skin.patternColor.toArgb()
        val rnd = Random(skin.pattern.ordinal * 7919L + 17)
        when (skin.pattern) {
            Pattern.NONE -> Unit
            Pattern.CARBON -> {
                fill.color = c
                val t = 4 * d
                var y = 0f; var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) 0f else t
                    while (x < w) { cv.drawRect(x, y, x + t, y + t, fill); x += t * 2 }
                    y += t; row++
                }
            }
            Pattern.DOTS -> {
                fill.color = c
                val s = 16 * d
                var y = s / 2; var row = 0
                while (y < h) {
                    var x = if (row % 2 == 0) s / 2 else s
                    while (x < w) { cv.drawCircle(x, y, 1.5f * d, fill); x += s }
                    y += s * 0.87f; row++
                }
            }
            Pattern.PETALS -> {
                fill.color = c
                repeat(45) {
                    val x = rnd.nextFloat() * w; val y = rnd.nextFloat() * h
                    val s = (5 + rnd.nextFloat() * 8) * d
                    cv.save(); cv.rotate(rnd.nextFloat() * 360f, x, y)
                    cv.drawOval(RectF(x - s, y - s * 0.45f, x + s, y + s * 0.45f), fill)
                    cv.restore()
                }
            }
            Pattern.WAVES -> {
                val r = 22 * d
                var row = 0; var y = -r
                stroke.color = c; stroke.strokeWidth = 1.2f * d
                while (y < h + r) {
                    var x = if (row % 2 == 0) 0f else r
                    fill.color = lerpColor(skin.bodyTop.toArgb(), skin.bodyBottom.toArgb(), (y / h).coerceIn(0f, 1f))
                    while (x < w + r) {
                        cv.drawCircle(x, y, r, fill)
                        for (k in 1..4) cv.drawCircle(x, y, r * k / 4.3f, stroke)
                        x += r * 2
                    }
                    y += r / 2; row++
                }
            }
            Pattern.STARS -> repeat(160) {
                fill.color = withAlpha(c, 0.2f + rnd.nextFloat() * 0.8f)
                cv.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h, (0.5f + rnd.nextFloat() * 1.2f) * d, fill)
            }
            Pattern.BRUSHED -> {
                stroke.color = c; stroke.strokeWidth = 0.7f * d
                var y = 0f
                while (y < h) { cv.drawLine(0f, y, w, y, stroke); y += (1.2f + rnd.nextFloat() * 2.5f) * d }
            }
        }
    }

    companion object {
        /** Amb un shader, Android multiplica per l'alfa del color: cal que sigui opac. */
        private const val OPAQUE = 0xFF000000.toInt()

        @Volatile private var instance: SkinPainter? = null
        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: SkinPainter(context.applicationContext).also { instance = it }
        }

        private fun typeface(context: Context, weight: Int): Typeface {
            val base = runCatching { ResourcesCompat.getFont(context, R.font.exo2) }.getOrNull() ?: Typeface.DEFAULT
            return if (android.os.Build.VERSION.SDK_INT >= 28) Typeface.create(base, weight, false) else base
        }

        fun shade(color: Int, f: Float): Int {
            val a = color ushr 24
            val t = if (f > 0) 255 else 0
            val k = abs(f)
            fun ch(v: Int) = (v + (t - v) * k).toInt().coerceIn(0, 255)
            return (a shl 24) or (ch((color shr 16) and 0xFF) shl 16) or (ch((color shr 8) and 0xFF) shl 8) or ch(color and 0xFF)
        }

        /** Si la lletra no es distingeix prou del botó, l'aclareix o l'enfosqueix. */
        fun readable(label: Int, face: Int): Int {
            val lf = luminance(face)
            if (abs(luminance(label) - lf) >= 0.28f) return label
            return if (lf < 0.5f) 0xD9E8E8EE.toInt() else 0xD9303038.toInt()
        }

        fun opaque(color: Int) = color or (0xFF shl 24)
        fun withAlpha(color: Int, a: Float) = (((color ushr 24) * a).toInt() shl 24) or (color and 0x00FFFFFF)

        fun luminance(color: Int): Float {
            val r = (color shr 16) and 0xFF; val g = (color shr 8) and 0xFF; val b = color and 0xFF
            return (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        }

        fun lerpColor(a: Int, b: Int, t: Float): Int {
            fun ch(s: Int): Int {
                val x = (a shr s) and 0xFF; val y = (b shr s) and 0xFF
                return (x + (y - x) * t).toInt().coerceIn(0, 255)
            }
            return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
        }
    }
}
