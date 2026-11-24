package cat.kirito.retronin.emu

import android.content.Context
import java.io.File

/**
 * Desades: la memòria de la partida (SRAM, el que el joc desa ell sol) i
 * els estats ràpids (slots). Slot 0 = desada automàtica en sortir.
 */
class Saves(context: Context, private val saveName: String) {
    private val savesDir = File(context.filesDir, "saves").apply { mkdirs() }
    private val statesDir = File(context.filesDir, "states").apply { mkdirs() }

    val savesPath: String get() = savesDir.absolutePath

    private val sramFile get() = File(savesDir, "$saveName.srm")
    private fun stateFile(slot: Int) = File(statesDir, "$saveName.slot$slot.state")

    fun readSram(): ByteArray? = sramFile.takeIf { it.exists() && it.length() > 0 }?.readBytes()

    fun writeSram(data: ByteArray) {
        if (data.isEmpty()) return
        atomicWrite(sramFile, data)
    }

    fun readState(slot: Int): ByteArray? = stateFile(slot).takeIf { it.exists() }?.readBytes()
    fun writeState(slot: Int, data: ByteArray) = atomicWrite(stateFile(slot), data)
    fun stateTimestamp(slot: Int): Long? = stateFile(slot).takeIf { it.exists() }?.lastModified()

    private fun atomicWrite(target: File, data: ByteArray) {
        val tmp = File(target.parentFile, target.name + ".tmp")
        tmp.writeBytes(data)
        if (!tmp.renameTo(target)) {
            target.writeBytes(data); tmp.delete()
        }
    }

    /**
     * Importa una partida d'un altre emulador (.sav, .dsv, .srm) com a SRAM d'aquest joc.
     * Fa una còpia de seguretat de la partida actual i esborra la desada automàtica
     * (si no, "Continuar" tornaria a l'estat antic per sobre de la partida importada).
     * Retorna la mida final o llança una excepció amb el motiu.
     */
    fun importSave(raw: ByteArray): Int {
        val data = normalizeSave(raw)
        require(data.isNotEmpty()) { "El fitxer és buit" }
        sramFile.takeIf { it.exists() }?.let { it.copyTo(File(savesDir, "$saveName.srm.bak"), overwrite = true) }
        writeSram(data)
        File(statesDir, "$saveName.slot$AUTO_SLOT.state").delete()
        return data.size
    }

    /** Exporta la partida actual en format .sav pla (compatible amb la majoria d'emuladors). */
    fun exportSave(): ByteArray? = readSram()

    companion object {
        private const val DESMUME_FOOTER = "|<--Snip above here to create a raw sav by excluding this DeSmuME savedata footer:"

        /**
         * Converteix formats habituals a una partida "crua":
         *  - .dsv de DeSmuME: treu el peu de 122 bytes
         *  - fitxers amb uns quants bytes de més: retalla a la mida estàndard (potència de 2)
         */
        fun normalizeSave(raw: ByteArray): ByteArray {
            var data = raw
            val marker = DESMUME_FOOTER.toByteArray(Charsets.US_ASCII)
            val idx = lastIndexOf(data, marker)
            if (idx > 0) data = data.copyOf(idx)

            val pow2 = Integer.highestOneBit(data.size)
            if (data.size != pow2 && data.size - pow2 in 1..256) data = data.copyOf(pow2)
            return data
        }

        private fun lastIndexOf(haystack: ByteArray, needle: ByteArray): Int {
            if (needle.size > haystack.size) return -1
            val start = maxOf(0, haystack.size - 4096)
            outer@ for (i in haystack.size - needle.size downTo start) {
                for (j in needle.indices) if (haystack[i + j] != needle[j]) continue@outer
                return i
            }
            return -1
        }

        const val AUTO_SLOT = 0
        const val ROTATE_SLOT = 9   // estat temporal en girar el mòbil
        val MANUAL_SLOTS = 1..4

        fun hasAutoState(context: Context, saveName: String) =
            File(File(context.filesDir, "states"), "$saveName.slot$AUTO_SLOT.state").exists()
    }
}

/** Configuració del nucli melonDS (libretro). */
object MelonDs {
    const val CORE_LIB = "libmelonds_libretro_android.so"
    const val SCREEN_LAYOUT = "melonds_screen_layout1"

    /** Proporció (amplada / alçada) de la imatge que genera el nucli per a cada disposició. */
    fun aspectFor(layout: String): Float = when (layout) {
        "left-right", "right-left" -> 512f / 192f
        "hybrid-top", "hybrid-bottom", "flipped-hybrid-top", "flipped-hybrid-bottom", "largescreen-top" -> 768f / 384f
        else -> 256f / 384f
    }

    fun defaultVariables(screenLayout: String) = mapOf(
        "melonds_number_of_screen_layouts" to "1",
        SCREEN_LAYOUT to screenLayout,
        "melonds_touch_mode" to "Touch",
        // Disposició híbrida: pantalla principal gran i les dues petites al costat
        "melonds_hybrid_ratio" to "2",
        // només la pantalla tàctil petita (sense repetir la principal)
        "melonds_hybrid_small_screen" to "one",
        "melonds_screen_gap" to "0",
        "melonds_threaded_renderer" to "enabled",
        "melonds_jit_enable" to "enabled",
        // Arrenca directament el joc (no cal BIOS original gràcies al FreeBIOS de melonDS)
        "melonds_boot_directly" to "enabled",
        "melonds_console_mode" to "DS",
    )
}
