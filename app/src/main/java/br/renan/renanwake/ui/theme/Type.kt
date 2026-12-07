package br.renan.renanwake.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import br.renan.renanwake.R

// Nunito variável (OFL, ver licenses/Nunito-OFL.txt): um arquivo só para todos os pesos.
@OptIn(ExperimentalTextApi::class)
private fun nunito(weight: Int) = Font(
    resId = R.font.nunito,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Nunito = FontFamily(nunito(600), nunito(700), nunito(800), nunito(900))

private fun style(weight: Int, size: Int, line: Int) = TextStyle(
    fontFamily = Nunito,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
)

val WakeTypography = Typography(
    displayLarge = style(900, 96, 100),
    displayMedium = style(900, 52, 56),
    displaySmall = style(900, 40, 44),
    headlineMedium = style(900, 28, 34),
    headlineSmall = style(800, 24, 30),
    titleLarge = style(800, 20, 26),
    titleMedium = style(800, 16, 22),
    titleSmall = style(800, 14, 20),
    bodyLarge = style(700, 16, 24),
    bodyMedium = style(700, 14, 20),
    bodySmall = style(700, 12, 16),
    labelLarge = style(800, 15, 20),
    labelMedium = style(800, 12, 16),
    labelSmall = style(700, 11, 16),
)
