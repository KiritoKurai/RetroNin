package cat.kirito.retronin.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.ui.components.CoverCard

@Composable
fun LibraryScreen(onOpenGame: (String) -> Unit) {
    val context = LocalContext.current
    val library = remember { LibraryRepository.get(context) }
    val games by library.games.collectAsState()
    val settings by remember { cat.kirito.retronin.data.SettingsRepository.get(context) }.settings.collectAsState()
    var query by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var system by remember { mutableStateOf<cat.kirito.retronin.systems.GameSystem?>(null) }
    val systems = cat.kirito.retronin.systems.GameSystem.entries.filter { s -> games.any { it.system == s } }

    val filtered = games
        .filter { !onlyFavorites || it.favorite }
        .filter { system == null || it.system == system }
        .filter { query.isBlank() || it.title.contains(query, true) || it.fileName.contains(query, true) }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Text(
            "Biblioteca",
            style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 12.dp),
        )
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Cerca un joc") },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true, shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        androidx.compose.foundation.lazy.LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { FilterChip(!onlyFavorites && system == null, { onlyFavorites = false; system = null }, { Text("Tots · ${games.size}") }) }
            item { FilterChip(onlyFavorites, { onlyFavorites = !onlyFavorites }, { Text("Preferits") }) }
            if (systems.size > 1) items(systems.size) { i ->
                val s = systems[i]
                FilterChip(system == s, { system = if (system == s) null else s }, { Text(s.shortName) })
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(cat.kirito.retronin.ui.components.coverWidth(settings.coverSize)),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(filtered, key = { it.id }) { g ->
                CoverCard(g, onClick = { onOpenGame(g.id) }, onLongClick = { library.toggleFavorite(g.id) }, showTitle = settings.showTitles)
            }
        }
    }
}
