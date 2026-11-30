package com.example.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Subject
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
  viewModel: HomeViewModel,
  onChangeGradeClick: () -> Unit,
  onSubjectClick: (Subject) -> Unit,
  onOpenLibraryClick: () -> Unit,
  onOpenDownloadsClick: () -> Unit,
  onOpenSettingsClick: () -> Unit,
  onContinueBookClick: (Long) -> Unit,
  onOpenAudioClick: () -> Unit = {},
  onOpenTutorClick: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val noLastLessonMessage = stringResource(id = R.string.no_last_lesson_message)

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
              text = uiState.currentGrade.displayName,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.testTag("home_current_grade_title"),
            )
            Text(
              text = stringResource(id = R.string.splash_title) + " • " + stringResource(id = R.string.splash_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        actions = {
          AssistChip(
            onClick = onChangeGradeClick,
            label = {
              Text(
                text = "تغيير الصف",
                style = MaterialTheme.typography.labelMedium,
              )
            },
            leadingIcon = {
              Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = "تغيير الصف الدراسي",
                modifier = Modifier.size(18.dp),
              )
            },
            colors =
              AssistChipDefaults.assistChipColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
              ),
            modifier = Modifier.padding(end = 6.dp).testTag("home_change_grade_button"),
          )
          IconButton(
            onClick = onOpenSettingsClick,
            modifier = Modifier.testTag("home_top_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Settings,
              contentDescription = stringResource(id = R.string.action_settings),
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
      LazyColumn(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          StudentProgressCard(
            progressPercent = uiState.readingProgressPercent,
            totalBooks = uiState.totalBooksInGrade,
            coveredSubjects = uiState.coveredSubjectsCount,
          )
        }

        item {
          Text(
            text = stringResource(id = R.string.quick_access_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(top = 4.dp),
          )
        }

        item {
          QuickActionsSection(
            lastLessonBookTitle = uiState.lastLessonBook?.name,
            lastLessonPage = uiState.lastLessonBook?.lastReadPage,
            onContinueLastLesson = {
              val book = uiState.lastLessonBook
              if (book != null) {
                onContinueBookClick(book.id)
              } else {
                scope.launch { snackbarHostState.showSnackbar(noLastLessonMessage) }
              }
            },
            onOpenLibrary = onOpenLibraryClick,
            onOpenDownloads = onOpenDownloadsClick,
            onOpenSettings = onOpenSettingsClick,
            onOpenAudio = onOpenAudioClick,
            onOpenTutor = onOpenTutorClick,
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(id = R.string.subjects_section_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "7 مواد دراسية",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        items(uiState.subjectSummaries, key = { it.subject.id }) { summary ->
          SubjectCard(
            summary = summary,
            onClick = { onSubjectClick(summary.subject) },
          )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun StudentProgressCard(
  progressPercent: Int,
  totalBooks: Int,
  coveredSubjects: Int,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    modifier = Modifier.fillMaxWidth().testTag("student_progress_card"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors =
                listOf(
                  MaterialTheme.colorScheme.primary,
                  MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                )
            )
          )
          .padding(20.dp)
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(id = R.string.student_progress_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.secondary,
          ) {
            Text(
              text = "$progressPercent%",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondary,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LinearProgressIndicator(
          progress = { progressPercent / 100f },
          color = MaterialTheme.colorScheme.secondary,
          trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
          modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
          text =
            if (totalBooks == 0) {
              "لم تتم إضافة كتب بعد • أضف كتبك الرسمية بصيغة PDF لاحتساب التقدم"
            } else {
              "الكتب المضافة: $totalBooks • المواد المغطاة: $coveredSubjects من 7"
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
        )
      }
    }
  }
}

@Composable
private fun QuickActionsSection(
  lastLessonBookTitle: String?,
  lastLessonPage: Int?,
  onContinueLastLesson: () -> Unit,
  onOpenLibrary: () -> Unit,
  onOpenDownloads: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAudio: () -> Unit,
  onOpenTutor: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Card(
      onClick = onContinueLastLesson,
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
      modifier = Modifier.fillMaxWidth().testTag("continue_last_lesson_button"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondary,
              )
            }
          }
          Spacer(modifier = Modifier.width(12.dp))
          Column {
            Text(
              text = stringResource(id = R.string.action_continue_last_lesson),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Text(
              text =
                if (lastLessonBookTitle != null) {
                  val pageDisplay = (lastLessonPage ?: 0).coerceAtLeast(0) + 1
                  "$lastLessonBookTitle • صفحة $pageDisplay"
                } else {
                  "لا يوجد درس مفتوح حالياً"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Icon(
          imageVector = Icons.Default.KeyboardArrowLeft,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      QuickActionTile(
        title = stringResource(id = R.string.action_my_library),
        icon = Icons.AutoMirrored.Filled.LibraryBooks,
        onClick = onOpenLibrary,
        modifier = Modifier.weight(1f).testTag("my_library_button"),
      )
      QuickActionTile(
        title = stringResource(id = R.string.action_downloads),
        icon = Icons.Default.Download,
        onClick = onOpenDownloads,
        modifier = Modifier.weight(1f).testTag("downloads_button"),
      )
      QuickActionTile(
        title = stringResource(id = R.string.action_settings),
        icon = Icons.Default.Settings,
        onClick = onOpenSettings,
        modifier = Modifier.weight(1f).testTag("settings_button"),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      QuickActionTile(
        title = "القراءة الصوتية",
        icon = Icons.Default.Headphones,
        onClick = onOpenAudio,
        modifier = Modifier.weight(1f).testTag("home_audio_button"),
      )
      QuickActionTile(
        title = "المعلم الذكي",
        icon = Icons.Default.Psychology,
        onClick = onOpenTutor,
        modifier = Modifier.weight(1f).testTag("home_tutor_button"),
      )
    }
  }
}

@Composable
private fun QuickActionTile(
  title: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = modifier.height(82.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(26.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun SubjectCard(
  summary: SubjectSummary,
  onClick: () -> Unit,
) {
  val subject = summary.subject
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
    modifier = Modifier.fillMaxWidth().testTag("subject_card_${subject.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
          modifier = Modifier.size(48.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = subjectIcon(subject),
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column {
          Text(
            text = com.example.ui.theme.tashkeelText(subject.displayName),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (subject == Subject.ENGLISH) {
                "English Language • ${subject.subtitle}"
              } else {
                com.example.ui.theme.tashkeelText(subject.subtitle)
              },
            style =
              if (subject == Subject.ENGLISH) {
                MaterialTheme.typography.bodySmall.copy(
                  fontFamily = com.example.ui.theme.LocalEnglishFontFamily.current
                )
              } else {
                MaterialTheme.typography.bodySmall
              },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
          shape = RoundedCornerShape(50),
          color =
            if (summary.bookCount > 0) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = if (summary.bookCount > 0) "${summary.bookCount} كتاب" else "فارغ",
            style = MaterialTheme.typography.labelMedium,
            color =
              if (summary.bookCount > 0) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
          imageVector = Icons.Default.KeyboardArrowLeft,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

private fun subjectIcon(subject: Subject): ImageVector =
  when (subject) {
    Subject.QURAN -> Icons.AutoMirrored.Filled.MenuBook
    Subject.ISLAMIC -> Icons.Outlined.AutoStories
    Subject.ARABIC -> Icons.Default.MenuBook
    Subject.MATH -> Icons.Default.Calculate
    Subject.SCIENCE -> Icons.Default.Science
    Subject.SOCIAL -> Icons.Default.Public
    Subject.ENGLISH -> Icons.Default.Translate
  }
