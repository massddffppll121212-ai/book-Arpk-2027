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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.MenuBook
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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.data.model.Subject
import com.example.database.entity.BookEntity
import com.example.database.entity.UnitEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectBooksScreen(
  subject: Subject,
  booksViewModel: BooksViewModel,
  unitsViewModel: SubjectUnitsViewModel,
  onBackClick: () -> Unit,
  onAddBookClick: (Subject) -> Unit,
  onOpenBookClick: (Long) -> Unit,
  onOpenUnitLessonsClick: (Long) -> Unit,
  onDownloadCatalogBookClick: ((Subject, String) -> Unit)? = null,
  initialTab: Int = 0,
  modifier: Modifier = Modifier,
) {
  val booksUiState by booksViewModel.uiState.collectAsStateWithLifecycle()
  val unitsUiState by unitsViewModel.uiState.collectAsStateWithLifecycle()

  var selectedTab by androidx.compose.runtime.saveable.rememberSaveable(subject.id, initialTab) {
    mutableIntStateOf(initialTab.coerceIn(0, 1))
  }
  var bookPendingDelete by remember { mutableStateOf<BookEntity?>(null) }
  var unitPendingDelete by remember { mutableStateOf<UnitEntity?>(null) }
  var showAddUnitDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = subject.displayName,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = booksUiState.currentGrade.displayName,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("subject_books_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(id = R.string.cd_back),
            )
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
      if (selectedTab == 0 && booksUiState.books.isNotEmpty()) {
        ExtendedFloatingActionButton(
          onClick = { onAddBookClick(subject) },
          icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
          text = { Text(text = stringResource(id = R.string.action_add_pdf_book)) },
          modifier = Modifier.testTag("subject_add_book_fab"),
        )
      } else if (selectedTab == 1 && unitsUiState.units.isNotEmpty()) {
        ExtendedFloatingActionButton(
          onClick = { showAddUnitDialog = true },
          icon = { Icon(imageVector = Icons.Default.Add, contentDescription = null) },
          text = { Text(text = "إضافة وحدة") },
          modifier = Modifier.testTag("subject_add_unit_fab"),
        )
      }
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxSize()) {
        PrimaryTabRow(
          selectedTabIndex = selectedTab,
          containerColor = MaterialTheme.colorScheme.background,
        ) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            text = { Text("الكتب (${booksUiState.books.size})") },
            modifier = Modifier.testTag("tab_books"),
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            text = { Text("الوحدات والدروس (${unitsUiState.units.size})") },
            modifier = Modifier.testTag("tab_units"),
          )
        }

        val pendingCatalogBooks =
          if (onDownloadCatalogBookClick != null) {
            com.example.data.catalog.OfficialGrade1ArabicPart1Catalog.registeredCatalogBooks.filter {
              spec ->
              spec.grade == booksUiState.currentGrade &&
                spec.subject == subject &&
                booksUiState.books.none { it.part == spec.part }
            }
          } else {
            emptyList()
          }

        if (selectedTab == 0) {
          if (booksUiState.books.isEmpty()) {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              items(pendingCatalogBooks, key = { "pending_books_${it.part}" }) { spec ->
                val bannerTag =
                  if (spec.part == com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.BOOK_PART) {
                    "books_tab_catalog_link_banner_p2"
                  } else {
                    "books_tab_catalog_link_banner"
                  }
                val buttonTag =
                  if (spec.part == com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.BOOK_PART) {
                    "auto_download_catalog_book_button_p2"
                  } else {
                    "auto_download_catalog_book_button"
                  }
                OfficialBookLinkBanner(
                  spec = spec,
                  buttonTag = buttonTag,
                  onClick = { onDownloadCatalogBookClick?.invoke(subject, spec.officialUrl) },
                  modifier = Modifier.widthIn(max = 520.dp).testTag(bannerTag),
                )
              }
              item {
                EmptyBooksState(
                  onAddBookClick = { onAddBookClick(subject) },
                  modifier = Modifier.widthIn(max = 520.dp),
                )
              }
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(booksUiState.books, key = { it.id }) { book ->
                BookItemCard(
                  book = book,
                  onOpenClick = { onOpenBookClick(book.id) },
                  onDeleteClick = { bookPendingDelete = book },
                )
              }
              items(pendingCatalogBooks, key = { "pending_books_${it.part}" }) { spec ->
                val bannerTag =
                  if (spec.part == com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.BOOK_PART) {
                    "books_tab_catalog_link_banner_p2"
                  } else {
                    "books_tab_catalog_link_banner"
                  }
                val buttonTag =
                  if (spec.part == com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.BOOK_PART) {
                    "auto_download_catalog_book_button_p2"
                  } else {
                    "auto_download_catalog_book_button"
                  }
                OfficialBookLinkBanner(
                  spec = spec,
                  buttonTag = buttonTag,
                  onClick = { onDownloadCatalogBookClick?.invoke(subject, spec.officialUrl) },
                  modifier = Modifier.testTag(bannerTag),
                )
              }
            }
          }
        } else {
          if (unitsUiState.units.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              EmptyUnitsState(
                onAddUnitClick = { showAddUnitDialog = true },
                modifier = Modifier.widthIn(max = 520.dp),
              )
            }
          } else {
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              items(pendingCatalogBooks, key = { "pending_units_${it.part}" }) { spec ->
                val bannerTag =
                  if (spec.part == com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.BOOK_PART) {
                    "catalog_link_book_banner_p2"
                  } else {
                    "catalog_link_book_banner"
                  }
                val buttonTag =
                  if (spec.part == com.example.data.catalog.OfficialGrade1ArabicPart2Catalog.BOOK_PART) {
                    "auto_download_catalog_book_button_units_p2"
                  } else {
                    "auto_download_catalog_book_button"
                  }
                OfficialBookLinkBanner(
                  spec = spec,
                  buttonTag = buttonTag,
                  onClick = { onDownloadCatalogBookClick?.invoke(subject, spec.officialUrl) },
                  modifier = Modifier.testTag(bannerTag),
                )
              }

              items(unitsUiState.units, key = { it.id }) { unit ->
                UnitItemCard(
                  unit = unit,
                  onOpenClick = { onOpenUnitLessonsClick(unit.id) },
                  onDeleteClick = { unitPendingDelete = unit },
                )
              }
            }
          }
        }
      }
    }
  }

  bookPendingDelete?.let { pending ->
    AlertDialog(
      onDismissRequest = { bookPendingDelete = null },
      title = { Text(text = "حذف الكتاب") },
      text = { Text(text = "هل تريد حذف \"${pending.name}\" من مكتبتك المحلية؟") },
      confirmButton = {
        TextButton(
          onClick = {
            booksViewModel.deleteBook(pending)
            bookPendingDelete = null
          }
        ) {
          Text(text = "حذف", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { bookPendingDelete = null }) { Text(text = "إلغاء") }
      },
    )
  }

  unitPendingDelete?.let { pending ->
    AlertDialog(
      onDismissRequest = { unitPendingDelete = null },
      title = { Text(text = "حذف الوحدة") },
      text = { Text(text = "هل تريد حذف \"${pending.title}\" وجميع دروسها المفهرسة؟") },
      confirmButton = {
        TextButton(
          onClick = {
            unitsViewModel.deleteUnit(pending.id)
            unitPendingDelete = null
          }
        ) {
          Text(text = "حذف", color = MaterialTheme.colorScheme.error)
        }
      },
      dismissButton = {
        TextButton(onClick = { unitPendingDelete = null }) { Text(text = "إلغاء") }
      },
    )
  }

  if (showAddUnitDialog) {
    AddUnitDialog(
      nextNumber = (unitsUiState.units.maxOfOrNull { it.unitNumber } ?: 0) + 1,
      availableBooks = booksUiState.books,
      onDismiss = { showAddUnitDialog = false },
      onSave = { number, title, bookId, start, end ->
        unitsViewModel.addUnit(
          grade = unitsUiState.currentGrade,
          unitNumber = number,
          title = title,
          bookId = bookId,
          startPage = start,
          endPage = end,
        )
        showAddUnitDialog = false
      },
    )
  }
}

