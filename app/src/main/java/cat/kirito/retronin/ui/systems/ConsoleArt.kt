package cat.kirito.retronin.ui.systems

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import cat.kirito.retronin.skins.ConsoleSkin
import cat.kirito.retronin.skins.Skins
import cat.kirito.retronin.systems.GameSystem

/** Forma general de cada consola (il·lustració pròpia, sense logos ni marques). */
private enum class Form { CLAMSHELL, VERTICAL, WIDE, CART_CONSOLE, DISC_CONSOLE, CABINET }

private fun formOf(s: GameSystem) = when (s) {
    GameSystem.NDS, GameSystem.N3DS -> Form.CLAMSHELL
    GameSystem.GB, GameSystem.GBC, GameSystem.NGP, GameSystem.NGPC -> Form.VERTICAL
    GameSystem.GBA, GameSystem.GG, GameSystem.PSP, GameSystem.WS, GameSystem.WSC, GameSystem.LYNX -> Form.WIDE
    GameSystem.PSX, GameSystem.SEGACD -> Form.DISC_CONSOLE
    GameSystem.ARCADE -> Form.CABINET
    else -> Form.CART_CONSOLE
}

/**
 * Il·lustració de la consola amb els colors de la seva skin. Cada forma té els
 * seus detalls (pantalles, creu, botons de colors, ranura de cartutx o de disc).
 */
@Composable
fun ConsoleArt(system: GameSystem, modifier: Modifier = Modifier) {
    val skin = Skins.byId(system.defaultSkin)
    Canvas(modifier) {
        when (formOf(system)) {
            Form.CLAMSHELL -> clamshell(skin, system == GameSystem.N3DS)
            Form.VERTICAL -> vertical(skin)
            Form.WIDE -> wide(skin, system)
            Form.CART_CONSOLE -> cartConsole(skin, system)
            Form.DISC_CONSOLE -> discConsole(skin)
            Form.CABINET -> cabinet(skin)
        }
    }
}

// ---------------------------------------------------------------- peces

private fun solidColor(c: Color) = c.copy(alpha = 1f)

/** Cos amb ombra, degradat i llum al cantell. */
private fun DrawScope.body(r: Rect, radius: Float, skin: ConsoleSkin) {
    val top = solidColor(skin.bodyTop); val bottom = solidColor(skin.bodyBottom)
    // ombra suau
    for (i in 3 downTo 1) {
        drawRoundRect(
            Color.Black.copy(alpha = 0.10f), Offset(r.left - i * 2f, r.top + i * 4f),
            Size(r.width + i * 4f, r.height + i * 2f), CornerRadius(radius + i * 2f),
        )
    }
    drawRoundRect(Brush.verticalGradient(listOf(top, bottom), r.top, r.bottom), r.topLeft, r.size, CornerRadius(radius))
    // reflex superior
    drawRoundRect(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), r.top, r.top + r.height * 0.35f),
        r.topLeft, r.size, CornerRadius(radius),
    )
    // cantell: més marcat si la consola és fosca (així es veu sobre qualsevol fons)
    val dark = (top.luminance() + bottom.luminance()) / 2 < 0.3f
    drawRoundRect(
        Color.White.copy(alpha = if (dark) 0.55f else 0.4f), r.topLeft, r.size, CornerRadius(radius),
        style = Stroke(if (dark) 2f else 1.4f),
    )
}

