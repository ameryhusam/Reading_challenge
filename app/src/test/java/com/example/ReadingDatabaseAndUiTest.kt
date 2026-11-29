package com.example

import android.content.Context
import androidx.room.Room
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File
import java.util.UUID
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.LocalPreferencesRepository
import com.example.data.local.ReadingProgressRepository
import com.example.data.stories.StoryLibraryRepository
import com.example.domain.arabic.ArabicTextAnalyzer
import com.example.domain.model.Story
import com.example.domain.model.StoryDifficulty
import com.example.domain.model.StoryFocus
import com.example.domain.model.StoryLength
import com.example.domain.arabic.LocalArabicReadingAnalyzer
import com.example.domain.arabic.ReadingEvaluationInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReadingDatabaseAndUiTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: ReadingProgressRepository
    private lateinit var preferencesScope: CoroutineScope
    private lateinit var preferencesFile: File

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferencesScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        preferencesFile = File(context.filesDir, "reading_db_prefs_test_${UUID.randomUUID()}.preferences_pb")
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = preferencesScope,
            produceFile = { preferencesFile },
        )
        repository = ReadingProgressRepository(
            database = database,
            prefs = LocalPreferencesRepository(context, testDataStore),
        )
    }

    @After
    fun teardown() {
        database.close()
        preferencesScope.cancel()
        preferencesFile.delete()
    }

    @Test
    fun `local student profile creation and reading session persistence works without login`() = runBlocking {
        val studentId = repository.createAndSelectStudent("سَارَةُ", "🦋", 9)
        val story = StoryLibraryRepository.getById(1)!!
        val analyzer = LocalArabicReadingAnalyzer()

        val assessment = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = story.vocalizedText,
                elapsedSeconds = 60,
                durationModeSeconds = 60,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
            ),
        )

        repository.saveAssessmentResult(studentId, assessment)

        val savedStudent = repository.observeStudent(studentId).first()
        val sessions = repository.observeSessions(studentId).first()
        val badges = repository.observeUnlockedBadgeIds(studentId).first()

        assertEquals("سَارَةُ", savedStudent?.name)
        assertTrue((savedStudent?.totalPoints ?: 0) > 0)
        assertEquals(1, sessions.size)
        assertEquals(story.wordCount, sessions.first().wpm)
        assertTrue(sessions.first().readingDateIso.isNotBlank())
        assertTrue("dual_master" in badges)
    }

    @Test
    fun ensure_default_student_preserves_the_currently_selected_profile() = runBlocking {
        repository.createAndSelectStudent("الطَّالِبُ الْأَوَّلُ", "🦁", 9)
        val selectedId = repository.createAndSelectStudent("الطَّالِبُ الثَّانِي", "🦋", 10)

        assertEquals(selectedId, repository.ensureDefaultStudent())
        assertEquals(selectedId, repository.activeStudentId.first())
    }

    @Test
    fun `first launch profile can be named without resetting saved progress`() = runBlocking {
        val studentId = repository.createAndSelectStudent("بَطَلُ الْقِرَاءَةِ", "🦁", 9)
        val story = StoryLibraryRepository.getById(1)!!
        val assessment = LocalArabicReadingAnalyzer().evaluate(
            ReadingEvaluationInput(
                story = story, spokenTranscript = story.vocalizedText, elapsedSeconds = 60,
                durationModeSeconds = 60, previousBestWpm = 0, previousBestAccuracy = 0,
                completedSessionsCount = 0, alreadyUnlockedBadgeIds = emptySet(),
            ),
        )
        repository.saveAssessmentResult(studentId, assessment)
        repository.updateStudentProfile(studentId, "مَرْيَمُ", "🦋", 10)
        val student = repository.observeStudent(studentId).first()
        assertEquals("مَرْيَمُ", student?.name)
        assertEquals(assessment.pointsEarned, student?.totalPoints)
        assertEquals(1, repository.observeSessions(studentId).first().size)
    }

    @Test
    fun `reading assessment defaults to high accuracy`() {
        val story = StoryLibraryRepository.getById(1)!!
        val input = ReadingEvaluationInput(
            story = story,
            spokenTranscript = story.vocalizedText,
            elapsedSeconds = 10,
            durationModeSeconds = 0,
            previousBestWpm = 0,
            previousBestAccuracy = 0,
            completedSessionsCount = 0,
            alreadyUnlockedBadgeIds = emptySet(),
        )
        assertEquals(com.example.domain.model.AssessmentAccuracyMode.HIGH, input.assessmentAccuracyMode)
    }

    @Test
    fun `story library has over 30 vocalized stories and level 2 and 3 have over 60 words`() {
        val stories = StoryLibraryRepository.allStories
        assertTrue("Expected > 30 stories, got ${stories.size}", stories.size > 30)
        assertEquals(32, stories.size)
        val level2And3 = stories.filter { it.difficulty.levelNumber >= 2 }
        assertTrue(level2And3.isNotEmpty())
        assertTrue(
            "Every Level 2 and 3 story should have > 60 words",
            level2And3.all { it.wordCount > 60 },
        )
    }


    @Test
    fun `custom stories are stored and can be loaded by their stable negative story id`() = runBlocking {
        val studentId = repository.createAndSelectStudent("مَرْيَمُ", "🦋", 9)
        repository.setStudentReadingLevel(studentId, com.example.domain.model.StoryDifficulty.INTERMEDIATE)

        val storyId = repository.addCustomStory(
            title = "رِحْلَةُ الْفَرَاشَةِ",
            emoji = "🦋",
            vocalizedText = "طَارَتْ فَرَاشَةٌ جَمِيلَةٌ فَوْقَ زَهْرَةٍ مُلَوَّنَةٍ.",
            difficulty = com.example.domain.model.StoryDifficulty.INTERMEDIATE,
            focus = com.example.domain.model.StoryFocus.SHADDAH_TANWEEN,
            moral = "الْعَمَلُ بِصَبْرٍ يُؤْتِي ثِمَارَهُ.",
        )

        assertTrue(storyId < 0)
        val savedStory = repository.getStoryById(storyId) ?: error("Saved custom story could not be loaded")
        assertEquals("رِحْلَةُ الْفَرَاشَةِ", savedStory?.title)
        assertEquals(com.example.domain.model.StoryDifficulty.INTERMEDIATE, savedStory?.difficulty)
        assertTrue(savedStory.shaddahWordsCount > 0)
        assertTrue(savedStory.tanweenWordsCount > 0)

        val student = repository.observeStudent(studentId).first()
        assertEquals("INTERMEDIATE", student?.readingLevel)
        assertTrue(repository.observeAllStories().first().any { it.id == storyId })
    }

    @Test
    fun `updating audited assessment updates existing session without duplicating points`() = runBlocking {
        val studentId = repository.createAndSelectStudent("زِيَادٌ", "🦁", 8)
        val story = StoryLibraryRepository.getById(1)!!
        val analyzer = LocalArabicReadingAnalyzer()

        val initial = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = story.vocalizedText,
                elapsedSeconds = 60,
                durationModeSeconds = 60,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
            ),
        )
        val sessionId = repository.saveAssessmentResult(studentId, initial)

        val audited = analyzer.evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = story.vocalizedText,
                elapsedSeconds = 60,
                durationModeSeconds = 60,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
                manualErrorOverrides = mapOf(1 to com.example.domain.model.ErrorCategory.HARAKAT),
            ),
        )
        repository.updateAuditedAssessmentResult(sessionId, studentId, audited)

        val sessions = repository.observeSessions(studentId).first()
        val student = repository.observeStudent(studentId).first()
        val errors = repository.observeRecentErrors(studentId).first()

        assertEquals(1, sessions.size)
        assertEquals(audited.pointsEarned, student?.totalPoints)
        assertEquals(0, sessions.first().wrongWords)
        assertEquals(1, errors.size)
    }

    @Test
    fun audited_saved_result_recalculates_best_stars() = runBlocking {
        val studentId = repository.createAndSelectStudent("سَلْمَى", "🦋", 9)
        val story = StoryLibraryRepository.getById(1)!!
        val initial = LocalArabicReadingAnalyzer().evaluate(
            ReadingEvaluationInput(
                story = story, spokenTranscript = story.vocalizedText, elapsedSeconds = 60,
                durationModeSeconds = 60, previousBestWpm = 0, previousBestAccuracy = 0,
                completedSessionsCount = 0, alreadyUnlockedBadgeIds = emptySet(),
            ),
        )
        val sessionId = repository.saveAssessmentResult(studentId, initial)
        assertTrue((repository.observeStudent(studentId).first()?.totalStars ?: 0) > 0)

        repository.updateAuditedAssessmentResult(sessionId, studentId, initial.copy(starsEarned = 0))

        val savedStudent = repository.observeStudent(studentId).first()
        assertEquals(0, savedStudent?.totalStars)
    }

    @Test
    fun audited_result_cannot_modify_another_students_session() = runBlocking {
        val firstStudent = repository.createAndSelectStudent("سَلْمَى", "🦋", 9)
        val story = StoryLibraryRepository.getById(1)!!
        val result = LocalArabicReadingAnalyzer().evaluate(
            ReadingEvaluationInput(
                story = story, spokenTranscript = story.vocalizedText, elapsedSeconds = 60,
                durationModeSeconds = 60, previousBestWpm = 0, previousBestAccuracy = 0,
                completedSessionsCount = 0, alreadyUnlockedBadgeIds = emptySet(),
            ),
        )
        val sessionId = repository.saveAssessmentResult(firstStudent, result)
        val secondStudent = repository.createAndSelectStudent("آدَمُ", "🐼", 9)
        var rejected = false
        try {
            repository.updateAuditedAssessmentResult(sessionId, secondStudent, result)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("A session must not be editable by another student profile.", rejected)
    }

    @Test
    fun `misread story words are added to the same prioritized training queue`() = runBlocking {
        val studentId = repository.createAndSelectStudent("آدَمُ", "🐼", 9)
        val text = "كَتَبَ الْوَلَدُ"
        val story = Story(
            id = 900,
            title = "اختبار القراءة",
            emoji = "📖",
            difficulty = StoryDifficulty.BEGINNER,
            length = StoryLength.SHORT,
            focus = StoryFocus.GENERAL_FLUENCY,
            moral = "",
            vocalizedText = text,
            tokens = ArabicTextAnalyzer.tokenizeVocalizedStory(text),
        )
        val result = LocalArabicReadingAnalyzer().evaluate(
            ReadingEvaluationInput(
                story = story,
                spokenTranscript = "شَرِبَ الْوَلَدُ",
                elapsedSeconds = 10,
                durationModeSeconds = 0,
                previousBestWpm = 0,
                previousBestAccuracy = 0,
                completedSessionsCount = 0,
                alreadyUnlockedBadgeIds = emptySet(),
            ),
        )
        repository.saveAssessmentResult(studentId, result)
        val queue = repository.getWordPracticeItems(studentId)
        assertEquals(1, queue.size)
        assertEquals("كتب", queue.single().normalizedWord)
    }

    @Test
    fun `missed balloon words become prioritized items and require three correct readings`() = runBlocking {
        val studentId = repository.createAndSelectStudent("لَيْلَى", "🦋", 9)
        val summary = com.example.domain.model.BalloonRoundSummary(
            category = com.example.domain.model.BalloonCategory.ALL,
            speed = com.example.domain.model.BalloonSpeed.MEDIUM,
            durationSeconds = 60, elapsedSeconds = 60, poppedWordsCount = 4,
            missedWordsCount = 3, wordsPerMinute = 4, accuracyPercent = 57,
            pointsEarned = 20, poppedWords = emptyList(),
            missedWords = listOf("صَبَاحًا", "صَبَاحًا", "مُعَلِّمٌ"),
        )
        repository.saveBalloonSession(studentId, summary)
        var queue = repository.observeWordPracticeItems(studentId).first()
        assertEquals(2, queue.size)
        val target = queue.first { it.normalizedWord == "صباحا" }
        assertEquals(2, target.missCount)
        assertTrue(!target.mastered)

        val mastered = repository.recordWordTrainingAttempt(
            studentId,
            target.normalizedWord,
            wasCorrect = true,
            attemptCount = 3,
        )
        assertTrue(mastered?.mastered == true)
        queue = repository.observeWordPracticeItems(studentId).first()
        assertTrue(queue.first { it.normalizedWord == target.normalizedWord }.mastered)
    }

    @Test
    fun `custom story can be edited and deleted without affecting built in stories`() = runBlocking {
        val id = repository.addCustomStory(
            title = "قِصَّةٌ أُولَى",
            emoji = "📘",
            vocalizedText = "قَرَأَ الطِّفْلُ كِتَابًا.",
            difficulty = StoryDifficulty.BEGINNER,
            focus = StoryFocus.GENERAL_FLUENCY,
            moral = "الْقِرَاءَةُ مُفِيدَةٌ",
        )
        repository.updateCustomStory(
            storyId = id,
            title = "قِصَّةٌ مُحَدَّثَةٌ",
            emoji = "🌟",
            vocalizedText = "قَرَأَ الطِّفْلُ كِتَابًا جَدِيدًا.",
            difficulty = StoryDifficulty.INTERMEDIATE,
            focus = StoryFocus.SHADDAH_TANWEEN,
            moral = "نَتَعَلَّمُ كُلَّ يَوْمٍ",
        )
        val updated = repository.getStoryById(id)
        assertEquals("قِصَّةٌ مُحَدَّثَةٌ", updated?.title)
        assertEquals(StoryDifficulty.INTERMEDIATE, updated?.difficulty)
        repository.deleteCustomStory(id)
        assertEquals(null, repository.getStoryById(id))
        assertNotNull(repository.getStoryById(1))
    }

    @Test
    fun `manual migration chain 1 to 7 normalizes arabic words and schema`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_${System.currentTimeMillis()}.db"
        val factory = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(
                    object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE student_profiles (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    name TEXT NOT NULL,
                                    avatarEmoji TEXT NOT NULL,
                                    age INTEGER NOT NULL,
                                    totalPoints INTEGER NOT NULL,
                                    totalStars INTEGER NOT NULL,
                                    bestWpm INTEGER NOT NULL,
                                    createdAt INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                """
                                CREATE TABLE reading_sessions (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    studentId INTEGER NOT NULL,
                                    storyId INTEGER NOT NULL,
                                    storyTitle TEXT NOT NULL,
                                    durationModeSeconds INTEGER NOT NULL,
                                    elapsedSeconds INTEGER NOT NULL,
                                    totalWords INTEGER NOT NULL,
                                    correctWords INTEGER NOT NULL,
                                    wrongWords INTEGER NOT NULL,
                                    wpm INTEGER NOT NULL,
                                    accuracyPercent INTEGER NOT NULL,
                                    pointsEarned INTEGER NOT NULL,
                                    starsEarned INTEGER NOT NULL,
                                    improvedOverPrevious INTEGER NOT NULL,
                                    recordingPath TEXT,
                                    timestamp INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                        }

                        override fun onUpgrade(
                            db: androidx.sqlite.db.SupportSQLiteDatabase,
                            oldVersion: Int,
                            newVersion: Int,
                        ) = Unit
                    },
                )
                .build(),
        )
        val db = helper.writableDatabase
        AppDatabase.MIGRATION_1_2.migrate(db)
        AppDatabase.MIGRATION_2_3.migrate(db)
        AppDatabase.MIGRATION_3_4.migrate(db)
        AppDatabase.MIGRATION_4_5.migrate(db)
        AppDatabase.MIGRATION_5_6.migrate(db)
        db.execSQL(
            "INSERT INTO word_practice_items (studentId, normalizedWord, vocalizedWord, missCount, consecutiveCorrect, mastered, firstSeenAt, lastMissedAt, lastPracticedAt) VALUES (1, 'مبتكره', 'مُبْتَكِرَةٌ', 1, 0, 0, 1, 1, 0)",
        )
        db.execSQL(
            "INSERT INTO balloon_word_bank (vocalizedWord, normalizedWord, category, difficulty, enabled, createdAt, updatedAt) VALUES ('مُبْتَكِرَةٌ', 'مبتكره', 'CHALLENGE_WORDS', 'ADVANCED', 1, 1, 1)",
        )
        AppDatabase.MIGRATION_6_7.migrate(db)

        db.query("SELECT normalizedWord FROM word_practice_items").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("مبتكرة", cursor.getString(0))
        }
        db.query("SELECT normalizedWord FROM balloon_word_bank").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("مبتكرة", cursor.getString(0))
        }
        db.query("SELECT storyLevel, readingDateIso FROM reading_sessions").use { cursor ->
            assertEquals(2, cursor.columnCount)
        }
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='balloon_sessions'").use { cursor ->
            assertTrue(cursor.moveToFirst())
        }
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='custom_stories'").use { cursor ->
            assertTrue(cursor.moveToFirst())
        }
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='word_practice_items'").use { cursor ->
            assertTrue(cursor.moveToFirst())
        }
        db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='balloon_word_bank'").use { cursor ->
            assertTrue(cursor.moveToFirst())
        }
        db.query("PRAGMA index_list('balloon_word_bank')").use { cursor ->
            assertTrue(cursor.count >= 2)
        }
        db.query("SELECT readingLevel FROM student_profiles").use { cursor ->
            assertEquals(1, cursor.columnCount)
        }
        helper.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun room_opens_and_runs_registered_migrations_from_version_1_to_7() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "room_upgrade_test_${UUID.randomUUID()}.db"
        val factory = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory()
        val legacyHelper = factory.create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(
                    object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE student_profiles (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    name TEXT NOT NULL,
                                    avatarEmoji TEXT NOT NULL,
                                    age INTEGER NOT NULL,
                                    totalPoints INTEGER NOT NULL,
                                    totalStars INTEGER NOT NULL,
                                    bestWpm INTEGER NOT NULL,
                                    createdAt INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL(
                                """
                                CREATE TABLE reading_sessions (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    studentId INTEGER NOT NULL,
                                    storyId INTEGER NOT NULL,
                                    storyTitle TEXT NOT NULL,
                                    durationModeSeconds INTEGER NOT NULL,
                                    elapsedSeconds INTEGER NOT NULL,
                                    totalWords INTEGER NOT NULL,
                                    correctWords INTEGER NOT NULL,
                                    wrongWords INTEGER NOT NULL,
                                    wpm INTEGER NOT NULL,
                                    accuracyPercent INTEGER NOT NULL,
                                    pointsEarned INTEGER NOT NULL,
                                    starsEarned INTEGER NOT NULL,
                                    improvedOverPrevious INTEGER NOT NULL,
                                    recordingPath TEXT,
                                    timestamp INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL("CREATE INDEX index_reading_sessions_studentId ON reading_sessions(studentId)")
                            db.execSQL("CREATE INDEX index_reading_sessions_storyId ON reading_sessions(storyId)")
                            db.execSQL(
                                """
                                CREATE TABLE word_error_logs (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    sessionId INTEGER NOT NULL,
                                    studentId INTEGER NOT NULL,
                                    storyId INTEGER NOT NULL,
                                    wordIndex INTEGER NOT NULL,
                                    vocalizedWord TEXT NOT NULL,
                                    errorCategory TEXT NOT NULL,
                                    timestamp INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL("CREATE INDEX index_word_error_logs_studentId ON word_error_logs(studentId)")
                            db.execSQL("CREATE INDEX index_word_error_logs_sessionId ON word_error_logs(sessionId)")
                            db.execSQL(
                                """
                                CREATE TABLE unlocked_badges (
                                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    studentId INTEGER NOT NULL,
                                    badgeId TEXT NOT NULL,
                                    unlockedAt INTEGER NOT NULL
                                )
                                """.trimIndent(),
                            )
                            db.execSQL("CREATE UNIQUE INDEX index_unlocked_badges_studentId_badgeId ON unlocked_badges(studentId, badgeId)")
                        }

                        override fun onUpgrade(
                            db: androidx.sqlite.db.SupportSQLiteDatabase,
                            oldVersion: Int,
                            newVersion: Int,
                        ) = Unit
                    },
                )
                .build(),
        )
        val legacyDb = legacyHelper.writableDatabase
        legacyDb.execSQL(
            "INSERT INTO student_profiles (id, name, avatarEmoji, age, totalPoints, totalStars, bestWpm, createdAt) VALUES (1, 'قَارِئٌ قَدِيمٌ', '📘', 9, 25, 2, 12, 1)",
        )
        legacyDb.execSQL(
            "INSERT INTO reading_sessions (id, studentId, storyId, storyTitle, durationModeSeconds, elapsedSeconds, totalWords, correctWords, wrongWords, wpm, accuracyPercent, pointsEarned, starsEarned, improvedOverPrevious, recordingPath, timestamp) VALUES (1, 1, 1, 'قِصَّةٌ قَدِيمَةٌ', 60, 60, 10, 9, 1, 9, 90, 25, 2, 0, NULL, 1)",
        )
        legacyHelper.close()

        // Opening through Room (not calling Migration.migrate manually) exercises the
        // registered migration chain and Room's final-schema validation.
        val upgraded = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4,
                AppDatabase.MIGRATION_4_5,
                AppDatabase.MIGRATION_5_6,
                AppDatabase.MIGRATION_6_7,
            )
            .build()
        try {
            val db = upgraded.openHelper.writableDatabase
            db.query("PRAGMA user_version").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(7, cursor.getInt(0))
            }
            db.query("SELECT name, totalPoints FROM student_profiles WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("قَارِئٌ قَدِيمٌ", cursor.getString(0))
                assertEquals(25, cursor.getInt(1))
            }
            db.query("SELECT storyTitle, storyLevel, readingDateIso FROM reading_sessions WHERE id = 1").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("قِصَّةٌ قَدِيمَةٌ", cursor.getString(0))
                assertEquals(1, cursor.getInt(1))
                assertEquals("", cursor.getString(2))
            }
        } finally {
            upgraded.close()
            context.deleteDatabase(dbName)
        }
    }

}
