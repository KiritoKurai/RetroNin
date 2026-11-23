package cat.kirito.retronin

import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import cat.kirito.retronin.data.Game
import cat.kirito.retronin.data.LibraryRepository
import cat.kirito.retronin.ui.theme.RetroNinTheme
import org.junit.Rule
import org.junit.Test

/** Captures de les pantalles principals per revisar la interfície. */
class UiSnapshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(screenHeight = 2400, screenWidth = 1080, xdpi = 420, ydpi = 420),
        theme = "android:Theme.Material.NoActionBar",
        maxPercentDifference = 100.0,
    )

    private fun fakeGames() = listOf(
        "Aventura del Bosc" to "Estudi Pixel", "Kart Ninja DS" to "Shuriken Games",
        "Puzzle Kanji" to "Sumi Soft", "Llegendes del Mar" to "Ona Studio",
        "Racó Retro" to "Crema Games", "Galàxia 2" to "Mitjanit",
    ).mapIndexed { i, (t, p) ->
        Game(
            id = "g$i", uri = "", fileName = "$t.nds", title = t, subtitle = null, publisher = p,
            gameCode = "", iconPath = null, size = 0, lastPlayed = if (i < 3) 1000L - i else 0, favorite = i == 1,
            cover = "",
        )
    }

    private fun shot(name: String, route: String) {
        val games = fakeGames()
        paparazzi.snapshot(name = name) {
            val ctx = LocalContext.current
            remember { LibraryRepository.get(ctx).replaceForPreview(games); true }
            RetroNinTheme { AppRoot(startRoute = route) }
        }
    }

    @Test fun home() = shot("home", "home")
    @Test fun library() = shot("library", "library")
    @Test fun controllers() = shot("controllers", "controllers")
    @Test fun settings() = shot("settings", "settings")
    @Test fun detail() = shot("detail", "game/g0")
}
