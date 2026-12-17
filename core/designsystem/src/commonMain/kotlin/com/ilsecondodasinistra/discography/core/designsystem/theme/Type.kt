package com.ilsecondodasinistra.discography.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.Font
import com.ilsecondodasinistra.discography.core.designsystem.generated.resources.Res
import com.ilsecondodasinistra.discography.core.designsystem.generated.resources.fraunces

/** Fraunces: a soft, "old style" variable serif that recalls vintage record sleeves. */
@Composable
private fun fraunces(weight: FontWeight, opticalSize: Float) = Font(
    Res.font.fraunces,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight.weight),
        FontVariation.Setting("opsz", opticalSize),
        FontVariation.Setting("SOFT", 100f),
    ),
)

@Composable
private fun frauncesDisplay() = FontFamily(
    fraunces(FontWeight.Normal, 144f),
    fraunces(FontWeight.SemiBold, 144f),
    fraunces(FontWeight.Bold, 144f),
)

@Composable
private fun frauncesText() = FontFamily(
    fraunces(FontWeight.Normal, 24f),
    fraunces(FontWeight.Medium, 24f),
    fraunces(FontWeight.SemiBold, 24f),
)

private val base = Typography()

/** The font files are resources, read inside the composition: the typography is built (and remembered) there. */
@Composable
fun rememberDiscographyTypography(): Typography {
    val display = frauncesDisplay()
    val text = frauncesText()
    return remember(display, text) {
        Typography(
            displayLarge = base.displayLarge.copy(fontFamily = display, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.02).em),
            displayMedium = base.displayMedium.copy(fontFamily = display, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.02).em),
            displaySmall = base.displaySmall.copy(fontFamily = display, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em),
            headlineLarge = base.headlineLarge.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
            headlineMedium = base.headlineMedium.copy(fontFamily = display, fontWeight = FontWeight.SemiBold),
            headlineSmall = base.headlineSmall.copy(fontFamily = text, fontWeight = FontWeight.SemiBold),
            titleLarge = base.titleLarge.copy(fontFamily = text, fontWeight = FontWeight.SemiBold),
            titleMedium = base.titleMedium.copy(fontFamily = text, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
            titleSmall = base.titleSmall,
            bodyLarge = base.bodyLarge,
            bodyMedium = base.bodyMedium,
            bodySmall = base.bodySmall,
            labelLarge = base.labelLarge,
            labelMedium = base.labelMedium,
            labelSmall = base.labelSmall.copy(letterSpacing = 0.08.em),
        )
    }
}

/** Small caps-like overline used for section headers ("TRACKLIST", "FORMAZIONE"). */
val OverlineStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.18.em)
