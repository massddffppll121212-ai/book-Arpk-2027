package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ArabicFontOption
import com.example.data.model.EnglishFontOption

val CairoFontFamily = FontFamily(Font(R.font.cairo, FontWeight.Normal))
val TajawalFontFamily = FontFamily(Font(R.font.tajawal, FontWeight.Normal))
val AmiriFontFamily = FontFamily(Font(R.font.amiri, FontWeight.Normal))

val PlusJakartaSansFontFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val NunitoFontFamily = FontFamily(Font(R.font.nunito, FontWeight.Normal))
val PoppinsFontFamily = FontFamily(Font(R.font.poppins, FontWeight.Normal))

fun arabicFontFamilyFor(option: ArabicFontOption): FontFamily =
  when (option) {
    ArabicFontOption.CAIRO -> CairoFontFamily
    ArabicFontOption.TAJAWAL -> TajawalFontFamily
    ArabicFontOption.AMIRI -> AmiriFontFamily
  }

fun englishFontFamilyFor(option: EnglishFontOption): FontFamily =
  when (option) {
    EnglishFontOption.PLUS_JAKARTA_SANS -> PlusJakartaSansFontFamily
    EnglishFontOption.NUNITO -> NunitoFontFamily
    EnglishFontOption.POPPINS -> PoppinsFontFamily
  }

fun buildAppTypography(
  arabicFont: ArabicFontOption,
  fontScale: Float,
): Typography {
  val family = arabicFontFamilyFor(arabicFont)
  val scale = fontScale.coerceIn(0.8f, 1.45f)
  return Typography(
    displayLarge =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = (34f * scale).sp,
        lineHeight = (44f * scale).sp,
      ),
    headlineLarge =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = (26f * scale).sp,
        lineHeight = (36f * scale).sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = (22f * scale).sp,
        lineHeight = (30f * scale).sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Bold,
        fontSize = (20f * scale).sp,
        lineHeight = (28f * scale).sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = (17f * scale).sp,
        lineHeight = (24f * scale).sp,
      ),
    titleSmall =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = (15f * scale).sp,
        lineHeight = (22f * scale).sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = (16f * scale).sp,
        lineHeight = (24f * scale).sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scale).sp,
        lineHeight = (21f * scale).sp,
      ),
    bodySmall =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scale).sp,
        lineHeight = (18f * scale).sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scale).sp,
        lineHeight = (20f * scale).sp,
      ),
    labelMedium =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scale).sp,
        lineHeight = (16f * scale).sp,
      ),
    labelSmall =
      TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scale).sp,
        lineHeight = (15f * scale).sp,
      ),
  )
}