/** Pantalla encesa amb una posta de sol en miniatura. */
private fun DrawScope.screen(r: Rect, frame: Color, radius: Float = r.height * 0.08f) {
    val pad = r.height * 0.09f
    drawRoundRect(solidColor(frame), r.topLeft, r.size, CornerRadius(radius))
    val s = Rect(r.left + pad, r.top + pad, r.right - pad, r.bottom - pad)
    drawRoundRect(
        Brush.verticalGradient(
            0f to Color(0xFF232A63), 0.55f to Color(0xFFB4508C), 0.8f to Color(0xFFF2709C), 1f to Color(0xFFFFB36B),
            startY = s.top, endY = s.bottom,
        ),
        s.topLeft, s.size, CornerRadius(radius * 0.5f),
    )
    drawCircle(Color(0xFFFFD98E), s.height * 0.16f, Offset(s.left + s.width * 0.62f, s.top + s.height * 0.68f))
    val m = Path().apply {
        moveTo(s.left, s.bottom); lineTo(s.left, s.top + s.height * 0.78f)
        lineTo(s.left + s.width * 0.3f, s.top + s.height * 0.6f); lineTo(s.left + s.width * 0.55f, s.top + s.height * 0.82f)
        lineTo(s.left + s.width * 0.8f, s.top + s.height * 0.64f); lineTo(s.right, s.top + s.height * 0.8f)
        lineTo(s.right, s.bottom); close()
    }
    drawPath(m, Color(0xFF3E2559))
    // reflex del vidre
    drawRoundRect(
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), s.topLeft, Offset(s.left + s.width * 0.5f, s.top + s.height * 0.6f)),
        s.topLeft, s.size, CornerRadius(radius * 0.5f),
    )
}

private fun DrawScope.dpad(c: Offset, size: Float, color: Color) {
    val t = size * 0.34f
    val col = solidColor(color)
    drawRoundRect(col, Offset(c.x - t / 2, c.y - size / 2), Size(t, size), CornerRadius(t * 0.2f))
    drawRoundRect(col, Offset(c.x - size / 2, c.y - t / 2), Size(size, t), CornerRadius(t * 0.2f))
    drawCircle(Color.White.copy(alpha = 0.18f), t * 0.25f, c)
}

private fun DrawScope.button(c: Offset, r: Float, color: Color) {
    drawCircle(Color.Black.copy(alpha = 0.25f), r, c + Offset(0f, r * 0.22f))
    drawCircle(Brush.radialGradient(listOf(lerp(solidColor(color), Color.White, 0.25f), solidColor(color)), c - Offset(r * 0.3f, r * 0.3f), r * 1.4f), r, c)
}

private fun face(skin: ConsoleSkin, i: Int) = skin.faceFor(i).first

// ---------------------------------------------------------------- formes

/** Dues meitats plegables amb dues pantalles. */
private fun DrawScope.clamshell(skin: ConsoleSkin, threeD: Boolean) {
    val w = size.width; val h = size.height
    val bw = w * 0.86f; val x0 = (w - bw) / 2
    val half = h * 0.44f
    val topR = Rect(x0, h * 0.04f, x0 + bw, h * 0.04f + half)
    val botR = Rect(x0, topR.bottom + h * 0.035f, x0 + bw, topR.bottom + h * 0.035f + half)
    body(topR, bw * 0.08f, skin)
    body(botR, bw * 0.08f, skin)
    // frontissa
    drawRoundRect(solidColor(skin.bodyBottom).copy(alpha = 1f), Offset(x0 + bw * 0.08f, topR.bottom - 2f), Size(bw * 0.84f, h * 0.05f), CornerRadius(6f))
    val sw = if (threeD) bw * 0.78f else bw * 0.62f
    screen(Rect(x0 + (bw - sw) / 2, topR.top + half * 0.12f, x0 + (bw + sw) / 2, topR.bottom - half * 0.12f), skin.housing)
    val tw = bw * 0.5f
    screen(Rect(x0 + (bw - tw) / 2, botR.top + half * 0.12f, x0 + (bw + tw) / 2, botR.top + half * 0.12f + tw * 0.75f), skin.housing)
    dpad(Offset(x0 + bw * 0.13f, botR.top + half * 0.42f), bw * 0.15f, skin.faceDark)
    val bx = x0 + bw * 0.87f; val by = botR.top + half * 0.42f; val d = bw * 0.055f
    button(Offset(bx, by - d), d * 0.75f, face(skin, 2)); button(Offset(bx - d, by), d * 0.75f, face(skin, 3))
    button(Offset(bx + d, by), d * 0.75f, face(skin, 0)); button(Offset(bx, by + d), d * 0.75f, face(skin, 1))
    if (threeD) drawCircle(solidColor(skin.faceDark), bw * 0.06f, Offset(x0 + bw * 0.13f, botR.top + half * 0.16f))
}

