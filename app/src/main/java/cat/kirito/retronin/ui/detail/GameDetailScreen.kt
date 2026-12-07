package cat.kirito.retronin.ui.detail

import android.widget.Toast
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cat.kirito.retronin.data.LibraryRepository
import kotlinx.coroutines.launch
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.emu.Saves
import cat.kirito.retronin.skins.ConsoleSkin
import cat.kirito.retronin.skins.SkinCategory
import cat.kirito.retronin.skins.Skins
import cat.kirito.retronin.ui.components.Chip
import cat.kirito.retronin.ui.components.pressScale
import cat.kirito.retronin.ui.components.GameCover
import cat.kirito.retronin.ui.game.GameActivity
import cat.kirito.retronin.ui.game.SkinMockup

@Composable
fun GameDetailScreen(gameId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val library = remember { LibraryRepository.get(context) }
    val settingsRepo = remember { SettingsRepository.get(context) }
    val games by library.games.collectAsState()
    val game = games.firstOrNull { it.id == gameId } ?: return
    val skinVersion by settingsRepo.gameSkinVersion.collectAsState()
    val selectedSkin = remember(skinVersion, gameId) { settingsRepo.gameSkin(gameId, game.system) }
    var category by remember { mutableStateOf<SkinCategory?>(null) }
    var askResume by remember { mutableStateOf(false) }
    var refresh by remember { mutableIntStateOf(0) }
    val saves = remember(game.saveName) { Saves(context, game.saveName) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val hasAuto = remember(refresh, game.saveName) { Saves.hasAutoState(context, game.saveName) }

    // Importar / exportar partides d'altres emuladors
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val msg = runCatching {
                val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                val size = saves.importSave(bytes)
                "Partida importada (${size / 1024} KB). Comença el joc per carregar-la."
            }.getOrElse { "No s'ha pogut importar: ${it.message}" }
            refresh++
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            val data = saves.exportSave()
            val msg = if (data == null) "Encara no hi ha cap partida desada" else runCatching {
                context.contentResolver.openOutputStream(uri)!!.use { it.write(data) }
                "Partida exportada"
            }.getOrElse { "Error en exportar" }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    val skins = Skins.all.filter { category == null || it.category == category }

    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(160.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Hero(gameTitle = game.title, systemName = game.system.displayName, favorite = game.favorite,
                    hasCover = !game.cover.isNullOrEmpty(),
                    cover = { GameCover(game, Modifier.fillMaxSize()) },
                    onBack = onBack, onFavorite = { library.toggleFavorite(game.id) })
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
                    OutlinedButton(onClick = { importer.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Default.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Importar partida")
                    }
                    OutlinedButton(onClick = { exporter.launch("${game.saveName}.sav") }) {
                        Icon(Icons.Default.Upload, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Exportar")
                    }
                }
            }

            // Discos (.chd, .iso...): si s'ha detectat malament la consola, es pot canviar a mà
            val ext = game.fileName.substringAfterLast('.', "").lowercase()
            if (ext in setOf("chd", "cue", "pbp", "iso", "cso")) item(span = { GridItemSpan(maxLineSpan) }) {
                var open by remember { mutableStateOf(false) }
                val options = listOf(
                    cat.kirito.retronin.systems.GameSystem.PSX,
                    cat.kirito.retronin.systems.GameSystem.PSP,
                    cat.kirito.retronin.systems.GameSystem.SEGACD,
                )
                Box {
                    OutlinedButton(onClick = { open = true }) { Text("Consola: ${game.system.displayName}") }
                    androidx.compose.material3.DropdownMenu(open, { open = false }) {
                        options.forEach { sys ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(sys.displayName) },
                                onClick = {
                                    open = false
                                    if (sys != game.system) {
                                        library.setSystem(game.id, sys)
                                        scope.launch { library.resolveCovers() }
                                    }
                                },
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.padding(top = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("APARENÇA", style = cat.kirito.retronin.ui.theme.pixelStyle(10f, 2f),
                            color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                        Text("${Skins.all.size} skins", color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item { FilterChip(category == null, { category = null }, { Text("Totes") }) }
                        items(SkinCategory.entries.filter { c -> Skins.all.any { it.category == c } }) { c ->
                            FilterChip(category == c, { category = c }, { Text(c.label) })
                        }
                    }
                }
            }

            items(skins, key = { it.id }, contentType = { "skin" }) { skin ->
                SkinCard(skin, selected = skin.id == selectedSkin, system = game.system) {
                    settingsRepo.setGameSkin(game.id, skin.id)
                }
            }
        }

        // Botó fix per començar
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, MaterialTheme.colorScheme.background)))
                .navigationBarsPadding().padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            // Botó de neó per començar
            val accent = MaterialTheme.colorScheme.primary
            val playInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Row(
                Modifier
                    .pressScale(playInteraction)
                    .fillMaxWidth().height(60.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(cat.kirito.retronin.ui.theme.accentBrush())
                    .clickable(playInteraction, null) {
                        if (hasAuto) askResume = true else GameActivity.launch(context, game.id, resume = false)
                    },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.PlayArrow, null, tint = cat.kirito.retronin.ui.theme.LocalAccent.current.onGradient)
                Spacer(Modifier.width(10.dp))
                Text(
                    if (hasAuto) "JUGAR" else "PRESS START",
                    style = cat.kirito.retronin.ui.theme.pixelStyle(12f, 2f), color = cat.kirito.retronin.ui.theme.LocalAccent.current.onGradient,
                )
            }
        }
    }

    if (askResume) {
        AlertDialog(
            onDismissRequest = { askResume = false },
            title = { Text(game.title) },
            text = { Text("Tens una partida desada automàticament. Vols continuar on ho vas deixar?") },
            confirmButton = {
                Button(onClick = { askResume = false; GameActivity.launch(context, game.id, resume = true) }) { Text("Continuar") }
            },
            dismissButton = {
                TextButton(onClick = { askResume = false; GameActivity.launch(context, game.id, resume = false) }) { Text("Començar") }
            },
        )
    }
}

