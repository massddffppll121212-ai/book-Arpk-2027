package com.example.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.database.entity.BookEntity
import com.example.repository.BookRepository
import com.example.repository.PreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BooksListUiState(
  val currentGrade: Grade = Grade.GRADE_1,
  val selectedSubjectFilter: Subject? = null,
  val books: List<BookEntity> = emptyList(),
)

class BooksViewModel(
  private val preferencesRepository: PreferencesRepository,
  private val bookRepository: BookRepository,
  private val fixedSubject: Subject? = null,
) : ViewModel() {

  private val subjectFilterFlow = MutableStateFlow<Subject?>(fixedSubject)

  @OptIn(ExperimentalCoroutinesApi::class)
  val uiState: StateFlow<BooksListUiState> =
    combine(preferencesRepository.userPreferences, subjectFilterFlow) { prefs, subjectFilter ->
        (Grade.fromNumber(prefs.selectedGrade) ?: Grade.GRADE_1) to subjectFilter
      }
      .flatMapLatest { (grade, subjectFilter) ->
        val booksFlow =
          if (subjectFilter != null) {
            bookRepository.observeBooksByGradeAndSubject(grade, subjectFilter)
          } else {
            bookRepository.observeBooksByGrade(grade)
          }
        booksFlow.combine(subjectFilterFlow) { books, activeFilter ->
          BooksListUiState(
            currentGrade = grade,
            selectedSubjectFilter = activeFilter,
            books = books,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BooksListUiState(selectedSubjectFilter = fixedSubject),
      )

  fun setSubjectFilter(subject: Subject?) {
    if (fixedSubject == null) {
      subjectFilterFlow.value = subject
    }
  }

  fun deleteBook(book: BookEntity) {
    viewModelScope.launch {
      val currentLastId = preferencesRepository.userPreferences.firstOrNull()?.lastLessonBookId
      if (currentLastId == book.id) {
        preferencesRepository.saveLastLessonBookId(null)
      }
      bookRepository.deleteBook(book)
    }
  }

  class Factory(
    private val preferencesRepository: PreferencesRepository,
    private val bookRepository: BookRepository,
    private val fixedSubject: Subject? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      BooksViewModel(preferencesRepository, bookRepository, fixedSubject) as T
  }
}
