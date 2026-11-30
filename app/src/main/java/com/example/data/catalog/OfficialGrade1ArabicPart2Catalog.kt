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

/**
 * فهرس كتاب:
 * الصف الأول الأساسي – لغتي العربية – الجزء الثاني
 * مصدر صورة الفهرس: لقطة شاشة لصفحة من موقع `alktab24.online` تعرض «فهرس الكتاب».
 *
 * ملاحظات توثيقية دقيقة:
 * - صفحة الفهرس المطبوعة رقم (5) تقابل صفحة ملف PDF رقم (6) من إجمالي (130) صفحة ظاهرة في العارض.
 * - لا يُعمَّم فارق (+1) على بقية الوحدات والدروس قبل تنزيل ملف PDF الكامل وفحصه؛ لذا تبقى `startPage = 0` و `endPage = 0`.
 * - لا تُخترع أرقام نهايات الدروس أو الوحدات (`printedEndPage = 0`، ويشمل ذلك الوحدة السابعة وتقويمها).
 * - لا يُوصَف رابط التنزيل بأنه رابط رسمي من وزارة التربية والتعليم أو مصدر موثق إلا بعد التحقق من مصدره الفعلي.
 */
object OfficialGrade1ArabicPart2Catalog {

  const val OFFICIAL_BOOK_URL: String =
    "https://drive.usercontent.google.com/u/0/uc?id=1yzmwjiD_3fKjP7T6eiMqy5BULWm22hdx&export=download"

  const val DRIVE_FILE_ID: String = "1yzmwjiD_3fKjP7T6eiMqy5BULWm22hdx"
  const val BOOK_DISPLAY_NAME: String = "لغتي العربية – الجزء الثاني"
  const val BOOK_PART: String = "الجزء الثاني"
  const val TOC_PRINTED_PAGE: Int = 5
  const val TOC_PDF_PAGE: Int = 6
  const val OBSERVED_PDF_TOTAL_PAGES: Int = 130
  const val OBSERVED_SOURCE_SITE: String = "alktab24.online"
  const val IS_OFFICIAL_SOURCE_VERIFIED: Boolean = false

  val correctionChangelog: List<CatalogCorrectionEntry> =
    listOf(
      CatalogCorrectionEntry(
        stableId = "g1_arabic_p2_all_end_pages",
        previousTitle = "أرقام نهايات مستنتجة تلقائياً (3، 5، 46، 13..115) وتعميم +1",
        correctedTitle = "إلغاء النهايات المستنتجة (=0 غير مؤكدة) وعدم تعميم +1 على PDF حتى فحص ملف 130 صفحة",
        printedStartPage = TOC_PRINTED_PAGE,
        previousInferredEndPage = 115,
        reason = "توثيق أن صفحة الفهرس 5 = PDF 6 فقط، وحظر تعميم +1 أو اختراع نهايات الدروس قبل فحص PDF الفعلي",
      )
    )

