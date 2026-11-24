package cat.kirito.retronin.ui.home

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.systems.GameSystem
import cat.kirito.retronin.ui.components.CoverCard
import cat.kirito.retronin.ui.components.AppLogo
import cat.kirito.retronin.ui.components.coverWidth
import cat.kirito.retronin.ui.components.SectionHeader
import cat.kirito.retronin.ui.components.pressScale
import androidx.compose.ui.draw.blur
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.PlayArrow
import cat.kirito.retronin.ui.theme.Cyan
import cat.kirito.retronin.ui.theme.Pink
import kotlinx.coroutines.launch

/** Llançador de selecció de carpeta compartit per Inici i Ajustos. */
@Composable
fun rememberFolderPicker(): () -> Unit {
    val context = LocalContext.current
    val library = remember { LibraryRepository.get(context) }
    val settings = remember { SettingsRepository.get(context) }
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            settings.update { it.copy(romFolderUri = uri.toString()) }
            scope.launch { library.scan(uri) }
        }
    }
    return { launcher.launch(null) }
}

@Composable
fun HomeScreen(onOpenGame: (String) -> Unit, onOpenLibrary: () -> Unit, onOpenSystem: (String) -> Unit = {}) {
    val context = LocalContext.current
    val library = remember { LibraryRepository.get(context) }
    val settingsRepo = remember { SettingsRepository.get(context) }
    val games by library.games.collectAsState()
    val scanning by library.scanning.collectAsState()
    val settings by settingsRepo.settings.collectAsState()
    val pickFolder = rememberFolderPicker()

    // La carpeta es revisa sola en obrir l'app (MainActivity.onResume)

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        // Capçalera
        Row(
            Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppLogo(Modifier.weight(1f))
            Box(
                Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                    .clickable(onClick = pickFolder),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Default.CreateNewFolder, "Triar carpeta", tint = MaterialTheme.colorScheme.primary) }
        }
        if (scanning) LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 24.dp))
        CrashBanner()

        if (games.isEmpty()) {
            EmptyHome(hasFolder = settings.romFolderUri != null, scanning = scanning, onPick = pickFolder)
            return@Column
        }

        val recent = games.filter { it.lastPlayed > 0 }.sortedByDescending { it.lastPlayed }.take(12)
        LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
            // L'últim joc, en gran, per continuar d'un toc
            recent.firstOrNull()?.let { last ->
                item(key = "continue") {
                    Spacer(Modifier.height(8.dp))
                    ContinueCard(last) { onOpenGame(last.id) }
                }
            }
            val groups = cat.kirito.retronin.ui.systems.systemsWithGames(games)
            // Primer el menú de consoles (així no es barreja tot), encara que només n'hi hagi una
            if (groups.isNotEmpty()) item {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                    SectionHeader(Icons.Default.VideogameAsset, "Consoles")
                }
                cat.kirito.retronin.ui.systems.ConsolesRow(groups) { onOpenSystem(it.id) }
            }
            if (recent.size > 1) {
                item {
                    Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                        SectionHeader(Icons.Default.SportsEsports, "Jocs recents")
                    }
                    GameRow(recent.drop(1).map { it.id }, onOpenGame)
                }
            }
            val favorites = games.filter { it.favorite }
            if (favorites.isNotEmpty()) item {
                Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                    SectionHeader(Icons.Default.SportsEsports, "Preferits")
                }
                GameRow(favorites.map { it.id }, onOpenGame)
            }
        }
    }
}

@Composable
private fun GameRow(ids: List<String>, onOpenGame: (String) -> Unit) {
    val context = LocalContext.current
    val library = remember { LibraryRepository.get(context) }
    val games by library.games.collectAsState()
    val settings by remember { SettingsRepository.get(context) }.settings.collectAsState()
    val list = ids.mapNotNull { id -> games.firstOrNull { it.id == id } }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(list, key = { it.id }) { g ->
            CoverCard(
                g, Modifier.width(coverWidth(settings.coverSize)), onClick = { onOpenGame(g.id) },
                onLongClick = { library.toggleFavorite(g.id) }, showTitle = settings.showTitles,
            )
        }
    }
}

