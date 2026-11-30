package com.example.ui.audio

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.AudioSourceKind
import com.example.audio.ReadingScope
import com.example.data.model.Subject
import com.example.database.entity.AudioRecordingEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AudioCenterScreen(
  viewModel: AudioCenterViewModel,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  var pendingUri by remember { mutableStateOf<android.net.Uri?>(null) }

  val audioPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.OpenDocument(),
      onResult = { uri ->
        if (uri != null) {
          pendingUri = uri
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
          Column {
            Text(
              text = "مركز الصوت والقراءة البشرية",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${uiState.currentGrade.displayName} • يعمل أوفلاين",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("audio_back_button"),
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
          Modifier.widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(Subject.entries, key = { it.id }) { subject ->
            FilterChip(
              selected = uiState.selectedSubject == subject,
              onClick = { viewModel.onSubjectSelected(subject) },
              label = { Text(subject.displayName) },
            )
          }
        }

        // Active playback & text highlighting card
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          modifier = Modifier.fillMaxWidth().testTag("audio_player_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Default.Headphones,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Column {
                Text(
                  text = uiState.playback.title.ifBlank { "مشغّل القراءة الصوتية" },
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    if (uiState.playback.sourceKind != AudioSourceKind.NONE) {
                      "${uiState.playback.sourceKind.arabicLabel} • ${uiState.playback.statusNote}"
                    } else {
                      uiState.playback.statusNote
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Text(
              text = "نطاق القراءة",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ReadingScope.entries.forEach { scope ->
                FilterChip(
                  selected = uiState.selectedScope == scope,
                  onClick = { viewModel.onScopeSelected(scope) },
                  label = { Text(scope.arabicLabel) },
                  modifier = Modifier.testTag("audio_scope_${scope.key.lowercase()}"),
                )
              }
            }

            if (uiState.playback.activeText.isNotBlank()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                val activeText = uiState.playback.activeText
                val start = uiState.playback.highlightStart
                val end = uiState.playback.highlightEnd
                val highlightBg = MaterialTheme.colorScheme.secondaryContainer
                val highlightFg = MaterialTheme.colorScheme.onSecondaryContainer

                val annotated =
                  remember(activeText, start, end) {
                    buildAnnotatedString {
                      append(activeText)
                      if (start in 0 until activeText.length && end > start && end <= activeText.length) {
                        addStyle(
                          style =
                            SpanStyle(
                              background = highlightBg,
                              color = highlightFg,
                              fontWeight = FontWeight.Bold,
                            ),
                          start = start,
                          end = end,
                        )
                      }
                    }
                  }

                Text(
                  text = annotated,
                  style = MaterialTheme.typography.bodyLarge,
                  modifier = Modifier.padding(12.dp).testTag("audio_highlighted_text"),
                )
              }
            }

            OutlinedTextField(
              value = uiState.readingTextInput,
              onValueChange = viewModel::onReadingTextChanged,
              label = { Text("نص الدرس أو الفقرة للقراءة الصوتية") },
              minLines = 3,
              maxLines = 6,
              modifier = Modifier.fillMaxWidth().testTag("audio_text_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = viewModel::speakCurrentInput,
                enabled = uiState.readingTextInput.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("audio_speak_button"),
              ) {
                Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("استماع")
              }

              FilledTonalButton(
                onClick = viewModel::pauseOrResume,
                enabled = uiState.playback.isPlaying || uiState.playback.isPaused,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("audio_pause_resume_button"),
              ) {
                Icon(
                  imageVector =
                    if (uiState.playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                  contentDescription = if (uiState.playback.isPlaying) "إيقاف مؤقت" else "متابعة",
                )
              }

              FilledTonalButton(
                onClick = viewModel::replay,
                enabled = uiState.playback.activeText.isNotBlank() || uiState.playback.isPlaying,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("audio_replay_button"),
              ) {
                Icon(imageVector = Icons.Default.Replay, contentDescription = "إعادة المقطع")
              }

              FilledTonalButton(
                onClick = viewModel::stop,
                enabled = uiState.playback.isPlaying || uiState.playback.isPaused,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("audio_stop_button"),
              ) {
                Icon(imageVector = Icons.Default.Stop, contentDescription = "إيقاف")
              }
            }

            Text(
              text = "السرعة: ${String.format(java.util.Locale.US, "%.2fx", uiState.playback.speed)}",
              style = MaterialTheme.typography.labelLarge,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(0.75f to "بطيء", 1.0f to "طبيعي", 1.25f to "متوسط", 1.5f to "سريع").forEach {
                (speedVal, label) ->
                FilterChip(
                  selected = kotlin.math.abs(uiState.playback.speed - speedVal) < 0.05f,
                  onClick = { viewModel.setSpeed(speedVal) },
                  label = { Text(label) },
                )
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = "مستوى الصوت",
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(modifier = Modifier.width(8.dp))
              Slider(
                value = uiState.playback.volume,
                onValueChange = viewModel::setVolume,
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f),
              )
            }

            uiState.playback.errorMessage?.let { err ->
              Text(
                text = err,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
          }
        }

        // Human Audio Recordings Section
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
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "التسجيلات البشرية المحفوظة (${uiState.recordings.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              OutlinedButton(
                onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                modifier = Modifier.testTag("import_human_audio_button"),
              ) {
                Icon(
                  imageVector = Icons.Default.UploadFile,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("إضافة تسجيل بشري")
              }
            }

            uiState.importMessage?.let { msg ->
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = msg,
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.padding(10.dp),
                )
              }
            }

            if (uiState.recordings.isEmpty()) {
              Text(
                text =
                  "لا توجد تسجيلات بشرية أصلية مضافة لهذه المادة بعد — لا نختلق تسجيلات وهمية. يمكنك استيراد ملفات صوتية (MP3 / M4A / WAV) لحفظها وتشغيلها أوفلاين.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("empty_audio_recordings_message"),
              )
            } else {
              uiState.recordings.forEach { rec ->
                Surface(
                  shape = RoundedCornerShape(14.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(
                        imageVector = Icons.Default.AudioFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                      )
                      Spacer(modifier = Modifier.width(10.dp))
                      Column {
                        Text(
                          text = rec.title,
                          style = MaterialTheme.typography.titleSmall,
                          fontWeight = FontWeight.Bold,
                        )
                        Text(
                          text =
                            "${ReadingScope.fromKey(rec.scopeType).arabicLabel} • محفوظ أوفلاين",
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                    Row {
                      IconButton(onClick = { viewModel.playRecording(rec) }) {
                        Icon(
                          imageVector = Icons.Default.PlayArrow,
                          contentDescription = "تشغيل التسجيل",
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      }
                      IconButton(onClick = { viewModel.deleteRecording(rec) }) {
                        Icon(
                          imageVector = Icons.Default.DeleteOutline,
                          contentDescription = "حذف التسجيل",
                          tint = MaterialTheme.colorScheme.error,
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  pendingUri?.let { uri ->
    var title by remember { mutableStateOf("") }
    var transcript by remember { mutableStateOf(uiState.readingTextInput) }
    AlertDialog(
      onDismissRequest = { pendingUri = null },
      title = { Text("حفظ تسجيل بشري للعمل أوفلاين") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("عنوان التسجيل (مثال: قراءة الدرس الأول)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = transcript,
            onValueChange = { transcript = it },
            label = { Text("النص المرافق للتمييز أثناء القراءة (اختياري)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.importHumanRecording(uri = uri, title = title, transcriptSegment = transcript)
            pendingUri = null
          }
        ) {
          Text("حفظ أوفلاين")
        }
      },
      dismissButton = { TextButton(onClick = { pendingUri = null }) { Text("إلغاء") } },
    )
  }
}
