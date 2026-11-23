package cat.kirito.retronin.skins

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import java.util.Random

fun Color.lighten(f: Float) = lerp(this, Color.White, f)
fun Color.darken(f: Float) = lerp(this, Color.Black, f)

// ======================================================================
// Carcassa
// ======================================================================

/**
 * Dibuixa la carcassa de la consola sencera deixant un forat transparent
 * on va la imatge del joc (per sota hi ha la vista OpenGL).
 */
fun DrawScope.drawConsoleBody(
    skin: ConsoleSkin,
    screen: Rect,
    measurer: TextMeasurer?,
    portrait: Boolean,
) {
    val dp = density
    val bezelPad = skin.bezelPaddingDp * dp
    val bezelRect = Rect(screen.left - bezelPad, screen.top - bezelPad, screen.right + bezelPad, screen.bottom + bezelPad)
    val hole = Path().apply { addRect(screen) }

    clipPath(hole, ClipOp.Difference) {
        // 1) Base i textura
        if (skin.bodyAlpha < 1f) {
            // Translúcida: primer "l'interior" (circuit), després la carcassa semitransparent
            drawRect(Color(0xFF0B0B0E))
            drawPattern(skin.pattern, skin.patternColor, screen, skin.bodyTop, skin.bodyBottom)
            drawRect(Brush.verticalGradient(listOf(skin.bodyTop, skin.bodyBottom)), alpha = skin.bodyAlpha)
        } else {
            drawRect(Brush.verticalGradient(listOf(skin.bodyTop, skin.bodyBottom)))
            drawPattern(skin.pattern, skin.patternColor, screen, skin.bodyTop, skin.bodyBottom)
        }

        // 2) Reflex diagonal
        if (skin.sheen > 0f) {
            drawRect(
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = skin.sheen * 0.6f),
                    0.35f to Color.White.copy(alpha = 0f),
                    0.7f to Color.Transparent,
                    1f to Color.White.copy(alpha = skin.sheen * 0.25f),
                    start = Offset.Zero, end = Offset(size.width, size.height),
                )
            )
        }

        // 3) Vora de la "consola" (simula el cantell de la carcassa)
        if (skin.edgeHighlight.alpha > 0f) {
            val inset = 3 * dp
            drawRoundRect(
                skin.edgeHighlight,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(34 * dp),
                style = Stroke(1.5f * dp),
            )
        }

        // 4) Marc de les pantalles
        val radius = CornerRadius(skin.bezelRadiusDp * dp)
        if (skin.bezelPaddingDp > 0f || skin.bezel.alpha > 0f) {
            // ombra suau del marc
            drawRoundRect(
                Color.Black.copy(alpha = 0.25f),
                topLeft = bezelRect.topLeft + Offset(0f, 3 * dp),
                size = bezelRect.size, cornerRadius = radius,
            )
            drawRoundRect(skin.bezel, bezelRect.topLeft, bezelRect.size, radius)
            if (skin.bezelEdge.alpha > 0f) {
                drawRoundRect(skin.bezelEdge, bezelRect.topLeft, bezelRect.size, radius, style = Stroke(1.5f * dp))
            }
            // separació entre les dues pantalles (frontissa)
            if (portrait) {
                val midY = screen.top + screen.height / 2
                drawLine(skin.bezel, Offset(screen.left, midY), Offset(screen.right, midY), strokeWidth = 2 * dp)
            }
        }

        // 5) LED
        skin.led?.let { led ->
            val c = Offset(bezelRect.left + 12 * dp, bezelRect.bottom + 10 * dp)
            drawCircle(Brush.radialGradient(listOf(led.copy(alpha = 0.6f), Color.Transparent), c, 9 * dp), 9 * dp, c)
            drawCircle(led, 2.6f * dp, c)
        }

        // 6) Altaveu
        if (skin.speakerGrill) {
            val baseX = if (portrait) size.width - 34 * dp else size.width - 30 * dp
            val baseY = if (portrait) size.height - 30 * dp else 24 * dp
            for (r in 0 until 3) for (c in 0 until 4) {
                drawCircle(
                    skin.bodyBottom.darken(0.35f), 1.8f * dp,
                    Offset(baseX - c * 6 * dp, baseY - r * 6 * dp),
                )
            }
        }

        // 7) Logo i segell
        if (measurer != null && skin.logo != null) {
            val layout = measurer.measure(
                skin.logo,
                TextStyle(
                    color = skin.logoColor, fontSize = (10 * dp / density / fontScale).sp,
                    fontWeight = FontWeight.Bold, letterSpacing = (2.5f).sp,
                ),
            )
            val pos = if (portrait) {
                Offset((size.width - layout.size.width) / 2, bezelRect.bottom + 7 * dp)
            } else {
                Offset((bezelRect.left - layout.size.width) / 2, size.height * 0.30f)
            }
            drawText(layout, topLeft = pos)
            skin.seal?.let { seal ->
                val s = 14 * dp
                val sealPos = Offset(pos.x + layout.size.width + 6 * dp, pos.y + (layout.size.height - s) / 2)
                drawRoundRect(seal, sealPos, Size(s, s), CornerRadius(3 * dp))
                drawRoundRect(
                    Color.White.copy(alpha = 0.7f), sealPos + Offset(3 * dp, 3 * dp),
                    Size(s - 6 * dp, s - 6 * dp), CornerRadius(1.5f * dp), style = Stroke(1.2f * dp),
                )
            }
        }
    }
}