@Composable
private fun Hero(
    gameTitle: String, systemName: String, favorite: Boolean, hasCover: Boolean,
    cover: @Composable () -> Unit, onBack: () -> Unit, onFavorite: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(300.dp).padding(horizontal = 0.dp)) {
        // Caràtula desenfocada de fons
        if (hasCover) {
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).blur(18.dp)) { cover() }
        } else {
            // sense caràtula: un degradat amb el color principal en lloc d'una imatge borrosa
            val accent = MaterialTheme.colorScheme.primary
            Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent), radius = 900f)
                )
            )
        }
        Box(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(0f to Color(0x66000000), 1f to MaterialTheme.colorScheme.background))
        )
        Row(Modifier.statusBarsPadding().padding(top = 8.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Enrere", tint = Color.White) }
            Spacer(Modifier.weight(1f))
            RoundIcon(onFavorite) {
                Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Preferit",
                    tint = if (favorite) MaterialTheme.colorScheme.secondary else Color.White)
            }
        }
        Row(Modifier.align(Alignment.BottomStart).padding(bottom = 8.dp), verticalAlignment = Alignment.Bottom) {
            Box(
                Modifier.width(110.dp).aspectRatio(0.8f).clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp))
            ) { cover() }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Chip(systemName)
                Spacer(Modifier.height(8.dp))
                Text(gameTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RoundIcon(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x66000000))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Targeta d'una skin: el mòbil tal com es veurà en jugar. */
@Composable
private fun SkinCard(
    skin: ConsoleSkin, selected: Boolean,
    system: cat.kirito.retronin.systems.GameSystem, onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(
                if (selected) Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), MaterialTheme.colorScheme.surface))
                else Brush.verticalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surface))
            )
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Color(0x22FFFFFF), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // El mòbil en vertical, dret al darrere, i l'horitzontal estirat sobre la taula
        // (perspectiva isomètrica: girat i aixafat), tapant només la part de baix del vertical
        Box(Modifier.fillMaxWidth().aspectRatio(0.9f)) {
          // es dibuixa un sol cop i es guarda com a imatge (llista fluida)
          cat.kirito.retronin.ui.game.CachedPreview("card_${skin.id}_${system.id}", Modifier.fillMaxSize()) {
          Box(Modifier.fillMaxSize()) {
            // vertical: lleugerament girat perquè es vegi el lateral
            SkinMockup(
                skin,
                Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 2.dp).fillMaxWidth(0.40f)
                    .graphicsLayer { rotationY = -16f; cameraDistance = 14f * density },
                system = system, depth = 5.dp, depthDir = Offset(1f, 0.12f),
            )
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(0.80f)
                    .graphicsLayer { scaleY = 0.58f; translationY = 6.dp.toPx() },
            ) {
                Box(Modifier.fillMaxWidth().graphicsLayer { rotationZ = -32f }) {
                    // el cantell es veu cap avall a la pantalla (direcció desfeta del gir i l'aixafament)
                    SkinMockup(
                        skin, Modifier.fillMaxWidth(), landscape = true, system = system,
                        depth = 6.dp, depthDir = Offset(-0.91f, 1.46f), shadow = true,
                    )
                }
            }
          }
          }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopStart).size(28.dp).clip(CircleShape)
                        .background(cat.kirito.retronin.ui.theme.accentBrush()),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(skin.name, fontWeight = FontWeight.SemiBold, color = if (selected) accent else Color.White)
        Text(skin.category.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
