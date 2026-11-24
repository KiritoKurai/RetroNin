package cat.kirito.retronin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import cat.kirito.retronin.skins.Skins
import cat.kirito.retronin.ui.game.SkinMockup
import org.junit.Rule
import org.junit.Test

/** Genera captures de totes les skins (gradle recordPaparazziDebug) per revisar-les sense mòbil. */
class SkinSnapshotTest {
    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(screenHeight = 2400, screenWidth = 1080, xdpi = 420, ydpi = 420),
        theme = "android:Theme.Material.NoActionBar",
        maxPercentDifference = 100.0,
    )

    @Test
    fun portrait() {
        Skins.all.forEach { skin ->
            paparazzi.snapshot(name = "portrait_${skin.id}") {
                SkinMockup(skin, Modifier.fillMaxWidth())
            }
        }
    }

    @Test
    fun landscape() {
        listOf("lite_polar", "lite_onix", "color98_baia", "pocket89", "dream98").forEach { id ->
            paparazzi.snapshot(name = "landscape_$id") {
                SkinMockup(Skins.byId(id), Modifier.fillMaxWidth(), landscape = true)
            }
        }
    }

    /** Comparació de disposicions en horitzontal (la "largescreen" requereix un nucli més nou). */
    @Test
    fun landscapeModes() {
        listOf("hybrid-top", "largescreen-top", "left-right").forEach { mode ->
            paparazzi.snapshot(name = "mode_$mode") {
                SkinMockup(Skins.byId("lite_polar"), Modifier.fillMaxWidth(), landscape = true, screenLayout = mode)
            }
        }
    }

    /** Cada consola amb la seva skin per defecte, en vertical i en horitzontal. */
    @Test
    fun systems() {
        cat.kirito.retronin.systems.GameSystem.entries.forEach { sys ->
            paparazzi.snapshot(name = "system_${sys.id}_portrait") {
                SkinMockup(Skins.byId(sys.defaultSkin), Modifier.fillMaxWidth(), system = sys)
            }
            paparazzi.snapshot(name = "system_${sys.id}_landscape") {
                SkinMockup(Skins.byId(sys.defaultSkin), Modifier.fillMaxWidth(), landscape = true, system = sys)
            }
        }
    }

    /** Totes les targetes de consola (il·lustracions). */
    @Test
    fun consoleCards() {
        paparazzi.snapshot(name = "console_cards") {
            androidx.compose.foundation.layout.Column(
                Modifier.background(Color(0xFF0D0F14)).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                cat.kirito.retronin.systems.GameSystem.entries.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { cat.kirito.retronin.ui.systems.ConsoleCard(it, 12) {} }
                    }
                }
            }
        }
    }

    @Test
    fun overview() {
        paparazzi.snapshot(name = "overview") {
            Row(
                Modifier.background(Color(0xFF0D0F14)).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Skins.all.take(5).forEach { SkinMockup(it, Modifier.width(76.dp)) }
            }
        }
    }
}

/** Zoom dels controls a mida real (sense reduir la imatge) per revisar ombres i relleu. */
class SkinZoomTest {
    @get:Rule
    val zoomShots = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_6.copy(screenHeight = 870, screenWidth = 1080, xdpi = 420, ydpi = 420),
        theme = "android:Theme.Material.NoActionBar",
        maxPercentDifference = 100.0,
    )

    /** Zoom dels controls a mida real per revisar ombres i relleu. */
    @Test
    fun zoom() {
        listOf("lite_polar", "lite_onix", "pocket89", "control85", "super90", "virtual95").forEach { id ->
            zoomShots.snapshot(name = "zoom_$id") {
                Box(Modifier.width(411.dp).height(330.dp).clipToBounds()) {
                    SkinMockup(
                        Skins.byId(id),
                        deviceSizeDp = 411f to 914f,
                        modifier = Modifier.width(411.dp).wrapContentHeight(Alignment.Bottom, unbounded = true).align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }

}