// ======================================================================
// Textures
// ======================================================================

private fun DrawScope.drawPattern(pattern: Pattern, color: Color, screen: Rect, bgTop: Color, bgBottom: Color) {
    val dp = density
    val w = size.width; val h = size.height
    val rnd = Random(pattern.ordinal * 7919L + 17)
    when (pattern) {
        Pattern.NONE -> Unit

        Pattern.CARBON -> {
            val t = 5 * dp
            var row = 0
            var y = 0f
            while (y < h) {
                var x = if (row % 2 == 0) 0f else t
                while (x < w) {
                    drawRect(color, Offset(x, y), Size(t, t))
                    x += t * 2
                }
                y += t; row++
            }
        }

        Pattern.DOTS -> {
            val s = 16 * dp
            var y = s / 2; var row = 0
            while (y < h) {
                var x = if (row % 2 == 0) s / 2 else s
                while (x < w) { drawCircle(color, 1.6f * dp, Offset(x, y)); x += s }
                y += s * 0.87f; row++
            }
        }

        Pattern.PETALS -> repeat(55) {
            val c = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
            val s = (6 + rnd.nextFloat() * 10) * dp
            rotate(rnd.nextFloat() * 360f, c) {
                drawOval(color, topLeft = c - Offset(s, s / 2), size = Size(s * 2, s))
                drawOval(color.copy(alpha = color.alpha * 0.6f), topLeft = c - Offset(s / 2, s * 0.9f), size = Size(s, s * 1.8f))
            }
        }

        Pattern.CIRCUIT -> {
            val step = 14 * dp
            repeat(70) {
                var x = (rnd.nextInt((w / step).toInt() + 1)) * step
                var y = (rnd.nextInt((h / step).toInt() + 1)) * step
                val path = Path().apply { moveTo(x, y) }
                val segs = 2 + rnd.nextInt(4)
                repeat(segs) {
                    val len = (1 + rnd.nextInt(4)) * step
                    when (rnd.nextInt(4)) {
                        0 -> x += len
                        1 -> y += len
                        2 -> { x += len; y += len }
                        else -> { x -= len; y += len }
                    }
                    path.lineTo(x, y)
                }
                drawPath(path, color, style = Stroke(1.6f * dp, cap = StrokeCap.Round))
                drawCircle(color, 3 * dp, Offset(x, y))
                drawCircle(Color(0xFF0B0B0E), 1.4f * dp, Offset(x, y))
            }
            // xips
            repeat(5) {
                val tl = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
                val sz = Size((24 + rnd.nextInt(30)) * dp, (16 + rnd.nextInt(20)) * dp)
                drawRoundRect(color.copy(alpha = color.alpha * 0.8f), tl, sz, CornerRadius(2 * dp))
            }
        }

        Pattern.WOOD -> {
            var y = 0f
            while (y < h) {
                val path = Path()
                val amp = (2 + rnd.nextFloat() * 4) * dp
                val freq = 0.004f + rnd.nextFloat() * 0.006f
                val phase = rnd.nextFloat() * 6f
                path.moveTo(0f, y)
                var x = 0f
                while (x <= w) {
                    path.lineTo(x, y + amp * sin(x * freq / dp * dp + phase))
                    x += 8 * dp
                }
                drawPath(path, color, style = Stroke((0.8f + rnd.nextFloat() * 1.6f) * dp))
                y += (5 + rnd.nextFloat() * 6) * dp
            }
        }

        Pattern.WAVES -> {
            // Seigaiha (onades japoneses): escates de cercles concèntrics
            val r = 22 * dp
            var row = 0
            var y = -r
            while (y < h + r) {
                var x = if (row % 2 == 0) 0f else r
                while (x < w + r) {
                    val c = Offset(x, y)
                    // tapa la fila anterior perquè quedi l'efecte d'escata
                    drawCircle(Color.Black.copy(alpha = 0.18f), r * 1.04f, c)
                    drawCircle(lerp(bgTop, bgBottom, (y / h).coerceIn(0f, 1f)), r, c)
                    for (k in 1..4) drawCircle(color, r * k / 4.3f, c, style = Stroke(1.3f * dp))
                    x += r * 2
                }
                y += r / 2; row++
            }
        }

        Pattern.SYNTH_GRID -> {
            val horizonY = if (h > w) screen.bottom else h * 0.5f
            val vp = Offset(w / 2, horizonY)
            // sol
            drawCircle(
                Brush.verticalGradient(listOf(Color(0x66FFE53B), Color(0x55FF2E97)), horizonY - 90 * dp, horizonY),
                70 * dp, Offset(w / 2, horizonY),
            )
            var i = 1f
            while (true) {
                val y = horizonY + (i * i) * 3 * dp
                if (y > h) break
                drawLine(color, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f * dp)
                i += 1f
            }
            for (k in -12..12) {
                drawLine(color, vp, Offset(w / 2 + k * w / 6, h), strokeWidth = 1.2f * dp)
            }
        }

        Pattern.STARS -> repeat(160) {
            val c = Offset(rnd.nextFloat() * w, rnd.nextFloat() * h)
            val a = 0.2f + rnd.nextFloat() * 0.8f
            val s = (0.6f + rnd.nextFloat() * 1.4f) * dp
            drawCircle(color.copy(alpha = color.alpha * a), s, c)
            if (rnd.nextFloat() < 0.08f) {
                val l = s * 5
                drawLine(color.copy(alpha = a * 0.6f), c - Offset(l, 0f), c + Offset(l, 0f), strokeWidth = 0.8f * dp)
                drawLine(color.copy(alpha = a * 0.6f), c - Offset(0f, l), c + Offset(0f, l), strokeWidth = 0.8f * dp)
            }
        }

        Pattern.BRUSHED -> {
            var y = 0f
            while (y < h) {
                drawLine(color.copy(alpha = color.alpha * (0.3f + rnd.nextFloat())), Offset(0f, y), Offset(w, y), strokeWidth = 0.7f * dp)
                y += (1.2f + rnd.nextFloat() * 2.5f) * dp
            }
        }

        Pattern.PIXELS -> {
            val s = 8 * dp
            repeat(260) {
                val x = rnd.nextInt((w / s).toInt() + 1) * s
                val y = rnd.nextInt((h / s).toInt() + 1) * s
                drawRect(color.copy(alpha = color.alpha * (0.3f + rnd.nextFloat())), Offset(x, y), Size(s, s))
            }
        }
    }
}

