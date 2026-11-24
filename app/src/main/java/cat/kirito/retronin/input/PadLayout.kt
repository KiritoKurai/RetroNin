package cat.kirito.retronin.input

import android.view.KeyEvent
import org.json.JSONArray
import org.json.JSONObject

/** Tots els elements possibles del comandament tàctil. */
enum class PadControl(val label: String, val keyCode: Int?, val baseSizeDp: Float, val aspect: Float = 1f) {
    DPAD("Creu", null, 150f),
    A("A", KeyEvent.KEYCODE_BUTTON_A, 60f),
    B("B", KeyEvent.KEYCODE_BUTTON_B, 60f),
    X("X", KeyEvent.KEYCODE_BUTTON_X, 60f),
    Y("Y", KeyEvent.KEYCODE_BUTTON_Y, 60f),
    L("L", KeyEvent.KEYCODE_BUTTON_L1, 34f, aspect = 3.1f),
    R("R", KeyEvent.KEYCODE_BUTTON_R1, 34f, aspect = 3.1f),
    L2("L2", KeyEvent.KEYCODE_BUTTON_L2, 34f, aspect = 3.1f),
    R2("R2", KeyEvent.KEYCODE_BUTTON_R2, 34f, aspect = 3.1f),
    START("START", KeyEvent.KEYCODE_BUTTON_START, 30f),
    SELECT("SELECT", KeyEvent.KEYCODE_BUTTON_SELECT, 30f),
    MENU("Menú", null, 34f),
    FAST("»", null, 34f),
    STICK_L("Palanca", null, 130f),
    C_UP("C▲", null, 60f),
    C_DOWN("C▼", null, 60f),
    C_LEFT("C◀", null, 60f),
    C_RIGHT("C▶", null, 60f),
    ;

    val isFaceButton get() = this == A || this == B || this == X || this == Y
    val isCButton get() = this == C_UP || this == C_DOWN || this == C_LEFT || this == C_RIGHT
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
    val aspect: Float? = null,   // alçada/amplada pròpia (si no, la del control)
) {
    val effectiveAspect: Float get() = aspect ?: control.aspect
}

data class PadLayout(val items: List<PadItem>) {
    fun replace(item: PadItem) = PadLayout(items.map { if (it.control == item.control) item else it })

    fun toJson(): String = JSONArray().apply {
        items.forEach {
            put(JSONObject().apply {
                put("c", it.control.name); put("x", it.x.toDouble()); put("y", it.y.toDouble())
                put("s", it.scale.toDouble()); put("v", it.visible)
                it.aspect?.let { a -> put("a", a.toDouble()) }
            })
        }
    }.toString()

    companion object {
        /** Clau on es desa la distribució personalitzada (una per consola, orientació i disposició de pantalles). */
        fun storageKey(portrait: Boolean, screenLayout: String, systemId: String = "nds") =
            if (systemId != "nds") "v1_${systemId}_" + (if (portrait) "portrait" else "landscape")
            else (if (!portrait && screenLayout == "hybrid-top") "v6_" else "v5_") +
                (if (portrait) "portrait" else "landscape") + "_" + screenLayout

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
                        if (o.has("a")) o.getDouble("a").toFloat() else null,
                    )
                }.associateBy { it.control }
                // Si en una versió nova hi ha controls nous, agafa'ls del layout per defecte.
                PadLayout(fallback.items.map { parsed[it.control] ?: it })
            }.getOrDefault(fallback)
        }

    }
}
