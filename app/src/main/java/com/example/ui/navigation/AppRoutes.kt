package com.example.ui.navigation

import android.net.Uri

object AppRoutes {
  const val SPLASH = "splash"
  const val GRADE_SELECTION = "grade_selection?allowBack={allowBack}"
  const val HOME = "home"
  const val LIBRARY = "library"
  const val SUBJECT_BOOKS = "subject_books/{subjectId}?tab={tab}"
  const val UNIT_LESSONS = "unit_lessons/{unitId}"
  const val ADD_BOOK = "add_book?subjectId={subjectId}&url={url}&autoStart={autoStart}"
  const val PDF_READER = "pdf_reader/{bookId}?page={page}"
  const val AUDIO_CENTER = "audio_center?subjectId={subjectId}&text={text}"
  const val AI_TUTOR = "ai_tutor?subjectId={subjectId}&context={context}"
  const val DOWNLOADS = "downloads"
  const val SETTINGS = "settings"

  fun gradeSelection(allowBack: Boolean = false): String = "grade_selection?allowBack=$allowBack"
  fun subjectBooks(subjectId: String, tab: Int = 0): String = "subject_books/$subjectId?tab=$tab"
  fun unitLessons(unitId: Long): String = "unit_lessons/$unitId"
  fun addBook(
    subjectId: String? = null,
    prefillUrl: String? = null,
    autoStart: Boolean = false,
  ): String {
    val sub = subjectId.orEmpty()
    val encodedUrl = Uri.encode(prefillUrl.orEmpty())
    return "add_book?subjectId=$sub&url=$encodedUrl&autoStart=$autoStart"
  }
  fun pdfReader(bookId: Long, page: Int = -1): String = "pdf_reader/$bookId?page=$page"

  fun audioCenter(subjectId: String? = null, initialText: String = ""): String {
    val sub = subjectId.orEmpty()
    val encodedText = Uri.encode(initialText.take(1500))
    return "audio_center?subjectId=$sub&text=$encodedText"
  }

  fun aiTutor(subjectId: String? = null, initialContext: String = ""): String {
    val sub = subjectId.orEmpty()
    val encodedContext = Uri.encode(initialContext.take(1500))
    return "ai_tutor?subjectId=$sub&context=$encodedContext"
  }
}