// ======================================================================
// Botons
// ======================================================================

fun DrawScope.drawRoundButton(
    skin: ConsoleSkin,
    face: Color,
    label: String?,
    labelColor: Color,
    pressed: Boolean,
    measurer: TextMeasurer,
    center: Offset = this.center,
    radius: Float = size.minDimension / 2 * 0.92f,
) {
    val dp = density
    val r = if (pressed && skin.buttonKind == ButtonKind.CONVEX) radius * 0.96f else radius
    when (skin.buttonKind) {
        ButtonKind.CONVEX -> {
            if (!pressed) drawCircle(Color.Black.copy(alpha = 0.28f), r, center + Offset(0f, r * 0.1f))
            drawCircle(
                Brush.radialGradient(
                    listOf(face.lighten(0.22f), face, face.darken(0.18f)),
                    center = center - Offset(r * 0.3f, r * 0.35f), radius = r * 1.5f,
                ),
                r, center,
            )
            drawCircle(face.darken(0.22f), r, center, style = Stroke(r * 0.05f))
            if (!pressed) {
                drawOval(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                        startY = center.y - r * 0.85f, endY = center.y,
                    ),
                    topLeft = center - Offset(r * 0.62f, r * 0.86f), size = Size(r * 1.24f, r * 0.8f),
                )
            } else drawCircle(skin.pressedTint, r, center)
        }
        ButtonKind.FLAT -> {
            drawCircle(Color.Black.copy(alpha = 0.22f), r, center + Offset(0f, 2 * dp))
            drawCircle(if (pressed) face.darken(0.2f) else face, r, center)
        }
        ButtonKind.OUTLINE -> {
            if (pressed) drawCircle(face.copy(alpha = 0.3f), r, center)
            drawCircle(face, r - dp, center, style = Stroke(1.6f * dp))
        }
        ButtonKind.GLASS -> {
            drawCircle(face.copy(alpha = if (pressed) 0.85f else 0.55f), r, center)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                    center = center - Offset(r * 0.35f, r * 0.4f), radius = r * 0.8f,
                ), r, center,
            )
            drawCircle(Color.White.copy(alpha = 0.45f), r, center, style = Stroke(1.2f * dp))
            if (pressed && skin.glow != null) drawGlow(skin.glow, center, r)
        }
        ButtonKind.NEON -> {
            for (i in 3 downTo 1) drawCircle(face.copy(alpha = 0.10f), r, center, style = Stroke(i * 4 * dp))
            if (pressed) drawCircle(face.copy(alpha = 0.3f), r, center)
            drawCircle(face, r, center, style = Stroke(2 * dp))
        }
    }
    if (label != null) drawLabel(label, labelColor, center, r * 0.95f, measurer, engraved = skin.buttonKind == ButtonKind.CONVEX)
}

