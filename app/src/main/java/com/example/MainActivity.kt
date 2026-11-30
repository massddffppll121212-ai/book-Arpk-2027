package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppContainer
import com.example.ui.AppViewModel
import com.example.ui.navigation.AppNavHost
import com.example.ui.theme.YemenCurriculaTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val appContainer = remember { AppContainer.getInstance(applicationContext) }
      val appViewModel: AppViewModel =
        viewModel(factory = AppViewModel.Factory(appContainer.preferencesRepository))
      val appUiState by appViewModel.uiState.collectAsStateWithLifecycle()
      val isDark = appUiState.darkModeEnabled ?: isSystemInDarkTheme()

      YemenCurriculaTheme(
        darkTheme = isDark,
        colorPalette = appUiState.colorPalette,
        arabicFont = appUiState.arabicFont,
        englishFont = appUiState.englishFont,
        fontSizeScale = appUiState.fontSizeOption.scale,
        tashkeelEnabled = appUiState.tashkeelEnabled,
      ) {
        AppNavHost(
          appContainer = appContainer,
          appViewModel = appViewModel,
          appUiState = appUiState,
        )
      }
    }
  }
}
