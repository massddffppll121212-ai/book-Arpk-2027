package com.example.ui.books

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.catalog.OfficialGrade1ArabicPart1Catalog
import com.example.data.model.Grade
import com.example.data.model.StableIdGenerator
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.entity.BookEntity
import com.example.repository.BookRepository
import com.example.repository.PreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SavedBookOutcome(
  val bookId: Long,
  val grade: Grade,
  val subject: Subject,
  val hasCatalogUnits: Boolean,
)

data class AddBookUiState(
  val selectedGrade: Grade = Grade.GRADE_1,
  val selectedSubject: Subject = Subject.ARABIC,
  val bookName: String = "",
  val part: String = "الجزء الأول",
  val edition: String = "",
  val contentVersion: String = "1.0",
  val source: String = "ملف من الجهاز",
  val verificationStatus: VerificationStatus = VerificationStatus.YELLOW,
  val verificationNotes: String = "",
  val sha256: String = "",
  val fileSizeBytes: Long = 0L,
  val localFilePath: String = "",
  val originalFileName: String = "",
  val pdfUrlInput: String = "",
  val pageCount: Int = 0,
  val autoSaveOnDownload: Boolean = true,
  val isImportingPdf: Boolean = false,
  val isSaving: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
  val savedBookResult: SavedBookOutcome? = null,
)

