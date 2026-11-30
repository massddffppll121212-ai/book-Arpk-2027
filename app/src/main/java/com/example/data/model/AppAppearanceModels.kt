package com.example.data.model

enum class ArabicFontOption(
  val key: String,
  val displayName: String,
) {
  CAIRO("cairo", "القاهرة (Cairo)"),
  TAJAWAL("tajawal", "تجوال (Tajawal)"),
  AMIRI("amiri", "أميري (Amiri)");

  companion object {
    fun fromKey(key: String?): ArabicFontOption =
      entries.firstOrNull { it.key == key } ?: CAIRO
  }
}

enum class EnglishFontOption(
  val key: String,
  val displayName: String,
) {
  PLUS_JAKARTA_SANS("plus_jakarta_sans", "Plus Jakarta Sans"),
  NUNITO("nunito", "Nunito"),
  POPPINS("poppins", "Poppins");

  companion object {
    fun fromKey(key: String?): EnglishFontOption =
      entries.firstOrNull { it.key == key } ?: PLUS_JAKARTA_SANS
  }
}

enum class FontSizeOption(
  val scale: Float,
  val displayName: String,
) {
  SMALL(0.88f, "صغير"),
  NORMAL(1.0f, "عادي"),
  LARGE(1.15f, "كبير"),
  EXTRA_LARGE(1.30f, "كبير جداً");

  companion object {
    fun fromScale(scale: Float?): FontSizeOption =
      entries.minByOrNull { kotlin.math.abs(it.scale - (scale ?: 1.0f)) } ?: NORMAL
  }
}

enum class ColorPaletteOption(
  val key: String,
  val displayName: String,
  val description: String,
) {
  EMERALD("emerald", "الزمردي", "ألوان هادئة مريحة للعين"),
  OLIVE("olive", "الزيتوني", "درجات زيتونية دافئة وطبيعية"),
  PHOSPHOR("phosphor", "الفسفوري", "ألوان حيوية عالية الوضوح للأطفال"),
  WARM_GOLD("warm_gold", "العنبر الدافئ", "درجات ذهبية وترابية مشرقة");

  companion object {
    fun fromKey(key: String?): ColorPaletteOption =
      entries.firstOrNull { it.key == key } ?: EMERALD
  }
}
