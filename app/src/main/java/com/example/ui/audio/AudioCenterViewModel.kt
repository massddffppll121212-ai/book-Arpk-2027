package com.example.ui.audio

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackEngine
import com.example.audio.AudioPlaybackUiState
import com.example.audio.ReadingScope
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.database.entity.AudioRecordingEntity
import com.example.repository.AudioRepository
import com.example.repository.PreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudioCenterUiState(
  val currentGrade: Grade = Grade.GRADE_1,
  val selectedSubject: Subject = Subject.ARABIC,
  val selectedScope: ReadingScope = ReadingScope.LESSON,
  val readingTextInput: String = "",
  val recordings: List<AudioRecordingEntity> = emptyList(),
  val playback: AudioPlaybackUiState = AudioPlaybackUiState(),
  val importMessage: String? = null,
)

class AudioCenterViewModel(
  initialSubject: Subject = Subject.ARABIC,
  initialText: String = "",
  private val preferencesRepository: PreferencesRepository,
  private val audioRepository: AudioRepository,
  private val playbackEngine: AudioPlaybackEngine,
) : ViewModel() {

  private val selectedSubjectFlow = MutableStateFlow(initialSubject)
  private val selectedScopeFlow = MutableStateFlow(ReadingScope.LESSON)
  private val readingTextFlow = MutableStateFlow(initialText)
  private val importMessageFlow = MutableStateFlow<String?>(null)

  @OptIn(ExperimentalCoroutinesApi::class)
  private val gradeAndRecordingsFlow =
    combine(preferencesRepository.userPreferences, selectedSubjectFlow) { prefs, subject ->
        val grade = Grade.fromNumber(prefs.selectedGrade) ?: Grade.GRADE_1
        grade to subject
      }
      .flatMapLatest { (grade, subject) ->
        audioRepository.observeByGradeAndSubject(grade, subject).combine(
          MutableStateFlow(grade to subject)
        ) { recordings, pair ->
          Triple(pair.first, pair.second, recordings)
        }
      }

  val uiState: StateFlow<AudioCenterUiState> =
    combine(
        gradeAndRecordingsFlow,
        selectedScopeFlow,
        readingTextFlow,
        playbackEngine.state,
        importMessageFlow,
      ) { triple, scope, text, playback, msg ->
        val (grade, subject, recordings) = triple
        AudioCenterUiState(
          currentGrade = grade,
          selectedSubject = subject,
          selectedScope = scope,
          readingTextInput = text,
          recordings = recordings,
          playback = playback,
          importMessage = msg,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue =
          AudioCenterUiState(
            selectedSubject = initialSubject,
            readingTextInput = initialText,
          ),
      )

  fun onSubjectSelected(subject: Subject) {
    selectedSubjectFlow.value = subject
  }

  fun onScopeSelected(scope: ReadingScope) {
    selectedScopeFlow.value = scope
  }

  fun onReadingTextChanged(text: String) {
    readingTextFlow.value = text
  }

  fun speakCurrentInput() {
    val state = uiState.value
    playbackEngine.speakText(
      text = state.readingTextInput,
      title = "${state.selectedSubject.displayName} • ${state.selectedScope.arabicLabel}",
      readingScope = state.selectedScope,
    )
  }

  fun playRecording(recording: AudioRecordingEntity) {
    playbackEngine.playRecording(recording)
  }

  fun pauseOrResume() {
    playbackEngine.pauseOrResume()
  }

  fun replay() {
    playbackEngine.replay()
  }

  fun stop() {
    playbackEngine.stop()
  }

  fun setSpeed(speed: Float) {
    playbackEngine.setSpeed(speed)
  }

  fun setVolume(volume: Float) {
    playbackEngine.setVolume(volume)
  }

  fun importHumanRecording(
    uri: Uri,
    title: String,
    transcriptSegment: String,
    bookId: Long? = null,
    pageNumber: Int? = null,
  ) {
    val state = uiState.value
    viewModelScope.launch {
      importMessageFlow.value = null
      audioRepository
        .importHumanAudioRecording(
          uri = uri,
          grade = state.currentGrade,
          subject = state.selectedSubject,
          title = title,
          scopeType = state.selectedScope.key,
          transcriptSegment = transcriptSegment,
          bookId = bookId,
          pageNumber = pageNumber,
        )
        .onSuccess {
          importMessageFlow.value = "تم حفظ التسجيل البشري محلياً للعمل دون إنترنت."
        }
        .onFailure { err ->
          importMessageFlow.value = err.localizedMessage ?: "تعذّر استيراد الملف الصوتي."
        }
    }
  }

  fun deleteRecording(recording: AudioRecordingEntity) {
    viewModelScope.launch { audioRepository.deleteRecording(recording) }
  }

  fun clearMessage() {
    importMessageFlow.value = null
  }

  class Factory(
    private val initialSubject: Subject = Subject.ARABIC,
    private val initialText: String = "",
    private val preferencesRepository: PreferencesRepository,
    private val audioRepository: AudioRepository,
    private val playbackEngine: AudioPlaybackEngine,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      AudioCenterViewModel(
        initialSubject = initialSubject,
        initialText = initialText,
        preferencesRepository = preferencesRepository,
        audioRepository = audioRepository,
        playbackEngine = playbackEngine,
      ) as T
  }
}