  val units: List<CatalogUnitSpec> =
    listOf(
      CatalogUnitSpec(
        stableId = "g1_arabic_p2_unit_0",
        unitNumber = 0,
        title = "تصدير ومقدمة الكتاب",
        printedStartPage = 3,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p2_u0_l1", 1, "تَصْدِير", 3),
            CatalogLessonSpec("g1_arabic_p2_u0_l2", 2, "مُقَدِّمَة", 4),
          ),
      ),
      CatalogUnitSpec(
        stableId = "g1_arabic_p2_unit_5",
        unitNumber = 5,
        title = "الوَحْدَةُ الخَامِسَةُ",
        printedStartPage = 6,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p2_u5_l1", 1, "الدَّرْسُ الأَوَّلُ: الفُسْتَانُ جَمِيلٌ", 7),
            CatalogLessonSpec("g1_arabic_p2_u5_l2", 2, "الدَّرْسُ الثَّانِي: طَارِقٌ وَالقَمَرُ", 14),
            CatalogLessonSpec("g1_arabic_p2_u5_l3", 3, "الدَّرْسُ الثَّالِثُ: كَمَالٌ فِي المَكْتَبَةِ", 21),
            CatalogLessonSpec("g1_arabic_p2_u5_l4", 4, "الدَّرْسُ الرَّابِعُ: لَيْلَةُ العِيدِ", 28),
            CatalogLessonSpec("g1_arabic_p2_u5_l5", 5, "الدَّرْسُ الخَامِسُ: مُحَمَّدٌ فِي المَدْرَسَةِ", 35),
            CatalogLessonSpec("g1_arabic_p2_u5_l6", 6, "الدَّرْسُ السَّادِسُ: تَقْوِيمُ الوَحْدَةِ الخَامِسَةِ", 42),
          ),
      ),
      CatalogUnitSpec(
        stableId = "g1_arabic_p2_unit_6",
        unitNumber = 6,
        title = "الوَحْدَةُ السَّادِسَةُ",
        printedStartPage = 47,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p2_u6_l1", 1, "الدَّرْسُ الأَوَّلُ: نَوَالُ وَنِضَالٌ", 48),
            CatalogLessonSpec("g1_arabic_p2_u6_l2", 2, "الدَّرْسُ الثَّانِي: هِلَالُ الشَّهْرِ", 55),
            CatalogLessonSpec("g1_arabic_p2_u6_l3", 3, "الدَّرْسُ الثَّالِثُ: وَفَاءُ وَوِسَامٌ", 62),
            CatalogLessonSpec("g1_arabic_p2_u6_l4", 4, "الدَّرْسُ الرَّابِعُ: اليَمَنُ", 69),
            CatalogLessonSpec("g1_arabic_p2_u6_l5", 5, "الدَّرْسُ الخَامِسُ: تَقْوِيمُ الوَحْدَةِ السَّادِسَةِ", 76),
          ),
      ),
      CatalogUnitSpec(
        stableId = "g1_arabic_p2_unit_7",
        unitNumber = 7,
        title = "الوَحْدَةُ السَّابِعَةُ",
        printedStartPage = 83,
        lessons =
          listOf(
            CatalogLessonSpec("g1_arabic_p2_u7_l1", 1, "الدَّرْسُ الأَوَّلُ: عَلَمٌ يَمَنِيٌّ", 84),
            CatalogLessonSpec("g1_arabic_p2_u7_l2", 2, "الدَّرْسُ الثَّانِي: المَسْجِدُ الأَقْصَى", 91),
            CatalogLessonSpec("g1_arabic_p2_u7_l3", 3, "الدَّرْسُ الثَّالِثُ: القُدْوَةُ فَاطِمَةُ", 97),
            CatalogLessonSpec("g1_arabic_p2_u7_l4", 4, "الدَّرْسُ الرَّابِعُ: نَزِيهٌ وَوَلَدَاهُ", 103),
            CatalogLessonSpec("g1_arabic_p2_u7_l5", 5, "الدَّرْسُ الخَامِسُ: الوَلَدُ السَّعِيدُ", 110),
            CatalogLessonSpec("g1_arabic_p2_u7_l6", 6, "الدَّرْسُ السَّادِسُ: تَقْوِيمُ الوَحْدَةِ السَّابِعَةِ", 116),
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
        .getBooksByGradeAndSubject(Grade.GRADE_1.number, Subject.ARABIC.id)
        .first()
        .firstOrNull { it.part == BOOK_PART }
        ?.id

    for (unitSpec in units) {
      val existingUnit = unitDao.getUnitByStableId(unitSpec.stableId)
      val unitId =
        if (existingUnit != null) {
          val targetBookId = existingUnit.bookId ?: matchingBookId
          val needsRepair =
            existingUnit.title != unitSpec.title ||
              existingUnit.unitNumber != unitSpec.unitNumber ||
              existingUnit.printedStartPage != unitSpec.printedStartPage ||
              existingUnit.printedEndPage != 0 ||
              existingUnit.startPage != 0 ||
              existingUnit.endPage != 0 ||
              existingUnit.isPageMappingConfirmed ||
              existingUnit.part != BOOK_PART ||
              existingUnit.bookId != targetBookId
          if (needsRepair) {
            if (existingUnit.startPage != 0 || existingUnit.printedEndPage != 0 || existingUnit.title != unitSpec.title) {
              runtimeRepairs.add(
                CatalogCorrectionEntry(
                  stableId = unitSpec.stableId,
                  previousTitle = existingUnit.title,
                  correctedTitle = unitSpec.title,
                  printedStartPage = unitSpec.printedStartPage,
                  previousInferredEndPage = existingUnit.printedEndPage.takeIf { it > 0 },
                  reason = "إلغاء تعميم +1 أو نهاية وحدة غير مؤكدة مع حفظ المعرف والربط",
                )
              )
            }
            unitDao.insertUnit(
              existingUnit.copy(
                bookId = targetBookId,
                unitNumber = unitSpec.unitNumber,
                title = unitSpec.title,
                startPage = 0,
                endPage = 0,
                printedStartPage = unitSpec.printedStartPage,
                printedEndPage = 0,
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
              grade = Grade.GRADE_1.number,
              subject = Subject.ARABIC.id,
              unitNumber = unitSpec.unitNumber,
              title = unitSpec.title,
              startPage = 0,
              endPage = 0,
              printedStartPage = unitSpec.printedStartPage,
              printedEndPage = 0,
              isPageMappingConfirmed = false,
              part = BOOK_PART,
              verificationStatus = VerificationStatus.YELLOW,
              contentVersion = "1.0",
            )
          )
        }

      for (lessonSpec in unitSpec.lessons) {
        val existingLesson = lessonDao.getLessonByStableId(lessonSpec.stableId)
        if (existingLesson != null) {
          val targetBookId = existingLesson.bookId ?: matchingBookId
          val needsRepair =
            existingLesson.unitId != unitId ||
              existingLesson.lessonNumber != lessonSpec.orderNumber ||
              existingLesson.title != lessonSpec.title ||
              existingLesson.printedStartPage != lessonSpec.printedStartPage ||
              existingLesson.printedEndPage != 0 ||
              existingLesson.startPage != 0 ||
              existingLesson.endPage != 0 ||
              existingLesson.isPageMappingConfirmed ||
              existingLesson.part != BOOK_PART ||
              existingLesson.bookId != targetBookId
          if (needsRepair) {
            if (existingLesson.startPage != 0 || existingLesson.printedEndPage != 0 || existingLesson.title != lessonSpec.title) {
              runtimeRepairs.add(
                CatalogCorrectionEntry(
                  stableId = lessonSpec.stableId,
                  previousTitle = existingLesson.title,
                  correctedTitle = lessonSpec.title,
                  printedStartPage = lessonSpec.printedStartPage,
                  previousInferredEndPage = existingLesson.printedEndPage.takeIf { it > 0 },
                  reason = "إلغاء تعميم +1 أو نهاية درس غير مؤكدة مع حفظ المعرف والربط",
                )
              )
            }
            lessonDao.insertLesson(
              existingLesson.copy(
                unitId = unitId,
                bookId = targetBookId,
                lessonNumber = lessonSpec.orderNumber,
                title = lessonSpec.title,
                startPage = 0,
                endPage = 0,
                printedStartPage = lessonSpec.printedStartPage,
                printedEndPage = 0,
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
              grade = Grade.GRADE_1.number,
              subject = Subject.ARABIC.id,
              lessonNumber = lessonSpec.orderNumber,
              title = lessonSpec.title,
              startPage = 0,
              endPage = 0,
              printedStartPage = lessonSpec.printedStartPage,
              printedEndPage = 0,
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
