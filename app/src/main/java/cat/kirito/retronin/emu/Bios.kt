package cat.kirito.retronin.emu

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import cat.kirito.retronin.systems.GameSystem
import java.io.File
import java.security.MessageDigest

/**
 * BIOS opcionals. Cap consola en necessita: cada emulador porta la seva BIOS
 * integrada (melonDS FreeBIOS, mGBA HLE, PCSX ReARMed HLE). Si l'usuari té les
 * seves BIOS originals, les copiem a la carpeta "system" amb el nom que busca
 * cada nucli, i el nucli les fa servir automàticament (més compatibilitat a PS1).
 */
object Bios {
    data class Entry(val file: String, val system: GameSystem, val region: String, val md5: String)

    val known = listOf(
        Entry("scph5501.bin", GameSystem.PSX, "Amèrica", "490f666e1afb15b7362b406ed1cea246"),
        Entry("scph5502.bin", GameSystem.PSX, "Europa", "32736f17079d0b2b7024407c39bd3050"),
        Entry("scph5500.bin", GameSystem.PSX, "Japó", "8dd7d5296a650fac7319bce665a6a53c"),
        Entry("scph1001.bin", GameSystem.PSX, "Amèrica (v2.2)", "924e392ed05558ffdb115408c263dccf"),
        Entry("scph7001.bin", GameSystem.PSX, "Amèrica (v4.1)", "1e68c231d0896b7eadcad1d7d8e76129"),
        Entry("scph101.bin", GameSystem.PSX, "PSone (v4.5)", "6e3735ff4c7dc899ee98981385f6f3d0"),
        Entry("gba_bios.bin", GameSystem.GBA, "Game Boy Advance", "a860e8c0b6d573d191e4ec7db1b1e4f6"),
        Entry("bios_CD_U.bin", GameSystem.SEGACD, "Amèrica", "2efd74e3232ff260e371b99f84024f7f"),
        Entry("bios_CD_E.bin", GameSystem.SEGACD, "Europa", "e66fa1dc5820d254611fdcdba0662372"),
        Entry("bios_CD_J.bin", GameSystem.SEGACD, "Japó", "278a9397d192149e84e820ac621a8edd"),
    )

    fun dir(context: Context) = File(context.filesDir, "system").apply { mkdirs() }

    fun installed(context: Context): List<Entry> = known.filter { File(dir(context), it.file).exists() }

    /**
     * Importa un fitxer de BIOS. Es reconeix pel contingut (MD5) i, si no, pel nom.
     * Retorna un missatge per a l'usuari.
     */
    fun import(context: Context, uri: Uri): String {
        val name = displayName(context, uri) ?: "fitxer"
        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
            // cap BIOS fa més de 4 MB: així no llegim un joc sencer per error
            val buf = input.readNBytesCompat(4 * 1024 * 1024 + 1)
            if (buf.size > 4 * 1024 * 1024) return "$name: és massa gran per ser una BIOS"
            buf
        } ?: return "$name: no s'ha pogut llegir"
        val md5 = MessageDigest.getInstance("MD5").digest(bytes).joinToString("") { "%02x".format(it) }
        val normalized = name.lowercase().replace("-", "").replace(" ", "")
        val entry = known.firstOrNull { it.md5 == md5 }
            ?: known.firstOrNull { normalized.endsWith(it.file.lowercase()) }
            ?: return "$name: no és cap BIOS coneguda (PlayStation, GBA o Mega CD)"
        val target = File(dir(context), entry.file)
        val tmp = File(target.parentFile, target.name + ".tmp")
        tmp.writeBytes(bytes)
        if (!tmp.renameTo(target)) { target.writeBytes(bytes); tmp.delete() }
        val warn = if (entry.md5 != md5) " (no coincideix amb la versió coneguda: pot no funcionar)" else ""
        return "BIOS ${entry.system.displayName} · ${entry.region} instal·lada$warn"
    }

    /** Cert si la consola no necessita BIOS o si ja n'hi ha alguna d'instal·lada. */
    fun ready(context: Context, system: GameSystem): Boolean =
        system.requiredBios.isEmpty() || system.requiredBios.any { File(dir(context), it).exists() }

    fun remove(context: Context, entry: Entry) { File(dir(context), entry.file).delete() }

    private fun displayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun java.io.InputStream.readNBytesCompat(max: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        var total = 0
        while (total < max) {
            val n = read(buf, 0, minOf(buf.size, max - total))
            if (n < 0) break
            out.write(buf, 0, n); total += n
        }
        return out.toByteArray()
    }
}
