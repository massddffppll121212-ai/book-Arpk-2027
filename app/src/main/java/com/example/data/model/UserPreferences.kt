package com.example.data.model

data class UserPreferences(
  val selectedGrade: Int? = null,
  val lastLessonBookId: Long? = null,
  val darkModeEnabled: Boolean? = null,
  val arabicFontKey: String = ArabicFontOption.CAIRO.key,
  val englishFontKey: String = EnglishFontOption.PLUS_JAKARTA_SANS.key,
  val fontSizeScale: Float = FontSizeOption.NORMAL.scale,
  val tashkeelEnabled: Boolean = true,
  val colorPaletteKey: String = ColorPaletteOption.EMERALD.key,
)
