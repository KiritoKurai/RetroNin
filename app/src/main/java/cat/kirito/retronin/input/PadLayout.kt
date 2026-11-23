package cat.kirito.retronin.input

import android.view.KeyEvent
import org.json.JSONArray
import org.json.JSONObject

/** Tots els elements possibles del comandament tàctil. */
enum class PadControl(val label: String, val keyCode: Int?, val baseSizeDp: Float) {
    DPAD("Creu", null, 150f),
    A("A", KeyEvent.KEYCODE_BUTTON_A, 62f),
    B("B", KeyEvent.KEYCODE_BUTTON_B, 62f),
    X("X", KeyEvent.KEYCODE_BUTTON_X, 62f),
    Y("Y", KeyEvent.KEYCODE_BUTTON_Y, 62f),
    L("L", KeyEvent.KEYCODE_BUTTON_L1, 64f),
    R("R", KeyEvent.KEYCODE_BUTTON_R1, 64f),
    START("START", KeyEvent.KEYCODE_BUTTON_START, 54f),
    SELECT("SELECT", KeyEvent.KEYCODE_BUTTON_SELECT, 54f),
    MENU("Menú", null, 44f),
    FAST("»", null, 44f),
    ;

    val isFaceButton get() = this == A || this == B || this == X || this == Y
}

/**
 * Posició d'un control: centre normalitzat (0..1) respecte a la pantalla i
 * un factor d'escala sobre la mida base. "visible" permet amagar-lo.
 */
data class PadItem(
    val control: PadControl,
    val x: Float,
    val y: Float,
    val scale: Float = 1f,
    val visible: Boolean = true,
)

data class PadLayout(val items: List<PadItem>) {
    fun replace(item: PadItem) = PadLayout(items.map { if (it.control == item.control) item else it })

    fun toJson(): String = JSONArray().apply {
        items.forEach {
            put(JSONObject().apply {
                put("c", it.control.name); put("x", it.x.toDouble()); put("y", it.y.toDouble())
                put("s", it.scale.toDouble()); put("v", it.visible)
            })
        }
    }.toString()

    companion object {
        fun fromJson(json: String?, fallback: PadLayout): PadLayout {
            if (json == null) return fallback
            return runCatching {
                val arr = JSONArray(json)
                val parsed = List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    PadItem(
                        PadControl.valueOf(o.getString("c")),
                        o.getDouble("x").toFloat(), o.getDouble("y").toFloat(),
                        o.optDouble("s", 1.0).toFloat(), o.optBoolean("v", true),
                    )
                }.associateBy { it.control }
                // Si en una versió nova hi ha controls nous, agafa'ls del layout per defecte.
                PadLayout(fallback.items.map { parsed[it.control] ?: it })
            }.getOrDefault(fallback)
        }

        /** Vertical: pantalles a dalt, controls a la meitat inferior. */
        val defaultPortrait = PadLayout(
            listOf(
                PadItem(PadControl.DPAD, 0.22f, 0.80f),
                PadItem(PadControl.A, 0.90f, 0.80f),
                PadItem(PadControl.B, 0.78f, 0.87f),
                PadItem(PadControl.X, 0.78f, 0.73f),
                PadItem(PadControl.Y, 0.66f, 0.80f),
                PadItem(PadControl.L, 0.10f, 0.655f),
                PadItem(PadControl.R, 0.90f, 0.655f),
                PadItem(PadControl.SELECT, 0.40f, 0.95f),
                PadItem(PadControl.START, 0.60f, 0.95f),
                PadItem(PadControl.MENU, 0.50f, 0.655f),
                PadItem(PadControl.FAST, 0.50f, 0.735f),
            )
        )

        /** Horitzontal: pantalles al centre, controls als laterals. */
        val defaultLandscape = PadLayout(
            listOf(
                PadItem(PadControl.DPAD, 0.10f, 0.62f),
                PadItem(PadControl.A, 0.955f, 0.62f),
                PadItem(PadControl.B, 0.905f, 0.76f),
                PadItem(PadControl.X, 0.905f, 0.48f),
                PadItem(PadControl.Y, 0.855f, 0.62f),
                PadItem(PadControl.L, 0.06f, 0.12f),
                PadItem(PadControl.R, 0.94f, 0.12f),
                PadItem(PadControl.SELECT, 0.06f, 0.92f),
                PadItem(PadControl.START, 0.94f, 0.92f),
                PadItem(PadControl.MENU, 0.06f, 0.30f),
                PadItem(PadControl.FAST, 0.94f, 0.30f),
            )
        )
    }
}
