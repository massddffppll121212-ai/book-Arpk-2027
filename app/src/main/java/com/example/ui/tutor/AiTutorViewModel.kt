package com.example.ui.tutor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackEngine
import com.example.audio.ReadingScope
import com.example.data.model.Grade
import com.example.data.model.Subject
import com.example.database.entity.AiTutorMessageEntity
import com.example.repository.AiTutorRepository
import com.example.repository.PreferencesRepository
import com.example.repository.TutorMode
import com.example.repository.TutorPromptIntent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AiTutorUiState(
  val currentGrade: Grade = Grade.GRADE_1,
  val selectedSubject: Subject = Subject.ARABIC,
  val selectedMode: TutorMode = TutorMode.SCHOOL_EXPLANATION,
  val lessonPageContext: String = "",
  val draftPrompt: String = "",
  val messages: List<AiTutorMessageEntity> = emptyList(),
  val isSending: Boolean = false,
  val isCloudAiEnabled: Boolean = false,
)

class AiTutorViewModel(
  initialSubject: Subject = Subject.ARABIC,
  initialPageContext: String = "",
  private val preferencesRepository: PreferencesRepository,
  private val aiTutorRepository: AiTutorRepository,
  private val audioPlaybackEngine: AudioPlaybackEngine,
) : ViewModel() {

  private val selectedSubjectFlow = MutableStateFlow(initialSubject)
  private val selectedModeFlow = MutableStateFlow(TutorMode.SCHOOL_EXPLANATION)
  private val pageContextFlow = MutableStateFlow(initialPageContext)
  private val draftPromptFlow = MutableStateFlow("")
  private val isSendingFlow = MutableStateFlow(false)

  @OptIn(ExperimentalCoroutinesApi::class)
  private val gradeAndMessagesFlow =
    combine(preferencesRepository.userPreferences, selectedSubjectFlow) { prefs, subject ->
        val grade = Grade.fromNumber(prefs.selectedGrade) ?: Grade.GRADE_1
        grade to subject
      }
      .flatMapLatest { (grade, subject) ->
        aiTutorRepository.observeMessages(grade, subject).combine(
          MutableStateFlow(grade to subject)
        ) { messages, pair ->
          Triple(pair.first, pair.second, messages)
        }
      }

  val uiState: StateFlow<AiTutorUiState> =
    combine(
        gradeAndMessagesFlow,
        selectedModeFlow,
        pageContextFlow,
        draftPromptFlow,
        isSendingFlow,
      ) { triple, mode, contextText, draft, sending ->
        val (grade, subject, messages) = triple
        AiTutorUiState(
          currentGrade = grade,
          selectedSubject = subject,
          selectedMode = mode,
          lessonPageContext = contextText,
          draftPrompt = draft,
          messages = messages,
          isSending = sending,
          isCloudAiEnabled = aiTutorRepository.isCloudAiEnabled,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue =
          AiTutorUiState(
            selectedSubject = initialSubject,
            lessonPageContext = initialPageContext,
            isCloudAiEnabled = aiTutorRepository.isCloudAiEnabled,
          ),
      )

  fun onSubjectSelected(subject: Subject) {
    selectedSubjectFlow.value = subject
  }

  fun onModeSelected(mode: TutorMode) {
    selectedModeFlow.value = mode
  }

  fun onLessonPageContextChanged(text: String) {
    pageContextFlow.value = text
  }

  fun onDraftPromptChanged(text: String) {
    draftPromptFlow.value = text
  }

  fun sendQuickIntent(intent: TutorPromptIntent) {
    val state = uiState.value
    val prompt =
      if (state.draftPrompt.isNotBlank()) "${intent.arabicLabel}: ${state.draftPrompt}"
      else intent.arabicLabel
    submitPrompt(intent, prompt)
  }

  fun sendMessage() {
    val draft = draftPromptFlow.value.trim()
    if (draft.isBlank()) return
    draftPromptFlow.value = ""
    submitPrompt(TutorPromptIntent.FREE_QUESTION, draft)
  }

  private fun submitPrompt(intent: TutorPromptIntent, prompt: String) {
    val state = uiState.value
    if (isSendingFlow.value) return
    viewModelScope.launch {
      isSendingFlow.value = true
      try {
        aiTutorRepository.sendMessage(
          grade = state.currentGrade,
          subject = state.selectedSubject,
          mode = state.selectedMode,
          intent = intent,
          userPrompt = prompt,
          lessonContextTitle = null,
          lessonPageText = state.lessonPageContext.ifBlank { null },
        )
      } finally {
        isSendingFlow.value = false
      }
    }
  }

  fun speakReply(text: String) {
    audioPlaybackEngine.speakText(
      text = text,
      title = "رد المعلم الذكي",
      readingScope = ReadingScope.LESSON,
    )
  }

  fun clearConversation() {
    val state = uiState.value
    viewModelScope.launch {
      aiTutorRepository.clearConversation(state.currentGrade, state.selectedSubject)
    }
  }

  class Factory(
    private val initialSubject: Subject = Subject.ARABIC,
    private val initialPageContext: String = "",
    private val preferencesRepository: PreferencesRepository,
    private val aiTutorRepository: AiTutorRepository,
    private val audioPlaybackEngine: AudioPlaybackEngine,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
      AiTutorViewModel(
        initialSubject = initialSubject,
        initialPageContext = initialPageContext,
        preferencesRepository = preferencesRepository,
        aiTutorRepository = aiTutorRepository,
        audioPlaybackEngine = audioPlaybackEngine,
      ) as T
  }
}
