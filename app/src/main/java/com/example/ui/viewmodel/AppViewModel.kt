package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.BalloonSessionEntity
import com.example.data.local.BalloonWordEntity
import com.example.data.local.LocalPreferencesRepository
import com.example.data.local.ReadingProgressRepository
import com.example.data.local.ReadingSessionEntity
import com.example.data.local.StoryBestProgress
import com.example.data.local.StudentProfileEntity
import com.example.data.local.WordErrorLogEntity
import com.example.data.stories.StoryLibraryRepository
import com.example.domain.model.ErrorCategory
import com.example.domain.model.AssessmentAccuracyMode
import com.example.domain.model.Story
import com.example.domain.model.StoryDifficulty
import com.example.domain.model.StoryFocus
import com.example.domain.model.StoryLength
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryFilterState(
    val selectedFocus: StoryFocus? = null,
    val selectedDifficulty: StoryDifficulty? = null,
    val selectedLength: StoryLength? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {

    val repository: ReadingProgressRepository = ReadingProgressRepository(
        database = AppDatabase.getInstance(application),
        prefs = LocalPreferencesRepository(application),
    )

    private val _filterState = MutableStateFlow(LibraryFilterState())
    private val _wordBankError = MutableStateFlow<String?>(null)
    val wordBankError: StateFlow<String?> = _wordBankError.asStateFlow()
    val filterState: StateFlow<LibraryFilterState> = _filterState.asStateFlow()

    val allStudents: StateFlow<List<StudentProfileEntity>> = repository.allStudents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeStudentId: StateFlow<Long?> = repository.activeStudentId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeStudent: StateFlow<StudentProfileEntity?> = repository.activeStudentId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeStudent(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val sessions: StateFlow<List<ReadingSessionEntity>> = repository.activeStudentId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeSessions(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val balloonSessions: StateFlow<List<BalloonSessionEntity>> = repository.activeStudentId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeBalloonSessions(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val storyBestMap: StateFlow<Map<Int, StoryBestProgress>> = repository.activeStudentId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeStoryBestMap(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val errorBreakdown: StateFlow<Map<ErrorCategory, Int>> = repository.activeStudentId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeErrorBreakdown(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val recentErrors: StateFlow<List<WordErrorLogEntity>> = repository.activeStudentId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeRecentErrors(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unlockedBadgeIds: StateFlow<Set<String>> = repository.activeStudentId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeUnlockedBadgeIds(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val showWordNumbers: StateFlow<Boolean> = repository.showWordNumbers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val fontSizeSp: StateFlow<Int> = repository.fontSizeSp
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 26)

    val defaultDurationSeconds: StateFlow<Int> = repository.defaultDurationSeconds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 60)

    val engineMode: StateFlow<ListeningEngineMode> = repository.engineMode
        .map { raw -> runCatching { ListeningEngineMode.valueOf(raw) }.getOrDefault(ListeningEngineMode.AUTO_SPEECH) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningEngineMode.AUTO_SPEECH)

    val preferOfflineSpeech: StateFlow<Boolean> = repository.preferOfflineSpeech
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val liveColoringEnabled: StateFlow<Boolean> = repository.liveColoringEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val assessmentAccuracyMode: StateFlow<AssessmentAccuracyMode> = repository.assessmentAccuracyMode
        .map { raw -> runCatching { AssessmentAccuracyMode.valueOf(raw) }.getOrDefault(AssessmentAccuracyMode.HIGH) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AssessmentAccuracyMode.HIGH)

    val allStories: StateFlow<List<Story>> = repository.observeAllStories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoryLibraryRepository.allStories)

    val balloonWordBank: StateFlow<List<BalloonWordEntity>> = repository.observeBalloonWordBank()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customStories: StateFlow<List<Story>> = repository.observeCustomStories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredStories: StateFlow<List<Story>> = combine(_filterState, allStories) { filter, stories ->
        stories.filter { story ->
            val matchFocus = filter.selectedFocus == null || story.focus == filter.selectedFocus
            val matchDiff = filter.selectedDifficulty == null || story.difficulty == filter.selectedDifficulty
            val matchLen = filter.selectedLength == null || story.length == filter.selectedLength
            matchFocus && matchDiff && matchLen
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StoryLibraryRepository.allStories)

    init {
        viewModelScope.launch {
            repository.ensureDefaultStudent()
            repository.seedDefaultBalloonWords()
        }
        viewModelScope.launch {
            activeStudent.filterNotNull().collect { student ->
                val level = runCatching { StoryDifficulty.valueOf(student.readingLevel) }
                    .getOrDefault(StoryDifficulty.BEGINNER)
                _filterState.value = _filterState.value.copy(selectedDifficulty = level)
            }
        }
    }

    fun setFocusFilter(focus: StoryFocus?) {
        _filterState.value = _filterState.value.copy(selectedFocus = focus)
    }

    fun setDifficultyFilter(difficulty: StoryDifficulty?) {
        _filterState.value = _filterState.value.copy(selectedDifficulty = difficulty)
        if (difficulty != null) {
            viewModelScope.launch {
                val studentId = repository.activeStudentId.firstOrNull() ?: repository.ensureDefaultStudent()
                repository.setStudentReadingLevel(studentId, difficulty)
            }
        }
    }

    fun selectReadingLevel(difficulty: StoryDifficulty) {
        setDifficultyFilter(difficulty)
    }

    fun addCustomStory(
        title: String,
        emoji: String,
        vocalizedText: String,
        difficulty: StoryDifficulty,
        focus: StoryFocus,
        moral: String,
        onSaved: (Int) -> Unit,
    ) {
        viewModelScope.launch {
            val id = repository.addCustomStory(title, emoji, vocalizedText, difficulty, focus, moral)
            _filterState.value = LibraryFilterState(selectedDifficulty = difficulty)
            val studentId = repository.activeStudentId.firstOrNull() ?: repository.ensureDefaultStudent()
            repository.setStudentReadingLevel(studentId, difficulty)
            onSaved(id)
        }
    }

    fun updateCustomStory(story: Story, title: String, emoji: String, text: String, difficulty: StoryDifficulty, focus: StoryFocus, moral: String, onSaved: () -> Unit) {
        viewModelScope.launch { repository.updateCustomStory(story.id, title, emoji, text, difficulty, focus, moral); onSaved() }
    }

    fun deleteCustomStory(storyId: Int, onDeleted: () -> Unit) {
        viewModelScope.launch { repository.deleteCustomStory(storyId); onDeleted() }
    }

    fun saveBalloonWord(word: String, category: String, difficulty: String, enabled: Boolean, id: Long? = null, onSaved: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.saveBalloonWord(word, category, difficulty, enabled, id) }
                .onSuccess { _wordBankError.value = null; onSaved() }
                .onFailure { _wordBankError.value = it.message ?: "تعذّر حفظ الكلمة." }
        }
    }

    fun deleteBalloonWord(id: Long) {
        viewModelScope.launch {
            _wordBankError.value = null
            runCatching { repository.deleteBalloonWord(id) }
                .onFailure { _wordBankError.value = it.message ?: "تعذّر حذف الكلمة." }
        }
    }

    fun setBalloonWordEnabled(id: Long, enabled: Boolean) {
        viewModelScope.launch {
            _wordBankError.value = null
            runCatching { repository.setBalloonWordEnabled(id, enabled) }
                .onFailure { _wordBankError.value = it.message ?: "تعذّر تحديث حالة الكلمة." }
        }
    }

    fun clearWordBankError() { _wordBankError.value = null }

    fun nextStoryId(currentStoryId: Int): Int {
        val stories = allStories.value
        if (stories.isEmpty()) return StoryLibraryRepository.allStories.first().id
        val currentIndex = stories.indexOfFirst { it.id == currentStoryId }
        return stories[if (currentIndex < 0) 0 else (currentIndex + 1) % stories.size].id
    }

    fun setLengthFilter(length: StoryLength?) {
        _filterState.value = _filterState.value.copy(selectedLength = length)
    }

    fun clearFilters() {
        _filterState.value = LibraryFilterState()
    }

    fun selectStudent(studentId: Long) {
        viewModelScope.launch {
            repository.selectStudent(studentId)
        }
    }

    fun updateStudentProfile(studentId: Long, name: String, avatarEmoji: String, age: Int) {
        viewModelScope.launch {
            repository.updateStudentProfile(studentId, name, avatarEmoji, age)
        }
    }

    fun createStudent(name: String, avatarEmoji: String, age: Int) {
        viewModelScope.launch {
            repository.createAndSelectStudent(name, avatarEmoji, age)
        }
    }

    fun setShowWordNumbers(show: Boolean) {
        viewModelScope.launch {
            repository.setShowWordNumbers(show)
        }
    }

    fun adjustFontSize(delta: Int) {
        viewModelScope.launch {
            repository.setFontSizeSp(fontSizeSp.value + delta)
        }
    }

    fun setDefaultDurationSeconds(seconds: Int) {
        viewModelScope.launch { repository.setDefaultDurationSeconds(seconds) }
    }

    fun setEngineMode(mode: ListeningEngineMode) {
        viewModelScope.launch { repository.setEngineMode(mode.name) }
    }

    fun setPreferOfflineSpeech(enabled: Boolean) {
        viewModelScope.launch { repository.setPreferOfflineSpeech(enabled) }
    }

    fun setLiveColoringEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setLiveColoringEnabled(enabled) }
    }

    fun setAssessmentAccuracyMode(mode: AssessmentAccuracyMode) {
        viewModelScope.launch { repository.setAssessmentAccuracyMode(mode) }
    }
}
