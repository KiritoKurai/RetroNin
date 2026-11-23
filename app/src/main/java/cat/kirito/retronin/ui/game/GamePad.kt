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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.skins.ConsoleSkin
import cat.kirito.retronin.skins.SkinGeometry
import cat.kirito.retronin.skins.drawConsoleBody
import cat.kirito.retronin.skins.drawDPad
import cat.kirito.retronin.skins.drawIconButton
import cat.kirito.retronin.skins.drawPillButton
import cat.kirito.retronin.skins.drawRoundButton
import cat.kirito.retronin.skins.drawShoulderButton
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

interface PadListener {
    fun onKey(keyCode: Int, pressed: Boolean)
    fun onDpad(x: Float, y: Float)
    fun onMenu()
    fun onFastForward()
}

/** Carcassa de la consola: tot menys el forat on es veu el joc. No captura tocs. */
@Composable
fun ConsoleBody(skin: ConsoleSkin, geometry: SkinGeometry, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    Canvas(modifier.fillMaxSize()) {
        drawConsoleBody(skin, geometry.screen, measurer, geometry.portrait)
    }
}

/**
 * Capa de controls tàctils. Les zones sense botons deixen passar el toc
 * a la vista del joc (per a la pantalla tàctil de la DS).
 */
@Composable
fun GamePadOverlay(
    layout: PadLayout,
    skin: ConsoleSkin,
    opacity: Float,
    haptics: Boolean,
    fastForwardOn: Boolean,
    listener: PadListener?,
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

            if (editMode) {
                mod = mod
                    .then(
                        if (selected == item.control) Modifier.border(2.dp, Color.Yellow, RoundedCornerShape(12.dp))
                        else Modifier.border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    )
                    .pointerInput(item.control) { detectTapGestures { onSelect(currentItem.control) } }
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
            }

            Box(mod) {
                val active = if (editMode) null else listener
                when (item.control) {
                    PadControl.DPAD -> DPad(skin, haptics, active)
                    else -> PadButton(item.control, skin, haptics, item.control == PadControl.FAST && fastForwardOn, active)
                }
            }
        }
    }
}

@Composable
private fun PadButton(
    control: PadControl,
    skin: ConsoleSkin,
    haptics: Boolean,
    active: Boolean,
    listener: PadListener?,
) {
    var pressed by remember { mutableStateOf(false) }
    val view = LocalView.current
    val measurer = rememberTextMeasurer()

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
        when (control) {
            PadControl.A, PadControl.B, PadControl.X, PadControl.Y -> {
                val idx = when (control) { PadControl.A -> 0; PadControl.B -> 1; PadControl.X -> 2; else -> 3 }
                val face = skin.faceColor(idx)
                val labelColor = if (skin.abxyLabelTint) face else skin.buttonLabel
                drawRoundButton(skin, face, control.label, labelColor, pressed, measurer)
            }
            PadControl.START, PadControl.SELECT -> drawPillButton(skin, control.label, pressed, measurer)
            PadControl.L, PadControl.R -> drawShoulderButton(skin, control.label, pressed, measurer)
            PadControl.MENU -> drawIconButton(skin, isMenu = true, pressed = pressed, active = false, measurer = measurer)
            PadControl.FAST -> drawIconButton(skin, isMenu = false, pressed = pressed, active = active, measurer = measurer)
            PadControl.DPAD -> Unit
        }
    }
}

/** Creu direccional de 8 direccions; envia l'eix DPAD al nucli. */
@Composable
private fun DPad(skin: ConsoleSkin, haptics: Boolean, listener: PadListener?) {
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

    Canvas(Modifier.fillMaxSize().then(input)) { drawDPad(skin, dir) }
}

private fun directionFor(pos: Offset, w: Float, h: Float): Offset {
    val dx = pos.x - w / 2
    val dy = pos.y - h / 2
    if (hypot(dx, dy) < w * 0.12f) return Offset.Zero
    val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
    return when ((((angle + 360 + 22.5) % 360) / 45).toInt()) {
        0 -> Offset(1f, 0f); 1 -> Offset(1f, 1f); 2 -> Offset(0f, 1f); 3 -> Offset(-1f, 1f)
        4 -> Offset(-1f, 0f); 5 -> Offset(-1f, -1f); 6 -> Offset(0f, -1f); else -> Offset(1f, -1f)
    }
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
