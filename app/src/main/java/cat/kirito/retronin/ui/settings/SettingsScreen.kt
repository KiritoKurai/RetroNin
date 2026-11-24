package cat.kirito.retronin.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.ui.game.SkinRow
import cat.kirito.retronin.ui.theme.Accents
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val repo = remember { SettingsRepository.get(context) }
    val library = remember { LibraryRepository.get(context) }
    val s by repo.settings.collectAsState()
    val scope = rememberCoroutineScope()

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            repo.update { it.copy(romFolderUri = uri.toString()) }
            scope.launch { library.scan(uri) }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("AJUSTOS", style = cat.kirito.retronin.ui.theme.pixelStyle(16f, 2f)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Header("Aparença")
            Text("Color principal: ${cat.kirito.retronin.ui.theme.accentOf(s.accent).name}")
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Accents.forEach { a ->
                    Box(
                        Modifier.size(36.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.linearGradient(a.gradient))
                            .border(if (s.accent == a.id) 3.dp else 0.dp, Color.White, CircleShape)
                            .clickable { repo.update { it.copy(accent = a.id) } },
                    )
                }
            }
            Text("Mida de les caràtules")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("s" to "Petites", "m" to "Mitjanes", "l" to "Grans").forEach { (id, l) ->
                    FilterChip(s.coverSize == id, { repo.update { it.copy(coverSize = id) } }, { Text(l) })
                }
            }
            ToggleRow("Mostrar títols sobre les caràtules", s.showTitles) { v -> repo.update { it.copy(showTitles = v) } }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header("Biblioteca")
            Text(
                s.romFolderUri?.let { Uri.decode(it).substringAfterLast(':') } ?: "Cap carpeta triada",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickFolder.launch(null) }) { Text("Canviar carpeta") }
                OutlinedButton(
                    onClick = { s.romFolderUri?.let { scope.launch { library.scan(Uri.parse(it)) } } },
                    enabled = s.romFolderUri != null,
                ) { Text("Reescanejar") }
            }
            OutlinedButton(onClick = { scope.launch { library.resolveCovers(force = true) } }) { Text("Tornar a buscar caràtules") }
            var cacheMb by remember { androidx.compose.runtime.mutableLongStateOf(cat.kirito.retronin.emu.RomCache.sizeBytes(context) / (1024 * 1024)) }
            OutlinedButton(onClick = { cat.kirito.retronin.emu.RomCache.clear(context); cacheMb = 0 }) {
                Text("Esborrar còpies de jocs ($cacheMb MB)")
            }
            Text(
                "Per estabilitat, RetroNin fa una còpia interna dels últims 3 jocs que obres.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header("Controls tàctils")
            Text("Skin per defecte de la DS (les altres consoles en tenen una de pròpia, i cada joc pot tenir la seva)")
            SkinRow(selectedId = s.skinId, onSelect = { id -> repo.update { it.copy(skinId = id) } })
            Spacer(Modifier.height(4.dp))
            Text("Opacitat: ${(s.padOpacity * 100).toInt()}%")
            Slider(s.padOpacity, { v -> repo.update { it.copy(padOpacity = v) } }, valueRange = 0.15f..1f)
            ToggleRow("Vibració en prémer", s.haptics) { v -> repo.update { it.copy(haptics = v) } }
            Text(
                "Per moure i redimensionar botons: dins del joc, Menú → Editar controls.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header("Imatge")
            Text("Filtre")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("sharp" to "Nítid", "smooth" to "Suau", "lcd" to "LCD", "upscale" to "HD").forEach { (id, label) ->
                    FilterChip(s.filter == id, { repo.update { it.copy(filter = id) } }, { Text(label) })
                }
            }
            ScreensRow("Pantalles de la DS en vertical", s.portraitScreens, portrait = true) { v -> repo.update { it.copy(portraitScreens = v) } }
            ScreensRow("Pantalles de la DS en horitzontal", s.landscapeScreens, portrait = false) { v -> repo.update { it.copy(landscapeScreens = v) } }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header("Partida")
            ToggleRow("Desar automàticament en sortir", s.autoSaveOnExit) { v -> repo.update { it.copy(autoSaveOnExit = v) } }
            Text("Velocitat d'avançament ràpid: ×${s.fastForwardSpeed}")
            Slider(
                s.fastForwardSpeed.toFloat(), { v -> repo.update { it.copy(fastForwardSpeed = v.toInt()) } },
                valueRange = 2f..6f, steps = 3,
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            BiosSection()

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header("Quant a")
            Text(
                "RetroNin ${cat.kirito.retronin.BuildConfig.VERSION_NAME} · Programari lliure (GPL-3.0)\n" +
                    "Emulació: melonDS DS, mGBA, Gambatte, FCEUmm, Snes9x, Mupen64Plus-Next, Citra, PCSX ReARMed, PPSSPP, FBNeo, Genesis Plus GX, Beetle PCE/NGP/WonderSwan, Handy, Stella i ProSystem (libretro)\n" +
                    "Motor: LibretroDroid · No inclou cap joc ni BIOS.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Header(text: String) {
    Spacer(Modifier.height(6.dp))
    Text(text.uppercase(), style = cat.kirito.retronin.ui.theme.pixelStyle(10f, 2f), color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(2.dp))
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun ScreensRow(label: String, value: String, portrait: Boolean, onChange: (String) -> Unit) {
    Text(label)
    @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        cat.kirito.retronin.ui.game.screenOptions(portrait).forEach { (id, l) ->
            FilterChip(value == id, { onChange(id) }, { Text(l) })
        }
    }
}

/** BIOS opcionals: tot funciona sense, però amb les originals hi ha més compatibilitat. */
@Composable
private fun BiosSection() {
    val context = LocalContext.current
    var version by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val installed = remember(version) { cat.kirito.retronin.emu.Bios.installed(context) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val msgs = uris.map { runCatching { cat.kirito.retronin.emu.Bios.import(context, it) }.getOrElse { e -> "Error: ${e.message}" } }
        version++
        android.widget.Toast.makeText(context, msgs.joinToString("\n"), android.widget.Toast.LENGTH_LONG).show()
    }
    Header("BIOS")
    Text(
        "Gairebé totes les consoles funcionen sense: cada emulador porta una BIOS integrada. " +
            "Si tens les teves BIOS originals, importa-les i es faran servir soles (alguns jocs de PlayStation hi funcionen millor). " +
            "El Mega CD és l'única que en necessita una per força.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    listOf(
        cat.kirito.retronin.systems.GameSystem.PSX,
        cat.kirito.retronin.systems.GameSystem.GBA,
        cat.kirito.retronin.systems.GameSystem.SEGACD,
    ).forEach { sys ->
        val mine = installed.filter { it.system == sys }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(sys.displayName)
                Text(
                    if (mine.isEmpty()) (if (sys.requiredBios.isEmpty()) "BIOS integrada" else "Falta la BIOS: cal importar-la") else "Original: " + mine.joinToString { "${it.region} (${it.file})" },
                    style = MaterialTheme.typography.bodySmall,
                    color = when {
                        mine.isNotEmpty() -> MaterialTheme.colorScheme.primary
                        sys.requiredBios.isNotEmpty() -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (mine.isNotEmpty()) androidx.compose.material3.TextButton(onClick = {
                mine.forEach { cat.kirito.retronin.emu.Bios.remove(context, it) }; version++
            }) { Text("Treure") }
        }
    }
    OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("Importar BIOS") }
}
