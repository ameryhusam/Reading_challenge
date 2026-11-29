package com.example.domain.arabic

import com.example.domain.model.BadgesCatalog
import com.example.domain.model.AssessmentAccuracyMode
import com.example.domain.model.ErrorCategory
import com.example.domain.model.ReadingAssessmentResult
import com.example.domain.model.RewardBadge
import com.example.domain.model.Story
import com.example.domain.model.StoryFocus
import com.example.domain.model.StoryToken
import com.example.domain.model.WordEvaluation
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object ArabicTextAnalyzer {

    private val DIACRITICS_REGEX = Regex("[\u064B-\u065F\u0670]")
    private val PUNCTUATION_REGEX = Regex("[.,،؛:!؟\"«»()\\[\\]\\-…]")
    private val TANWEEN_CHARS = setOf('\u064B', '\u064C', '\u064D')
    private const val SHADDAH_CHAR = '\u0651'
    private val HARAKAT_CHARS = setOf('\u064E', '\u064F', '\u0650', '\u0652', '\u0651', '\u064B', '\u064C', '\u064D')

    // Common words ending in ان / ين that are NOT dual nouns (to avoid false dual tags)
    private val NON_DUAL_EXCEPTIONS = setOf(
        "مكان", "انسان", "جبران", "سلمان", "بستان", "زمان", "امان", "الوان",
        "اغصان", "اشجان", "ايمان", "حنان", "رحمن", "سلطان", "عنوان", "فستان",
        "لسان", "نسيان", "شبعان", "عطشان", "غضبان", "فرحان", "حيران", "تعبان",
        "ين", "الدين", "مسكين", "سكين", "يقين", "حنين", "انين", "طين", "تين",
        "الحين", "سنين", "بنين", "عشرين", "ثلاثين", "اربعين", "خمسين", "ستين",
        "سبعين", "ثمانين", "تسعين", "فلسطين", "امين", "يمين", "متين", "ثمين",
        "سمين", "حزين", "مبين", "معين", "شين", "عين", "بين", "اين", "منين",
        "الذين", "اللتين", "اللذين", "تعاون", "تلوين", "تكوين", "تنوين"
    )

    fun tokenizeVocalizedStory(text: String): List<StoryToken> {
        val rawParts = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return rawParts.mapIndexed { idx, rawWord ->
            val cleanNormalized = normalizeWord(rawWord)
            val hasShaddah = rawWord.any { it == SHADDAH_CHAR }
            val hasTanween = rawWord.any { it in TANWEEN_CHARS }
            val hasHarakat = rawWord.any { it in HARAKAT_CHARS }
            val isDual = detectDualForm(rawWord, cleanNormalized)

            StoryToken(
                index1Based = idx + 1,
                rawWord = rawWord,
                normalizedWord = cleanNormalized,
                isDualForm = isDual,
                hasShaddah = hasShaddah,
                hasTanween = hasTanween,
                hasHarakat = hasHarakat,
            )
        }
    }

    fun detectDualForm(rawWord: String, normalized: String): Boolean {
        val stripped = rawWord.replace(PUNCTUATION_REGEX, "")
        if (normalized.length < 4) return false
        if (normalized in NON_DUAL_EXCEPTIONS) return false

        // Explicit vocalized dual patterns: ـَانِ , ـَيْنِ , ـَتَانِ , ـَتَيْنِ , ـَّانِ , ـَّيْنِ
        val vocalizedDualPattern = Regex(".*(\u064E\u0627\u0646\u0650|\u064E\u064A\u0652\u0646\u0650|\u064E\u062A\u064E\u0627\u0646\u0650|\u064E\u062A\u064E\u064A\u0652\u0646\u0650)$")
        if (vocalizedDualPattern.containsMatchIn(stripped)) {
            return true
        }
        return false
    }

    fun normalizeWord(word: String): String {
        return word
            .replace(DIACRITICS_REGEX, "")
            .replace(PUNCTUATION_REGEX, "")
            .replace(Regex("[أإآٱ]"), "ا")
            .trim()
    }

    fun stripPunctuationOnly(word: String): String {
        return word.replace(PUNCTUATION_REGEX, "").trim()
    }

    fun containsAnyDiacritics(text: String): Boolean {
        return text.any { it in HARAKAT_CHARS }
    }

    fun levenshteinSimilarity(s1: String, s2: String): Double {
        if (s1 == s2) return 1.0
        if (s1.isEmpty() || s2.isEmpty()) return 0.0
        val maxLen = max(s1.length, s2.length)
        val maxEdits = (maxLen * 0.20).toInt()
        if (kotlin.math.abs(s1.length - s2.length) > maxEdits) return 0.0

        // Two-row dynamic programming avoids allocating a full matrix for every live word match.
        var previous = IntArray(s2.length + 1) { it }
        var current = IntArray(s2.length + 1)
        for (i in 1..s1.length) {
            current[0] = i
            var rowMinimum = current[0]
            for (j in 1..s2.length) {
                val cost = if (s1[i - 1] == s2[j - 1]) 0 else 1
                current[j] = min(
                    min(previous[j] + 1, current[j - 1] + 1),
                    previous[j - 1] + cost,
                )
                rowMinimum = min(rowMinimum, current[j])
            }
            if (rowMinimum > maxEdits) return 0.0
            val swap = previous
            previous = current
            current = swap
        }
        return (maxLen - previous[s2.length]).toDouble() / maxLen.toDouble()
    }

    /**
     * Checks if a dual-form word was misread in its dual ending (e.g., reading صديق instead of صديقين,
     * or swapping ان with ين).
     */
    fun isDualEndingMismatch(expectedNormalized: String, spokenNormalized: String): Boolean {
        if (expectedNormalized == spokenNormalized) return false
        val expectedIsAlif = expectedNormalized.endsWith("ان")
        val expectedIsYa = expectedNormalized.endsWith("ين")
        if (!expectedIsAlif && !expectedIsYa) return false

        val expectedStem = expectedNormalized.dropLast(2)
        if (spokenNormalized == expectedStem) return true
        if (expectedIsAlif && spokenNormalized == "${expectedStem}ين") return true
        if (expectedIsYa && spokenNormalized == "${expectedStem}ان") return true
        return false
    }

    fun suggestErrorCategory(token: StoryToken, spokenNormalized: String?): ErrorCategory {
        if (spokenNormalized == null) return ErrorCategory.SKIPPED_OR_MISREAD
        if (token.isDualForm && isDualEndingMismatch(token.normalizedWord, spokenNormalized)) {
            return ErrorCategory.DUAL_FORM
        }
        return ErrorCategory.WORD_READING
    }

    fun buildWordTip(token: StoryToken, category: ErrorCategory): String {
        val clean = stripPunctuationOnly(token.rawWord)
        return when (category) {
            ErrorCategory.DUAL_FORM ->
                "كلمة «$clean» بصيغة المثنّى — انتبه للألف والنون (ـانِ) أو الياء والنون (ـيْنِ)."
            ErrorCategory.SHADDAH ->
                "كلمة «$clean» تحتوي على شدّة ( ّ ) — شدّد الحرف المضعّف بنطقه مرتين."
            ErrorCategory.TANWEEN ->
                "كلمة «$clean» منوّنة — انطق نون التنوين بوضوح دون مدّها ياءً أو واواً."
            ErrorCategory.HARAKAT ->
                "رَاجِعْ حَرَكَاتِ «$clean» حَرَكَةً حَرَكَةً؛ هَذِهِ مُلَاحَظَةٌ عَلَى التَّشْكِيلِ مَعَ صِحَّةِ حُرُوفِ الْكَلِمَةِ."
            ErrorCategory.WORD_READING ->
                "أُدِّيَتْ حُرُوفُ كَلِمَةِ «$clean» بِشَكْلٍ مُخْتَلِفٍ عَنِ النَّصِّ؛ أَعِدْ قِرَاءَتَهَا بِتَرْتِيبِ حُرُوفِهَا."
            ErrorCategory.MINOR_TASHKEEL ->
                "حُرُوفُ كَلِمَةِ «$clean» صَحِيحَةٌ، وَتَحْتَاجُ فَقَطْ إِلَى مُرَاجَعَةِ التَّشْكِيلِ."
            ErrorCategory.SKIPPED_OR_MISREAD ->
                "كلمة «$clean» لم تُلتقط أو تم تجاوزها عند القراءة رقم ${token.index1Based}."
        }
    }

    /**
     * Computes live word-by-word coloring (true = green, false = red) while reading aloud.
     * Unread words beyond the student's current cursor remain uncolored (absent from map)
     * so upcoming words never flash red prematurely.
     */
    fun computeLiveWordStates(story: Story, liveSpokenText: String): Map<Int, Boolean> {
        val rawSpokenTokens = liveSpokenText.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (rawSpokenTokens.isEmpty()) return emptyMap()

        val spokenPairs = rawSpokenTokens.map { raw ->
            stripPunctuationOnly(raw) to normalizeWord(raw)
        }.filter { it.second.isNotEmpty() }
        if (spokenPairs.isEmpty()) return emptyMap()

        val tokens = story.tokens
        val matchedSpokenIndices = mutableMapOf<Int, Int>()
        var searchCursor = 0

        for (i in tokens.indices) {
            val token = tokens[i]
            val windowStart = max(0, searchCursor - 2)
            val windowEnd = min(spokenPairs.size - 1, searchCursor + 6)
            var foundIdx = -1

            for (j in windowStart..windowEnd) {
                if (j in matchedSpokenIndices.values) continue
                val (_, spokenNorm) = spokenPairs[j]
                if (token.isDualForm && isDualEndingMismatch(token.normalizedWord, spokenNorm)) {
                    continue
                }
                val sim = levenshteinSimilarity(token.normalizedWord, spokenNorm)
                val isMatch = if (token.normalizedWord.length <= 3) {
                    token.normalizedWord == spokenNorm
                } else {
                    sim >= 0.80
                }
                if (isMatch) {
                    foundIdx = j
                    break
                }
            }

            if (foundIdx != -1) {
                matchedSpokenIndices[i] = foundIdx
                if (foundIdx >= searchCursor) {
                    searchCursor = foundIdx + 1
                }
            }
        }

        val furthestReachedIndex = max(
            matchedSpokenIndices.keys.maxOrNull() ?: -1,
            min(tokens.size - 1, spokenPairs.size - 1),
        )
        if (furthestReachedIndex < 0) return emptyMap()

        val result = mutableMapOf<Int, Boolean>()
        for (i in 0..furthestReachedIndex) {
            val token = tokens[i]
            result[token.index1Based] = matchedSpokenIndices.containsKey(i)
        }
        return result
    }
}

