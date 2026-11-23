package cat.kirito.retronin.data

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.provider.DocumentsContract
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
) {
    /** Nom base per als fitxers de desada (.srm, estats). */
    val saveName: String get() = fileName.substringBeforeLast('.')
}

class LibraryRepository private constructor(private val context: Context) {
    private val file = File(context.filesDir, "library.json")
    private val iconsDir = File(context.filesDir, "icons").apply { mkdirs() }

    private val _games = MutableStateFlow(load())
    val games: StateFlow<List<Game>> = _games.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    fun find(id: String) = _games.value.firstOrNull { it.id == id }

    fun toggleFavorite(id: String) = mutate(id) { it.copy(favorite = !it.favorite) }
    fun markPlayed(id: String) = mutate(id) { it.copy(lastPlayed = System.currentTimeMillis()) }

    private fun mutate(id: String, block: (Game) -> Game) {
        _games.value = _games.value.map { if (it.id == id) block(it) else it }
        persist()
    }

    /** Escaneja recursivament la carpeta triada (SAF) buscant fitxers .nds. */
    suspend fun scan(treeUri: Uri) = withContext(Dispatchers.IO) {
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
                    while (c.moveToNext()) {
                        val childId = c.getString(0)
                        val name = c.getString(1) ?: continue
                        val mime = c.getString(2)
                        val size = c.getLong(3)
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            stack.add(childId)
                        } else if (name.endsWith(".nds", ignoreCase = true)) {
                            val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            val id = sha1(uri.toString())
                            val old = previous[id]
                            found += if (old != null && old.size == size) old
                            else buildGame(id, uri, name, size, old)
                        }
                    }
                }
            }
            _games.value = found.sortedBy { it.title.lowercase() }
            persist()
        } finally {
            _scanning.value = false
        }
    }

    private fun buildGame(id: String, uri: Uri, name: String, size: Long, old: Game?): Game {
        val info = NdsHeader.read { context.contentResolver.openInputStream(uri) }
        val iconPath = info?.icon?.let { bmp ->
            val f = File(iconsDir, "$id.png")
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            f.absolutePath
        }
        return Game(
            id = id,
            uri = uri.toString(),
            fileName = name,
            title = info?.title ?: name.substringBeforeLast('.'),
            subtitle = info?.subtitle,
            publisher = info?.publisher,
            gameCode = info?.gameCode ?: "",
            iconPath = iconPath,
            size = size,
            lastPlayed = old?.lastPlayed ?: 0L,
            favorite = old?.favorite ?: false,
        )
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
            )
        }
    }.getOrDefault(emptyList())

    private fun persist() {
        val arr = JSONArray()
        _games.value.forEach { g ->
            arr.put(JSONObject().apply {
                put("id", g.id); put("uri", g.uri); put("fileName", g.fileName)
                put("title", g.title); put("subtitle", g.subtitle ?: "")
                put("publisher", g.publisher ?: ""); put("gameCode", g.gameCode)
                put("iconPath", g.iconPath ?: ""); put("size", g.size)
                put("lastPlayed", g.lastPlayed); put("favorite", g.favorite)
            })
        }
        file.writeText(arr.toString())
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
