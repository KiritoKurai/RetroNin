package cat.kirito.retronin.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.DocumentsContract
import cat.kirito.retronin.systems.GameSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class Game(
    val id: String,            // hash estable de l'URI
    val uri: String,
    val fileName: String,
    val title: String,
    val subtitle: String?,
    val publisher: String?,
    val gameCode: String,
    val iconPath: String?,
    val size: Long,
    val lastPlayed: Long = 0L,
    val favorite: Boolean = false,
    val systemId: String = GameSystem.NDS.id,
    /** URL de la caràtula; null = encara no buscada, "" = no trobada. */
    val cover: String? = null,
    val extras: List<GameFile> = emptyList(),
) {
    val system: GameSystem get() = GameSystem.byId(systemId)


    /** Nom base per als fitxers de desada (.srm, estats). Per a la DS es manté el d'abans. */
    val saveName: String get() = fileName.substringBeforeLast('.').let {
        if (system == GameSystem.NDS) it else "$it.${system.id}"
    }

    /** Fitxers que el joc necessita al costat (p. ex. els .bin d'un .cue). */
    val companions: List<GameFile> get() = extras
}

/** Fitxer que acompanya el joc (mateixa carpeta). */
data class GameFile(val name: String, val uri: String, val size: Long)

class LibraryRepository private constructor(private val context: Context) {
    private val baseDir: File by lazy {
        runCatching { context.filesDir }.getOrNull() ?: File(System.getProperty("java.io.tmpdir") ?: "/tmp")
    }
    private val file by lazy { File(baseDir, "library.json") }
    private val iconsDir by lazy { File(baseDir, "icons").apply { mkdirs() } }

    private val _games = MutableStateFlow(load())
    val games: StateFlow<List<Game>> = _games.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    /** Només per a previsualitzacions i proves: substitueix la llista sense desar-la. */
    fun replaceForPreview(list: List<Game>) { _games.value = list }

    fun find(id: String) = _games.value.firstOrNull { it.id == id }

    fun toggleFavorite(id: String) = mutate(id) { it.copy(favorite = !it.favorite) }
    fun markPlayed(id: String) = mutate(id) { it.copy(lastPlayed = System.currentTimeMillis()) }

    @Synchronized
    private fun mutate(id: String, block: (Game) -> Game) {
        _games.value = _games.value.map { if (it.id == id) block(it) else it }
        persist()
    }

