package com.example.ui.grade

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Grade
import com.example.repository.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GradeSelectionViewModel(
  private val preferencesRepository: PreferencesRepository
) : ViewModel() {

  val currentSavedGrade: StateFlow<Grade?> =
    preferencesRepository.userPreferences
      .map { Grade.fromNumber(it.selectedGrade) }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null,
      )

  fun selectGrade(grade: Grade, onSaved: () -> Unit) {
    viewModelScope.launch {
      preferencesRepository.saveSelectedGrade(grade)
      onSaved()
    }
  }

  class Factory(private val preferencesRepository: PreferencesRepository) :
    ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      GradeSelectionViewModel(preferencesRepository) as T
  }
}
