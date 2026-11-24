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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.remember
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

private data class Tab(val route: String, val icon: ImageVector, val label: String, val short: String)

private val tabs = listOf(
    Tab("home", Icons.Outlined.Home, "Inici", "INICI"),
    Tab("library", Icons.Outlined.GridView, "Biblioteca", "JOCS"),
    Tab("controllers", Icons.Outlined.SportsEsports, "Comandaments", "PADS"),
    Tab("settings", Icons.Outlined.Settings, "Ajustos", "AJUSTOS"),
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
                Box(Modifier.fillMaxSize()) {
                    cat.kirito.retronin.ui.theme.ArcadeBackground(Modifier.fillMaxSize())
                    NavHost(
                        nav, startDestination = startRoute,
                        // transicions suaus: fos + un lleuger desplaçament
                        enterTransition = {
                            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) +
                                slideInVertically(androidx.compose.animation.core.tween(260)) { it / 30 }
                        },
                        exitTransition = { androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(150)) },
                        popEnterTransition = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) },
                        popExitTransition = {
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)) +
                                slideOutVertically(androidx.compose.animation.core.tween(220)) { it / 30 }
                        },
                    ) {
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

/** Barra de navegació flotant: indicador de neó que llisca fins a la pestanya triada. */
@Composable
private fun BottomBar(current: String?, onSelect: (String) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .height(70.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(cat.kirito.retronin.ui.theme.Panel.copy(alpha = 0.94f))
            .border(
                1.dp,
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    cat.kirito.retronin.ui.theme.LocalAccent.current.gradient.map { it.copy(alpha = 0.6f) }
                ),
                RoundedCornerShape(24.dp),
            ),
    ) {
        val index = tabs.indexOfFirst { it.route == current }.coerceAtLeast(0)
        val itemW = maxWidth / tabs.size
        val x by androidx.compose.animation.core.animateDpAsState(
            itemW * index, androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 420f), label = "ind",
        )
        Box(
            Modifier
                .offset(x = x)
                .width(itemW)
                .fillMaxHeight()
                .padding(6.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(androidx.compose.ui.graphics.Brush.linearGradient(
                    cat.kirito.retronin.ui.theme.LocalAccent.current.gradient.map { it.copy(alpha = 0.28f) }))
                .border(1.5.dp, cat.kirito.retronin.ui.theme.accentBrush(), RoundedCornerShape(18.dp))
        )
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { tab ->
                val selected = current == tab.route
                val tint by animateColorAsState(if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant, label = "tint")
                androidx.compose.foundation.layout.Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                ) {
                    Icon(tab.icon, tab.label, tint = tint, modifier = Modifier.size(24.dp))
                    androidx.compose.foundation.layout.Spacer(Modifier.height(6.dp))
                    androidx.compose.material3.Text(
                        tab.short, style = cat.kirito.retronin.ui.theme.pixelStyle(6f, 0.5f),
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
