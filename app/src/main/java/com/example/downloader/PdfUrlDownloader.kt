package com.example.downloader

import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URL
import java.util.Locale

data class DownloadedPdfFile(
  val file: File,
  val displayName: String,
  val resolvedSourceUrl: String,
)

object PdfUrlValidator {

  private const val MAX_UNWRAP_DEPTH = 3

  /**
   * Unwraps known download-wrapper URLs such as:
   * `https://www.yemenbooks.com/p/download.html?download=https%3A%2F%2Fs1.yemen-books.com%2Fapp%2Fopen.php%3Fbook%3D437`
   * into the inner target URL when it is a valid HTTPS URL.
   */
  fun unwrapAndNormalize(rawUrl: String): String {
    var current = rawUrl.trim()
    repeat(MAX_UNWRAP_DEPTH) {
      if (current.isBlank()) return current
      val parsed = runCatching { Uri.parse(current) }.getOrNull() ?: return current
      if (!parsed.isHierarchical) return current
      val nested =
        runCatching {
            parsed.getQueryParameter("download")
              ?: parsed.getQueryParameter("url")
              ?: parsed.getQueryParameter("file")
          }
          .getOrNull()
      if (!nested.isNullOrBlank() && nested != current) {
        current = nested.trim()
      } else {
        return current
      }
    }
    return current
  }

  fun validateUrlSyntax(rawUrl: String): Result<URL> {
    val normalized = unwrapAndNormalize(rawUrl)
    if (normalized.isBlank()) {
      return Result.failure(IllegalArgumentException("يرجى إدخال رابط كتاب PDF أولاً."))
    }
    val url =
      runCatching { URL(normalized) }.getOrNull()
        ?: return Result.failure(IllegalArgumentException("صيغة الرابط غير صحيحة."))

    if (!url.protocol.equals("https", ignoreCase = true)) {
      return Result.failure(
        IllegalArgumentException("يُسمح فقط بروابط HTTPS الآمنة لتنزيل الكتب.")
      )
    }

    if (!url.userInfo.isNullOrBlank()) {
      return Result.failure(IllegalArgumentException("الرابط يحتوي على بيانات دخول غير مسموحة."))
    }

    val host = url.host.orEmpty().trim().lowercase(Locale.US)
    if (host.isBlank() || isBlockedHostnameOrLiteral(host)) {
      return Result.failure(IllegalArgumentException("عنوان الخادم في الرابط غير مسموح."))
    }

    return Result.success(url)
  }

  fun verifyResolvedAddressesArePublic(host: String): Result<Unit> {
    val lowerHost = host.trim().lowercase(Locale.US)
    if (lowerHost.isBlank() || isBlockedHostnameOrLiteral(lowerHost)) {
      return Result.failure(IllegalArgumentException("تم حظر الاتصال بعنوان غير عام."))
    }
    val addresses =
      runCatching { InetAddress.getAllByName(lowerHost) }.getOrNull()
        ?: return Result.failure(
          IllegalArgumentException("تعذّر العثور على الخادم؛ تحقق من الاتصال بالإنترنت ومن الرابط.")
        )
    if (addresses.isEmpty() || addresses.any { isNonPublicAddress(it) }) {
      return Result.failure(IllegalArgumentException("تم رفض الرابط لأنه يشير إلى شبكة محلية أو خاصة."))
    }
    return Result.success(Unit)
  }

  internal fun isBlockedHostnameOrLiteral(host: String): Boolean {
    if (
      host == "localhost" ||
        host.endsWith(".localhost") ||
        host.endsWith(".local") ||
        host.endsWith(".internal") ||
        host == "::1" ||
        host == "[::1]"
    ) {
      return true
    }
    // Check numeric IP literals directly
    if (host.matches(Regex("^\\d+\\.\\d+\\.\\d+\\.\\d+$"))) {
      val parts = host.split('.').mapNotNull { it.toIntOrNull() }
      if (parts.size != 4 || parts.any { it !in 0..255 }) return true
      val (a, b) = parts[0] to parts[1]
      if (
        a == 0 ||
          a == 10 ||
          a == 127 ||
          (a == 169 && b == 254) ||
          (a == 172 && b in 16..31) ||
          (a == 192 && b == 168) ||
          (a == 100 && b in 64..127)
      ) {
        return true
      }
    }
    return false
  }