class AddBookViewModel(
  private val preferencesRepository: PreferencesRepository,
  private val bookRepository: BookRepository,
  initialSubject: Subject? = null,
  initialPdfUrl: String = "",
  private val autoStartDownload: Boolean = false,
) : ViewModel() {

  private val matchedInitialCatalog = OfficialGrade1ArabicPart1Catalog.resolveByUrl(initialPdfUrl)

  private val _uiState =
    MutableStateFlow(
      AddBookUiState(
        selectedGrade = matchedInitialCatalog?.grade ?: Grade.GRADE_1,
        selectedSubject = matchedInitialCatalog?.subject ?: initialSubject ?: Subject.ARABIC,
        bookName = matchedInitialCatalog?.bookName.orEmpty(),
        part = matchedInitialCatalog?.part ?: "الجزء الأول",
        source =
          when {
            matchedInitialCatalog == null -> "ملف من الجهاز"
            matchedInitialCatalog.isOfficialSourceVerified -> "رابط رسمي موثق (محفوظ أوفلاين)"
            else -> matchedInitialCatalog.sourceLabel
          },
        pdfUrlInput = initialPdfUrl,
      )
    )
  val uiState: StateFlow<AddBookUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      if (matchedInitialCatalog == null) {
        val savedGradeNum = preferencesRepository.userPreferences.firstOrNull()?.selectedGrade
        val grade = Grade.fromNumber(savedGradeNum)
        if (grade != null) {
          _uiState.update { it.copy(selectedGrade = grade) }
        }
      }
      if (autoStartDownload && initialPdfUrl.isNotBlank()) {
        importPdfFromUrl(autoSave = true)
      }
    }
  }

  fun onGradeSelected(grade: Grade) {
    _uiState.update { it.copy(selectedGrade = grade, errorMessage = null) }
  }

  fun onSubjectSelected(subject: Subject) {
    _uiState.update { it.copy(selectedSubject = subject, errorMessage = null) }
  }

  fun onBookNameChanged(name: String) {
    _uiState.update { it.copy(bookName = name, errorMessage = null) }
  }

  fun onPartChanged(part: String) {
    _uiState.update { it.copy(part = part, errorMessage = null) }
  }

  fun onEditionChanged(edition: String) {
    _uiState.update { it.copy(edition = edition, errorMessage = null) }
  }

  fun onContentVersionChanged(version: String) {
    _uiState.update { it.copy(contentVersion = version, errorMessage = null) }
  }

  fun onSourceChanged(source: String) {
    _uiState.update { it.copy(source = source, errorMessage = null) }
  }

  fun onPdfUrlChanged(url: String) {
    val matched = OfficialGrade1ArabicPart1Catalog.resolveByUrl(url)
    _uiState.update { current ->
      current.copy(
        pdfUrlInput = url,
        selectedGrade = matched?.grade ?: current.selectedGrade,
        selectedSubject = matched?.subject ?: current.selectedSubject,
        bookName =
          if (matched != null && current.bookName.isBlank()) matched.bookName
          else current.bookName,
        part = if (matched != null) matched.part else current.part,
        source =
          if (matched != null && current.source == "ملف من الجهاز") {
            if (matched.isOfficialSourceVerified) "رابط رسمي موثق (محفوظ أوفلاين)"
            else matched.sourceLabel
          } else {
            current.source
          },
        errorMessage = null,
      )
    }
  }

  fun onAutoSaveOnDownloadChanged(enabled: Boolean) {
    _uiState.update { it.copy(autoSaveOnDownload = enabled) }
  }

  fun importPdfFromUrl(autoSave: Boolean = _uiState.value.autoSaveOnDownload) {
    val rawUrl = _uiState.value.pdfUrlInput.trim()
    if (rawUrl.isBlank()) {
      _uiState.update { it.copy(errorMessage = "يرجى لصق رابط ملف PDF أولاً.") }
      return
    }
    val previousTempPath = _uiState.value.localFilePath
    val catalogMatch = OfficialGrade1ArabicPart1Catalog.resolveByUrl(rawUrl)
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isImportingPdf = true,
          statusMessage = "جاري تنزيل الكتاب من الرابط والتحقق من ملف PDF...",
          errorMessage = null,
        )
      }
      val result = bookRepository.importAndInspectPdfFromUrl(rawUrl)
      result
        .onSuccess { preview ->
          if (previousTempPath.isNotBlank() && previousTempPath != preview.localFilePath) {
            bookRepository.discardTempFile(previousTempPath)
          }
          val resolvedName =
            catalogMatch?.bookName
              ?: _uiState.value.bookName.ifBlank { preview.originalFileName }
          val resolvedGrade = catalogMatch?.grade ?: _uiState.value.selectedGrade
          val resolvedSubject = catalogMatch?.subject ?: _uiState.value.selectedSubject
          val resolvedPart = catalogMatch?.part ?: _uiState.value.part
          val resolvedSource =
            if (catalogMatch != null) {
              if (catalogMatch.isOfficialSourceVerified) "رابط رسمي موثق (محفوظ أوفلاين)"
              else catalogMatch.sourceLabel
            } else if (_uiState.value.source == "ملف من الجهاز") {
              "رابط خارجي (محفوظ أوفلاين)"
            } else {
              _uiState.value.source
            }

          _uiState.update { current ->
            current.copy(
              isImportingPdf = false,
              selectedGrade = resolvedGrade,
              selectedSubject = resolvedSubject,
              localFilePath = preview.localFilePath,
              originalFileName = preview.originalFileName,
              pageCount = preview.inspection.pageCount,
              fileSizeBytes = preview.inspection.fileSizeBytes,
              sha256 = preview.inspection.sha256,
              bookName = resolvedName,
              part = resolvedPart,
              source = resolvedSource,
              verificationStatus = preview.inspection.verificationStatus,
              verificationNotes = preview.inspection.verificationNotes,
              statusMessage =
                if (autoSave) "تم تنزيل الكتاب؛ جاري الحفظ والترتيب حسب فهرس الكتاب..."
                else "تم تنزيل وفحص الكتاب بنجاح.",
              errorMessage = null,
            )
          }

          if (autoSave && preview.inspection.pageCount > 0 && preview.inspection.sha256.isNotBlank()) {
            persistBookInternal(onSuccess = {})
          }
        }
        .onFailure { error ->
          _uiState.update {
            it.copy(
              isImportingPdf = false,
              statusMessage = null,
              verificationStatus = VerificationStatus.RED,
              verificationNotes = error.localizedMessage ?: "فشل تنزيل ملف PDF من الرابط",
              errorMessage = error.localizedMessage ?: "تعذّر تنزيل ملف PDF من الرابط",
            )
          }
        }
    }
  }

  fun importPdfFromUri(uri: Uri) {
    val previousTempPath = _uiState.value.localFilePath
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          isImportingPdf = true,
          statusMessage = "جاري استيراد وفحص ملف PDF...",
          errorMessage = null,
        )
      }
      val result = bookRepository.importAndInspectPdf(uri)
      result
        .onSuccess { preview ->
          if (previousTempPath.isNotBlank() && previousTempPath != preview.localFilePath) {
            bookRepository.discardTempFile(previousTempPath)
          }
          _uiState.update { current ->
            current.copy(
              isImportingPdf = false,
              localFilePath = preview.localFilePath,
              originalFileName = preview.originalFileName,
              pageCount = preview.inspection.pageCount,
              fileSizeBytes = preview.inspection.fileSizeBytes,
              sha256 = preview.inspection.sha256,
              bookName =
                if (current.bookName.isBlank()) preview.originalFileName else current.bookName,
              verificationStatus = preview.inspection.verificationStatus,
              verificationNotes = preview.inspection.verificationNotes,
              statusMessage = "تم فحص ملف PDF بنجاح.",
              errorMessage = null,
            )
          }
        }
        .onFailure { error ->
          _uiState.update {
            it.copy(
              isImportingPdf = false,
              statusMessage = null,
              verificationStatus = VerificationStatus.RED,
              verificationNotes = error.localizedMessage ?: "فشل التحقق من ملف PDF",
              errorMessage = error.localizedMessage ?: "تعذّر استيراد ملف PDF",
            )
          }
        }
    }
  }

  fun saveBook(onSuccess: () -> Unit) {
    val state = _uiState.value
    if (state.localFilePath.isBlank()) {
      _uiState.update { it.copy(errorMessage = "يرجى اختيار ملف PDF من الجهاز أو تنزيله من رابط أولاً.") }
      return
    }
    if (state.bookName.isBlank()) {
      _uiState.update { it.copy(errorMessage = "يرجى إدخال اسم الكتاب.") }
      return
    }

    viewModelScope.launch {
      persistBookInternal(onSuccess)
    }
  }

  private suspend fun persistBookInternal(onSuccess: () -> Unit) {
    val state = _uiState.value
    val safeStatus =
      when {
        state.pageCount <= 0 || state.localFilePath.isBlank() || state.sha256.isBlank() ->
          VerificationStatus.RED
        state.verificationStatus == VerificationStatus.GREEN -> VerificationStatus.GREEN
        else -> VerificationStatus.YELLOW
      }

    _uiState.update { it.copy(isSaving = true, errorMessage = null) }
    val stableId =
      StableIdGenerator.bookId(state.selectedGrade.number, state.selectedSubject.id, state.sha256)
    val entity =
      BookEntity(
        name = state.bookName.trim(),
        grade = state.selectedGrade.number,
        subject = state.selectedSubject.id,
        part = state.part.trim().ifBlank { "غير محدد" },
        edition = state.edition.trim().ifBlank { "غير محددة" },
        source = state.source.trim().ifBlank { "ملف من الجهاز" },
        addedDate = System.currentTimeMillis(),
        verificationStatus = safeStatus,
        localFilePath = state.localFilePath,
        lastReadPage = -1,
        totalPages = state.pageCount,
        stableId = stableId,
        sha256 = state.sha256,
        contentVersion = state.contentVersion.trim().ifBlank { "1.0" },
        verificationNotes = state.verificationNotes,
      )
    val savedId = bookRepository.saveBook(entity)
    val hasCatalogUnits =
      (state.selectedGrade == Grade.GRADE_1 && state.selectedSubject == Subject.ARABIC) ||
        OfficialGrade1ArabicPart1Catalog.resolveByUrl(state.pdfUrlInput) != null
    _uiState.update {
      it.copy(
        isSaving = false,
        statusMessage = "تم حفظ الكتاب وترتيب وحداته ودروسه بنجاح!",
        savedBookResult =
          SavedBookOutcome(
            bookId = savedId,
            grade = state.selectedGrade,
            subject = state.selectedSubject,
            hasCatalogUnits = hasCatalogUnits,
          ),
      )
    }
    onSuccess()
  }

  fun cancelAndCleanup() {
    val path = _uiState.value.localFilePath
    if (path.isNotBlank() && _uiState.value.savedBookResult == null) {
      viewModelScope.launch { bookRepository.discardTempFile(path) }
    }
  }

  class Factory(
    private val preferencesRepository: PreferencesRepository,
    private val bookRepository: BookRepository,
    private val initialSubject: Subject? = null,
    private val initialPdfUrl: String = "",
    private val autoStartDownload: Boolean = false,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      AddBookViewModel(
        preferencesRepository = preferencesRepository,
        bookRepository = bookRepository,
        initialSubject = initialSubject,
        initialPdfUrl = initialPdfUrl,
        autoStartDownload = autoStartDownload,
      ) as T
  }
}
