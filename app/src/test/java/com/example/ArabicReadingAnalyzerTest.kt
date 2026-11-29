package com.example

import com.example.data.stories.StoryLibraryRepository
import com.example.domain.arabic.ArabicTextAnalyzer
import com.example.domain.arabic.LocalArabicReadingAnalyzer
import com.example.domain.arabic.ReadingEvaluationInput
import com.example.domain.model.ErrorCategory
import com.example.domain.model.AssessmentAccuracyMode
import com.example.domain.model.Story
import com.example.domain.model.StoryDifficulty
import com.example.domain.model.StoryFocus
import com.example.domain.model.StoryLength
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicReadingAnalyzerTest {

    private val analyzer = LocalArabicReadingAnalyzer()

    @Test
    fun normalization_preserves_taa_marbuta_and_alif_maqsura_as_distinct_letters() {
        assertEquals("مبتكرة", ArabicTextAnalyzer.normalizeWord("مُبْتَكِرَةٌ"))
        assertEquals("مبتكره", ArabicTextAnalyzer.normalizeWord("مُبْتَكِرَهُ"))
        assertFalse(
            ArabicTextAnalyzer.normalizeWord("مُبْتَكِرَةٌ") ==
                ArabicTextAnalyzer.normalizeWord("مُبْتَكِرَهُ"),
        )
        assertEquals("فتى", ArabicTextAnalyzer.normalizeWord("فَتَى"))
        assertEquals("فتي", ArabicTextAnalyzer.normalizeWord("فَتِي"))
    }

    @Test
    fun evaluator_rejects_a_different_final_arabic_letter_even_when_words_are_similar() = runTest {
        val story = Story(
            id = 105, title = "اختبار التاء المربوطة", emoji = "📖",
            difficulty = StoryDifficulty.BEGINNER, length = StoryLength.SHORT,
            focus = StoryFocus.GENERAL_FLUENCY, moral = "",
            vocalizedText = "مَدْرَسَةٌ",
            tokens = ArabicTextAnalyzer.tokenizeVocalizedStory("مَدْرَسَةٌ"),
        )
        val result = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story, spokenTranscript = "مَدْرَسَهُ", elapsedSeconds = 8,
                durationModeSeconds = 0, previousBestWpm = 0, previousBestAccuracy = 0,
                completedSessionsCount = 0, alreadyUnlockedBadgeIds = emptySet(),
            ),
        )
        assertEquals(0, result.correctWordsCount)
        assertEquals(1, result.wrongWordsCount)
    }

    @Test
    fun `tokenizer numbers words sequentially and detects dual shaddah and tanween`() {
        val text = "كُرْسِيَّانِ جَمِيلَانِ لِصَدِيقَيْنِ مُتَحَابَّيْنِ صَبَاحًا"
        val tokens = ArabicTextAnalyzer.tokenizeVocalizedStory(text)

        assertEquals(5, tokens.size)
        assertEquals(1, tokens[0].index1Based)
        assertEquals(5, tokens[4].index1Based)
        assertTrue(tokens[0].isDualForm)
        assertTrue(tokens[2].isDualForm)
        assertTrue(tokens[3].isDualForm)
        assertTrue(tokens[3].hasShaddah)
        assertTrue(tokens[4].hasTanween)
    }

    @Test
    fun `diacritic-only difference is recorded as a minor tashkeel note`() = runTest {
        val story = Story(
            id = 99,
            title = "اختبار",
            emoji = "📖",
            difficulty = StoryDifficulty.BEGINNER,
            length = StoryLength.SHORT,
            focus = StoryFocus.SHADDAH_TANWEEN,
            moral = "الحكمة",
            vocalizedText = "كَتَبَ الْوَلَدُ الدَّرْسَ",
            tokens = ArabicTextAnalyzer.tokenizeVocalizedStory("كَتَبَ الْوَلَدُ الدَّرْسَ"),
        )

        // First word has wrong harakah (كُتِبَ instead of كَتَبَ)
        val result = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = "كُتِبَ الْوَلَدُ الدَّرْسَ",
                elapsedSeconds = 10,
                durationModeSeconds = 0,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
            ),
        )

        assertEquals(3, result.correctWordsCount)
        assertEquals(0, result.wrongWordsCount)
        assertTrue(result.wordEvaluations[0].isCorrect)
        assertTrue(result.wordEvaluations[0].isMinorError)
        assertEquals(ErrorCategory.HARAKAT, result.wordEvaluations[0].errorCategory)
        assertTrue(result.wordEvaluations[1].isCorrect)
    }

    @Test
    fun `high accuracy identifies shaddah mismatch separately`() = runTest {
        val vocalized = "مُدَرِّسٌ"
        val story = Story(
            id = 103, title = "اختبار التشكيل", emoji = "📖",
            difficulty = StoryDifficulty.BEGINNER, length = StoryLength.SHORT,
            focus = StoryFocus.SHADDAH_TANWEEN, moral = "",
            vocalizedText = vocalized,
            tokens = ArabicTextAnalyzer.tokenizeVocalizedStory(vocalized),
        )
        val high = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story, spokenTranscript = "مُدَرَسٌ", elapsedSeconds = 8,
                durationModeSeconds = 0, previousBestWpm = 0, previousBestAccuracy = 0,
                completedSessionsCount = 0, alreadyUnlockedBadgeIds = emptySet(),
                assessmentAccuracyMode = AssessmentAccuracyMode.HIGH,
            ),
        )
        assertEquals(ErrorCategory.SHADDAH, high.wordEvaluations.single().errorCategory)
        assertTrue(high.wordEvaluations.single().isMinorError)
        assertEquals(1, high.correctWordsCount)
        assertEquals(0, high.wrongWordsCount)
    }

    @Test
    fun `base word mode ignores diacritic mismatch when letters are correct`() = runTest {
        val vocalized = "كَتَبَ"
        val story = Story(
            id = 104, title = "اختبار الدقة المنخفضة", emoji = "📖",
            difficulty = StoryDifficulty.BEGINNER, length = StoryLength.SHORT,
            focus = StoryFocus.GENERAL_FLUENCY, moral = "",
            vocalizedText = vocalized,
            tokens = ArabicTextAnalyzer.tokenizeVocalizedStory(vocalized),
        )
        val result = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story, spokenTranscript = "كُتِبَ", elapsedSeconds = 8,
                durationModeSeconds = 0, previousBestWpm = 0, previousBestAccuracy = 0,
                completedSessionsCount = 0, alreadyUnlockedBadgeIds = emptySet(),
                assessmentAccuracyMode = AssessmentAccuracyMode.BASE_WORDS_ONLY,
            ),
        )
        assertEquals(1, result.correctWordsCount)
        assertTrue(result.wordEvaluations.none { it.isMinorError })
        assertEquals(null, result.wordEvaluations.single().errorCategory)
    }

    @Test
    fun `dual form mismatch like singular instead of dual is flagged under DUAL_FORM`() = runTest {
        val story = StoryLibraryRepository.getById(1)!!
        // Replace كُرْسِيَّيْنِ and صَدِيقَيْنِ with singular forms in spoken text
        val altered = story.vocalizedText
            .replace("كُرْسِيَّيْنِ", "كرسي")
            .replace("صَدِيقَيْنِ", "صديق")

        val result = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = altered,
                elapsedSeconds = 60,
                durationModeSeconds = 60,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
            ),
        )

        val dualErrors = result.wordEvaluations.filter { !it.isCorrect && it.errorCategory == ErrorCategory.DUAL_FORM }
        assertTrue("Expected dual errors to be flagged", dualErrors.isNotEmpty())
    }

    @Test
    fun `unvocalized speech recognition transcript does not claim a tashkeel error`() = runTest {
        val story = Story(
            id = 101,
            title = "اختبار الحركات",
            emoji = "📖",
            difficulty = StoryDifficulty.BEGINNER,
            length = StoryLength.SHORT,
            focus = StoryFocus.GENERAL_FLUENCY,
            moral = "",
            vocalizedText = "كَتَبَ الْوَلَدُ",
            tokens = ArabicTextAnalyzer.tokenizeVocalizedStory("كَتَبَ الْوَلَدُ"),
        )
        val result = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = "كتب الولد",
                elapsedSeconds = 10,
                durationModeSeconds = 0,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
            ),
        )
        assertEquals(2, result.correctWordsCount)
        assertEquals(0, result.wrongWordsCount)
        assertTrue(result.wordEvaluations.none { it.isMinorError })
    }

    @Test
    fun `different base letters are reported as word reading errors`() = runTest {
        val story = Story(
            id = 102,
            title = "اختبار قراءة الكلمة",
            emoji = "📖",
            difficulty = StoryDifficulty.BEGINNER,
            length = StoryLength.SHORT,
            focus = StoryFocus.GENERAL_FLUENCY,
            moral = "",
            vocalizedText = "كَتَبَ الْوَلَدُ",
            tokens = ArabicTextAnalyzer.tokenizeVocalizedStory("كَتَبَ الْوَلَدُ"),
        )
        val result = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = "شرب الولد",
                elapsedSeconds = 10,
                durationModeSeconds = 0,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
            ),
        )
        assertEquals(ErrorCategory.WORD_READING, result.wordEvaluations.first().errorCategory)
        assertFalse(result.wordEvaluations.first().isCorrect)
    }

    @Test
    fun `reading 60 words in 60 seconds computes 60 WPM and unlocks speed badge`() = runTest {
        val sixtyWords = (1..60).joinToString(" ") { "كَلِمَةٌ" }
        val story = Story(
            id = 100,
            title = "تحدي الستين",
            emoji = "⚡",
            difficulty = StoryDifficulty.INTERMEDIATE,
            length = StoryLength.SHORT,
            focus = StoryFocus.CHALLENGE_PREP,
            moral = "السرعة مع الإتقان",
            vocalizedText = sixtyWords,
            tokens = ArabicTextAnalyzer.tokenizeVocalizedStory(sixtyWords),
        )

        val result = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = sixtyWords,
                elapsedSeconds = 60,
                durationModeSeconds = 60,
                previousBestWpm = 45,
                previousBestAccuracy = 80,
                completedSessionsCount = 2,
                alreadyUnlockedBadgeIds = emptySet(),
            ),
        )

        assertEquals(60, result.wpm)
        assertEquals(100, result.accuracyPercent)
        assertTrue(result.improvedOverPrevious)
        assertTrue(result.improvementBonus > 0)
        assertTrue(result.unlockedBadges.any { it.id == "speed_60_wpm" })
        assertTrue(result.unlockedBadges.any { it.id == "perfect_tashkeel" })
        assertTrue(result.unlockedBadges.any { it.id == "reading_streak_3" })
    }

    @Test
    fun `manual harakah override updates wrong count and wpm`() = runTest {
        val story = StoryLibraryRepository.getById(5)!!
        val result = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = story.vocalizedText,
                elapsedSeconds = 60,
                durationModeSeconds = 60,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
                manualErrorOverrides = mapOf(
                    1 to ErrorCategory.HARAKAT,
                    2 to ErrorCategory.SHADDAH,
                ),
            ),
        )

        assertEquals(0, result.wrongWordsCount)
        assertEquals(story.wordCount, result.correctWordsCount)
        assertEquals(2, result.wordEvaluations.count { it.isMinorError })
        assertEquals(1, result.errorCountsByCategory[ErrorCategory.HARAKAT])
        assertEquals(1, result.errorCountsByCategory[ErrorCategory.SHADDAH])
    }

    @Test
    fun `live word states color matched words green, missed words red, and leave unread neutral`() {
        val story = StoryLibraryRepository.getById(5)!!
        // Skip the second word in partial spoken text
        val partialSpoken = "${story.tokens[0].normalizedWord} ${story.tokens[2].normalizedWord}"
        val liveStates = ArabicTextAnalyzer.computeLiveWordStates(story, partialSpoken)

        assertEquals(true, liveStates[1])
        assertEquals(false, liveStates[2])
        assertEquals(true, liveStates[3])
        assertEquals(null, liveStates[story.wordCount])
    }
}
