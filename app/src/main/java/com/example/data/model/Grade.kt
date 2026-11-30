package com.example.data.model

enum class Grade(
  val number: Int,
  val displayName: String,
  val shortLabel: String,
) {
  GRADE_1(1, "الصف الأول الأساسي", "الأول"),
  GRADE_2(2, "الصف الثاني الأساسي", "الثاني"),
  GRADE_3(3, "الصف الثالث الأساسي", "الثالث"),
  GRADE_4(4, "الصف الرابع الأساسي", "الرابع"),
  GRADE_5(5, "الصف الخامس الأساسي", "الخامس"),
  GRADE_6(6, "الصف السادس الأساسي", "السادس");

  companion object {
    fun fromNumber(number: Int?): Grade? = entries.firstOrNull { it.number == number }
  }
}
