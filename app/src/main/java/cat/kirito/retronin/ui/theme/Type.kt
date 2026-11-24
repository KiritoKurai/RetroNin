package cat.kirito.retronin.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import cat.kirito.retronin.R

/** Exo 2 (font variable, llicència OFL): la tipografia de tota l'app i de les skins. */
@OptIn(ExperimentalTextApi::class)
private fun exo(weight: Int) = Font(
    R.font.exo2,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Exo2 = FontFamily(
    exo(300), exo(400), exo(500), exo(600), exo(700), exo(800), exo(900),
)

/** Press Start 2P (OFL): lletra de píxel per als títols i etiquetes d'estil arcade. */
val Pixel = FontFamily(Font(R.font.press_start))

/** Estil de les etiquetes arcade (títols de secció, insígnies...). */
fun pixelStyle(size: Float, spacing: Float = 1.5f) = TextStyle(
    fontFamily = Pixel, fontSize = androidx.compose.ui.unit.TextUnit(size, androidx.compose.ui.unit.TextUnitType.Sp),
    letterSpacing = androidx.compose.ui.unit.TextUnit(spacing, androidx.compose.ui.unit.TextUnitType.Sp),
    lineHeight = androidx.compose.ui.unit.TextUnit(size * 1.5f, androidx.compose.ui.unit.TextUnitType.Sp),
)

private val base = Typography()

val AppTypography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Exo2),
    displayMedium = base.displayMedium.copy(fontFamily = Exo2),
    displaySmall = base.displaySmall.copy(fontFamily = Exo2),
    headlineLarge = base.headlineLarge.copy(fontFamily = Exo2, fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontFamily = Exo2, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = Exo2, fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontFamily = Exo2, fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontFamily = Exo2, fontWeight = FontWeight.Medium),
    titleSmall = base.titleSmall.copy(fontFamily = Exo2),
    bodyLarge = base.bodyLarge.copy(fontFamily = Exo2),
    bodyMedium = base.bodyMedium.copy(fontFamily = Exo2),
    bodySmall = base.bodySmall.copy(fontFamily = Exo2),
    labelLarge = base.labelLarge.copy(fontFamily = Exo2, fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontFamily = Exo2),
    labelSmall = base.labelSmall.copy(fontFamily = Exo2),
)

/** Estil base per al text dibuixat damunt les skins. */
fun skinText(weight: FontWeight = FontWeight.Light) = TextStyle(fontFamily = Exo2, fontWeight = weight)
