package cat.kirito.retronin.ui.game

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.skins.ButtonShape
import cat.kirito.retronin.skins.Skin
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

interface PadListener {
    fun onKey(keyCode: Int, pressed: Boolean)
    fun onDpad(x: Float, y: Float)
    fun onMenu()
    fun onFastForward()
}

/**
 * Capa de controls tàctils. Les zones sense botons deixen passar el toc
 * a la vista del joc (per a la pantalla tàctil de la DS).
 */
@Composable
fun GamePadOverlay(
    layout: PadLayout,
    skin: Skin,
    opacity: Float,
    haptics: Boolean,
    fastForwardOn: Boolean,
    listener: PadListener,
    editMode: Boolean = false,
    selected: PadControl? = null,
    onSelect: (PadControl) -> Unit = {},
    onItemChanged: (PadItem) -> Unit = {},
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }
        val hPx = with(density) { maxHeight.toPx() }

        layout.items.filter { it.visible || editMode }.forEach { item ->
            val sizeDp = (item.control.baseSizeDp * item.scale).dp
            val sizePx = with(density) { sizeDp.toPx() }
            val currentItem by rememberUpdatedState(item)

            var mod = Modifier
                .offset { IntOffset((item.x * wPx - sizePx / 2).roundToInt(), (item.y * hPx - sizePx / 2).roundToInt()) }
                .size(sizeDp)
                .alpha(if (item.visible) opacity else 0.35f)

            mod = if (editMode) {
                mod
                    .then(
                        if (selected == item.control) Modifier.border(2.dp, Color.Yellow, RoundedCornerShape(12.dp))
                        else Modifier
                    )
                    .pointerInput(item.control) {
                        detectTapGestures { onSelect(currentItem.control) }
                    }
                    .pointerInput(item.control, wPx, hPx) {
                        detectDragGestures(onDragStart = { onSelect(currentItem.control) }) { change, drag ->
                            change.consume()
                            val it = currentItem
                            onItemChanged(
                                it.copy(
                                    x = (it.x + drag.x / wPx).coerceIn(0f, 1f),
                                    y = (it.y + drag.y / hPx).coerceIn(0f, 1f),
                                )
                            )
                        }
                    }
            } else mod

            Box(mod, contentAlignment = Alignment.Center) {
                when (item.control) {
                    PadControl.DPAD -> DPad(skin, haptics, if (editMode) null else listener)
                    else -> PadButton(
                        control = item.control,
                        skin = skin,
                        haptics = haptics,
                        active = item.control == PadControl.FAST && fastForwardOn,
                        listener = if (editMode) null else listener,
                    )
                }
            }
        }
    }
}