  private fun isNonPublicAddress(address: InetAddress): Boolean {
    if (
      address.isAnyLocalAddress ||
        address.isLoopbackAddress ||
        address.isLinkLocalAddress ||
        address.isSiteLocalAddress ||
        address.isMulticastAddress
    ) {
      return true
    }
    when (address) {
      is Inet4Address -> {
        val bytes = address.address
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        if (b0 == 0 || b0 == 10 || b0 == 127) return true
        if (b0 == 169 && b1 == 254) return true
        if (b0 == 172 && b1 in 16..31) return true
        if (b0 == 192 && b1 == 168) return true
        if (b0 == 100 && b1 in 64..127) return true
      }
      is Inet6Address -> {
        val bytes = address.address
        val first = bytes[0].toInt() and 0xFF
        // Unique local IPv6 (fc00::/7)
        if ((first and 0xFE) == 0xFC) return true
      }
    }
    return false
  }

  fun sanitizeDisplayName(rawName: String?, fallbackUrl: URL): String {
    val fromHeader =
      rawName
        ?.substringAfterLast('/')
        ?.substringAfterLast('\\')
        ?.replace(Regex("[\\r\\n\\t\"<>|:*?]"), "")
        ?.trim()
        ?.takeIf { it.isNotBlank() }

    if (fromHeader != null) {
      return fromHeader.removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "كتاب_مدرسي" }
    }

    val uri = runCatching { Uri.parse(fallbackUrl.toString()) }.getOrNull()
    val bookParam =
      if (uri != null && uri.isHierarchical) {
        runCatching { uri.getQueryParameter("book") }
          .getOrNull()
          ?.filter { it.isLetterOrDigit() || it == '_' }
      } else {
        null
      }
    if (!bookParam.isNullOrBlank()) {
      return "كتاب_رقم_$bookParam"
    }

    val segment =
      fallbackUrl.path
        ?.substringAfterLast('/')
        ?.removeSuffix(".pdf")
        ?.removeSuffix(".PDF")
        ?.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
        ?.trim('_')
        ?.takeIf {
          it.isNotBlank() &&
            !it.equals("open.php", ignoreCase = true) &&
            !it.equals("uc", ignoreCase = true) &&
            !it.equals("download", ignoreCase = true)
        }

    return segment ?: "كتاب_مدرسي"
  }
}

class PdfUrlDownloader {

  companion object {
    private const val MAX_REDIRECTS = 6
    private const val MAX_HTML_EXTRACT_HOPS = 1
    private const val MAX_PDF_BYTES = 150L * 1024L * 1024L
    private const val MAX_HTML_BYTES = 512 * 1024
    private const val CONNECT_TIMEOUT_MS = 20_000
    private const val READ_TIMEOUT_MS = 45_000
  }

