package cat.kirito.retronin.data

import android.content.Context
import cat.kirito.retronin.systems.GameSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Busca la caràtula de cada joc a libretro-thumbnails (GitHub).
 * Descarrega una vegada la llista de caràtules de cada consola i hi busca
 * la millor coincidència pel nom del fitxer o pel títol intern de la ROM,
 * encara que el fitxer no tingui el nom exacte.
 */
class CoverResolver(private val context: Context) {
    private val mutex = Mutex()
    private val indexes = mutableMapOf<GameSystem, List<String>>()

    suspend fun resolve(game: Game): String? = withContext(Dispatchers.IO) {
        val names = index(game.system) ?: throw java.io.IOException("Sense connexió")
        val base = game.fileName.substringBeforeLast('.')
        val clean = sanitize(base)

        // 1) Nom exacte (No-Intro)
        names.firstOrNull { it == clean }?.let { return@withContext url(game.system, it) }

        // 2) Coincidència aproximada pel nom del fitxer i pel títol de la ROM
        val queries = listOfNotNull(base, game.title, game.subtitle?.let { "${game.title} $it" })
        var best: String? = null
        var bestScore = 0.0
        for (q in queries) {
            val qTokens = tokens(q)
            if (qTokens.isEmpty()) continue
            for (n in names) {
                var score = similarity(qTokens, tokens(n))
                if (score <= 0.0) continue
                // Prefereix la regió que indiqui el fitxer, i si no, Europa/Espanya
                val regionHint = Regex("\\(([^)]*)\\)").findAll(base).joinToString(" ") { it.groupValues[1] }
                if (regionHint.isNotBlank() && n.contains(regionHint.split(",").first().trim())) score += 0.05
                else if (n.contains("Spain") || n.contains("Europe")) score += 0.03
                if (score > bestScore) { bestScore = score; best = n }
            }
        }
        if (bestScore >= 0.55) best?.let { url(game.system, it) } else null
    }

    private suspend fun index(system: GameSystem): List<String>? = mutex.withLock {
        indexes[system]?.let { return it }
        val cache = File(context.filesDir, "covers_${system.id}.txt")
        val fresh = cache.exists() && System.currentTimeMillis() - cache.lastModified() < 30L * 24 * 3600 * 1000
        val list = if (fresh) cache.readLines() else download(system)?.also { cache.writeText(it.joinToString("\n")) }
            ?: cache.takeIf { it.exists() }?.readLines()
        list?.also { indexes[system] = it }
    }

    private fun download(system: GameSystem): List<String>? = runCatching {
        val api = "https://api.github.com/repos/libretro-thumbnails/${system.thumbnailsRepo}/git/trees/master?recursive=1"
        val conn = (URL(api).openConnection() as HttpURLConnection).apply {
            setRequestProperty("Accept", "application/vnd.github+json")
            connectTimeout = 15000; readTimeout = 60000
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        val tree = JSONObject(body).getJSONArray("tree")
        List(tree.length()) { tree.getJSONObject(it).getString("path") }
            .filter { it.startsWith("Named_Boxarts/") && it.endsWith(".png") }
            .map { it.removePrefix("Named_Boxarts/").removeSuffix(".png") }
    }.getOrNull()

    companion object {
        fun sanitize(name: String) = name.replace(Regex("[&*/:`<>?\\\\|\"]"), "_")

        fun url(system: GameSystem, name: String): String {
            val encoded = URLEncoder.encode(name, "UTF-8").replace("+", "%20")
            return "https://raw.githubusercontent.com/libretro-thumbnails/${system.thumbnailsRepo}/master/Named_Boxarts/$encoded.png"
        }

        private val STOP = setOf("the", "de", "of", "and", "y", "i", "a", "la", "el", "rev", "v1", "en", "fr", "de", "es", "it")

        fun tokens(s: String): Set<String> = s
            .replace(Regex("\\([^)]*\\)|\\[[^]]*]"), " ")
            .lowercase()
            .replace('é', 'e').replace('è', 'e').replace('á', 'a').replace('à', 'a')
            .replace('ó', 'o').replace('ò', 'o').replace('í', 'i').replace('ú', 'u')
            .replace(Regex("[^a-z0-9]+"), " ")
            .split(' ').filter { it.isNotBlank() && it !in STOP }.toSet()

        /** Coeficient de Dice entre conjunts de paraules. */
        fun similarity(a: Set<String>, b: Set<String>): Double {
            if (a.isEmpty() || b.isEmpty()) return 0.0
            val inter = a.count { it in b }
            return 2.0 * inter / (a.size + b.size)
        }
    }
}
