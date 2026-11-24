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
    private const val MAX_BYTES = 2_500_000_000L

    private fun root(context: Context) = File(context.cacheDir, "roms")

    /** Fitxer que s'obre amb l'emulador (si la ROM ve dins d'un .zip, l'extreta). */
    fun cachedFile(context: Context, game: Game) =
        File(File(root(context), game.id), game.zipEntry?.substringAfterLast('/') ?: game.fileName)

    /** Retorna el fitxer local del joc, copiant-lo si cal (amb els seus .bin si és un .cue). [onProgress] rep 0..1. */
    suspend fun prepare(context: Context, game: Game, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val target = cachedFile(context, game)
        val dir = target.parentFile!!
        val files = listOf(Triple(game.fileName, game.uri, game.size)) +
            game.companions.map { Triple(it.name, it.uri, it.size) }
        fun upToDate(name: String, size: Long): Boolean {
            val f = File(dir, name)
            return f.exists() && f.length() > 0 && (size <= 0 || f.length() == size)
        }
        val ready = if (game.zipEntry != null) target.exists() && target.length() > 0
        else files.all { (n, _, sz) -> upToDate(n, sz) }
        if (ready) {
            dir.setLastModified(System.currentTimeMillis())
            return@withContext target
        }
        dir.mkdirs()
        val total = files.sumOf { it.third.coerceAtLeast(0) }
        var copied = 0L
        for ((name, uri, size) in files) {
            if (upToDate(name, size)) { copied += size.coerceAtLeast(0); continue }
            val out = File(dir, name)
            val tmp = File(dir, "$name.part")
            val input = context.contentResolver.openInputStream(Uri.parse(uri))
                ?: throw IOException("No es pot obrir $name")
            input.use { inp ->
                tmp.outputStream().use { o ->
                    val buf = ByteArray(1 shl 20)
                    while (true) {
                        val n = inp.read(buf)
                        if (n < 0) break
                        o.write(buf, 0, n)
                        copied += n
                        if (total > 0) onProgress((copied.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            if (out.exists()) out.delete()
            if (!tmp.renameTo(out)) throw IOException("No s'ha pogut preparar $name")
        }
        game.zipEntry?.let { entry ->
            // treu la ROM del zip i esborra el zip copiat (no cal guardar-lo dues vegades)
            val zipFile = File(dir, game.fileName)
            java.util.zip.ZipFile(zipFile).use { zf ->
                val e = zf.getEntry(entry) ?: throw IOException("No s'ha trobat $entry dins del zip")
                val tmp = File(dir, target.name + ".part")
                zf.getInputStream(e).use { inp -> tmp.outputStream().use { inp.copyTo(it, 1 shl 20) } }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) throw IOException("No s'ha pogut extreure $entry")
            }
            if (zipFile != target) zipFile.delete()
        }
        dir.setLastModified(System.currentTimeMillis())
        trim(context, keepId = game.id)
        target
    }

    /** Deixa només els [KEEP] jocs més recents (i no més de [MAX_BYTES]) per no omplir la memòria. */
    private fun trim(context: Context, keepId: String) {
        val dirs = root(context).listFiles()?.filter { it.isDirectory && it.name != keepId }
            ?.sortedByDescending { it.lastModified() } ?: return
        var budget = MAX_BYTES - File(root(context), keepId).walkTopDown().filter { it.isFile }.sumOf { it.length() }
        dirs.forEachIndexed { i, d ->
            val size = d.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            if (i >= KEEP - 1 || size > budget) d.deleteRecursively() else budget -= size
        }
    }

    /** Espai que ocupen les còpies (per mostrar-ho a Ajustos). */
    fun sizeBytes(context: Context): Long = root(context).walkTopDown().filter { it.isFile }.sumOf { it.length() }

    fun clear(context: Context) { root(context).deleteRecursively() }
}
