package com.example.ui.reader

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
  viewModel: PdfReaderViewModel,
  onBackClick: () -> Unit,
  onOpenAudioForPage: ((Int, String) -> Unit)? = null,
  onAskTutorForPage: ((String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  var scale by remember(uiState.currentPageIndex, uiState.displayMode) {
    mutableFloatStateOf(
      if (uiState.displayMode == ReaderDisplayMode.MOBILE_COMFORT) 1.15f else 1f
    )
  }
  var offset by remember(uiState.currentPageIndex) { mutableStateOf(Offset.Zero) }
  var showQuickJumpDialog by remember { mutableStateOf(false) }
  var showEditPageTextDialog by remember { mutableStateOf(false) }
  var showIndexUnitDialog by remember { mutableStateOf(false) }

  // Subtle paper-flip animation trigger when changing page in PAPER_BOOK mode
  var flipDirection by remember { mutableIntStateOf(0) }
  val flipAngle by
    animateFloatAsState(
      targetValue = if (flipDirection == 0) 0f else flipDirection * 6f,
      animationSpec = tween(durationMillis = 180),
      label = "paper_flip",
    )
  LaunchedEffect(uiState.currentPageIndex) {
    flipDirection = 0
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      Column {
        TopAppBar(
          title = {
            Column {
              Text(
                text = uiState.book?.name ?: "عارض الكتاب",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (uiState.totalPages > 0) {
                Text(
                  text =
                    "صفحة ${uiState.currentPageIndex + 1} من ${uiState.totalPages} • ${uiState.displayMode.arabicLabel}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBackClick,
              modifier = Modifier.testTag("reader_back_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(id = R.string.cd_back),
              )
            }
          },
          actions = {
            if (uiState.totalPages > 0) {
              IconButton(
                onClick = { showIndexUnitDialog = true },
                modifier = Modifier.testTag("reader_index_unit_button"),
              ) {
                Icon(imageVector = Icons.Default.BookmarkAdd, contentDescription = "فهرسة وحدة من هذه الصفحة")
              }
              IconButton(
                onClick = { showQuickJumpDialog = true },
                modifier = Modifier.testTag("reader_quick_jump_button"),
              ) {
                Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = "انتقال سريع لصفحة")
              }
              if (onOpenAudioForPage != null) {
                IconButton(
                  onClick = {
                    val pageText = uiState.currentPageRecord?.extractedText.orEmpty()
                    onOpenAudioForPage(uiState.currentPageIndex + 1, pageText)
                  },
                  modifier = Modifier.testTag("reader_audio_button"),
                ) {
                  Icon(imageVector = Icons.Default.Headphones, contentDescription = "الاستماع للصفحة")
                }
              }
              if (onAskTutorForPage != null) {
                IconButton(
                  onClick = {
                    val pageText = uiState.currentPageRecord?.extractedText.orEmpty()
                    onAskTutorForPage(pageText)
                  },
                  modifier = Modifier.testTag("reader_tutor_button"),
                ) {
                  Icon(imageVector = Icons.Default.Psychology, contentDescription = "اسأل المعلم الذكي")
                }
              }
            }
          },
          colors =
            TopAppBarDefaults.topAppBarColors(
              containerColor = MaterialTheme.colorScheme.surface,
              titleContentColor = MaterialTheme.colorScheme.onSurface,
            ),
        )

        if (uiState.totalPages > 0) {
          Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              ReaderDisplayMode.entries.forEach { mode ->
                FilterChip(
                  selected = uiState.displayMode == mode,
                  onClick = { viewModel.setDisplayMode(mode) },
                  label = {
                    Text(
                      text = mode.arabicLabel,
                      style = MaterialTheme.typography.labelSmall,
                      maxLines = 1,
                    )
                  },
                  modifier = Modifier.weight(1f).testTag("reader_mode_${mode.name.lowercase()}"),
                )
              }
            }
          }
        }
      }
    },
    bottomBar = {
      if (uiState.totalPages > 0) {
        Surface(
          tonalElevation = 3.dp,
          color = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
              progress = {
                (uiState.currentPageIndex + 1).toFloat() / uiState.totalPages.coerceAtLeast(1)
              },
              modifier = Modifier.fillMaxWidth().height(4.dp),
            )
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              FilledTonalButton(
                onClick = {
                  flipDirection = -1
                  viewModel.goToPreviousPage()
                },
                enabled = uiState.currentPageIndex > 0 && !uiState.isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("reader_prev_page_button"),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                  contentDescription = null,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("السابق")
              }

              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = {
                    val nextScale = (scale - 0.3f).coerceIn(1f, 3.5f)
                    scale = nextScale
                    if (nextScale <= 1f) offset = Offset.Zero
                  },
                  enabled = scale > 1f,
                  modifier = Modifier.testTag("reader_zoom_out_button"),
                ) {
                  Icon(imageVector = Icons.Default.ZoomOut, contentDescription = "تصغير")
                }

                TextButton(
                  onClick = { showQuickJumpDialog = true },
                  modifier = Modifier.testTag("reader_page_counter_button"),
                ) {
                  Text(
                    text = "${uiState.currentPageIndex + 1} / ${uiState.totalPages}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }

                IconButton(
                  onClick = { scale = (scale + 0.3f).coerceIn(1f, 3.5f) },
                  enabled = scale < 3.5f,
                  modifier = Modifier.testTag("reader_zoom_in_button"),
                ) {
                  Icon(imageVector = Icons.Default.ZoomIn, contentDescription = "تكبير")
                }

                IconButton(
                  onClick = viewModel::toggleOrientation,
                  modifier = Modifier.testTag("reader_orientation_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.ScreenRotation,
                    contentDescription = "تبديل التمرير (${uiState.orientation.arabicLabel})",
                  )
                }
              }

              Button(
                onClick = {
                  flipDirection = 1
                  viewModel.goToNextPage()
                },
                enabled = uiState.currentPageIndex + 1 < uiState.totalPages && !uiState.isLoading,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("reader_next_page_button"),
              ) {
                Text("التالي")
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                  contentDescription = null,
                )
              }
            }
          }
        }
      }
    },
  ) { innerPadding ->
    val canvasBackground =
      when (uiState.displayMode) {
        ReaderDisplayMode.PAPER_BOOK -> Color(0xFFF6EFE0)
        ReaderDisplayMode.FLAT_PDF -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ReaderDisplayMode.MOBILE_COMFORT -> Color(0xFFFBF6EA)
      }

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding).background(canvasBackground),
      contentAlignment = Alignment.Center,
    ) {
      when {
        uiState.isLoading -> CircularProgressIndicator()
        uiState.errorMessage != null -> {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.padding(24.dp),
          ) {
            Text(
              text = uiState.errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(20.dp),
            )
          }
        }
        uiState.pageBitmap != null -> {
          val bitmap = uiState.pageBitmap!!
          val swipeModifier =
            when {
              scale > 1.05f ->
                Modifier.pointerInput(uiState.currentPageIndex) {
                  detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                    scale = newScale
                    offset = if (newScale > 1f) offset + pan else Offset.Zero
                  }
                }
              uiState.orientation == ReaderOrientation.HORIZONTAL ->
                Modifier.pointerInput(uiState.currentPageIndex) {
                  var totalDrag = 0f
                  detectHorizontalDragGestures(
                    onDragEnd = {
                      if (totalDrag > 90f) {
                        flipDirection = 1
                        viewModel.goToNextPage()
                      } else if (totalDrag < -90f) {
                        flipDirection = -1
                        viewModel.goToPreviousPage()
                      }
                      totalDrag = 0f
                    },
                    onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                  )
                }
              else ->
                Modifier.pointerInput(uiState.currentPageIndex) {
                  var totalDrag = 0f
                  detectVerticalDragGestures(
                    onDragEnd = {
                      if (totalDrag < -90f) {
                        flipDirection = 1
                        viewModel.goToNextPage()
                      } else if (totalDrag > 90f) {
                        flipDirection = -1
                        viewModel.goToPreviousPage()
                      }
                      totalDrag = 0f
                    },
                    onVerticalDrag = { _, dragAmount -> totalDrag += dragAmount },
                  )
                }
            }

          if (uiState.displayMode == ReaderDisplayMode.MOBILE_COMFORT) {
            Column(
              modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth().height(420.dp),
              ) {
                Image(
                  bitmap = bitmap.asImageBitmap(),
                  contentDescription = "صفحة ${uiState.currentPageIndex + 1}",
                  contentScale = ContentScale.Fit,
                  modifier =
                    Modifier.fillMaxSize()
                      .padding(6.dp)
                      .then(swipeModifier)
                      .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y,
                      ),
                )
              }

              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "نص الصفحة المريح للقراءة والربط",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                    )
                    OutlinedButton(
                      onClick = { showEditPageTextDialog = true },
                      modifier = Modifier.testTag("edit_page_text_button"),
                    ) {
                      Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text("إضافة / تعديل النص")
                    }
                  }

                  val savedText = uiState.currentPageRecord?.extractedText.orEmpty()
                  if (savedText.isBlank()) {
                    Text(
                      text =
                        "ملف PDF هذا معروض بصيغته الأصلية المصوّرة ولم يُرفق نص مفهرس لهذه الصفحة بعد. يمكنك إدخال نص الصفحة أو ملاحظتها لتفعيل القراءة الصوتية والشرح المباشر.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  } else {
                    Text(
                      text = savedText,
                      style = MaterialTheme.typography.bodyLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                }
              }
            }
          } else {
            val frameModifier =
              if (uiState.displayMode == ReaderDisplayMode.PAPER_BOOK) {
                Modifier.fillMaxSize()
                  .padding(14.dp)
                  .graphicsLayer(
                    rotationY = flipAngle,
                    cameraDistance = 14f,
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                  )
              } else {
                Modifier.fillMaxSize()
                  .padding(8.dp)
                  .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y,
                  )
              }

            Surface(
              shape =
                RoundedCornerShape(
                  if (uiState.displayMode == ReaderDisplayMode.PAPER_BOOK) 14.dp else 4.dp
                ),
              shadowElevation =
                if (uiState.displayMode == ReaderDisplayMode.PAPER_BOOK) 8.dp else 0.dp,
              color = Color.White,
              modifier = Modifier.fillMaxSize().padding(6.dp).then(swipeModifier),
            ) {
              Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "صفحة ${uiState.currentPageIndex + 1}",
                contentScale = ContentScale.Fit,
                modifier = frameModifier,
              )
            }
          }
        }
      }
    }
  }

  if (showQuickJumpDialog && uiState.totalPages > 0) {
    QuickJumpPageDialog(
      currentPage = uiState.currentPageIndex + 1,
      totalPages = uiState.totalPages,
      onDismiss = { showQuickJumpDialog = false },
      onJump = { pageNum ->
        viewModel.goToPage(pageNum)
        showQuickJumpDialog = false
      },
    )
  }

  if (showEditPageTextDialog) {
    EditPageTextDialog(
      pageNumber = uiState.currentPageIndex + 1,
      initialText = uiState.currentPageRecord?.extractedText.orEmpty(),
      initialNote = uiState.currentPageRecord?.summaryNote.orEmpty(),
      onDismiss = { showEditPageTextDialog = false },
      onSave = { text, note ->
        viewModel.saveCurrentPageText(text, note)
        showEditPageTextDialog = false
      },
    )
  }

  if (showIndexUnitDialog) {
    QuickIndexUnitDialog(
      currentPage = uiState.currentPageIndex + 1,
      totalPages = uiState.totalPages,
      onDismiss = { showIndexUnitDialog = false },
      onSave = { unitNum, title, endPage ->
        viewModel.indexUnitFromCurrentPage(unitNum, title, endPage)
        showIndexUnitDialog = false
      },
    )
  }
}

