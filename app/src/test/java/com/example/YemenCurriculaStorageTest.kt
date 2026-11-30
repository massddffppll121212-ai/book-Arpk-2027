package com.example

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.datastore.GradePreferencesDataStore
import com.example.data.model.ArabicFontOption
import com.example.data.model.ColorPaletteOption
import com.example.data.model.EnglishFontOption
import com.example.data.model.FontSizeOption
import com.example.data.model.Grade
import com.example.data.model.PdfVerificationValidator
import com.example.data.model.StableIdGenerator
import com.example.data.model.Subject
import com.example.data.model.TashkeelHelper
import com.example.data.model.VerificationStatus
import com.example.database.AppDatabase
import com.example.database.entity.BookEntity
import com.example.database.entity.LessonEntity
import com.example.database.entity.UnitEntity
import com.example.downloader.PdfUrlDownloader
import com.example.downloader.PdfUrlValidator
import com.example.reader.PdfReaderEngine
import com.example.repository.CurriculumAwarePlaceholderAiRepository
import com.example.repository.DataStorePreferencesRepository
import com.example.repository.LocalAudioRepository
import com.example.repository.LocalBookRepository
import com.example.repository.LocalCurriculumRepository
import com.example.repository.TutorMode
import com.example.repository.TutorPromptIntent
import com.example.ui.books.AddBookViewModel
import com.example.ui.home.HomeViewModel
import com.example.ui.reader.PdfReaderViewModel
import com.example.ui.reader.ReaderDisplayMode
import com.example.ui.reader.ReaderOrientation
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YemenCurriculaStorageTest {

  private lateinit var context: Context
  private lateinit var database: AppDatabase
  private val testDispatcher = UnconfinedTestDispatcher()

  @Before
  fun setup() {
    Dispatchers.setMain(testDispatcher)
    context = ApplicationProvider.getApplicationContext()
    File(context.filesDir, "datastore/yemen_curricula_prefs.preferences_pb").delete()
    database =
      Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
        .allowMainThreadQueries()
        .build()
  }

  @After
  fun teardown() {
    database.close()
    Dispatchers.resetMain()
  }

  @Test
  fun `books table starts empty with zero fake books`() = runTest {
    val books = database.bookDao().getBooksByGrade(1).first()
    assertTrue(books.isEmpty())
  }

  @Test
  fun `insert read update lastReadPage and delete book`() = runTest {
    val book =
      BookEntity(
        name = "كتاب اللغة العربية",
        grade = 4,
        subject = "arabic",
        part = "الجزء الأول",
        edition = "2024",
        source = "ملف من الجهاز",
        addedDate = 1700000000000L,
        verificationStatus = VerificationStatus.YELLOW,
        localFilePath = "/tmp/arabic4.pdf",
        lastReadPage = -1,
        totalPages = 10,
      )
    val id = database.bookDao().insertBook(book)
    val loaded = database.bookDao().getBooksByGradeAndSubject(4, "arabic").first()
    assertEquals(1, loaded.size)
    assertEquals(id, loaded.first().id)
    assertEquals(VerificationStatus.YELLOW, loaded.first().verificationStatus)

    database.bookDao().updateReadingProgress(id, page = 4, totalPages = 10)
    val updated = database.bookDao().getBookById(id)
    assertEquals(4, updated?.lastReadPage)

    database.bookDao().deleteBookById(id)
    assertTrue(database.bookDao().getBooksByGrade(4).first().isEmpty())
  }

  @Test
  fun `datastore persists and updates selected grade and last lesson book id`() = runTest {
    val dataStore = GradePreferencesDataStore(context)
    dataStore.saveSelectedGrade(5)
    dataStore.saveLastLessonBookId(42L)
    val prefs = dataStore.preferencesFlow.first()
    assertEquals(5, prefs.selectedGrade)
    assertEquals(42L, prefs.lastLessonBookId)

    dataStore.saveSelectedGrade(6)
    dataStore.saveLastLessonBookId(null)
    val updated = dataStore.preferencesFlow.first()
    assertEquals(6, updated.selectedGrade)
    assertNull(updated.lastLessonBookId)
  }

  @Test
  fun `datastore persists Stage 3 fonts size palette and tashkeel preferences`() = runTest {
    val dataStore = GradePreferencesDataStore(context)
    dataStore.saveArabicFontKey(ArabicFontOption.AMIRI.key)
    dataStore.saveEnglishFontKey(EnglishFontOption.NUNITO.key)
    dataStore.saveFontSizeScale(FontSizeOption.EXTRA_LARGE.scale)
    dataStore.setTashkeelEnabled(false)
    dataStore.saveColorPaletteKey(ColorPaletteOption.PHOSPHOR.key)

    val prefs = dataStore.preferencesFlow.first()
    assertEquals(ArabicFontOption.AMIRI.key, prefs.arabicFontKey)
    assertEquals(EnglishFontOption.NUNITO.key, prefs.englishFontKey)
    assertEquals(FontSizeOption.EXTRA_LARGE.scale, prefs.fontSizeScale, 0.001f)
    assertFalse(prefs.tashkeelEnabled)
    assertEquals(ColorPaletteOption.PHOSPHOR.key, prefs.colorPaletteKey)
  }

  @Test
  fun `tashkeel helper keeps or strips Arabic diacritics accurately`() {
    val sample = "مَعاً نَحْوَ جِيلٍ مُتَعَلِّمٍ"
    assertEquals(sample, TashkeelHelper.formatArabic(sample, tashkeelEnabled = true))
    assertEquals("معا نحو جيل متعلم", TashkeelHelper.formatArabic(sample, tashkeelEnabled = false))
  }

  @Test
  fun `units and lessons tables start empty and cascade delete with unit`() = runTest {
    val repo = LocalCurriculumRepository(database.unitDao(), database.lessonDao())
    assertTrue(repo.observeUnits(Grade.GRADE_1, Subject.ARABIC).first().isEmpty())

    val unitId =
      repo.saveUnit(
        UnitEntity(
          bookId = null,
          grade = 1,
          subject = Subject.ARABIC.id,
          unitNumber = 1,
          title = "الوحدة الأولى",
          startPage = 5,
          endPage = 24,
          verificationStatus = VerificationStatus.GREEN,
        )
      )
    val units = repo.observeUnits(Grade.GRADE_1, Subject.ARABIC).first()
    assertEquals(1, units.size)
    // Repository forces YELLOW until officially verified
    assertEquals(VerificationStatus.YELLOW, units.first().verificationStatus)

    val lessonId =
      repo.saveLesson(
        LessonEntity(
          unitId = unitId,
          bookId = null,
          grade = 1,
          subject = Subject.ARABIC.id,
          lessonNumber = 1,
          title = "الدرس الأول",
          startPage = 6,
          endPage = 10,
          verificationStatus = VerificationStatus.GREEN,
        )
      )
    assertTrue(lessonId > 0L)
    assertEquals(1, repo.observeLessons(unitId).first().size)

    repo.deleteUnit(unitId)
    assertTrue(repo.observeUnits(Grade.GRADE_1, Subject.ARABIC).first().isEmpty())
    assertTrue(repo.observeLessons(unitId).first().isEmpty())
  }

  @Test
  fun `home progress calculates real percentage from read pages and starts at zero`() = runTest {
    val dataStore = GradePreferencesDataStore(context)
    val prefsRepo = DataStorePreferencesRepository(dataStore)
    val bookRepo = LocalBookRepository(context, database.bookDao(), PdfReaderEngine())

    prefsRepo.saveSelectedGrade(Grade.GRADE_2)
    val homeVm = HomeViewModel(prefsRepo, bookRepo)
    assertEquals(0, homeVm.uiState.first().readingProgressPercent)

    val id =
      bookRepo.saveBook(
        BookEntity(
          name = "الرياضيات",
          grade = 2,
          subject = Subject.MATH.id,
          part = "الجزء الأول",
          edition = "2024",
          source = "ملف من الجهاز",
          addedDate = System.currentTimeMillis(),
          verificationStatus = VerificationStatus.YELLOW,
          localFilePath = "/tmp/math2.pdf",
          lastReadPage = -1,
          totalPages = 10,
        )
      )
    assertEquals(0, homeVm.uiState.first { it.totalBooksInGrade == 1 }.readingProgressPercent)

    bookRepo.updateReadingProgress(id, page = 4, totalPages = 10)
    assertEquals(50, homeVm.uiState.first { it.readingProgressPercent == 50 }.readingProgressPercent)
    homeVm.viewModelScope.cancel()
  }

  @Test
  fun `add book viewmodel defaults new book to YELLOW`() = runTest {
    val dataStore = GradePreferencesDataStore(context)
    val prefsRepo = DataStorePreferencesRepository(dataStore)
    val bookRepo = LocalBookRepository(context, database.bookDao(), PdfReaderEngine())

    val viewModel = AddBookViewModel(prefsRepo, bookRepo, Subject.MATH)
    viewModel.onGradeSelected(Grade.GRADE_3)
    viewModel.onBookNameChanged("الرياضيات للصف الثالث")
    assertEquals(VerificationStatus.YELLOW, viewModel.uiState.value.verificationStatus)
    viewModel.viewModelScope.cancel()
  }

  @Test
  fun `stage 4 pdf verification validator enforces RED YELLOW and GREEN rules`() {
    val missingFile = File(context.cacheDir, "does_not_exist_${System.nanoTime()}.pdf")
    val missingResult = PdfVerificationValidator.evaluate(missingFile, pageCount = 1)
    assertEquals(VerificationStatus.RED, missingResult.status)

    val tempPdf = File(context.cacheDir, "sample_${System.nanoTime()}.pdf").apply {
      writeText("%PDF-1.4\n%sample test bytes")
    }
    try {
      val zeroPageResult = PdfVerificationValidator.evaluate(tempPdf, pageCount = 0)
      assertEquals(VerificationStatus.RED, zeroPageResult.status)

      val localResult = PdfVerificationValidator.evaluate(tempPdf, pageCount = 12)
      assertEquals(VerificationStatus.YELLOW, localResult.status)
      assertEquals(64, localResult.sha256.length)

      val matchedResult =
        PdfVerificationValidator.evaluate(
          file = tempPdf,
          pageCount = 12,
          expectedOfficialSha256 = localResult.sha256,
        )
      assertEquals(VerificationStatus.GREEN, matchedResult.status)

      val mismatchedResult =
        PdfVerificationValidator.evaluate(
          file = tempPdf,
          pageCount = 12,
          expectedOfficialSha256 = "0".repeat(64),
        )
      assertEquals(VerificationStatus.RED, mismatchedResult.status)
    } finally {
      tempPdf.delete()
    }
  }

  @Test
  fun `stage 4 pages content versions and audio repository start honest and store records`() =
    runTest {
      val bookRepo =
        LocalBookRepository(
          context = context,
          bookDao = database.bookDao(),
          pdfReaderEngine = PdfReaderEngine(),
          pageDao = database.pageDao(),
          assetDao = database.curriculumAssetDao(),
        )
      val curriculumRepo =
        LocalCurriculumRepository(
          unitDao = database.unitDao(),
          lessonDao = database.lessonDao(),
          pageDao = database.pageDao(),
          assetDao = database.curriculumAssetDao(),
        )
      val audioRepo = LocalAudioRepository(context, database.audioRecordingDao())

      assertTrue(audioRepo.observeByGradeAndSubject(Grade.GRADE_1, Subject.QURAN).first().isEmpty())

      val bookId =
        bookRepo.saveBook(
          BookEntity(
            name = "القرآن الكريم",
            grade = 1,
            subject = Subject.QURAN.id,
            part = "الجزء الأول",
            edition = "2024",
            source = "ملف من الجهاز",
            addedDate = 1700000000000L,
            verificationStatus = VerificationStatus.YELLOW,
            localFilePath = "/tmp/quran1.pdf",
            totalPages = 20,
            sha256 = "abc123",
          )
        )
      val savedBook = bookRepo.getBookById(bookId)
      assertTrue(savedBook?.stableId?.startsWith("book_g1_quran_") == true)

      val versions = curriculumRepo.observeContentVersions(bookId).first()
      assertEquals(1, versions.size)
      assertEquals("abc123", versions.first().sha256)

      curriculumRepo.savePageText(
        bookId = bookId,
        pageNumber = 1,
        extractedText = "نص الصفحة الأولى",
        summaryNote = "ملخص",
      )
      val savedPage = curriculumRepo.observePage(bookId, 1).first()
      assertEquals("نص الصفحة الأولى", savedPage?.extractedText)
      assertEquals(StableIdGenerator.pageId(bookId, 1), savedPage?.stableId)
    }

  @Test
  fun `stage 5 reader viewmodel switches 3 display modes and orientation`() = runTest {
    val dataStore = GradePreferencesDataStore(context)
    val prefsRepo = DataStorePreferencesRepository(dataStore)
    val bookRepo = LocalBookRepository(context, database.bookDao(), PdfReaderEngine())
    val readerVm =
      PdfReaderViewModel(
        bookId = 9999L,
        bookRepository = bookRepo,
        preferencesRepository = prefsRepo,
        pdfReaderEngine = PdfReaderEngine(),
      )

    assertEquals(ReaderDisplayMode.PAPER_BOOK, readerVm.uiState.value.displayMode)
    readerVm.setDisplayMode(ReaderDisplayMode.FLAT_PDF)
    assertEquals(ReaderDisplayMode.FLAT_PDF, readerVm.uiState.value.displayMode)
    readerVm.setDisplayMode(ReaderDisplayMode.MOBILE_COMFORT)
    assertEquals(ReaderDisplayMode.MOBILE_COMFORT, readerVm.uiState.value.displayMode)

    assertEquals(ReaderOrientation.HORIZONTAL, readerVm.uiState.value.orientation)
    readerVm.toggleOrientation()
    assertEquals(ReaderOrientation.VERTICAL, readerVm.uiState.value.orientation)
    readerVm.viewModelScope.cancel()
  }

  @Test
  fun `stage 7 placeholder ai tutor stays curriculum-grounded and clears history`() = runTest {
    val tutorRepo =
      CurriculumAwarePlaceholderAiRepository(
        messageDao = database.aiTutorMessageDao(),
        bookDao = database.bookDao(),
        unitDao = database.unitDao(),
      )
    assertFalse(tutorRepo.isCloudAiEnabled)

    val reply =
      tutorRepo.sendMessage(
        grade = Grade.GRADE_4,
        subject = Subject.SCIENCE,
        mode = TutorMode.SCHOOL_EXPLANATION,
        intent = TutorPromptIntent.EXPLAIN,
        userPrompt = "اشرح لي الدرس",
        lessonPageText = null,
      )
    assertTrue(reply.isPlaceholder)
    assertEquals(0, reply.usedApprovedBookCount)
    assertTrue(reply.text.contains("Firebase AI Logic"))
    assertTrue(reply.text.contains("لا يوجد كتاب رسمي معتمد"))

    val messages = tutorRepo.observeMessages(Grade.GRADE_4, Subject.SCIENCE).first()
    assertEquals(2, messages.size)
    assertEquals("USER", messages[0].role)
    assertEquals("ASSISTANT", messages[1].role)
    assertTrue(messages[1].isPlaceholder)

    tutorRepo.clearConversation(Grade.GRADE_4, Subject.SCIENCE)
    assertTrue(tutorRepo.observeMessages(Grade.GRADE_4, Subject.SCIENCE).first().isEmpty())
  }

  @Test
  fun `pdf url validator unwraps yemenbooks wrapper rejects unsafe schemes and blocks private hosts`() {
    val wrapped =
      "https://www.yemenbooks.com/p/download.html?download=https%3A%2F%2Fs1.yemen-books.com%2Fapp%2Fopen.php%3Fbook%3D437"
    val unwrapped = PdfUrlValidator.unwrapAndNormalize(wrapped)
    assertEquals("https://s1.yemen-books.com/app/open.php?book=437", unwrapped)

    val valid = PdfUrlValidator.validateUrlSyntax(wrapped)
    assertTrue(valid.isSuccess)
    assertEquals("s1.yemen-books.com", valid.getOrThrow().host)
    assertEquals(
      "كتاب_رقم_437",
      PdfUrlValidator.sanitizeDisplayName(null, valid.getOrThrow()),
    )

    assertTrue(PdfUrlValidator.validateUrlSyntax("http://example.com/book.pdf").isFailure)
    assertTrue(PdfUrlValidator.validateUrlSyntax("file:///etc/passwd").isFailure)
    assertTrue(PdfUrlValidator.validateUrlSyntax("javascript:alert(1)").isFailure)
    assertTrue(PdfUrlValidator.validateUrlSyntax("https://localhost/book.pdf").isFailure)
    assertTrue(PdfUrlValidator.validateUrlSyntax("https://127.0.0.1/book.pdf").isFailure)
    assertTrue(PdfUrlValidator.validateUrlSyntax("https://169.254.169.254/latest").isFailure)
    assertTrue(PdfUrlValidator.validateUrlSyntax("https://192.168.1.10/book.pdf").isFailure)

    val htmlSample =
      """<html><body><a href="https://s1.yemen-books.com/app/open.php?book=437&amp;dl=1">Download</a></body></html>"""
    val extracted =
      PdfUrlDownloader().extractPdfOrDownloadUrlFromHtml(
        java.net.URL("https://www.yemenbooks.com/p/download.html"),
        htmlSample,
      )
    assertEquals("https://s1.yemen-books.com/app/open.php?book=437&dl=1", extracted)
  }

  @Test
  fun `official grade 1 arabic part 1 catalog seeds 6 units 61 lessons idempotently and links on book save`() =
    runTest {
      val unitDao = database.unitDao()
      val lessonDao = database.lessonDao()
      val bookDao = database.bookDao()

      com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.seedIfMissing(
        unitDao = unitDao,
        lessonDao = lessonDao,
        bookDao = bookDao,
      )
      // Calling twice must be idempotent
      com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.seedIfMissing(
        unitDao = unitDao,
        lessonDao = lessonDao,
        bookDao = bookDao,
      )

      val units = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first()
      assertEquals(6, units.size)
      assertEquals("الوحدة الأولى: التهيئة", units[0].title)
      assertEquals(12, units[0].printedStartPage)
      assertEquals(13, units[0].startPage)
      assertEquals(0, units[0].printedEndPage)
      assertEquals(0, units[0].endPage)
      assertFalse(units[0].isPageMappingConfirmed)
      assertEquals(VerificationStatus.YELLOW, units[0].verificationStatus)
      assertTrue(com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.correctionChangelog.size >= 15)

      val allLessons = units.flatMap { lessonDao.getLessonsByUnit(it.id).first() }
      assertEquals(61, allLessons.size)

      val alefLesson = allLessons.first { it.title == "حرف ( أ )" }
      assertEquals(30, alefLesson.printedStartPage)
      assertEquals(31, alefLesson.startPage)

      val kasrBulletLesson =
        allLessons.first { it.title == "الحروف الهجائية متحركة بالكسر ( إِ - خِ )" }
      assertEquals(140, kasrBulletLesson.printedStartPage)
      assertEquals(141, kasrBulletLesson.startPage)

      val unit6 = units[5]
      assertEquals("الوحدة السادسة: الحروف الهجائية ساكنة", unit6.title)
      assertEquals(168, unit6.printedStartPage)
      assertEquals(0, unit6.printedEndPage)
      assertEquals(169, unit6.startPage)
      assertEquals(0, unit6.endPage)
      assertFalse(unit6.isPageMappingConfirmed)

      val unit6Eval = allLessons.last()
      assertEquals("تقويم الوحدة السادسة", unit6Eval.title)
      assertEquals(176, unit6Eval.printedStartPage)
      assertEquals(0, unit6Eval.printedEndPage)
      assertEquals(177, unit6Eval.startPage)
      assertEquals(0, unit6Eval.endPage)

      // Saving the Grade 1 Arabic book must auto-link bookId to all 6 units and 61 lessons
      val bookRepo =
        LocalBookRepository(
          context = context,
          bookDao = bookDao,
          pdfReaderEngine = PdfReaderEngine(),
          unitDao = unitDao,
          lessonDao = lessonDao,
        )
      val savedBookId =
        bookRepo.saveBook(
          BookEntity(
            name = "لغتي العربية – الجزء الأول",
            grade = 1,
            subject = Subject.ARABIC.id,
            part = "الجزء الأول",
            edition = "رسمي",
            source = "رابط رسمي",
            addedDate = 1700000000000L,
            verificationStatus = VerificationStatus.YELLOW,
            localFilePath = "/tmp/g1_arabic_p1.pdf",
            totalPages = 182,
          )
        )

      val linkedUnits = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first()
      assertTrue(linkedUnits.all { it.bookId == savedBookId })
      val linkedLessons = linkedUnits.flatMap { lessonDao.getLessonsByUnit(it.id).first() }
      assertTrue(linkedLessons.all { it.bookId == savedBookId })

      // BookDao orders الجزء الأول before الجزء الثاني
      val part2Id =
        bookRepo.saveBook(
          BookEntity(
            name = "لغتي العربية – الجزء الثاني",
            grade = 1,
            subject = Subject.ARABIC.id,
            part = "الجزء الثاني",
            edition = "رسمي",
            source = "رابط رسمي",
            addedDate = 1800000000000L,
            verificationStatus = VerificationStatus.YELLOW,
            localFilePath = "/tmp/g1_arabic_p2.pdf",
            totalPages = 160,
          )
        )
      val orderedBooks = bookDao.getBooksByGradeAndSubject(1, Subject.ARABIC.id).first()
      assertEquals(listOf(savedBookId, part2Id), orderedBooks.map { it.id })

      // Deleting the first book and saving a replacement re-links all 6 units and 61 lessons
      bookDao.deleteBookById(savedBookId)
      val replacementId =
        bookRepo.saveBook(
          BookEntity(
            name = "لغتي العربية – الجزء الأول (مجدد)",
            grade = 1,
            subject = Subject.ARABIC.id,
            part = "الجزء الأول",
            edition = "رسمي",
            source = "رابط رسمي",
            addedDate = 1900000000000L,
            verificationStatus = VerificationStatus.YELLOW,
            localFilePath = "/tmp/g1_arabic_p1_v2.pdf",
            totalPages = 182,
          )
        )
      val relinkedUnits = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first()
      assertTrue(relinkedUnits.all { it.bookId == replacementId })
      val relinkedLessons = relinkedUnits.flatMap { lessonDao.getLessonsByUnit(it.id).first() }
      assertTrue(relinkedLessons.all { it.bookId == replacementId })
    }

  @Test
  fun `autoStartDownload on official book URL downloads saves and orders units and lessons automatically`() =
    runTest {
      val unitDao = database.unitDao()
      val lessonDao = database.lessonDao()
      val bookDao = database.bookDao()
      com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.seedIfMissing(
        unitDao = unitDao,
        lessonDao = lessonDao,
        bookDao = bookDao,
      )

      val prefsRepo = DataStorePreferencesRepository(GradePreferencesDataStore(context))
      // Even if grade 5 is selected in prefs, official Grade 1 Arabic link must resolve to Grade 1 Arabic
      prefsRepo.saveSelectedGrade(Grade.GRADE_5)

      val realRepo =
        LocalBookRepository(
          context = context,
          bookDao = bookDao,
          pdfReaderEngine = PdfReaderEngine(),
          pageDao = database.pageDao(),
          assetDao = database.curriculumAssetDao(),
          unitDao = unitDao,
          lessonDao = lessonDao,
        )

      val tempDownloadedPdf = File(context.cacheDir, "mock_g1_ar_${System.nanoTime()}.pdf").apply {
        writeText("%PDF-1.4\n%test")
      }
      val fakeRepo =
        object : com.example.repository.BookRepository by realRepo {
          override suspend fun importAndInspectPdfFromUrl(
            rawUrl: String
          ): Result<com.example.repository.ImportedPdfPreview> =
            Result.success(
              com.example.repository.ImportedPdfPreview(
                originalFileName = "كتاب_رقم_437",
                localFilePath = tempDownloadedPdf.absolutePath,
                inspection =
                  com.example.reader.PdfInspectionResult(
                    isValidPdf = true,
                    pageCount = 182,
                    fileSizeBytes = tempDownloadedPdf.length(),
                    sha256 = "f".repeat(64),
                    verificationStatus = VerificationStatus.YELLOW,
                    verificationNotes = "تم تنزيل الكتاب",
                  ),
              )
            )
        }

      try {
        val vm =
          AddBookViewModel(
            preferencesRepository = prefsRepo,
            bookRepository = fakeRepo,
            initialSubject = Subject.ARABIC,
            initialPdfUrl = com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.OFFICIAL_BOOK_URL,
            autoStartDownload = true,
          )

        val outcome = vm.uiState.first { it.savedBookResult != null }.savedBookResult!!
        assertEquals(Grade.GRADE_1, outcome.grade)
        assertEquals(Subject.ARABIC, outcome.subject)
        assertTrue(outcome.hasCatalogUnits)

        val savedBook = bookDao.getBookById(outcome.bookId)!!
        assertEquals("لغتي العربية – الجزء الأول", savedBook.name)
        assertEquals("الجزء الأول", savedBook.part)
        assertEquals(182, savedBook.totalPages)

        val linkedUnits = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first()
        assertEquals(6, linkedUnits.size)
        assertEquals(listOf(1, 2, 3, 4, 5, 6), linkedUnits.map { it.unitNumber })
        assertTrue(linkedUnits.all { it.bookId == outcome.bookId })
        val linkedLessons = linkedUnits.flatMap { lessonDao.getLessonsByUnit(it.id).first() }
        assertEquals(61, linkedLessons.size)
        assertTrue(linkedLessons.all { it.bookId == outcome.bookId })
        vm.viewModelScope.cancel()
      } finally {
        tempDownloadedPdf.delete()
      }
    }

  @Test
  fun `pdf url downloader extracts google drive confirmation form and resolves part 2 catalog url`() {
    val part2Url = com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.OFFICIAL_BOOK_URL
    val resolvedSpec = com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.resolveByUrl(part2Url)
    assertEquals("لغتي العربية – الجزء الثاني", resolvedSpec?.bookName)
    assertEquals("الجزء الثاني", resolvedSpec?.part)

    val driveScanHtml =
      """
      <html><body>
        <form id="download-form" action="https://drive.usercontent.google.com/download" method="get">
          <input type="hidden" name="id" value="1yzmwjiD_3fKjP7T6eiMqy5BULWm22hdx">
          <input type="hidden" name="export" value="download">
          <input type="hidden" name="confirm" value="t">
          <input type="hidden" name="uuid" value="abc-123">
        </form>
      </body></html>
      """.trimIndent()
    val extracted =
      PdfUrlDownloader().extractPdfOrDownloadUrlFromHtml(
        java.net.URL(part2Url),
        driveScanHtml,
      )
    assertEquals(
      "https://drive.usercontent.google.com/download?id=1yzmwjiD_3fKjP7T6eiMqy5BULWm22hdx&export=download&confirm=t&uuid=abc-123",
      extracted,
    )
    assertTrue(PdfUrlValidator.validateUrlSyntax(extracted!!).isSuccess)
  }

  @Test
  fun `official grade 1 arabic part 2 catalog seeds 4 sections 19 items preserves order and isolates linking from part 1`() =
    runTest {
      val unitDao = database.unitDao()
      val lessonDao = database.lessonDao()
      val bookDao = database.bookDao()

      com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.seedIfMissing(unitDao, lessonDao, bookDao)
      com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.seedIfMissing(unitDao, lessonDao, bookDao)
      // Verify idempotency
      com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.seedIfMissing(unitDao, lessonDao, bookDao)

      val allUnits = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first()
      assertEquals(10, allUnits.size)
      // Ordered cleanly: Part 1 (units 1..6) then Part 2 (sections 0, 5, 6, 7)
      assertEquals(listOf(1, 2, 3, 4, 5, 6, 0, 5, 6, 7), allUnits.map { it.unitNumber })

      val part1Units = allUnits.filter { it.part == "الجزء الأول" }
      val part2Units = allUnits.filter { it.part == "الجزء الثاني" }
      assertEquals(6, part1Units.size)
      assertEquals(4, part2Units.size)

      assertEquals(5, com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.TOC_PRINTED_PAGE)
      assertEquals(6, com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.TOC_PDF_PAGE)
      assertEquals(130, com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.OBSERVED_PDF_TOTAL_PAGES)
      assertEquals("alktab24.online", com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.OBSERVED_SOURCE_SITE)
      assertFalse(com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.IS_OFFICIAL_SOURCE_VERIFIED)

      val part2Lessons = part2Units.flatMap { lessonDao.getLessonsByUnit(it.id).first() }
      assertEquals(19, part2Lessons.size)
      assertTrue(part2Units.all { it.startPage == 0 && it.endPage == 0 && it.printedEndPage == 0 && !it.isPageMappingConfirmed })
      assertTrue(part2Lessons.all { it.startPage == 0 && it.endPage == 0 && it.printedEndPage == 0 && !it.isPageMappingConfirmed })

      val tasdeer = part2Lessons.first { it.stableId == "g1_arabic_p2_u0_l1" }
      assertEquals("تَصْدِير", tasdeer.title)
      assertEquals(3, tasdeer.printedStartPage)

      val fustan = part2Lessons.first { it.stableId == "g1_arabic_p2_u5_l1" }
      assertEquals("الدَّرْسُ الأَوَّلُ: الفُسْتَانُ جَمِيلٌ", fustan.title)
      assertEquals(7, fustan.printedStartPage)

      val nawal = part2Lessons.first { it.stableId == "g1_arabic_p2_u6_l1" }
      assertEquals(48, nawal.printedStartPage)

      val unit7 = part2Units.last()
      assertEquals("الوَحْدَةُ السَّابِعَةُ", unit7.title)
      assertEquals(83, unit7.printedStartPage)

      val unit7Eval = part2Lessons.last()
      assertEquals("الدَّرْسُ السَّادِسُ: تَقْوِيمُ الوَحْدَةِ السَّابِعَةِ", unit7Eval.title)
      assertEquals(116, unit7Eval.printedStartPage)

      // Verify seedIfMissing clears previously generalized +1 or inferred end pages in place without touching Part 1
      val modifiedFustan =
        fustan.copy(printedEndPage = 13, startPage = 8, endPage = 14)
      lessonDao.insertLesson(modifiedFustan)
      val p2Repairs =
        com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.seedIfMissing(
          unitDao = unitDao,
          lessonDao = lessonDao,
          bookDao = bookDao,
        )
      assertEquals(1, p2Repairs.size)
      val repairedFustan = lessonDao.getLessonByStableId("g1_arabic_p2_u5_l1")!!
      assertEquals(modifiedFustan.id, repairedFustan.id)
      assertEquals(0, repairedFustan.printedEndPage)
      assertEquals(0, repairedFustan.startPage)
      assertEquals(0, repairedFustan.endPage)
      assertFalse(repairedFustan.isPageMappingConfirmed)

      // Save ONLY Part 2 book -> must link ONLY Part 2 units/lessons, leaving Part 1 unlinked
      val bookRepo =
        LocalBookRepository(
          context = context,
          bookDao = bookDao,
          pdfReaderEngine = PdfReaderEngine(),
          unitDao = unitDao,
          lessonDao = lessonDao,
        )
      val part2BookId =
        bookRepo.saveBook(
          BookEntity(
            name = "لغتي العربية – الجزء الثاني",
            grade = 1,
            subject = Subject.ARABIC.id,
            part = "الجزء الثاني",
            edition = "رسمي",
            source = "رابط رسمي",
            addedDate = 1700000000000L,
            verificationStatus = VerificationStatus.YELLOW,
            localFilePath = "/tmp/g1_arabic_p2.pdf",
            totalPages = 130,
          )
        )

      val afterPart2Units = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first()
      assertTrue(afterPart2Units.filter { it.part == "الجزء الثاني" }.all { it.bookId == part2BookId })
      assertTrue(afterPart2Units.filter { it.part == "الجزء الأول" }.all { it.bookId == null })
      val afterPart2Lessons =
        afterPart2Units.filter { it.part == "الجزء الثاني" }.flatMap {
          lessonDao.getLessonsByUnit(it.id).first()
        }
      assertTrue(afterPart2Lessons.all { it.bookId == part2BookId })
    }

  @Test
  fun `autoStartDownload on official grade 1 arabic part 2 Drive URL saves and links only part 2`() =
    runTest {
      val unitDao = database.unitDao()
      val lessonDao = database.lessonDao()
      val bookDao = database.bookDao()
      com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.seedIfMissing(unitDao, lessonDao, bookDao)
      com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.seedIfMissing(unitDao, lessonDao, bookDao)

      val prefsRepo = DataStorePreferencesRepository(GradePreferencesDataStore(context))
      prefsRepo.saveSelectedGrade(Grade.GRADE_6)

      val realRepo =
        LocalBookRepository(
          context = context,
          bookDao = bookDao,
          pdfReaderEngine = PdfReaderEngine(),
          pageDao = database.pageDao(),
          assetDao = database.curriculumAssetDao(),
          unitDao = unitDao,
          lessonDao = lessonDao,
        )

      val tempPdf = File(context.cacheDir, "mock_g1_ar_p2_${System.nanoTime()}.pdf").apply {
        writeText("%PDF-1.4\n%test part 2")
      }
      val fakeRepo =
        object : com.example.repository.BookRepository by realRepo {
          override suspend fun importAndInspectPdfFromUrl(
            rawUrl: String
          ): Result<com.example.repository.ImportedPdfPreview> =
            Result.success(
              com.example.repository.ImportedPdfPreview(
                originalFileName = "لغتي_العربية_ج2.pdf",
                localFilePath = tempPdf.absolutePath,
                inspection =
                  com.example.reader.PdfInspectionResult(
                    isValidPdf = true,
                    pageCount = 130,
                    fileSizeBytes = tempPdf.length(),
                    sha256 = "b".repeat(64),
                    verificationStatus = VerificationStatus.YELLOW,
                    verificationNotes = "تم تنزيل الجزء الثاني",
                  ),
              )
            )
        }

      try {
        val vm =
          AddBookViewModel(
            preferencesRepository = prefsRepo,
            bookRepository = fakeRepo,
            initialSubject = Subject.ARABIC,
            initialPdfUrl = com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.OFFICIAL_BOOK_URL,
            autoStartDownload = true,
          )

        val outcome = vm.uiState.first { it.savedBookResult != null }.savedBookResult!!
        assertEquals(Grade.GRADE_1, outcome.grade)
        assertEquals(Subject.ARABIC, outcome.subject)
        assertTrue(outcome.hasCatalogUnits)

        val savedBook = bookDao.getBookById(outcome.bookId)!!
        assertEquals("لغتي العربية – الجزء الثاني", savedBook.name)
        assertEquals("الجزء الثاني", savedBook.part)
        assertEquals(130, savedBook.totalPages)

        val units = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first()
        val linkedP2 = units.filter { it.part == "الجزء الثاني" }
        val unlinkedP1 = units.filter { it.part == "الجزء الأول" }
        assertEquals(4, linkedP2.size)
        assertTrue(linkedP2.all { it.bookId == outcome.bookId })
        assertTrue(unlinkedP1.all { it.bookId == null })
        vm.viewModelScope.cancel()
      } finally {
        tempPdf.delete()
      }
    }

  @Test
  fun `part 1 seedIfMissing repairs legacy wrong OCR titles in place preserves IDs and never touches part 2`() =
    runTest {
      val unitDao = database.unitDao()
      val lessonDao = database.lessonDao()
      val bookDao = database.bookDao()

      val part1BookId =
        bookDao.insertBook(
          BookEntity(
            name = "لغتي العربية – الجزء الأول",
            grade = 1,
            subject = Subject.ARABIC.id,
            part = "الجزء الأول",
            edition = "رسمي",
            source = "ملف محلي",
            addedDate = 1700000000000L,
            verificationStatus = VerificationStatus.YELLOW,
            localFilePath = "/tmp/p1.pdf",
            totalPages = 182,
          )
        )

      // Seed Part 2 first so we verify it stays completely untouched
      com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.seedIfMissing(unitDao, lessonDao, bookDao)

      // Insert legacy corrupted Part 1 unit 5 and wrong OCR lessons matching the old mistakes
      val u1Id =
        unitDao.insertUnit(
          UnitEntity(
            stableId = "g1_arabic_p1_unit_1",
            bookId = part1BookId,
            grade = 1,
            subject = Subject.ARABIC.id,
            unitNumber = 1,
            title = "الوحدة الأولى: التهيئة",
            startPage = 13,
            endPage = 29,
            printedStartPage = 12,
            printedEndPage = 28,
            isPageMappingConfirmed = true,
            part = "الجزء الأول",
          )
        )
      val u5Id =
        unitDao.insertUnit(
          UnitEntity(
            stableId = "g1_arabic_p1_unit_5",
            bookId = part1BookId,
            grade = 1,
            subject = Subject.ARABIC.id,
            unitNumber = 5,
            title = "الوحدة الخامسة (قديمة)",
            startPage = 127,
            endPage = 168,
            printedStartPage = 126,
            printedEndPage = 167,
            isPageMappingConfirmed = true,
            part = "الجزء الأول",
          )
        )
      val u6Id =
        unitDao.insertUnit(
          UnitEntity(
            stableId = "g1_arabic_p1_unit_6",
            bookId = part1BookId,
            grade = 1,
            subject = Subject.ARABIC.id,
            unitNumber = 6,
            title = "الوحدة السادسة: الحروف الهجائية ساكنة",
            startPage = 169,
            endPage = 177,
            printedStartPage = 168,
            printedEndPage = 176,
            isPageMappingConfirmed = false,
            part = "الجزء الأول",
          )
        )

      val corruptedLessonIds =
        listOf(
          lessonDao.insertLesson(
            LessonEntity(
              stableId = "g1_arabic_p1_u1_l2",
              unitId = u1Id,
              bookId = part1BookId,
              grade = 1,
              subject = Subject.ARABIC.id,
              lessonNumber = 2,
              title = "في السنة",
              startPage = 15,
              endPage = 17,
              printedStartPage = 14,
              printedEndPage = 16,
              part = "الجزء الأول",
            )
          ),
          lessonDao.insertLesson(
            LessonEntity(
              stableId = "g1_arabic_p1_u1_l4",
              unitId = u1Id,
              bookId = part1BookId,
              grade = 1,
              subject = Subject.ARABIC.id,
              lessonNumber = 4,
              title = "كريكيت",
              startPage = 20,
              endPage = 21,
              printedStartPage = 19,
              printedEndPage = 20,
              part = "الجزء الأول",
            )
          ),
          lessonDao.insertLesson(
            LessonEntity(
              stableId = "g1_arabic_p1_u5_l5",
              unitId = u5Id,
              bookId = part1BookId,
              grade = 1,
              subject = Subject.ARABIC.id,
              lessonNumber = 5,
              title = "مرحاض",
              startPage = 138,
              endPage = 138,
              printedStartPage = 137,
              printedEndPage = 137,
              part = "الجزء الأول",
            )
          ),
          lessonDao.insertLesson(
            LessonEntity(
              stableId = "g1_arabic_p1_u6_l4",
              unitId = u6Id,
              bookId = part1BookId,
              grade = 1,
              subject = Subject.ARABIC.id,
              lessonNumber = 4,
              title = "بيبسي",
              startPage = 176,
              endPage = 176,
              printedStartPage = 175,
              printedEndPage = 175,
              part = "الجزء الأول",
            )
          ),
        )

      val repairs =
        com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.seedIfMissing(
          unitDao = unitDao,
          lessonDao = lessonDao,
          bookDao = bookDao,
        )

      assertEquals(5, repairs.size)
      assertEquals("الوحدة الخامسة: الحروف الهجائية مع الحركات", unitDao.getUnitByStableId("g1_arabic_p1_unit_5")!!.title)

      val fixedL2 = lessonDao.getLessonByStableId("g1_arabic_p1_u1_l2")!!
      val fixedL4 = lessonDao.getLessonByStableId("g1_arabic_p1_u1_l4")!!
      val fixedU5L5 = lessonDao.getLessonByStableId("g1_arabic_p1_u5_l5")!!
      val fixedU6L4 = lessonDao.getLessonByStableId("g1_arabic_p1_u6_l4")!!

      // Exact corrected titles while keeping original row IDs and bookId link
      assertEquals(corruptedLessonIds[0], fixedL2.id)
      assertEquals("في المدرسة", fixedL2.title)
      assertEquals(part1BookId, fixedL2.bookId)
      assertEquals(0, fixedL2.printedEndPage)
      assertEquals(0, fixedL2.endPage)
      assertFalse(fixedL2.isPageMappingConfirmed)

      assertEquals("أعمالي اليومية", fixedL4.title)
      assertEquals("الأمانة", fixedU5L5.title)
      assertEquals("الغذاء السليم", fixedU6L4.title)

      // All 61 Part 1 lessons have zero invented end pages and unconfirmed PDF mapping
      val p1Units = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first().filter { it.part == "الجزء الأول" }
      assertEquals(6, p1Units.size)
      val p1Lessons = p1Units.flatMap { lessonDao.getLessonsByUnit(it.id).first() }
      assertEquals(61, p1Lessons.size)
      assertTrue(p1Lessons.all { it.printedEndPage == 0 && it.endPage == 0 && !it.isPageMappingConfirmed })

      // Verify Part 2 remained completely isolated and unmodified (4 sections, 19 items, still unlinked to p1)
      val p2Units = unitDao.getUnitsByGradeAndSubject(1, Subject.ARABIC.id).first().filter { it.part == "الجزء الثاني" }
      assertEquals(4, p2Units.size)
      assertTrue(p2Units.all { it.bookId == null })
      val p2Lessons = p2Units.flatMap { lessonDao.getLessonsByUnit(it.id).first() }
      assertEquals(19, p2Lessons.size)
      assertEquals(0, (p1Lessons.map { it.stableId }.intersect(p2Lessons.map { it.stableId }.toSet())).size)
    }

  @Test
  fun `opening linked Part 1 lessons loads corresponding book page in PdfReaderViewModel`() =
    runTest {
      val unitDao = database.unitDao()
      val lessonDao = database.lessonDao()
      val bookDao = database.bookDao()
      com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.seedIfMissing(unitDao, lessonDao, bookDao)

      val tempPdf = File(context.cacheDir, "reader_test_${System.nanoTime()}.pdf").apply {
        writeText("%PDF-1.4\n%test")
      }
      val bookRepo =
        LocalBookRepository(
          context = context,
          bookDao = bookDao,
          pdfReaderEngine = PdfReaderEngine(),
          unitDao = unitDao,
          lessonDao = lessonDao,
        )
      val savedBookId =
        bookRepo.saveBook(
          BookEntity(
            name = "لغتي العربية – الجزء الأول",
            grade = 1,
            subject = Subject.ARABIC.id,
            part = "الجزء الأول",
            edition = "رسمي",
            source = "ملف محلي",
            addedDate = 1700000000000L,
            verificationStatus = VerificationStatus.YELLOW,
            localFilePath = tempPdf.absolutePath,
            totalPages = 182,
          )
        )

      try {
        val fakeReaderEngine =
          object : PdfReaderEngine() {
            override suspend fun inspectPdf(file: File): com.example.reader.PdfInspectionResult =
              com.example.reader.PdfInspectionResult(
                isValidPdf = true,
                pageCount = 182,
                fileSizeBytes = tempPdf.length(),
                sha256 = "e".repeat(64),
                verificationStatus = VerificationStatus.YELLOW,
              )

            override suspend fun renderPage(
              file: File,
              pageIndex: Int,
              targetWidthPx: Int,
            ): android.graphics.Bitmap =
              android.graphics.Bitmap.createBitmap(10, 10, android.graphics.Bitmap.Config.ARGB_8888)
          }

        val prefsRepo = DataStorePreferencesRepository(GradePreferencesDataStore(context))
        val targetLesson = lessonDao.getLessonByStableId("g1_arabic_p1_u6_l4")!! // الغذاء السليم (175 printed, 176 tentative PDF)
        assertEquals(savedBookId, targetLesson.bookId)

        val readerVm =
          PdfReaderViewModel(
            bookId = targetLesson.bookId!!,
            initialPage = (targetLesson.startPage - 1).coerceAtLeast(0),
            bookRepository = bookRepo,
            preferencesRepository = prefsRepo,
            pdfReaderEngine = fakeReaderEngine,
          )

        val readerState = readerVm.uiState.first { !it.isLoading }
        assertNull(readerState.errorMessage)
        assertEquals(savedBookId, readerState.book?.id)
        assertEquals(182, readerState.totalPages)
        // Printed 175 -> tentative PDF 176 -> 0-based page index 175
        assertEquals(175, readerState.currentPageIndex)
        readerVm.viewModelScope.cancel()
      } finally {
        tempPdf.delete()
      }
    }
}