data class ReadingEvaluationInput(
    val story: Story,
    val spokenTranscript: String,
    val elapsedSeconds: Int,
    val durationModeSeconds: Int,
    val previousBestWpm: Int,
    val previousBestAccuracy: Int,
    val completedSessionsCount: Int,
    val alreadyUnlockedBadgeIds: Set<String>,
    val recordingFilePath: String? = null,
    val manualErrorOverrides: Map<Int, ErrorCategory?> = emptyMap(),
    val assessmentAccuracyMode: AssessmentAccuracyMode = AssessmentAccuracyMode.HIGH,
)

interface ReadingAnalyzer {
    suspend fun evaluate(input: ReadingEvaluationInput): ReadingAssessmentResult
}

/**
 * Deterministic, on-device Arabic reading evaluator.
 * - Preserves word ordering with flexible alignment window.
 * - Strictly treats a single Harakah mismatch (when vocalized input or manual audit marks it) as a full-word error.
 * - Computes WPM strictly from correctly read words / elapsed minutes.
 */
class LocalArabicReadingAnalyzer : ReadingAnalyzer {

    override suspend fun evaluate(input: ReadingEvaluationInput): ReadingAssessmentResult {
        val tokens = input.story.tokens
        val rawSpokenTokens = input.spokenTranscript.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }

