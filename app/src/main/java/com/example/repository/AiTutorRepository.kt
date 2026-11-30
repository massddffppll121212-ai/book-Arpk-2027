package com.example.repository

import com.example.data.model.Grade
import com.example.data.model.StableIdGenerator
import com.example.data.model.Subject
import com.example.data.model.VerificationStatus
import com.example.database.dao.AiTutorMessageDao
import com.example.database.dao.BookDao
import com.example.database.dao.UnitDao
import com.example.database.entity.AiTutorMessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

enum class TutorMode(val key: String, val arabicLabel: String, val description: String) {
  SCHOOL_EXPLANATION(
    key = "SCHOOL_EXPLANATION",
    arabicLabel = "شرح المدرسة",
    description = "التزام بمنهج الكتاب المدرسي الرسمي وبالترتيب الصحيح للدروس",
  ),
  INTERACTIVE(
    key = "INTERACTIVE",
    arabicLabel = "المعلم التفاعلي",
    description = "حوار مبسط يتدرج حسب مستوى الطالب وفهمه",
  );

  companion object {
    fun fromKey(key: String?): TutorMode =
      entries.firstOrNull { it.key == key } ?: SCHOOL_EXPLANATION
  }
}

enum class TutorPromptIntent(val arabicLabel: String) {
  EXPLAIN("اشرح لي"),
  SIMPLIFY("بسّط الفكرة"),
  EXAMPLE("أعطني مثالاً"),
  PRACTICE("تدريب سريع"),
  REVIEW("مراجعة الدرس"),
  FREE_QUESTION("سؤال الطالب"),
}

data class AiTutorReply(
  val text: String,
  val isPlaceholder: Boolean,
  val usedApprovedBookCount: Int,
  val usedLocalReviewBookCount: Int,
)

interface AiTutorRepository {
  val isCloudAiEnabled: Boolean
  fun observeMessages(grade: Grade, subject: Subject): Flow<List<AiTutorMessageEntity>>
  suspend fun sendMessage(
    grade: Grade,
    subject: Subject,
    mode: TutorMode,
    intent: TutorPromptIntent,
    userPrompt: String,
    lessonContextTitle: String? = null,
    lessonPageText: String? = null,
  ): AiTutorReply

  suspend fun clearConversation(grade: Grade, subject: Subject)
}

/**
 * Curriculum-grounded placeholder implementation used when Firebase AI Logic is not enabled.
 * Never embeds API keys, never calls direct REST endpoints, and never invents Ministry textbook facts.
 */
class CurriculumAwarePlaceholderAiRepository(
  private val messageDao: AiTutorMessageDao,
  private val bookDao: BookDao,
  private val unitDao: UnitDao,
) : AiTutorRepository {

  override val isCloudAiEnabled: Boolean = false

  override fun observeMessages(grade: Grade, subject: Subject): Flow<List<AiTutorMessageEntity>> =
    messageDao.observeMessages(grade.number, subject.id)

  override suspend fun sendMessage(
    grade: Grade,
    subject: Subject,
    mode: TutorMode,
    intent: TutorPromptIntent,
    userPrompt: String,
    lessonContextTitle: String?,
    lessonPageText: String?,
  ): AiTutorReply {
    val cleanPrompt = userPrompt.trim().ifBlank { intent.arabicLabel }
    messageDao.insertMessage(
      AiTutorMessageEntity(
        stableId = StableIdGenerator.genericId("msg"),
        grade = grade.number,
        subject = subject.id,
        mode = mode.key,
        role = "USER",
        text = cleanPrompt,
        isPlaceholder = false,
      )
    )

    val subjectBooks = bookDao.getBooksByGradeAndSubject(grade.number, subject.id).first()
    val approvedBooks = subjectBooks.filter { it.verificationStatus == VerificationStatus.GREEN }
    val reviewBooks = subjectBooks.filter { it.verificationStatus == VerificationStatus.YELLOW }
    val units = unitDao.getUnitsByGradeAndSubject(grade.number, subject.id).first()

    val replyBody = buildString {
      appendLine("📌 [نموذج استجابة تجريبي — يتطلب الذكاء الاصطناعي التفاعلي تفعيل Firebase AI Logic]")
      appendLine()
      appendLine("الصف: ${grade.displayName} • المادة: ${subject.displayName} • الوضع: ${mode.arabicLabel}")
      if (!lessonContextTitle.isNullOrBlank()) {
        appendLine("الدرس المحدد: $lessonContextTitle")
      }
      appendLine()

      if (approvedBooks.isEmpty() && lessonPageText.isNullOrBlank()) {
        appendLine("⚠️ وضوح المرجعية:")
        if (reviewBooks.isEmpty()) {
          appendLine(
            "لا يوجد كتاب رسمي معتمد (حالة خضراء) أو نص صفحة مضاف في هذه المادة بعد، ولذلك لا يقوم المعلم بتأليف معلومات غير موثقة."
          )
        } else {
          appendLine(
            "يوجد ${reviewBooks.size} كتاب محلي بحالة «يحتاج مراجعة» (${reviewBooks.joinToString("، ") { it.name }}). يمكنك فتح القارئ في وضع «القراءة المريحة» وإضافة نص الصفحة أو ربط الوحدات (${units.size} وحدة مفهرسة) لإظهارها هنا."
          )
        }
      } else {
        val excerpt = lessonPageText.orEmpty().trim().take(280)
        when (mode) {
          TutorMode.SCHOOL_EXPLANATION -> {
            appendLine("📖 خطوات شرح المدرسة (${intent.arabicLabel}):")
            if (excerpt.isNotBlank()) {
              appendLine("• النص المرجعي من الصفحة: «$excerpt»")
            }
            appendLine("• عند تفعيل Firebase AI Logic سيتم توليد شرح مدرسي منظم خطوةً بخطوة من هذا النص فقط دون إضافة معلومات خارج المنهج.")
          }
          TutorMode.INTERACTIVE -> {
            appendLine("🌟 المعلم التفاعلي (${intent.arabicLabel}):")
            if (excerpt.isNotBlank()) {
              appendLine("• سننطلق معاً من فقرة الدرس: «$excerpt»")
            }
            appendLine("• عند تفعيل Firebase AI Logic سيتحاور المعلم مع الطالب بأسلوب مبسط ويتحقق من فهمه خطوةً بخطوة.")
          }
        }
      }

      appendLine()
      append("لتشغيل الذكاء الاصطناعي الحقيقي (Gemini عبر Firebase AI Logic دون كشف مفاتيح API)، فعّل Firebase في الجلسة القادمة.")
    }

    messageDao.insertMessage(
      AiTutorMessageEntity(
        stableId = StableIdGenerator.genericId("msg"),
        grade = grade.number,
        subject = subject.id,
        mode = mode.key,
        role = "ASSISTANT",
        text = replyBody,
        isPlaceholder = true,
      )
    )

    return AiTutorReply(
      text = replyBody,
      isPlaceholder = true,
      usedApprovedBookCount = approvedBooks.size,
      usedLocalReviewBookCount = reviewBooks.size,
    )
  }

  override suspend fun clearConversation(grade: Grade, subject: Subject) {
    messageDao.clearConversation(grade.number, subject.id)
  }
}
