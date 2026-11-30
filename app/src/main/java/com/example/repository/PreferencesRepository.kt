package com.example.repository

import com.example.data.datastore.GradePreferencesDataStore
import com.example.data.model.ArabicFontOption
import com.example.data.model.ColorPaletteOption
import com.example.data.model.EnglishFontOption
import com.example.data.model.FontSizeOption
import com.example.data.model.Grade
import com.example.data.model.UserPreferences
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
  val userPreferences: Flow<UserPreferences>
  suspend fun saveSelectedGrade(grade: Grade)
  suspend fun saveLastLessonBookId(bookId: Long?)
  suspend fun setDarkModeEnabled(enabled: Boolean?)
  suspend fun saveArabicFont(option: ArabicFontOption)
  suspend fun saveEnglishFont(option: EnglishFontOption)
  suspend fun saveFontSize(option: FontSizeOption)
  suspend fun setTashkeelEnabled(enabled: Boolean)
  suspend fun saveColorPalette(option: ColorPaletteOption)
}

class DataStorePreferencesRepository(
  private val dataStore: GradePreferencesDataStore
) : PreferencesRepository {
  override val userPreferences: Flow<UserPreferences> = dataStore.preferencesFlow

  override suspend fun saveSelectedGrade(grade: Grade) {
    dataStore.saveSelectedGrade(grade.number)
  }

  override suspend fun saveLastLessonBookId(bookId: Long?) {
    dataStore.saveLastLessonBookId(bookId)
  }

  override suspend fun setDarkModeEnabled(enabled: Boolean?) {
    dataStore.setDarkModeEnabled(enabled)
  }

  override suspend fun saveArabicFont(option: ArabicFontOption) {
    dataStore.saveArabicFontKey(option.key)
  }

  override suspend fun saveEnglishFont(option: EnglishFontOption) {
    dataStore.saveEnglishFontKey(option.key)
  }

  override suspend fun saveFontSize(option: FontSizeOption) {
    dataStore.saveFontSizeScale(option.scale)
  }

  override suspend fun setTashkeelEnabled(enabled: Boolean) {
    dataStore.setTashkeelEnabled(enabled)
  }

  override suspend fun saveColorPalette(option: ColorPaletteOption) {
    dataStore.saveColorPaletteKey(option.key)
  }
}
