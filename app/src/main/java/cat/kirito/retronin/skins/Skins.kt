package cat.kirito.retronin.skins

import androidx.compose.ui.graphics.Color

enum class ButtonShape { CIRCLE, ROUNDED, DIAMOND_CUT }

/**
 * Una "skin" defineix l'aspecte dels controls tàctils.
 * Totes són originals de RetroNin i totes estan disponibles gratis.
 */
data class Skin(
    val id: String,
    val name: String,
    val shape: ButtonShape,
    val face: Color,             // color base dels botons
    val facePressed: Color,
    val outline: Color,
    val label: Color,
    val abxy: List<Color>,       // A, B, X, Y (accent de cada lletra)
    val dpad: Color,
    val dpadArrow: Color,
    val glow: Color? = null,     // halo en prémer (null = sense)
    val outlineWidth: Float = 2f,
    val previewBackground: Color = Color(0xFF15161D),
)

object Skins {
    val all = listOf(
        Skin(
            id = "neo", name = "Neó",
            shape = ButtonShape.CIRCLE,
            face = Color(0x33FFFFFF), facePressed = Color(0x8C2DE2E6),
            outline = Color(0xFF2DE2E6), label = Color.White,
            abxy = listOf(Color(0xFFFF3D6E), Color(0xFFFFC93D), Color(0xFF2DE2E6), Color(0xFF7CFF6B)),
            dpad = Color(0x33FFFFFF), dpadArrow = Color(0xFF2DE2E6),
            glow = Color(0xFF2DE2E6),
            previewBackground = Color(0xFF0B0C18),
        ),
        Skin(
            id = "sakura", name = "Sakura",
            shape = ButtonShape.CIRCLE,
            face = Color(0x55FFE3EC), facePressed = Color(0xCCFF9DBB),
            outline = Color(0xFFFFB3C9), label = Color(0xFF6B2340),
            abxy = listOf(Color(0xFFE8457A), Color(0xFFF08FB0), Color(0xFFB86FD9), Color(0xFF8FC9A8)),
            dpad = Color(0x55FFE3EC), dpadArrow = Color(0xFFE8457A),
            glow = Color(0xFFFFB3C9),
            previewBackground = Color(0xFF2A1720),
        ),
        Skin(
            id = "grafit", name = "Grafit",
            shape = ButtonShape.ROUNDED,
            face = Color(0x66202228), facePressed = Color(0xCC3A3D47),
            outline = Color(0xFF55596A), label = Color(0xFFE6E7EC),
            abxy = listOf(Color(0xFFE6E7EC), Color(0xFFE6E7EC), Color(0xFFE6E7EC), Color(0xFFE6E7EC)),
            dpad = Color(0x66202228), dpadArrow = Color(0xFFB8BBC7),
            outlineWidth = 1.5f,
            previewBackground = Color(0xFF101114),
        ),
        Skin(
            id = "crema", name = "Crema",
            shape = ButtonShape.CIRCLE,
            face = Color(0xCCEDE6D6), facePressed = Color(0xFFCFC5AE),
            outline = Color(0xFF8A8270), label = Color(0xFF3B372E),
            abxy = listOf(Color(0xFFB5384B), Color(0xFFB5384B), Color(0xFF3F5C9A), Color(0xFF3F5C9A)),
            dpad = Color(0xCC4A4740), dpadArrow = Color(0xFFEDE6D6),
            outlineWidth = 1.5f,
            previewBackground = Color(0xFF2B2924),
        ),
        Skin(
            id = "glac", name = "Glaç",
            shape = ButtonShape.DIAMOND_CUT,
            face = Color(0x1AFFFFFF), facePressed = Color(0x4DFFFFFF),
            outline = Color(0x80FFFFFF), label = Color(0xCCFFFFFF),
            abxy = listOf(Color(0xCCFFFFFF), Color(0xCCFFFFFF), Color(0xCCFFFFFF), Color(0xCCFFFFFF)),
            dpad = Color(0x1AFFFFFF), dpadArrow = Color(0xCCFFFFFF),
            glow = Color.White, outlineWidth = 1f,
            previewBackground = Color(0xFF1A2A3A),
        ),
        Skin(
            id = "kitsune", name = "Kitsune",
            shape = ButtonShape.ROUNDED,
            face = Color(0x55331A0A), facePressed = Color(0xCCFF7A1A),
            outline = Color(0xFFFF7A1A), label = Color(0xFFFFE9D6),
            abxy = listOf(Color(0xFFFF7A1A), Color(0xFFFFB061), Color(0xFFFFD9A8), Color(0xFFFFE9D6)),
            dpad = Color(0x55331A0A), dpadArrow = Color(0xFFFF7A1A),
            glow = Color(0xFFFF7A1A),
            previewBackground = Color(0xFF1C0F08),
        ),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id } ?: all.first()
}
