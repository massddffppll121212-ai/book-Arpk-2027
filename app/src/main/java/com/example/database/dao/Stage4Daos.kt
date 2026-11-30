package com.example.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.database.entity.AiModelConfigEntity
import com.example.database.entity.AiTutorMessageEntity
import com.example.database.entity.AudioRecordingEntity
import com.example.database.entity.ContentVersionEntity
import com.example.database.entity.ExerciseEntity
import com.example.database.entity.IllustrationEntity
import com.example.database.entity.PageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PageDao {
  @Query("SELECT * FROM pages WHERE bookId = :bookId ORDER BY pageNumber ASC")
  fun observePagesForBook(bookId: Long): Flow<List<PageEntity>>

  @Query("SELECT * FROM pages WHERE bookId = :bookId AND pageNumber = :pageNumber LIMIT 1")
  suspend fun getPage(bookId: Long, pageNumber: Int): PageEntity?

  @Query("SELECT * FROM pages WHERE bookId = :bookId AND pageNumber = :pageNumber LIMIT 1")
  fun observePage(bookId: Long, pageNumber: Int): Flow<PageEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPage(page: PageEntity): Long

  @Query("DELETE FROM pages WHERE bookId = :bookId")
  suspend fun deletePagesByBookId(bookId: Long)
}

@Dao
interface AudioRecordingDao {
  @Query(
    "SELECT * FROM audio_recordings WHERE grade = :grade AND subject = :subject ORDER BY addedDate DESC"
  )
  fun observeByGradeAndSubject(grade: Int, subject: String): Flow<List<AudioRecordingEntity>>

  @Query("SELECT * FROM audio_recordings WHERE grade = :grade ORDER BY addedDate DESC")
  fun observeByGrade(grade: Int): Flow<List<AudioRecordingEntity>>

  @Query("SELECT * FROM audio_recordings WHERE bookId = :bookId ORDER BY pageNumber ASC, addedDate DESC")
  fun observeByBookId(bookId: Long): Flow<List<AudioRecordingEntity>>

  @Query("SELECT * FROM audio_recordings WHERE lessonId = :lessonId ORDER BY addedDate DESC")
  fun observeByLessonId(lessonId: Long): Flow<List<AudioRecordingEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRecording(recording: AudioRecordingEntity): Long

  @Query("DELETE FROM audio_recordings WHERE id = :id")
  suspend fun deleteRecordingById(id: Long)
}

@Dao
interface CurriculumAssetDao {
  @Query("SELECT * FROM illustrations WHERE bookId = :bookId ORDER BY pageNumber ASC")
  fun observeIllustrations(bookId: Long): Flow<List<IllustrationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertIllustration(item: IllustrationEntity): Long

  @Query("SELECT * FROM exercises WHERE bookId = :bookId ORDER BY pageNumber ASC, id ASC")
  fun observeExercisesByBook(bookId: Long): Flow<List<ExerciseEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertExercise(item: ExerciseEntity): Long

  @Query("SELECT * FROM content_versions WHERE bookId = :bookId ORDER BY createdAt DESC")
  fun observeContentVersions(bookId: Long): Flow<List<ContentVersionEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertContentVersion(item: ContentVersionEntity): Long

  @Query("SELECT * FROM ai_models ORDER BY id ASC")
  fun observeAiModels(): Flow<List<AiModelConfigEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAiModel(item: AiModelConfigEntity): Long
}

@Dao
interface AiTutorMessageDao {
  @Query(
    "SELECT * FROM ai_tutor_messages WHERE grade = :grade AND subject = :subject ORDER BY createdAt ASC, id ASC"
  )
  fun observeMessages(grade: Int, subject: String): Flow<List<AiTutorMessageEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMessage(message: AiTutorMessageEntity): Long

  @Query("DELETE FROM ai_tutor_messages WHERE grade = :grade AND subject = :subject")
  suspend fun clearConversation(grade: Int, subject: String)
}
