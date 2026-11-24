package cat.kirito.retronin.skins

import androidx.compose.ui.graphics.Color

/**
 * Catàleg de skins de RetroNin, inspirades en consoles clàssiques (noms i colors
 * evocadors, sense logos ni marques). Totes originals i gratuïtes.
 */
object Skins {
    val all: List<ConsoleSkin> = listOf(
        // ===================== Degradats de neó =====================
        neon("neo_synth", "Synthwave", listOf(0xFFFF1FD2, 0xFFA21CF0, 0xFF2E1BFF), darkButtons = true, glow = 0xFFFF4FE0),
        neon("neo_sunset", "Posta de sol", listOf(0xFFFF8A3D, 0xFFFF3D7F, 0xFF8A2BE2), darkButtons = false, glow = 0xFFFFB36B),
        neon("neo_ocean", "Oceà", listOf(0xFF00E5D4, 0xFF00A6FB, 0xFF3A3FE0), darkButtons = false, glow = 0xFF5CF2FF),
        neon("neo_aurora", "Aurora", listOf(0xFF1DE9B6, 0xFF7C4DFF, 0xFFFF4FA3), darkButtons = true, glow = 0xFF7CFFD8),
        neon("neo_toxic", "Tòxic", listOf(0xFFC6FF3D, 0xFF2EE59D, 0xFF00897B), darkButtons = true, glow = 0xFFD4FF5C),
        neon("neo_ember", "Brasa", listOf(0xFFFFD23F, 0xFFFF6B2C, 0xFFD7263D), darkButtons = true, glow = 0xFFFFC44D),
        neon("neo_candy", "Cotó de sucre", listOf(0xFFFFB3E6, 0xFFC7A6FF, 0xFF9AD8FF), darkButtons = false, glow = 0xFFFFFFFF),
        neon("neo_midnight", "Mitjanit", listOf(0xFF3A0CA3, 0xFF1B1464, 0xFF050A30), darkButtons = true, glow = 0xFF8C7CFF),

        // ===================== Família DS =====================
        ConsoleSkin(
            id = "lite_polar", name = "Lite Polar", category = SkinCategory.DS,
            bodyTop = Color(0xFFF2F2F4), bodyBottom = Color(0xFFE1E1E5), rim = Color(0xB3FFFFFF),
            faceLight = Color(0xFFFFFFFF), faceDark = Color(0xFFECECEF), faceBorder = Color(0xFFD2D2D8),
            label = Color(0xFFA2A2AA), mark = Color(0xFFB8B8C0), markHighlight = Color(0xE6FFFFFF),
            shadow = Color(0x4D28283C), groove = Color(0xFFD8D8DD), text = Color(0xFF9B9BA3),
        ),
        ConsoleSkin(
            id = "lite_onix", name = "Lite Ònix", category = SkinCategory.DS,
            bodyTop = Color(0xFF2B2C31), bodyBottom = Color(0xFF16171A), rim = Color(0x1AFFFFFF),
            housing = Color(0xFF050506),
            faceLight = Color(0xFF3C3D43), faceDark = Color(0xFF26272C), faceBorder = Color(0xFF4B4C53),
            label = Color(0xFF9091A0), mark = Color(0xFF17181B), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x8C000000), groove = Color(0xFF1C1D21), text = Color(0xFF7E7F88),
        ),
        ConsoleSkin(
            id = "lite_cobalt", name = "Lite Cobalt", category = SkinCategory.DS,
            bodyTop = Color(0xFF2347A0), bodyBottom = Color(0xFF142C6C), rim = Color(0x33FFFFFF),
            housing = Color(0xFF060A16),
            faceLight = Color(0xFF3358B8), faceDark = Color(0xFF1E3A80), faceBorder = Color(0xFF4A6CCB),
            label = Color(0xFFD2DCFF), mark = Color(0xFF0F1D45), markHighlight = Color(0x26FFFFFF),
            shadow = Color(0x99000A24), groove = Color(0xFF15306F), text = Color(0xFFB7C6F5),
        ),
        ConsoleSkin(
            id = "lite_carmesi", name = "Lite Carmesí", category = SkinCategory.DS,
            bodyTop = Color(0xFFC0172F), bodyBottom = Color(0xFF7E0B1E), rim = Color(0x33FFFFFF),
            housing = Color(0xFF0B0405),
            faceLight = Color(0xFF34343A), faceDark = Color(0xFF18181C), faceBorder = Color(0xFF45454C),
            label = Color(0xFFEDEDF1), mark = Color(0xFF0B0B0D), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x99300008), groove = Color(0xFF730A1B), text = Color(0xFFFFD9DF),
        ),

        // ===================== Portàtils clàssiques =====================
        // 1989: gris càlid, marc blau grisós amb ratlles, botons magenta inclinats
        ConsoleSkin(
            id = "pocket89", name = "Pocket '89", category = SkinCategory.HANDHELD,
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
        // 1998: plàstic lila translúcid amb el circuit a la vista
        ConsoleSkin(
            id = "color98_raim", name = "Color '98 Raïm", category = SkinCategory.HANDHELD,
            bodyTop = Color(0xD98B5CF6), bodyBottom = Color(0xE63B1A85), circuit = Color(0x8C7CF5D8),
            glass = true, rim = Color(0x4DFFFFFF), housing = Color(0xFF0E0820),
            faceLight = Color(0xFFA98BFF), faceDark = Color(0xFF6A3FE0), faceBorder = Color(0x59FFFFFF),
            label = Color(0xE6F1ECFF), mark = Color(0x99220E5C), markHighlight = Color(0x40FFFFFF),
            shadow = Color(0x80140830), groove = Color(0x99281064), text = Color(0xB3EDE7FF),
            glow = Color(0xFFB69CFF), dpadStyle = DPadStyle.FLAT, pillStyle = PillStyle.PILLS,
        ),
        // 1998: vermell baia translúcid
        ConsoleSkin(
            id = "color98_baia", name = "Color '98 Baia", category = SkinCategory.HANDHELD,
            bodyTop = Color(0xDBD61E3A), bodyBottom = Color(0xE6780819), circuit = Color(0x8CFFC878),
            glass = true, rim = Color(0x4DFFFFFF), housing = Color(0xFF140205),
            faceLight = Color(0xFFF2556E), faceDark = Color(0xFFB5132E), faceBorder = Color(0x59FFFFFF),
            label = Color(0xD9FFEBEE), mark = Color(0x995A000F), markHighlight = Color(0x40FFFFFF),
            shadow = Color(0x80280008), groove = Color(0x995A0514), text = Color(0xB3FFDCE1),
            glow = Color(0xFFFF6A82), dpadStyle = DPadStyle.FLAT, pillStyle = PillStyle.PILLS,
        ),
        // 2001: indi, botons grisos
        ConsoleSkin(
            id = "advance01", name = "Advance '01", category = SkinCategory.HANDHELD,
            bodyTop = Color(0xFF4E43A8), bodyBottom = Color(0xFF30287A), rim = Color(0x33FFFFFF),
            housing = Color(0xFF110F24),
            faceLight = Color(0xFFD3D1E2), faceDark = Color(0xFFA9A6C2), faceBorder = Color(0xFF8D89AE),
            label = Color(0xFF3B3578), mark = Color(0xFF8581A6), markHighlight = Color(0x99FFFFFF),
            shadow = Color(0x99100A40), groove = Color(0xFF2B2470), text = Color(0xFFD8D4FF),
            pillStyle = PillStyle.PILLS,
        ),
        // 1995: negre i vermell
        ConsoleSkin(
            id = "virtual95", name = "Virtual '95", category = SkinCategory.HANDHELD,
            bodyTop = Color(0xFF1A1A1C), bodyBottom = Color(0xFF0B0B0C), rim = Color(0x33FF2A2A),
            housing = Color(0xFF000000),
            faceLight = Color(0xFF2E2E33), faceDark = Color(0xFF151518), faceBorder = Color(0xFF5A1414),
            label = Color(0xFFFF3030), mark = Color(0xFF080808), markHighlight = Color(0x33FF3030),
            shadow = Color(0xB3000000), groove = Color(0xFF141416), text = Color(0xFFFF3030),
            glow = Color(0xFFFF3030), housingStripes = listOf(Color(0xFFD01A1A)),
        ),

        // 1991: portàtil negra apaïsada, botons foscos i text blau
        ConsoleSkin(
            id = "gear91", name = "Gear '91", category = SkinCategory.HANDHELD,
            bodyTop = Color(0xFF2A2B2F), bodyBottom = Color(0xFF17181B), rim = Color(0x1AFFFFFF),
            pattern = Pattern.DOTS, patternColor = Color(0x08FFFFFF),
            housing = Color(0xFF060607),
            faceLight = Color(0xFF3A3C44), faceDark = Color(0xFF22242A), faceBorder = Color(0xFF4A4C55),
            label = Color(0xFF7FB2FF), mark = Color(0xFF111215), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x99000000), groove = Color(0xFF1C1D21), text = Color(0xFF7FB2FF),
            abxy = List(4) { Color(0xFF2F3B5C) to Color(0xFF1B2440) },
            abxyLabel = Color(0xFFBFD6FF),
            housingStripes = listOf(Color(0xFF3D6FD8)),
        ),

        // ===================== Consoles de sobretaula =====================
        // 1977: negre amb fusta, text taronja
        ConsoleSkin(
            id = "fusta77", name = "Fusta '77", category = SkinCategory.HOME,
            bodyTop = Color(0xFF6B4226), bodyBottom = Color(0xFF3E2414), rim = Color(0x26FFE0C0),
            pattern = Pattern.BRUSHED, patternColor = Color(0x14000000),
            housing = Color(0xFF0C0C0D),
            faceLight = Color(0xFF2B2B2E), faceDark = Color(0xFF151517), faceBorder = Color(0xFF0B0B0C),
            label = Color(0xFFF08A24), mark = Color(0xFF0A0A0B), markHighlight = Color(0x14FFFFFF),
            shadow = Color(0x99180A00), groove = Color(0xFF2A1A0E), text = Color(0xFFF5B46A),
            abxy = List(4) { Color(0xFFD9452B) to Color(0xFFA42A16) },
            abxyLabel = Color(0xFFFFFFFF),
            faceStyle = FaceStyle.RUBBER, dpadStyle = DPadStyle.FLAT,
            panel = Color(0xFF161617), panelStripes = Color(0xFFF08A24),
        ),
        // 1985: gris clar, placa negra amb ratlles, botons vermells de goma
        ConsoleSkin(
            id = "control85", name = "Control '85", category = SkinCategory.HOME,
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
        // 1990: gris, botons còncaus de quatre colors
        ConsoleSkin(
            id = "super90", name = "Súper '90", category = SkinCategory.HOME,
            bodyTop = Color(0xFFDCDBE2), bodyBottom = Color(0xFFC8C7D0), rim = Color(0xB3FFFFFF),
            housing = Color(0xFF2A2A30),
            faceLight = Color(0xFF4A4A52), faceDark = Color(0xFF33333A), faceBorder = Color(0xFF26262B),
            label = Color(0xFF6E6A86), mark = Color(0xFF1E1E22), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x5528283C), groove = Color(0xFFBDBCC6), text = Color(0xFF6E6A86),
            abxy = listOf(
                Color(0xFFE2413F) to Color(0xFFB5262A), Color(0xFFF5C32C) to Color(0xFFCB9A12),
                Color(0xFF3C63C8) to Color(0xFF26449A), Color(0xFF3BA55A) to Color(0xFF237A3E),
            ),
            abxyLabel = Color(0xE6FFFFFF),
            faceStyle = FaceStyle.CONCAVE, pillStyle = PillStyle.PILLS,
        ),
        // 1996: gris fosc, A blava, B verda i botons C grocs
        ConsoleSkin(
            id = "ultra96", name = "Ultra '96", category = SkinCategory.HOME,
            bodyTop = Color(0xFF8E8E96), bodyBottom = Color(0xFF6E6E77), rim = Color(0x59FFFFFF),
            housing = Color(0xFF1A1A1E),
            faceLight = Color(0xFF55555E), faceDark = Color(0xFF393940), faceBorder = Color(0xFF2C2C32),
            label = Color(0xFFE6E6EC), mark = Color(0xFF26262B), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x66202028), groove = Color(0xFF5E5E66), text = Color(0xFFE6E6EC),
            abxy = listOf(
                Color(0xFF3D67D6) to Color(0xFF24439E), // (A de libretro, no s'usa)
                Color(0xFF3D67D6) to Color(0xFF24439E), // A (blava)
                Color(0xFF3BAA5C) to Color(0xFF237A3E), // (X, no s'usa)
                Color(0xFF3BAA5C) to Color(0xFF237A3E), // B (verda)
                Color(0xFFF6C934) to Color(0xFFC99A0E), // botons C (grocs)
            ),
            abxyLabels = listOf(
                Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFF5A4300),
            ),
            faceStyle = FaceStyle.CONCAVE,
        ),
        // 2004: portàtil negra brillant, símbols de colors
        ConsoleSkin(
            id = "portable04", name = "Portable '04", category = SkinCategory.HANDHELD,
            bodyTop = Color(0xFF26262B), bodyBottom = Color(0xFF0D0D10), rim = Color(0x33FFFFFF),
            glass = true,
            housing = Color(0xFF020203),
            faceLight = Color(0xFF34343A), faceDark = Color(0xFF1C1C21), faceBorder = Color(0xFF45454D),
            label = Color(0xFFB9B9C4), mark = Color(0xFF0C0C0E), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0xB3000000), groove = Color(0xFF16161A), text = Color(0xFFB9B9C4),
            abxyLabels = listOf(
                Color(0xFFFF6A73), Color(0xFF7FA7FF), Color(0xFF4FD49A), Color(0xFFF59AD8),
            ),
            pillStyle = PillStyle.PILLS,
        ),
        // 1994: gris clar, botons foscos amb símbols de colors
        ConsoleSkin(
            id = "station94", name = "Station '94", category = SkinCategory.HOME,
            bodyTop = Color(0xFFCFCFD3), bodyBottom = Color(0xFFB9B9BF), rim = Color(0xB3FFFFFF),
            pattern = Pattern.BRUSHED, patternColor = Color(0x06000000),
            housing = Color(0xFF222226),
            faceLight = Color(0xFF6A6A72), faceDark = Color(0xFF4A4A52), faceBorder = Color(0xFF3A3A40),
            label = Color(0xFFDADAE0), mark = Color(0xFF3A3A40), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x5528283C), groove = Color(0xFFA9A9B0), text = Color(0xFF5A5A64),
            abxy = List(4) { Color(0xFF55555D) to Color(0xFF38383F) },
            abxyLabels = listOf(
                Color(0xFFFF6A73), // ○
                Color(0xFF7FA7FF), // ✕
                Color(0xFF4FD49A), // △
                Color(0xFFF59AD8), // □
            ),
            pillStyle = PillStyle.PILLS,
        ),
        // 1988: negre mat, text vermell
        ConsoleSkin(
            id = "mega88", name = "Mega '88", category = SkinCategory.HOME,
            bodyTop = Color(0xFF222224), bodyBottom = Color(0xFF111112), rim = Color(0x14FFFFFF),
            pattern = Pattern.DOTS, patternColor = Color(0x0AFFFFFF),
            housing = Color(0xFF050505),
            faceLight = Color(0xFF3A3A3E), faceDark = Color(0xFF1C1C1F), faceBorder = Color(0xFF4A4A4F),
            label = Color(0xFFB8B8C0), mark = Color(0xFF0E0E10), markHighlight = Color(0x1AFFFFFF),
            shadow = Color(0x99000000), groove = Color(0xFF1A1A1C), text = Color(0xFFE02A3C),
            dpadStyle = DPadStyle.FLAT,
        ),
        // 1998: blanc amb accents taronja
        ConsoleSkin(
            id = "dream98", name = "Dream '98", category = SkinCategory.HOME,
            bodyTop = Color(0xFFF3F2EE), bodyBottom = Color(0xFFDCDAD2), rim = Color(0xB3FFFFFF),
            housing = Color(0xFF1C1C1F),
            faceLight = Color(0xFFFFFFFF), faceDark = Color(0xFFEDEBE5), faceBorder = Color(0xFFD3D0C6),
            label = Color(0xFFF26B1D), mark = Color(0xFFC9C5B9), markHighlight = Color(0xE6FFFFFF),
            shadow = Color(0x4D3C3228), groove = Color(0xFFD9D6CD), text = Color(0xFFF26B1D),
            housingStripes = listOf(Color(0xFFF26B1D)),
        ),
        // 2001: cub lila, A verda i B vermella
        ConsoleSkin(
            id = "cub01", name = "Cub '01", category = SkinCategory.HOME,
            bodyTop = Color(0xFF5A4AB0), bodyBottom = Color(0xFF3E3186), rim = Color(0x33FFFFFF),
            housing = Color(0xFF15122C),
            faceLight = Color(0xFF8C86B8), faceDark = Color(0xFF6B6599), faceBorder = Color(0xFF4E4880),
            label = Color(0xFFE9E6FF), mark = Color(0xFF3A346A), markHighlight = Color(0x26FFFFFF),
            shadow = Color(0x80140E40), groove = Color(0xFF35296F), text = Color(0xB3E9E6FF),
            abxy = listOf(
                Color(0xFF34C77A) to Color(0xFF1F9A58), Color(0xFFE5484D) to Color(0xFFB52A30),
                Color(0xFFC9C6DE) to Color(0xFFA29EC0), Color(0xFFC9C6DE) to Color(0xFFA29EC0),
            ),
            abxyLabel = Color(0xE6FFFFFF),
        ),
    )

    const val DEFAULT_ID = "lite_polar"

    /**
     * Skin de degradat: cos amb tres colors en diagonal, marc fosc i botons
     * foscos de vidre (o blancs, si el degradat és fosc... o a l'inrevés).
     */
    private fun neon(id: String, name: String, colors: List<Long>, darkButtons: Boolean, glow: Long): ConsoleSkin {
        val cs = colors.map { Color(it) }
        return ConsoleSkin(
            id = id, name = name, category = SkinCategory.NEON,
            bodyTop = cs.first(), bodyBottom = cs.last(), bodyColors = cs,
            glass = true, rim = Color(0x59FFFFFF),
            housing = Color(0xFF0A0614),
            faceLight = if (darkButtons) Color(0xFF2B1F45) else Color(0xFFFFFFFF),
            faceDark = if (darkButtons) Color(0xFF150C28) else Color(0xFFE9E3F5),
            faceBorder = if (darkButtons) Color(0x66FFFFFF) else Color(0xFFD6CCEB),
            label = if (darkButtons) Color(0xFFFFFFFF) else Color(0xFF3B2A66),
            mark = if (darkButtons) Color(0xFF0A0614) else Color(0xFFC9BEE0),
            markHighlight = Color(0x40FFFFFF),
            shadow = Color(0x80100020), groove = Color(0x33000000), text = Color(0xE6FFFFFF),
            glow = Color(glow),
            pillStyle = PillStyle.PILLS,
        )
    }

    fun byId(id: String?) = all.firstOrNull { it.id == id } ?: all.first { it.id == DEFAULT_ID }
}
