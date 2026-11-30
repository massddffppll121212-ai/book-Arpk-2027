package com.example.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.Grade
import com.example.data.model.StableIdGenerator
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.dao.AudioRecordingDao
import com.example.database.entity.AudioRecordingEntity
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface AudioRepository {
  fun observeByGrade(grade: Grade): Flow<List<AudioRecordingEntity>>
  fun observeByGradeAndSubject(grade: Grade, subject: Subject): Flow<List<AudioRecordingEntity>>
  fun observeByBookId(bookId: Long): Flow<List<AudioRecordingEntity>>
  suspend fun importHumanAudioRecording(
    uri: Uri,
    grade: Grade,
    subject: Subject,
    title: String,
    scopeType: String,
    transcriptSegment: String,
    bookId: Long? = null,
    unitId: Long? = null,
    lessonId: Long? = null,
    pageNumber: Int? = null,
  ): Result<AudioRecordingEntity>

  suspend fun deleteRecording(recording: AudioRecordingEntity)
}

class LocalAudioRepository(
  private val context: Context,
  private val audioRecordingDao: AudioRecordingDao,
) : AudioRepository {

  private val audioDirectory: File
    get() = File(context.filesDir, "audio").apply { if (!exists()) mkdirs() }

  override fun observeByGrade(grade: Grade): Flow<List<AudioRecordingEntity>> =
    audioRecordingDao.observeByGrade(grade.number)

  override fun observeByGradeAndSubject(
    grade: Grade,
    subject: Subject,
  ): Flow<List<AudioRecordingEntity>> =
    audioRecordingDao.observeByGradeAndSubject(grade.number, subject.id)

  override fun observeByBookId(bookId: Long): Flow<List<AudioRecordingEntity>> =
    audioRecordingDao.observeByBookId(bookId)

  override suspend fun importHumanAudioRecording(
    uri: Uri,
    grade: Grade,
    subject: Subject,
    title: String,
    scopeType: String,
    transcriptSegment: String,
    bookId: Long?,
    unitId: Long?,
    lessonId: Long?,
    pageNumber: Int?,
  ): Result<AudioRecordingEntity> =
    withContext(Dispatchers.IO) {
      try {
        val originalName = resolveDisplayName(uri) ?: "recording.mp3"
        val ext = originalName.substringAfterLast('.', "m4a").take(6)
        val destFile = File(audioDirectory, "audio_${UUID.randomUUID()}.$ext")
        val inputStream =
          context.contentResolver.openInputStream(uri)
            ?: return@withContext Result.failure(
              IllegalStateException("تعذّر فتح الملف الصوتي المختار من الجهاز")
            )
        inputStream.use { input ->
          FileOutputStream(destFile).use { output -> input.copyTo(output) }
        }
        if (!destFile.exists() || destFile.length() == 0L) {
          destFile.delete()
          return@withContext Result.failure(IllegalArgumentException("الملف الصوتي فارغ أو تالف"))
        }

        val entity =
          AudioRecordingEntity(
            stableId = StableIdGenerator.audioId(grade.number, subject.id),
            bookId = bookId,
            unitId = unitId,
            lessonId = lessonId,
            pageNumber = pageNumber,
            grade = grade.number,
            subject = subject.id,
            title = title.trim().ifBlank { originalName.substringBeforeLast('.') },
            scopeType = scopeType,
            sourceType = "HUMAN_ORIGINAL",
            localFilePath = destFile.absolutePath,
            transcriptSegment = transcriptSegment.trim(),
            durationMs = 0L,
            isOfflineCached = true,
            verificationStatus = VerificationStatus.YELLOW,
          )
        val id = audioRecordingDao.insertRecording(entity)
        Result.success(entity.copy(id = id))
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  override suspend fun deleteRecording(recording: AudioRecordingEntity) {
    withContext(Dispatchers.IO) {
      if (recording.localFilePath.isNotBlank()) {
        val file = File(recording.localFilePath)
        if (file.exists()) {
          file.delete()
        }
      }
      audioRecordingDao.deleteRecordingById(recording.id)
    }
  }

  private fun resolveDisplayName(uri: Uri): String? {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
      val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      if (idx >= 0 && cursor.moveToFirst()) {
        return cursor.getString(idx)
      }
    }
    return uri.lastPathSegment
  }
}
