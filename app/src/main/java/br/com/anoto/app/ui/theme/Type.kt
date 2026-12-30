package br.com.anoto.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import br.com.anoto.app.R

/** Um único arquivo de fonte atende todos os pesos. */
@OptIn(ExperimentalTextApi::class)
private fun manrope(peso: FontWeight) = Font(
    resId = R.font.manrope,
    weight = peso,
    variationSettings = FontVariation.Settings(FontVariation.weight(peso.weight))
)

private val Manrope = FontFamily(
    manrope(FontWeight.Medium),
    manrope(FontWeight.SemiBold),
    manrope(FontWeight.Bold),
    manrope(FontWeight.ExtraBold)
)

private fun TextStyle.comManrope() = copy(fontFamily = Manrope)

val Letras = Typography().run {
    copy(
        displayLarge = displayLarge.comManrope(),
        displayMedium = displayMedium.comManrope(),
        displaySmall = displaySmall.comManrope(),
        headlineLarge = headlineLarge.comManrope(),
        headlineMedium = headlineMedium.comManrope(),
        headlineSmall = headlineSmall.comManrope(),
        titleLarge = titleLarge.comManrope(),
        titleMedium = titleMedium.comManrope(),
        titleSmall = titleSmall.comManrope(),
        bodyLarge = bodyLarge.comManrope(),
        bodyMedium = bodyMedium.comManrope(),
        bodySmall = bodySmall.comManrope(),
        labelLarge = labelLarge.comManrope(),
        labelMedium = labelMedium.comManrope(),
        labelSmall = labelSmall.comManrope()
    )
}
