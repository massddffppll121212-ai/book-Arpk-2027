package com.example.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.Grade
import com.example.data.model.PdfVerificationValidator
import com.example.data.model.StableIdGenerator
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.dao.BookDao
import com.example.database.dao.CurriculumAssetDao
import com.example.database.dao.LessonDao
import com.example.database.dao.PageDao
import com.example.database.dao.UnitDao
import com.example.database.entity.BookEntity
import com.example.database.entity.ContentVersionEntity
import com.example.downloader.PdfUrlDownloader
import com.example.reader.PdfInspectionResult
import com.example.reader.PdfReaderEngine
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class ImportedPdfPreview(
  val originalFileName: String,
  val localFilePath: String,
  val inspection: PdfInspectionResult,
)

interface BookRepository {
  fun observeBooksByGrade(grade: Grade): Flow<List<BookEntity>>
  fun observeBooksByGradeAndSubject(grade: Grade, subject: Subject): Flow<List<BookEntity>>
  fun observeBookById(bookId: Long): Flow<BookEntity?>
  suspend fun getBookById(bookId: Long): BookEntity?
  suspend fun importAndInspectPdf(uri: Uri): Result<ImportedPdfPreview>
  suspend fun importAndInspectPdfFromUrl(rawUrl: String): Result<ImportedPdfPreview>
  suspend fun saveBook(book: BookEntity): Long
  suspend fun updateReadingProgress(bookId: Long, page: Int, totalPages: Int)
  suspend fun verifyBookIntegrity(book: BookEntity): BookEntity
  suspend fun deleteBook(book: BookEntity)
  suspend fun discardTempFile(filePath: String)
}

