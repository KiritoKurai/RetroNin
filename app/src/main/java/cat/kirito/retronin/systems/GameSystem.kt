package cat.kirito.retronin.systems

/**
 * Consoles suportades. Per afegir-ne una de nova: afegeix-la aquí, posa el seu
 * nucli libretro a jniLibs i defineix-ne la geometria a SkinGeometry.
 */
enum class GameSystem(
    val id: String,
    val displayName: String,
    val shortName: String,
    val extensions: Set<String>,
    val coreLib: String,
    /** Proporció de la imatge (amplada / alçada) amb les pantalles apilades. */
    val screenAspect: Float,
    /** Carpeta de libretro-thumbnails per a les caràtules. */
    val thumbnailsRepo: String,
) {
    NDS(
        id = "nds",
        displayName = "Nintendo DS",
        shortName = "DS",
        extensions = setOf("nds"),
        coreLib = "libmelonds_libretro_android.so",
        screenAspect = 256f / 384f,
        thumbnailsRepo = "Nintendo_-_Nintendo_DS",
    ),
    ;

    companion object {
        fun forFile(name: String): GameSystem? {
            val ext = name.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { ext in it.extensions }
        }
        fun byId(id: String?) = entries.firstOrNull { it.id == id } ?: NDS
    }
}
