package com.example.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.entity.UnitEntity
import com.example.repository.CurriculumRepository
import com.example.repository.PreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SubjectUnitsUiState(
  val currentGrade: Grade = Grade.GRADE_1,
  val subject: Subject = Subject.ARABIC,
  val units: List<UnitEntity> = emptyList(),
)

class SubjectUnitsViewModel(
  private val subject: Subject,
  private val preferencesRepository: PreferencesRepository,
  private val curriculumRepository: CurriculumRepository,
) : ViewModel() {

  @OptIn(ExperimentalCoroutinesApi::class)
  val uiState: StateFlow<SubjectUnitsUiState> =
    preferencesRepository.userPreferences
      .flatMapLatest { prefs ->
        val grade = Grade.fromNumber(prefs.selectedGrade) ?: Grade.GRADE_1
        curriculumRepository.observeUnits(grade, subject).map { units ->
          SubjectUnitsUiState(
            currentGrade = grade,
            subject = subject,
            units = units,
          )
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SubjectUnitsUiState(subject = subject),
      )

  fun addUnit(
    grade: Grade,
    unitNumber: Int,
    title: String,
    bookId: Long?,
    startPage: Int,
    endPage: Int,
  ) {
    if (title.isBlank()) return
    val safeStart = startPage.coerceAtLeast(1)
    val safeEnd = endPage.coerceAtLeast(safeStart)
    viewModelScope.launch {
      curriculumRepository.saveUnit(
        UnitEntity(
          bookId = bookId,
          grade = grade.number,
          subject = subject.id,
          unitNumber = unitNumber.coerceAtLeast(1),
          title = title.trim(),
          startPage = safeStart,
          endPage = safeEnd,
          verificationStatus = VerificationStatus.YELLOW,
        )
      )
    }
  }

  fun deleteUnit(unitId: Long) {
    viewModelScope.launch { curriculumRepository.deleteUnit(unitId) }
  }

  class Factory(
    private val subject: Subject,
    private val preferencesRepository: PreferencesRepository,
    private val curriculumRepository: CurriculumRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      SubjectUnitsViewModel(subject, preferencesRepository, curriculumRepository) as T
  }
}