    /** Escaneja recursivament la carpeta triada (SAF) buscant fitxers .nds. */
    suspend fun scan(treeUri: Uri): Unit = withContext(Dispatchers.IO) {
        if (_scanning.value) return@withContext   // ja n'hi ha un en marxa
        _scanning.value = true
        try {
            val previous = _games.value.associateBy { it.id }
            val found = mutableListOf<Game>()
            val resolver = context.contentResolver
            val rootId = DocumentsContract.getTreeDocumentId(treeUri)
            val stack = ArrayDeque<String>().apply { add(rootId) }

            while (stack.isNotEmpty()) {
                val docId = stack.removeLast()
                val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
                resolver.query(
                    children,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                        DocumentsContract.Document.COLUMN_SIZE,
                    ),
                    null, null, null,
                )?.use { c ->
                    // primer llegim tota la carpeta: un .cue necessita trobar els seus .bin germans
                    data class Entry(val id: String, val name: String, val size: Long)
                    val files = mutableListOf<Entry>()
                    while (c.moveToNext()) {
                        val childId = c.getString(0)
                        val name = c.getString(1) ?: continue
                        val mime = c.getString(2)
                        val size = c.getLong(3)
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) stack.add(childId)
                        else files += Entry(childId, name, size)
                    }
                    val byName = files.associateBy { it.name.lowercase() }
                    fun docUri(e: Entry) = DocumentsContract.buildDocumentUriUsingTree(treeUri, e.id)
                    // pistes dels .cue d'aquesta carpeta: no són jocs per si soles
                    val cues = files.filter { it.name.endsWith(".cue", ignoreCase = true) }
                        .associateWith { cue -> cueTracks(docUri(cue)).mapNotNull { byName[it.lowercase()] } }
                    val tracks = cues.values.flatten().map { it.name.lowercase() }.toSet()
                    for (f in files) {
                        var system = GameSystem.forFile(f.name) ?: continue
                        val uri = docUri(f)
                        val isBin = f.name.endsWith(".bin", ignoreCase = true)
                        // un .bin és de Mega Drive només si no és pista d'un disc i és petit (cartutx)
                        if (isBin && (f.name.lowercase() in tracks || f.size > 8L * 1024 * 1024)) continue
                        val extras = cues[f]?.map { e -> GameFile(e.name, docUri(e).toString(), e.size) } ?: emptyList()
                        if (f.name.endsWith(".pbp", ignoreCase = true) && isPspPbp(uri)) system = GameSystem.PSP
                        if (cues.containsKey(f)) {
                            if (extras.isEmpty()) continue        // .cue sense pistes: no es pot jugar
                            if (isSegaCd(Uri.parse(extras.first().uri))) system = GameSystem.SEGACD
                        }
                        val id = sha1(uri.toString())
                        val old = previous[id]
                        found += if (old != null && old.size == f.size) old.copy(extras = extras, systemId = system.id)
                        else buildGame(id, uri, f.name, f.size, old, extras, system)
                    }
                }
            }
            _games.value = found.sortedBy { it.title.lowercase() }
            persist()
            resolveCovers()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            // permís de carpeta perdut o proveïdor que falla: mantenim la llista que teníem
            android.util.Log.w("RetroNin", "Error escanejant", e)
        } finally {
            _scanning.value = false
        }
    }

    private val covers = CoverResolver(context)

    /** Busca caràtules dels jocs que encara no en tenen. */
    suspend fun resolveCovers(force: Boolean = false) = withContext(Dispatchers.IO) {
        _games.value.filter { force || it.cover == null }.forEach { g ->
            // si falla la xarxa es deixa sense marcar i es tornarà a provar més endavant
            val result = runCatching { covers.resolve(g) }
            if (result.isSuccess) mutate(g.id) { it.copy(cover = result.getOrNull() ?: "") }
        }
    }

    /** Noms dels fitxers que referencia un .cue (línies FILE "nom.bin" BINARY). */
    private fun cueTracks(uri: Uri): List<String> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            input.readBytes().take(64 * 1024).toByteArray().toString(Charsets.ISO_8859_1)
                .lines()
                .mapNotNull { line ->
                    val t = line.trim()
                    if (!t.startsWith("FILE", ignoreCase = true)) return@mapNotNull null
                    val q1 = t.indexOf('"'); val q2 = t.lastIndexOf('"')
                    val raw = if (q1 >= 0 && q2 > q1) t.substring(q1 + 1, q2)
                    else t.substring(4).trim().substringBeforeLast(' ')
                    raw.substringAfterLast('/').substringAfterLast('\\').takeIf { it.isNotBlank() }
                }
                .distinct()
        } ?: emptyList()
    }.getOrDefault(emptyList())

    /**
     * Un EBOOT.PBP pot ser de PSP o un joc de PS1 convertit. Es mira la categoria del
     * PARAM.SFO de dins: "ME" vol dir PS1; la resta, PSP.
     */
    private fun isPspPbp(uri: Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val head = ByteArray(40)
            if (input.read(head) < 40 || head[1] != 'P'.code.toByte() || head[2] != 'B'.code.toByte()) return@use false
            fun le32(b: ByteArray, o: Int) = (b[o].toInt() and 0xFF) or ((b[o + 1].toInt() and 0xFF) shl 8) or
                ((b[o + 2].toInt() and 0xFF) shl 16) or ((b[o + 3].toInt() and 0xFF) shl 24)
            val sfoStart = le32(head, 8); val sfoEnd = le32(head, 12)
            val len = (sfoEnd - sfoStart).coerceIn(0, 64 * 1024)
            input.skip((sfoStart - 40).toLong().coerceAtLeast(0))
            val sfo = ByteArray(len); var n = 0
            while (n < len) { val r = input.read(sfo, n, len - n); if (r < 0) break; n += r }
            if (n < 20 || sfo[1] != 'P'.code.toByte()) return@use true
            val keyTable = le32(sfo, 8); val dataTable = le32(sfo, 12); val count = le32(sfo, 16)
            for (i in 0 until count.coerceAtMost(64)) {
                val e = 20 + i * 16
                if (e + 16 > n) break
                val keyOff = (sfo[e].toInt() and 0xFF) or ((sfo[e + 1].toInt() and 0xFF) shl 8)
                val dataOff = le32(sfo, e + 12)
                val k = keyTable + keyOff
                val key = buildString { var j = k; while (j in 0 until n && sfo[j] != 0.toByte()) { append(sfo[j].toInt().toChar()); j++ } }
                if (key == "CATEGORY") {
                    val v = dataTable + dataOff
                    return@use !(v + 1 < n && sfo[v] == 'M'.code.toByte() && sfo[v + 1] == 'E'.code.toByte())
                }
            }
            true
        } ?: false
    }.getOrDefault(false)

    /** Els discos de Mega CD porten "SEGADISCSYSTEM" a l'inici de la primera pista. */
    private fun isSegaCd(track: Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(track)?.use { input ->
            val head = ByteArray(0x40)
            var n = 0
            while (n < head.size) { val r = input.read(head, n, head.size - n); if (r < 0) break; n += r }
            String(head, 0, n, Charsets.ISO_8859_1).contains("SEGADISCSYSTEM")
        } ?: false
    }.getOrDefault(false)

    private fun buildGame(
        id: String, uri: Uri, name: String, size: Long, old: Game?, extras: List<GameFile>,
        system: GameSystem = GameSystem.forFile(name) ?: GameSystem.NDS,
    ): Game {
        val info = if (system == GameSystem.NDS) NdsHeader.read { context.contentResolver.openInputStream(uri) } else null
        val iconPath = info?.icon?.let { bmp ->
            val f = File(iconsDir, "$id.png")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            f.absolutePath
        }
        return Game(
            id = id,
            uri = uri.toString(),
            fileName = name,
            title = info?.title ?: cleanTitle(name.substringBeforeLast('.')),
            subtitle = info?.subtitle,
            publisher = info?.publisher,
            gameCode = info?.gameCode ?: "",
            iconPath = iconPath,
            size = size,
            lastPlayed = old?.lastPlayed ?: 0L,
            favorite = old?.favorite ?: false,
            cover = old?.cover,
            systemId = system.id,
            extras = extras,
        )
    }

    /** "Super Mario World (USA) [!]" → "Super Mario World" */
    private fun cleanTitle(raw: String): String {
        val t = raw.replace(Regex("""\s*[\(\[][^\)\]]*[\)\]]"""), "").replace('_', ' ').trim()
        return t.ifBlank { raw }
    }

    private fun load(): List<Game> = runCatching {
        val arr = JSONArray(file.readText())
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Game(
                id = o.getString("id"),
                uri = o.getString("uri"),
                fileName = o.getString("fileName"),
                title = o.getString("title"),
                subtitle = o.optString("subtitle").ifBlank { null },
                publisher = o.optString("publisher").ifBlank { null },
                gameCode = o.optString("gameCode"),
                iconPath = o.optString("iconPath").ifBlank { null },
                size = o.optLong("size"),
                lastPlayed = o.optLong("lastPlayed"),
                favorite = o.optBoolean("favorite"),
                systemId = o.optString("system", GameSystem.NDS.id),
                cover = if (o.has("cover")) o.getString("cover") else null,
                extras = o.optJSONArray("extras")?.let { a ->
                    List(a.length()) { j ->
                        val e = a.getJSONObject(j)
                        GameFile(e.getString("n"), e.getString("u"), e.optLong("s"))
                    }
                } ?: emptyList(),
            )
        }
    }.getOrDefault(emptyList())

    @Synchronized
    private fun persist() {
        val arr = JSONArray()
        _games.value.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id); put("uri", g.uri); put("fileName", g.fileName)
                put("title", g.title); put("subtitle", g.subtitle ?: "")
                put("publisher", g.publisher ?: ""); put("gameCode", g.gameCode)
                put("iconPath", g.iconPath ?: ""); put("size", g.size)
                put("lastPlayed", g.lastPlayed); put("favorite", g.favorite)
                put("system", g.systemId)
                g.cover?.let { put("cover", it) }
                if (g.extras.isNotEmpty()) put("extras", JSONArray().apply {
                    g.extras.forEach { e -> put(JSONObject().apply { put("n", e.name); put("u", e.uri); put("s", e.size) }) }
                })
            })
        }
        // escriptura atòmica: si l'app es tanca a mitges, no es perd la biblioteca
        runCatching {
            val tmp = File(baseDir, "library.json.tmp")
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) { file.writeText(arr.toString()); tmp.delete() }
        }
    }

    private fun sha1(s: String) = MessageDigest.getInstance("SHA-1")
        .digest(s.toByteArray()).joinToString("") { "%02x".format(it) }.take(16)

    companion object {
        @Volatile private var instance: LibraryRepository? = null
        fun get(context: Context) = instance ?: synchronized(this) {
            instance ?: LibraryRepository(context.applicationContext).also { instance = it }
        }
    }
}
