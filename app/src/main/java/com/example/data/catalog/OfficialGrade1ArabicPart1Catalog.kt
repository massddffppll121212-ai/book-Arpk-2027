package com.example.data.catalog

import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.dao.BookDao
import com.example.database.dao.LessonDao
import com.example.database.dao.UnitDao
import com.example.database.entity.LessonEntity
import com.example.database.entity.UnitEntity
import kotlinx.coroutines.flow.first

data class CatalogLessonSpec(
  val stableId: String,
  val orderNumber: Int,
  val title: String,
  val printedStartPage: Int,
  val printedEndPage: Int = 0,
  val isEndPageConfirmed: Boolean = false,
)

data class CatalogUnitSpec(
  val stableId: String,
  val unitNumber: Int,
  val title: String,
  val printedStartPage: Int,
  val printedEndPage: Int = 0,
  val isEndPageConfirmed: Boolean = false,
  val lessons: List<CatalogLessonSpec>,
)

data class CatalogCorrectionEntry(
  val stableId: String,
  val previousTitle: String,
  val correctedTitle: String,
  val printedStartPage: Int,
  val previousInferredEndPage: Int? = null,
  val reason: String,
)

/**
 * الفهرس الرسمي للكتاب المدرسي:
 * الصف الأول الأساسي – لغتي العربية – الجزء الأول
 * مصدر الفهرس: صور فهرس الكتاب الرسمي (صفحات الفهرس المطبوعة 9–11 المقابلة لصفحات PDF 10–12 من 182).
 *
 * ملاحظة توثيقية:
 * - الرقم المطبوع منفصل تماماً عن رقم صفحة ملف PDF.
 * - ظهر في صفحات الفهرس أن رقم صفحة PDF = الرقم المطبوع + 1 (فارق الغلاف والمقدمة)، ويُستخدم فقط كقفزة مبدئية غير نهائية.
 * - لا تُخترع أرقام نهايات الدروس أو الوحدات (`printedEndPage = 0` و `endPage = 0`) حتى فحص صفحات ملف PDF الكامل.
 */
data class RegisteredBookCatalogSpec(
  val grade: Grade,
  val subject: Subject,
  val bookName: String,
  val part: String,
  val officialUrl: String,
  val totalPdfPages: Int,
  val unitsCount: Int,
  val lessonsCount: Int,
  val isOfficialSourceVerified: Boolean = false,
  val sourceLabel: String = "رابط تنزيل محفوظ (بانتظار التحقق من المصدر الفعلي)",
)

object OfficialGrade1ArabicPart1Catalog {

  const val OFFICIAL_BOOK_URL: String =
    "https://www.yemenbooks.com/p/download.html?download=https%3A%2F%2Fs1.yemen-books.com%2Fapp%2Fopen.php%3Fbook%3D437"

  const val BOOK_DISPLAY_NAME: String = "لغتي العربية – الجزء الأول"
  const val BOOK_PART: String = "الجزء الأول"
  const val OBSERVED_PDF_TOTAL_PAGES: Int = 182
  const val OBSERVED_PDF_TO_PRINTED_OFFSET: Int = 1

