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
import cat.kirito.retronin.ui.game.SkinMockup

/** Consoles que tenen jocs, de la més jugada recentment a la que menys. */
fun systemsWithGames(games: List<Game>): List<Pair<GameSystem, List<Game>>> =
    games.groupBy { it.system }.toList()
        .sortedWith(compareByDescending<Pair<GameSystem, List<Game>>> { (_, g) -> g.maxOf { it.lastPlayed } }
            .thenByDescending { it.second.size })

/** Colors de la consola (els de la seva skin per defecte) i el text que s'hi llegeix bé. */
private data class ConsoleColors(val top: Color, val bottom: Color, val text: Color, val sub: Color)

private fun colorsFor(system: GameSystem): ConsoleColors {
    val skin = Skins.byId(system.defaultSkin)
    val top = skin.bodyTop.copy(alpha = 1f)
    val bottom = skin.bodyBottom.copy(alpha = 1f)
    val dark = (top.luminance() + bottom.luminance()) / 2 < 0.45f
    return if (dark) ConsoleColors(top, bottom, Color.White, Color.White.copy(alpha = 0.72f))
    else ConsoleColors(top, bottom, Color(0xFF15151A), Color(0xFF15151A).copy(alpha = 0.62f))
}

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

/** Targeta d'una consola: colors de la seva skin, la consola en miniatura i quants jocs hi tens. */
@Composable
fun ConsoleCard(system: GameSystem, count: Int, onClick: () -> Unit) {
    val c = colorsFor(system)
    Box(
        Modifier
            .width(150.dp).height(196.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(c.top, c.bottom)))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        // la consola, inclinada i sortint per la dreta
        Box(Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = 14.dp).rotate(12f)) {
            SkinMockup(Skins.byId(system.defaultSkin), Modifier.width(74.dp), system = system)
        }
        // vel perquè el text sempre es llegeixi
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.45f to Color.Transparent, 1f to c.bottom.copy(alpha = 0.92f))
            )
        )
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
            Text(
                system.shortName, color = c.text, fontWeight = FontWeight.Black, fontSize = 26.sp,
                letterSpacing = 1.sp, maxLines = 1,
            )
            Text(
                system.displayName, color = c.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(if (count == 1) "1 joc" else "$count jocs", color = c.sub, fontSize = 12.sp)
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
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding(),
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
                Box(Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 40.dp).rotate(10f)) {
                    SkinMockup(Skins.byId(system.defaultSkin), Modifier.width(120.dp), system = system)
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