@Composable
private fun EmptyHome(hasFolder: Boolean, scanning: Boolean, onPick: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(96.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(cat.kirito.retronin.ui.theme.LocalAccent.current.gradient))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Default.SportsEsports, null, Modifier.size(48.dp), tint = Color.White) }
        Spacer(Modifier.height(20.dp))
        // "INSERT COIN" parpellejant, com a les recreatives
        val blink = androidx.compose.animation.core.rememberInfiniteTransition(label = "blink")
        val alpha by blink.animateFloat(
            1f, 0.15f,
            androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(700, easing = androidx.compose.animation.core.LinearEasing),
                androidx.compose.animation.core.RepeatMode.Reverse,
            ),
            label = "a",
        )
        Text(
            if (scanning) "LOADING..." else "INSERT COIN",
            style = cat.kirito.retronin.ui.theme.pixelStyle(14f, 2f),
            color = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            when {
                scanning -> "Buscant jocs…"
                hasFolder -> "No hi ha jocs en aquesta carpeta"
                else -> "Tria la carpeta dels teus jocs"
            },
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Nintendo (3DS, DS, N64, GBA, Game Boy, NES, SNES), PlayStation i PSP, Sega, arcade, PC Engine, Neo Geo Pocket, WonderSwan i Atari. També ROMs dins de .zip.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onPick, enabled = !scanning) { Text("Triar carpeta") }
    }
}

/** Avís si l'app es va tancar inesperadament, amb opció de copiar l'informe. */
@Composable
private fun CrashBanner() {
    val context = LocalContext.current
    var report by remember { androidx.compose.runtime.mutableStateOf(cat.kirito.retronin.CrashLog.read(context)) }
    val text = report ?: return
    Column(
        Modifier
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        Text("L'app es va tancar inesperadament", fontWeight = FontWeight.SemiBold)
        Text(
            "Copia l'informe i envia-me'l per poder-ho arreglar.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("RetroNin", text))
                android.widget.Toast.makeText(context, "Informe copiat", android.widget.Toast.LENGTH_SHORT).show()
            }) { Text("Copiar informe") }
            androidx.compose.material3.TextButton(onClick = { cat.kirito.retronin.CrashLog.clear(context); report = null }) {
                Text("Descartar")
            }
        }
    }
}

/** Targeta gran per continuar l'últim joc: caràtula, consola i botó de neó. */
@Composable
private fun ContinueCard(game: cat.kirito.retronin.data.Game, onOpen: () -> Unit) {
    val context = LocalContext.current
    val hasAuto = remember(game.saveName) { cat.kirito.retronin.emu.Saves.hasAutoState(context, game.saveName) }
    val accent = MaterialTheme.colorScheme.primary
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val shape = RoundedCornerShape(26.dp)
    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(196.dp)
            .pressScale(interaction)
            .clip(shape)
            .border(1.5.dp, cat.kirito.retronin.ui.theme.accentBrush(), shape)
            .clickable(interaction, null, onClick = onOpen),
    ) {
        Box(Modifier.fillMaxSize().blur(22.dp)) { cat.kirito.retronin.ui.components.GameCover(game, Modifier.fillMaxSize()) }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(listOf(Color(0xF007080F), Color(0xB307080F), Color(0x6607080F)))
            )
        )
        Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.width(118.dp).aspectRatio(0.8f).clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(16.dp))
            ) { cat.kirito.retronin.ui.components.GameCover(game, Modifier.fillMaxSize()) }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("CONTINUA", style = cat.kirito.retronin.ui.theme.pixelStyle(9f, 2f), color = accent)
                Spacer(Modifier.height(8.dp))
                Text(
                    game.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    color = Color.White, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
                Text(game.system.displayName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(cat.kirito.retronin.ui.theme.accentBrush())
                        .clickable { cat.kirito.retronin.ui.game.GameActivity.launch(context, game.id, resume = hasAuto) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.PlayArrow, null, tint = cat.kirito.retronin.ui.theme.LocalAccent.current.onGradient, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (hasAuto) "CONTINUAR" else "JUGAR",
                        style = cat.kirito.retronin.ui.theme.pixelStyle(9f, 1f), color = cat.kirito.retronin.ui.theme.LocalAccent.current.onGradient,
                    )
                }
            }
        }
    }
}
