package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AppContainer
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.ui.AppUiState
import com.example.ui.AppViewModel
import com.example.ui.StartupDestinationState
import com.example.ui.audio.AudioCenterScreen
import com.example.ui.audio.AudioCenterViewModel
import com.example.ui.books.AddBookScreen
import com.example.ui.books.AddBookViewModel
import com.example.ui.books.BooksViewModel
import com.example.ui.books.LibraryScreen
import com.example.ui.books.SubjectBooksScreen
import com.example.ui.books.SubjectUnitsViewModel
import com.example.ui.books.UnitLessonsScreen
import com.example.ui.books.UnitLessonsViewModel
import com.example.ui.downloads.DownloadsScreen
import com.example.ui.grade.GradeSelectionScreen
import com.example.ui.grade.GradeSelectionViewModel
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.reader.PdfReaderScreen
import com.example.ui.reader.PdfReaderViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.tutor.AiTutorScreen
import com.example.ui.tutor.AiTutorViewModel

@Composable
fun AppNavHost(
  appContainer: AppContainer,
  appViewModel: AppViewModel,
  appUiState: AppUiState,
  modifier: Modifier = Modifier,
) {
  when (val startup = appUiState.startupState) {
    StartupDestinationState.Loading -> {
      SplashScreen(
        onChooseGradeClick = {},
        showChooseGradeButton = false,
        modifier = modifier,
      )
    }
    StartupDestinationState.NeedsGradeSelection,
    is StartupDestinationState.GradeReady -> {
      val initialRoute =
        if (startup is StartupDestinationState.GradeReady) AppRoutes.HOME else AppRoutes.SPLASH
      val navController = rememberNavController()

      NavHost(
        navController = navController,
        startDestination = initialRoute,
        modifier = modifier.fillMaxSize(),
      ) {
        composable(AppRoutes.SPLASH) {
          SplashScreen(
            onChooseGradeClick = {
              navController.navigate(AppRoutes.gradeSelection(allowBack = false))
            }
          )
        }

        composable(
          route = AppRoutes.GRADE_SELECTION,
          arguments =
            listOf(
              navArgument("allowBack") {
                type = NavType.BoolType
                defaultValue = false
              }
            ),
        ) { backStackEntry ->
          val allowBack = backStackEntry.arguments?.getBoolean("allowBack") ?: false
          val gradeViewModel: GradeSelectionViewModel =
            viewModel(factory = GradeSelectionViewModel.Factory(appContainer.preferencesRepository))
          GradeSelectionScreen(
            viewModel = gradeViewModel,
            allowBack = allowBack,
            onBackClick = { navController.popBackStack() },
            onGradeSelected = {
              navController.navigate(AppRoutes.HOME) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
              }
            },
          )
        }

        composable(AppRoutes.HOME) {
          val homeViewModel: HomeViewModel =
            viewModel(
              factory =
                HomeViewModel.Factory(
                  preferencesRepository = appContainer.preferencesRepository,
                  bookRepository = appContainer.bookRepository,
                )
            )
          HomeScreen(
            viewModel = homeViewModel,
            onChangeGradeClick = {
              navController.navigate(AppRoutes.gradeSelection(allowBack = true))
            },
            onSubjectClick = { subject ->
              navController.navigate(AppRoutes.subjectBooks(subject.id))
            },
            onOpenLibraryClick = { navController.navigate(AppRoutes.LIBRARY) },
            onOpenDownloadsClick = { navController.navigate(AppRoutes.DOWNLOADS) },
            onOpenSettingsClick = { navController.navigate(AppRoutes.SETTINGS) },
            onContinueBookClick = { bookId ->
              navController.navigate(AppRoutes.pdfReader(bookId))
            },
            onOpenAudioClick = {
              navController.navigate(AppRoutes.audioCenter())
            },
            onOpenTutorClick = {
              navController.navigate(AppRoutes.aiTutor())
            },
          )
        }

        composable(AppRoutes.LIBRARY) {
          val booksViewModel: BooksViewModel =
            viewModel(
              factory =
                BooksViewModel.Factory(
                  preferencesRepository = appContainer.preferencesRepository,
                  bookRepository = appContainer.bookRepository,
                  fixedSubject = null,
                )
            )
          LibraryScreen(
            viewModel = booksViewModel,
            onBackClick = { navController.popBackStack() },
            onAddBookClick = { subject ->
              navController.navigate(AppRoutes.addBook(subject?.id))
            },
            onOpenBookClick = { bookId ->
              navController.navigate(AppRoutes.pdfReader(bookId))
            },
          )
        }

        composable(
          route = AppRoutes.SUBJECT_BOOKS,
          arguments =
            listOf(
              navArgument("subjectId") { type = NavType.StringType },
              navArgument("tab") {
                type = NavType.IntType
                defaultValue = 0
              },
            ),
        ) { backStackEntry ->
          val subjectId = backStackEntry.arguments?.getString("subjectId")
          val initialTab = backStackEntry.arguments?.getInt("tab") ?: 0
          val subject = Subject.fromId(subjectId) ?: Subject.ARABIC
          val booksViewModel: BooksViewModel =
            viewModel(
              key = "subject_books_${subject.id}",
              factory =
                BooksViewModel.Factory(
                  preferencesRepository = appContainer.preferencesRepository,
                  bookRepository = appContainer.bookRepository,
                  fixedSubject = subject,
                ),
            )
          val unitsViewModel: SubjectUnitsViewModel =
            viewModel(
              key = "subject_units_${subject.id}",
              factory =
                SubjectUnitsViewModel.Factory(
                  subject = subject,
                  preferencesRepository = appContainer.preferencesRepository,
                  curriculumRepository = appContainer.curriculumRepository,
                ),
            )
          SubjectBooksScreen(
            subject = subject,
            booksViewModel = booksViewModel,
            unitsViewModel = unitsViewModel,
            onBackClick = { navController.popBackStack() },
            onAddBookClick = { targetSubject ->
              navController.navigate(AppRoutes.addBook(targetSubject.id))
            },
            onOpenBookClick = { bookId ->
              navController.navigate(AppRoutes.pdfReader(bookId))
            },
            onOpenUnitLessonsClick = { unitId ->
              navController.navigate(AppRoutes.unitLessons(unitId))
            },
            onDownloadCatalogBookClick = { targetSubject, bookUrl ->
              navController.navigate(
                AppRoutes.addBook(
                  subjectId = targetSubject.id,
                  prefillUrl = bookUrl,
                  autoStart = true,
                )
              )
            },
            initialTab = initialTab,
          )
        }

        composable(
          route = AppRoutes.UNIT_LESSONS,
          arguments = listOf(navArgument("unitId") { type = NavType.LongType }),
        ) { backStackEntry ->
          val unitId = backStackEntry.arguments?.getLong("unitId") ?: -1L
          val unitLessonsViewModel: UnitLessonsViewModel =
            viewModel(
              key = "unit_lessons_$unitId",
              factory =
                UnitLessonsViewModel.Factory(
                  unitId = unitId,
                  curriculumRepository = appContainer.curriculumRepository,
                  bookRepository = appContainer.bookRepository,
                ),
            )
          UnitLessonsScreen(
            viewModel = unitLessonsViewModel,
            onBackClick = { navController.popBackStack() },
            onOpenBookPage = { bookId, pageIndex ->
              navController.navigate(AppRoutes.pdfReader(bookId, pageIndex))
            },
            onOpenAudioClick = { subject, contextText ->
              navController.navigate(AppRoutes.audioCenter(subject.id, contextText))
            },
            onOpenTutorClick = { subject, contextText ->
              navController.navigate(AppRoutes.aiTutor(subject.id, contextText))
            },
            onDownloadBookClick = { subject, bookUrl ->
              navController.navigate(
                AppRoutes.addBook(
                  subjectId = subject.id,
                  prefillUrl = bookUrl,
                  autoStart = bookUrl.isNotBlank(),
                )
              )
            },
          )
        }

        composable(
          route = AppRoutes.ADD_BOOK,
          arguments =
            listOf(
              navArgument("subjectId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              },
              navArgument("url") {
                type = NavType.StringType
                nullable = true
                defaultValue = ""
              },
              navArgument("autoStart") {
                type = NavType.BoolType
                defaultValue = false
              },
            ),
        ) { backStackEntry ->
          val subjectId = backStackEntry.arguments?.getString("subjectId")
          val initialSubject = Subject.fromId(subjectId)
          val encodedUrl = backStackEntry.arguments?.getString("url").orEmpty()
          val initialUrl = runCatching { Uri.decode(encodedUrl) }.getOrDefault(encodedUrl)
          val autoStart = backStackEntry.arguments?.getBoolean("autoStart") ?: false
          val addBookViewModel: AddBookViewModel =
            viewModel(
              key = "add_book_${subjectId ?: "any"}_${initialUrl.hashCode()}_$autoStart",
              factory =
                AddBookViewModel.Factory(
                  preferencesRepository = appContainer.preferencesRepository,
                  bookRepository = appContainer.bookRepository,
                  initialSubject = initialSubject,
                  initialPdfUrl = initialUrl,
                  autoStartDownload = autoStart,
                ),
            )
          AddBookScreen(
            viewModel = addBookViewModel,
            onBackClick = { navController.popBackStack() },
            onBookSaved = { navController.popBackStack() },
            onBookSavedWithOutcome = { outcome ->
              navController.navigate(
                AppRoutes.subjectBooks(
                  subjectId = outcome.subject.id,
                  tab = if (outcome.hasCatalogUnits) 1 else 0,
                )
              ) {
                popUpTo(AppRoutes.HOME) { inclusive = false }
                launchSingleTop = true
              }
            },
          )
        }

        composable(
          route = AppRoutes.PDF_READER,
          arguments =
            listOf(
              navArgument("bookId") { type = NavType.LongType },
              navArgument("page") {
                type = NavType.IntType
                defaultValue = -1
              },
            ),
        ) { backStackEntry ->
          val bookId = backStackEntry.arguments?.getLong("bookId") ?: -1L
          val page = backStackEntry.arguments?.getInt("page") ?: -1
          val readerViewModel: PdfReaderViewModel =
            viewModel(
              key = "pdf_reader_${bookId}_$page",
              factory =
                PdfReaderViewModel.Factory(
                  bookId = bookId,
                  initialPage = page,
                  bookRepository = appContainer.bookRepository,
                  preferencesRepository = appContainer.preferencesRepository,
                  pdfReaderEngine = appContainer.pdfReaderEngine,
                  curriculumRepository = appContainer.curriculumRepository,
                ),
            )
          PdfReaderScreen(
            viewModel = readerViewModel,
            onBackClick = { navController.popBackStack() },
            onOpenAudioForPage = { _, pageText ->
              val subjectId = readerViewModel.uiState.value.book?.subject
              navController.navigate(AppRoutes.audioCenter(subjectId, pageText))
            },
            onAskTutorForPage = { pageText ->
              val subjectId = readerViewModel.uiState.value.book?.subject
              navController.navigate(AppRoutes.aiTutor(subjectId, pageText))
            },
          )
        }

        composable(
          route = AppRoutes.AUDIO_CENTER,
          arguments =
            listOf(
              navArgument("subjectId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              },
              navArgument("text") {
                type = NavType.StringType
                nullable = true
                defaultValue = ""
              },
            ),
        ) { backStackEntry ->
          val subjectId = backStackEntry.arguments?.getString("subjectId")
          val initialSubject = Subject.fromId(subjectId) ?: Subject.ARABIC
          val encodedText = backStackEntry.arguments?.getString("text").orEmpty()
          val initialText = runCatching { Uri.decode(encodedText) }.getOrDefault(encodedText)
          val audioViewModel: AudioCenterViewModel =
            viewModel(
              key = "audio_center_${initialSubject.id}_${initialText.hashCode()}",
              factory =
                AudioCenterViewModel.Factory(
                  initialSubject = initialSubject,
                  initialText = initialText,
                  preferencesRepository = appContainer.preferencesRepository,
                  audioRepository = appContainer.audioRepository,
                  playbackEngine = appContainer.audioPlaybackEngine,
                ),
            )
          AudioCenterScreen(
            viewModel = audioViewModel,
            onBackClick = { navController.popBackStack() },
          )
        }

        composable(
          route = AppRoutes.AI_TUTOR,
          arguments =
            listOf(
              navArgument("subjectId") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              },
              navArgument("context") {
                type = NavType.StringType
                nullable = true
                defaultValue = ""
              },
            ),
        ) { backStackEntry ->
          val subjectId = backStackEntry.arguments?.getString("subjectId")
          val initialSubject = Subject.fromId(subjectId) ?: Subject.ARABIC
          val encodedContext = backStackEntry.arguments?.getString("context").orEmpty()
          val initialContext = runCatching { Uri.decode(encodedContext) }.getOrDefault(encodedContext)
          val tutorViewModel: AiTutorViewModel =
            viewModel(
              key = "ai_tutor_${initialSubject.id}_${initialContext.hashCode()}",
              factory =
                AiTutorViewModel.Factory(
                  initialSubject = initialSubject,
                  initialPageContext = initialContext,
                  preferencesRepository = appContainer.preferencesRepository,
                  aiTutorRepository = appContainer.aiTutorRepository,
                  audioPlaybackEngine = appContainer.audioPlaybackEngine,
                ),
            )
          AiTutorScreen(
            viewModel = tutorViewModel,
            onBackClick = { navController.popBackStack() },
          )
        }

        composable(AppRoutes.DOWNLOADS) {
          DownloadsScreen(
            isRemoteCatalogAvailable = appContainer.bookDownloader.isRemoteCatalogAvailable,
            onBackClick = { navController.popBackStack() },
            onAddLocalPdfClick = { navController.navigate(AppRoutes.addBook(null)) },
            onDownloadCatalogBookClick = { subject, bookUrl ->
              navController.navigate(
                AppRoutes.addBook(
                  subjectId = subject.id,
                  prefillUrl = bookUrl,
                  autoStart = true,
                )
              )
            },
          )
        }

        composable(AppRoutes.SETTINGS) {
          val currentGrade =
            (appUiState.startupState as? StartupDestinationState.GradeReady)?.grade
              ?: Grade.GRADE_1
          SettingsScreen(
            currentGrade = currentGrade,
            darkModeEnabled = appUiState.darkModeEnabled,
            colorPalette = appUiState.colorPalette,
            arabicFont = appUiState.arabicFont,
            englishFont = appUiState.englishFont,
            fontSizeOption = appUiState.fontSizeOption,
            tashkeelEnabled = appUiState.tashkeelEnabled,
            onDarkModeChange = appViewModel::setDarkModeEnabled,
            onColorPaletteChange = appViewModel::setColorPalette,
            onArabicFontChange = appViewModel::setArabicFont,
            onEnglishFontChange = appViewModel::setEnglishFont,
            onFontSizeChange = appViewModel::setFontSize,
            onTashkeelChange = appViewModel::setTashkeelEnabled,
            onChangeGradeClick = {
              navController.navigate(AppRoutes.gradeSelection(allowBack = true))
            },
            onBackClick = { navController.popBackStack() },
          )
        }
      }
    }
  }
}