private fun DrawScope.drawGlow(color: Color, center: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.5f), Color.Transparent), center, r * 1.6f), r * 1.6f, center)
}

private fun DrawScope.drawLabel(
    text: String, color: Color, center: Offset, size: Float, measurer: TextMeasurer, engraved: Boolean,
) {
    val style = TextStyle(color = color, fontSize = (size / density / fontScale).sp, fontWeight = FontWeight.Medium)
    val layout = measurer.measure(text, style)
    val pos = Offset(center.x - layout.size.width / 2, center.y - layout.size.height / 2)
    if (engraved) {
        drawText(measurer.measure(text, style.copy(color = Color.White.copy(alpha = 0.5f))), topLeft = pos + Offset(0f, density))
    }
    drawText(layout, topLeft = pos)
}

/** START / SELECT: botó petit en forma de càpsula. */
fun DrawScope.drawPillButton(skin: ConsoleSkin, label: String, pressed: Boolean, measurer: TextMeasurer) {
    val dp = density
    val h = size.height * 0.36f
    val tl = Offset(size.width * 0.06f, (size.height - h) / 2)
    val sz = Size(size.width * 0.88f, h)
    val cr = CornerRadius(h / 2)
    val face = skin.buttonFace
    when (skin.buttonKind) {
        ButtonKind.OUTLINE, ButtonKind.NEON -> {
            if (pressed) drawRoundRect(face.copy(alpha = 0.3f), tl, sz, cr)
            drawRoundRect(face, tl, sz, cr, style = Stroke(1.5f * dp))
        }
        ButtonKind.GLASS -> {
            drawRoundRect(face.copy(alpha = if (pressed) 0.85f else 0.55f), tl, sz, cr)
            drawRoundRect(Color.White.copy(alpha = 0.45f), tl, sz, cr, style = Stroke(1.2f * dp))
        }
        else -> {
            if (!pressed) drawRoundRect(Color.Black.copy(alpha = 0.25f), tl + Offset(0f, 2 * dp), sz, cr)
            drawRoundRect(
                Brush.verticalGradient(listOf(face.lighten(0.15f), face.darken(if (pressed) 0.25f else 0.08f)), tl.y, tl.y + h),
                tl, sz, cr,
            )
        }
    }
    drawLabel(label, skin.buttonLabel, center, h * 0.55f, measurer, engraved = false)
}

