package cat.kirito.retronin.systems

import cat.kirito.retronin.emu.MelonDs
import cat.kirito.retronin.input.PadControl

/**
 * Consoles suportades. Per afegir-ne una de nova: afegeix-la aquí i posa el seu
 * nucli libretro a jniLibs. La geometria, els controls i la skin surten d'aquí.
 */
enum class GameSystem(
    val id: String,
    val displayName: String,
    val shortName: String,
    val extensions: Set<String>,
    val coreLib: String,
    /** Proporció de la imatge (amplada / alçada) tal com es mostra. */
    val screenAspect: Float,
    /** Carpeta de libretro-thumbnails per a les caràtules. */
    val thumbnailsRepo: String,
    /** Botons que té el comandament de la consola (MENÚ i RÀPID hi són sempre). */
    val buttons: Set<PadControl>,
    /** Skin per defecte quan el joc no en té cap de triada. */
    val defaultSkin: String,
    /** Opcions del nucli. */
    val coreVariables: Map<String, String> = emptyMap(),
    /** Etiquetes pròpies dels botons (p. ex. símbols de PlayStation). */
    val faceLabels: Map<PadControl, String> = emptyMap(),
) {
    NDS(
        id = "nds", displayName = "Nintendo DS", shortName = "DS",
        extensions = setOf("nds"),
        coreLib = MelonDs.CORE_LIB,
        screenAspect = 256f / 384f,
        thumbnailsRepo = "Nintendo_-_Nintendo_DS",
        buttons = FULL,
        defaultSkin = "lite_polar",
    ),
    GBA(
        id = "gba", displayName = "Game Boy Advance", shortName = "GBA",
        extensions = setOf("gba"),
        coreLib = "libmgba_libretro_android.so",
        screenAspect = 240f / 160f,
        thumbnailsRepo = "Nintendo_-_Game_Boy_Advance",
        buttons = setOf(PadControl.DPAD, PadControl.A, PadControl.B, PadControl.L, PadControl.R, PadControl.START, PadControl.SELECT),
        defaultSkin = "advance01",
        coreVariables = mapOf(
            // si no hi ha BIOS original, fa servir la integrada (funciona amb tots els jocs)
            "mgba_skip_bios" to "ON",
            "mgba_solar_sensor_level" to "0",
        ),
    ),
    GB(
        id = "gb", displayName = "Game Boy", shortName = "GB",
        extensions = setOf("gb"),
        coreLib = "libgambatte_libretro_android.so",
        screenAspect = 160f / 144f,
        thumbnailsRepo = "Nintendo_-_Game_Boy",
        buttons = TWO_BUTTONS,
        defaultSkin = "pocket89",
        coreVariables = mapOf(
            // paleta verdosa de la pantalla original
            "gambatte_gb_colorization" to "internal",
            "gambatte_gb_internal_palette" to "GB - DMG",
            "gambatte_gb_bootloader" to "disabled",
        ),
    ),
    GBC(
        id = "gbc", displayName = "Game Boy Color", shortName = "GBC",
        extensions = setOf("gbc"),
        coreLib = "libgambatte_libretro_android.so",
        screenAspect = 160f / 144f,
        thumbnailsRepo = "Nintendo_-_Game_Boy_Color",
        buttons = TWO_BUTTONS,
        defaultSkin = "color98_raim",
        coreVariables = mapOf("gambatte_gb_bootloader" to "disabled"),
    ),
    NES(
        id = "nes", displayName = "NES", shortName = "NES",
        extensions = setOf("nes", "fds", "unf", "unif"),
        coreLib = "libfceumm_libretro_android.so",
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Nintendo_-_Nintendo_Entertainment_System",
        buttons = TWO_BUTTONS,
        defaultSkin = "control85",
        coreVariables = mapOf("fceumm_aspect" to "4:3"),
    ),
    SNES(
        id = "snes", displayName = "Super Nintendo", shortName = "SNES",
        extensions = setOf("sfc", "smc", "fig", "swc"),
        coreLib = "libsnes9x_libretro_android.so",
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Nintendo_-_Super_Nintendo_Entertainment_System",
        buttons = FULL,
        defaultSkin = "super90",
        coreVariables = mapOf("snes9x_aspect" to "4:3"),
    ),
    PSX(
        id = "psx", displayName = "PlayStation", shortName = "PS1",
        extensions = setOf("cue", "chd", "pbp"),
        coreLib = "libpcsx_rearmed_libretro_android.so",
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Sony_-_PlayStation",
        buttons = FULL + setOf(PadControl.L2, PadControl.R2),
        defaultSkin = "station94",
        coreVariables = mapOf(
            // BIOS original si n'hi ha; si no, la integrada (HLE)
            "pcsx_rearmed_bios" to "auto",
            "pcsx_rearmed_drc" to "enabled",
            "pcsx_rearmed_pad1type" to "standard",
            "pcsx_rearmed_show_bios_bootlogo" to "disabled",
        ),
        faceLabels = mapOf(
            PadControl.A to "○", PadControl.B to "✕", PadControl.X to "△", PadControl.Y to "□",
        ),
    ),
    ;

    /** Té diverses disposicions de pantalles (només la DS). */
    val hasScreenLayouts: Boolean get() = this == NDS

    /** Proporció de la imatge per a una disposició de pantalles. */
    fun aspectFor(screenLayout: String): Float =
        if (this == NDS) MelonDs.aspectFor(screenLayout) else screenAspect

    fun variables(screenLayout: String): Map<String, String> =
        if (this == NDS) MelonDs.defaultVariables(screenLayout) else coreVariables

    fun labelFor(control: PadControl): String = faceLabels[control] ?: control.label

    fun has(control: PadControl): Boolean =
        control == PadControl.MENU || control == PadControl.FAST || control in buttons

    companion object {
        fun forFile(name: String): GameSystem? {
            val ext = name.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { ext in it.extensions }
        }
        fun byId(id: String?) = entries.firstOrNull { it.id == id } ?: NDS
    }
}

private val FULL = setOf(
    PadControl.DPAD, PadControl.A, PadControl.B, PadControl.X, PadControl.Y,
    PadControl.L, PadControl.R, PadControl.START, PadControl.SELECT,
)
private val TWO_BUTTONS = setOf(PadControl.DPAD, PadControl.A, PadControl.B, PadControl.START, PadControl.SELECT)