@Composable
private fun QuickJumpPageDialog(
  currentPage: Int,
  totalPages: Int,
  onDismiss: () -> Unit,
  onJump: (Int) -> Unit,
) {
  var sliderValue by remember { mutableFloatStateOf(currentPage.toFloat()) }
  var pageText by remember { mutableStateOf(currentPage.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("الانتقال السريع إلى صفحة") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("اختر رقم الصفحة (من 1 إلى $totalPages):")
        OutlinedTextField(
          value = pageText,
          onValueChange = { input ->
            val digits = input.filter { it.isDigit() }
            pageText = digits
            digits.toIntOrNull()?.let { num ->
              sliderValue = num.coerceIn(1, totalPages).toFloat()
            }
          },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          label = { Text("رقم الصفحة") },
          modifier = Modifier.fillMaxWidth().testTag("quick_jump_input"),
        )
        if (totalPages > 1) {
          Slider(
            value = sliderValue,
            onValueChange = { value ->
              sliderValue = value
              pageText = value.toInt().coerceIn(1, totalPages).toString()
            },
            valueRange = 1f..totalPages.toFloat(),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val target = pageText.toIntOrNull() ?: sliderValue.toInt()
          onJump(target.coerceIn(1, totalPages))
        }
      ) {
        Text("انتقال")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
}

@Composable
private fun EditPageTextDialog(
  pageNumber: Int,
  initialText: String,
  initialNote: String,
  onDismiss: () -> Unit,
  onSave: (String, String) -> Unit,
) {
  var text by remember { mutableStateOf(initialText) }
  var note by remember { mutableStateOf(initialNote) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("نص صفحة $pageNumber للقراءة والصوت") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = text,
          onValueChange = { text = it },
          label = { Text("نص الصفحة المطابق للكتاب") },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = note,
          onValueChange = { note = it },
          label = { Text("ملاحظة الطالب (اختياري)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = { Button(onClick = { onSave(text, note) }) { Text("حفظ") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
}

@Composable
private fun QuickIndexUnitDialog(
  currentPage: Int,
  totalPages: Int,
  onDismiss: () -> Unit,
  onSave: (Int, String, Int) -> Unit,
) {
  var unitNumber by remember { mutableStateOf("1") }
  var title by remember { mutableStateOf("") }
  var endPage by remember { mutableStateOf(totalPages.coerceAtLeast(currentPage).toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("ربط وحدة من صفحة $currentPage") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = unitNumber,
          onValueChange = { unitNumber = it.filter { ch -> ch.isDigit() } },
          label = { Text("رقم الوحدة") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("عنوان الوحدة كما في الفهرس الرسمي") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = endPage,
          onValueChange = { endPage = it.filter { ch -> ch.isDigit() } },
          label = { Text("إلى صفحة") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            unitNumber.toIntOrNull() ?: 1,
            title,
            endPage.toIntOrNull() ?: currentPage,
          )
        },
        enabled = title.isNotBlank(),
      ) {
        Text("حفظ الفهرس")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } },
  )
}
