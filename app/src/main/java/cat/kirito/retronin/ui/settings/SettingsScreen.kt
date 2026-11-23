package cat.kirito.retronin.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.data.SettingsRepository
import cat.kirito.retronin.ui.game.SkinPicker
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository.get(context) }
    val library = remember { LibraryRepository.get(context) }
    val s by repo.settings.collectAsState()
    val scope = rememberCoroutineScope()

    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            repo.update { it.copy(romFolderUri = uri.toString()) }
            scope.launch { library.scan(uri) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configuració") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Enrere") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header("Controls tàctils")
            SkinPicker(selectedId = s.skinId, onSelect = { id -> repo.update { it.copy(skinId = id) } })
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
            ScreensRow("Pantalles en vertical", s.portraitScreens) { v -> repo.update { it.copy(portraitScreens = v) } }
            ScreensRow("Pantalles en horitzontal", s.landscapeScreens) { v -> repo.update { it.copy(landscapeScreens = v) } }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header("Partida")
            ToggleRow("Desar automàticament en sortir", s.autoSaveOnExit) { v -> repo.update { it.copy(autoSaveOnExit = v) } }
            Text("Velocitat d'avançament ràpid: ×${s.fastForwardSpeed}")
            Slider(
                s.fastForwardSpeed.toFloat(), { v -> repo.update { it.copy(fastForwardSpeed = v.toInt()) } },
                valueRange = 2f..6f, steps = 3,
            )

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Header("Quant a")
            Text(
                "RetroNin 0.1 · Programari lliure (GPL-3.0)\n" +
                    "Emulació: melonDS (libretro) · Motor: LibretroDroid\n" +
                    "No inclou cap joc ni BIOS.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Header(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(checked, onChange)
    }
}

@Composable
private fun ScreensRow(label: String, value: String, onChange: (String) -> Unit) {
    Text(label)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("top-bottom" to "Una sobre l'altra", "left-right" to "Costat a costat").forEach { (id, l) ->
            FilterChip(value == id, { onChange(id) }, { Text(l) })
        }
    }
}
