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
    /** BIOS imprescindibles (fitxers a la carpeta system; n'hi ha prou amb un). */
    val requiredBios: List<String> = emptyList(),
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
    N3DS(
        id = "3ds", displayName = "Nintendo 3DS", shortName = "3DS",
        extensions = setOf("3ds", "cci", "cxi", "3dsx"),
        coreLib = "libcitra_libretro_android.so",
        screenAspect = 400f / 480f,
        thumbnailsRepo = "Nintendo_-_Nintendo_3DS",
        buttons = FULL + setOf(PadControl.STICK_L, PadControl.L2, PadControl.R2),
        defaultSkin = "lite_polar",
        coreVariables = mapOf(
            "citra_use_cpu_jit" to "enabled",
            "citra_use_hw_shaders" to "enabled",
            "citra_use_shader_jit" to "enabled",
            "citra_use_hw_shader_cache" to "enabled",
            // resolució nativa: el que més ajuda a evitar tirons (els jocs de 3DS són molt pesats)
            "citra_resolution_factor" to "1x",
            "citra_use_acc_geo_shaders" to "enabled",
            "citra_use_acc_mul" to "enabled",
            "citra_mouse_touchscreen" to "enabled",
            "citra_touch_touchscreen" to "enabled",
            "citra_use_virtual_sd" to "enabled",
            "citra_use_libretro_save_path" to "LibRetro Default",
        ),
        faceLabels = mapOf(PadControl.L2 to "ZL", PadControl.R2 to "ZR"),
    ),
    ARCADE(
        id = "arcade", displayName = "Arcade", shortName = "ARC",
        extensions = emptySet(),   // .zip que no conté cap ROM de consola
        coreLib = "libfbneo_libretro_android.so",
        screenAspect = 4f / 3f,
        thumbnailsRepo = "FBNeo_-_Arcade_Games",
        buttons = FULL,
        defaultSkin = "mega88",
        coreVariables = mapOf("fbneo-allow-patched-romsets" to "enabled"),
        faceLabels = mapOf(PadControl.SELECT to "COIN"),
    ),
    N64(
        id = "n64", displayName = "Nintendo 64", shortName = "N64",
        extensions = setOf("n64", "z64", "v64"),
        coreLib = "libmupen64plus_next_gles3_libretro_android.so",
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Nintendo_-_Nintendo_64",
        // A i B de la N64 = B i Y de libretro; Z = L2; botons C = palanca dreta
        buttons = setOf(
            PadControl.STICK_L, PadControl.DPAD, PadControl.B, PadControl.Y, PadControl.L, PadControl.R,
            PadControl.L2, PadControl.START,
            PadControl.C_UP, PadControl.C_DOWN, PadControl.C_LEFT, PadControl.C_RIGHT,
        ),
        defaultSkin = "ultra96",
        coreVariables = mapOf(
            "mupen64plus-rdp-plugin" to "gliden64",
            "mupen64plus-rsp-plugin" to "hle",
            "mupen64plus-cpucore" to "dynamic_recompiler",
            "mupen64plus-43screensize" to "960x720",
            "mupen64plus-astick-deadzone" to "10",
            "mupen64plus-pak1" to "memory",
        ),
        faceLabels = mapOf(PadControl.B to "A", PadControl.Y to "B", PadControl.L2 to "Z"),
    ),
    PSP(
        id = "psp", displayName = "PSP", shortName = "PSP",
        extensions = setOf("iso", "cso"),   // .pbp es reconeix pel contingut (pot ser de PS1)
        coreLib = "libppsspp_libretro_android.so",
        screenAspect = 480f / 272f,
        thumbnailsRepo = "Sony_-_PlayStation_Portable",
        buttons = FULL + PadControl.STICK_L,
        defaultSkin = "portable04",
        coreVariables = mapOf(
            "ppsspp_cpu_core" to "JIT",
            "ppsspp_internal_resolution" to "960x544",
            "ppsspp_button_preference" to "Cross",
            "ppsspp_fast_memory" to "enabled",
        ),
        faceLabels = mapOf(
            PadControl.A to "○", PadControl.B to "✕", PadControl.X to "△", PadControl.Y to "□",
        ),
    ),
    MD(
        id = "md", displayName = "Mega Drive", shortName = "MD",
        extensions = setOf("md", "gen", "smd", "bin"),
        coreLib = GENESIS,
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Sega_-_Mega_Drive_-_Genesis",
        buttons = THREE_BUTTONS,
        defaultSkin = "mega88",
        faceLabels = mapOf(PadControl.Y to "A", PadControl.B to "B", PadControl.A to "C"),
    ),
    SEGACD(
        id = "segacd", displayName = "Mega CD", shortName = "MCD",
        extensions = emptySet(),   // .cue que es reconeix pel contingut del disc
        coreLib = GENESIS,
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Sega_-_Mega-CD_-_Sega_CD",
        buttons = THREE_BUTTONS,
        defaultSkin = "mega88",
        faceLabels = mapOf(PadControl.Y to "A", PadControl.B to "B", PadControl.A to "C"),
        requiredBios = listOf("bios_CD_U.bin", "bios_CD_E.bin", "bios_CD_J.bin"),
    ),
    SMS(
        id = "sms", displayName = "Master System", shortName = "SMS",
        extensions = setOf("sms"),
        coreLib = GENESIS,
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Sega_-_Master_System_-_Mark_III",
        buttons = TWO_BUTTONS - PadControl.SELECT,
        defaultSkin = "mega88",
        faceLabels = mapOf(PadControl.B to "1", PadControl.A to "2", PadControl.START to "PAUSE"),
    ),
    GG(
        id = "gg", displayName = "Game Gear", shortName = "GG",
        extensions = setOf("gg"),
        coreLib = GENESIS,
        screenAspect = 160f / 144f,
        thumbnailsRepo = "Sega_-_Game_Gear",
        buttons = TWO_BUTTONS - PadControl.SELECT,
        defaultSkin = "gear91",
        faceLabels = mapOf(PadControl.B to "1", PadControl.A to "2"),
    ),
    PCE(
        id = "pce", displayName = "PC Engine", shortName = "PCE",
        extensions = setOf("pce", "sgx"),
        coreLib = "libmednafen_pce_fast_libretro_android.so",
        screenAspect = 4f / 3f,
        thumbnailsRepo = "NEC_-_PC_Engine_-_TurboGrafx_16",
        buttons = TWO_BUTTONS,
        defaultSkin = "dream98",
        faceLabels = mapOf(PadControl.A to "I", PadControl.B to "II", PadControl.START to "RUN"),
    ),
    NGP(
        id = "ngp", displayName = "Neo Geo Pocket", shortName = "NGP",
        extensions = setOf("ngp"),
        coreLib = NGP_CORE,
        screenAspect = 160f / 152f,
        thumbnailsRepo = "SNK_-_Neo_Geo_Pocket",
        buttons = TWO_BUTTONS - PadControl.SELECT,
        defaultSkin = "pocket89",
        faceLabels = mapOf(PadControl.START to "OPTION"),
    ),
    NGPC(
        id = "ngpc", displayName = "Neo Geo Pocket Color", shortName = "NGPC",
        extensions = setOf("ngc"),
        coreLib = NGP_CORE,
        screenAspect = 160f / 152f,
        thumbnailsRepo = "SNK_-_Neo_Geo_Pocket_Color",
        buttons = TWO_BUTTONS - PadControl.SELECT,
        defaultSkin = "color98_baia",
        faceLabels = mapOf(PadControl.START to "OPTION"),
    ),
    WS(
        id = "ws", displayName = "WonderSwan", shortName = "WS",
        extensions = setOf("ws"),
        coreLib = WSWAN_CORE,
        screenAspect = 224f / 144f,
        thumbnailsRepo = "Bandai_-_WonderSwan",
        buttons = TWO_BUTTONS - PadControl.SELECT,
        defaultSkin = "lite_onix",
    ),
    WSC(
        id = "wsc", displayName = "WonderSwan Color", shortName = "WSC",
        extensions = setOf("wsc"),
        coreLib = WSWAN_CORE,
        screenAspect = 224f / 144f,
        thumbnailsRepo = "Bandai_-_WonderSwan_Color",
        buttons = TWO_BUTTONS - PadControl.SELECT,
        defaultSkin = "lite_cobalt",
    ),
    LYNX(
        id = "lynx", displayName = "Atari Lynx", shortName = "LYNX",
        extensions = setOf("lnx"),
        coreLib = "libhandy_libretro_android.so",
        screenAspect = 160f / 102f,
        thumbnailsRepo = "Atari_-_Lynx",
        buttons = TWO_BUTTONS - PadControl.SELECT + setOf(PadControl.L, PadControl.R),
        defaultSkin = "virtual95",
        faceLabels = mapOf(PadControl.L to "OPT 1", PadControl.R to "OPT 2", PadControl.START to "PAUSE"),
    ),
    A2600(
        id = "a2600", displayName = "Atari 2600", shortName = "2600",
        extensions = setOf("a26"),
        coreLib = "libstella_libretro_android.so",
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Atari_-_2600",
        buttons = setOf(PadControl.DPAD, PadControl.B, PadControl.SELECT, PadControl.START),
        defaultSkin = "fusta77",
        faceLabels = mapOf(PadControl.B to "FIRE", PadControl.START to "RESET"),
    ),
    A7800(
        id = "a7800", displayName = "Atari 7800", shortName = "7800",
        extensions = setOf("a78"),
        coreLib = "libprosystem_libretro_android.so",
        screenAspect = 4f / 3f,
        thumbnailsRepo = "Atari_-_7800",
        buttons = TWO_BUTTONS,
        defaultSkin = "fusta77",
        faceLabels = mapOf(PadControl.B to "1", PadControl.A to "2", PadControl.START to "PAUSE"),
    ),
    ;

    /** Té diverses disposicions de pantalles (només la DS). */
    val hasScreenLayouts: Boolean get() = this == NDS

    /** Proporció de la imatge per a una disposició de pantalles. */
    fun aspectFor(screenLayout: String): Float = when (this) {
        NDS -> MelonDs.aspectFor(screenLayout)
        // 3DS: dalt 400x240 i a sota 320x240 (vertical); en horitzontal, la de dalt gran
        // i la tàctil petita al costat (pantalla gran 4 vegades: (400·4 + 320) / (240·4) = 2)
        N3DS -> if (screenLayout == "large") 7f / 3f else 400f / 480f
        else -> screenAspect
    }

    fun variables(screenLayout: String): Map<String, String> = when (this) {
        NDS -> MelonDs.defaultVariables(screenLayout)
        N3DS -> coreVariables + ("citra_layout_option" to
            if (screenLayout == "large") "Side by Side" else "Default Top-Bottom Screen")
        else -> coreVariables
    }

    /** Disposició de pantalles fixa per orientació (per a les consoles sense opcions). */
    fun fixedLayout(portrait: Boolean): String = when (this) {
        N3DS -> if (portrait) "top-bottom" else "large"
        else -> "single"
    }

    /**
     * Pantalla gran + tàctil redibuixades per separat (null = la imatge tal qual).
     * Cada zona: on es dibuixa (x0,x1,y0,y1) i d'on es treu de la imatge del nucli.
     *  - DS híbrida: la tàctil (a baix a la dreta) puja a dalt a la dreta.
     *  - 3DS horitzontal: el nucli les dona una al costat de l'altra (400+320) i les
     *    posem amb la de dalt gran i la tàctil a mitja alçada, a dalt a la dreta.
     */
    fun splitQuads(screenLayout: String): FloatArray? = when {
        this == NDS && screenLayout == "hybrid-top" -> {
            val k = 2f / 3f
            floatArrayOf(0f, k, 0f, 1f, 0f, k, 0f, 1f, k, 1f, 0f, 0.5f, k, 1f, 0.5f, 1f)
        }
        this == N3DS && screenLayout == "large" -> {
            val k = BIG_3DS; val s = 400f / 720f
            floatArrayOf(0f, k, 0f, 1f, 0f, s, 0f, 1f, k, 1f, 0f, 0.5f, s, 1f, 0f, 1f)
        }
        else -> null
    }

    /** La imatge s'estira exactament al forat de la skin (l'arcade té jocs verticals: no). */
    val fillsScreen: Boolean get() = this != ARCADE

    fun labelFor(control: PadControl): String = faceLabels[control] ?: control.label

    val hasStick: Boolean get() = PadControl.STICK_L in buttons

    /** Consoles pesades: àudio amb més marge (si no, quan el mòbil no dona l'abast, es talla i va a tirons). */
    val heavy: Boolean get() = this == N3DS || this == PSP || this == N64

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
/** Mega Drive: A B C en fila (A, B, C del nucli = Y, B, A de libretro) i START. */
private val THREE_BUTTONS = setOf(PadControl.DPAD, PadControl.Y, PadControl.B, PadControl.A, PadControl.START)
/** 3DS horitzontal: part de l'amplada per a la pantalla de dalt (5/3 : 2/3 de l'alçada). */
const val BIG_3DS = 5f / 7f
private const val GENESIS = "libgenesis_plus_gx_libretro_android.so"
private const val NGP_CORE = "libmednafen_ngp_libretro_android.so"
private const val WSWAN_CORE = "libmednafen_wswan_libretro_android.so"