/** L / R: pestanyes laterals arrodonides. */
fun DrawScope.drawShoulderButton(skin: ConsoleSkin, label: String, pressed: Boolean, measurer: TextMeasurer) {
    val dp = density
    val tl = Offset(size.width * 0.12f, size.height * 0.04f)
    val sz = Size(size.width * 0.76f, size.height * 0.92f)
    val cr = CornerRadius(size.width * 0.2f)
    val face = skin.buttonFace
    when (skin.buttonKind) {
        ButtonKind.OUTLINE, ButtonKind.NEON -> {
            if (pressed) drawRoundRect(face.copy(alpha = 0.3f), tl, sz, cr)
            drawRoundRect(face, tl, sz, cr, style = Stroke(1.6f * dp))
        }
        ButtonKind.GLASS -> {
            drawRoundRect(face.copy(alpha = if (pressed) 0.85f else 0.55f), tl, sz, cr)
            drawRoundRect(Color.White.copy(alpha = 0.45f), tl, sz, cr, style = Stroke(1.2f * dp))
        }
        else -> {
            if (!pressed) drawRoundRect(Color.Black.copy(alpha = 0.25f), tl + Offset(2 * dp, 2 * dp), sz, cr)
            drawRoundRect(
                Brush.horizontalGradient(listOf(face.lighten(0.15f), face, face.darken(0.12f)), tl.x, tl.x + sz.width),
                tl, sz, cr,
            )
            drawRoundRect(face.darken(0.2f), tl, sz, cr, style = Stroke(1f * dp))
            if (pressed) drawRoundRect(skin.pressedTint, tl, sz, cr)
        }
    }
    drawLabel(label, skin.buttonLabel, center, size.width * 0.32f, measurer, engraved = skin.buttonKind == ButtonKind.CONVEX)
}

/** Menú (icona de tres ratlles) i avançament ràpid (doble fletxa). */
fun DrawScope.drawIconButton(skin: ConsoleSkin, isMenu: Boolean, pressed: Boolean, active: Boolean, measurer: TextMeasurer) {
    val r = size.minDimension / 2 * 0.8f
    drawRoundButton(skin, skin.buttonFace, null, skin.buttonLabel, pressed || active, measurer, radius = r)
    val c = center
    val col = if (active) (skin.glow ?: skin.buttonLabel) else skin.buttonLabel
    val sw = r * 0.12f
    if (isMenu) {
        for (k in -1..1) {
            val y = c.y + k * r * 0.3f
            drawLine(col, Offset(c.x - r * 0.4f, y), Offset(c.x + r * 0.4f, y), sw, StrokeCap.Round)
        }
    } else {
        for (k in 0..1) {
            val x0 = c.x - r * 0.42f + k * r * 0.4f
            val p = Path().apply {
                moveTo(x0, c.y - r * 0.32f); lineTo(x0 + r * 0.4f, c.y); lineTo(x0, c.y + r * 0.32f); close()
            }
            drawPath(p, col)
        }
    }
}

// ======================================================================
// Creu direccional
// ======================================================================

