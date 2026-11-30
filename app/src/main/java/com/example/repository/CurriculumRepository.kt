package com.example.repository

import com.example.data.model.Grade
import com.example.data.model.StableIdGenerator
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.dao.CurriculumAssetDao
import com.example.database.dao.LessonDao
import com.example.database.dao.PageDao
import com.example.database.dao.UnitDao
import com.example.database.entity.ContentVersionEntity
import com.example.database.entity.ExerciseEntity
import com.example.database.entity.IllustrationEntity
import com.example.database.entity.LessonEntity
import com.example.database.entity.PageEntity
import com.example.database.entity.UnitEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface CurriculumRepository {
  fun observeUnits(grade: Grade, subject: Subject): Flow<List<UnitEntity>>
  fun observeUnitById(unitId: Long): Flow<UnitEntity?>
  suspend fun saveUnit(unit: UnitEntity): Long
  suspend fun deleteUnit(unitId: Long)

  fun observeLessons(unitId: Long): Flow<List<LessonEntity>>
  suspend fun saveLesson(lesson: LessonEntity): Long
  suspend fun deleteLesson(lessonId: Long)

  fun observePage(bookId: Long, pageNumber: Int): Flow<PageEntity?>
  fun observePagesForBook(bookId: Long): Flow<List<PageEntity>>
  suspend fun savePageText(
    bookId: Long,
    pageNumber: Int,
    extractedText: String,
    summaryNote: String = "",
    unitId: Long? = null,
    lessonId: Long? = null,
  ): Long

  fun observeExercises(bookId: Long): Flow<List<ExerciseEntity>>
  fun observeIllustrations(bookId: Long): Flow<List<IllustrationEntity>>
  fun observeContentVersions(bookId: Long): Flow<List<ContentVersionEntity>>
}

class LocalCurriculumRepository(
  private val unitDao: UnitDao,
  private val lessonDao: LessonDao,
  private val pageDao: PageDao? = null,
  private val assetDao: CurriculumAssetDao? = null,
) : CurriculumRepository {
  override fun observeUnits(grade: Grade, subject: Subject): Flow<List<UnitEntity>> =
    unitDao.getUnitsByGradeAndSubject(grade.number, subject.id)

  override fun observeUnitById(unitId: Long): Flow<UnitEntity?> = unitDao.observeUnitById(unitId)

  override suspend fun saveUnit(unit: UnitEntity): Long =
    unitDao.insertUnit(
      unit.copy(
        stableId =
          unit.stableId.ifBlank {
            StableIdGenerator.unitId(unit.grade, unit.subject, unit.unitNumber)
          },
        verificationStatus = VerificationStatus.YELLOW,
      )
    )

  override suspend fun deleteUnit(unitId: Long) {
    lessonDao.deleteLessonsByUnitId(unitId)
    unitDao.deleteUnitById(unitId)
  }

  override fun observeLessons(unitId: Long): Flow<List<LessonEntity>> =
    lessonDao.getLessonsByUnit(unitId)

  override suspend fun saveLesson(lesson: LessonEntity): Long =
    lessonDao.insertLesson(
      lesson.copy(
        stableId =
          lesson.stableId.ifBlank {
            StableIdGenerator.lessonId(
              lesson.grade,
              lesson.subject,
              lesson.unitId,
              lesson.lessonNumber,
            )
          },
        verificationStatus = VerificationStatus.YELLOW,
      )
    )

  override suspend fun deleteLesson(lessonId: Long) {
    lessonDao.deleteLessonById(lessonId)
  }

  override fun observePage(bookId: Long, pageNumber: Int): Flow<PageEntity?> =
    pageDao?.observePage(bookId, pageNumber) ?: flowOf(null)

  override fun observePagesForBook(bookId: Long): Flow<List<PageEntity>> =
    pageDao?.observePagesForBook(bookId) ?: flowOf(emptyList())

  override suspend fun savePageText(
    bookId: Long,
    pageNumber: Int,
    extractedText: String,
    summaryNote: String,
    unitId: Long?,
    lessonId: Long?,
  ): Long {
    val dao = pageDao ?: return 0L
    val existing = dao.getPage(bookId, pageNumber)
    val entity =
      PageEntity(
        id = existing?.id ?: 0L,
        stableId = existing?.stableId ?: StableIdGenerator.pageId(bookId, pageNumber),
        bookId = bookId,
        unitId = unitId ?: existing?.unitId,
        lessonId = lessonId ?: existing?.lessonId,
        pageNumber = pageNumber,
        extractedText = extractedText.trim(),
        summaryNote = summaryNote.trim(),
      )
    return dao.upsertPage(entity)
  }

  override fun observeExercises(bookId: Long): Flow<List<ExerciseEntity>> =
    assetDao?.observeExercisesByBook(bookId) ?: flowOf(emptyList())

  override fun observeIllustrations(bookId: Long): Flow<List<IllustrationEntity>> =
    assetDao?.observeIllustrations(bookId) ?: flowOf(emptyList())

  override fun observeContentVersions(bookId: Long): Flow<List<ContentVersionEntity>> =
    assetDao?.observeContentVersions(bookId) ?: flowOf(emptyList())
}
