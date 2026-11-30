package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.ArabicFontOption
import com.example.data.model.ColorPaletteOption
import com.example.data.model.EnglishFontOption
import com.example.data.model.FontSizeOption
import com.example.data.model.Grade
import com.example.repository.PreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface StartupDestinationState {
  data object Loading : StartupDestinationState
  data object NeedsGradeSelection : StartupDestinationState
  data class GradeReady(val grade: Grade) : StartupDestinationState
}

data class AppUiState(
  val startupState: StartupDestinationState = StartupDestinationState.Loading,
  val darkModeEnabled: Boolean? = null,
  val arabicFont: ArabicFontOption = ArabicFontOption.CAIRO,
  val englishFont: EnglishFontOption = EnglishFontOption.PLUS_JAKARTA_SANS,
  val fontSizeOption: FontSizeOption = FontSizeOption.NORMAL,
  val tashkeelEnabled: Boolean = true,
  val colorPalette: ColorPaletteOption = ColorPaletteOption.EMERALD,
)

class AppViewModel(
  private val preferencesRepository: PreferencesRepository
) : ViewModel() {

  val uiState: StateFlow<AppUiState> =
    preferencesRepository.userPreferences
      .map { prefs ->
        val grade = Grade.fromNumber(prefs.selectedGrade)
        val startupState =
          if (grade == null) {
            StartupDestinationState.NeedsGradeSelection
          } else {
            StartupDestinationState.GradeReady(grade)
          }
        AppUiState(
          startupState = startupState,
          darkModeEnabled = prefs.darkModeEnabled,
          arabicFont = ArabicFontOption.fromKey(prefs.arabicFontKey),
          englishFont = EnglishFontOption.fromKey(prefs.englishFontKey),
          fontSizeOption = FontSizeOption.fromScale(prefs.fontSizeScale),
          tashkeelEnabled = prefs.tashkeelEnabled,
          colorPalette = ColorPaletteOption.fromKey(prefs.colorPaletteKey),
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState(),
      )

  fun setDarkModeEnabled(enabled: Boolean?) {
    viewModelScope.launch { preferencesRepository.setDarkModeEnabled(enabled) }
  }

  fun setArabicFont(option: ArabicFontOption) {
    viewModelScope.launch { preferencesRepository.saveArabicFont(option) }
  }

  fun setEnglishFont(option: EnglishFontOption) {
    viewModelScope.launch { preferencesRepository.saveEnglishFont(option) }
  }

  fun setFontSize(option: FontSizeOption) {
    viewModelScope.launch { preferencesRepository.saveFontSize(option) }
  }

  fun setTashkeelEnabled(enabled: Boolean) {
    viewModelScope.launch { preferencesRepository.setTashkeelEnabled(enabled) }
  }

  fun setColorPalette(option: ColorPaletteOption) {
    viewModelScope.launch { preferencesRepository.saveColorPalette(option) }
  }

  class Factory(private val preferencesRepository: PreferencesRepository) :
    ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      AppViewModel(preferencesRepository) as T
  }
}
