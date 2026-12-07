package cat.kirito.retronin.ui.game

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.input.PadLayout
import cat.kirito.retronin.skins.ConsoleSkin
import cat.kirito.retronin.skins.SkinGeometry
import cat.kirito.retronin.systems.GameSystem

/** Mida real de la pantalla del mòbil (en dp, amb la proporció exacta). */
@Composable
private fun rememberDeviceSizeDp(): Pair<Float, Float> {
    val context = LocalContext.current
    return remember {
        val dm = context.resources.displayMetrics
        var w = dm.widthPixels.toFloat(); var h = dm.heightPixels.toFloat()
        if (Build.VERSION.SDK_INT >= 30) {
            runCatching {
                val b = (context.getSystemService(WindowManager::class.java)).maximumWindowMetrics.bounds
                w = b.width().toFloat(); h = b.height().toFloat()
            }
        }
        val shortSide = minOf(w, h); val longSide = maxOf(w, h)
        (shortSide / dm.density) to (longSide / dm.density)
    }
}

/**
 * Miniatura del mòbil amb la skin aplicada. És exactament el mateix dibuix que
 * dins del joc: mateixa proporció de pantalla, mateixa geometria i la mateixa
 * distribució de botons (la desada per l'usuari, si n'hi ha).
 */
@Composable
fun SkinMockup(
    skin: ConsoleSkin,
    modifier: Modifier = Modifier,
    landscape: Boolean = false,
    deviceSizeDp: Pair<Float, Float>? = null,   // per a proves; per defecte, el mòbil real
    screenLayout: String? = null,               // per a proves; per defecte, el de la configuració
    system: GameSystem = GameSystem.NDS,
    /** Gruix del mòbil (0 = pla) i cap on es veu el cantell, en coordenades del mòbil. */
    depth: androidx.compose.ui.unit.Dp = 0.dp,
    depthDir: Offset = Offset(0f, 1f),
    /** Ombra a sota (mòbil estirat sobre una taula). */
    shadow: Boolean = false,
) {
    val real = rememberDeviceSizeDp()
    val (shortDp, longDp) = deviceSizeDp ?: real
    val virtualW = if (landscape) longDp else shortDp
    val virtualH = if (landscape) shortDp else longDp
    val corner = if (landscape) 10.dp else 14.dp
    val context = LocalContext.current
    val settings = remember { SettingsRepository.get(context) }

    val shape = RoundedCornerShape(corner)
    androidx.compose.foundation.layout.Box(modifier.aspectRatio(virtualW / virtualH)) {
    if (shadow && depth > 0.dp) {
        // ombra difusa projectada a la taula
        androidx.compose.foundation.layout.Box(
            Modifier.matchParentSize()
                .offset(x = depth * depthDir.x * 2.4f, y = depth * depthDir.y * 2.4f)
                .blur(10.dp)
                .clip(shape)
                .background(Color.Black.copy(alpha = 0.55f)),
        )
    }
    if (depth > 0.dp) {
        // cantell del mòbil: capes successives (metall fosc, més clar a prop de la cara)
        val steps = 12
        for (i in steps downTo 1) {
            val f = i / steps.toFloat()
            val c = androidx.compose.ui.graphics.lerp(Color(0xFF4A4A56), Color(0xFF14141A), f)
            androidx.compose.foundation.layout.Box(
                Modifier.matchParentSize()
                    .offset(x = depth * depthDir.x * f, y = depth * depthDir.y * f)
                    .clip(shape)
                    .background(c),
            )
        }
    }
    BoxWithConstraints(
        Modifier
            .matchParentSize()
            .clip(shape)
            .background(Color.Black)
            .border(1.5.dp, Color(0x40FFFFFF), shape),
    ) {
        val outer = LocalDensity.current
        val scale = maxWidth.value / virtualW
        CompositionLocalProvider(LocalDensity provides Density(outer.density * scale, outer.fontScale)) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val d = LocalDensity.current
                val wPx = with(d) { maxWidth.toPx() }
                val hPx = with(d) { maxHeight.toPx() }
                val mode = if (!system.hasScreenLayouts) system.fixedLayout(!landscape)
                    else screenLayout ?: settings.settings.value.let { if (landscape) it.landscapeScreens else it.portraitScreens }
                val geometry = remember(wPx, hPx, mode, system) {
                    SkinGeometry.compute(wPx, hPx, d.density, screenLayout = mode, system = system)
                }
                val layout = remember(geometry, skin.id) {
                    val key = PadLayout.storageKey(!landscape, mode, system.id)
                    PadLayout.fromJson(settings.loadPadLayout(key), geometry.defaultLayout(skin))
                }

                FakeGameScreens(geometry, mode)
                ConsoleBody(skin, geometry, layout)
                GamePadOverlay(
                    layout = layout, skin = skin, opacity = settings.settings.value.padOpacity, haptics = false,
                    fastForwardOn = false, listener = null, geometry = geometry,
                )
            }
        }
    }
    }
}

