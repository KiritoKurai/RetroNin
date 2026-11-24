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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.input.PadControl
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.skins.ConsoleSkin
import cat.kirito.retronin.skins.SkinGeometry
import cat.kirito.retronin.skins.SkinPainter
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

interface PadListener {
    fun onKey(keyCode: Int, pressed: Boolean)
    fun onDpad(x: Float, y: Float)
    fun onMenu()
    fun onFastForward()
    /** Palanca analògica: x, y entre -1 i 1. */
    fun onAnalog(x: Float, y: Float) {}
    /** Botons C de la N64 (van per la palanca dreta del nucli). */
    fun onCButton(control: PadControl, pressed: Boolean) {}
}

/** Carcassa de la consola: tot menys el forat on es veu el joc. No captura tocs. */
@Composable
fun ConsoleBody(skin: ConsoleSkin, geometry: SkinGeometry, layout: PadLayout?, modifier: Modifier = Modifier) {
    val painter = SkinPainter.get(LocalContext.current)
    Canvas(modifier.fillMaxSize()) {
        drawIntoCanvas { painter.drawBody(it.nativeCanvas, skin, geometry, layout) }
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
    geometry: SkinGeometry? = null,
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
            val heightDp = sizeDp * item.effectiveAspect
            val sizePx = with(density) { sizeDp.toPx() }
            val heightPx = sizePx * item.effectiveAspect
            val currentItem by rememberUpdatedState(item)

            var mod = Modifier
                .offset { IntOffset((item.x * wPx - sizePx / 2).roundToInt(), (item.y * hPx - heightPx / 2).roundToInt()) }
                .width(sizeDp).height(heightDp)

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
                val itemAlpha = if (item.visible) opacity else 0.35f
                when (item.control) {
                    PadControl.DPAD -> DPad(skin, haptics, active, itemAlpha)
                    PadControl.STICK_L -> AnalogStick(skin, haptics, active, itemAlpha)
                    else -> PadButton(
                        item.control, skin, haptics, item.control == PadControl.FAST && fastForwardOn, active,
                        onDark = geometry?.isOnHousing(item.x * wPx, item.y * hPx) ?: true,
                        alpha = itemAlpha,
                        labelBelow = geometry?.portrait == false,
                        label = geometry?.system?.labelFor(item.control) ?: item.control.label,
                    )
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
    onDark: Boolean,
    alpha: Float,
    labelBelow: Boolean,
    label: String,
) {
    var pressed by remember { mutableStateOf(false) }
    val view = LocalView.current
    val painter = SkinPainter.get(LocalContext.current)
    val accent = MaterialTheme.colorScheme.primary.toArgb()

    val input = if (listener == null) Modifier else Modifier.pointerInput(control) {
        pressGestures(
            onPress = {
                pressed = true
                if (haptics) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                when {
                    control == PadControl.MENU -> listener.onMenu()
                    control == PadControl.FAST -> listener.onFastForward()
                    control.isCButton -> listener.onCButton(control, true)
                    else -> control.keyCode?.let { listener.onKey(it, true) }
                }
            },
            onRelease = {
                pressed = false
                if (control.isCButton) listener.onCButton(control, false)
                else control.keyCode?.let { listener.onKey(it, false) }
            },
        )
    }

    Canvas(Modifier.fillMaxSize().then(input)) {
        drawIntoCanvas { c ->
            val cv = c.nativeCanvas
            // L'opacitat s'aplica amb una capa més gran que el botó: així les ombres no es retallen
            val layer = if (alpha < 1f) cv.saveLayerAlpha(
                -size.width * 3, -size.height, size.width * 4, size.height * 2, (alpha * 255).toInt(),
            ) else -1
            when (control) {
                PadControl.A -> painter.drawFaceButton(cv, skin, size.width, density, 0, label, pressed)
                PadControl.B -> painter.drawFaceButton(cv, skin, size.width, density, 1, label, pressed)
                PadControl.X -> painter.drawFaceButton(cv, skin, size.width, density, 2, label, pressed)
                PadControl.Y -> painter.drawFaceButton(cv, skin, size.width, density, 3, label, pressed)
                PadControl.L, PadControl.L2 ->
                    painter.drawTab(cv, skin, size.width, size.height, density, label, left = true, pressed = pressed)
                PadControl.R, PadControl.R2 ->
                    painter.drawTab(cv, skin, size.width, size.height, density, label, left = false, pressed = pressed)
                PadControl.START, PadControl.SELECT, PadControl.MENU ->
                    painter.drawSmallButton(cv, skin, size.width, density, control, pressed, labelBelow, label)
                PadControl.FAST -> painter.drawFastButton(cv, skin, size.width, density, pressed, active, accent, onDark)
                PadControl.C_UP, PadControl.C_DOWN, PadControl.C_LEFT, PadControl.C_RIGHT ->
                    painter.drawCButton(cv, skin, size.width, density, control, pressed)
                PadControl.DPAD, PadControl.STICK_L -> Unit
            }
            if (layer >= 0) cv.restoreToCount(layer)
        }
    }
}

/** Creu direccional de 8 direccions; envia l'eix DPAD al nucli. */
@Composable
private fun DPad(skin: ConsoleSkin, haptics: Boolean, listener: PadListener?, alpha: Float) {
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

    val painter = SkinPainter.get(LocalContext.current)
    Canvas(Modifier.fillMaxSize().then(input)) {
        drawIntoCanvas {
            val cv = it.nativeCanvas
            val layer = if (alpha < 1f) cv.saveLayerAlpha(
                -size.width / 2, -size.height / 2, size.width * 1.5f, size.height * 1.5f, (alpha * 255).toInt(),
            ) else -1
            painter.drawDPad(cv, skin, size.width, density, dir.x, dir.y)
            if (layer >= 0) cv.restoreToCount(layer)
        }
    }
}

/** Palanca analògica: la bola segueix el dit dins del seu cercle. */
@Composable
private fun AnalogStick(skin: ConsoleSkin, haptics: Boolean, listener: PadListener?, alpha: Float) {
    var pos by remember { mutableStateOf(Offset.Zero) }
    val view = LocalView.current

    val input = if (listener == null) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (haptics) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            // el centre és on es posa el dit si cau prop del centre (més còmode)
            val r = size.width * 0.32f
            fun update(p: Offset) {
                var dx = (p.x - size.width / 2f) / r
                var dy = (p.y - size.height / 2f) / r
                val len = hypot(dx, dy)
                if (len > 1f) { dx /= len; dy /= len }
                pos = Offset(dx, dy)
                listener.onAnalog(dx, dy)
            }
            update(down.position)
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                update(change.position)
                change.consume()
            }
            pos = Offset.Zero
            listener.onAnalog(0f, 0f)
        }
    }

    val painter = SkinPainter.get(LocalContext.current)
    Canvas(Modifier.fillMaxSize().then(input)) {
        drawIntoCanvas {
            val cv = it.nativeCanvas
            val layer = if (alpha < 1f) cv.saveLayerAlpha(
                -size.width / 2, -size.height / 2, size.width * 1.5f, size.height * 1.5f, (alpha * 255).toInt(),
            ) else -1
            painter.drawStick(cv, skin, size.width, density, pos.x, pos.y)
            if (layer >= 0) cv.restoreToCount(layer)
        }
    }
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
