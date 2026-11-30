package com.example.data.model

enum class Subject(
  val id: String,
  val displayName: String,
  val subtitle: String,
) {
  QURAN("quran", "قرآن كريم", "التلاوة والحفظ والتجويد"),
  ISLAMIC("islamic", "التربية الإسلامية", "العقيدة والفقه والسيرة"),
  ARABIC("arabic", "اللغة العربية", "القراءة والنحو والإملاء"),
  MATH("math", "الرياضيات", "الحساب والهندسة والقياس"),
  SCIENCE("science", "العلوم", "الطبيعة والأحياء والبيئة"),
  SOCIAL("social", "الاجتماعيات", "التاريخ والجغرافيا والوطنية"),
  ENGLISH("english", "اللغة الإنجليزية", "القراءة والمفردات والقواعد");

  companion object {
    fun fromId(id: String?): Subject? = entries.firstOrNull { it.id == id }
    fun fromDisplayName(name: String?): Subject? = entries.firstOrNull { it.displayName == name }
  }
}
