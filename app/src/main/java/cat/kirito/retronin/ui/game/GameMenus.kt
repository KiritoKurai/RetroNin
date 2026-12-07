package cat.kirito.retronin.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.AppSettings
import cat.kirito.retronin.data.Game
import cat.kirito.retronin.emu.Saves
import cat.kirito.retronin.input.PadItem
import cat.kirito.retronin.skins.Skins
import java.text.DateFormat
import java.util.Date

@Composable
fun PauseMenu(
    game: Game,
    saves: Saves,
    settings: AppSettings,
    skinId: String,
    portrait: Boolean,
    onResume: () -> Unit,
    onSaveState: (Int) -> Unit,
    onLoadState: (Int) -> Unit,
    onReset: () -> Unit,
    onEditControls: () -> Unit,
    onSkin: (String) -> Unit,
    onOpacity: (Float) -> Unit,
    onFilter: (String) -> Unit,
    onScreens: (String) -> Unit,
    onControllerMode: (Boolean) -> Unit,
    onQuit: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xCC000000))
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.padding(16.dp).widthIn(max = 520.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(vertical = 16.dp)) {
                Text(
                    game.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(Modifier.height(8.dp))
                TabRow(selectedTabIndex = tab, containerColor = Color.Transparent) {
                    listOf("Partida", "Desades", "Aspecte").forEachIndexed { i, t ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) })
                    }
                }
                Column(
                    Modifier
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    when (tab) {
                        0 -> {
                            MenuAction(Icons.Default.PlayArrow, "Reprendre", onResume)
                            MenuAction(Icons.Default.Gamepad, "Editar controls", onEditControls)
                            MenuAction(Icons.Default.Refresh, "Reiniciar el joc", onReset)
                            MenuAction(Icons.AutoMirrored.Filled.ExitToApp, "Desar i sortir", onQuit)
                        }
                        1 -> SlotsSection(saves, onSaveState, onLoadState)
                        2 -> AppearanceSection(settings, skinId, portrait, onSkin, onOpacity, onFilter, onScreens, game.system, onControllerMode)
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SlotsSection(saves: Saves, onSave: (Int) -> Unit, onLoad: (Int) -> Unit) {
    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    Saves.MANUAL_SLOTS.forEach { slot ->
        val ts = saves.stateTimestamp(slot)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Ranura $slot", fontWeight = FontWeight.SemiBold)
                Text(
                    ts?.let { fmt.format(Date(it)) } ?: "Buida",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { onLoad(slot) }, enabled = ts != null) { Text("Carregar") }
            Button(onClick = { onSave(slot) }) { Text("Desar") }
        }
    }
}

@Composable
private fun AppearanceSection(
    settings: AppSettings,
    skinId: String,
    portrait: Boolean,
    onSkin: (String) -> Unit,
    onOpacity: (Float) -> Unit,
    onFilter: (String) -> Unit,
    onScreens: (String) -> Unit,
    system: cat.kirito.retronin.systems.GameSystem,
    onControllerMode: (Boolean) -> Unit,
) {
    // Mode comandament: amaga els botons i fa les pantalles tan grans com es pugui
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text("Mode comandament", style = MaterialTheme.typography.labelLarge)
            Text(
                "Sense botons a la pantalla i pantalles més grans. Menú: botó enrere o el botó central del comandament.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = settings.controllerMode, onCheckedChange = onControllerMode)
    }
    Spacer(Modifier.height(16.dp))
    Text("Skin per a aquest joc", style = MaterialTheme.typography.labelLarge)
    Spacer(Modifier.height(8.dp))
    SkinRow(selectedId = skinId, onSelect = onSkin, system = system)

    Spacer(Modifier.height(16.dp))
    Text("Opacitat: ${(settings.padOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
    Slider(value = settings.padOpacity, onValueChange = onOpacity, valueRange = 0.15f..1f)

    Text("Filtre d'imatge", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("sharp" to "Nítid", "smooth" to "Suau", "lcd" to "LCD", "upscale" to "HD").forEach { (id, label) ->
            FilterChip(selected = settings.filter == id, onClick = { onFilter(id) }, label = { Text(label) })
        }
    }

    if (!system.hasScreenLayouts || screenOptions(portrait).size < 2) return
    Spacer(Modifier.height(12.dp))
    Text(
        "Pantalles (${if (portrait) "vertical" else "horitzontal"})",
        style = MaterialTheme.typography.labelLarge,
    )
    val current = if (portrait) settings.portraitScreens else settings.landscapeScreens
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        screenOptions(portrait).forEach { (id, label) ->
            FilterChip(selected = current == id, onClick = { onScreens(id) }, label = { Text(label) })
        }
    }
}

/** Disposicions de pantalla disponibles per a cada orientació. */
fun screenOptions(portrait: Boolean): List<Pair<String, String>> =
    if (portrait) listOf("top-bottom" to "Una sobre l'altra")
    else listOf("hybrid-top" to "Principal gran", "left-right" to "Costat a costat", "top-bottom" to "Una sobre l'altra")

/** Fila horitzontal de skins amb una miniatura real de cada una. */
@Composable
fun SkinRow(
    selectedId: String,
    onSelect: (String) -> Unit,
    system: cat.kirito.retronin.systems.GameSystem = cat.kirito.retronin.systems.GameSystem.NDS,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(Skins.all, key = { it.id }) { skin ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .border(
                        if (skin.id == selectedId) 2.dp else 0.dp,
                        if (skin.id == selectedId) MaterialTheme.colorScheme.primary else Color.Transparent,
                        RoundedCornerShape(14.dp),
                    )
                    .clickable { onSelect(skin.id) }
                    .padding(6.dp),
            ) {
                CachedPreview("row_${skin.id}_${system.id}", Modifier.width(64.dp).aspectRatio(0.46f)) {
                    SkinMockup(skin, Modifier.fillMaxWidth(), system = system)
                }
                Spacer(Modifier.height(4.dp))
                Text(skin.name, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Barra de l'editor de controls: arrossega els botons; aquí canvies mida i visibilitat. */
@Composable
fun LayoutEditorBar(
    selected: PadItem?,
    onChange: (PadItem) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    onCancel: () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            modifier = Modifier.padding(12.dp).widthIn(max = 520.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    if (selected == null) "Arrossega els botons per moure'ls. Toca'n un per canviar-ne la mida."
                    else "Botó: ${selected.control.label}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (selected != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Mida", Modifier.padding(end = 8.dp))
                        Slider(
                            value = selected.scale,
                            onValueChange = { onChange(selected.copy(scale = it)) },
                            valueRange = 0.5f..2f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Visible", Modifier.weight(1f))
                        Switch(checked = selected.visible, onCheckedChange = { onChange(selected.copy(visible = it)) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onReset) { Text("Restablir") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onCancel) { Text("Cancel·lar") }
                    Button(onClick = onDone) { Text("Desar") }
                }
            }
        }
    }
}

/** Mentre es copia la ROM la primera vegada: missatge i barra dins la pantalla de la consola. */
@Composable
fun PreparingOverlay(g: cat.kirito.retronin.skins.SkinGeometry, progress: Float) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val s = g.screen
    Box(
        Modifier
            .androidxOffset(s.left, s.top)
            .size(with(density) { s.width.toDp() }, with(density) { s.height.toDp() }),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
            Text("Preparant el joc…", color = Color.White, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            if (progress > 0f) {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { progress }, modifier = Modifier.fillMaxWidth(0.7f),
                )
            } else {
                androidx.compose.material3.LinearProgressIndicator(modifier = Modifier.fillMaxWidth(0.7f))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Només el primer cop que obres aquest joc",
                color = Color(0x99FFFFFF), style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private fun Modifier.androidxOffset(x: Float, y: Float) = this.offset { IntOffset(x.toInt(), y.toInt()) }
