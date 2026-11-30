package com.example.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.entity.BookEntity
import com.example.database.entity.LessonEntity
import com.example.database.entity.UnitEntity
import com.example.repository.BookRepository
import com.example.repository.CurriculumRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UnitLessonsUiState(
  val unit: UnitEntity? = null,
  val lessons: List<LessonEntity> = emptyList(),
  val availableBooks: List<BookEntity> = emptyList(),
)

class UnitLessonsViewModel(
  private val unitId: Long,
  private val curriculumRepository: CurriculumRepository,
  private val bookRepository: BookRepository,
) : ViewModel() {

  @OptIn(ExperimentalCoroutinesApi::class)
  val uiState: StateFlow<UnitLessonsUiState> =
    curriculumRepository
      .observeUnitById(unitId)
      .flatMapLatest { unit ->
        if (unit == null) {
          flowOf(UnitLessonsUiState())
        } else {
          val grade = Grade.fromNumber(unit.grade) ?: Grade.GRADE_1
          val subject = Subject.fromId(unit.subject) ?: Subject.ARABIC
          combine(
            curriculumRepository.observeLessons(unitId),
            bookRepository.observeBooksByGradeAndSubject(grade, subject),
          ) { lessons, books ->
            UnitLessonsUiState(
              unit = unit,
              lessons = lessons,
              availableBooks = books,
            )
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UnitLessonsUiState(),
      )

  fun addLesson(
    lessonNumber: Int,
    title: String,
    bookId: Long?,
    startPage: Int,
    endPage: Int,
  ) {
    val unit = uiState.value.unit ?: return
    if (title.isBlank()) return
    val safeStart = startPage.coerceAtLeast(1)
    val safeEnd = endPage.coerceAtLeast(safeStart)
    viewModelScope.launch {
      curriculumRepository.saveLesson(
        LessonEntity(
          unitId = unit.id,
          bookId = bookId ?: unit.bookId,
          grade = unit.grade,
          subject = unit.subject,
          lessonNumber = lessonNumber.coerceAtLeast(1),
          title = title.trim(),
          startPage = safeStart,
          endPage = safeEnd,
          verificationStatus = VerificationStatus.YELLOW,
        )
      )
    }
  }

  fun deleteLesson(lessonId: Long) {
    viewModelScope.launch { curriculumRepository.deleteLesson(lessonId) }
  }

  class Factory(
    private val unitId: Long,
    private val curriculumRepository: CurriculumRepository,
    private val bookRepository: BookRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      UnitLessonsViewModel(unitId, curriculumRepository, bookRepository) as T
  }
}
