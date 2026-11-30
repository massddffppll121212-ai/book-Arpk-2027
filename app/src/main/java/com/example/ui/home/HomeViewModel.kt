package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.database.entity.BookEntity
import com.example.repository.BookRepository
import com.example.repository.PreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class SubjectSummary(
  val subject: Subject,
  val bookCount: Int,
)

data class HomeUiState(
  val currentGrade: Grade = Grade.GRADE_1,
  val totalBooksInGrade: Int = 0,
  val coveredSubjectsCount: Int = 0,
  val readingProgressPercent: Int = 0,
  val lastLessonBook: BookEntity? = null,
  val subjectSummaries: List<SubjectSummary> =
    Subject.entries.map { SubjectSummary(it, 0) },
)

class HomeViewModel(
  private val preferencesRepository: PreferencesRepository,
  private val bookRepository: BookRepository,
) : ViewModel() {

  @OptIn(ExperimentalCoroutinesApi::class)
  val uiState: StateFlow<HomeUiState> =
    preferencesRepository.userPreferences
      .flatMapLatest { prefs ->
        val grade = Grade.fromNumber(prefs.selectedGrade) ?: Grade.GRADE_1
        val booksFlow = bookRepository.observeBooksByGrade(grade)
        val lastBookFlow =
          if (prefs.lastLessonBookId != null) {
            bookRepository.observeBookById(prefs.lastLessonBookId)
          } else {
            flowOf(null)
          }

        combine(booksFlow, lastBookFlow) { books, lastBook ->
          val groupedBySubject = books.groupBy { it.subject }
          val summaries =
            Subject.entries.map { subject ->
              SubjectSummary(
                subject = subject,
                bookCount = groupedBySubject[subject.id]?.size ?: 0,
              )
            }

          val coveredSubjects = summaries.count { it.bookCount > 0 }
          val readingProgress = calculateReadingProgressPercent(books)

          HomeUiState(
            currentGrade = grade,
            totalBooksInGrade = books.size,
            coveredSubjectsCount = coveredSubjects,
            readingProgressPercent = readingProgress,
            lastLessonBook = lastBook,
            subjectSummaries = summaries,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
      )

  private fun calculateReadingProgressPercent(books: List<BookEntity>): Int {
    val booksWithPages = books.filter { it.totalPages > 0 }
    if (booksWithPages.isEmpty()) return 0
    val totalRatio =
      booksWithPages.sumOf { book ->
        if (book.lastReadPage < 0) {
          0.0
        } else {
          ((book.lastReadPage + 1).toDouble() / book.totalPages.toDouble()).coerceIn(0.0, 1.0)
        }
      }
    return ((totalRatio / booksWithPages.size) * 100.0).toInt().coerceIn(0, 100)
  }

  class Factory(
    private val preferencesRepository: PreferencesRepository,
    private val bookRepository: BookRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      HomeViewModel(preferencesRepository, bookRepository) as T
  }
}
