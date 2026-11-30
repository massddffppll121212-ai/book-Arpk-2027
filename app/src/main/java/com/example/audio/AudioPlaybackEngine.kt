package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.database.entity.AudioRecordingEntity
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class ReadingScope(val key: String, val arabicLabel: String) {
  LESSON("LESSON", "الدرس كامل"),
  PARAGRAPH("PARAGRAPH", "فقرة"),
  WORD_SENTENCE("WORD_SENTENCE", "كلمة / جملة");

  companion object {
    fun fromKey(key: String?): ReadingScope =
      entries.firstOrNull { it.key == key } ?: LESSON
  }
}

enum class AudioSourceKind(val arabicLabel: String) {
  NONE("غير نشط"),
  HUMAN_ORIGINAL("تسجيل بشري أصلي (محفوظ أوفلاين)"),
  DEVICE_TTS("قراءة صوتية من محرك الصوت العربي بالجهاز"),
}

data class AudioPlaybackUiState(
  val isPlaying: Boolean = false,
  val isPaused: Boolean = false,
  val sourceKind: AudioSourceKind = AudioSourceKind.NONE,
  val scope: ReadingScope = ReadingScope.LESSON,
  val title: String = "",
  val activeText: String = "",
  val highlightStart: Int = -1,
  val highlightEnd: Int = -1,
  val speed: Float = 1.0f,
  val volume: Float = 1.0f,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val hasNaturalArabicVoice: Boolean = true,
  val activeVoiceName: String = "",
  val statusNote: String = "جاهز للتشغيل",
  val errorMessage: String? = null,
)

