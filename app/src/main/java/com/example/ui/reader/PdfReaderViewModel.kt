package com.example.ui.reader

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.entity.BookEntity
import com.example.database.entity.PageEntity
import com.example.database.entity.UnitEntity
import com.example.reader.PdfReaderEngine
import com.example.repository.BookRepository
import com.example.repository.CurriculumRepository
import com.example.repository.PreferencesRepository
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReaderDisplayMode(val arabicLabel: String) {
  PAPER_BOOK("الكتاب الورقي"),
  FLAT_PDF("العرض المسطح"),
  MOBILE_COMFORT("القراءة المريحة"),
}

enum class ReaderOrientation(val arabicLabel: String) {
  HORIZONTAL("أفقي"),
  VERTICAL("عمودي"),
}

data class PdfReaderUiState(
  val isLoading: Boolean = true,
  val book: BookEntity? = null,
  val currentPageIndex: Int = 0,
  val totalPages: Int = 0,
  val pageBitmap: Bitmap? = null,
  val displayMode: ReaderDisplayMode = ReaderDisplayMode.PAPER_BOOK,
  val orientation: ReaderOrientation = ReaderOrientation.HORIZONTAL,
  val currentPageRecord: PageEntity? = null,
  val errorMessage: String? = null,
)

class PdfReaderViewModel(
  private val bookId: Long,
  private val initialPage: Int = -1,
  private val bookRepository: BookRepository,
  private val preferencesRepository: PreferencesRepository,
  private val pdfReaderEngine: PdfReaderEngine,
  private val curriculumRepository: CurriculumRepository? = null,
) : ViewModel() {

  private val _uiState = MutableStateFlow(PdfReaderUiState())
  val uiState: StateFlow<PdfReaderUiState> = _uiState.asStateFlow()

  private var pageObserverJob: kotlinx.coroutines.Job? = null

  init {
    loadBook()
  }

  private fun loadBook() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoading = true, errorMessage = null) }
      val book = bookRepository.getBookById(bookId)
      if (book == null) {
        _uiState.update {
          it.copy(isLoading = false, errorMessage = "لم يتم العثور على الكتاب في قاعدة البيانات.")
        }
        return@launch
      }

      val file = File(book.localFilePath)
      val inspection = pdfReaderEngine.inspectPdf(file)
      if (!inspection.isValidPdf) {
        _uiState.update {
          it.copy(
            isLoading = false,
            book = book,
            errorMessage = inspection.errorMessage ?: "تعذّر فتح ملف PDF المحلي.",
          )
        }
        return@launch
      }

      val startPage =
        when {
          initialPage in 0 until inspection.pageCount -> initialPage
          book.lastReadPage in 0 until inspection.pageCount -> book.lastReadPage
          else -> 0
        }

      preferencesRepository.saveLastLessonBookId(book.id)
      renderAndPersistPage(book, file, startPage, inspection.pageCount)
    }
  }

  fun setDisplayMode(mode: ReaderDisplayMode) {
    _uiState.update { it.copy(displayMode = mode) }
  }

  fun toggleOrientation() {
    _uiState.update { current ->
      val next =
        if (current.orientation == ReaderOrientation.HORIZONTAL) ReaderOrientation.VERTICAL
        else ReaderOrientation.HORIZONTAL
      current.copy(orientation = next)
    }
  }

  fun goToNextPage() {
    val state = _uiState.value
    val book = state.book ?: return
    if (state.currentPageIndex + 1 >= state.totalPages) return
    val nextPage = state.currentPageIndex + 1
    viewModelScope.launch {
      renderAndPersistPage(book, File(book.localFilePath), nextPage, state.totalPages)
    }
  }

  fun goToPreviousPage() {
    val state = _uiState.value
    val book = state.book ?: return
    if (state.currentPageIndex <= 0) return
    val prevPage = state.currentPageIndex - 1
    viewModelScope.launch {
      renderAndPersistPage(book, File(book.localFilePath), prevPage, state.totalPages)
    }
  }

  fun goToPage(oneBasedPageNumber: Int) {
    val state = _uiState.value
    val book = state.book ?: return
    if (state.totalPages <= 0) return
    val targetIndex = (oneBasedPageNumber - 1).coerceIn(0, state.totalPages - 1)
    if (targetIndex == state.currentPageIndex && state.pageBitmap != null) return
    viewModelScope.launch {
      renderAndPersistPage(book, File(book.localFilePath), targetIndex, state.totalPages)
    }
  }

  fun saveCurrentPageText(extractedText: String, summaryNote: String) {
    val state = _uiState.value
    val book = state.book ?: return
    val repo = curriculumRepository ?: return
    viewModelScope.launch {
      repo.savePageText(
        bookId = book.id,
        pageNumber = state.currentPageIndex + 1,
        extractedText = extractedText,
        summaryNote = summaryNote,
      )
    }
  }

  fun indexUnitFromCurrentPage(unitNumber: Int, title: String, endPage: Int) {
    val state = _uiState.value
    val book = state.book ?: return
    val repo = curriculumRepository ?: return
    if (title.isBlank()) return
    val grade = Grade.fromNumber(book.grade) ?: return
    val subject = Subject.fromId(book.subject) ?: return
    val startPage = state.currentPageIndex + 1
    viewModelScope.launch {
      repo.saveUnit(
        UnitEntity(
          bookId = book.id,
          grade = grade.number,
          subject = subject.id,
          unitNumber = unitNumber.coerceAtLeast(1),
          title = title.trim(),
          startPage = startPage,
          endPage = endPage.coerceAtLeast(startPage),
          verificationStatus = VerificationStatus.YELLOW,
        )
      )
    }
  }

  private fun observeCurrentPageMetadata(bookId: Long, oneBasedPageNumber: Int) {
    val repo = curriculumRepository ?: return
    pageObserverJob?.cancel()
    pageObserverJob =
      viewModelScope.launch {
        repo.observePage(bookId, oneBasedPageNumber).collectLatest { pageRecord ->
          _uiState.update { it.copy(currentPageRecord = pageRecord) }
        }
      }
  }

  private suspend fun renderAndPersistPage(
    book: BookEntity,
    file: File,
    pageIndex: Int,
    totalPages: Int,
  ) {
    _uiState.update { it.copy(isLoading = true, errorMessage = null) }
    val bitmap = pdfReaderEngine.renderPage(file, pageIndex)
    if (bitmap == null) {
      _uiState.update {
        it.copy(
          isLoading = false,
          book = book,
          totalPages = totalPages,
          errorMessage = "تعذّر عرض الصفحة رقم ${pageIndex + 1}.",
        )
      }
      return
    }

    bookRepository.updateReadingProgress(book.id, pageIndex, totalPages)
    observeCurrentPageMetadata(book.id, pageIndex + 1)
    _uiState.update {
      it.copy(
        isLoading = false,
        book = book.copy(lastReadPage = pageIndex, totalPages = totalPages),
        currentPageIndex = pageIndex,
        totalPages = totalPages,
        pageBitmap = bitmap,
        errorMessage = null,
      )
    }
  }

  class Factory(
    private val bookId: Long,
    private val initialPage: Int = -1,
    private val bookRepository: BookRepository,
    private val preferencesRepository: PreferencesRepository,
    private val pdfReaderEngine: PdfReaderEngine,
    private val curriculumRepository: CurriculumRepository? = null,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      PdfReaderViewModel(
        bookId = bookId,
        initialPage = initialPage,
        bookRepository = bookRepository,
        preferencesRepository = preferencesRepository,
        pdfReaderEngine = pdfReaderEngine,
        curriculumRepository = curriculumRepository,
      ) as T
  }
}
