package com.example.data

import android.content.Context
import com.example.audio.AudioPlaybackEngine
import com.example.data.catalog.OfficialGrade1ArabicPart1Catalog
import com.example.data.catalog.OfficialGrade1ArabicPart2Catalog
import com.example.data.datastore.GradePreferencesDataStore
import com.example.database.AppDatabase
import com.example.downloader.BookDownloader
import com.example.downloader.OfficialSourceDownloader
import com.example.reader.PdfReaderEngine
import com.example.repository.AiTutorRepository
import com.example.repository.AudioRepository
import com.example.repository.BookRepository
import com.example.repository.CurriculumAwarePlaceholderAiRepository
import com.example.repository.CurriculumRepository
import com.example.repository.DataStorePreferencesRepository
import com.example.repository.LocalAudioRepository
import com.example.repository.LocalBookRepository
import com.example.repository.LocalCurriculumRepository
import com.example.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer private constructor(context: Context) {
  private val appContext = context.applicationContext
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val dataStore = GradePreferencesDataStore(appContext)
  private val database = AppDatabase.getInstance(appContext)

  val pdfReaderEngine: PdfReaderEngine = PdfReaderEngine()
  val bookDownloader: BookDownloader = OfficialSourceDownloader()
  val audioPlaybackEngine: AudioPlaybackEngine = AudioPlaybackEngine(appContext)

  val preferencesRepository: PreferencesRepository = DataStorePreferencesRepository(dataStore)
  val bookRepository: BookRepository =
    LocalBookRepository(
      context = appContext,
      bookDao = database.bookDao(),
      pdfReaderEngine = pdfReaderEngine,
      pageDao = database.pageDao(),
      assetDao = database.curriculumAssetDao(),
      unitDao = database.unitDao(),
      lessonDao = database.lessonDao(),
    )
  val curriculumRepository: CurriculumRepository =
    LocalCurriculumRepository(
      unitDao = database.unitDao(),
      lessonDao = database.lessonDao(),
      pageDao = database.pageDao(),
      assetDao = database.curriculumAssetDao(),
    )
  val audioRepository: AudioRepository =
    LocalAudioRepository(
      context = appContext,
      audioRecordingDao = database.audioRecordingDao(),
    )
  val aiTutorRepository: AiTutorRepository =
    CurriculumAwarePlaceholderAiRepository(
      messageDao = database.aiTutorMessageDao(),
      bookDao = database.bookDao(),
      unitDao = database.unitDao(),
    )

  init {
    appScope.launch {
      OfficialGrade1ArabicPart1Catalog.seedIfMissing(
        unitDao = database.unitDao(),
        lessonDao = database.lessonDao(),
        bookDao = database.bookDao(),
      )
      OfficialGrade1ArabicPart2Catalog.seedIfMissing(
        unitDao = database.unitDao(),
        lessonDao = database.lessonDao(),
        bookDao = database.bookDao(),
      )
    }
  }

  companion object {
    @Volatile private var instance: AppContainer? = null

    fun getInstance(context: Context): AppContainer =
      instance
        ?: synchronized(this) {
          instance ?: AppContainer(context.applicationContext).also { instance = it }
        }
  }
}