        val spokenHasDiacritics = ArabicTextAnalyzer.containsAnyDiacritics(input.spokenTranscript)
        val spokenPairs = rawSpokenTokens.map { raw ->
            ArabicTextAnalyzer.stripPunctuationOnly(raw) to ArabicTextAnalyzer.normalizeWord(raw)
        }.filter { it.second.isNotEmpty() }

        // Determine how far in the story the student reached if timed out early,
        // while also ensuring any skipped words before the furthest matched word count as wrong.
        val matchedSpokenIndices = mutableMapOf<Int, Int>() // tokenIndex -> spokenIndex
        val diacriticMismatchTokenIndices = mutableSetOf<Int>()
        var searchCursor = 0

        for (i in tokens.indices) {
            val token = tokens[i]
            val windowStart = max(0, searchCursor - 2)
            val windowEnd = min(spokenPairs.size - 1, searchCursor + 8)
            var foundIdx = -1

            for (j in windowStart..windowEnd) {
                if (j in matchedSpokenIndices.values) continue
                val (spokenClean, spokenNorm) = spokenPairs[j]

                if (token.normalizedWord.lastOrNull() != spokenNorm.lastOrNull()) {
                    continue
                }
                if (token.isDualForm && ArabicTextAnalyzer.isDualEndingMismatch(token.normalizedWord, spokenNorm)) {
                    // Explicit dual mismatch -> do NOT mark as correct
                    continue
                }

                val sim = ArabicTextAnalyzer.levenshteinSimilarity(token.normalizedWord, spokenNorm)
                val isBaseMatch = if (token.normalizedWord.length <= 3) {
                    token.normalizedWord == spokenNorm
                } else {
                    sim >= 0.80
                }

                if (isBaseMatch) {
                    // ASR commonly omits short vowels. Only flag tashkeel when the supplied
                    // spoken token itself contains diacritics and its base letters still match.
                    foundIdx = j
                    if (
                        input.assessmentAccuracyMode == AssessmentAccuracyMode.HIGH &&
                        spokenHasDiacritics &&
                        ArabicTextAnalyzer.containsAnyDiacritics(spokenClean) &&
                        ArabicTextAnalyzer.stripPunctuationOnly(token.rawWord) != spokenClean
                    ) {
                        diacriticMismatchTokenIndices.add(i)
                    }
                    break
                }
            }

            if (foundIdx != -1) {
                matchedSpokenIndices[i] = foundIdx
                if (foundIdx >= searchCursor) {
                    searchCursor = foundIdx + 1
                }
            }
        }