/** Pantalles de mostra per a la previsualització, amb la mateixa disposició que el joc. */
@Composable
private fun FakeGameScreens(g: SkinGeometry, mode: String) {
    Canvas(Modifier.fillMaxSize()) {
        val s = g.screen
        if (mode == "single") { drawSunsetScene(s); return@Canvas }

        // Rectangles de la pantalla de dalt i la de baix segons la disposició
        val (top, bottom, extra) = if (g.isBigSmall) Triple(g.bigScreen!!, g.smallScreen!!, null) else when (mode) {
            "left-right" -> Triple(
                androidx.compose.ui.geometry.Rect(s.left, s.top, s.left + s.width / 2, s.bottom),
                androidx.compose.ui.geometry.Rect(s.left + s.width / 2, s.top, s.right, s.bottom), null,
            )
            "hybrid-top" -> {
                val bigW = s.width * 2f / 3f
                Triple(
                    androidx.compose.ui.geometry.Rect(s.left, s.top, s.left + bigW, s.bottom),
                    androidx.compose.ui.geometry.Rect(s.left + bigW, s.top + s.height / 2, s.right, s.bottom),
                    androidx.compose.ui.geometry.Rect(s.left + bigW, s.top, s.right, s.top + s.height / 2),
                )
            }
            else -> Triple(
                androidx.compose.ui.geometry.Rect(s.left, s.top, s.right, s.top + s.height / 2),
                androidx.compose.ui.geometry.Rect(s.left, s.top + s.height / 2, s.right, s.bottom), null,
            )
        }
        listOfNotNull(top, extra).forEach { r -> drawSunsetScene(r) }
        drawMenuScreen(bottom)
    }
}

