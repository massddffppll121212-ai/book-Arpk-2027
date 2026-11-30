package com.example.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.database.entity.LessonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LessonDao {
  @Query("SELECT * FROM lessons WHERE unitId = :unitId ORDER BY lessonNumber ASC, id ASC")
  fun getLessonsByUnit(unitId: Long): Flow<List<LessonEntity>>

  @Query("SELECT * FROM lessons WHERE stableId = :stableId LIMIT 1")
  suspend fun getLessonByStableId(stableId: String): LessonEntity?

  @Query(
    """
    UPDATE lessons SET bookId = :bookId
    WHERE grade = :grade AND subject = :subject
      AND (:part = '' OR :part = 'غير محدد' OR part = :part OR part = '')
      AND (bookId IS NULL OR bookId NOT IN (SELECT id FROM books))
    """
  )
  suspend fun linkBookIdToUnlinkedLessons(grade: Int, subject: String, part: String, bookId: Long)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertLesson(lesson: LessonEntity): Long

  @Query("DELETE FROM lessons WHERE id = :lessonId")
  suspend fun deleteLessonById(lessonId: Long)

  @Query("DELETE FROM lessons WHERE unitId = :unitId")
  suspend fun deleteLessonsByUnitId(unitId: Long)
}
