package com.example.data.model

enum class VerificationStatus(
  val arabicLabel: String,
  val description: String,
) {
  GREEN(
    arabicLabel = "موثق رسمياً",
    description = "الملف سليم ويفتح عبر قارئ PDF مع إثبات المصدر الرسمي",
  ),
  YELLOW(
    arabicLabel = "يحتاج مراجعة",
    description = "الحالة الافتراضية للكتاب المضاف محلياً؛ الملف سليم ويفتح عبر قارئ PDF ويحتاج مراجعة المصدر الرسمي",
  ),
  RED(
    arabicLabel = "غير صالح",
    description = "تعذّر فتح الملف عبر قارئ PDF أو أن الملف غير صالح",
  );

  companion object {
    fun fromName(value: String?): VerificationStatus =
      entries.firstOrNull { it.name == value } ?: YELLOW
  }
}
