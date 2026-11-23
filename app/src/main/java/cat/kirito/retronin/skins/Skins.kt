package cat.kirito.retronin.skins

import androidx.compose.ui.graphics.Color

/** Catàleg de skins de RetroNin. Totes originals i gratuïtes. */
object Skins {
    val all: List<ConsoleSkin> = listOf(
        // ---------- Clàssiques ----------
        ConsoleSkin(
            id = "blanca", name = "Blanca", category = SkinCategory.CLASSIC,
            bodyTop = Color(0xFFF2F2F4), bodyBottom = Color(0xFFE1E1E5), rim = Color(0xB3FFFFFF),
            faceLight = Color(0xFFFFFFFF), faceDark = Color(0xFFECECEF), faceBorder = Color(0xFFD2D2D8),
            label = Color(0xFFA2A2AA), mark = Color(0xFFB8B8C0), markHighlight = Color(0xE6FFFFFF),
            shadow = Color(0x4D28283C), groove = Color(0xFFD8D8DD), text = Color(0xFF9B9BA3),
        ),
        ConsoleSkin(
            id = "negra", name = "Negra", category = SkinCategory.CLASSIC,
            bodyTop = Color(0xFF2B2C31), bodyBottom = Color(0xFF16171A), rim = Color(0x1AFFFFFF),
            housing = Color(0xFF050506),
            faceLight = Color(0xFF3C3D43), faceDark = Color(0xFF26272C), faceBorder = Color(0xFF4B4C53),
            label = Color(0xFF9091A0), mark = Color(0xFF17181B), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x8C000000), groove = Color(0xFF1C1D21), text = Color(0xFF7E7F88),
        ),
        ConsoleSkin(
            id = "grafit", name = "Grafit", category = SkinCategory.CLASSIC,
            bodyTop = Color(0xFF3A3D44), bodyBottom = Color(0xFF22242A), rim = Color(0x26FFFFFF),
            pattern = Pattern.CARBON, patternColor = Color(0x0FFFFFFF),
            housing = Color(0xFF060607),
            faceLight = Color(0xFF34363D), faceDark = Color(0xFF202227), faceBorder = Color(0xFF55565E),
            label = Color(0xFFD9B666), mark = Color(0xFF15161A), markHighlight = Color(0x1FFFFFFF),
            shadow = Color(0x99000000), groove = Color(0xFF1E2025), text = Color(0xFFBFA05A),
        ),

        // ---------- Translúcides ----------
        ConsoleSkin(
            id = "robi", name = "Robí", category = SkinCategory.CLEAR,
            bodyTop = Color(0xDBD61E3A), bodyBottom = Color(0xE6780819), circuit = Color(0x8CFFC878),
            glass = true, rim = Color(0x4DFFFFFF), housing = Color(0xFF140205),
            faceLight = Color(0xFFF2556E), faceDark = Color(0xFFB5132E), faceBorder = Color(0x59FFFFFF),
            label = Color(0xD9FFEBEE), mark = Color(0x995A000F), markHighlight = Color(0x40FFFFFF),
            shadow = Color(0x80280008), groove = Color(0x995A0514), text = Color(0xB3FFDCE1),
            glow = Color(0xFFFF6A82),
        ),
        ConsoleSkin(
            id = "ametista", name = "Ametista", category = SkinCategory.CLEAR,
            bodyTop = Color(0xD98B5CF6), bodyBottom = Color(0xE63B1A85), circuit = Color(0x8C7CF5D8),
            glass = true, rim = Color(0x4DFFFFFF), housing = Color(0xFF0E0820),
            faceLight = Color(0xFFA98BFF), faceDark = Color(0xFF6A3FE0), faceBorder = Color(0x59FFFFFF),
            label = Color(0xE6F1ECFF), mark = Color(0x99220E5C), markHighlight = Color(0x40FFFFFF),
            shadow = Color(0x80140830), groove = Color(0x99281064), text = Color(0xB3EDE7FF),
            glow = Color(0xFFB69CFF),
        ),
        ConsoleSkin(
            id = "glacera", name = "Glacera", category = SkinCategory.CLEAR,
            bodyTop = Color(0xD9E4F5FF), bodyBottom = Color(0xE6A9D4EE), circuit = Color(0x664A86B0),
            glass = true, rim = Color(0xB3FFFFFF), housing = Color(0xFF0B1A28),
            faceLight = Color(0xFFFFFFFF), faceDark = Color(0xFFD5ECFA), faceBorder = Color(0xFFB4D6EC),
            label = Color(0xFF6E9BBB), mark = Color(0xFF9CC4DD), markHighlight = Color(0xE6FFFFFF),
            shadow = Color(0x5A1E4664), groove = Color(0xB3C7E3F4), text = Color(0xFF6E9BBB),
            glow = Color(0xFFFFFFFF),
        ),

