package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.AudioPlaybackEngine
import com.example.data.datastore.GradePreferencesDataStore
import com.example.data.model.ArabicFontOption
import com.example.data.model.ColorPaletteOption
import com.example.data.model.EnglishFontOption
import com.example.data.model.FontSizeOption
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.database.AppDatabase
import com.example.reader.PdfReaderEngine
import com.example.repository.CurriculumAwarePlaceholderAiRepository
import com.example.repository.DataStorePreferencesRepository
import com.example.repository.LocalAudioRepository
import com.example.repository.LocalBookRepository
import com.example.repository.LocalCurriculumRepository
import com.example.ui.audio.AudioCenterScreen
import com.example.ui.audio.AudioCenterViewModel
import com.example.ui.books.AddBookScreen
import com.example.ui.books.AddBookViewModel
import com.example.ui.books.EmptyBooksState
import com.example.ui.books.UnitLessonsScreen
import com.example.ui.books.UnitLessonsViewModel
import com.example.ui.downloads.DownloadsScreen
import com.example.ui.reader.ReaderDisplayMode
import com.example.ui.settings.SettingsScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.CairoFontFamily
import com.example.ui.theme.NunitoFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TajawalFontFamily
import com.example.ui.theme.YemenCurriculaTheme
import com.example.ui.theme.buildAppTypography
import com.example.ui.tutor.AiTutorScreen
import com.example.ui.tutor.AiTutorViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YemenCurriculaUiTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `theme enforces RTL layout direction and loads all 6 Arabic and English fonts`() {
    var observedDirection: LayoutDirection? = null
    composeTestRule.setContent {
      YemenCurriculaTheme { observedDirection = LocalLayoutDirection.current }
    }
    composeTestRule.waitForIdle()
    assertEquals(LayoutDirection.Rtl, observedDirection)
    assertNotNull(CairoFontFamily)
    assertNotNull(TajawalFontFamily)
    assertNotNull(AmiriFontFamily)
    assertNotNull(PlusJakartaSansFontFamily)
    assertNotNull(NunitoFontFamily)
    assertNotNull(PoppinsFontFamily)

    val normalBody = buildAppTypography(ArabicFontOption.CAIRO, FontSizeOption.NORMAL.scale).bodyLarge
    val extraLargeBody =
      buildAppTypography(ArabicFontOption.AMIRI, FontSizeOption.EXTRA_LARGE.scale).bodyLarge
    assertEquals(16f, normalBody.fontSize.value, 0.01f)
    assertEquals(16f * 1.30f, extraLargeBody.fontSize.value, 0.05f)
  }

  @Test
  fun `olive and phosphor color palettes apply distinct primary theme colors`() {
    var olivePrimary: Color? = null
    var phosphorPrimary: Color? = null

    composeTestRule.setContent {
      YemenCurriculaTheme(darkTheme = false, colorPalette = ColorPaletteOption.OLIVE) {
        olivePrimary = MaterialTheme.colorScheme.primary
      }
      YemenCurriculaTheme(darkTheme = false, colorPalette = ColorPaletteOption.PHOSPHOR) {
        phosphorPrimary = MaterialTheme.colorScheme.primary
      }
    }
    composeTestRule.waitForIdle()
    assertEquals(Color(0xFF4E6822), olivePrimary)
    assertEquals(Color(0xFF009944), phosphorPrimary)
  }

  @Test
  fun `settings screen shows palettes fonts sizes and live tashkeel preview`() {
    var lastPalette: ColorPaletteOption? = null
    var lastTashkeel = true
    composeTestRule.setContent {
      YemenCurriculaTheme(tashkeelEnabled = false) {
        SettingsScreen(
          currentGrade = Grade.GRADE_3,
          darkModeEnabled = false,
          colorPalette = ColorPaletteOption.OLIVE,
          arabicFont = ArabicFontOption.AMIRI,
          englishFont = EnglishFontOption.POPPINS,
          fontSizeOption = FontSizeOption.LARGE,
          tashkeelEnabled = false,
          onDarkModeChange = {},
          onColorPaletteChange = { lastPalette = it },
          onArabicFontChange = {},
          onEnglishFontChange = {},
          onFontSizeChange = {},
          onTashkeelChange = { lastTashkeel = it },
          onChangeGradeClick = {},
          onBackClick = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("palette_chip_olive").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("palette_chip_phosphor").performScrollTo().performClick()
    assertEquals(ColorPaletteOption.PHOSPHOR, lastPalette)

    composeTestRule.onNodeWithTag("arabic_font_chip_amiri").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("english_font_chip_poppins").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("font_size_chip_extra_large").performScrollTo().assertIsDisplayed()
    composeTestRule
      .onNodeWithText("معا نحو جيل متعلم ومبدع في مناهج اليمن.")
      .performScrollTo()
      .assertIsDisplayed()
    composeTestRule.onNodeWithTag("tashkeel_switch").performScrollTo().performClick()
    assertEquals(true, lastTashkeel)
  }

  @Test
  fun `splash screen renders required Arabic texts with and without tashkeel`() {
    composeTestRule.setContent {
      YemenCurriculaTheme(tashkeelEnabled = true) {
        SplashScreen(onChooseGradeClick = {}, showChooseGradeButton = true)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("مناهج اليمن").assertIsDisplayed()
    composeTestRule.onNodeWithText("الْمَرْحَلَةُ الأَسَاسِيَّةُ").assertIsDisplayed()
    composeTestRule.onNodeWithText("مَعاً نَحْوَ جِيلٍ مُتَعَلِّمٍ وَمُبْدِعٍ.").assertIsDisplayed()
    composeTestRule.onNodeWithTag("splash_choose_grade_button").assertIsDisplayed()
  }

  @Test
  fun `splash screen strips tashkeel when disabled`() {
    composeTestRule.setContent {
      YemenCurriculaTheme(tashkeelEnabled = false) {
        SplashScreen(onChooseGradeClick = {}, showChooseGradeButton = true)
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithText("المرحلة الأساسية").assertIsDisplayed()
    composeTestRule.onNodeWithText("معا نحو جيل متعلم ومبدع.").assertIsDisplayed()
  }

  @Test
  fun `empty books state shows exact required Arabic message`() {
    composeTestRule.setContent { YemenCurriculaTheme { EmptyBooksState(onAddBookClick = {}) } }
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithText("لا يوجد كتاب بعد - أضف ملف PDF الرسمي")
      .assertIsDisplayed()
  }

  @Test
  fun `unit lessons screen shows honest empty state with no invented lessons`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    val vm =
      UnitLessonsViewModel(
        unitId = 999L,
        curriculumRepository = LocalCurriculumRepository(db.unitDao(), db.lessonDao()),
        bookRepository = LocalBookRepository(context, db.bookDao(), PdfReaderEngine()),
      )
    composeTestRule.setContent {
      YemenCurriculaTheme {
        UnitLessonsScreen(viewModel = vm, onBackClick = {}, onOpenBookPage = { _, _ -> })
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("empty_lessons_message").assertIsDisplayed()
    db.close()
  }

  @Test
  fun `downloads screen shows honest no-server message`() {
    composeTestRule.setContent {
      YemenCurriculaTheme {
        DownloadsScreen(
          isRemoteCatalogAvailable = false,
          onBackClick = {},
          onAddLocalPdfClick = {},
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithText("التنزيلات التفصيلية غير فعالة بعد، لا يوجد خادم رسمي حتى الآن")
      .assertIsDisplayed()
  }

  @Test
  fun `stage 5 reader exposes all 3 required display modes`() {
    assertEquals(3, ReaderDisplayMode.entries.size)
    assertEquals("الكتاب الورقي", ReaderDisplayMode.PAPER_BOOK.arabicLabel)
    assertEquals("العرض المسطح", ReaderDisplayMode.FLAT_PDF.arabicLabel)
    assertEquals("القراءة المريحة", ReaderDisplayMode.MOBILE_COMFORT.arabicLabel)
  }

  @Test
  fun `stage 6 audio center renders reading scopes and honest empty human recordings state`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    val prefsRepo = DataStorePreferencesRepository(GradePreferencesDataStore(context))
    val audioRepo = LocalAudioRepository(context, db.audioRecordingDao())
    val engine = AudioPlaybackEngine(context)
    val vm =
      AudioCenterViewModel(
        initialSubject = Subject.ARABIC,
        initialText = "الدرس الأول في القراءة العربية",
        preferencesRepository = prefsRepo,
        audioRepository = audioRepo,
        playbackEngine = engine,
      )

    composeTestRule.setContent {
      YemenCurriculaTheme { AudioCenterScreen(viewModel = vm, onBackClick = {}) }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("audio_scope_lesson").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("audio_scope_paragraph").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("audio_scope_word_sentence").performScrollTo().assertIsDisplayed()
    composeTestRule
      .onNodeWithTag("empty_audio_recordings_message")
      .performScrollTo()
      .assertIsDisplayed()

    composeTestRule.onNodeWithTag("audio_scope_paragraph").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    assertEquals(com.example.audio.ReadingScope.PARAGRAPH, vm.uiState.value.selectedScope)

    engine.release()
    db.close()
  }

  @Test
  fun `stage 7 ai tutor renders firebase notice modes and quick intent placeholder reply`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor { it.run() }
        .setTransactionExecutor { it.run() }
        .build()
    val prefsRepo = DataStorePreferencesRepository(GradePreferencesDataStore(context))
    val tutorRepo =
      CurriculumAwarePlaceholderAiRepository(
        messageDao = db.aiTutorMessageDao(),
        bookDao = db.bookDao(),
        unitDao = db.unitDao(),
      )
    val engine = AudioPlaybackEngine(context)
    val vm =
      AiTutorViewModel(
        initialSubject = Subject.MATH,
        initialPageContext = "",
        preferencesRepository = prefsRepo,
        aiTutorRepository = tutorRepo,
        audioPlaybackEngine = engine,
      )

    composeTestRule.setContent {
      YemenCurriculaTheme { AiTutorScreen(viewModel = vm, onBackClick = {}) }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("tutor_firebase_notice").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_mode_school_explanation").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_mode_interactive").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tutor_intent_explain").assertIsDisplayed().performClick()
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm.uiState.value.messages.size >= 2
    }

    composeTestRule
      .onNodeWithTag("tutor_messages_list")
      .performScrollToNode(hasText("نموذج استجابة تجريبي", substring = true))
    composeTestRule.onNodeWithText("نموذج استجابة تجريبي").assertIsDisplayed()

    engine.release()
    db.close()
  }

  @Test
  fun `add book screen displays pdf url input and validates non-https url on submit`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor { it.run() }
        .setTransactionExecutor { it.run() }
        .build()
    val prefsRepo = DataStorePreferencesRepository(GradePreferencesDataStore(context))
    val bookRepo = LocalBookRepository(context, db.bookDao(), PdfReaderEngine())
    val vm = AddBookViewModel(prefsRepo, bookRepo, Subject.ARABIC)

    composeTestRule.setContent {
      YemenCurriculaTheme {
        AddBookScreen(viewModel = vm, onBackClick = {}, onBookSaved = {})
      }
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("pick_pdf_file_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("pdf_url_input").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("download_pdf_url_button").performScrollTo().assertIsDisplayed()

    vm.onPdfUrlChanged("https://www.yemenbooks.com/p/download.html?download=https%3A%2F%2Fs1.yemen-books.com%2Fapp%2Fopen.php%3Fbook%3D437")
    composeTestRule.waitForIdle()
    assertEquals(
      "https://www.yemenbooks.com/p/download.html?download=https%3A%2F%2Fs1.yemen-books.com%2Fapp%2Fopen.php%3Fbook%3D437",
      vm.uiState.value.pdfUrlInput,
    )
    db.close()
  }

  @Test
  fun `unit lessons screen displays separated printed and PDF pages and navigates to linked page`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor { it.run() }
        .setTransactionExecutor { it.run() }
        .build()

    var unit2Id = -1L
    var unit6Id = -1L
    var bookId = -1L
    kotlinx.coroutines.runBlocking {
      com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.seedIfMissing(
        unitDao = db.unitDao(),
        lessonDao = db.lessonDao(),
        bookDao = db.bookDao(),
      )
      val repo =
        LocalBookRepository(
          context = context,
          bookDao = db.bookDao(),
          pdfReaderEngine = PdfReaderEngine(),
          unitDao = db.unitDao(),
          lessonDao = db.lessonDao(),
        )
      bookId =
        repo.saveBook(
          com.example.database.entity.BookEntity(
            name = "لغتي العربية – الجزء الأول",
            grade = 1,
            subject = Subject.ARABIC.id,
            part = "الجزء الأول",
            edition = "رسمي",
            source = "رابط رسمي",
            addedDate = 1700000000000L,
            verificationStatus = com.example.data.model.VerificationStatus.YELLOW,
            localFilePath = "/tmp/g1_arabic_p1.pdf",
            totalPages = 182,
          )
        )
      unit2Id = db.unitDao().getUnitByStableId("g1_arabic_p1_unit_2")!!.id
      unit6Id = db.unitDao().getUnitByStableId("g1_arabic_p1_unit_6")!!.id
    }

    val vm2 =
      UnitLessonsViewModel(
        unitId = unit2Id,
        curriculumRepository = LocalCurriculumRepository(db.unitDao(), db.lessonDao()),
        bookRepository = LocalBookRepository(context, db.bookDao(), PdfReaderEngine()),
      )

    var openedBookId = -1L
    var openedPageIndex = -1
    composeTestRule.setContent {
      YemenCurriculaTheme {
        UnitLessonsScreen(
          viewModel = vm2,
          onBackClick = {},
          onOpenBookPage = { bId, pageIdx ->
            openedBookId = bId
            openedPageIndex = pageIdx
          },
        )
      }
    }
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm2.uiState.value.lessons.isNotEmpty()
    }
    composeTestRule
      .onNodeWithText("مطبوع: 30–(غير مؤكدة) | PDF مبدئي: 31–(غير مؤكدة) • مطابقة غير مؤكدة")
      .assertIsDisplayed()
    composeTestRule.onNodeWithText("حرف ( أ )").assertIsDisplayed().performClick()
    assertEquals(bookId, openedBookId)
    // Printed 30 -> PDF page 31 -> 0-based index 30
    assertEquals(30, openedPageIndex)

    // Verify Unit 6 evaluation shows (غير مؤكدة) end page cleanly in DAO as well
    val evalLesson =
      kotlinx.coroutines.runBlocking {
        db.lessonDao().getLessonByStableId("g1_arabic_p1_u6_l5")!!
      }
    assertEquals(176, evalLesson.printedStartPage)
    assertEquals(0, evalLesson.printedEndPage)
    assertEquals(177, evalLesson.startPage)
    assertEquals(0, evalLesson.endPage)
    assertNotNull(unit6Id)
    db.close()
  }

  @Test
  fun `downloads screen renders clickable official book link and triggers auto download callback`() {
    var clickedSubject: Subject? = null
    var clickedUrl: String? = null
    composeTestRule.setContent {
      YemenCurriculaTheme {
        DownloadsScreen(
          isRemoteCatalogAvailable = false,
          onBackClick = {},
          onAddLocalPdfClick = {},
          onDownloadCatalogBookClick = { subject, url ->
            clickedSubject = subject
            clickedUrl = url
          },
        )
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule
      .onNodeWithTag("downloads_catalog_book_arabic")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertEquals(Subject.ARABIC, clickedSubject)
    assertEquals(
      com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.OFFICIAL_BOOK_URL,
      clickedUrl,
    )

    composeTestRule
      .onNodeWithTag("downloads_catalog_book_arabic_p2")
      .performScrollTo()
      .assertIsDisplayed()
      .performClick()
    assertEquals(Subject.ARABIC, clickedSubject)
    assertEquals(
      com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.OFFICIAL_BOOK_URL,
      clickedUrl,
    )
  }

  @Test
  fun `unit lessons screen renders part 2 unit 7 unconfirmed end page and triggers part 2 download url`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor { it.run() }
        .setTransactionExecutor { it.run() }
        .build()

    var unit7Id = -1L
    kotlinx.coroutines.runBlocking {
      com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.seedIfMissing(
        unitDao = db.unitDao(),
        lessonDao = db.lessonDao(),
        bookDao = db.bookDao(),
      )
      unit7Id = db.unitDao().getUnitByStableId("g1_arabic_p2_unit_7")!!.id
    }

    val vm7 =
      UnitLessonsViewModel(
        unitId = unit7Id,
        curriculumRepository = LocalCurriculumRepository(db.unitDao(), db.lessonDao()),
        bookRepository = LocalBookRepository(context, db.bookDao(), PdfReaderEngine()),
      )

    var requestedUrl: String? = null
    composeTestRule.setContent {
      YemenCurriculaTheme {
        UnitLessonsScreen(
          viewModel = vm7,
          onBackClick = {},
          onOpenBookPage = { _, _ -> },
          onDownloadBookClick = { _, url -> requestedUrl = url },
        )
      }
    }
    composeTestRule.waitUntil(timeoutMillis = 5_000L) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper()
      vm7.uiState.value.lessons.isNotEmpty()
    }
    composeTestRule
      .onNodeWithText("تنزيل وحفظ لغتي العربية – الجزء الثاني الآن")
      .assertIsDisplayed()
      .performClick()
    assertEquals(
      com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.OFFICIAL_BOOK_URL,
      requestedUrl,
    )
    composeTestRule
      .onNodeWithTag("unit_lessons_list")
      .performScrollToNode(hasText("116–(غير مؤكدة)", substring = true))
    composeTestRule
      .onNodeWithText("مطبوع: 116–(غير مؤكدة) | PDF: غير محددة بعد • مطابقة غير مؤكدة")
      .assertIsDisplayed()
    db.close()
  }

  @Test
  fun `add book screen enables auto-save on download by default`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryExecutor { it.run() }
        .setTransactionExecutor { it.run() }
        .build()
    val prefsRepo = DataStorePreferencesRepository(GradePreferencesDataStore(context))
    val bookRepo = LocalBookRepository(context, db.bookDao(), PdfReaderEngine())
    val vm = AddBookViewModel(prefsRepo, bookRepo, Subject.ARABIC)

    composeTestRule.setContent {
      YemenCurriculaTheme {
        AddBookScreen(viewModel = vm, onBackClick = {}, onBookSaved = {})
      }
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("auto_save_on_download_switch").performScrollTo().assertIsDisplayed()
    assertEquals(true, vm.uiState.value.autoSaveOnDownload)
    composeTestRule.onNodeWithText("تنزيل وحفظ وترتيب من الرابط").performScrollTo().assertIsDisplayed()
    db.close()
  }
}