/** Pantalla de dalt de mostra: posta de sol amb muntanyes, en colors suaus. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSunsetScene(r: androidx.compose.ui.geometry.Rect) {
    clipRect(r.left, r.top, r.right, r.bottom) {
        drawRect(
            Brush.verticalGradient(
                0f to Color(0xFF1B1F4B), 0.5f to Color(0xFFB4508C), 0.78f to Color(0xFFF2709C), 1f to Color(0xFFFFB36B),
                startY = r.top, endY = r.bottom,
            ),
            r.topLeft, r.size,
        )
        // estrelles
        val rnd = java.util.Random(3)
        repeat(26) {
            drawCircle(
                Color.White.copy(alpha = 0.3f + rnd.nextFloat() * 0.5f), r.width * (0.003f + rnd.nextFloat() * 0.004f),
                Offset(r.left + rnd.nextFloat() * r.width, r.top + rnd.nextFloat() * r.height * 0.4f),
            )
        }
        // sol
        val sun = Offset(r.left + r.width * 0.62f, r.top + r.height * 0.66f)
        drawCircle(Brush.radialGradient(listOf(Color(0x99FFD27A), Color.Transparent), sun, r.width * 0.3f), r.width * 0.3f, sun)
        drawCircle(Color(0xFFFFD98E), r.width * 0.11f, sun)
        // muntanyes en tres capes
        fun ridge(color: Color, base: Float, peaks: List<Pair<Float, Float>>) {
            val p = androidx.compose.ui.graphics.Path().apply {
                moveTo(r.left, r.bottom); lineTo(r.left, r.top + r.height * base)
                peaks.forEach { (x, y) -> lineTo(r.left + r.width * x, r.top + r.height * y) }
                lineTo(r.right, r.top + r.height * base); lineTo(r.right, r.bottom); close()
            }
            drawPath(p, color)
        }
        ridge(Color(0xFF6B3A7A), 0.78f, listOf(0.15f to 0.62f, 0.32f to 0.74f, 0.5f to 0.58f, 0.7f to 0.76f, 0.88f to 0.6f))
        ridge(Color(0xFF3E2559), 0.86f, listOf(0.1f to 0.76f, 0.28f to 0.68f, 0.45f to 0.84f, 0.66f to 0.7f, 0.85f to 0.82f))
        ridge(Color(0xFF1E1433), 0.95f, listOf(0.2f to 0.86f, 0.4f to 0.92f, 0.6f to 0.84f, 0.8f to 0.93f))
    }
}

/** Pantalla tàctil de mostra: un menú fosc amb quatre targetes de colors. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMenuScreen(r: androidx.compose.ui.geometry.Rect) {
    clipRect(r.left, r.top, r.right, r.bottom) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF181C3A), Color(0xFF0D1024)), r.top, r.bottom), r.topLeft, r.size)
        // graella subtil
        val step = r.width / 12
        var x = r.left
        while (x < r.right) { drawLine(Color(0x12FFFFFF), Offset(x, r.top), Offset(x, r.bottom), 1f); x += step }
        var y = r.top
        while (y < r.bottom) { drawLine(Color(0x12FFFFFF), Offset(r.left, y), Offset(r.right, y), 1f); y += step }
        // targetes
        val colors = listOf(Color(0xFF2DE2E6), Color(0xFFFF5C8A), Color(0xFFFFC14D), Color(0xFF9D7BFF))
        val pad = r.width * 0.07f
        val cw = (r.width - pad * 3) / 2; val ch = (r.height - pad * 3) / 2
        for (i in 0..3) {
            val cx = r.left + pad + (i % 2) * (cw + pad); val cy = r.top + pad + (i / 2) * (ch + pad)
            val c = colors[i]
            drawRoundRect(
                Brush.linearGradient(listOf(c.copy(alpha = 0.55f), c.copy(alpha = 0.18f)), Offset(cx, cy), Offset(cx + cw, cy + ch)),
                Offset(cx, cy), Size(cw, ch), CornerRadius(ch * 0.18f),
            )
            drawRoundRect(c.copy(alpha = 0.7f), Offset(cx, cy), Size(cw, ch), CornerRadius(ch * 0.18f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
            drawCircle(Color.White.copy(alpha = 0.85f), ch * 0.16f, Offset(cx + cw * 0.25f, cy + ch * 0.5f))
            drawRoundRect(Color.White.copy(alpha = 0.6f), Offset(cx + cw * 0.45f, cy + ch * 0.4f), Size(cw * 0.4f, ch * 0.08f), CornerRadius(ch))
            drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(cx + cw * 0.45f, cy + ch * 0.54f), Size(cw * 0.28f, ch * 0.07f), CornerRadius(ch))
        }
    }
}

/**
 * Memòria de previsualitzacions de skins ja dibuixades: dibuixar un mòbil sencer (cos,
 * botons, ombres, gruix) és car, i en una llista que es mou es tornaria a fer a cada
 * fotograma. Es guarda com a imatge i, després, només es pinta la imatge.
 */
object SkinPreviewCache {
    private val maxBytes = (Runtime.getRuntime().maxMemory() / 8).toInt()
    private val cache = object : android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(maxBytes) {
        override fun sizeOf(key: String, value: androidx.compose.ui.graphics.ImageBitmap) = value.width * value.height * 4
    }
    fun get(key: String) = cache.get(key)
    fun put(key: String, bitmap: androidx.compose.ui.graphics.ImageBitmap) { cache.put(key, bitmap) }
    /** Quan canvia la distribució dels botons, les imatges desades ja no serveixen. */
    fun clear() = cache.evictAll()
}

/**
 * Dibuixa [content] el primer cop, en fa una imatge i a partir d'aleshores mostra la
 * imatge (llistes de skins fluides). [key] ha d'identificar el que es dibuixa.
 */
@Composable
fun CachedPreview(key: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    BoxWithConstraints(modifier) {
        val fullKey = "$key@${constraints.maxWidth}x${constraints.maxHeight}"
        var bitmap by remember(fullKey) { mutableStateOf(SkinPreviewCache.get(fullKey)) }
        val shown = bitmap
        if (shown != null) {
            androidx.compose.foundation.Image(
                shown, null, Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.FillBounds,
            )
        } else {
            val layer = androidx.compose.ui.graphics.rememberGraphicsLayer()
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            var capturing by remember(fullKey) { mutableStateOf(false) }
            androidx.compose.foundation.layout.Box(
                Modifier.fillMaxSize().drawWithContent {
                    layer.record { this@drawWithContent.drawContent() }
                    drawLayer(layer)
                    if (!capturing) {
                        capturing = true
                        scope.launch {
                            // un fotograma després, quan ja s'ha dibuixat tot
                            kotlinx.coroutines.delay(16)
                            runCatching { layer.toImageBitmap() }.getOrNull()?.let {
                                SkinPreviewCache.put(fullKey, it)
                                bitmap = it
                            }
                        }
                    }
                },
            ) { content() }
        }
    }
}
