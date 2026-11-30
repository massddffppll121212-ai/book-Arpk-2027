package com.example.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.VerificationStatus

@Entity(tableName = "lessons")
data class LessonEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val unitId: Long,
  val bookId: Long? = null,
  val grade: Int,
  val subject: String,
  val lessonNumber: Int,
  val title: String,
  val startPage: Int = 1,
  val endPage: Int = 1,
  val verificationStatus: VerificationStatus = VerificationStatus.YELLOW,
  val stableId: String = "",
  val contentVersion: String = "1.0",
  val printedStartPage: Int = 0,
  val printedEndPage: Int = 0,
  val isPageMappingConfirmed: Boolean = true,
  val part: String = "الجزء الأول",
)