@Composable
private fun PadButton(
    control: PadControl,
    skin: Skin,
    haptics: Boolean,
    active: Boolean,
    listener: PadListener?,
) {
    var pressed by remember { mutableStateOf(false) }
    val view = LocalView.current
    val measurer = rememberTextMeasurer()
    val accent = when (control) {
        PadControl.A -> skin.abxy[0]
        PadControl.B -> skin.abxy[1]
        PadControl.X -> skin.abxy[2]
        PadControl.Y -> skin.abxy[3]
        else -> skin.outline
    }

    val input = if (listener == null) Modifier else Modifier.pointerInput(control) {
        pressGestures(
            onPress = {
                pressed = true
                if (haptics) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                when (control) {
                    PadControl.MENU -> listener.onMenu()
                    PadControl.FAST -> listener.onFastForward()
                    else -> control.keyCode?.let { listener.onKey(it, true) }
                }
            },
            onRelease = {
                pressed = false
                control.keyCode?.let { listener.onKey(it, false) }
            },
        )
    }

    Canvas(Modifier.fillMaxSize().then(input)) {
        val isPill = control == PadControl.START || control == PadControl.SELECT
        val isShoulder = control == PadControl.L || control == PadControl.R
        val h = when {
            isPill -> size.height * 0.42f
            isShoulder -> size.height * 0.6f
            else -> size.height
        }
        val topLeft = Offset(0f, (size.height - h) / 2)
        val rectSize = Size(size.width, h)
        val fill = if (pressed || active) skin.facePressed else skin.face
        val outline = if (control.isFaceButton) accent else skin.outline

        if ((pressed || active) && skin.glow != null) {
            drawCircle(
                Brush.radialGradient(listOf(skin.glow.copy(alpha = 0.55f), Color.Transparent)),
                radius = size.minDimension * 0.75f,
            )
        }

        val shape = when {
            isPill || isShoulder -> ButtonShape.ROUNDED
            control == PadControl.MENU || control == PadControl.FAST -> ButtonShape.CIRCLE
            else -> skin.shape
        }
        drawShape(shape, topLeft, rectSize, fill, outline, skin.outlineWidth.dp.toPx(), round = if (isPill) h / 2 else h * 0.3f)

        val label = control.label
        val fontSize = when {
            isPill -> (h * 0.38f)
            label.length > 1 && control != PadControl.FAST -> h * 0.3f
            else -> h * 0.42f
        }
        val layoutResult = measurer.measure(
            label,
            TextStyle(
                color = if (control.isFaceButton && !pressed) accent else skin.label,
                fontSize = (fontSize / density).sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        drawText(
            layoutResult,
            topLeft = Offset(
                (size.width - layoutResult.size.width) / 2,
                (size.height - layoutResult.size.height) / 2,
            ),
        )
    }
}

private fun DrawScope.drawShape(
    shape: ButtonShape, topLeft: Offset, size: Size, fill: Color, outline: Color, stroke: Float, round: Float,
) {
    when (shape) {
        ButtonShape.CIRCLE -> {
            val r = size.minDimension / 2 - stroke
            val c = Offset(topLeft.x + size.width / 2, topLeft.y + size.height / 2)
            drawCircle(fill, r, c)
            drawCircle(outline, r, c, style = Stroke(stroke))
        }
        ButtonShape.ROUNDED -> {
            val inset = stroke / 2
            val tl = topLeft + Offset(inset, inset)
            val sz = Size(size.width - stroke, size.height - stroke)
            drawRoundRect(fill, tl, sz, CornerRadius(round))
            drawRoundRect(outline, tl, sz, CornerRadius(round), style = Stroke(stroke))
        }
        ButtonShape.DIAMOND_CUT -> {
            val cut = size.minDimension * 0.28f
            val l = topLeft.x + stroke; val t = topLeft.y + stroke
            val r = topLeft.x + size.width - stroke; val b = topLeft.y + size.height - stroke
            val p = Path().apply {
                moveTo(l + cut, t); lineTo(r - cut, t); lineTo(r, t + cut); lineTo(r, b - cut)
                lineTo(r - cut, b); lineTo(l + cut, b); lineTo(l, b - cut); lineTo(l, t + cut); close()
            }
            drawPath(p, fill)
            drawPath(p, outline, style = Stroke(stroke))
        }
    }
}

/** Creu direccional de 8 direccions; envia l'eix DPAD al nucli. */
@Composable
private fun DPad(skin: Skin, haptics: Boolean, listener: PadListener?) {
    var dir by remember { mutableStateOf(Offset.Zero) }
    val view = LocalView.current

    val input = if (listener == null) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            fun update(pos: Offset) {
                val nd = directionFor(pos, size.width.toFloat(), size.height.toFloat())
                if (nd != dir) {
                    if (haptics && nd != Offset.Zero) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    dir = nd
                    listener.onDpad(nd.x, nd.y)
                }
            }
            update(down.position)
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                update(change.position)
                change.consume()
            }
            dir = Offset.Zero
            listener.onDpad(0f, 0f)
        }
    }

    Canvas(Modifier.fillMaxSize().then(input)) {
        val w = size.width; val h = size.height
        val arm = w / 3
        val stroke = skin.outlineWidth.dp.toPx()
        val cross = Path().apply {
            moveTo(arm, 0f); lineTo(2 * arm, 0f); lineTo(2 * arm, arm); lineTo(w, arm)
            lineTo(w, 2 * arm); lineTo(2 * arm, 2 * arm); lineTo(2 * arm, h); lineTo(arm, h)
            lineTo(arm, 2 * arm); lineTo(0f, 2 * arm); lineTo(0f, arm); lineTo(arm, arm); close()
        }
        drawPath(cross, skin.dpad)
        drawPath(cross, skin.outline, style = Stroke(stroke))

        // Fletxes; s'il·luminen segons la direcció premuda
        val c = Offset(w / 2, h / 2)
        val tri = arm * 0.28f
        listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f)).forEach { d ->
            val active = (d.x != 0f && d.x == dir.x) || (d.y != 0f && d.y == dir.y)
            val tip = c + d * (arm * 1.25f)
            val base = c + d * (arm * 0.95f)
            val perp = Offset(-d.y, d.x) * tri
            val p = Path().apply {
                moveTo(tip.x, tip.y); lineTo(base.x + perp.x, base.y + perp.y); lineTo(base.x - perp.x, base.y - perp.y); close()
            }
            drawPath(p, if (active) skin.glow ?: skin.facePressed else skin.dpadArrow)
        }
        if (dir != Offset.Zero) {
            drawCircle(skin.facePressed, arm * 0.35f, c + Offset(dir.x, dir.y) * (arm * 0.5f))
        }
    }
}

private fun directionFor(pos: Offset, w: Float, h: Float): Offset {
    val dx = pos.x - w / 2
    val dy = pos.y - h / 2
    if (hypot(dx, dy) < w * 0.12f) return Offset.Zero
    val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
    // 8 sectors de 45º
    val sector = (((angle + 360 + 22.5) % 360) / 45).toInt()
    return when (sector) {
        0 -> Offset(1f, 0f); 1 -> Offset(1f, 1f); 2 -> Offset(0f, 1f); 3 -> Offset(-1f, 1f)
        4 -> Offset(-1f, 0f); 5 -> Offset(-1f, -1f); 6 -> Offset(0f, -1f); else -> Offset(1f, -1f)
    }.let { if (abs(it.x) + abs(it.y) == 0f) Offset.Zero else it }
}

private suspend fun PointerInputScope.pressGestures(onPress: () -> Unit, onRelease: () -> Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        onPress()
        try {
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                change.consume()
                if (!change.pressed) break
            }
        } finally {
            onRelease()
        }
    }
}