@Composable
private fun OfficialBookLinkBanner(
  spec: com.example.data.catalog.RegisteredBookCatalogSpec,
  buttonTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = "كتاب ${spec.bookName} (مفهرس: ${spec.unitsCount} أقسام/وحدات • ${spec.lessonsCount} درساً)",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text =
          "اضغط لتنزيل ملف PDF من الرابط المحفوظ (${spec.sourceLabel})، وسيُحفظ تلقائياً في التطبيق وتُرتب وتُربط به الوحدات والدروس (${spec.lessonsCount} عنصراً).",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
      Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag(buttonTag),
      ) {
        Text("تنزيل وحفظ وترتيب الكتاب تلقائياً")
      }
    }
  }
}

@Composable
private fun EmptyUnitsState(
  onAddUnitClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(28.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Surface(
      shape = CircleShape,
      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
      modifier = Modifier.size(84.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Default.FolderOpen,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(40.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(18.dp))
    Text(
      text = "لا توجد وحدات مفهرسة بعد",
      style = MaterialTheme.typography.titleLarge,
      fontWeight = FontWeight.Bold,
      textAlign = TextAlign.Center,
      modifier = Modifier.testTag("empty_units_message"),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = "لا نضيف وحدات أو دروساً من تأليفنا. يمكنك فهرسة وحدات الكتاب الرسمي وربطها بأرقام صفحات ملف PDF.",
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(22.dp))
    Button(
      onClick = onAddUnitClick,
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.height(52.dp).testTag("empty_add_unit_button"),
    ) {
      Icon(imageVector = Icons.Default.Add, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text("إضافة وحدة دراسية")
    }
  }
}

@Composable
private fun UnitItemCard(
  unit: UnitEntity,
  onOpenClick: () -> Unit,
  onDeleteClick: () -> Unit,
) {
  Card(
    onClick = onOpenClick,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth().testTag("unit_card_${unit.id}"),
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
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(46.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(
              text = "${unit.unitNumber}",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = unit.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            VerificationStatusBadge(status = unit.verificationStatus)
            val pagesSummary =
              if (unit.printedStartPage > 0) {
                val printedRange =
                  if (unit.printedEndPage > unit.printedStartPage) {
                    "${unit.printedStartPage}–${unit.printedEndPage}"
                  } else if (unit.printedEndPage == 0) {
                    "${unit.printedStartPage}–(غير مؤكدة)"
                  } else {
                    "${unit.printedStartPage}"
                  }
                val partPrefix = if (unit.part.isNotBlank()) "${unit.part} • " else ""
                val pdfPart =
                  if (unit.startPage <= 0) {
                    "PDF: غير محددة بعد"
                  } else {
                    val pdfLabel = if (unit.isPageMappingConfirmed) "PDF" else "PDF مبدئي"
                    val pdfRange =
                      if (unit.endPage > unit.startPage) {
                        "${unit.startPage}–${unit.endPage}"
                      } else if (unit.endPage == 0) {
                        "${unit.startPage}–(غير مؤكدة)"
                      } else {
                        "${unit.startPage}"
                      }
                    "$pdfLabel: $pdfRange"
                  }
                val suffix = if (!unit.isPageMappingConfirmed) " • مطابقة غير مؤكدة" else ""
                "${partPrefix}مطبوع: $printedRange | $pdfPart$suffix"
              } else {
                val partPrefix = if (unit.part.isNotBlank()) "${unit.part} • " else ""
                "${partPrefix}صفحات ${unit.startPage}–${unit.endPage}"
              }
            Text(
              text = pagesSummary,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onDeleteClick) {
          Icon(
            imageVector = Icons.Default.DeleteOutline,
            contentDescription = "حذف الوحدة",
            tint = MaterialTheme.colorScheme.error,
          )
        }
        Icon(
          imageVector = Icons.Default.KeyboardArrowLeft,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun AddUnitDialog(
  nextNumber: Int,
  availableBooks: List<BookEntity>,
  onDismiss: () -> Unit,
  onSave: (Int, String, Long?, Int, Int) -> Unit,
) {
  var numberText by remember { mutableStateOf(nextNumber.toString()) }
  var title by remember { mutableStateOf("") }
  var startText by remember { mutableStateOf("1") }
  var endText by remember { mutableStateOf("10") }
  var selectedBookId by remember { mutableStateOf(availableBooks.firstOrNull()?.id) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إضافة وحدة رسمية للفهرس") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = numberText,
          onValueChange = { numberText = it.filter { ch -> ch.isDigit() } },
          label = { Text("رقم الوحدة") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان الوحدة كما في الكتاب") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("unit_title_input"),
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
            endText.toIntOrNull() ?: 1,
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
