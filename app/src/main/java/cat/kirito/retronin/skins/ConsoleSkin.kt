package cat.kirito.retronin.skins

import androidx.compose.ui.graphics.Color

/** Textura subtil damunt la carcassa. */
enum class Pattern { NONE, CARBON, PETALS, WAVES, STARS, BRUSHED, DOTS }

enum class SkinCategory(val label: String) {
    CLASSIC("Clàssiques"), CLEAR("Translúcides"), PASTEL("Pastel"), JAPAN("Japó"), RETRO("Retro"),
}

/**
 * Una skin és el "material" de la consola. Totes comparteixen el mateix disseny
 * (carcassa, marc negre de les pantalles, pestanyes L/R, creu i botons amb volum)
 * i canvien colors, transparència i textura.
 */
data class ConsoleSkin(
    val id: String,
    val name: String,
    val category: SkinCategory,

    // Carcassa
    val bodyTop: Color,
    val bodyBottom: Color,
    val circuit: Color? = null,          // translúcides: circuit visible a través del plàstic
    val glass: Boolean = false,          // reflex de plàstic transparent
    val pattern: Pattern = Pattern.NONE,
    val patternColor: Color = Color.Transparent,
    val rim: Color,                      // llum del cantell

    // Marc de les pantalles
    val housing: Color = Color(0xFF09090B),

    // Botons
    val faceLight: Color,
    val faceDark: Color,
    val faceBorder: Color,
    val label: Color,
    val mark: Color,                     // ranures gravades de la creu
    val markHighlight: Color,
    val shadow: Color,
    val groove: Color,                   // canal de SELECT/START
    val text: Color,                     // textos impresos a la carcassa
    val abxy: List<Pair<Color, Color>>? = null, // colors propis (clar, fosc) per A, B, X, Y
    val abxyLabel: Color? = null,
    val glow: Color? = null,             // halo en prémer
) {
    fun faceFor(index: Int): Pair<Color, Color> = abxy?.getOrNull(index) ?: (faceLight to faceDark)
}
