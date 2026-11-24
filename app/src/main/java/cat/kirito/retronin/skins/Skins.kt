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

        // ---------- Inspirades en comandaments retro ----------
        // Portàtil de 1989: gris càlid, marc blau grisós amb ratlles, botons magenta inclinats
        ConsoleSkin(
            id = "pocket89", name = "Pocket '89", category = SkinCategory.RETRO_PAD,
            bodyTop = Color(0xFFD3D1C8), bodyBottom = Color(0xFFC2C0B6), rim = Color(0x99FFFFFF),
            pattern = Pattern.BRUSHED, patternColor = Color(0x08000000),
            housing = Color(0xFF5E6276),
            faceLight = Color(0xFF3A3A42), faceDark = Color(0xFF24242A), faceBorder = Color(0xFF17171B),
            label = Color(0xFF2E3170), mark = Color(0xFF141418), markHighlight = Color(0x14FFFFFF),
            shadow = Color(0x66443C2C), groove = Color(0xFFB4B2A8), text = Color(0xFF2E3170),
            abxy = List(4) { Color(0xFFB2306A) to Color(0xFF861A4C) },
            abxyLabel = Color(0xFF2E3170),
            faceStyle = FaceStyle.CONCAVE, dpadStyle = DPadStyle.FLAT, pillStyle = PillStyle.PILLS,
            abxyTilt = -25f,
            housingStripes = listOf(Color(0xFF8E1C55), Color(0xFF2A2D6E)),
            speakerSlots = true,
        ),
        // Comandament de 8 bits: gris clar, placa negra amb ratlles, botons vermells de goma
        ConsoleSkin(
            id = "vuitbits", name = "8 Bits", category = SkinCategory.RETRO_PAD,
            bodyTop = Color(0xFFDDDCDA), bodyBottom = Color(0xFFCBCAC7), rim = Color(0xB3FFFFFF),
            housing = Color(0xFF151516),
            faceLight = Color(0xFF2A2A2D), faceDark = Color(0xFF151517), faceBorder = Color(0xFF0C0C0D),
            label = Color(0xFFC8102E), mark = Color(0xFF0A0A0B), markHighlight = Color(0x14FFFFFF),
            shadow = Color(0x66000000), groove = Color(0xFF3A3A3D), text = Color(0xFFC8102E),
            abxy = List(4) { Color(0xFFD8283E) to Color(0xFFA30F24) },
            abxyLabel = Color(0xFFFFFFFF),
            faceStyle = FaceStyle.RUBBER, dpadStyle = DPadStyle.FLAT, pillStyle = PillStyle.PILLS,
            panel = Color(0xFF1B1B1D), panelStripes = Color(0xFF8E8E93),
        ),
        // Comandament de 16 bits: gris, botons còncaus de quatre colors
        ConsoleSkin(
            id = "setzebits", name = "16 Bits", category = SkinCategory.RETRO_PAD,
            bodyTop = Color(0xFFDCDBE2), bodyBottom = Color(0xFFC8C7D0), rim = Color(0xB3FFFFFF),
            housing = Color(0xFF2A2A30),
            faceLight = Color(0xFF4A4A52), faceDark = Color(0xFF33333A), faceBorder = Color(0xFF26262B),
            label = Color(0xFF6E6A86), mark = Color(0xFF1E1E22), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x5528283C), groove = Color(0xFFBDBCC6), text = Color(0xFF6E6A86),
            abxy = listOf(
                Color(0xFFE2413F) to Color(0xFFB5262A),   // A vermell
                Color(0xFFF5C32C) to Color(0xFFCB9A12),   // B groc
                Color(0xFF3C63C8) to Color(0xFF26449A),   // X blau
                Color(0xFF3BA55A) to Color(0xFF237A3E),   // Y verd
            ),
            abxyLabel = Color(0xE6FFFFFF),
            faceStyle = FaceStyle.CONCAVE, pillStyle = PillStyle.PILLS,
        ),
        // Comandament de 16 bits lila: cos gris clar, botons lila còncaus
        ConsoleSkin(
            id = "lilabits", name = "16 Bits Lila", category = SkinCategory.RETRO_PAD,
            bodyTop = Color(0xFFE4E3E8), bodyBottom = Color(0xFFD0CFD6), rim = Color(0xB3FFFFFF),
            housing = Color(0xFF2C2A34),
            faceLight = Color(0xFF55535E), faceDark = Color(0xFF3B3944), faceBorder = Color(0xFF2B2932),
            label = Color(0xFF6B4FA8), mark = Color(0xFF22212A), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x5528283C), groove = Color(0xFFC4C2CC), text = Color(0xFF6B4FA8),
            abxy = listOf(
                Color(0xFF7D5CC2) to Color(0xFF5A3E98), Color(0xFF7D5CC2) to Color(0xFF5A3E98),
                Color(0xFFB9ACDA) to Color(0xFF9585BE), Color(0xFFB9ACDA) to Color(0xFF9585BE),
            ),
            abxyLabel = Color(0xE6FFFFFF),
            faceStyle = FaceStyle.CONCAVE, pillStyle = PillStyle.PILLS,
        ),
        // Comandament negre de sis botons dels 90: negre mat, botons brillants i text vermell
        ConsoleSkin(
            id = "megablack", name = "Mega Negre", category = SkinCategory.RETRO_PAD,
            bodyTop = Color(0xFF222224), bodyBottom = Color(0xFF111112), rim = Color(0x14FFFFFF),
            pattern = Pattern.DOTS, patternColor = Color(0x0AFFFFFF),
            housing = Color(0xFF050505),
            faceLight = Color(0xFF3A3A3E), faceDark = Color(0xFF1C1C1F), faceBorder = Color(0xFF4A4A4F),
            label = Color(0xFFB8B8C0), mark = Color(0xFF0E0E10), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x99000000), groove = Color(0xFF1A1A1C), text = Color(0xFFD8283E),
            dpadStyle = DPadStyle.FLAT,
        ),
        // Cub morat dels 2000: lila intens, A verd, B vermell
        ConsoleSkin(
            id = "cubmorat", name = "Cub Morat", category = SkinCategory.RETRO_PAD,
            bodyTop = Color(0xFF5A4AB0), bodyBottom = Color(0xFF3E3186), rim = Color(0x33FFFFFF),
            housing = Color(0xFF15122C),
            faceLight = Color(0xFF8C86B8), faceDark = Color(0xFF6B6599), faceBorder = Color(0xFF4E4880),
            label = Color(0xFFE9E6FF), mark = Color(0xFF3A346A), markHighlight = Color(0x26FFFFFF),
            shadow = Color(0x80140E40), groove = Color(0xFF35296F), text = Color(0xB3E9E6FF),
            abxy = listOf(
                Color(0xFF34C77A) to Color(0xFF1F9A58),   // A verd
                Color(0xFFE5484D) to Color(0xFFB52A30),   // B vermell
                Color(0xFFC9C6DE) to Color(0xFFA29EC0),   // X gris
                Color(0xFFC9C6DE) to Color(0xFFA29EC0),   // Y gris
            ),
            abxyLabel = Color(0xE6FFFFFF),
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
