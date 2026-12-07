package br.renan.renanwake.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val WakeTypography = Typography(
    displayLarge = TextStyle(FontFamily.Default, FontWeight.Bold, fontSize = 96.sp, lineHeight = 104.sp),
    displayMedium = TextStyle(FontFamily.Default, FontWeight.Bold, fontSize = 56.sp, lineHeight = 64.sp),
    headlineMedium = TextStyle(FontFamily.Default, FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.sp),
    titleLarge = TextStyle(FontFamily.Default, FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(FontFamily.Default, FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(FontFamily.Default, FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(FontFamily.Default, FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(FontFamily.Default, FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(FontFamily.Default, FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp),
)
