package cat.kirito.retronin.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cat.kirito.retronin.data.Game
import cat.kirito.retronin.ui.theme.Pink
import coil.compose.SubcomposeAsyncImage

/** Icona del banner de la ROM + color mitjà (per als degradats). */
class IconData(val bitmap: ImageBitmap?, val tint: Color)

@Composable
fun rememberIcon(path: String?): IconData = remember(path) {
    val bmp = path?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
    var r = 0L; var g = 0L; var b = 0L; var n = 0L
    if (bmp != null) {
        for (y in 0 until bmp.height) for (x in 0 until bmp.width) {
            val p = bmp.getPixel(x, y)
            if ((p ushr 24) > 0x80) { r += (p shr 16) and 0xFF; g += (p shr 8) and 0xFF; b += p and 0xFF; n++ }
        }
    }
    val tint = if (n > 0) Color((r / n).toInt(), (g / n).toInt(), (b / n).toInt()) else Color(0xFF2A2D3A)
    IconData(bmp?.asImageBitmap(), tint)
}

@Composable
fun PixelIcon(icon: IconData, modifier: Modifier) {
    if (icon.bitmap != null) {
        Image(icon.bitmap, null, modifier, contentScale = ContentScale.Fit, filterQuality = FilterQuality.None)
    } else {
        Icon(Icons.Default.SportsEsports, null, modifier.padding(8.dp), tint = Color(0x88FFFFFF))
    }
}

/**
 * Caràtula del joc: la baixa de libretro-thumbnails i, si no n'hi ha,
 * mostra la icona original de la ROM sobre un degradat del seu color.
 */
@Composable
fun GameCover(game: Game, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Crop) {
    val icon = rememberIcon(game.iconPath)
    var failed by remember(game.id, game.cover) { mutableStateOf(game.cover.isNullOrEmpty()) }
    val fallback = @Composable {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(icon.tint.copy(alpha = 0.75f), icon.tint.copy(alpha = 0.2f), Color(0xFF14151B)))),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(icon, Modifier.fillMaxWidth(0.5f).aspectRatio(1f))
        }
    }
    Box(modifier) {
        if (failed) fallback()
        else SubcomposeAsyncImage(
            model = game.cover,
            contentDescription = game.title,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
            loading = { fallback() },
            error = { failed = true; fallback() },
        )
    }
}

/** Targeta vertical amb caràtula i el títol a sobre (estil botiga). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CoverCard(
    game: Game,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    showTitle: Boolean = true,
) {
    Box(
        modifier
            .aspectRatio(0.8f)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        GameCover(game, Modifier.fillMaxSize())
        // consola del joc, petita a dalt a l'esquerra
        Text(
            game.system.shortName,
            color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0x99000000))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        if (showTitle) Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xE6000000))),
        )
        if (showTitle) Text(
            game.title,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
        )
        if (game.favorite) {
            Icon(
                Icons.Default.Favorite, null, tint = Pink,
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(18.dp),
            )
        }
    }
}

/** Capçalera de secció amb icona en requadre (com a la pantalla d'inici). */
@Composable
fun SectionHeader(icon: ImageVector, title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) }
        Spacer(Modifier.width(14.dp))
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.titleMedium,
            letterSpacing = 2.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

@Composable
fun Chip(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x66000000))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        color = Color.White,
    )
}

@Suppress("unused")
private val spacing = Arrangement.spacedBy(8.dp)

@Suppress("unused")
private fun Modifier.column() = this.then(Modifier)

@Composable
@Suppress("unused")
private fun Unused() = Column {}

/** Amplada de les caràtules segons la preferència de l'usuari. */
fun coverWidth(size: String) = when (size) { "s" -> 118.dp; "l" -> 190.dp; else -> 150.dp }

/** Logotip de l'app: icona + "RetroNin" amb degradat. */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp)),
        ) {
            Image(androidx.compose.ui.res.painterResource(cat.kirito.retronin.R.drawable.ic_launcher_bg), null,
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Image(androidx.compose.ui.res.painterResource(cat.kirito.retronin.R.drawable.ic_launcher_fg), null,
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                "RetroNin",
                style = MaterialTheme.typography.headlineMedium.copy(
                    brush = Brush.linearGradient(listOf(Color.White, MaterialTheme.colorScheme.primary)),
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                ),
            )
            Text(
                "EMULADOR RETRO",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 3.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
