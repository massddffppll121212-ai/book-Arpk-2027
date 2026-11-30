package com.example.data.model

object TashkeelHelper {
  private val ARABIC_DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

  fun formatArabic(text: String, tashkeelEnabled: Boolean): String =
    if (tashkeelEnabled) text else stripDiacritics(text)

  fun stripDiacritics(text: String): String = ARABIC_DIACRITICS_REGEX.replace(text, "")
}
