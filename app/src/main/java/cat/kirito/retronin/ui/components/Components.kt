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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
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
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .pressScale(interaction)
            .aspectRatio(0.8f)
            .clip(RoundedCornerShape(18.dp))
            .border(
                if (pressed) 2.dp else 1.dp,
                if (pressed) accent else Color(0x26FFFFFF),
                RoundedCornerShape(18.dp),
            )
            .combinedClickable(
                interactionSource = interaction, indication = null,
                onClick = onClick, onLongClick = onLongClick,
            ),
    ) {
        GameCover(game, Modifier.fillMaxSize())
        // consola del joc, petita a dalt a l'esquerra
        Text(
            game.system.shortName,
            style = cat.kirito.retronin.ui.theme.pixelStyle(7f, 1f),
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xB3000000))
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
        )
        if (showTitle) Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.42f to Color.Transparent, 0.75f to Color(0xB3000000), 1f to Color(0xF2000000))),
        )
        if (showTitle) Text(
            game.title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(Color.Black, androidx.compose.ui.geometry.Offset(0f, 2f), 6f),
            ),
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
/** Títol de secció estil arcade: marcador de neó, lletra de píxel i una línia que s'esvaeix. */
@Composable
fun SectionHeader(icon: ImageVector, title: String, trailing: (@Composable () -> Unit)? = null) {
    val accent = MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(title.uppercase(), style = cat.kirito.retronin.ui.theme.pixelStyle(11f), color = Color.White)
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.weight(1f).height(2.dp).clip(RoundedCornerShape(1.dp))
                .background(Brush.horizontalGradient(cat.kirito.retronin.ui.theme.LocalAccent.current.gradient.map { it.copy(alpha = 0.7f) } + Color.Transparent))
        )
        if (trailing != null) { Spacer(Modifier.width(10.dp)); trailing() }
    }
}

/** En prémer, l'element es fa una mica petit (resposta tàctil fluida). */
@Composable
fun Modifier.pressScale(interaction: androidx.compose.foundation.interaction.MutableInteractionSource): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(
        if (pressed) 0.95f else 1f,
        androidx.compose.animation.core.spring(dampingRatio = 0.55f, stiffness = 600f), label = "press",
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun Chip(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = cat.kirito.retronin.ui.theme.pixelStyle(8f, 1f),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        color = Color.White,
    )
}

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
                    brush = Brush.linearGradient(listOf(Color.White) + cat.kirito.retronin.ui.theme.LocalAccent.current.gradient),
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                ),
            )
            Text(
                "EMULADOR RETRO",
                style = cat.kirito.retronin.ui.theme.pixelStyle(7f, 2f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
