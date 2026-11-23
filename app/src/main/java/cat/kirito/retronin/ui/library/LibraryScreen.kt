package cat.kirito.retronin.ui.library

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.Game
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.emu.Saves
import cat.kirito.retronin.ui.game.GameActivity
import cat.kirito.retronin.ui.theme.Cyan
import cat.kirito.retronin.ui.theme.Pink
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val library = remember { LibraryRepository.get(context) }
    val settingsRepo = remember { SettingsRepository.get(context) }
    val games by library.games.collectAsState()
    val scanning by library.scanning.collectAsState()
    val settings by settingsRepo.settings.collectAsState()
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var launchTarget by remember { mutableStateOf<Game?>(null) }

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            settingsRepo.update { it.copy(romFolderUri = uri.toString()) }
            scope.launch { library.scan(uri) }
        }
    }

    // Reescaneja a l'obrir si ja hi ha carpeta (detecta jocs nous)
    LaunchedEffect(settings.romFolderUri) {
        settings.romFolderUri?.let { runCatching { library.scan(Uri.parse(it)) } }
    }

    fun play(game: Game) {
        if (Saves.hasAutoState(context, game.saveName)) launchTarget = game
        else GameActivity.launch(context, game.id, resume = false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (searching) {
                        TextField(
                            value = query, onValueChange = { query = it },
                            placeholder = { Text("Cerca un joc") }, singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                            ),
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Retro", fontWeight = FontWeight.Black, color = Cyan)
                            Text("Nin", fontWeight = FontWeight.Black, color = Pink)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                        Icon(if (searching) Icons.Default.Close else Icons.Default.Search, "Cerca")
                    }
                    IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, "Configuració") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth())

            if (settings.romFolderUri == null || (games.isEmpty() && !scanning)) {
                EmptyState(
                    hasFolder = settings.romFolderUri != null,
                    onPick = { pickFolder.launch(null) },
                )
                return@Column
            }

            val filtered = games.filter { query.isBlank() || it.title.contains(query, ignoreCase = true) }
            val recent = games.filter { it.lastPlayed > 0 }.sortedByDescending { it.lastPlayed }.take(10)
            val favorites = games.filter { it.favorite }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (query.isBlank() && recent.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Section("Continua jugant") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(recent, key = { it.id }) { g ->
                                    WideGameCard(g, onClick = { play(g) }, onLongClick = { library.toggleFavorite(g.id) })
                                }
                            }
                        }
                    }
                }
                if (query.isBlank() && favorites.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Section("Preferits") {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(favorites, key = { it.id }) { g ->
                                    GameCard(g, Modifier.width(140.dp), onClick = { play(g) }, onLongClick = { library.toggleFavorite(g.id) })
                                }
                            }
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Tots els jocs · ${filtered.size}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                items(filtered, key = { it.id }) { g ->
                    GameCard(g, onClick = { play(g) }, onLongClick = { library.toggleFavorite(g.id) })
                }
            }
        }
    }

    launchTarget?.let { g ->
        AlertDialog(
            onDismissRequest = { launchTarget = null },
            title = { Text(g.title) },
            text = { Text("Tens una partida desada automàticament. Vols continuar on ho vas deixar?") },
            confirmButton = {
                Button(onClick = { launchTarget = null; GameActivity.launch(context, g.id, resume = true) }) {
                    Text("Continuar")
                }
            },
            dismissButton = {
                TextButton(onClick = { launchTarget = null; GameActivity.launch(context, g.id, resume = false) }) {
                    Text("Començar")
                }
            },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        content()
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun EmptyState(hasFolder: Boolean, onPick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Default.SportsEsports, null, Modifier.size(72.dp), tint = Cyan)
        Spacer(Modifier.height(16.dp))
        Text(
            if (hasFolder) "No hi ha cap joc .nds en aquesta carpeta" else "Tria la carpeta on tens els jocs de DS",
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "RetroNin no inclou jocs. Fes servir còpies dels teus propis cartutxos.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onPick) {
            Icon(Icons.Default.FolderOpen, null); Spacer(Modifier.width(8.dp)); Text("Triar carpeta")
        }
    }
}

// ---------- Targetes de joc ----------

private class IconData(val bitmap: ImageBitmap?, val tint: Color)

@Composable
private fun rememberIcon(path: String?): IconData = remember(path) {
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
private fun PixelIcon(icon: IconData, modifier: Modifier) {
    if (icon.bitmap != null) {
        Image(
            icon.bitmap, null, modifier,
            contentScale = ContentScale.Fit, filterQuality = FilterQuality.None,
        )
    } else {
        Icon(Icons.Default.SportsEsports, null, modifier.padding(8.dp), tint = Color(0x88FFFFFF))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GameCard(
    game: Game,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val icon = rememberIcon(game.iconPath)
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f)
                .background(Brush.verticalGradient(listOf(icon.tint.copy(alpha = 0.55f), icon.tint.copy(alpha = 0.12f)))),
            contentAlignment = Alignment.Center,
        ) {
            PixelIcon(icon, Modifier.size(72.dp))
            if (game.favorite) {
                Icon(
                    Icons.Default.Favorite, null, tint = Pink,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp),
                )
            }
        }
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(game.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
            Text(
                game.publisher ?: game.fileName, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WideGameCard(game: Game, onClick: () -> Unit, onLongClick: () -> Unit) {
    val icon = rememberIcon(game.iconPath)
    Row(
        Modifier
            .width(280.dp)
            .height(96.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.horizontalGradient(listOf(icon.tint.copy(alpha = 0.6f), MaterialTheme.colorScheme.surface)))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelIcon(icon, Modifier.size(64.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(game.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold)
            Text("Continuar ▸", style = MaterialTheme.typography.labelMedium, color = Cyan)
        }
    }
}