  /**
   * سجل التغييرات والتصحيحات الموثق مقابل صور الفهرس الأصلية (يحفظ الأسماء السابقة والبيانات المستنتجة قبل التصحيح).
   */
  val correctionChangelog: List<CatalogCorrectionEntry> =
    listOf(
      CatalogCorrectionEntry("g1_arabic_p1_u1_l2", "في السنة", "في المدرسة", 14, 16, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u1_l3", "حركية في المدرسة", "سلوكي في المدرسة", 17, 18, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u1_l4", "كريكيت", "أعمالي اليومية", 19, 20, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u1_l6", "اتصالي في الصف", "سلوكياتي في الصف", 22, 24, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u1_l7", "تارين ريكا", "تمرين الكتابة", 25, 26, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u3_l3", "الكلمة (ر)", "حرف ( ر )", 61, 63, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u4_l7", "شخصية (م)", "حرف ( م )", 107, 109, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_unit_5", "الوحدة الخامسة (عنوان غير مطابق سابقاً)", "الوحدة الخامسة: الحروف الهجائية مع الحركات", 126, 167, "تثبيت عنوان الوحدة الخامسة المطابق للصورة الأصلية"),
      CatalogCorrectionEntry("g1_arabic_p1_u5_l1", "شيك", "الحركات", 127, 127, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u5_l5", "مرحاض", "الأمانة", 137, 137, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u5_l6", "حمية غذائية", "نشاط إثرائي", 138, 139, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u5_l10", "ليثيست", "الإيثار", 149, 149, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u5_l11", "حمية غذائية", "نشاط إثرائي", 150, 151, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u5_l15", "خطر", "الوقت", 161, 161, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u5_l16", "حمية غذائية", "نشاط إثرائي", 162, 163, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
      CatalogCorrectionEntry("g1_arabic_p1_u6_l4", "بيبسي", "الغذاء السليم", 175, 175, "تصحيح خطأ قراءة الفهرس وإلغاء نهاية غير منصوص عليها"),
    )

  val registeredCatalogBooks: List<RegisteredBookCatalogSpec> =
    listOf(
      RegisteredBookCatalogSpec(
        grade = Grade.GRADE_1,
        subject = Subject.ARABIC,
        bookName = BOOK_DISPLAY_NAME,
        part = BOOK_PART,
        officialUrl = OFFICIAL_BOOK_URL,
        totalPdfPages = OBSERVED_PDF_TOTAL_PAGES,
        unitsCount = 6,
        lessonsCount = 61,
        isOfficialSourceVerified = false,
        sourceLabel = "رابط محفوظ عبر yemenbooks.com (يحتاج التحقق من المصدر الفعلي)",
      ),
      RegisteredBookCatalogSpec(
        grade = Grade.GRADE_1,
        subject = Subject.ARABIC,
        bookName = OfficialGrade1ArabicPart2Catalog.BOOK_DISPLAY_NAME,
        part = OfficialGrade1ArabicPart2Catalog.BOOK_PART,
        officialUrl = OfficialGrade1ArabicPart2Catalog.OFFICIAL_BOOK_URL,
        totalPdfPages = OfficialGrade1ArabicPart2Catalog.OBSERVED_PDF_TOTAL_PAGES,
        unitsCount = 4,
        lessonsCount = 19,
        isOfficialSourceVerified = OfficialGrade1ArabicPart2Catalog.IS_OFFICIAL_SOURCE_VERIFIED,
        sourceLabel =
          "رابط محفوظ (ظهرت صورة الفهرس في ${OfficialGrade1ArabicPart2Catalog.OBSERVED_SOURCE_SITE}؛ بانتظار التحقق من المصدر الفعلي وملف الـ 130 صفحة)",
      ),
    )

  fun resolveByUrl(rawUrl: String): RegisteredBookCatalogSpec? {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return null
    val unwrapped = com.example.downloader.PdfUrlValidator.unwrapAndNormalize(trimmed)
    return registeredCatalogBooks.firstOrNull { spec ->
      val specUnwrapped = com.example.downloader.PdfUrlValidator.unwrapAndNormalize(spec.officialUrl)
      trimmed == spec.officialUrl ||
        unwrapped == specUnwrapped ||
        (spec.part == BOOK_PART && unwrapped.contains("book=437", ignoreCase = true)) ||
        (spec.part == OfficialGrade1ArabicPart2Catalog.BOOK_PART &&
          unwrapped.contains(OfficialGrade1ArabicPart2Catalog.DRIVE_FILE_ID))
    }
  }

  val units: List<CatalogUnitSpec> =
    listOf(
      CatalogUnitSpec(
        stableId = "g1_arabic_p1_unit_1",
        unitNumber = 1,
        title = "الوحدة الأولى: التهيئة",
        printedStartPage = 12,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p1_u1_l1", 1, "أتعرف على الأشياء", 13),
            CatalogLessonSpec("g1_arabic_p1_u1_l2", 2, "في المدرسة", 14),
            CatalogLessonSpec("g1_arabic_p1_u1_l3", 3, "سلوكي في المدرسة", 17),
            CatalogLessonSpec("g1_arabic_p1_u1_l4", 4, "أعمالي اليومية", 19),
            CatalogLessonSpec("g1_arabic_p1_u1_l5", 5, "نَشِيد (مَدْرَسَتِي)", 21),
            CatalogLessonSpec("g1_arabic_p1_u1_l6", 6, "سلوكياتي في الصف", 22),
            CatalogLessonSpec("g1_arabic_p1_u1_l7", 7, "تمرين الكتابة", 25),
            CatalogLessonSpec("g1_arabic_p1_u1_l8", 8, "تقويم الوحدة الأولى", 27),
          ),
      ),
      CatalogUnitSpec(
        stableId = "g1_arabic_p1_unit_2",
        unitNumber = 2,
        title = "الوحدة الثانية: الحروف ( أ - خ )",
        printedStartPage = 29,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p1_u2_l1", 1, "حرف ( أ )", 30),
            CatalogLessonSpec("g1_arabic_p1_u2_l2", 2, "حرف ( ب )", 33),
            CatalogLessonSpec("g1_arabic_p1_u2_l3", 3, "حرف ( ت )", 36),
            CatalogLessonSpec("g1_arabic_p1_u2_l4", 4, "حرف ( ث )", 39),
            CatalogLessonSpec("g1_arabic_p1_u2_l5", 5, "حرف ( ج )", 42),
            CatalogLessonSpec("g1_arabic_p1_u2_l6", 6, "حرف ( ح )", 45),
            CatalogLessonSpec("g1_arabic_p1_u2_l7", 7, "حرف ( خ )", 48),
            CatalogLessonSpec("g1_arabic_p1_u2_l8", 8, "تقويم الوحدة الثانية", 51),
          ),
      ),
      CatalogUnitSpec(
        stableId = "g1_arabic_p1_unit_3",
        unitNumber = 3,
        title = "الوحدة الثالثة: الحروف ( د - ظ )",
        printedStartPage = 54,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p1_u3_l1", 1, "حرف ( د )", 55),
            CatalogLessonSpec("g1_arabic_p1_u3_l2", 2, "حرف ( ذ )", 58),
            CatalogLessonSpec("g1_arabic_p1_u3_l3", 3, "حرف ( ر )", 61),
            CatalogLessonSpec("g1_arabic_p1_u3_l4", 4, "حرف ( ز )", 64),
            CatalogLessonSpec("g1_arabic_p1_u3_l5", 5, "حرف ( س )", 67),
            CatalogLessonSpec("g1_arabic_p1_u3_l6", 6, "حرف ( ش )", 70),
            CatalogLessonSpec("g1_arabic_p1_u3_l7", 7, "حرف ( ص )", 73),
            CatalogLessonSpec("g1_arabic_p1_u3_l8", 8, "حرف ( ض )", 76),
            CatalogLessonSpec("g1_arabic_p1_u3_l9", 9, "حرف ( ط )", 79),
            CatalogLessonSpec("g1_arabic_p1_u3_l10", 10, "حرف ( ظ )", 82),
            CatalogLessonSpec("g1_arabic_p1_u3_l11", 11, "تقويم الوحدة الثالثة", 85),
          ),
      ),
      CatalogUnitSpec(
        stableId = "g1_arabic_p1_unit_4",
        unitNumber = 4,
        title = "الوحدة الرابعة: الحروف ( ع - ي )",
        printedStartPage = 88,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p1_u4_l1", 1, "حرف ( ع )", 89),
            CatalogLessonSpec("g1_arabic_p1_u4_l2", 2, "حرف ( غ )", 92),
            CatalogLessonSpec("g1_arabic_p1_u4_l3", 3, "حرف ( ف )", 95),
            CatalogLessonSpec("g1_arabic_p1_u4_l4", 4, "حرف ( ق )", 98),
            CatalogLessonSpec("g1_arabic_p1_u4_l5", 5, "حرف ( ك )", 101),
            CatalogLessonSpec("g1_arabic_p1_u4_l6", 6, "حرف ( ل )", 104),
            CatalogLessonSpec("g1_arabic_p1_u4_l7", 7, "حرف ( م )", 107),
            CatalogLessonSpec("g1_arabic_p1_u4_l8", 8, "حرف ( ن )", 110),
            CatalogLessonSpec("g1_arabic_p1_u4_l9", 9, "حرف ( هـ )", 113),
            CatalogLessonSpec("g1_arabic_p1_u4_l10", 10, "حرف ( و )", 116),
            CatalogLessonSpec("g1_arabic_p1_u4_l11", 11, "حرف ( ي )", 119),
            CatalogLessonSpec("g1_arabic_p1_u4_l12", 12, "تقويم الوحدة الرابعة", 122),
          ),
      ),
      CatalogUnitSpec(
        stableId = "g1_arabic_p1_unit_5",
        unitNumber = 5,
        title = "الوحدة الخامسة: الحروف الهجائية مع الحركات",
        printedStartPage = 126,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p1_u5_l1", 1, "الحركات", 127),
            CatalogLessonSpec("g1_arabic_p1_u5_l2", 2, "الحروف الهجائية متحركة بالفتح ( أَ - خَ )", 128),
            CatalogLessonSpec("g1_arabic_p1_u5_l3", 3, "الحروف الهجائية متحركة بالفتح ( دَ - ظَ )", 131),
            CatalogLessonSpec("g1_arabic_p1_u5_l4", 4, "الحروف الهجائية متحركة بالفتح ( عَ - يَ )", 134),
            CatalogLessonSpec("g1_arabic_p1_u5_l5", 5, "الأمانة", 137),
            CatalogLessonSpec("g1_arabic_p1_u5_l6", 6, "نشاط إثرائي", 138),
            // ورد في الفهرس برمز نقطة (•) قبل الدرس 7
            CatalogLessonSpec("g1_arabic_p1_u5_l7_bullet", 7, "الحروف الهجائية متحركة بالكسر ( إِ - خِ )", 140),
            CatalogLessonSpec("g1_arabic_p1_u5_l8", 8, "الحروف الهجائية متحركة بالكسر ( دِ - ظِ )", 143),
            CatalogLessonSpec("g1_arabic_p1_u5_l9", 9, "الحروف الهجائية متحركة بالكسر ( عِ - يِ )", 146),
            CatalogLessonSpec("g1_arabic_p1_u5_l10", 10, "الإيثار", 149),
            CatalogLessonSpec("g1_arabic_p1_u5_l11", 11, "نشاط إثرائي", 150),
            CatalogLessonSpec("g1_arabic_p1_u5_l12", 12, "الحروف الهجائية متحركة بالضم ( أُ - خُ )", 152),
            CatalogLessonSpec("g1_arabic_p1_u5_l13", 13, "الحروف الهجائية متحركة بالضم ( دُ - ظُ )", 155),
            CatalogLessonSpec("g1_arabic_p1_u5_l14", 14, "الحروف الهجائية متحركة بالضم ( عُ - يُ )", 158),
            CatalogLessonSpec("g1_arabic_p1_u5_l15", 15, "الوقت", 161),
            CatalogLessonSpec("g1_arabic_p1_u5_l16", 16, "نشاط إثرائي", 162),
            CatalogLessonSpec("g1_arabic_p1_u5_l17", 17, "تقويم الوحدة الخامسة", 164),
          ),
      ),
      CatalogUnitSpec(
        stableId = "g1_arabic_p1_unit_6",
        unitNumber = 6,
        title = "الوحدة السادسة: الحروف الهجائية ساكنة",
        printedStartPage = 168,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p1_u6_l1", 1, "الحروف الهجائية ساكنة ( أْ - خْ )", 169),
            CatalogLessonSpec("g1_arabic_p1_u6_l2", 2, "الحروف الهجائية ساكنة ( دْ - ظْ )", 171),
            CatalogLessonSpec("g1_arabic_p1_u6_l3", 3, "الحروف الهجائية ساكنة ( عْ - يْ )", 173),
            CatalogLessonSpec("g1_arabic_p1_u6_l4", 4, "الغذاء السليم", 175),
            CatalogLessonSpec("g1_arabic_p1_u6_l5", 5, "تقويم الوحدة السادسة", 176),
          ),
      ),
    )

  suspend fun seedIfMissing(
    unitDao: UnitDao,
    lessonDao: LessonDao,
    bookDao: BookDao,
  ): List<CatalogCorrectionEntry> {
    val runtimeRepairs = mutableListOf<CatalogCorrectionEntry>()
    val matchingBookId =
      bookDao
        .getBooksByGradeAndSubject(1, Subject.ARABIC.id)
        .first()
        .firstOrNull { it.part == BOOK_PART }
        ?.id

    for (unitSpec in units) {
      val existingUnit = unitDao.getUnitByStableId(unitSpec.stableId)
      val tentativePdfUnitStart = unitSpec.printedStartPage + OBSERVED_PDF_TO_PRINTED_OFFSET
      val pdfUnitEnd =
        if (unitSpec.isEndPageConfirmed && unitSpec.printedEndPage > 0) {
          unitSpec.printedEndPage + OBSERVED_PDF_TO_PRINTED_OFFSET
        } else {
          0
        }

      val unitId =
        if (existingUnit != null) {
          val targetBookId = existingUnit.bookId ?: matchingBookId
          val needsRepair =
            existingUnit.title != unitSpec.title ||
              existingUnit.unitNumber != unitSpec.unitNumber ||
              existingUnit.printedStartPage != unitSpec.printedStartPage ||
              existingUnit.printedEndPage != unitSpec.printedEndPage ||
              existingUnit.startPage != tentativePdfUnitStart ||
              existingUnit.endPage != pdfUnitEnd ||
              existingUnit.isPageMappingConfirmed ||
              existingUnit.part != BOOK_PART ||
              existingUnit.bookId != targetBookId
          if (needsRepair) {
            if (existingUnit.title != unitSpec.title) {
              runtimeRepairs.add(
                CatalogCorrectionEntry(
                  stableId = unitSpec.stableId,
                  previousTitle = existingUnit.title,
                  correctedTitle = unitSpec.title,
                  printedStartPage = unitSpec.printedStartPage,
                  previousInferredEndPage = existingUnit.printedEndPage.takeIf { it > 0 },
                  reason = "تصحيح عنوان وحدة مخزن في قاعدة البيانات دون حذف السجل",
                )
              )
            }
            unitDao.insertUnit(
              existingUnit.copy(
                bookId = targetBookId,
                unitNumber = unitSpec.unitNumber,
                title = unitSpec.title,
                startPage = tentativePdfUnitStart,
                endPage = pdfUnitEnd,
                printedStartPage = unitSpec.printedStartPage,
                printedEndPage = unitSpec.printedEndPage,
                isPageMappingConfirmed = false,
                part = BOOK_PART,
              )
            )
          }
          existingUnit.id
        } else {
          unitDao.insertUnit(
            UnitEntity(
              stableId = unitSpec.stableId,
              bookId = matchingBookId,
              grade = 1,
              subject = Subject.ARABIC.id,
              unitNumber = unitSpec.unitNumber,
              title = unitSpec.title,
              startPage = tentativePdfUnitStart,
              endPage = pdfUnitEnd,
              printedStartPage = unitSpec.printedStartPage,
              printedEndPage = unitSpec.printedEndPage,
              isPageMappingConfirmed = false,
              part = BOOK_PART,
              verificationStatus = VerificationStatus.YELLOW,
              contentVersion = "1.0",
            )
          )
        }

      for (lessonSpec in unitSpec.lessons) {
        val existingLesson = lessonDao.getLessonByStableId(lessonSpec.stableId)
        val tentativePdfLessonStart = lessonSpec.printedStartPage + OBSERVED_PDF_TO_PRINTED_OFFSET
        val pdfLessonEnd =
          if (lessonSpec.isEndPageConfirmed && lessonSpec.printedEndPage > 0) {
            lessonSpec.printedEndPage + OBSERVED_PDF_TO_PRINTED_OFFSET
          } else {
            0
          }
        if (existingLesson != null) {
          val targetBookId = existingLesson.bookId ?: matchingBookId
          val needsRepair =
            existingLesson.unitId != unitId ||
              existingLesson.lessonNumber != lessonSpec.orderNumber ||
              existingLesson.title != lessonSpec.title ||
              existingLesson.printedStartPage != lessonSpec.printedStartPage ||
              existingLesson.printedEndPage != lessonSpec.printedEndPage ||
              existingLesson.startPage != tentativePdfLessonStart ||
              existingLesson.endPage != pdfLessonEnd ||
              existingLesson.isPageMappingConfirmed ||
              existingLesson.part != BOOK_PART ||
              existingLesson.bookId != targetBookId
          if (needsRepair) {
            if (existingLesson.title != lessonSpec.title) {
              runtimeRepairs.add(
                CatalogCorrectionEntry(
                  stableId = lessonSpec.stableId,
                  previousTitle = existingLesson.title,
                  correctedTitle = lessonSpec.title,
                  printedStartPage = lessonSpec.printedStartPage,
                  previousInferredEndPage = existingLesson.printedEndPage.takeIf { it > 0 },
                  reason = "تصحيح اسم درس مخزن في قاعدة البيانات دون حذف المعرف",
                )
              )
            }
            lessonDao.insertLesson(
              existingLesson.copy(
                unitId = unitId,
                bookId = targetBookId,
                lessonNumber = lessonSpec.orderNumber,
                title = lessonSpec.title,
                startPage = tentativePdfLessonStart,
                endPage = pdfLessonEnd,
                printedStartPage = lessonSpec.printedStartPage,
                printedEndPage = lessonSpec.printedEndPage,
                isPageMappingConfirmed = false,
                part = BOOK_PART,
              )
            )
          }
        } else {
          lessonDao.insertLesson(
            LessonEntity(
              stableId = lessonSpec.stableId,
              unitId = unitId,
              bookId = matchingBookId,
              grade = 1,
              subject = Subject.ARABIC.id,
              lessonNumber = lessonSpec.orderNumber,
              title = lessonSpec.title,
              startPage = tentativePdfLessonStart,
              endPage = pdfLessonEnd,
              printedStartPage = lessonSpec.printedStartPage,
              printedEndPage = lessonSpec.printedEndPage,
              isPageMappingConfirmed = false,
              part = BOOK_PART,
              verificationStatus = VerificationStatus.YELLOW,
              contentVersion = "1.0",
            )
          )
        }
      }
    }
    return runtimeRepairs
  }
}
