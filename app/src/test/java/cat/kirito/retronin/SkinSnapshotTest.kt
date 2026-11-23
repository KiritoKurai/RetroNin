package cat.kirito.retronin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
        listOf("blanca", "negra", "robi").forEach { id ->
            paparazzi.snapshot(name = "landscape_$id") {
                SkinMockup(Skins.byId(id), Modifier.fillMaxWidth(), landscape = true)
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
