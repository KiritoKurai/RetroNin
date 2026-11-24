package cat.kirito.retronin.emu

import android.content.Context
import android.net.Uri
import cat.kirito.retronin.data.Game
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Còpia local de les ROMs que es juguen.
 *
 * Amb Android modern (accés per carpetes/SAF) l'emulador no pot obrir directament
 * els fitxers de la carpeta de jocs, i passar-li el descriptor compartit feia que
 * de vegades es tanqués dues vegades i l'app petava. La solució robusta és donar-li
 * un fitxer propi dins de l'app. Només es guarden els últims jocs oberts.
 */
object RomCache {
    private const val KEEP = 3

    private fun root(context: Context) = File(context.cacheDir, "roms")

    fun cachedFile(context: Context, game: Game) = File(File(root(context), game.id), game.fileName)

    /** Retorna el fitxer local del joc, copiant-lo si cal. [onProgress] rep 0..1. */
    suspend fun prepare(context: Context, game: Game, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val target = cachedFile(context, game)
        if (target.exists() && target.length() > 0 && (game.size <= 0 || target.length() == game.size)) {
            target.parentFile?.setLastModified(System.currentTimeMillis())
            return@withContext target
        }
        target.parentFile?.mkdirs()
        val tmp = File(target.parentFile, target.name + ".part")
        val input = context.contentResolver.openInputStream(Uri.parse(game.uri))
            ?: throw IOException("No es pot obrir la ROM")
        input.use { inp ->
            tmp.outputStream().use { out ->
                val buf = ByteArray(1 shl 20)
                var copied = 0L
                while (true) {
                    val n = inp.read(buf)
                    if (n < 0) break
                    out.write(buf, 0, n)
                    copied += n
                    if (game.size > 0) onProgress((copied.toFloat() / game.size).coerceIn(0f, 1f))
                }
            }
        }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) throw IOException("No s'ha pogut preparar la ROM")
        target.parentFile?.setLastModified(System.currentTimeMillis())
        trim(context, keepId = game.id)
        target
    }

    /** Deixa només els [KEEP] jocs més recents per no omplir la memòria. */
    private fun trim(context: Context, keepId: String) {
        val dirs = root(context).listFiles()?.filter { it.isDirectory } ?: return
        dirs.filter { it.name != keepId }
            .sortedByDescending { it.lastModified() }
            .drop(KEEP - 1)
            .forEach { it.deleteRecursively() }
    }

    /** Espai que ocupen les còpies (per mostrar-ho a Ajustos). */
    fun sizeBytes(context: Context): Long = root(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clear(context: Context) { root(context).deleteRecursively() }
}
