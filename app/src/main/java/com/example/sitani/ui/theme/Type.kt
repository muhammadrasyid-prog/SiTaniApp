package com.example.sitani.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.sitani.R

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold)
)

/* ========================================
   TYPOGRAPHY - HEADINGS (H1 - H8)
   ======================================== */
val TypographyH1 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 82.sp,
    lineHeight = 123.sp
)

val TypographyH2 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 62.sp,
    lineHeight = 102.sp
)

val TypographyH3 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 56.sp,
    lineHeight = 84.sp
)

val TypographyH4 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 46.sp,
    lineHeight = 69.sp
)

val TypographyH5 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 38.sp,
    lineHeight = 57.sp
)

val TypographyH6 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 32.sp,
    lineHeight = 48.sp
)

val TypographyH7 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 26.sp,
    lineHeight = 39.sp
)

val TypographyH8 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    lineHeight = 33.sp
)

/* ========================================
   TYPOGRAPHY - BODY (B1 - B5)
   ======================================== */
val TypographyB1 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Normal,
    fontSize = 18.sp,
    lineHeight = 27.sp
)

val TypographyB2 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp
)

val TypographyB3 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 21.sp
)

val TypographyB4 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 18.sp
)

val TypographyB5 = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Normal,
    fontSize = 10.sp,
    lineHeight = 15.sp
)

/* ========================================
   MATERIAL 3 TYPOGRAPHY MAPPING
   ======================================== */
val SitaniTypography = Typography(
    displayLarge = TypographyH1,
    displayMedium = TypographyH2,
    displaySmall = TypographyH3,
    headlineLarge = TypographyH4,
    headlineMedium = TypographyH5,
    headlineSmall = TypographyH6,
    titleLarge = TypographyH7,
    titleMedium = TypographyH8,
    titleSmall = TypographyB1.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = TypographyB2,
    bodyMedium = TypographyB3,
    bodySmall = TypographyB4,
    labelLarge = TypographyB3.copy(fontWeight = FontWeight.Medium),
    labelMedium = TypographyB4.copy(fontWeight = FontWeight.Medium),
    labelSmall = TypographyB5
)