class AudioPlaybackEngine(private val context: Context) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _state = MutableStateFlow(AudioPlaybackUiState())
  val state: StateFlow<AudioPlaybackUiState> = _state.asStateFlow()

  private var mediaPlayer: MediaPlayer? = null
  private var progressJob: Job? = null
  private var currentRecording: AudioRecordingEntity? = null

  private var tts: TextToSpeech? = null
  private var ttsReady: Boolean = false
  private var pendingTtsText: String? = null
  private var pendingTtsTitle: String? = null
  private var pendingTtsScope: ReadingScope = ReadingScope.LESSON

  private fun ensureTtsInitialized() {
    if (tts != null) return
    try {
      tts =
        TextToSpeech(context.applicationContext) { status ->
          if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return@TextToSpeech
            val arLocale = Locale("ar")
            val langResult = engine.setLanguage(arLocale)
            val available =
              langResult != TextToSpeech.LANG_MISSING_DATA &&
                langResult != TextToSpeech.LANG_NOT_SUPPORTED
            val bestVoice = pickPreferredArabicVoice(engine)
            if (bestVoice != null) {
              engine.voice = bestVoice
            }
            engine.setOnUtteranceProgressListener(
              object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                  _state.update {
                    it.copy(
                      isPlaying = true,
                      isPaused = false,
                      sourceKind = AudioSourceKind.DEVICE_TTS,
                      errorMessage = null,
                    )
                  }
                }

                override fun onDone(utteranceId: String?) {
                  _state.update {
                    it.copy(
                      isPlaying = false,
                      isPaused = false,
                      highlightStart = -1,
                      highlightEnd = -1,
                      statusNote = "اكتملت القراءة الصوتية",
                    )
                  }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                  _state.update {
                    it.copy(
                      isPlaying = false,
                      isPaused = false,
                      errorMessage = "تعذّر تشغيل الصوت العربي على هذا الجهاز",
                    )
                  }
                }

                override fun onRangeStart(
                  utteranceId: String?,
                  start: Int,
                  end: Int,
                  frame: Int,
                ) {
                  _state.update {
                    it.copy(highlightStart = start, highlightEnd = end)
                  }
                }
              }
            )
            ttsReady = available
            _state.update {
              it.copy(
                hasNaturalArabicVoice = available,
                activeVoiceName = bestVoice?.name ?: "الصوت العربي الافتراضي",
                statusNote =
                  if (available) "محرك الصوت العربي جاهز"
                  else "حزمة الصوت العربي غير مثبتة على الجهاز؛ أرفق تسجيلاً بشرياً أو ثبّت حزمة الصوت العربية.",
              )
            }
            val queuedText = pendingTtsText
            if (available && !queuedText.isNullOrBlank()) {
              val title = pendingTtsTitle.orEmpty()
              val qScope = pendingTtsScope
              pendingTtsText = null
              speakText(queuedText, title, qScope)
            }
          } else {
            ttsReady = false
            _state.update {
              it.copy(
                hasNaturalArabicVoice = false,
                errorMessage = "تعذّر تهيئة محرك النطق العربي على الجهاز",
              )
            }
          }
        }
    } catch (_: Exception) {
      ttsReady = false
      _state.update {
        it.copy(
          hasNaturalArabicVoice = false,
          errorMessage = "محرك النطق غير متاح في هذه البيئة",
        )
      }
    }
  }

  private fun pickPreferredArabicVoice(engine: TextToSpeech): Voice? {
    val voices = runCatching { engine.voices }.getOrNull() ?: return null
    val arabicVoices = voices.filter { it.locale.language == "ar" }
    return arabicVoices
      .sortedWith(
        compareByDescending<Voice> { !it.isNetworkConnectionRequired }
          .thenByDescending { it.quality }
          .thenBy { it.latency }
      )
      .firstOrNull()
  }

  fun playRecording(recording: AudioRecordingEntity) {
    stop()
    val file = File(recording.localFilePath)
    if (!file.exists() || file.length() == 0L) {
      _state.update {
        it.copy(errorMessage = "ملف التسجيل الصوتي غير موجود محلياً.")
      }
      return
    }

    currentRecording = recording
    val currentSpeed = _state.value.speed
    val currentVolume = _state.value.volume

    try {
      val player =
        MediaPlayer().apply {
          setAudioAttributes(
            AudioAttributes.Builder()
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .build()
          )
          setDataSource(file.absolutePath)
          prepare()
          setVolume(currentVolume, currentVolume)
          runCatching {
            playbackParams = playbackParams.setSpeed(currentSpeed)
          }
          setOnCompletionListener {
            progressJob?.cancel()
            _state.update {
              it.copy(
                isPlaying = false,
                isPaused = false,
                positionMs = it.durationMs,
                highlightStart = -1,
                highlightEnd = -1,
                statusNote = "انتهى تشغيل التسجيل",
              )
            }
          }
          start()
        }
      mediaPlayer = player
      _state.update {
        it.copy(
          isPlaying = true,
          isPaused = false,
          sourceKind = AudioSourceKind.HUMAN_ORIGINAL,
          scope = ReadingScope.fromKey(recording.scopeType),
          title = recording.title,
          activeText = recording.transcriptSegment,
          highlightStart = -1,
          highlightEnd = -1,
          positionMs = 0L,
          durationMs = player.duration.toLong().coerceAtLeast(0L),
          statusNote = "يتم تشغيل التسجيل البشري المحفوظ أوفلاين",
          errorMessage = null,
        )
      }
      startProgressTracker(recording.transcriptSegment)
    } catch (e: Exception) {
      _state.update {
        it.copy(
          isPlaying = false,
          isPaused = false,
          errorMessage = e.localizedMessage ?: "تعذّر تشغيل التسجيل الصوتي",
        )
      }
    }
  }

  fun speakText(
    text: String,
    title: String = "قراءة صوتية",
    readingScope: ReadingScope = ReadingScope.LESSON,
  ) {
    val clean = text.trim()
    if (clean.isBlank()) {
      _state.update { it.copy(errorMessage = "لا يوجد نص محدد للقراءة الصوتية.") }
      return
    }
    stopMediaPlayerOnly()
    ensureTtsInitialized()
    currentRecording = null

    val scopedText = extractByScope(clean, readingScope)

    _state.update {
      it.copy(
        title = title,
        scope = readingScope,
        activeText = scopedText,
        highlightStart = -1,
        highlightEnd = -1,
        sourceKind = AudioSourceKind.DEVICE_TTS,
        statusNote = "قراءة عبر صوت الجهاز العربي (${readingScope.arabicLabel})",
        errorMessage = null,
      )
    }

    val engine = tts
    if (engine == null || !ttsReady) {
      pendingTtsText = scopedText
      pendingTtsTitle = title
      pendingTtsScope = readingScope
      return
    }

    val speed = _state.value.speed
    val volume = _state.value.volume
    engine.setSpeechRate(speed)
    val params =
      Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume) }
    val utteranceId = "utt_${UUID.randomUUID()}"
    engine.speak(scopedText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
  }

  private fun extractByScope(fullText: String, readingScope: ReadingScope): String =
    when (readingScope) {
      ReadingScope.LESSON -> fullText
      ReadingScope.PARAGRAPH ->
        fullText.split(Regex("\\n+")).firstOrNull { it.isNotBlank() }?.trim() ?: fullText
      ReadingScope.WORD_SENTENCE ->
        fullText
          .split(Regex("[.،؟!\\n]+"))
          .firstOrNull { it.isNotBlank() }
          ?.trim()
          ?: fullText
    }

  fun pauseOrResume() {
    val player = mediaPlayer
    if (player != null) {
      if (player.isPlaying) {
        player.pause()
        progressJob?.cancel()
        _state.update {
          it.copy(isPlaying = false, isPaused = true, statusNote = "متوقف مؤقتاً")
        }
      } else if (_state.value.isPaused) {
        player.start()
        _state.update {
          it.copy(isPlaying = true, isPaused = false, statusNote = "متابعة التشغيل")
        }
        startProgressTracker(_state.value.activeText)
      }
      return
    }

    // Android TextToSpeech does not support true mid-utterance pause; restart from remaining or stop cleanly
    val current = _state.value
    if (current.isPlaying) {
      tts?.stop()
      _state.update {
        it.copy(
          isPlaying = false,
          isPaused = true,
          statusNote = "تم إيقاف القراءة مؤقتاً (اضغط متابعة لإعادة قراءة المقطع)",
        )
      }
    } else if (current.isPaused && current.activeText.isNotBlank()) {
      val resumeSlice =
        if (current.highlightStart in 0 until current.activeText.length) {
          current.activeText.substring(current.highlightStart)
        } else {
          current.activeText
        }
      speakText(resumeSlice, current.title, current.scope)
    }
  }

  fun replay() {
    val rec = currentRecording
    if (rec != null) {
      playRecording(rec)
    } else if (_state.value.activeText.isNotBlank()) {
      speakText(_state.value.activeText, _state.value.title, _state.value.scope)
    }
  }

  fun setSpeed(newSpeed: Float) {
    val clamped = newSpeed.coerceIn(0.65f, 1.75f)
    _state.update { it.copy(speed = clamped) }
    mediaPlayer?.let { player ->
      runCatching { player.playbackParams = player.playbackParams.setSpeed(clamped) }
    }
    if (_state.value.sourceKind == AudioSourceKind.DEVICE_TTS && _state.value.isPlaying) {
      tts?.setSpeechRate(clamped)
    }
  }

  fun setVolume(newVolume: Float) {
    val clamped = newVolume.coerceIn(0f, 1f)
    _state.update { it.copy(volume = clamped) }
    mediaPlayer?.setVolume(clamped, clamped)
  }

  fun stop() {
    stopMediaPlayerOnly()
    tts?.stop()
    currentRecording = null
    _state.update {
      it.copy(
        isPlaying = false,
        isPaused = false,
        highlightStart = -1,
        highlightEnd = -1,
        positionMs = 0L,
        statusNote = "متوقف",
      )
    }
  }

  private fun stopMediaPlayerOnly() {
    progressJob?.cancel()
    mediaPlayer?.let { player ->
      runCatching {
        if (player.isPlaying) player.stop()
        player.release()
      }
    }
    mediaPlayer = null
  }

  private fun startProgressTracker(transcript: String) {
    progressJob?.cancel()
    progressJob =
      scope.launch {
        while (isActive) {
          val player = mediaPlayer ?: break
          val pos = runCatching { player.currentPosition.toLong() }.getOrDefault(0L)
          val dur = runCatching { player.duration.toLong() }.getOrDefault(0L).coerceAtLeast(1L)
          val ratio = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
          val approxEnd =
            if (transcript.isNotBlank()) (transcript.length * ratio).toInt().coerceIn(0, transcript.length)
            else -1
          _state.update {
            it.copy(
              positionMs = pos,
              durationMs = dur,
              highlightStart = if (approxEnd > 0) 0 else -1,
              highlightEnd = approxEnd,
            )
          }
          delay(250L)
        }
      }
  }

  fun release() {
    stop()
    tts?.shutdown()
    tts = null
  }
}
