package com.ilsecondodasinistra.discography.core.ui.charts

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import com.ilsecondodasinistra.discography.core.model.Nationality

/** [count] slice colours: [base] with its hue turned evenly around the wheel. */
fun pieColors(base: Color, count: Int): List<Color> =
    List(count) { i -> if (i == 0) base else base.turnedHue(360f * i / count) }

/** Italians and foreigners keep the same colour in every chart; the undecidable ones are muted. */
fun nationalityColor(nationality: Nationality, scheme: ColorScheme): Color = when (nationality) {
    Nationality.Italian -> scheme.primary
    Nationality.Foreign -> scheme.tertiary
    Nationality.Mixed -> scheme.secondary
    Nationality.Unknown -> scheme.outlineVariant
}