        // ---------- Pastel ----------
        ConsoleSkin(
            id = "sakura", name = "Sakura", category = SkinCategory.PASTEL,
            bodyTop = Color(0xFFFFE9F0), bodyBottom = Color(0xFFF9CADA), rim = Color(0xB3FFFFFF),
            pattern = Pattern.PETALS, patternColor = Color(0x26FF7FA6),
            housing = Color(0xFF1E0D14),
            faceLight = Color(0xFFFFFFFF), faceDark = Color(0xFFFFEAF1), faceBorder = Color(0xFFF2C2D3),
            label = Color(0xFFE47A9C), mark = Color(0xFFF0B3C8), markHighlight = Color(0xE6FFFFFF),
            shadow = Color(0x4D82284B), groove = Color(0xFFF6D3DF), text = Color(0xFFD9779A),
        ),
        ConsoleSkin(
            id = "menta", name = "Menta", category = SkinCategory.PASTEL,
            bodyTop = Color(0xFFE2F8EE), bodyBottom = Color(0xFFBFEBD8), rim = Color(0xB3FFFFFF),
            housing = Color(0xFF0D1F18),
            faceLight = Color(0xFFFFFFFF), faceDark = Color(0xFFEFFAF5), faceBorder = Color(0xFFC3E6D6),
            label = Color(0xFF66B596), mark = Color(0xFFA9D9C4), markHighlight = Color(0xE6FFFFFF),
            shadow = Color(0x4D1E5A46), groove = Color(0xFFCDEBDD), text = Color(0xFF5FAE8F),
            abxy = listOf(
                Color(0xFFFFB3C4) to Color(0xFFF58BA3), Color(0xFFFFE2A3) to Color(0xFFF5C76E),
                Color(0xFFAEDFFF) to Color(0xFF7FC3F0), Color(0xFFD6C4FF) to Color(0xFFB39BF2),
            ),
            abxyLabel = Color(0xE6FFFFFF),
        ),
        ConsoleSkin(
            id = "lavanda", name = "Lavanda", category = SkinCategory.PASTEL,
            bodyTop = Color(0xFFEDE8FB), bodyBottom = Color(0xFFD6CCF2), rim = Color(0xB3FFFFFF),
            housing = Color(0xFF130E22),
            faceLight = Color(0xFFFFFFFF), faceDark = Color(0xFFF1EDFC), faceBorder = Color(0xFFD5CBF0),
            label = Color(0xFF9A88CF), mark = Color(0xFFC6BAE8), markHighlight = Color(0xE6FFFFFF),
            shadow = Color(0x4D3C2D78), groove = Color(0xFFDDD4F4), text = Color(0xFF9283C6),
        ),

        // ---------- Japó ----------
        ConsoleSkin(
            id = "seigaiha", name = "Seigaiha", category = SkinCategory.JAPAN,
            bodyTop = Color(0xFF223468), bodyBottom = Color(0xFF111A3A), rim = Color(0x26FFFFFF),
            pattern = Pattern.WAVES, patternColor = Color(0x1FF1EAD8),
            housing = Color(0xFF060913),
            faceLight = Color(0xFFF4EEDF), faceDark = Color(0xFFDDD5C2), faceBorder = Color(0xFFC9C0AA),
            label = Color(0xFF2A3C70), mark = Color(0xFFB9AF97), markHighlight = Color(0xCCFFFFFF),
            shadow = Color(0x99000010), groove = Color(0xFF16214A), text = Color(0xB3F1EAD8),
        ),
        ConsoleSkin(
            id = "kitsune", name = "Kitsune", category = SkinCategory.JAPAN,
            bodyTop = Color(0xFFFF8A2B), bodyBottom = Color(0xFFDC5512), rim = Color(0x4DFFFFFF),
            housing = Color(0xFF1A0B03),
            faceLight = Color(0xFF34302E), faceDark = Color(0xFF1E1B1A), faceBorder = Color(0xFF4A4542),
            label = Color(0xFFFFB772), mark = Color(0xFF141211), markHighlight = Color(0x1FFFFFFF),
            shadow = Color(0x8C5A1E00), groove = Color(0xFFC54E10), text = Color(0xCC3A1806),
        ),

        // ---------- Retro ----------
        ConsoleSkin(
            id = "crema", name = "Crema '89", category = SkinCategory.RETRO,
            bodyTop = Color(0xFFE6E0D2), bodyBottom = Color(0xFFCFC7B4), rim = Color(0x99FFFFFF),
            pattern = Pattern.BRUSHED, patternColor = Color(0x0A000000),
            housing = Color(0xFF55586A),
            faceLight = Color(0xFF3B3C44), faceDark = Color(0xFF26272D), faceBorder = Color(0xFF1C1D22),
            label = Color(0xFFB9B4A6), mark = Color(0xFF17181C), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x66463C28), groove = Color(0xFFC6BDA8), text = Color(0xFF3E3A86),
            abxy = listOf(
                Color(0xFFC63A63) to Color(0xFF9A1F45), Color(0xFFC63A63) to Color(0xFF9A1F45),
                Color(0xFFC63A63) to Color(0xFF9A1F45), Color(0xFFC63A63) to Color(0xFF9A1F45),
            ),
            abxyLabel = Color(0xCCFFFFFF),
        ),
        ConsoleSkin(
            id = "mitjanit", name = "Mitjanit", category = SkinCategory.RETRO,
            bodyTop = Color(0xFF141B33), bodyBottom = Color(0xFF070A16), rim = Color(0x262DE2E6),
            pattern = Pattern.STARS, patternColor = Color(0x99FFFFFF),
            housing = Color(0xFF02030A),
            faceLight = Color(0xFF232B4A), faceDark = Color(0xFF141A31), faceBorder = Color(0xFF34406A),
            label = Color(0xFF2DE2E6), mark = Color(0xFF0B0F1F), markHighlight = Color(0x262DE2E6),
            shadow = Color(0x99000000), groove = Color(0xFF0E1428), text = Color(0x992DE2E6),
            glow = Color(0xFF2DE2E6),
        ),
    )

    const val DEFAULT_ID = "blanca"

    fun byId(id: String?) = all.firstOrNull { it.id == id } ?: all.first()
}
