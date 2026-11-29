package com.example.data.local

import androidx.room.withTransaction
import com.example.domain.model.BalloonRoundSummary
import com.example.domain.model.WordBalloonBank
import com.example.domain.model.ErrorCategory
import com.example.domain.model.AssessmentAccuracyMode
import com.example.domain.model.ReadingAssessmentResult
import com.example.domain.model.Story
import com.example.domain.model.StoryDifficulty
import com.example.domain.model.StoryFocus
import com.example.domain.model.StoryLength
import com.example.domain.arabic.ArabicTextAnalyzer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.firstOrNull
import kotlin.math.max

data class StoryBestProgress(
    val storyId: Int,
    val bestStars: Int,
    val bestAccuracy: Int,
    val bestWpm: Int,
    val attemptsCount: Int,
)

class ReadingProgressRepository(
    private val database: AppDatabase,
    private val prefs: LocalPreferencesRepository,
) {
    private val studentDao = database.studentDao()
    private val sessionDao = database.sessionDao()
    private val wordErrorDao = database.wordErrorDao()
    private val badgeDao = database.badgeDao()
    private val balloonSessionDao = database.balloonSessionDao()
    private val customStoryDao = database.customStoryDao()
    private val wordPracticeDao = database.wordPracticeDao()
    private val balloonWordDao = database.balloonWordDao()

    val allStudents: Flow<List<StudentProfileEntity>> = studentDao.observeAllStudents()

    fun observeAllStories(): Flow<List<Story>> =
        customStoryDao.observeAllCustomStories().map { customStories ->
            com.example.data.stories.StoryLibraryRepository.allStories +
                customStories.map { it.toDomainStory() }
        }

    fun observeCustomStories(): Flow<List<Story>> =
        customStoryDao.observeAllCustomStories().map { customStories ->
            customStories.map { it.toDomainStory() }
        }

    suspend fun getStoryById(storyId: Int): Story? {
        if (storyId >= 0) return com.example.data.stories.StoryLibraryRepository.getById(storyId)
        return customStoryDao.getCustomStoryById(-storyId.toLong())?.toDomainStory()
    }

    suspend fun addCustomStory(
        title: String,
        emoji: String,
        vocalizedText: String,
        difficulty: StoryDifficulty,
        focus: StoryFocus,
        moral: String,
    ): Int {
        val id = customStoryDao.insertCustomStory(
            CustomStoryEntity(
                title = title.trim(),
                emoji = emoji.ifBlank { "📖" },
                difficulty = difficulty.name,
                focus = focus.name,
                moral = moral.trim(),
                vocalizedText = vocalizedText.trim(),
            ),
        )
        require(id in 1..Int.MAX_VALUE.toLong()) { "Custom story ID is outside the supported range." }
        return -id.toInt()
    }

    suspend fun updateCustomStory(
        storyId: Int, title: String, emoji: String, vocalizedText: String,
        difficulty: StoryDifficulty, focus: StoryFocus, moral: String,
    ) {
        require(storyId < 0) { "Only user-added stories can be edited." }
        val id = -storyId.toLong()
        val existing = customStoryDao.getCustomStoryById(id) ?: throw IllegalArgumentException("Custom story not found.")
        require(title.isNotBlank() && vocalizedText.isNotBlank()) { "Story title and text are required." }
        customStoryDao.updateCustomStory(existing.copy(title = title.trim(), emoji = emoji.ifBlank { "📖" },
            vocalizedText = vocalizedText.trim(), difficulty = difficulty.name, focus = focus.name, moral = moral.trim()))
    }

    suspend fun deleteCustomStory(storyId: Int) {
        require(storyId < 0) { "Built-in stories cannot be deleted." }
        customStoryDao.deleteCustomStory(-storyId.toLong())
    }

    fun observeBalloonWordBank(): Flow<List<BalloonWordEntity>> = balloonWordDao.observeAll()

    suspend fun seedDefaultBalloonWords() {
        if (balloonWordDao.countAll() > 0) return
        val defaults = WordBalloonBank.allWords.map { word ->
            BalloonWordEntity(
                vocalizedWord = word.vocalizedWord,
                normalizedWord = word.normalizedWord,
                category = word.category.name,
                difficulty = word.difficulty.name,
            )
        }
        balloonWordDao.insertDefaults(defaults)
    }

    suspend fun saveBalloonWord(vocalizedWord: String, category: String, difficulty: String, enabled: Boolean = true, existingId: Long? = null): Long {
        val clean = vocalizedWord.trim()
        require(clean.isNotBlank()) { "Word cannot be empty." }
        require(clean.none { it.isWhitespace() }) { "Enter one word at a time." }
        require(clean.any { it in '\u0621'..'\u064A' }) { "Enter an Arabic word." }
        val normalized = ArabicTextAnalyzer.normalizeWord(clean)
        require(normalized.isNotBlank()) { "Enter a valid Arabic word." }
        require(category in setOf("DUAL_FORM", "SHADDAH_TANWEEN", "CHALLENGE_WORDS")) { "Invalid word category." }
        require(difficulty in setOf("BEGINNER", "INTERMEDIATE", "ADVANCED")) { "Invalid difficulty." }
        val existing = existingId?.let { balloonWordDao.getById(it) }
        if (existingId != null && existing == null) {
            throw IllegalArgumentException("Word to update was not found.")
        }
        if (existing?.enabled == true && !enabled) {
            require(balloonWordDao.countEnabled() > 1) { "Keep at least one active word in the game." }
        }
        val duplicate = balloonWordDao.findByNormalized(normalized)
        require(duplicate == null || duplicate.id == existingId) { "This word already exists." }
        val now = System.currentTimeMillis()
        if (existing == null) return balloonWordDao.insert(BalloonWordEntity(vocalizedWord = clean, normalizedWord = normalized, category = category, difficulty = difficulty, enabled = enabled, createdAt = now, updatedAt = now))
        balloonWordDao.update(existing.copy(vocalizedWord = clean, normalizedWord = normalized, category = category, difficulty = difficulty, enabled = enabled, updatedAt = now))
        return existing.id
    }

    suspend fun deleteBalloonWord(id: Long) {
        val existing = balloonWordDao.getById(id) ?: return
        require(!existing.enabled || balloonWordDao.countEnabled() > 1) { "Keep at least one active word in the game." }
        balloonWordDao.delete(id)
    }

    suspend fun setBalloonWordEnabled(id: Long, enabled: Boolean) {
        val existing = balloonWordDao.getById(id) ?: return
        require(enabled || !existing.enabled || balloonWordDao.countEnabled() > 1) { "Keep at least one active word in the game." }
        balloonWordDao.setEnabled(id, enabled)
    }

    suspend fun setStudentReadingLevel(studentId: Long, difficulty: StoryDifficulty) {
        val student = studentDao.getStudentById(studentId)
            ?: throw IllegalStateException("Student profile not found: $studentId")
        studentDao.updateStudent(student.copy(readingLevel = difficulty.name))
    }

    private fun CustomStoryEntity.toDomainStory(): Story {
        val tokens = ArabicTextAnalyzer.tokenizeVocalizedStory(vocalizedText)
        return Story(
            id = -id.toInt(),
            title = title,
            emoji = emoji,
            difficulty = runCatching { StoryDifficulty.valueOf(difficulty) }.getOrDefault(StoryDifficulty.BEGINNER),
            length = if (tokens.size >= 62) StoryLength.LONG else StoryLength.SHORT,
            focus = runCatching { StoryFocus.valueOf(focus) }.getOrDefault(StoryFocus.GENERAL_FLUENCY),
            moral = moral,
            vocalizedText = vocalizedText,
            tokens = tokens,
        )
    }
    val activeStudentId: Flow<Long?> = prefs.activeStudentId
    val showWordNumbers: Flow<Boolean> = prefs.showWordNumbers
    val fontSizeSp: Flow<Int> = prefs.fontSizeSp
    val defaultDurationSeconds: Flow<Int> = prefs.defaultDurationSeconds
    val engineMode: Flow<String> = prefs.engineMode
    val preferOfflineSpeech: Flow<Boolean> = prefs.preferOfflineSpeech
    val liveColoringEnabled: Flow<Boolean> = prefs.liveColoringEnabled
    val assessmentAccuracyMode: Flow<String> = prefs.assessmentAccuracyMode

    fun observeStudent(studentId: Long): Flow<StudentProfileEntity?> =
        studentDao.observeStudentById(studentId)

    fun observeSessions(studentId: Long): Flow<List<ReadingSessionEntity>> =
        sessionDao.observeSessionsForStudent(studentId)

    fun observeStoryBestMap(studentId: Long): Flow<Map<Int, StoryBestProgress>> =
        sessionDao.observeSessionsForStudent(studentId).map { sessions ->
            sessions.groupBy { it.storyId }.mapValues { (storyId, list) ->
                StoryBestProgress(
                    storyId = storyId,
                    bestStars = list.maxOf { it.starsEarned },
                    bestAccuracy = list.maxOf { it.accuracyPercent },
                    bestWpm = list.maxOf { it.wpm },
                    attemptsCount = list.size,
                )
            }
        }

    fun observeErrorBreakdown(studentId: Long): Flow<Map<ErrorCategory, Int>> =
        wordErrorDao.observeErrorBreakdown(studentId).map { rows ->
            rows.mapNotNull { row ->
                runCatching { ErrorCategory.valueOf(row.errorCategory) }.getOrNull()?.let { it to row.count }
            }.toMap()
        }

    fun observeRecentErrors(studentId: Long): Flow<List<WordErrorLogEntity>> =
        wordErrorDao.observeRecentErrors(studentId)

    fun observeUnlockedBadgeIds(studentId: Long): Flow<Set<String>> =
        badgeDao.observeBadgesForStudent(studentId).map { list -> list.map { it.badgeId }.toSet() }

    suspend fun ensureDefaultStudent(): Long {
        val selectedStudentId = prefs.activeStudentId.firstOrNull()
        if (selectedStudentId != null && studentDao.getStudentById(selectedStudentId) != null) {
            return selectedStudentId
        }
        val existing = studentDao.getFirstStudent()
        if (existing != null) {
            prefs.setActiveStudentId(existing.id)
            return existing.id
        }
        val defaultId = studentDao.insertStudent(
            StudentProfileEntity(
                name = "بَطَلُ الْقِرَاءَةِ",
                avatarEmoji = "🦁",
                age = 9,
            ),
        )
        prefs.setActiveStudentId(defaultId)
        return defaultId
    }

    suspend fun updateStudentProfile(studentId: Long, name: String, avatarEmoji: String, age: Int) {
        val student = studentDao.getStudentById(studentId)
            ?: throw IllegalStateException("Student profile not found: $studentId")
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Student name cannot be empty." }
        studentDao.updateStudent(
            student.copy(
                name = trimmed,
                avatarEmoji = avatarEmoji,
                age = age.coerceIn(7, 12),
            ),
        )
    }

    suspend fun createAndSelectStudent(name: String, avatarEmoji: String, age: Int): Long {
        val trimmed = name.trim().ifEmpty { "قَارِئٌ جَدِيدٌ" }
        val newId = studentDao.insertStudent(
            StudentProfileEntity(
                name = trimmed,
                avatarEmoji = avatarEmoji,
                age = age.coerceIn(7, 12),
            ),
        )
        prefs.setActiveStudentId(newId)
        return newId
    }

    suspend fun selectStudent(studentId: Long) {
        prefs.setActiveStudentId(studentId)
    }

    suspend fun setShowWordNumbers(show: Boolean) = prefs.setShowWordNumbers(show)

    suspend fun setFontSizeSp(sizeSp: Int) = prefs.setFontSizeSp(sizeSp)
    suspend fun setDefaultDurationSeconds(seconds: Int) = prefs.setDefaultDurationSeconds(seconds)
    suspend fun setEngineMode(mode: String) = prefs.setEngineMode(mode)
    suspend fun setPreferOfflineSpeech(preferOffline: Boolean) = prefs.setPreferOfflineSpeech(preferOffline)
    suspend fun setLiveColoringEnabled(enabled: Boolean) = prefs.setLiveColoringEnabled(enabled)
    suspend fun setAssessmentAccuracyMode(mode: AssessmentAccuracyMode) = prefs.setAssessmentAccuracyMode(mode.name)

    suspend fun getPreviousBestForStory(studentId: Long, storyId: Int): Pair<Int, Int> {
        val sessions = sessionDao.getSessionsForStory(studentId, storyId)
        if (sessions.isEmpty()) return 0 to 0
        return sessions.maxOf { it.wpm } to sessions.maxOf { it.accuracyPercent }
    }

    suspend fun getCompletedSessionsCount(studentId: Long): Int =
        sessionDao.getSessionCount(studentId)

    suspend fun getUnlockedBadgeIdsSnapshot(studentId: Long): Set<String> =
        badgeDao.getUnlockedBadgeIds(studentId).toSet()

    suspend fun saveAssessmentResult(studentId: Long, result: ReadingAssessmentResult, storyLevel: Int? = null): Long {
        return database.withTransaction {
            val student = studentDao.getStudentById(studentId)
                ?: throw IllegalStateException("Student profile not found: $studentId")

            val previousBestStars = sessionDao.getSessionsForStory(studentId, result.storyId)
                .maxOfOrNull { it.starsEarned } ?: 0
            val starGain = max(0, result.starsEarned - previousBestStars)

            val resolvedStoryLevel = storyLevel
                ?: com.example.data.stories.StoryLibraryRepository.getById(result.storyId)?.difficulty?.levelNumber
                ?: 1
            val readingDateIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(java.util.Date())

            val sessionId = sessionDao.insertSession(
                ReadingSessionEntity(
                    studentId = studentId,
                    storyId = result.storyId,
                    storyTitle = result.storyTitle,
                    durationModeSeconds = result.durationModeSeconds,
                    elapsedSeconds = result.elapsedSeconds,
                    totalWords = result.totalStoryWords,
                    correctWords = result.correctWordsCount,
                    wrongWords = result.wrongWordsCount,
                    wpm = result.wpm,
                    accuracyPercent = result.accuracyPercent,
                    pointsEarned = result.pointsEarned,
                    starsEarned = result.starsEarned,
                    improvedOverPrevious = result.improvedOverPrevious,
                    recordingPath = result.recordingFilePath,
                    storyLevel = resolvedStoryLevel,
                    readingDateIso = readingDateIso,
                ),
            )

            val errorEntities = result.wordEvaluations
                .filter { it.errorCategory != null }
                .map { eval ->
                    WordErrorLogEntity(
                        sessionId = sessionId,
                        studentId = studentId,
                        storyId = result.storyId,
                        wordIndex = eval.token.index1Based,
                        vocalizedWord = eval.token.rawWord,
                        errorCategory = eval.errorCategory!!.name,
                    )
                }
            if (errorEntities.isNotEmpty()) {
                wordErrorDao.insertAll(errorEntities)
            }

            recordWordsForPractice(
                studentId,
                result.wordEvaluations.filter { !it.isCorrect }.map { it.token.rawWord },
            )

            if (result.unlockedBadges.isNotEmpty()) {
                badgeDao.insertBadges(
                    result.unlockedBadges.map { badge ->
                        UnlockedBadgeEntity(
                            studentId = studentId,
                            badgeId = badge.id,
                        )
                    },
                )
            }

            studentDao.updateStudent(
                student.copy(
                    totalPoints = student.totalPoints + result.pointsEarned,
                    totalStars = student.totalStars + starGain,
                    bestWpm = max(student.bestWpm, result.wpm),
                ),
            )

            sessionId
        }
    }

    suspend fun updateAuditedAssessmentResult(
        sessionId: Long,
        studentId: Long,
        result: ReadingAssessmentResult,
    ): Long {
        return database.withTransaction {
            val existing = sessionDao.getSessionById(sessionId)
                ?: return@withTransaction saveAssessmentResult(studentId, result)
            require(existing.studentId == studentId) { "Assessment session does not belong to this student." }
            require(existing.storyId == result.storyId) { "Audited result does not match the saved story." }
            val student = studentDao.getStudentById(studentId)
                ?: throw IllegalStateException("Student profile not found: $studentId")

            val pointsDelta = result.pointsEarned - existing.pointsEarned
            sessionDao.updateSession(
                existing.copy(
                    correctWords = result.correctWordsCount,
                    wrongWords = result.wrongWordsCount,
                    wpm = result.wpm,
                    accuracyPercent = result.accuracyPercent,
                    pointsEarned = result.pointsEarned,
                    starsEarned = result.starsEarned,
                    improvedOverPrevious = result.improvedOverPrevious,
                ),
            )

            wordErrorDao.deleteErrorsForSession(sessionId)
            val updatedErrors = result.wordEvaluations
                .filter { it.errorCategory != null }
                .map { eval ->
                    WordErrorLogEntity(
                        sessionId = sessionId,
                        studentId = studentId,
                        storyId = result.storyId,
                        wordIndex = eval.token.index1Based,
                        vocalizedWord = eval.token.rawWord,
                        errorCategory = eval.errorCategory!!.name,
                    )
                }
            if (updatedErrors.isNotEmpty()) {
                wordErrorDao.insertAll(updatedErrors)
            }

            recordWordsForPractice(
                studentId,
                result.wordEvaluations.filter { !it.isCorrect }.map { it.token.rawWord },
                incrementExistingMisses = false,
            )

            if (result.unlockedBadges.isNotEmpty()) {
                badgeDao.insertBadges(
                    result.unlockedBadges.map { badge ->
                        UnlockedBadgeEntity(
                            studentId = studentId,
                            badgeId = badge.id,
                        )
                    },
                )
            }

            val studentSessions = sessionDao.getSessionsForStudent(studentId)
            val recalculatedBestWpm = studentSessions.maxOfOrNull { it.wpm } ?: result.wpm
            val recalculatedTotalStars = studentSessions
                .groupBy { it.storyId }
                .values
                .sumOf { storySessions -> storySessions.maxOfOrNull { it.starsEarned } ?: 0 }
            studentDao.updateStudent(
                student.copy(
                    totalPoints = max(0, student.totalPoints + pointsDelta),
                    totalStars = recalculatedTotalStars,
                    bestWpm = recalculatedBestWpm,
                ),
            )
            sessionId
        }
    }

    fun observeWordPracticeItems(studentId: Long): Flow<List<WordPracticeEntity>> =
        wordPracticeDao.observeForStudent(studentId)

    suspend fun getWordPracticeItems(studentId: Long): List<WordPracticeEntity> =
        wordPracticeDao.getForStudent(studentId)

    private suspend fun recordWordsForPractice(studentId: Long, words: List<String>, incrementExistingMisses: Boolean = true) {
        words.groupBy { ArabicTextAnalyzer.normalizeWord(it) }
            .filterKeys { it.isNotBlank() }
            .forEach { (normalized, occurrences) ->
                val rawWord = occurrences.last()
                val existing = wordPracticeDao.find(studentId, normalized)
                if (existing == null) {
                    wordPracticeDao.insert(
                        WordPracticeEntity(
                            studentId = studentId,
                            normalizedWord = normalized,
                            vocalizedWord = rawWord,
                            missCount = occurrences.size,
                        ),
                    )
                } else if (incrementExistingMisses) {
                    wordPracticeDao.update(
                        existing.copy(
                            vocalizedWord = rawWord,
                            missCount = existing.missCount + occurrences.size,
                            consecutiveCorrect = 0,
                            mastered = false,
                            lastMissedAt = System.currentTimeMillis(),
                        ),
                    )
                }
            }
    }

    suspend fun recordWordTrainingAttempt(
        studentId: Long,
        normalizedWord: String,
        wasCorrect: Boolean,
        attemptCount: Int = 1,
    ): WordPracticeEntity? = database.withTransaction {
        require(attemptCount > 0) { "At least one training attempt is required." }
        val item = wordPracticeDao.find(studentId, normalizedWord) ?: return@withTransaction null
        val nextStreak = if (wasCorrect) item.consecutiveCorrect + attemptCount else 0
        val updated = item.copy(
            consecutiveCorrect = nextStreak,
            mastered = item.mastered || nextStreak >= 3,
            lastPracticedAt = System.currentTimeMillis(),
        )
        wordPracticeDao.update(updated)
        updated
    }

    fun observeBalloonSessions(studentId: Long): Flow<List<BalloonSessionEntity>> =
        balloonSessionDao.observeBalloonSessions(studentId)

    suspend fun saveBalloonSession(studentId: Long, summary: BalloonRoundSummary): Long {
        return database.withTransaction {
            val student = studentDao.getStudentById(studentId)
                ?: throw IllegalStateException("Student profile not found: $studentId")

            val dateIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(java.util.Date())

            val id = balloonSessionDao.insertBalloonSession(
                BalloonSessionEntity(
                    studentId = studentId,
                    categoryName = summary.category.name,
                    speedName = summary.speed.name,
                    durationSeconds = summary.durationSeconds,
                    elapsedSeconds = summary.elapsedSeconds,
                    poppedWordsCount = summary.poppedWordsCount,
                    missedWordsCount = summary.missedWordsCount,
                    wordsPerMinute = summary.wordsPerMinute,
                    pointsEarned = summary.pointsEarned,
                    sessionDateIso = dateIso,
                ),
            )

            // Every missed balloon becomes a persistent, student-specific practice priority.
            recordWordsForPractice(studentId, summary.missedWords)

            studentDao.updateStudent(
                student.copy(
                    totalPoints = student.totalPoints + summary.pointsEarned,
                ),
            )
            id
        }
    }
}
