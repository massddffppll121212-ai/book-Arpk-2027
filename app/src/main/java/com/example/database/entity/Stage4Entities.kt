package com.example.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.VerificationStatus

@Entity(tableName = "pages")
data class PageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val stableId: String,
  val bookId: Long,
  val unitId: Long? = null,
  val lessonId: Long? = null,
  val pageNumber: Int,
  val extractedText: String = "",
  val summaryNote: String = "",
  val contentVersion: String = "1.0",
)

@Entity(tableName = "audio_recordings")
data class AudioRecordingEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val stableId: String,
  val bookId: Long? = null,
  val unitId: Long? = null,
  val lessonId: Long? = null,
  val pageNumber: Int? = null,
  val grade: Int,
  val subject: String,
  val title: String,
  val scopeType: String = "LESSON", // LESSON, PARAGRAPH, WORD_SENTENCE
  val sourceType: String = "HUMAN_ORIGINAL", // HUMAN_ORIGINAL, DEVICE_TTS
  val localFilePath: String = "",
  val transcriptSegment: String = "",
  val durationMs: Long = 0L,
  val isOfflineCached: Boolean = true,
  val verificationStatus: VerificationStatus = VerificationStatus.YELLOW,
  val addedDate: Long = System.currentTimeMillis(),
)

@Entity(tableName = "illustrations")
data class IllustrationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val stableId: String,
  val bookId: Long,
  val lessonId: Long? = null,
  val pageNumber: Int,
  val caption: String,
  val localImagePath: String = "",
  val verificationStatus: VerificationStatus = VerificationStatus.YELLOW,
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val stableId: String,
  val bookId: Long? = null,
  val unitId: Long? = null,
  val lessonId: Long? = null,
  val pageNumber: Int? = null,
  val questionText: String,
  val exerciseType: String = "TEXT",
  val sourceRef: String = "",
  val verificationStatus: VerificationStatus = VerificationStatus.YELLOW,
)

@Entity(tableName = "content_versions")
data class ContentVersionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val stableId: String,
  val bookId: Long,
  val versionLabel: String,
  val sha256: String,
  val sourceDescription: String,
  val verificationStatus: VerificationStatus = VerificationStatus.YELLOW,
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "ai_models")
data class AiModelConfigEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val stableId: String,
  val modelKey: String,
  val displayName: String,
  val purpose: String,
  val isActive: Boolean = false,
  val requiresCloudConsent: Boolean = true,
)

@Entity(tableName = "ai_tutor_messages")
data class AiTutorMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val stableId: String,
  val grade: Int,
  val subject: String,
  val lessonId: Long? = null,
  val mode: String, // SCHOOL_EXPLANATION, INTERACTIVE
  val role: String, // USER, ASSISTANT
  val text: String,
  val isPlaceholder: Boolean = true,
  val createdAt: Long = System.currentTimeMillis(),
)
