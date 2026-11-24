package cat.kirito.retronin.skins

import androidx.compose.ui.graphics.Color

/** Textura subtil damunt la carcassa. */
enum class Pattern { NONE, CARBON, PETALS, WAVES, STARS, BRUSHED, DOTS }

enum class SkinCategory(val label: String) {
    NEON("Degradats"), DS("Família DS"), HANDHELD("Portàtils clàssiques"), HOME("Consoles de sobretaula"),
}

/** Acabat de la cara dels botons. */
enum class FaceStyle {
    CONVEX,   // bombat i brillant (consola moderna)
    CONCAVE,  // còncau, amb el centre enfonsat (comandaments de 16 bits)
    RUBBER,   // goma mat, sense brillantor (comandaments de 8 bits)
}

enum class DPadStyle { CROSS_3D, FLAT }

/** SELECT / START: dins d'un canal, o càpsules de goma inclinades amb el nom a sota. */
enum class PillStyle { GROOVE, PILLS }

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
    val bodyColors: List<Color>? = null, // degradat diagonal de diversos colors (skins de neó)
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
    val abxyLabels: List<Color>? = null, // color propi de l'etiqueta de cada botó (A, B, X, Y)
    val glow: Color? = null,             // halo en prémer

    // Estil (per a les skins inspirades en comandaments retro)
    val faceStyle: FaceStyle = FaceStyle.CONVEX,
    val dpadStyle: DPadStyle = DPadStyle.CROSS_3D,
    val pillStyle: PillStyle = PillStyle.GROOVE,
    val abxyTilt: Float = 0f,            // graus: inclina el rombe ABXY (p. ex. -25 = estil portàtil clàssic)
    val housingStripes: List<Color> = emptyList(), // ratlles fines damunt la pantalla
    val panel: Color? = null,            // placa fosca darrere els controls
    val panelStripes: Color? = null,
    val speakerSlots: Boolean = false,   // reixeta d'altaveu en diagonal
) {
    fun faceFor(index: Int): Pair<Color, Color> = abxy?.getOrNull(index) ?: (faceLight to faceDark)
    fun labelFor(index: Int): Color = abxyLabels?.getOrNull(index) ?: abxyLabel ?: label
}
