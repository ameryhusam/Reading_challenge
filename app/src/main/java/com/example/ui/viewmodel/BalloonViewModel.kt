package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ArabicTtsHelper
import com.example.audio.SpeechRecognitionHelper
import com.example.data.local.AppDatabase
import com.example.data.local.LocalPreferencesRepository
import com.example.data.local.ReadingProgressRepository
import com.example.data.local.WordPracticeEntity
import com.example.domain.arabic.ArabicTextAnalyzer
import com.example.domain.model.ActiveBalloon
import com.example.domain.model.BalloonCategory
import com.example.domain.model.BalloonColorStyle
import com.example.domain.model.BalloonDuration
import com.example.domain.model.BalloonRoundSummary
import com.example.domain.model.BalloonSpeed
import com.example.domain.model.BalloonWordEntry
import com.example.domain.model.BalloonWordMatcher
import com.example.domain.model.WordBalloonBank
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

data class BalloonUiState(
    val selectedCategory: BalloonCategory = BalloonCategory.ALL,
    val selectedSpeed: BalloonSpeed = BalloonSpeed.MEDIUM,
    val selectedDuration: BalloonDuration = BalloonDuration.ONE_MINUTE,
    val isPlaying: Boolean = false,
    val remainingSeconds: Int = 60,
    val elapsedSeconds: Int = 0,
    val activeBalloons: List<ActiveBalloon> = emptyList(),
    val poppedCount: Int = 0,
    val missedCount: Int = 0,
    val currentWpm: Int = 0,
    val livePoints: Int = 0,
    val streakCount: Int = 0,
    val lastPoppedWord: String? = null,
    val liveTranscript: String = "",
    val interimTranscript: String = "",
    val preferOfflineSpeech: Boolean = true,
    val isSpeechAvailable: Boolean = false,
    val isOnDeviceSpeechSupported: Boolean = false,
    val speechStatusMessage: String? = null,
    val roundSummary: BalloonRoundSummary? = null,
    val isSummarySaved: Boolean = false,
    val trainingWord: WordPracticeEntity? = null,
    val trainingStreak: Int = 0,
    val trainingMastered: Boolean = false,
    val trainingFeedback: String? = null,
    val isTrainingListening: Boolean = false,
)

class BalloonViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ReadingProgressRepository(
        database = AppDatabase.getInstance(application),
        prefs = LocalPreferencesRepository(application),
    )

    private val speechHelper = SpeechRecognitionHelper(application)
    private val ttsHelper = ArabicTtsHelper(application)

    private val _uiState = MutableStateFlow(
        BalloonUiState(
            isSpeechAvailable = speechHelper.isAvailable(),
            isOnDeviceSpeechSupported = speechHelper.isOnDeviceSupported(),
        ),
    )
    val uiState: StateFlow<BalloonUiState> = _uiState.asStateFlow()

    val wordPracticeItems: StateFlow<List<WordPracticeEntity>> = repository.activeStudentId
        .filterNotNull()
        .flatMapLatest { repository.observeWordPracticeItems(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var trainingLastTranscript = ""

    private var gameLoopJob: Job? = null
    private var nextBalloonId = 1L
    private var processedFinalWordsCount = 0
    private val poppedWordsList = mutableListOf<String>()
    private val missedWordsList = mutableListOf<String>()
    private val recentWordCooldowns = mutableMapOf<String, Long>()

    init {
        speechHelper.onTranscriptUpdated = { full, interim ->
            if (_uiState.value.trainingWord != null) {
                processTrainingTranscript(full)
            } else {
                processSpokenText(full, interim)
            }
        }
        speechHelper.onErrorStatus = { msg ->
            _uiState.update { it.copy(speechStatusMessage = msg) }
        }
    }

    fun selectCategory(category: BalloonCategory) {
        if (_uiState.value.isPlaying) return
        _uiState.update { it.copy(selectedCategory = category, roundSummary = null) }
    }

    fun selectSpeed(speed: BalloonSpeed) {
        if (_uiState.value.isPlaying) return
        _uiState.update { it.copy(selectedSpeed = speed, roundSummary = null) }
    }

    fun selectDuration(duration: BalloonDuration) {
        if (_uiState.value.isPlaying) return
        _uiState.update {
            it.copy(
                selectedDuration = duration,
                remainingSeconds = duration.seconds,
                roundSummary = null,
            )
        }
    }

    fun setPreferOfflineSpeech(preferOffline: Boolean) {
        if (_uiState.value.isPlaying) return
        _uiState.update { it.copy(preferOfflineSpeech = preferOffline) }
    }

    fun startGame(enableSpeech: Boolean = true) {
        gameLoopJob?.cancel()
        ttsHelper.stop()
        processedFinalWordsCount = 0
        poppedWordsList.clear()
        missedWordsList.clear()
        recentWordCooldowns.clear()

        val current = _uiState.value
        val totalSeconds = current.selectedDuration.seconds
        val now = System.currentTimeMillis()

        val firstBalloon = createNewBalloon(
            category = current.selectedCategory,
            speed = current.selectedSpeed,
            existing = emptyList(),
            initialY = 0.86f,
            nowMillis = now,
        )
        val secondBalloon = createNewBalloon(
            category = current.selectedCategory,
            speed = current.selectedSpeed,
            existing = listOf(firstBalloon),
            initialY = 1.03f,
            nowMillis = now,
        )

        val speechAvailable = speechHelper.isAvailable()
        val statusMsg = if (!enableSpeech || !speechAvailable) {
            "التَّعَرُّفُ الصَّوْتِيُّ غَيْرُ مُتَوَفِّرٍ حَالِيًّا — يُمْكِنُكَ اسْتِخْدَامُ زِرِّ النُّطْقِ التَّجْرِيبِيِّ أَوْ تَفْعِيلُ المِيكْرُوفُونِ."
        } else {
            null
        }

        _uiState.value = current.copy(
            isPlaying = true,
            remainingSeconds = totalSeconds,
            elapsedSeconds = 0,
            activeBalloons = listOf(firstBalloon, secondBalloon),
            poppedCount = 0,
            missedCount = 0,
            currentWpm = 0,
            livePoints = 0,
            streakCount = 0,
            lastPoppedWord = null,
            liveTranscript = "",
            interimTranscript = "",
            isSpeechAvailable = speechAvailable,
            speechStatusMessage = statusMsg,
            roundSummary = null,
            isSummarySaved = false,
        )

        if (enableSpeech && speechAvailable) {
            speechHelper.startListening(preferOffline = current.preferOfflineSpeech)
        }

        runGameLoop(totalSeconds)
    }

    private fun runGameLoop(totalSeconds: Int) {
        gameLoopJob = viewModelScope.launch {
            val tickMillis = 33L
            var elapsedMillis = 0L
            var sinceLastSpawnMillis = 0L

            while (_uiState.value.isPlaying) {
                delay(tickMillis)
                elapsedMillis += tickMillis
                sinceLastSpawnMillis += tickMillis

                val now = System.currentTimeMillis()
                val elapsedSec = (elapsedMillis / 1000L).toInt()
                val remainingSec = max(0, totalSeconds - elapsedSec)

                if (remainingSec <= 0) {
                    finishGame(elapsedSec = totalSeconds)
                    break
                }

                val state = _uiState.value
                val speed = state.selectedSpeed
                val dtSec = tickMillis / 1000f

                val updatedList = mutableListOf<ActiveBalloon>()
                var newlyMissed = 0

                for (balloon in state.activeBalloons) {
                    if (balloon.isPopped) {
                        if (now - balloon.poppedAtMillis < 420L) {
                            updatedList.add(balloon)
                        }
                    } else {
                        val nextY = balloon.yFraction - (balloon.speedPerSec * dtSec)
                        if (nextY < -0.16f) {
                            newlyMissed++
                            missedWordsList.add(balloon.word.vocalizedWord)
                        } else {
                            updatedList.add(balloon.copy(yFraction = nextY))
                        }
                    }
                }

                val activeUnpoppedCount = updatedList.count { !it.isPopped }
                val shouldSpawn = (activeUnpoppedCount == 0) ||
                    (sinceLastSpawnMillis >= speed.spawnIntervalMillis && activeUnpoppedCount < speed.maxConcurrent)

                if (shouldSpawn) {
                    val spawned = createNewBalloon(
                        category = state.selectedCategory,
                        speed = speed,
                        existing = updatedList,
                        initialY = 1.04f,
                        nowMillis = now,
                    )
                    updatedList.add(spawned)
                    sinceLastSpawnMillis = 0L
                }

                val safeElapsedForWpm = max(1, elapsedSec)
                val liveWpm = if (elapsedSec >= 3) {
                    ((state.poppedCount * 60.0) / safeElapsedForWpm).roundToInt()
                } else {
                    0
                }

                _uiState.update { cur ->
                    if (!cur.isPlaying) cur
                    else {
                        cur.copy(
                            remainingSeconds = remainingSec,
                            elapsedSeconds = elapsedSec,
                            activeBalloons = updatedList,
                            missedCount = cur.missedCount + newlyMissed,
                            streakCount = if (newlyMissed > 0) 0 else cur.streakCount,
                            currentWpm = liveWpm,
                        )
                    }
                }
            }
        }
    }

    fun processSpokenText(fullText: String, interimText: String) {
        val state = _uiState.value
        if (!state.isPlaying) return

        val finalWords = fullText.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val newFinalWords = if (finalWords.size > processedFinalWordsCount) {
            finalWords.drop(processedFinalWordsCount)
        } else {
            emptyList()
        }
        processedFinalWordsCount = finalWords.size

        val interimWords = interimText.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val candidateTokens = newFinalWords + interimWords
        val matchedIds = BalloonWordMatcher.findMatches(state.activeBalloons, candidateTokens)

        if (matchedIds.isEmpty()) {
            _uiState.update {
                it.copy(
                    liveTranscript = fullText,
                    interimTranscript = interimText,
                )
            }
            return
        }

        val now = System.currentTimeMillis()
        var newlyPoppedCount = 0
        var latestPoppedWord: String? = null
        val updatedBalloons = state.activeBalloons.map { balloon ->
            if (balloon.id in matchedIds && !balloon.isPopped) {
                newlyPoppedCount++
                latestPoppedWord = balloon.word.vocalizedWord
                poppedWordsList.add(balloon.word.vocalizedWord)
                recentWordCooldowns[balloon.word.normalizedWord] = now
                balloon.copy(isPopped = true, poppedAtMillis = now)
            } else {
                balloon
            }
        }

        _uiState.update { cur ->
            val newPoppedTotal = cur.poppedCount + newlyPoppedCount
            val newStreak = cur.streakCount + newlyPoppedCount
            val bonusPerWord = 10 + minOf(10, newStreak * 2)
            val safeSec = max(1, cur.elapsedSeconds)
            val wpm = ((newPoppedTotal * 60.0) / safeSec).roundToInt()

            cur.copy(
                activeBalloons = updatedBalloons,
                poppedCount = newPoppedTotal,
                streakCount = newStreak,
                livePoints = cur.livePoints + (newlyPoppedCount * bonusPerWord),
                currentWpm = if (cur.elapsedSeconds >= 3) wpm else cur.currentWpm,
                lastPoppedWord = latestPoppedWord ?: cur.lastPoppedWord,
                liveTranscript = fullText,
                interimTranscript = interimText,
            )
        }
    }

    fun submitManualWord(word: String) {
        val trimmed = word.trim()
        if (trimmed.isEmpty() || !_uiState.value.isPlaying) return
        val existing = _uiState.value.liveTranscript
        val updatedFull = if (existing.isBlank()) trimmed else "$existing $trimmed"
        processSpokenText(updatedFull, "")
    }

    fun stopGame() {
        if (!_uiState.value.isPlaying) return
        val elapsed = max(1, _uiState.value.elapsedSeconds)
        finishGame(elapsedSec = elapsed)
    }

    private fun finishGame(elapsedSec: Int) {
        gameLoopJob?.cancel()
        speechHelper.stopListening()

        val state = _uiState.value
        val totalAttempts = state.poppedCount + state.missedCount
        val accuracy = if (totalAttempts == 0) 0 else ((state.poppedCount * 100.0) / totalAttempts).roundToInt()
        val safeSec = max(5, elapsedSec)
        val wpm = ((state.poppedCount * 60.0) / safeSec).roundToInt()
        val speedBonus = if (state.poppedCount >= 10 && accuracy >= 80) 25 else 0
        val totalPoints = state.livePoints + speedBonus

        val summary = BalloonRoundSummary(
            category = state.selectedCategory,
            speed = state.selectedSpeed,
            durationSeconds = state.selectedDuration.seconds,
            elapsedSeconds = elapsedSec,
            poppedWordsCount = state.poppedCount,
            missedWordsCount = state.missedCount,
            wordsPerMinute = wpm,
            accuracyPercent = accuracy,
            pointsEarned = totalPoints,
            poppedWords = poppedWordsList.toList(),
            missedWords = missedWordsList.distinct(),
        )

        _uiState.update {
            it.copy(
                isPlaying = false,
                activeBalloons = emptyList(),
                elapsedSeconds = elapsedSec,
                currentWpm = wpm,
                roundSummary = summary,
                isSummarySaved = false,
            )
        }

        persistSummary(summary)
    }

    private fun persistSummary(summary: BalloonRoundSummary) {
        viewModelScope.launch {
            val studentId = repository.activeStudentId.firstOrNull()
                ?: repository.ensureDefaultStudent()
            repository.saveBalloonSession(studentId, summary)
            _uiState.update { it.copy(isSummarySaved = true) }
        }
    }

    fun startWordTraining(word: WordPracticeEntity) {
        if (_uiState.value.isPlaying) return
        trainingLastTranscript = ""
        _uiState.update {
            it.copy(
                trainingWord = word,
                trainingStreak = word.consecutiveCorrect,
                trainingMastered = word.mastered,
                trainingFeedback = "اِقْرَأِ الْكَلِمَةَ ثَلَاثَ مَرَّاتٍ صَحِيحَةً لِإِتْقَانِهَا.",
                isTrainingListening = true,
            )
        }
        speechHelper.startListening(preferOffline = _uiState.value.preferOfflineSpeech)
    }

    private fun processTrainingTranscript(fullText: String) {
        val raw = fullText.trim()
        if (raw.isBlank() || raw == trainingLastTranscript) return
        trainingLastTranscript = raw
        val target = _uiState.value.trainingWord ?: return
        val spoken = raw.split(Regex("\\\\s+")).lastOrNull().orEmpty()
        val wasCorrect = ArabicTextAnalyzer.normalizeWord(spoken) == target.normalizedWord
        viewModelScope.launch {
            val studentId = repository.activeStudentId.firstOrNull() ?: repository.ensureDefaultStudent()
            val updated = repository.recordWordTrainingAttempt(studentId, target.normalizedWord, wasCorrect)
            val streak = updated?.consecutiveCorrect ?: 0
            val mastered = updated?.mastered == true
            _uiState.update {
                it.copy(
                    trainingStreak = streak,
                    trainingMastered = mastered,
                    trainingFeedback = when {
                        mastered -> "أَحْسَنْتَ! أَتْقَنْتَ الْكَلِمَةَ. يُمْكِنُكَ الِانْتِقَالُ لِلْكَلِمَةِ التَّالِيَةِ.",
                        wasCorrect -> "قِرَاءَةٌ صَحِيحَةٌ! بَقِيَ ${3 - streak} مِنَ الْمُحَاوَلَاتِ الصَّحِيحَةِ.",
                        else -> "حَاوِلْ مَرَّةً أُخْرَى. اسْمَعِ الْكَلِمَةَ ثُمَّ أَعِدْ قِرَاءَتَهَا.",
                    },
                    isTrainingListening = !mastered,
                )
            }
            if (mastered) speechHelper.stopListening()
        }
    }

    fun stopWordTraining() {
        speechHelper.stopListening()
        _uiState.update {
            it.copy(trainingWord = null, trainingStreak = 0, trainingMastered = false, trainingFeedback = null, isTrainingListening = false)
        }
    }
    fun speakWord(word: String) {
        ttsHelper.speak(word)
    }

    fun dismissSummary() {
        _uiState.update {
            it.copy(
                roundSummary = null,
                remainingSeconds = it.selectedDuration.seconds,
                elapsedSeconds = 0,
            )
        }
    }

    private fun createNewBalloon(
        category: BalloonCategory,
        speed: BalloonSpeed,
        existing: List<ActiveBalloon>,
        initialY: Float,
        nowMillis: Long,
    ): ActiveBalloon {
        val bank = WordBalloonBank.wordsForCategory(category)
        val activeNormalized = existing.map { it.word.normalizedWord }.toSet()
        val available = bank.filter { entry ->
            val cooldownAt = recentWordCooldowns[entry.normalizedWord] ?: 0L
            entry.normalizedWord !in activeNormalized && (nowMillis - cooldownAt) > 3500L
        }.ifEmpty {
            bank.filter { it.normalizedWord !in activeNormalized }.ifEmpty { bank }
        }

        val chosenWord: BalloonWordEntry = available.random()

        // Pick an X lane that avoids overlapping nearby balloons at the bottom
        val lowBalloons = existing.filter { !it.isPopped && it.yFraction > 0.65f }
        val candidateLanes = listOf(0.16f, 0.34f, 0.50f, 0.66f, 0.84f).shuffled()
        val chosenX = candidateLanes.firstOrNull { lane ->
            lowBalloons.none { abs(it.xFraction - lane) < 0.20f }
        } ?: Random.nextFloat().let { 0.16f + it * 0.68f }

        val randomSpeed = speed.minSpeedPerSec +
            Random.nextFloat() * (speed.maxSpeedPerSec - speed.minSpeedPerSec)

        val colors = BalloonColorStyle.entries
        val chosenColor = colors[(nextBalloonId.toInt()) % colors.size]

        return ActiveBalloon(
            id = nextBalloonId++,
            word = chosenWord,
            xFraction = chosenX,
            yFraction = initialY,
            speedPerSec = randomSpeed,
            swayPhase = Random.nextFloat() * 6.28f,
            colorStyle = chosenColor,
        )
    }

    override fun onCleared() {
        super.onCleared()
        gameLoopJob?.cancel()
        speechHelper.stopListening()
        ttsHelper.shutdown()
    }
}