        val lastMatchedTokenIndex = matchedSpokenIndices.keys.maxOrNull() ?: -1
        val isTimedMode = input.durationModeSeconds > 0
        // In timed mode, evaluate up to the furthest word attempted (or full story if finished/manual),
        // ensuring at least spoken words count or full story when user finishes story.
        val evaluatedCount = when {
            spokenPairs.isEmpty() && input.manualErrorOverrides.isEmpty() -> tokens.size
            !isTimedMode -> tokens.size
            lastMatchedTokenIndex >= tokens.size - 2 -> tokens.size
            else -> max(lastMatchedTokenIndex + 1, min(tokens.size, spokenPairs.size))
        }.coerceIn(1, tokens.size)

        val evaluations = tokens.take(evaluatedCount).mapIndexed { idx, token ->
            val manualOverride = input.manualErrorOverrides[token.index1Based]
            val hasManualEntry = input.manualErrorOverrides.containsKey(token.index1Based)

            val matchedSpokenIdx = matchedSpokenIndices[idx]
            val spokenMatchText = matchedSpokenIdx?.let { spokenPairs[it].first }
            val spokenNormGuess = matchedSpokenIdx?.let { spokenPairs[it].second }
                ?: spokenPairs.getOrNull(idx)?.second

            val baseCorrect = matchedSpokenIdx != null

            val finalCorrect: Boolean
            val category: ErrorCategory?
            val isManual: Boolean
            val isMinorError: Boolean

            if (hasManualEntry) {
                isManual = true
                val manualIsMinor = manualOverride in setOf(
                    ErrorCategory.HARAKAT,
                    ErrorCategory.SHADDAH,
                    ErrorCategory.TANWEEN,
                    ErrorCategory.MINOR_TASHKEEL,
                )
                finalCorrect = manualOverride == null || manualIsMinor
                category = manualOverride
                isMinorError = manualOverride != null && manualIsMinor
            } else {
                isManual = false
                isMinorError = baseCorrect && idx in diacriticMismatchTokenIndices
                finalCorrect = baseCorrect
                category = when {
                    isMinorError && token.hasShaddah -> ErrorCategory.SHADDAH
                    isMinorError && token.hasTanween -> ErrorCategory.TANWEEN
                    isMinorError -> ErrorCategory.HARAKAT
                    baseCorrect -> null
                    else -> ArabicTextAnalyzer.suggestErrorCategory(token, spokenNormGuess)
                }
            }

            val tip = category?.let { ArabicTextAnalyzer.buildWordTip(token, it) } ?: ""

            WordEvaluation(
                token = token,
                isCorrect = finalCorrect,
                spokenWord = spokenMatchText,
                errorCategory = category,
                correctionTipAr = tip,
                isManuallyMarked = isManual,
                isMinorError = isMinorError,
            )
        }

