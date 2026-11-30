package com.example.data.model

import java.io.File
import java.security.MessageDigest

data class PdfVerificationResult(
  val status: VerificationStatus,
  val sha256: String,
  val notes: String,
)

/**
 * Enforces Stage 4 verification policy:
 * - Never grants GREEN without matching a verified official SHA-256 registry entry.
 * - Marks unreadable, empty, or corrupted PDFs as RED.
 * - Marks valid local user-imported PDFs as YELLOW ("يحتاج مراجعة") until official verification.
 */
object PdfVerificationValidator {

  // Official Ministry SHA-256 registry (kept empty until official Ministry books/hashes are provided)
  private val officialSha256Registry: Map<String, String> = emptyMap()

  fun computeSha256(file: File): String {
    if (!file.exists() || !file.isFile) return ""
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(8192)
    file.inputStream().use { input ->
      var read = input.read(buffer)
      while (read > 0) {
        digest.update(buffer, 0, read)
        read = input.read(buffer)
      }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
  }

  fun evaluate(
    file: File,
    pageCount: Int,
    expectedOfficialSha256: String? = null,
  ): PdfVerificationResult {
    if (!file.exists() || file.length() == 0L || pageCount <= 0) {
      return PdfVerificationResult(
        status = VerificationStatus.RED,
        sha256 = "",
        notes = "فشل التحقق: الملف مفقود أو فارغ أو لا يحتوي على صفحات صالحة.",
      )
    }

    val sha256 = runCatching { computeSha256(file) }.getOrDefault("")
    if (sha256.isBlank()) {
      return PdfVerificationResult(
        status = VerificationStatus.RED,
        sha256 = "",
        notes = "فشل التحقق: تعذّر حساب البصمة الرقمية SHA-256 للملف.",
      )
    }

    if (!expectedOfficialSha256.isNullOrBlank()) {
      return if (sha256.equals(expectedOfficialSha256, ignoreCase = true)) {
        PdfVerificationResult(
          status = VerificationStatus.GREEN,
          sha256 = sha256,
          notes = "معتمد رسمياً: تطابقت البصمة الرقمية SHA-256 مع النسخة الرسمية الموثقة.",
        )
      } else {
        PdfVerificationResult(
          status = VerificationStatus.RED,
          sha256 = sha256,
          notes = "خطأ يمنع الاعتماد: البصمة الرقمية للملف لا تطابق النسخة الرسمية المسجلة.",
        )
      }
    }

    val registryMatch = officialSha256Registry[sha256.lowercase()]
    return if (registryMatch != null) {
      PdfVerificationResult(
        status = VerificationStatus.GREEN,
        sha256 = sha256,
        notes = "معتمد رسمياً ($registryMatch).",
      )
    } else {
      PdfVerificationResult(
        status = VerificationStatus.YELLOW,
        sha256 = sha256,
        notes =
          "ملف PDF سليم ويفتح أوفلاين، ويحمل حالة «يحتاج مراجعة» لعدم توفر سجل توثيق رسمي مطابق لبصمته بعد.",
      )
    }
  }
}