fun DrawScope.drawDPad(skin: ConsoleSkin, dir: Offset) {
    val dp = density
    val w = size.width; val h = size.height
    val arm = w / 3
    val r = arm * 0.18f
    val cross = Path().apply {
        addRoundRect(RoundRect(Rect(arm, 0f, 2 * arm, h), CornerRadius(r)))
        addRoundRect(RoundRect(Rect(0f, arm, w, 2 * arm), CornerRadius(r)))
    }
    val outline = crossOutline(w, h)
    val color = skin.dpadColor
    val c = Offset(w / 2, h / 2)

    when (skin.dpadKind) {
        DPadKind.CROSS_3D -> {
            withTransform({ translate(0f, 4 * dp) }) { drawPath(cross, Color.Black.copy(alpha = 0.3f)) }
            drawPath(cross, Brush.verticalGradient(listOf(color.lighten(0.18f), color, color.darken(0.15f))))
            drawPath(outline, color.darken(0.25f), style = Stroke(1.2f * dp))
            // concavitat central
            drawCircle(
                Brush.radialGradient(listOf(color.darken(0.12f), color.lighten(0.05f)), c, arm * 0.5f),
                arm * 0.42f, c,
            )
            // ranures de cada braç
            val m = skin.dpadMark
            val l = arm * 0.42f
            drawLine(m, Offset(c.x, arm * 0.25f), Offset(c.x, arm * 0.25f + l), 2.5f * dp, StrokeCap.Round)
            drawLine(m, Offset(c.x, h - arm * 0.25f - l), Offset(c.x, h - arm * 0.25f), 2.5f * dp, StrokeCap.Round)
            drawLine(m, Offset(arm * 0.25f, c.y), Offset(arm * 0.25f + l, c.y), 2.5f * dp, StrokeCap.Round)
            drawLine(m, Offset(w - arm * 0.25f - l, c.y), Offset(w - arm * 0.25f, c.y), 2.5f * dp, StrokeCap.Round)
        }
        DPadKind.CROSS_FLAT -> {
            withTransform({ translate(0f, 2 * dp) }) { drawPath(cross, Color.Black.copy(alpha = 0.22f)) }
            drawPath(cross, color)
            drawArrows(skin.dpadMark, c, arm, filled = true)
        }
        DPadKind.CROSS_OUTLINE -> {
            drawPath(outline, color, style = Stroke(1.6f * dp))
            drawArrows(skin.dpadMark, c, arm, filled = false)
        }
        DPadKind.CROSS_NEON -> {
            for (i in 3 downTo 1) drawPath(outline, color.copy(alpha = 0.1f), style = Stroke(i * 4 * dp))
            drawPath(outline, color, style = Stroke(2 * dp))
            drawArrows(skin.dpadMark, c, arm, filled = true)
        }
    }

    // braç premut: ombrejat
    if (dir != Offset.Zero) {
        val tint = skin.glow?.copy(alpha = 0.35f) ?: Color.Black.copy(alpha = 0.18f)
        if (dir.x != 0f) {
            val left = if (dir.x < 0) 0f else 2 * arm
            drawRoundRect(tint, Offset(left, arm), Size(arm, arm), CornerRadius(r))
        }
        if (dir.y != 0f) {
            val top = if (dir.y < 0) 0f else 2 * arm
            drawRoundRect(tint, Offset(arm, top), Size(arm, arm), CornerRadius(r))
        }
    }
}

private fun crossOutline(w: Float, h: Float): Path {
    val a = w / 3
    return Path().apply {
        moveTo(a, 0f); lineTo(2 * a, 0f); lineTo(2 * a, a); lineTo(w, a); lineTo(w, 2 * a)
        lineTo(2 * a, 2 * a); lineTo(2 * a, h); lineTo(a, h); lineTo(a, 2 * a); lineTo(0f, 2 * a)
        lineTo(0f, a); lineTo(a, a); close()
    }
}

private fun DrawScope.drawArrows(color: Color, c: Offset, arm: Float, filled: Boolean) {
    val t = arm * 0.22f
    listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f)).forEach { d ->
        val tip = c + d * (arm * 1.22f)
        val base = c + d * (arm * 0.92f)
        val perp = Offset(-d.y, d.x) * t
        val p = Path().apply {
            moveTo(tip.x, tip.y); lineTo(base.x + perp.x, base.y + perp.y); lineTo(base.x - perp.x, base.y - perp.y); close()
        }
        if (filled) drawPath(p, color) else drawPath(p, color, style = Stroke(1.4f * density))
    }
}

@Suppress("unused")
private val TAU = (2 * PI).toFloat()
@Suppress("unused")
private fun clamp(v: Float, a: Float, b: Float) = max(a, min(b, v))
