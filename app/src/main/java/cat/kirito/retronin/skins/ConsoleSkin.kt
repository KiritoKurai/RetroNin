package cat.kirito.retronin.skins

import androidx.compose.ui.graphics.Color

/** Textura dibuixada damunt la carcassa. */
enum class Pattern { NONE, CARBON, DOTS, PETALS, CIRCUIT, WOOD, WAVES, SYNTH_GRID, STARS, BRUSHED, PIXELS }

/** Com es pinten els botons. */
enum class ButtonKind {
    CONVEX,   // plàstic amb volum i ombra (estil consola real)
    FLAT,     // color sòlid, net
    OUTLINE,  // només el contorn
    GLASS,    // translúcid amb reflex
    NEON,     // contorn lluminós
}

enum class DPadKind { CROSS_3D, CROSS_FLAT, CROSS_OUTLINE, CROSS_NEON }

enum class SkinCategory(val label: String) {
    CLASSIC("Clàssiques"), MATTE("Mat"), CLEAR("Translúcides"), MINIMAL("Minimal"),
    JAPAN("Japó"), NEON("Neó"), RETRO("Retro"), NATURE("Natura"),
}

data class ConsoleSkin(
    val id: String,
    val name: String,
    val category: SkinCategory,

    // Carcassa
    val bodyTop: Color,
    val bodyBottom: Color,
    val bodyAlpha: Float = 1f,         // <1 deixa veure el "circuit" de les translúcides
    val pattern: Pattern = Pattern.NONE,
    val patternColor: Color = Color.Transparent,
    val sheen: Float = 0f,             // reflex diagonal (0..1)
    val edgeHighlight: Color = Color(0x22FFFFFF),

    // Marc de les pantalles
    val bezel: Color,
    val bezelEdge: Color = Color(0x33000000),
    val bezelRadiusDp: Float = 18f,
    val bezelPaddingDp: Float = 6f,
    val led: Color? = null,

    // Botons
    val buttonKind: ButtonKind,
    val buttonFace: Color,
    val buttonLabel: Color,
    val abxy: List<Color>? = null,     // colors propis per A, B, X, Y (null = buttonFace)
    val abxyLabelTint: Boolean = false,
    val pressedTint: Color = Color(0x33000000),
    val glow: Color? = null,

    // Creu
    val dpadKind: DPadKind,
    val dpadColor: Color,
    val dpadMark: Color,

    // Detalls
    val logo: String? = "RETRONIN",
    val logoColor: Color = Color(0x55FFFFFF),
    val speakerGrill: Boolean = false,
    val seal: Color? = null,           // segell vermell estil hanko
) {
    fun faceColor(index: Int): Color = abxy?.getOrNull(index) ?: buttonFace
}
