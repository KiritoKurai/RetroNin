package cat.kirito.retronin

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cat.kirito.retronin.ui.controllers.ControllersScreen
import cat.kirito.retronin.ui.detail.GameDetailScreen
import cat.kirito.retronin.ui.home.HomeScreen
import cat.kirito.retronin.ui.library.LibraryScreen
import cat.kirito.retronin.ui.settings.SettingsScreen
import cat.kirito.retronin.ui.theme.RetroNinTheme

private data class Tab(val route: String, val icon: ImageVector, val label: String)

private val tabs = listOf(
    Tab("home", Icons.Outlined.Home, "Inici"),
    Tab("library", Icons.Outlined.GridView, "Biblioteca"),
    Tab("controllers", Icons.Outlined.SportsEsports, "Comandaments"),
    Tab("settings", Icons.Outlined.Settings, "Ajustos"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { RetroNinTheme { AppRoot() } }
    }

    /** En obrir o tornar a l'app, busca jocs nous a la carpeta (sense haver de reescanejar a mà). */
    override fun onResume() {
        super.onResume()
        val folder = cat.kirito.retronin.data.SettingsRepository.get(this).settings.value.romFolderUri
        lifecycleScope.launch {
            val added = runCatching { cat.kirito.retronin.data.LibraryRepository.get(this@MainActivity).autoScan(folder) }
                .getOrDefault(0)
            if (added > 0) android.widget.Toast.makeText(
                this@MainActivity, if (added == 1) "1 joc nou a la biblioteca" else "$added jocs nous a la biblioteca",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
    }
}

/** Arrel de la interfície (també es fa servir a les captures automàtiques). */
@Composable
fun AppRoot(startRoute: String = "home") {
                val nav = rememberNavController()
                val entry by nav.currentBackStackEntryAsState()
                val route = entry?.destination?.route
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    NavHost(nav, startDestination = startRoute) {
                        composable("home") {
                            HomeScreen(
                                onOpenGame = { nav.navigate("game/$it") },
                                onOpenLibrary = { nav.goTab("library") },
                                onOpenSystem = { nav.navigate("system/$it") },
                            )
                        }
                        composable("library") { LibraryScreen(onOpenGame = { nav.navigate("game/$it") }) }
                        composable("controllers") { ControllersScreen() }
                        composable("settings") { SettingsScreen() }
                        composable("system/{id}") { e ->
                            cat.kirito.retronin.ui.systems.SystemScreen(
                                e.arguments?.getString("id") ?: "",
                                onOpenGame = { nav.navigate("game/$it") },
                                onBack = { nav.popBackStack() },
                            )
                        }
                        composable("game/{id}") { e ->
                            GameDetailScreen(e.arguments?.getString("id") ?: "", onBack = { nav.popBackStack() })
                        }
                    }

                    AnimatedVisibility(
                        visible = tabs.any { it.route == (route ?: startRoute) },
                        enter = slideInVertically { it }, exit = slideOutVertically { it },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        BottomBar(route) { nav.goTab(it) }
                    }
                }
}

private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Barra de navegació flotant i arrodonida. */
@Composable
private fun BottomBar(current: String?, onSelect: (String) -> Unit) {
    Row(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(72.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { tab ->
            val selected = current == tab.route
            val accent = MaterialTheme.colorScheme.primary
            val tint by animateColorAsState(if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, label = "tint")
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(width = 64.dp, height = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (selected) Modifier.background(accent.copy(alpha = 0.14f))
                                .border(2.dp, accent, RoundedCornerShape(16.dp)) else Modifier
                        )
                        .clickable { onSelect(tab.route) },
                    contentAlignment = Alignment.Center,
                ) { Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(28.dp)) }
            }
        }
    }
}