        val correctCount = evaluations.count { it.isCorrect }
        val wrongCount = evaluations.size - correctCount
        val accuracyPercent = if (evaluations.isEmpty()) 0 else ((correctCount * 100.0) / evaluations.size).roundToInt()

        val effectiveSeconds = max(5, input.elapsedSeconds)
        val minutes = effectiveSeconds / 60.0
        val wpm = (correctCount / minutes).roundToInt()

        val errorCountsByCategory = evaluations
            .mapNotNull { it.errorCategory }
            .groupingBy { it }
            .eachCount()

        val improvedOverPrevious = (input.previousBestWpm > 0 && wpm > input.previousBestWpm) ||
            (input.previousBestAccuracy > 0 && accuracyPercent > input.previousBestAccuracy)

        val stars = when {
            accuracyPercent >= 88 -> 3
            accuracyPercent >= 65 -> 2
            accuracyPercent >= 35 -> 1
            else -> 0
        }

        val basePoints = correctCount * 2
        val accuracyBonus = when {
            accuracyPercent >= 95 -> 60
            accuracyPercent >= 85 -> 40
            accuracyPercent >= 70 -> 20
            else -> 0
        }
        val speedBonus = when {
            wpm >= 75 -> 70
            wpm >= 60 -> 50
            wpm >= 45 -> 20
            else -> 0
        }
        val improvementBonus = if (improvedOverPrevious) 40 else 0
        val totalPoints = basePoints + accuracyBonus + speedBonus + improvementBonus

        val newlyUnlocked = mutableListOf<RewardBadge>()
        fun tryUnlock(badgeId: String) {
            if (badgeId !in input.alreadyUnlockedBadgeIds) {
                BadgesCatalog.byId(badgeId)?.let { newlyUnlocked.add(it) }
            }
        }

        if (wpm >= 60 && accuracyPercent >= 70) tryUnlock("speed_60_wpm")
        if (input.story.focus == StoryFocus.DUAL_FORM && accuracyPercent >= 85) tryUnlock("dual_master")
        if (input.story.focus == StoryFocus.SHADDAH_TANWEEN && accuracyPercent >= 85) tryUnlock("shaddah_tanween_star")
        if (improvedOverPrevious) tryUnlock("improvement_leap")
        if (accuracyPercent == 100 && evaluations.size == tokens.size && evaluations.none { it.isMinorError }) tryUnlock("perfect_tashkeel")
        if (input.completedSessionsCount + 1 >= 3) tryUnlock("reading_streak_3")

        return ReadingAssessmentResult(
            storyId = input.story.id,
            storyTitle = input.story.title,
            durationModeSeconds = input.durationModeSeconds,
            elapsedSeconds = input.elapsedSeconds,
            totalStoryWords = tokens.size,
            evaluatedWordCount = evaluations.size,
            correctWordsCount = correctCount,
            wrongWordsCount = wrongCount,
            wpm = wpm,
            accuracyPercent = accuracyPercent,
            pointsEarned = totalPoints,
            improvementBonus = improvementBonus,
            speedBonus = speedBonus,
            starsEarned = stars,
            improvedOverPrevious = improvedOverPrevious,
            unlockedBadges = newlyUnlocked,
            wordEvaluations = evaluations,
            errorCountsByCategory = errorCountsByCategory,
            spokenTranscript = input.spokenTranscript,
            recordingFilePath = input.recordingFilePath,
            analyzerSource = if (spokenHasDiacritics) "تَحْلِيلٌ صَوْتِيٌّ وَتَشْكِيلِيٌّ" else "تَحْلِيلٌ صَوْتِيٌّ مَحَلِّيٌّ (مُعَزَّزٌ بِالْمُرَاجَعَةِ)",
        )
    }
}
