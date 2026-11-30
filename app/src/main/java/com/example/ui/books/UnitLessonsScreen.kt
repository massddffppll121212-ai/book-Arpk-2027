package com.example.ui.books

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.database.entity.BookEntity
import com.example.database.entity.LessonEntity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitLessonsScreen(
  viewModel: UnitLessonsViewModel,
  onBackClick: () -> Unit,
  onOpenBookPage: (Long, Int) -> Unit,
  onOpenAudioClick: ((com.example.data.model.Subject, String) -> Unit)? = null,
  onOpenTutorClick: ((com.example.data.model.Subject, String) -> Unit)? = null,
  onDownloadBookClick: ((com.example.data.model.Subject, String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  var showAddLessonDialog by remember { mutableStateOf(false) }
  var lessonPendingDelete by remember { mutableStateOf<LessonEntity?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = uiState.unit?.title ?: "دروس الوحدة",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            uiState.unit?.let { unit ->
              val partLabel = if (unit.part.isNotBlank()) "${unit.part} • " else ""
              val unitHeading =
                if (unit.unitNumber == 0) "مقدمة الكتاب" else "الوحدة ${unit.unitNumber}"
              val unitSubtitle =
                if (unit.printedStartPage > 0) {
                  val printedRange =
                    when {
                      unit.printedEndPage > unit.printedStartPage ->
                        "${unit.printedStartPage}–${unit.printedEndPage}"
                      unit.printedEndPage == 0 -> "${unit.printedStartPage}–(غير مؤكدة)"
                      else -> "${unit.printedStartPage}"
                    }
                  val pdfPart =
                    if (unit.startPage <= 0) {
                      "PDF: غير محددة بعد"
                    } else {
                      val pdfLabel = if (unit.isPageMappingConfirmed) "PDF" else "PDF مبدئي"
                      val pdfRange =
                        when {
                          unit.endPage > unit.startPage -> "${unit.startPage}–${unit.endPage}"
                          unit.endPage == 0 -> "${unit.startPage}–(غير مؤكدة)"
                          else -> "${unit.startPage}"
                        }
                      "$pdfLabel: $pdfRange"
                    }
                  "$partLabel$unitHeading • مطبوع: $printedRange | $pdfPart"
                } else {
                  "$partLabel$unitHeading • صفحات ${unit.startPage}–${unit.endPage}"
                }
              Text(
                text = unitSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("unit_lessons_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(id = R.string.cd_back),
            )
          }
        },
        actions = {
          val unit = uiState.unit
          val subject =
            com.example.data.model.Subject.fromId(unit?.subject)
              ?: com.example.data.model.Subject.ARABIC
          val contextText =
            unit?.let {
              if (it.printedStartPage > 0) {
                val endLabel =
                  if (it.printedEndPage > it.printedStartPage) "${it.printedEndPage}"
                  else "(غير مؤكدة)"
                "${it.title} (مطبوع: ${it.printedStartPage}–$endLabel)"
              } else {
                "${it.title} (صفحات ${it.startPage}–${it.endPage})"
              }
            }.orEmpty()
          if (onOpenAudioClick != null) {
            IconButton(
              onClick = { onOpenAudioClick(subject, contextText) },
              modifier = Modifier.testTag("unit_audio_button"),
            ) {
              Icon(imageVector = Icons.Default.Headphones, contentDescription = "القراءة الصوتية")
            }
          }
          if (onOpenTutorClick != null) {
            IconButton(
              onClick = { onOpenTutorClick(subject, contextText) },
              modifier = Modifier.testTag("unit_tutor_button"),
            ) {
              Icon(imageVector = Icons.Default.Psychology, contentDescription = "المعلم الذكي")
            }
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
      )
    },
    floatingActionButton = {
      if (uiState.lessons.isNotEmpty()) {
        ExtendedFloatingActionButton(
          onClick = { showAddLessonDialog = true },
          icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
          text = { Text("إضافة درس") },
          modifier = Modifier.testTag("add_lesson_fab"),
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.Center,
    ) {
      if (uiState.lessons.isEmpty()) {
        Column(
          modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(28.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.size(84.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(18.dp))
          Text(
            text = "لا توجد دروس مفهرسة في هذه الوحدة بعد",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("empty_lessons_message"),
          )
          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "يمكنك فهرسة الدروس وربط كل درس برقم صفحته في كتاب PDF الرسمي دون تأليف أي محتوى.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(22.dp))
          Button(
            onClick = { showAddLessonDialog = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.height(52.dp).testTag("empty_add_lesson_button"),
          ) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("إضافة درس من الكتاب")
          }
        }
      } else {
        val unit = uiState.unit
        val unitSubject =
          com.example.data.model.Subject.fromId(unit?.subject)
            ?: com.example.data.model.Subject.ARABIC
        val matchedCatalogSpec =
          if (unit != null && unit.grade == 1 && unitSubject == com.example.data.model.Subject.ARABIC) {
            com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.registeredCatalogBooks
              .firstOrNull { it.part == unit.part }
              ?: com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.registeredCatalogBooks
                .firstOrNull()
          } else {
            null
          }
        val showDownloadBanner =
          unit != null &&
            unit.bookId == null &&
            matchedCatalogSpec != null &&
            onDownloadBookClick != null

        LazyColumn(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxSize().testTag("unit_lessons_list"),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (showDownloadBanner && matchedCatalogSpec != null && onDownloadBookClick != null) {
            item {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth().testTag("unit_lessons_download_banner"),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text =
                      "ملف PDF غير منزّل بعد (${matchedCatalogSpec.bookName}) • اضغط لتنزيل وحفظ الكتاب وفتح الدروس مباشرة",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Button(
                    onClick = {
                      onDownloadBookClick(
                        unitSubject,
                        matchedCatalogSpec.officialUrl,
                      )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("تنزيل وحفظ ${matchedCatalogSpec.bookName} الآن")
                  }
                }
              }
            }
          }

          items(uiState.lessons, key = { it.id }) { lesson ->
            LessonItemCard(
              lesson = lesson,
              onOpenClick = {
                val targetBookId = lesson.bookId ?: uiState.unit?.bookId
                if (targetBookId != null) {
                  val targetPdfPage =
                    if (lesson.startPage > 0) lesson.startPage
                    else lesson.printedStartPage.coerceAtLeast(1)
                  onOpenBookPage(targetBookId, (targetPdfPage - 1).coerceAtLeast(0))
                } else {
                  scope.launch {
                    val snackbarResult =
                      snackbarHostState.showSnackbar(
                        message = "هذا الدرس غير مرتبط بملف PDF بعد.",
                        actionLabel = if (onDownloadBookClick != null) "تنزيل الكتاب" else null,
                      )
                    if (
                      snackbarResult == androidx.compose.material3.SnackbarResult.ActionPerformed &&
                        onDownloadBookClick != null
                    ) {
                      val fallbackUrl =
                        matchedCatalogSpec?.officialUrl
                          ?: com.example.data.catalog.OfficialGrade1ArabicPart1Catalog
                            .registeredCatalogBooks
                            .firstOrNull {
                              it.grade.number == lesson.grade &&
                                it.subject == unitSubject &&
                                (lesson.part.isBlank() || it.part == lesson.part)
                            }
                            ?.officialUrl
                          ?: ""
                      onDownloadBookClick(unitSubject, fallbackUrl)
                    }
                  }
                }
              },
              onDeleteClick = { lessonPendingDelete = lesson },
            )
          }
        }
      }
    }
  }

  if (showAddLessonDialog) {
    AddLessonDialog(
      nextNumber = (uiState.lessons.maxOfOrNull { it.lessonNumber } ?: 0) + 1,
      availableBooks = uiState.availableBooks,
      defaultBookId = uiState.unit?.bookId ?: uiState.availableBooks.firstOrNull()?.id,
      defaultStartPage = uiState.unit?.startPage ?: 1,
      onDismiss = { showAddLessonDialog = false },
      onSave = { number, title, bookId, start, end ->
        viewModel.addLesson(number, title, bookId, start, end)
        showAddLessonDialog = false
      },
    )
  }

  lessonPendingDelete?.let { pending ->
    AlertDialog(
      onDismissRequest = { lessonPendingDelete = null },
      title = { Text("حذف الدرس") },
      text = { Text("هل تريد حذف \"${pending.title}\" من فهرس الوحدة؟") },
      confirmButton = {
        TextButton(
          onClick = {
            viewModel.deleteLesson(pending.id)
            lessonPendingDelete = null
          }
        ) {
          Text("حذف", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { lessonPendingDelete = null }) { Text("إلغاء") }
      },
    )
  }
}

@Composable
private fun LessonItemCard(
  lesson: LessonEntity,
  onOpenClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  Card(
    onClick = onOpenClick,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth().testTag("lesson_card_${lesson.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Surface(
          shape = CircleShape,
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "${lesson.lessonNumber}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = lesson.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            VerificationStatusBadge(status = lesson.verificationStatus)
            val pagesSummary =
              if (lesson.printedStartPage > 0) {
                val printedRange =
                  when {
                    lesson.printedEndPage > lesson.printedStartPage ->
                      "${lesson.printedStartPage}–${lesson.printedEndPage}"
                    lesson.printedEndPage == 0 -> "${lesson.printedStartPage}–(غير مؤكدة)"
                    else -> "${lesson.printedStartPage}"
                  }
                val pdfPart =
                  if (lesson.startPage <= 0) {
                    "PDF: غير محددة بعد"
                  } else {
                    val pdfLabel = if (lesson.isPageMappingConfirmed) "PDF" else "PDF مبدئي"
                    val pdfRange =
                      when {
                        lesson.endPage > lesson.startPage -> "${lesson.startPage}–${lesson.endPage}"
                        lesson.endPage == 0 -> "${lesson.startPage}–(غير مؤكدة)"
                        else -> "${lesson.startPage}"
                      }
                    "$pdfLabel: $pdfRange"
                  }
                val suffix = if (!lesson.isPageMappingConfirmed) " • مطابقة غير مؤكدة" else ""
                "مطبوع: $printedRange | $pdfPart$suffix"
              } else {
                "صفحات ${lesson.startPage}–${lesson.endPage}"
              }
            Text(
              text = pagesSummary,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      IconButton(onClick = onDeleteClick) {
        Icon(
          imageVector = Icons.Default.DeleteOutline,
          contentDescription = "حذف الدرس",
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}

@Composable
private fun AddLessonDialog(
  nextNumber: Int,
  availableBooks: List<BookEntity>,
  defaultBookId: Long?,
  defaultStartPage: Int,
  onDismiss: () -> Unit,
  onSave: (Int, String, Long?, Int, Int) -> Unit,
) {
  var numberText by remember { mutableStateOf(nextNumber.toString()) }
  var title by remember { mutableStateOf("") }
  var startText by remember { mutableStateOf(defaultStartPage.toString()) }
  var endText by remember { mutableStateOf(defaultStartPage.toString()) }
  var selectedBookId by remember { mutableStateOf(defaultBookId) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إضافة درس رسمي للفهرس") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = numberText,
          onValueChange = { numberText = it.filter { ch -> ch.isDigit() } },
          label = { Text("رقم الدرس") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان الدرس كما في الكتاب") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("lesson_title_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = startText,
            onValueChange = { startText = it.filter { ch -> ch.isDigit() } },
            label = { Text("من صفحة") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = endText,
            onValueChange = { endText = it.filter { ch -> ch.isDigit() } },
            label = { Text("إلى صفحة") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        if (availableBooks.isNotEmpty()) {
          Text(
            text = "ربط بملف الكتاب:",
            style = MaterialTheme.typography.labelMedium,
          )
          availableBooks.forEach { book ->
            FilterChip(
              selected = selectedBookId == book.id,
              onClick = { selectedBookId = book.id },
              leadingIcon = {
                Icon(
                  imageVector = Icons.Default.MenuBook,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
              },
              label = { Text(book.name) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            numberText.toIntOrNull() ?: nextNumber,
            title,
            selectedBookId,
            startText.toIntOrNull() ?: 1,
            endText.toIntOrNull() ?: (startText.toIntOrNull() ?: 1),
          )
        },
        enabled = title.isNotBlank(),
      ) {
        Text("حفظ")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
}
