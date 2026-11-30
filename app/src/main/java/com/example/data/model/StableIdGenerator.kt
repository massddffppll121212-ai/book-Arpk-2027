package com.example.data.model

import java.util.UUID

object StableIdGenerator {
  fun bookId(grade: Int, subject: String, sha256: String): String {
    val suffix = sha256.take(12).ifBlank { UUID.randomUUID().toString().replace("-", "").take(12) }
    return "book_g${grade}_${subject}_$suffix"
  }

  fun unitId(grade: Int, subject: String, unitNumber: Int): String {
    val rand = UUID.randomUUID().toString().replace("-", "").take(8)
    return "unit_g${grade}_${subject}_u${unitNumber}_$rand"
  }

  fun lessonId(grade: Int, subject: String, unitId: Long, lessonNumber: Int): String {
    val rand = UUID.randomUUID().toString().replace("-", "").take(8)
    return "lesson_g${grade}_${subject}_u${unitId}_l${lessonNumber}_$rand"
  }

  fun pageId(bookId: Long, pageNumber: Int): String = "page_b${bookId}_p$pageNumber"

  fun audioId(grade: Int, subject: String): String {
    val rand = UUID.randomUUID().toString().replace("-", "").take(10)
    return "audio_g${grade}_${subject}_$rand"
  }

  fun versionId(bookId: Long, sha256: String): String {
    val suffix = sha256.take(8).ifBlank { UUID.randomUUID().toString().replace("-", "").take(8) }
    return "ver_b${bookId}_$suffix"
  }

  fun genericId(prefix: String): String {
    val rand = UUID.randomUUID().toString().replace("-", "").take(10)
    return "${prefix}_$rand"
  }
}