/** Portàtil vertical: pantalla a dalt, creu i dos botons inclinats. */
private fun DrawScope.vertical(skin: ConsoleSkin) {
    val w = size.width; val h = size.height
    val bh = h * 0.92f; val bw = bh * 0.6f
    val r = Rect((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2)
    body(r, bw * 0.08f, skin)
    // cantonada inferior dreta més arrodonida (detall clàssic)
    screen(Rect(r.left + bw * 0.1f, r.top + bh * 0.07f, r.right - bw * 0.1f, r.top + bh * 0.47f), skin.housing)
    skin.housingStripes.forEachIndexed { i, c ->
        drawRect(solidColor(c), Offset(r.left + bw * 0.16f, r.top + bh * 0.09f + i * bh * 0.012f), Size(bw * 0.45f, bh * 0.006f))
    }
    dpad(Offset(r.left + bw * 0.27f, r.top + bh * 0.66f), bw * 0.27f, skin.faceDark)
    button(Offset(r.left + bw * 0.62f, r.top + bh * 0.69f), bw * 0.075f, face(skin, 1))
    button(Offset(r.left + bw * 0.8f, r.top + bh * 0.635f), bw * 0.075f, face(skin, 0))
    for (i in 0..1) drawRoundRect(
        solidColor(skin.faceDark), Offset(r.left + bw * (0.33f + i * 0.2f), r.top + bh * 0.84f),
        Size(bw * 0.14f, bh * 0.018f), CornerRadius(bh * 0.01f),
    )
    // reixeta
    for (i in 0..4) drawLine(
        Color.Black.copy(alpha = 0.25f), Offset(r.left + bw * (0.7f + i * 0.04f), r.top + bh * 0.95f),
        Offset(r.left + bw * (0.78f + i * 0.04f), r.top + bh * 0.85f), strokeWidth = bw * 0.018f,
    )
}

/** Portàtil apaïsada: pantalla al mig, creu a l'esquerra, botons a la dreta. */
private fun DrawScope.wide(skin: ConsoleSkin, system: GameSystem) {
    val w = size.width; val h = size.height
    val bw = w * 0.96f; val bh = bw * (if (system == GameSystem.PSP) 0.42f else 0.5f)
    val r = Rect((w - bw) / 2, (h - bh) / 2, (w + bw) / 2, (h + bh) / 2)
    body(r, bh * 0.38f, skin)
    val sw = bw * (if (system == GameSystem.PSP) 0.56f else 0.44f)
    val sh = bh * 0.66f
    screen(Rect(r.center.x - sw / 2, r.center.y - sh / 2, r.center.x + sw / 2, r.center.y + sh / 2), skin.housing)
    dpad(Offset(r.left + bw * 0.13f, r.center.y), bh * 0.3f, skin.faceDark)
    val bx = r.right - bw * 0.13f; val by = r.center.y; val d = bh * 0.11f
    if (system == GameSystem.PSP) {
        button(Offset(bx, by - d), d * 0.7f, face(skin, 2)); button(Offset(bx - d, by), d * 0.7f, face(skin, 3))
        button(Offset(bx + d, by), d * 0.7f, face(skin, 0)); button(Offset(bx, by + d), d * 0.7f, face(skin, 1))
    } else {
        button(Offset(bx - d * 0.8f, by + d * 0.45f), d * 0.85f, face(skin, 1))
        button(Offset(bx + d * 0.8f, by - d * 0.45f), d * 0.85f, face(skin, 0))
    }
}

/** Consola de sobretaula de cartutxos amb el seu comandament al davant. */
private fun DrawScope.cartConsole(skin: ConsoleSkin, system: GameSystem) {
    val w = size.width; val h = size.height
    val bw = w * 0.9f; val bh = bw * 0.42f
    val r = Rect((w - bw) / 2, h * 0.12f, (w + bw) / 2, h * 0.12f + bh)
    body(r, bh * 0.14f, skin)
    // tapa superior i ranura del cartutx
    drawRoundRect(lerp(solidColor(skin.bodyTop), Color.Black, 0.12f), Offset(r.left + bw * 0.06f, r.top + bh * 0.1f), Size(bw * 0.88f, bh * 0.42f), CornerRadius(bh * 0.08f))
    drawRoundRect(solidColor(skin.housing), Offset(r.left + bw * 0.28f, r.top + bh * 0.22f), Size(bw * 0.44f, bh * 0.13f), CornerRadius(bh * 0.05f))
    // cartutx posat
    drawRoundRect(lerp(solidColor(face(skin, 0)), Color.Black, 0.2f), Offset(r.left + bw * 0.31f, r.top - bh * 0.18f), Size(bw * 0.38f, bh * 0.42f), CornerRadius(bh * 0.05f))
    drawRoundRect(Color.White.copy(alpha = 0.75f), Offset(r.left + bw * 0.35f, r.top - bh * 0.13f), Size(bw * 0.3f, bh * 0.2f), CornerRadius(bh * 0.03f))
    // botons i franja frontal
    button(Offset(r.left + bw * 0.12f, r.bottom - bh * 0.25f), bh * 0.07f, solidColor(skin.text))
    drawRoundRect(lerp(solidColor(skin.bodyBottom), Color.Black, 0.2f), Offset(r.left + bw * 0.22f, r.bottom - bh * 0.3f), Size(bw * 0.56f, bh * 0.08f), CornerRadius(bh * 0.04f))
    skin.panelStripes?.let { c ->
        for (i in 0..2) drawRect(solidColor(c), Offset(r.left + bw * 0.22f, r.bottom - bh * 0.17f + i * bh * 0.045f), Size(bw * 0.56f, bh * 0.018f))
    }
    controller(Rect(w * 0.16f, r.bottom + h * 0.08f, w * 0.84f, r.bottom + h * 0.08f + bw * 0.3f), skin, system)
}

/** Consola de discos: tapa rodona del lector. */
private fun DrawScope.discConsole(skin: ConsoleSkin) {
    val w = size.width; val h = size.height
    val bw = w * 0.9f; val bh = bw * 0.5f
    val r = Rect((w - bw) / 2, h * 0.08f, (w + bw) / 2, h * 0.08f + bh)
    body(r, bh * 0.12f, skin)
    val c = Offset(r.left + bw * 0.42f, r.center.y - bh * 0.04f)
    drawCircle(lerp(solidColor(skin.bodyTop), Color.Black, 0.1f), bh * 0.38f, c)
    drawCircle(Color.White.copy(alpha = 0.25f), bh * 0.38f, c, style = Stroke(1.5f))
    drawCircle(lerp(solidColor(skin.bodyTop), Color.Black, 0.2f), bh * 0.08f, c)
    for (i in 0..2) button(Offset(r.left + bw * (0.76f + (i % 2) * 0.1f), r.top + bh * (0.3f + i * 0.18f)), bh * 0.05f, solidColor(skin.faceDark))
    controller(Rect(w * 0.16f, r.bottom + h * 0.07f, w * 0.84f, r.bottom + h * 0.07f + bw * 0.3f), skin, null)
}

/** Comandament amb creu i botons amb els colors de la skin. */
private fun DrawScope.controller(r: Rect, skin: ConsoleSkin, system: GameSystem?) {
    val rounded = system != GameSystem.NES && system != GameSystem.A2600 && system != GameSystem.A7800
    body(r, if (rounded) r.height * 0.45f else r.height * 0.12f, skin)
    if (skin.panel != null) drawRoundRect(solidColor(skin.panel), Offset(r.left + r.width * 0.05f, r.top + r.height * 0.15f), Size(r.width * 0.9f, r.height * 0.7f), CornerRadius(r.height * 0.08f))
    if (system == GameSystem.A2600 || system == GameSystem.A7800) {
        drawCircle(solidColor(skin.faceDark), r.height * 0.28f, Offset(r.left + r.width * 0.3f, r.center.y))
        drawRoundRect(solidColor(skin.faceDark), Offset(r.left + r.width * 0.28f, r.top - r.height * 0.5f), Size(r.width * 0.04f, r.height * 0.8f), CornerRadius(4f))
        button(Offset(r.left + r.width * 0.72f, r.center.y), r.height * 0.18f, face(skin, 1))
        return
    }
    dpad(Offset(r.left + r.width * 0.22f, r.center.y), r.height * 0.5f, skin.faceDark)
    val bx = r.left + r.width * 0.76f; val by = r.center.y; val d = r.height * 0.18f
    when {
        system == null || system.has(cat.kirito.retronin.input.PadControl.X) -> {
            button(Offset(bx, by - d), d * 0.75f, face(skin, 2)); button(Offset(bx - d, by), d * 0.75f, face(skin, 3))
            button(Offset(bx + d, by), d * 0.75f, face(skin, 0)); button(Offset(bx, by + d), d * 0.75f, face(skin, 1))
        }
        system.has(cat.kirito.retronin.input.PadControl.C_UP) -> {
            button(Offset(bx - d * 0.6f, by + d * 0.4f), d * 0.75f, face(skin, 1))
            button(Offset(bx - d * 1.4f, by - d * 0.2f), d * 0.6f, face(skin, 3))
            for ((dx, dy) in listOf(0f to -1f, 0f to 1f, -1f to 0f, 1f to 0f))
                button(Offset(bx + d * 0.9f + dx * d * 0.55f, by - d * 0.5f + dy * d * 0.55f), d * 0.32f, face(skin, 4))
        }
        system.has(cat.kirito.retronin.input.PadControl.Y) -> {
            // tres botons en fila
            for (i in -1..1) button(Offset(bx + i * d * 1.25f, by - i * d * 0.3f), d * 0.62f, face(skin, 1))
        }
        else -> {
            button(Offset(bx - d * 0.7f, by + d * 0.2f), d * 0.7f, face(skin, 1))
            button(Offset(bx + d * 0.7f, by - d * 0.2f), d * 0.7f, face(skin, 0))
        }
    }
}

/** Màquina recreativa. */
private fun DrawScope.cabinet(skin: ConsoleSkin) {
    val w = size.width; val h = size.height
    val cw = w * 0.56f; val x0 = (w - cw) / 2
    val r = Rect(x0, h * 0.04f, x0 + cw, h * 0.96f)
    body(r, cw * 0.06f, skin)
    // cartell lluminós
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFFFF5C8A), Color(0xFFFFC14D), Color(0xFF2DE2E6))),
        Offset(r.left + cw * 0.08f, r.top + h * 0.03f), Size(cw * 0.84f, h * 0.09f), CornerRadius(6f),
    )
    screen(Rect(r.left + cw * 0.1f, r.top + h * 0.16f, r.right - cw * 0.1f, r.top + h * 0.46f), skin.housing)
    // tauler de controls
    val panel = Path().apply {
        moveTo(r.left - cw * 0.04f, r.top + h * 0.5f); lineTo(r.right + cw * 0.04f, r.top + h * 0.5f)
        lineTo(r.right + cw * 0.08f, r.top + h * 0.62f); lineTo(r.left - cw * 0.08f, r.top + h * 0.62f); close()
    }
    drawPath(panel, lerp(solidColor(skin.bodyBottom), Color.Black, 0.25f))
    drawCircle(Color(0xFFE5484D), cw * 0.06f, Offset(r.left + cw * 0.22f, r.top + h * 0.545f))
    drawLine(Color.Black, Offset(r.left + cw * 0.22f, r.top + h * 0.545f), Offset(r.left + cw * 0.22f, r.top + h * 0.58f), strokeWidth = 4f)
    for (i in 0..2) button(Offset(r.left + cw * (0.55f + i * 0.13f), r.top + h * 0.56f), cw * 0.04f, listOf(Color(0xFF3C63C8), Color(0xFFF5C32C), Color(0xFF3BA55A))[i])
    // ranura de monedes
    drawRoundRect(Color.Black.copy(alpha = 0.5f), Offset(r.center.x - cw * 0.08f, r.top + h * 0.75f), Size(cw * 0.16f, h * 0.06f), CornerRadius(4f))
    drawRect(Color(0xFFFFC14D), Offset(r.center.x - cw * 0.01f, r.top + h * 0.76f), Size(cw * 0.02f, h * 0.04f))
}