  fun downloadPdfToFile(
    rawUrl: String,
    destFile: File,
  ): Result<DownloadedPdfFile> {
    var currentUrlResult = PdfUrlValidator.validateUrlSyntax(rawUrl)
    if (currentUrlResult.isFailure) {
      return Result.failure(currentUrlResult.exceptionOrNull()!!)
    }

    var currentUrl = currentUrlResult.getOrThrow()
    var htmlExtractUsed = 0
    var redirectCount = 0

    while (redirectCount <= MAX_REDIRECTS) {
      val dnsCheck = PdfUrlValidator.verifyResolvedAddressesArePublic(currentUrl.host)
      if (dnsCheck.isFailure) {
        return Result.failure(dnsCheck.exceptionOrNull()!!)
      }

      var connection: HttpURLConnection? = null
      try {
        connection =
          (currentUrl.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
            setRequestProperty("Accept", "application/pdf,application/octet-stream;q=0.9,*/*;q=0.5")
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile) YemenCurricula/1.0")
          }

        val status = connection.responseCode
        if (status in 300..399) {
          val location = connection.getHeaderField("Location").orEmpty().trim()
          if (location.isBlank()) {
            return Result.failure(IllegalStateException("أعاد الخادم تحويلاً غير مكتمل."))
          }
          val resolved = URL(currentUrl, location).toString()
          val nextCheck = PdfUrlValidator.validateUrlSyntax(resolved)
          if (nextCheck.isFailure) {
            return Result.failure(nextCheck.exceptionOrNull()!!)
          }
          currentUrl = nextCheck.getOrThrow()
          redirectCount++
          continue
        }

        if (status !in 200..299) {
          return Result.failure(
            IllegalStateException("فشل التنزيل من الخادم (رمز الحالة: $status).")
          )
        }

        val contentLength = connection.contentLengthLong
        if (contentLength > MAX_PDF_BYTES) {
          return Result.failure(
            IllegalArgumentException("حجم ملف PDF يتجاوز الحد المسموح (150 ميجابايت).")
          )
        }

        val contentType = connection.contentType.orEmpty().lowercase(Locale.US)
        val contentDisposition = connection.getHeaderField("Content-Disposition")
        val headerFileName = extractFilenameFromDisposition(contentDisposition)

        var followNextHop = false
        connection.inputStream.use { input ->
          val probeBuffer = ByteArray(1024)
          val probeRead = readFullyUpTo(input, probeBuffer)
          if (probeRead <= 0) {
            return Result.failure(IllegalStateException("الملف المستلم من الرابط فارغ."))
          }

          val startsWithPdf = containsPdfSignature(probeBuffer, probeRead)
          val looksLikeHtml =
            !startsWithPdf &&
              (contentType.contains("text/html") ||
                looksLikeHtmlBytes(probeBuffer, probeRead))

          if (looksLikeHtml) {
            if (htmlExtractUsed < MAX_HTML_EXTRACT_HOPS) {
              val htmlContent = readRemainingText(probeBuffer, probeRead, input, MAX_HTML_BYTES)
              val extractedLink = extractPdfOrDownloadUrlFromHtml(currentUrl, htmlContent)
              if (extractedLink != null) {
                val validated = PdfUrlValidator.validateUrlSyntax(extractedLink)
                if (validated.isSuccess) {
                  htmlExtractUsed++
                  currentUrl = validated.getOrThrow()
                  redirectCount++
                  followNextHop = true
                }
              }
            }
            if (!followNextHop) {
              return Result.failure(
                IllegalArgumentException(
                  "الرابط أعاد صفحة ويب وليس ملف PDF مباشراً. افتح الرابط في المتصفح ثم نزّل الملف واختره من «اختيار ملف PDF من الجهاز»."
                )
              )
            }
          } else {
            if (!startsWithPdf && !contentType.contains("application/pdf")) {
              return Result.failure(
                IllegalArgumentException("الملف الذي تم تنزيله من الرابط ليس بصيغة PDF صالحة.")
              )
            }

            var totalWritten = 0L
            FileOutputStream(destFile).use { output ->
              output.write(probeBuffer, 0, probeRead)
              totalWritten += probeRead
              val chunk = ByteArray(8192)
              var bytes = input.read(chunk)
              while (bytes >= 0) {
                totalWritten += bytes
                if (totalWritten > MAX_PDF_BYTES) {
                  output.flush()
                  destFile.delete()
                  return Result.failure(
                    IllegalArgumentException("حجم ملف PDF يتجاوز الحد المسموح (150 ميجابايت).")
                  )
                }
                if (bytes > 0) {
                  output.write(chunk, 0, bytes)
                }
                bytes = input.read(chunk)
              }
            }

            val displayName = PdfUrlValidator.sanitizeDisplayName(headerFileName, currentUrl)
            return Result.success(
              DownloadedPdfFile(
                file = destFile,
                displayName = displayName,
                resolvedSourceUrl = currentUrl.toString(),
              )
            )
          }
        }
        if (followNextHop) {
          continue
        }
      } catch (e: Exception) {
        if (destFile.exists()) destFile.delete()
        return Result.failure(
          IllegalStateException(
            e.localizedMessage ?: "تعذّر التنزيل من الرابط. تأكد من الاتصال بالإنترنت وصحة الرابط.",
            e,
          )
        )
      } finally {
        connection?.disconnect()
      }
    }

