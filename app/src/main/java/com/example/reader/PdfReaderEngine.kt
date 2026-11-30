package com.example.reader

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.data.model.PdfVerificationValidator
import com.example.data.model.VerificationStatus
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PdfInspectionResult(
  val isValidPdf: Boolean,
  val pageCount: Int,
  val fileSizeBytes: Long = 0L,
  val sha256: String = "",
  val verificationStatus: VerificationStatus = VerificationStatus.YELLOW,
  val verificationNotes: String = "",
  val errorMessage: String? = null,
)

open class PdfReaderEngine {
  private val renderMutex = Mutex()

  open suspend fun inspectPdf(file: File): PdfInspectionResult =
    withContext(Dispatchers.IO) {
      if (!file.exists() || file.length() == 0L) {
        return@withContext PdfInspectionResult(
          isValidPdf = false,
          pageCount = 0,
          verificationStatus = VerificationStatus.RED,
          verificationNotes = "الملف غير موجود أو فارغ.",
          errorMessage = "الملف غير موجود أو فارغ",
        )
      }
      try {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
          PdfRenderer(pfd).use { renderer ->
            val count = renderer.pageCount
            val verification = PdfVerificationValidator.evaluate(file, count)
            PdfInspectionResult(
              isValidPdf = count > 0,
              pageCount = count,
              fileSizeBytes = file.length(),
              sha256 = verification.sha256,
              verificationStatus = verification.status,
              verificationNotes = verification.notes,
              errorMessage = if (count > 0) null else "ملف PDF لا يحتوي على صفحات",
            )
          }
        }
      } catch (e: Exception) {
        PdfInspectionResult(
          isValidPdf = false,
          pageCount = 0,
          fileSizeBytes = file.length(),
          verificationStatus = VerificationStatus.RED,
          verificationNotes = e.localizedMessage ?: "ملف PDF غير صالح",
          errorMessage = e.localizedMessage ?: "تعذّر قراءة ملف PDF",
        )
      }
    }

  open suspend fun renderPage(file: File, pageIndex: Int, targetWidthPx: Int = 1200): Bitmap? =
    withContext(Dispatchers.IO) {
      renderMutex.withLock {
        if (!file.exists()) return@withLock null
        try {
          ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
              if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null
              renderer.openPage(pageIndex).use { page ->
                val safeWidth = targetWidthPx.coerceIn(480, 1800)
                val aspectRatio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                val targetHeight = (safeWidth * aspectRatio).toInt().coerceAtLeast(1)
                val bitmap = Bitmap.createBitmap(safeWidth, targetHeight, Bitmap.Config.ARGB_8888)
                bitmap.eraseColor(Color.WHITE)
                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bitmap
              }
            }
          }
        } catch (_: Exception) {
          null
        }
      }
    }
}
