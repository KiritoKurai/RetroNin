package cat.kirito.retronin.ui.systems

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cat.kirito.retronin.data.Game
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.skins.Skins
import cat.kirito.retronin.systems.GameSystem
import cat.kirito.retronin.ui.components.CoverCard
import cat.kirito.retronin.ui.components.coverWidth
import cat.kirito.retronin.ui.components.pressScale
import cat.kirito.retronin.ui.game.SkinMockup

/** Consoles que tenen jocs, de la més jugada recentment a la que menys. */
fun systemsWithGames(games: List<Game>): List<Pair<GameSystem, List<Game>>> =
    games.groupBy { it.system }.toList()
        .sortedWith(compareByDescending<Pair<GameSystem, List<Game>>> { (_, g) -> g.maxOf { it.lastPlayed } }
            .thenByDescending { it.second.size })

/** Colors de la targeta: un color viu propi per consola (contrasta amb la il·lustració) i text blanc. */
private data class ConsoleColors(val top: Color, val bottom: Color, val text: Color, val sub: Color)

private fun accentOf(system: GameSystem): Long = when (system) {
    GameSystem.NDS -> 0xFF1FA6B8
    GameSystem.N3DS -> 0xFFD8394B
    GameSystem.GB -> 0xFF6F8F2E
    GameSystem.GBC -> 0xFF8A4FE0
    GameSystem.GBA -> 0xFF5B4FD6
    GameSystem.NES -> 0xFFC8343E
    GameSystem.SNES -> 0xFF7D5BD0
    GameSystem.N64 -> 0xFF2E8F55
    GameSystem.PSX -> 0xFF3567D8
    GameSystem.PSP -> 0xFF2C4A9E
    GameSystem.MD -> 0xFF2F55C4
    GameSystem.SEGACD -> 0xFF1E7FC8
    GameSystem.SMS -> 0xFFD0393F
    GameSystem.GG -> 0xFF2794D6
    GameSystem.PCE -> 0xFFE0702A
    GameSystem.NGP, GameSystem.NGPC -> 0xFF14A08C
    GameSystem.WS, GameSystem.WSC -> 0xFFD4952A
    GameSystem.LYNX -> 0xFFDB6A1F
    GameSystem.A2600, GameSystem.A7800 -> 0xFFB5652A
    GameSystem.ARCADE -> 0xFFC23A9A
}

private fun colorsFor(system: GameSystem): ConsoleColors {
    val accent = Color(accentOf(system))
    return ConsoleColors(
        top = androidx.compose.ui.graphics.lerp(accent, Color.White, 0.12f),
        bottom = androidx.compose.ui.graphics.lerp(accent, Color.Black, 0.55f),
        text = Color.White, sub = Color.White.copy(alpha = 0.78f),
    )
}

/** Llum suau darrere la il·lustració perquè les consoles fosques destaquin. */
private fun Modifier.halo() = this.background(
    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.32f), Color.Transparent)),
)

/** Fila de targetes de consoles per a Inici. */
@Composable
fun ConsolesRow(groups: List<Pair<GameSystem, List<Game>>>, onOpenSystem: (GameSystem) -> Unit) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items(groups, key = { it.first.id }) { (system, games) ->
            ConsoleCard(system, games.size) { onOpenSystem(system) }
        }
    }
}

/** Targeta d'una consola: color propi, la consola dibuixada i quants jocs hi tens. */
@Composable
fun ConsoleCard(system: GameSystem, count: Int, onClick: () -> Unit) {
    val c = colorsFor(system)
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Column(
        Modifier
            .pressScale(interaction)
            .width(150.dp).height(214.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(c.top, c.bottom)))
            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
            .clickable(interaction, null, onClick = onClick),
    ) {
        Box(Modifier.fillMaxWidth().height(126.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(120.dp).halo())
            ConsoleArt(system, Modifier.size(128.dp, 112.dp))
        }
        Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp, bottom = 12.dp)) {
            Text(system.shortName, color = c.text, style = cat.kirito.retronin.ui.theme.pixelStyle(15f, 1f), maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(
                system.displayName, color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            Text(if (count == 1) "1 joc" else "$count jocs", color = c.sub, fontSize = 11.sp)
        }
    }
}

/** Pantalla d'una consola: capçalera amb els seus colors i només els seus jocs. */
@Composable
fun SystemScreen(systemId: String, onOpenGame: (String) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val library = remember { LibraryRepository.get(context) }
    val all by library.games.collectAsState()
    val settings by remember { SettingsRepository.get(context) }.settings.collectAsState()
    val system = GameSystem.byId(systemId)
    val c = colorsFor(system)
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf("az") }

    val games = all.filter { it.system == system }
    val shown = games
        .filter { query.isBlank() || it.title.contains(query, true) || it.fileName.contains(query, true) }
        .let { list ->
            when (sort) {
                "recent" -> list.sortedByDescending { it.lastPlayed }
                "fav" -> list.filter { it.favorite }
                else -> list.sortedBy { it.title.lowercase() }
            }
        }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(coverWidth(settings.coverSize)),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(
                Modifier
                    .padding(top = 8.dp)
                    .fillMaxWidth().height(230.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(28.dp))
                    .background(Brush.verticalGradient(listOf(c.top, c.bottom))),
            ) {
                Box(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(170.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(160.dp).halo())
                    ConsoleArt(system, Modifier.size(170.dp))
                }
                Box(
                    Modifier
                        .padding(12.dp).size(48.dp)
                        .clip(RoundedCornerShape(16.dp)).background(Color(0x55000000))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Enrere", tint = Color.White) }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 24.dp)) {
                    Text(system.shortName, color = c.sub, fontWeight = FontWeight.Bold, letterSpacing = 3.sp, fontSize = 13.sp)
                    Text(system.displayName, color = c.text, fontWeight = FontWeight.Black, fontSize = 30.sp)
                    Text(if (games.size == 1) "1 joc" else "${games.size} jocs", color = c.sub)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                OutlinedTextField(
                    value = query, onValueChange = { query = it },
                    placeholder = { Text("Cerca a ${system.displayName}") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    singleLine = true, shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(sort == "az", { sort = "az" }, { Text("A-Z") })
                    FilterChip(sort == "recent", { sort = "recent" }, { Text("Recents") })
                    FilterChip(sort == "fav", { sort = "fav" }, { Text("Preferits") })
                }
            }
        }
        items(shown, key = { it.id }) { g ->
            Box(Modifier.padding(horizontal = 0.dp)) {
                CoverCard(g, onClick = { onOpenGame(g.id) }, onLongClick = { library.toggleFavorite(g.id) }, showTitle = settings.showTitles)
            }
        }
    }
}
