package cat.kirito.retronin

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cat.kirito.retronin.ui.library.LibraryScreen
import cat.kirito.retronin.ui.settings.SettingsScreen
import cat.kirito.retronin.ui.theme.RetroNinTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RetroNinTheme {
                val nav = rememberNavController()
                NavHost(nav, startDestination = "library") {
                    composable("library") { LibraryScreen(onOpenSettings = { nav.navigate("settings") }) }
                    composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }) }
                }
            }
        }
    }
}