class LocalBookRepository(
  private val context: Context,
  private val bookDao: BookDao,
  private val pdfReaderEngine: PdfReaderEngine,
  private val pageDao: PageDao? = null,
  private val assetDao: CurriculumAssetDao? = null,
  private val pdfUrlDownloader: PdfUrlDownloader = PdfUrlDownloader(),
  private val unitDao: UnitDao? = null,
  private val lessonDao: LessonDao? = null,
) : BookRepository {

  private val booksDirectory: File
    get() = File(context.filesDir, "books").apply { if (!exists()) mkdirs() }

  override fun observeBooksByGrade(grade: Grade): Flow<List<BookEntity>> =
    bookDao.getBooksByGrade(grade.number)

  override fun observeBooksByGradeAndSubject(
    grade: Grade,
    subject: Subject,
  ): Flow<List<BookEntity>> = bookDao.getBooksByGradeAndSubject(grade.number, subject.id)

  override fun observeBookById(bookId: Long): Flow<BookEntity?> =
    bookDao.observeBookById(bookId)

  override suspend fun getBookById(bookId: Long): BookEntity? = bookDao.getBookById(bookId)

  override suspend fun importAndInspectPdf(uri: Uri): Result<ImportedPdfPreview> =
    withContext(Dispatchers.IO) {
      try {
        val displayName = resolveDisplayName(uri) ?: "كتاب_مدرسي.pdf"
        val destFile = File(booksDirectory, "book_${UUID.randomUUID()}.pdf")
        val inputStream =
          context.contentResolver.openInputStream(uri)
            ?: return@withContext Result.failure(
              IllegalStateException("تعذّر فتح الملف المختار من الجهاز")
            )

        inputStream.use { input ->
          FileOutputStream(destFile).use { output -> input.copyTo(output) }
        }

        val inspection = pdfReaderEngine.inspectPdf(destFile)
        if (!inspection.isValidPdf) {
          destFile.delete()
          return@withContext Result.failure(
            IllegalArgumentException(inspection.errorMessage ?: "الملف المختار ليس ملف PDF صالحاً")
          )
        }

        Result.success(
          ImportedPdfPreview(
            originalFileName = displayName.removeSuffix(".pdf").removeSuffix(".PDF"),
            localFilePath = destFile.absolutePath,
            inspection = inspection,
          )
        )
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  override suspend fun importAndInspectPdfFromUrl(rawUrl: String): Result<ImportedPdfPreview> =
    withContext(Dispatchers.IO) {
      val destFile = File(booksDirectory, "book_${UUID.randomUUID()}.pdf")
      try {
        val downloaded = pdfUrlDownloader.downloadPdfToFile(rawUrl, destFile)
        if (downloaded.isFailure) {
          if (destFile.exists()) destFile.delete()
          return@withContext Result.failure(downloaded.exceptionOrNull()!!)
        }
        val fileResult = downloaded.getOrThrow()
        val inspection = pdfReaderEngine.inspectPdf(destFile)
        if (!inspection.isValidPdf) {
          destFile.delete()
          return@withContext Result.failure(
            IllegalArgumentException(inspection.errorMessage ?: "الملف المنزّل ليس ملف PDF صالحاً")
          )
        }
        Result.success(
          ImportedPdfPreview(
            originalFileName = fileResult.displayName,
            localFilePath = destFile.absolutePath,
            inspection = inspection,
          )
        )
      } catch (e: Exception) {
        if (destFile.exists()) destFile.delete()
        Result.failure(e)
      }
    }

  override suspend fun saveBook(book: BookEntity): Long {
    val enriched =
      book.copy(
        stableId =
          book.stableId.ifBlank {
            StableIdGenerator.bookId(book.grade, book.subject, book.sha256)
          },
        verificationStatus =
          if (book.verificationStatus == VerificationStatus.GREEN && book.sha256.isBlank()) {
            VerificationStatus.YELLOW
          } else {
            book.verificationStatus
          },
      )
    val id = bookDao.insertBook(enriched)
    assetDao?.insertContentVersion(
      ContentVersionEntity(
        stableId = StableIdGenerator.versionId(id, enriched.sha256),
        bookId = id,
        versionLabel = enriched.contentVersion,
        sha256 = enriched.sha256,
        sourceDescription = enriched.source,
        verificationStatus = enriched.verificationStatus,
        notes = enriched.verificationNotes,
      )
    )
    unitDao?.linkBookIdToUnlinkedUnits(enriched.grade, enriched.subject, enriched.part, id)
    lessonDao?.linkBookIdToUnlinkedLessons(enriched.grade, enriched.subject, enriched.part, id)
    return id
  }

  override suspend fun updateReadingProgress(bookId: Long, page: Int, totalPages: Int) {
    bookDao.updateReadingProgress(bookId, page, totalPages)
  }

  override suspend fun verifyBookIntegrity(book: BookEntity): BookEntity =
    withContext(Dispatchers.IO) {
      val file = File(book.localFilePath)
      val evaluation = PdfVerificationValidator.evaluate(file, book.totalPages)
      val updated =
        book.copy(
          sha256 = evaluation.sha256.ifBlank { book.sha256 },
          verificationStatus = evaluation.status,
          verificationNotes = evaluation.notes,
        )
      bookDao.insertBook(updated)
      updated
    }

  override suspend fun deleteBook(book: BookEntity) {
    withContext(Dispatchers.IO) {
      if (book.localFilePath.isNotBlank()) {
        val file = File(book.localFilePath)
        if (file.exists()) {
          file.delete()
        }
      }
      pageDao?.deletePagesByBookId(book.id)
      bookDao.deleteBookById(book.id)
    }
  }

  override suspend fun discardTempFile(filePath: String) {
    withContext(Dispatchers.IO) {
      if (filePath.isNotBlank()) {
        val file = File(filePath)
        if (file.exists()) {
          file.delete()
        }
      }
    }
  }

  private fun resolveDisplayName(uri: Uri): String? {
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
      val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
      if (nameIndex >= 0 && cursor.moveToFirst()) {
        return cursor.getString(nameIndex)
      }
    }
    return uri.lastPathSegment
  }
}
