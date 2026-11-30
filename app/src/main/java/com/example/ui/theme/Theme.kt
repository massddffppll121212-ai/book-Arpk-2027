package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.ArabicFontOption
import com.example.data.model.ColorPaletteOption
import com.example.data.model.EnglishFontOption
import com.example.data.model.TashkeelHelper

val LocalEnglishFontFamily = staticCompositionLocalOf<FontFamily> { PlusJakartaSansFontFamily }
val LocalTashkeelEnabled = staticCompositionLocalOf { true }
val LocalFontScale = staticCompositionLocalOf { 1.0f }

@Composable
fun tashkeelText(textWithDiacritics: String): String =
  TashkeelHelper.formatArabic(textWithDiacritics, LocalTashkeelEnabled.current)

@Composable
fun YemenCurriculaTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  colorPalette: ColorPaletteOption = ColorPaletteOption.EMERALD,
  arabicFont: ArabicFontOption = ArabicFontOption.CAIRO,
  englishFont: EnglishFontOption = EnglishFontOption.PLUS_JAKARTA_SANS,
  fontSizeScale: Float = 1.0f,
  tashkeelEnabled: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = colorSchemeFor(colorPalette, darkTheme)
  val typography = buildAppTypography(arabicFont = arabicFont, fontScale = fontSizeScale)
  val englishFontFamily = englishFontFamilyFor(englishFont)

  CompositionLocalProvider(
    LocalLayoutDirection provides LayoutDirection.Rtl,
    LocalEnglishFontFamily provides englishFontFamily,
    LocalTashkeelEnabled provides tashkeelEnabled,
    LocalFontScale provides fontSizeScale,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      content = content,
    )
  }
}
