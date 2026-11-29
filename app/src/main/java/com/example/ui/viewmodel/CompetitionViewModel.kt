package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArabicTtsHelper
import com.example.audio.AudioRecorderHelper
import com.example.audio.SpeechRecognitionHelper
import com.example.data.local.AppDatabase
import com.example.data.local.LocalPreferencesRepository
import com.example.data.local.ReadingProgressRepository
import com.example.data.stories.StoryLibraryRepository
import com.example.domain.arabic.ArabicTextAnalyzer
import com.example.domain.arabic.LocalArabicReadingAnalyzer
import com.example.domain.arabic.ReadingAnalyzer
import com.example.domain.arabic.ReadingEvaluationInput
import com.example.domain.model.CompetitionDuration
import com.example.domain.model.ErrorCategory
import com.example.domain.model.ReadingAssessmentResult
import com.example.domain.model.Story
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ListeningEngineMode(val labelAr: String) {
    AUTO_SPEECH("التَّعَرُّفُ الصَّوْتِيُّ التِّلْقَائِيُّ"),
    AUDIO_RECORD_ONLY("تَسْجِيلٌ صَوْتِيٌّ مَحَلِّيٌّ (لِلْمُرَاجَعَةِ)"),
}

data class CompetitionUiState(
    val story: Story,
    val selectedDuration: CompetitionDuration = CompetitionDuration.ONE_MINUTE,
    val isReadingActive: Boolean = false,
    val remainingSeconds: Int = 60,
    val elapsedSeconds: Int = 0,
    val liveTranscript: String = "",
    val interimTranscript: String = "",
    val engineMode: ListeningEngineMode = ListeningEngineMode.AUTO_SPEECH,
    val preferOfflineSpeech: Boolean = true,
    val isOnDeviceSpeechSupported: Boolean = false,
    val liveColoringEnabled: Boolean = true,
    val liveWordColors: Map<Int, Boolean> = emptyMap(),
    val isOnline: Boolean = false,
    val speechStatusMessage: String? = null,
    val assessmentResult: ReadingAssessmentResult? = null,
    val isResultSaved: Boolean = false,
    val hasUnpersistedAuditChanges: Boolean = false,
    val isPlayingRecording: Boolean = false,
    val activeTtsWordIndex: Int? = null,
    val selectedAuditCategory: ErrorCategory = ErrorCategory.HARAKAT,
    val manualErrorOverrides: Map<Int, ErrorCategory?> = emptyMap(),
)

class CompetitionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReadingProgressRepository(
        database = AppDatabase.getInstance(application),
        prefs = LocalPreferencesRepository(application),
    )

    private val analyzer: ReadingAnalyzer = LocalArabicReadingAnalyzer()
    private val speechHelper = SpeechRecognitionHelper(application)
    private val audioRecorder = AudioRecorderHelper(application)
    private val ttsHelper = ArabicTtsHelper(application)

    private val defaultStory = StoryLibraryRepository.allStories.first()
    private val _uiState = MutableStateFlow(
        CompetitionUiState(
            story = defaultStory,
            engineMode = if (speechHelper.isAvailable()) {
                ListeningEngineMode.AUTO_SPEECH
            } else {
                ListeningEngineMode.AUDIO_RECORD_ONLY
            },
            isOnDeviceSpeechSupported = speechHelper.isOnDeviceSupported(),
            isOnline = checkNetworkOnline(application),
        ),
    )
    val uiState: StateFlow<CompetitionUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var liveColoringJob: Job? = null
    private var currentRecordingPath: String? = null
    private var currentSavedSessionId: Long? = null
    private var currentAssessmentStudentId: Long? = null

    init {
        speechHelper.onTranscriptUpdated = { full, interim ->
            _uiState.update { state ->
                state.copy(liveTranscript = full, interimTranscript = interim)
            }
            liveColoringJob?.cancel()
            val snapshot = _uiState.value
            if (snapshot.isReadingActive && snapshot.liveColoringEnabled) {
                liveColoringJob = viewModelScope.launch(Dispatchers.Default) {
                    delay(100L)
                    val colors = ArabicTextAnalyzer.computeLiveWordStates(snapshot.story, "$full $interim".trim())
                    _uiState.update { current ->
                        if (
                            current.isReadingActive &&
                            current.liveColoringEnabled &&
                            current.liveTranscript == full &&
                            current.interimTranscript == interim
                        ) current.copy(liveWordColors = colors) else current
                    }
                }
            }
        }
        speechHelper.onErrorStatus = { msg ->
            _uiState.update { it.copy(speechStatusMessage = msg) }
        }
    }

    fun loadStory(storyId: Int, defaultDurationSeconds: Int? = null) {
        stopActiveSessionWithoutEvaluation()
        currentSavedSessionId = null
        currentAssessmentStudentId = null
        viewModelScope.launch {
            val story = repository.getStoryById(storyId) ?: defaultStory
            val savedDuration = defaultDurationSeconds
                ?: repository.defaultDurationSeconds.firstOrNull()
                ?: 60
            val suggestedDuration = when (savedDuration) {
                60 -> CompetitionDuration.ONE_MINUTE
                120 -> CompetitionDuration.TWO_MINUTES
                180 -> CompetitionDuration.THREE_MINUTES
                0 -> CompetitionDuration.FREE_PRACTICE
                else -> if (story.wordCount >= 70) CompetitionDuration.TWO_MINUTES else CompetitionDuration.ONE_MINUTE
            }
            val savedEngineMode = repository.engineMode.firstOrNull()
                ?.let { runCatching { ListeningEngineMode.valueOf(it) }.getOrNull() }
                ?: ListeningEngineMode.AUTO_SPEECH
            val resolvedEngineMode = if (savedEngineMode == ListeningEngineMode.AUTO_SPEECH && speechHelper.isAvailable()) {
                ListeningEngineMode.AUTO_SPEECH
            } else {
                ListeningEngineMode.AUDIO_RECORD_ONLY
            }
            if (resolvedEngineMode != savedEngineMode) {
                repository.setEngineMode(resolvedEngineMode.name)
            }
            _uiState.value = CompetitionUiState(
                story = story,
                selectedDuration = suggestedDuration,
                remainingSeconds = suggestedDuration.seconds,
                engineMode = resolvedEngineMode,
                preferOfflineSpeech = repository.preferOfflineSpeech.firstOrNull() ?: true,
                liveColoringEnabled = repository.liveColoringEnabled.firstOrNull() ?: true,
                isOnDeviceSpeechSupported = speechHelper.isOnDeviceSupported(),
                isOnline = checkNetworkOnline(getApplication()),
            )
        }
    }

    fun selectDuration(duration: CompetitionDuration) {
        if (_uiState.value.isReadingActive) return
        _uiState.update {
            it.copy(
                selectedDuration = duration,
                remainingSeconds = duration.seconds,
                elapsedSeconds = 0,
                assessmentResult = null,
                isResultSaved = false,
                manualErrorOverrides = emptyMap(),
            )
        }
    }

    fun setEngineMode(mode: ListeningEngineMode) {
        if (_uiState.value.isReadingActive) return
        if (mode == ListeningEngineMode.AUTO_SPEECH && !speechHelper.isAvailable()) {
            _uiState.update {
                it.copy(
                    engineMode = ListeningEngineMode.AUDIO_RECORD_ONLY,
                    speechStatusMessage = "خدمة التعرف التلقائي غير مثبتة على الجهاز؛ سيتم استخدام التسجيل الصوتي المحلي.",
                )
            }
            viewModelScope.launch { repository.setEngineMode(ListeningEngineMode.AUDIO_RECORD_ONLY.name) }
            return
        }
        _uiState.update { it.copy(engineMode = mode, speechStatusMessage = null) }
        viewModelScope.launch { repository.setEngineMode(mode.name) }
    }

    fun setPreferOfflineSpeech(preferOffline: Boolean) {
        _uiState.update { it.copy(preferOfflineSpeech = preferOffline) }
        viewModelScope.launch { repository.setPreferOfflineSpeech(preferOffline) }
    }

    fun setLiveColoringEnabled(enabled: Boolean) {
        liveColoringJob?.cancel()
        val snapshot = _uiState.value
        _uiState.update { it.copy(liveColoringEnabled = enabled, liveWordColors = if (enabled) it.liveWordColors else emptyMap()) }
        viewModelScope.launch { repository.setLiveColoringEnabled(enabled) }
        if (enabled && snapshot.isReadingActive) {
            val transcript = listOf(snapshot.liveTranscript, snapshot.interimTranscript).filter { it.isNotBlank() }.joinToString(" ")
            liveColoringJob = viewModelScope.launch(Dispatchers.Default) {
                val colors = ArabicTextAnalyzer.computeLiveWordStates(snapshot.story, transcript)
                _uiState.update { current ->
                    if (current.isReadingActive && current.liveColoringEnabled) current.copy(liveWordColors = colors) else current
                }
            }
        }
    }

    fun startReadingChallenge() {
        ttsHelper.stop()
        audioRecorder.stopPlayback()
        timerJob?.cancel()
        currentRecordingPath = null
        currentSavedSessionId = null
        currentAssessmentStudentId = null

        val state = _uiState.value
        val startRemaining = state.selectedDuration.seconds

        _uiState.update {
            it.copy(
                isReadingActive = true,
                remainingSeconds = startRemaining,
                elapsedSeconds = 0,
                liveTranscript = "",
                interimTranscript = "",
                liveWordColors = emptyMap(),
                speechStatusMessage = null,
                assessmentResult = null,
                isResultSaved = false,
                hasUnpersistedAuditChanges = false,
                manualErrorOverrides = emptyMap(),
            )
        }

        when (state.engineMode) {
            ListeningEngineMode.AUTO_SPEECH -> {
                speechHelper.startListening(preferOffline = state.preferOfflineSpeech)
            }
            ListeningEngineMode.AUDIO_RECORD_ONLY -> {
                currentRecordingPath = audioRecorder.startRecording()
                if (currentRecordingPath == null) {
                    _uiState.update {
                        it.copy(speechStatusMessage = "تعذر تشغيل الميكروفون؛ يمكنك تجربة التقييم بالنص اليدوي بعد الانتهاء.")
                    }
                }
            }
        }

        timerJob = viewModelScope.launch {
            while (_uiState.value.isReadingActive) {
                delay(1000L)
                val current = _uiState.value
                val nextElapsed = current.elapsedSeconds + 1
                if (current.selectedDuration.seconds > 0) {
                    val nextRemaining = (current.remainingSeconds - 1).coerceAtLeast(0)
                    _uiState.update {
                        it.copy(
                            elapsedSeconds = nextElapsed,
                            remainingSeconds = nextRemaining,
                        )
                    }
                    if (nextRemaining == 0) {
                        finishAndEvaluateReading()
                        break
                    }
                } else {
                    _uiState.update { it.copy(elapsedSeconds = nextElapsed) }
                }
            }
        }
    }

    fun finishAndEvaluateReading() {
        timerJob?.cancel()
        val state = _uiState.value
        if (!state.isReadingActive) return

        val finalSpoken = when (state.engineMode) {
            ListeningEngineMode.AUTO_SPEECH -> {
                val stoppedText = speechHelper.stopListening()
                val baseFinal = stoppedText.ifBlank { state.liveTranscript }.trim()
                val interim = state.interimTranscript.trim()
                if (interim.isNotEmpty() && !baseFinal.endsWith(interim)) {
                    listOf(baseFinal, interim).filter { it.isNotBlank() }.joinToString(" ")
                } else {
                    baseFinal
                }
            }
            ListeningEngineMode.AUDIO_RECORD_ONLY -> {
                currentRecordingPath = audioRecorder.stopRecording() ?: currentRecordingPath
                state.liveTranscript
            }
        }

        _uiState.update {
            it.copy(
                isReadingActive = false,
                liveTranscript = finalSpoken,
                interimTranscript = "",
            )
        }

        evaluateAndPersist(
            spokenText = finalSpoken,
            elapsedSeconds = state.elapsedSeconds.coerceAtLeast(5),
            autoSave = true,
        )
    }

    fun evaluateManualTranscript(manualText: String, simulatedSeconds: Int? = null) {
        stopActiveSessionWithoutEvaluation()
        currentSavedSessionId = null
        val state = _uiState.value
        val elapsed = simulatedSeconds ?: state.elapsedSeconds.takeIf { it > 0 } ?: 60
        _uiState.update {
            it.copy(
                liveTranscript = manualText,
                elapsedSeconds = elapsed,
                manualErrorOverrides = emptyMap(),
            )
        }
        evaluateAndPersist(
            spokenText = manualText,
            elapsedSeconds = elapsed,
            autoSave = true,
        )
    }

    fun setAuditCategory(category: ErrorCategory) {
        _uiState.update { it.copy(selectedAuditCategory = category) }
    }

    fun toggleWordHarakahAudit(wordIndex1Based: Int) {
        val state = _uiState.value
        val result = state.assessmentResult ?: return
        val currentEval = result.wordEvaluations.firstOrNull { it.token.index1Based == wordIndex1Based } ?: return

        val updatedOverrides = state.manualErrorOverrides.toMutableMap()
        if (currentEval.errorCategory == null) {
            // The reviewer explicitly selects the kind of issue; do not infer it from the token.
            updatedOverrides[wordIndex1Based] = state.selectedAuditCategory
        } else {
            // Tapping a flagged word again clears either a lexical error or a minor tashkeel note.
            updatedOverrides[wordIndex1Based] = null
        }

        _uiState.update {
            it.copy(
                manualErrorOverrides = updatedOverrides,
                hasUnpersistedAuditChanges = true,
            )
        }

        evaluateAndPersist(
            spokenText = result.spokenTranscript,
            elapsedSeconds = result.elapsedSeconds,
            autoSave = false,
        )
    }

    fun saveAuditedResult() {
        val result = _uiState.value.assessmentResult ?: return
        viewModelScope.launch {
            val studentId = currentAssessmentStudentId ?: (repository.activeStudentId.firstOrNull() ?: repository.ensureDefaultStudent())
            currentAssessmentStudentId = studentId
            val existingSessionId = currentSavedSessionId
            currentSavedSessionId = if (existingSessionId != null) {
                repository.updateAuditedAssessmentResult(existingSessionId, studentId, result)
            } else {
                repository.saveAssessmentResult(studentId, result, _uiState.value.story.difficulty.levelNumber)
            }
            _uiState.update {
                it.copy(
                    isResultSaved = true,
                    hasUnpersistedAuditChanges = false,
                )
            }
        }
    }

    private fun evaluateAndPersist(
        spokenText: String,
        elapsedSeconds: Int,
        autoSave: Boolean,
    ) {
        viewModelScope.launch {
            val state = _uiState.value
            val studentId = currentAssessmentStudentId ?: (repository.activeStudentId.firstOrNull() ?: repository.ensureDefaultStudent())
            currentAssessmentStudentId = studentId
            val (prevBestWpm, prevBestAcc) = repository.getPreviousBestForStory(studentId, state.story.id)
            val sessionsCount = repository.getCompletedSessionsCount(studentId)
            val unlockedBadges = repository.getUnlockedBadgeIdsSnapshot(studentId)

            val result = analyzer.evaluate(
                ReadingEvaluationInput(
                    story = state.story,
                    spokenTranscript = spokenText,
                    elapsedSeconds = elapsedSeconds,
                    durationModeSeconds = state.selectedDuration.seconds,
                    previousBestWpm = prevBestWpm,
                    previousBestAccuracy = prevBestAcc,
                    completedSessionsCount = sessionsCount,
                    alreadyUnlockedBadgeIds = unlockedBadges,
                    recordingFilePath = currentRecordingPath,
                    manualErrorOverrides = state.manualErrorOverrides,
                    assessmentAccuracyMode = runCatching { com.example.domain.model.AssessmentAccuracyMode.valueOf(repository.assessmentAccuracyMode.firstOrNull() ?: "HIGH") }.getOrDefault(com.example.domain.model.AssessmentAccuracyMode.HIGH),
                ),
            )

            var saved = state.isResultSaved
            if (autoSave) {
                currentSavedSessionId = repository.saveAssessmentResult(studentId, result, state.story.difficulty.levelNumber)
                saved = true
            }

            _uiState.update {
                it.copy(
                    assessmentResult = result,
                    isResultSaved = saved,
                )
            }
        }
    }

    fun speakWord(word: String, wordIndex: Int?) {
        _uiState.update { it.copy(activeTtsWordIndex = wordIndex) }
        val ok = ttsHelper.speak(word)
        if (!ok) {
            _uiState.update {
                it.copy(
                    activeTtsWordIndex = null,
                    speechStatusMessage = "النطق الصوتي العربي غير متاح على هذا المحاكي.",
                )
            }
        }
    }

    fun speakFullStory() {
        val story = _uiState.value.story
        val ok = ttsHelper.speak("${story.title}. ${story.vocalizedText}")
        if (!ok) {
            _uiState.update {
                it.copy(speechStatusMessage = "النطق الصوتي العربي غير متاح على هذا المحاكي.")
            }
        }
    }

    fun toggleRecordingPlayback() {
        val state = _uiState.value
        val path = state.assessmentResult?.recordingFilePath ?: currentRecordingPath
        if (path == null) {
            _uiState.update { it.copy(speechStatusMessage = "لا يوجد ملف تسجيل صوتي لهذه المحاولة.") }
            return
        }
        if (state.isPlayingRecording) {
            audioRecorder.stopPlayback()
            _uiState.update { it.copy(isPlayingRecording = false) }
        } else {
            _uiState.update { it.copy(isPlayingRecording = true) }
            audioRecorder.playRecording(
                filePath = path,
                onCompletion = { _uiState.update { it.copy(isPlayingRecording = false) } },
                onError = { err ->
                    _uiState.update {
                        it.copy(isPlayingRecording = false, speechStatusMessage = err)
                    }
                },
            )
        }
    }

    fun resetSession() {
        stopActiveSessionWithoutEvaluation()
        currentSavedSessionId = null
        val state = _uiState.value
        _uiState.update {
            it.copy(
                isReadingActive = false,
                remainingSeconds = state.selectedDuration.seconds,
                elapsedSeconds = 0,
                liveTranscript = "",
                interimTranscript = "",
                speechStatusMessage = null,
                assessmentResult = null,
                isResultSaved = false,
                hasUnpersistedAuditChanges = false,
                manualErrorOverrides = emptyMap(),
                activeTtsWordIndex = null,
            )
        }
    }

    private fun stopActiveSessionWithoutEvaluation() {
        timerJob?.cancel()
        liveColoringJob?.cancel()
        speechHelper.stopListening()
        audioRecorder.releaseAll()
        ttsHelper.stop()
    }

    private fun checkNetworkOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        speechHelper.stopListening()
        audioRecorder.releaseAll()
        ttsHelper.shutdown()
    }
}
