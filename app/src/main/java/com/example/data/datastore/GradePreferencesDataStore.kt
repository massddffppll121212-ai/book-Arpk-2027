package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ArabicFontOption
import com.example.data.model.ColorPaletteOption
import com.example.data.model.EnglishFontOption
import com.example.data.model.FontSizeOption
import com.example.data.model.UserPreferences
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.yemenCurriculaDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "yemen_curricula_prefs")

class GradePreferencesDataStore(private val context: Context) {

  private object Keys {
    val SELECTED_GRADE = intPreferencesKey("selected_grade")
    val LAST_LESSON_BOOK_ID = longPreferencesKey("last_lesson_book_id")
    val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
    val ARABIC_FONT_KEY = stringPreferencesKey("arabic_font_key")
    val ENGLISH_FONT_KEY = stringPreferencesKey("english_font_key")
    val FONT_SIZE_SCALE = floatPreferencesKey("font_size_scale")
    val TASHKEEL_ENABLED = booleanPreferencesKey("tashkeel_enabled")
    val COLOR_PALETTE_KEY = stringPreferencesKey("color_palette_key")
  }

  val preferencesFlow: Flow<UserPreferences> =
    context.yemenCurriculaDataStore.data
      .catch { exception ->
        if (exception is IOException) {
          emit(emptyPreferences())
        } else {
          throw exception
        }
      }
      .map { prefs ->
        UserPreferences(
          selectedGrade = prefs[Keys.SELECTED_GRADE],
          lastLessonBookId = prefs[Keys.LAST_LESSON_BOOK_ID],
          darkModeEnabled = prefs[Keys.DARK_MODE_ENABLED],
          arabicFontKey = prefs[Keys.ARABIC_FONT_KEY] ?: ArabicFontOption.CAIRO.key,
          englishFontKey =
            prefs[Keys.ENGLISH_FONT_KEY] ?: EnglishFontOption.PLUS_JAKARTA_SANS.key,
          fontSizeScale = prefs[Keys.FONT_SIZE_SCALE] ?: FontSizeOption.NORMAL.scale,
          tashkeelEnabled = prefs[Keys.TASHKEEL_ENABLED] ?: true,
          colorPaletteKey = prefs[Keys.COLOR_PALETTE_KEY] ?: ColorPaletteOption.EMERALD.key,
        )
      }

  suspend fun saveSelectedGrade(gradeNumber: Int) {
    context.yemenCurriculaDataStore.edit { prefs -> prefs[Keys.SELECTED_GRADE] = gradeNumber }
  }

  suspend fun saveLastLessonBookId(bookId: Long?) {
    context.yemenCurriculaDataStore.edit { prefs ->
      if (bookId == null) {
        prefs.remove(Keys.LAST_LESSON_BOOK_ID)
      } else {
        prefs[Keys.LAST_LESSON_BOOK_ID] = bookId
      }
    }
  }

  suspend fun setDarkModeEnabled(enabled: Boolean?) {
    context.yemenCurriculaDataStore.edit { prefs ->
      if (enabled == null) {
        prefs.remove(Keys.DARK_MODE_ENABLED)
      } else {
        prefs[Keys.DARK_MODE_ENABLED] = enabled
      }
    }
  }

  suspend fun saveArabicFontKey(key: String) {
    context.yemenCurriculaDataStore.edit { prefs -> prefs[Keys.ARABIC_FONT_KEY] = key }
  }

  suspend fun saveEnglishFontKey(key: String) {
    context.yemenCurriculaDataStore.edit { prefs -> prefs[Keys.ENGLISH_FONT_KEY] = key }
  }

  suspend fun saveFontSizeScale(scale: Float) {
    context.yemenCurriculaDataStore.edit { prefs -> prefs[Keys.FONT_SIZE_SCALE] = scale }
  }

  suspend fun setTashkeelEnabled(enabled: Boolean) {
    context.yemenCurriculaDataStore.edit { prefs -> prefs[Keys.TASHKEEL_ENABLED] = enabled }
  }

  suspend fun saveColorPaletteKey(key: String) {
    context.yemenCurriculaDataStore.edit { prefs -> prefs[Keys.COLOR_PALETTE_KEY] = key }
  }
}
