package com.example.ui.books

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Grade
import com.example.data.model.Subject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddBookScreen(
  viewModel: AddBookViewModel,
  onBackClick: () -> Unit,
  onBookSaved: () -> Unit,
  onBookSavedWithOutcome: ((SavedBookOutcome) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  androidx.compose.runtime.LaunchedEffect(uiState.savedBookResult) {
    val saved = uiState.savedBookResult
    if (saved != null) {
      if (onBookSavedWithOutcome != null) {
        onBookSavedWithOutcome(saved)
      } else {
        onBookSaved()
      }
    }
  }

  val pdfPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
      onResult = { uri ->
        if (uri != null) {
          viewModel.importPdfFromUri(uri)
        }
      },
    )

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(id = R.string.add_book_screen_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = {
              viewModel.cancelAndCleanup()
              onBackClick()
            },
            modifier = Modifier.testTag("add_book_back_button"),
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
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 620.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "1. استقبال وفحص ملف الكتاب (PDF)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )

            OutlinedButton(
              onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
              enabled = !uiState.isImportingPdf && !uiState.isSaving,
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.fillMaxWidth().height(52.dp).testTag("pick_pdf_file_button"),
            ) {
              if (uiState.isImportingPdf || uiState.isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(uiState.statusMessage ?: "جاري فحص ملف PDF وحساب البصمة الرقمية...")
              } else {
                Icon(imageVector = Icons.Default.AttachFile, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.pick_pdf_button))
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Text(
              text = "أو تنزيل وحفظ كتاب PDF من رابط مباشر (HTTPS):",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
              value = uiState.pdfUrlInput,
              onValueChange = viewModel::onPdfUrlChanged,
              label = { Text("رابط الكتاب (PDF أو صفحة التنزيل)") },
              placeholder = { Text("https://...") },
              leadingIcon = {
                Icon(imageVector = Icons.Default.Link, contentDescription = null)
              },
              singleLine = true,
              enabled = !uiState.isImportingPdf && !uiState.isSaving,
              modifier = Modifier.fillMaxWidth().testTag("pdf_url_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "حفظ وترتيب الكتاب تلقائياً فور التنزيل",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
              )
              androidx.compose.material3.Switch(
                checked = uiState.autoSaveOnDownload,
                onCheckedChange = viewModel::onAutoSaveOnDownloadChanged,
                enabled = !uiState.isImportingPdf && !uiState.isSaving,
                modifier = Modifier.testTag("auto_save_on_download_switch"),
              )
            }

            FilledTonalButton(
              onClick = { viewModel.importPdfFromUrl() },
              enabled = !uiState.isImportingPdf && !uiState.isSaving && uiState.pdfUrlInput.isNotBlank(),
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier.fillMaxWidth().height(50.dp).testTag("download_pdf_url_button"),
            ) {
              Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                if (uiState.autoSaveOnDownload) "تنزيل وحفظ وترتيب من الرابط"
                else "تنزيل وفحص من الرابط"
              )
            }

            uiState.statusMessage?.let { statusMsg ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth().testTag("add_book_status_banner"),
              ) {
                Text(
                  text = statusMsg,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(12.dp),
                )
              }
            }

            if (uiState.localFilePath.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(modifier = Modifier.width(10.dp))
                  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                      text = "تم اختيار: ${uiState.originalFileName}",
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Bold,
                    )
                    val sizeMb =
                      String.format(java.util.Locale.US, "%.2f", uiState.fileSizeBytes / (1024.0 * 1024.0))
                    Text(
                      text = "الصفحات: ${uiState.pageCount} صفحة • الحجم: $sizeMb MB",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    if (uiState.sha256.isNotBlank()) {
                      Text(
                        text = "SHA-256: ${uiState.sha256.take(16)}...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                      )
                    }
                  }
                }
              }
            }
          }
        }

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = "2. ربط الكتاب بالصف والمادة",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )

            Text(
              text = "الصف الدراسي",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Grade.entries.forEach { grade ->
                FilterChip(
                  selected = uiState.selectedGrade == grade,
                  onClick = { viewModel.onGradeSelected(grade) },
                  label = { Text(grade.shortLabel) },
                )
              }
            }

            Text(
              text = "المادة الدراسية",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Subject.entries.forEach { subject ->
                FilterChip(
                  selected = uiState.selectedSubject == subject,
                  onClick = { viewModel.onSubjectSelected(subject) },
                  label = { Text(subject.displayName) },
                )
              }
            }
          }
        }

        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "3. بيانات الكتاب وحالة التوثيق والإصدار",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )

            OutlinedTextField(
              value = uiState.bookName,
              onValueChange = viewModel::onBookNameChanged,
              label = { Text("اسم الكتاب") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("book_name_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = uiState.part,
                onValueChange = viewModel::onPartChanged,
                label = { Text("الجزء") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("book_part_input"),
              )
              OutlinedTextField(
                value = uiState.edition,
                onValueChange = viewModel::onEditionChanged,
                label = { Text("الطبعة / السنة") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("book_edition_input"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = uiState.source,
                onValueChange = viewModel::onSourceChanged,
                label = { Text("المصدر") },
                singleLine = true,
                modifier = Modifier.weight(1.4f).testTag("book_source_input"),
              )
              OutlinedTextField(
                value = uiState.contentVersion,
                onValueChange = viewModel::onContentVersionChanged,
                label = { Text("الإصدار") },
                singleLine = true,
                modifier = Modifier.weight(0.8f).testTag("book_version_input"),
              )
            }

            Text(
              text = "حالة التحقق والتوثيق التلقائية",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
              modifier = Modifier.fillMaxWidth().testTag("verification_status_notice"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                VerificationStatusBadge(status = uiState.verificationStatus)
                Text(
                  text =
                    uiState.verificationNotes.ifBlank {
                      "لا يُعتمد أي كتاب نهائياً (الأخضر) قبل التحقق من مصدره الرسمي وبصمته الرقمية، ويُحفظ الأصل دون حذف أو تعديل."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        uiState.errorMessage?.let { error ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = error,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(14.dp),
            )
          }
        }

        Button(
          onClick = { viewModel.saveBook(onSuccess = {}) },
          enabled = !uiState.isSaving && !uiState.isImportingPdf,
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth().height(56.dp).testTag("save_book_button"),
        ) {
          if (uiState.isSaving) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              color = MaterialTheme.colorScheme.onPrimary,
              strokeWidth = 2.dp,
            )
          } else {
            Icon(imageVector = Icons.Default.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(id = R.string.save_book_button),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
      }
    }
  }
}
