package com.example

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.audio.BalloonSpeechController
import com.example.audio.BalloonTextToSpeechController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File
import java.util.UUID
import androidx.room.Room
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.LocalPreferencesRepository
import com.example.data.local.ReadingProgressRepository
import com.example.data.stories.StoryLibraryRepository
import com.example.domain.model.ActiveBalloon
import com.example.domain.model.BalloonCategory
import com.example.domain.model.BalloonColorStyle
import com.example.domain.model.BalloonDuration
import com.example.domain.model.BalloonDifficulty
import com.example.domain.model.StoryDifficulty
import com.example.domain.model.BalloonRoundSummary
import com.example.domain.model.BalloonSpeed
import com.example.domain.model.BalloonWordEntry
import com.example.domain.model.BalloonWordMatcher
import com.example.domain.model.WordBalloonBank
import com.example.ui.viewmodel.BalloonViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BalloonGameTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ReadingProgressRepository
    private lateinit var preferences: LocalPreferencesRepository
    private lateinit var preferencesScope: CoroutineScope
    private lateinit var preferencesFile: File
    private var viewModelUnderTest: BalloonViewModel? = null

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        preferencesFile = File(context.filesDir, "reader_prefs_test_${UUID.randomUUID()}.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = preferencesScope,
            produceFile = { preferencesFile },
        )
        preferences = LocalPreferencesRepository(context, testDataStore)
        repository = ReadingProgressRepository(
            database = database,
            prefs = preferences,
        )
    }

    @After
    fun teardown() {
        viewModelUnderTest?.let { viewModel ->
            ViewModelStore().apply {
                put("balloon-game-test", viewModel)
                clear()
            }
        }
        viewModelUnderTest = null
        database.close()
        preferencesScope.cancel()
        preferencesFile.delete()
    }

    @Test
    fun `word balloon bank provides vocalized words for all categories`() {
        assertTrue(WordBalloonBank.allWords.size >= 60)
        val dualWords = WordBalloonBank.wordsForCategory(BalloonCategory.DUAL_FORM)
        assertTrue(dualWords.isNotEmpty())
        assertTrue(dualWords.all { it.isDualForm })
    }

    @Test
    fun `balloon vocabulary excludes rocket word and beginner level limits long words`() {
        assertTrue(WordBalloonBank.allWords.none { it.vocalizedWord == "صَارُوخٌ" })
        assertTrue(StoryLibraryRepository.allStories.none { it.vocalizedText.contains("صَارُوخ") })
        val beginner = WordBalloonBank.wordsForCategory(BalloonCategory.ALL, StoryDifficulty.BEGINNER)
        assertTrue(beginner.isNotEmpty())
        assertTrue(beginner.all { it.normalizedWord.length <= 6 })
        assertEquals(1, BalloonDifficulty.entries.count { it == BalloonDifficulty.BALANCED })
    }

    @Test
    fun `editable balloon word bank seeds defaults and supports add edit disable and delete`() = runTest {
        repository.seedDefaultBalloonWords()
        val seeded = repository.observeBalloonWordBank().first()
        assertTrue(seeded.size >= 70)
        assertTrue(seeded.any { it.vocalizedWord == "مُثَابَرَةٌ" })

        val id = repository.saveBalloonWord(
            vocalizedWord = "مُبْتَكِرٌ",
            category = "CHALLENGE_WORDS",
            difficulty = "ADVANCED",
        )
        var current = repository.observeBalloonWordBank().first().first { it.id == id }
        assertEquals("مبتكر", current.normalizedWord)

        repository.saveBalloonWord(
            vocalizedWord = "مُبْتَكِرَةٌ",
            category = "CHALLENGE_WORDS",
            difficulty = "ADVANCED",
            enabled = false,
            existingId = id,
        )
        current = repository.observeBalloonWordBank().first().first { it.id == id }
        assertEquals("مبتكرة", current.normalizedWord)
        assertFalse(current.enabled)

        repository.deleteBalloonWord(id)
        assertTrue(repository.observeBalloonWordBank().first().none { it.id == id })

        val defaultWord = repository.observeBalloonWordBank().first().first { it.vocalizedWord == "مُثَابَرَةٌ" }
        repository.deleteBalloonWord(defaultWord.id)
        repository.seedDefaultBalloonWords()
        assertTrue(repository.observeBalloonWordBank().first().none { it.vocalizedWord == "مُثَابَرَةٌ" })
    }

    @Test
    fun editing_cannot_disable_final_active_balloon_word() = runTest {
        // Only two rows are needed to exercise the final-active-word invariant.
        // Seeding the full production vocabulary here adds dozens of unnecessary DB writes.
        val firstId = repository.saveBalloonWord(
            vocalizedWord = "مَدْرَسَةٌ",
            category = "CHALLENGE_WORDS",
            difficulty = "BEGINNER",
        )
        val finalId = repository.saveBalloonWord(
            vocalizedWord = "مُعَلِّمٌ",
            category = "CHALLENGE_WORDS",
            difficulty = "BEGINNER",
        )

        repository.setBalloonWordEnabled(firstId, false)

        val finalWord = repository.observeBalloonWordBank().first().single { it.id == finalId }
        var saveRejected = false
        try {
            repository.saveBalloonWord(
                vocalizedWord = finalWord.vocalizedWord,
                category = finalWord.category,
                difficulty = finalWord.difficulty,
                enabled = false,
                existingId = finalWord.id,
            )
        } catch (_: IllegalArgumentException) {
            saveRejected = true
        }

        var toggleRejected = false
        try {
            repository.setBalloonWordEnabled(finalId, false)
        } catch (_: IllegalArgumentException) {
            toggleRejected = true
        }

        assertTrue("Editing must preserve the final active word.", saveRejected)
        assertTrue("Toggling must preserve the final active word.", toggleRejected)
        assertTrue(repository.observeBalloonWordBank().first().single { it.id == finalId }.enabled)
    }

    @Test
    fun balloon_matcher_does_not_merge_taa_marbuta_with_haa() {
        val entry = BalloonWordEntry(
            vocalizedWord = "مَدْرَسَةٌ",
            normalizedWord = "مدرسة",
            category = BalloonCategory.CHALLENGE_WORDS,
            isDualForm = false,
        )
        assertFalse(BalloonWordMatcher.matches(entry, "مَدْرَسَهُ"))
    }

    @Test
    fun `balloon matcher pops exact spoken word and rejects dual ending mismatch`() {
        val dualEntry = BalloonWordEntry(
            vocalizedWord = "صَدِيقَيْنِ",
            normalizedWord = "صديقين",
            category = BalloonCategory.DUAL_FORM,
            isDualForm = true,
        )
        assertFalse(BalloonWordMatcher.matches(dualEntry, "صديق"))
        assertFalse(BalloonWordMatcher.matches(dualEntry, "صديقان"))
        assertTrue(BalloonWordMatcher.matches(dualEntry, "صديقين"))

        val active = listOf(
            ActiveBalloon(
                id = 1L,
                word = dualEntry,
                xFraction = 0.3f,
                yFraction = 0.5f,
                speedPerSec = 0.12f,
                swayPhase = 0f,
                colorStyle = BalloonColorStyle.ROYAL_BLUE,
            ),
        )
        val matched = BalloonWordMatcher.findMatches(active, listOf("صديقين"))
        assertEquals(listOf(1L), matched)
    }

    @Test
    fun `balloon viewModel spawns multiple balloons and pops balloon when spoken`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = BalloonViewModel(
            application = app,
            preferences = preferences,
            repository = repository,
            speechHelper = FakeBalloonSpeechController(),
            ttsHelper = FakeBalloonTextToSpeechController(),
        )
        viewModelUnderTest = viewModel

        viewModel.selectCategory(BalloonCategory.DUAL_FORM)
        viewModel.selectDuration(BalloonDuration.THIRTY_SECONDS)
        viewModel.startGame(enableSpeech = false)

        val initialState = viewModel.uiState.value
        assertTrue(initialState.isPlaying)
        assertEquals(30, initialState.remainingSeconds)
        assertTrue("Expected >= 2 concurrent balloons", initialState.activeBalloons.size >= 2)

        val targetWord = initialState.activeBalloons.first().word.normalizedWord
        viewModel.processSpokenText("", targetWord)

        val afterPop = viewModel.uiState.value
        assertEquals(1, afterPop.poppedCount)
        assertTrue(afterPop.livePoints > 0)
        assertTrue(afterPop.activeBalloons.any { it.isPopped })

        viewModel.stopGame()
        val stopped = viewModel.uiState.value
        assertFalse(stopped.isPlaying)
        assertNotNull(stopped.roundSummary)
        assertEquals(1, stopped.roundSummary?.poppedWordsCount)
    }

    @Test
    fun `balloon sessions persist separately from story reading sessions`() = runTest {
        val studentId = repository.createAndSelectStudent("مَرْيَمُ", "🦋", 9)

        val summary = BalloonRoundSummary(
            category = BalloonCategory.SHADDAH_TANWEEN,
            speed = BalloonSpeed.MEDIUM,
            durationSeconds = 60,
            elapsedSeconds = 60,
            poppedWordsCount = 18,
            missedWordsCount = 2,
            wordsPerMinute = 18,
            accuracyPercent = 90,
            pointsEarned = 245,
            poppedWords = listOf("تُفَّاحًا", "مُعَلِّمٌ"),
            missedWords = listOf("صَبَاحًا"),
        )

        repository.saveBalloonSession(studentId, summary)

        val balloonSessions = repository.observeBalloonSessions(studentId).first()
        val storySessions = repository.observeSessions(studentId).first()
        val student = repository.observeStudent(studentId).first()

        assertEquals(1, balloonSessions.size)
        assertEquals(18, balloonSessions.first().poppedWordsCount)
        assertEquals(0, storySessions.size)
        assertEquals(245, student?.totalPoints)
    }
}


private class FakeBalloonSpeechController : BalloonSpeechController {
    override var onTranscriptUpdated: ((fullText: String, interimText: String) -> Unit)? = null
    override var onErrorStatus: ((String) -> Unit)? = null
    override fun isAvailable(): Boolean = true
    override fun isOnDeviceSupported(): Boolean = false
    override fun startListening(preferOffline: Boolean) = Unit
    override fun stopListening(): String = ""
}

private class FakeBalloonTextToSpeechController : BalloonTextToSpeechController {
    override fun speak(text: String): Boolean = true
    override fun stop() = Unit
    override fun shutdown() = Unit
}
