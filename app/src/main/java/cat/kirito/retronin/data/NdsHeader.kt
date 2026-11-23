package cat.kirito.retronin.data

import android.graphics.Bitmap
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Llegeix la capçalera i el "banner" d'una ROM de Nintendo DS (.nds) per treure'n
 * el títol, l'editor i la icona 32x32 original del joc — sense necessitat d'internet.
 */
data class NdsInfo(
    val gameCode: String,
    val title: String,
    val subtitle: String?,
    val publisher: String?,
    val icon: Bitmap?,
)

object NdsHeader {
    private const val BANNER_OFFSET_POS = 0x68
    private const val BANNER_SIZE = 0x840

    // Índexs dels títols dins el banner: 0=JP 1=EN 2=FR 3=DE 4=IT 5=ES
    private val TITLE_PREFERENCE = intArrayOf(5, 1, 2, 3, 4, 0)

    fun read(open: () -> InputStream?): NdsInfo? = runCatching {
        val header = open()?.use { it.readNBytesCompat(0x200) } ?: return null
        if (header.size < 0x70) return null
        val bb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)

        val internalTitle = String(header, 0, 12, Charsets.US_ASCII).trim('\u0000', ' ')
        val gameCode = String(header, 0x0C, 4, Charsets.US_ASCII).trim('\u0000', ' ')
        val bannerOffset = bb.getInt(BANNER_OFFSET_POS).toLong() and 0xFFFFFFFFL

        var title = internalTitle.ifBlank { gameCode }
        var subtitle: String? = null
        var publisher: String? = null
        var icon: Bitmap? = null

        if (bannerOffset in 0x200..0x7FFFFFFF) {
            val banner = open()?.use { input ->
                input.skipFully(bannerOffset)
                input.readNBytesCompat(BANNER_SIZE)
            }
            if (banner != null && banner.size >= 0x240 + 0x100 * 6) {
                icon = decodeIcon(banner)
                val lines = TITLE_PREFERENCE.asSequence()
                    .map { idx ->
                        String(banner, 0x240 + idx * 0x100, 0x100, Charsets.UTF_16LE)
                            .substringBefore('\u0000').trim()
                    }
                    .firstOrNull { it.isNotBlank() }
                    ?.lines()?.map { it.trim() }?.filter { it.isNotEmpty() }
                if (!lines.isNullOrEmpty()) {
                    title = lines.first()
                    when (lines.size) {
                        2 -> publisher = lines[1]
                        else -> if (lines.size >= 3) {
                            subtitle = lines.subList(1, lines.size - 1).joinToString(" ")
                            publisher = lines.last()
                        }
                    }
                }
            }
        }
        NdsInfo(gameCode, title, subtitle, publisher, icon)
    }.getOrNull()

    /** Icona: 4x4 tessel·les de 8x8, 4 bits per píxel, paleta de 16 colors BGR555 (color 0 = transparent). */
    private fun decodeIcon(banner: ByteArray): Bitmap? {
        val palette = IntArray(16) { i ->
            val lo = banner[0x220 + i * 2].toInt() and 0xFF
            val hi = banner[0x220 + i * 2 + 1].toInt() and 0xFF
            val c = lo or (hi shl 8)
            val r = (c and 0x1F) * 255 / 31
            val g = ((c shr 5) and 0x1F) * 255 / 31
            val b = ((c shr 10) and 0x1F) * 255 / 31
            if (i == 0) 0 else (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        val pixels = IntArray(32 * 32)
        var pos = 0x20
        for (tileY in 0 until 4) for (tileX in 0 until 4) for (y in 0 until 8) for (x in 0 until 8 step 2) {
            val byte = banner[pos++].toInt() and 0xFF
            val base = (tileY * 8 + y) * 32 + tileX * 8 + x
            pixels[base] = palette[byte and 0x0F]
            pixels[base + 1] = palette[byte shr 4]
        }
        if (pixels.all { it == 0 }) return null
        return Bitmap.createBitmap(pixels, 32, 32, Bitmap.Config.ARGB_8888)
    }

    private fun InputStream.readNBytesCompat(n: Int): ByteArray {
        val buf = ByteArray(n)
        var read = 0
        while (read < n) {
            val r = read(buf, read, n - read)
            if (r < 0) break
            read += r
        }
        return if (read == n) buf else buf.copyOf(read)
    }

    private fun InputStream.skipFully(n: Long) {
        var left = n
        while (left > 0) {
            val s = skip(left)
            if (s <= 0) {
                if (read() < 0) return
                left--
            } else left -= s
        }
    }
}