    return Result.failure(IllegalStateException("تجاوز الرابط الحد الأقصى للتحويلات."))
  }

  private fun readFullyUpTo(input: java.io.InputStream, buffer: ByteArray): Int {
    var total = 0
    while (total < buffer.size) {
      val read = input.read(buffer, total, buffer.size - total)
      if (read <= 0) break
      total += read
    }
    return total
  }

  private fun containsPdfSignature(buffer: ByteArray, length: Int): Boolean {
    val head = String(buffer, 0, length, Charsets.ISO_8859_1).trimStart()
    return head.startsWith("%PDF-")
  }

  private fun looksLikeHtmlBytes(buffer: ByteArray, length: Int): Boolean {
    val head = String(buffer, 0, length, Charsets.UTF_8).trimStart().lowercase(Locale.US)
    return head.startsWith("<!doctype") || head.startsWith("<html") || head.startsWith("<head")
  }

  private fun readRemainingText(
    firstBytes: ByteArray,
    firstLen: Int,
    input: java.io.InputStream,
    maxBytes: Int,
  ): String {
    val out = ByteArrayOutputStream()
    out.write(firstBytes, 0, firstLen)
    val chunk = ByteArray(4096)
    while (out.size() < maxBytes) {
      val read = input.read(chunk)
      if (read <= 0) break
      val remaining = maxBytes - out.size()
      out.write(chunk, 0, minOf(read, remaining))
    }
    return out.toString("UTF-8")
  }

  internal fun extractPdfOrDownloadUrlFromHtml(baseUrl: URL, html: String): String? {
    val metaRefresh =
      Regex("""http-equiv=["']?refresh["']?[^>]*content=["'][^"']*url=([^"'\s>]+)""", RegexOption.IGNORE_CASE)
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.replace("&amp;", "&")
    if (!metaRefresh.isNullOrBlank()) {
      return runCatching { URL(baseUrl, metaRefresh.trim()).toString() }.getOrNull()
    }

    val pdfHref =
      Regex("""href=["'](https://[^"']+\.pdf(?:\?[^"']*)?)["']""", RegexOption.IGNORE_CASE)
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.replace("&amp;", "&")
    if (!pdfHref.isNullOrBlank()) return pdfHref

    val openPhpHref =
      Regex("""href=["'](https://[^"']*open\.php\?[^"']+)["']""", RegexOption.IGNORE_CASE)
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.replace("&amp;", "&")
    if (!openPhpHref.isNullOrBlank()) return openPhpHref

    // Google Drive virus-scan confirmation HTML form (<form id="download-form" action="..." method="get">)
    val formMatch =
      Regex("""<form[^>]*id=["']download-form["'][^>]*action=["']([^"']+)["'][^>]*>([\s\S]*?)</form>""", RegexOption.IGNORE_CASE)
        .find(html)
    if (formMatch != null) {
      val action = formMatch.groupValues[1].replace("&amp;", "&").trim()
      val formBody = formMatch.groupValues[2]
      val hiddenParams =
        Regex("""<input[^>]*type=["']hidden["'][^>]*name=["']([^"']+)["'][^>]*value=["']([^"']*)["']""", RegexOption.IGNORE_CASE)
          .findAll(formBody)
          .map { match ->
            "${Uri.encode(match.groupValues[1])}=${Uri.encode(match.groupValues[2])}"
          }
          .toList()
      val baseActionUrl = runCatching { URL(baseUrl, action).toString() }.getOrNull()
      if (!baseActionUrl.isNullOrBlank()) {
        return if (hiddenParams.isNotEmpty()) {
          val sep = if ('?' in baseActionUrl) "&" else "?"
          baseActionUrl + sep + hiddenParams.joinToString("&")
        } else {
          baseActionUrl
        }
      }
    }

    val driveConfirmHref =
      Regex("""href=["'](https://drive\.usercontent\.google\.com/[^"']*confirm=[^"']+)["']""", RegexOption.IGNORE_CASE)
        .find(html)
        ?.groupValues
        ?.getOrNull(1)
        ?.replace("&amp;", "&")
    if (!driveConfirmHref.isNullOrBlank()) return driveConfirmHref

    return null
  }

  private fun extractFilenameFromDisposition(disposition: String?): String? {
    if (disposition.isNullOrBlank()) return null
    val match = Regex("""filename\*?=(?:UTF-8'')?"?([^";\r\n]+)"?""", RegexOption.IGNORE_CASE).find(disposition)
    return match?.groupValues?.getOrNull(1)?.trim()
  }
}
