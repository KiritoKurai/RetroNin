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

    companion object {
        const val AUTO_SLOT = 0
        val MANUAL_SLOTS = 1..4

        fun hasAutoState(context: Context, saveName: String) =
            File(File(context.filesDir, "states"), "$saveName.slot$AUTO_SLOT.state").exists()
    }
}

/** Configuració del nucli melonDS (libretro). */
object MelonDs {
    const val CORE_LIB = "libmelonds_libretro_android.so"
    const val SCREEN_LAYOUT = "melonds_screen_layout1"

    fun defaultVariables(screenLayout: String) = mapOf(
        "melonds_number_of_screen_layouts" to "1",
        SCREEN_LAYOUT to screenLayout,
        "melonds_touch_mode" to "Touch",
        "melonds_threaded_renderer" to "enabled",
        "melonds_jit_enable" to "enabled",
        // Arrenca directament el joc (no cal BIOS original gràcies al FreeBIOS de melonDS)
        "melonds_boot_directly" to "enabled",
        "melonds_console_mode" to "DS",
    )
}
