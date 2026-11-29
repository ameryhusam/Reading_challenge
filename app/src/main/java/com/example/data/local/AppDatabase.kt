package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StudentProfileEntity::class,
        ReadingSessionEntity::class,
        WordErrorLogEntity::class,
        UnlockedBadgeEntity::class,
        BalloonSessionEntity::class,
        CustomStoryEntity::class,
        WordPracticeEntity::class,
        BalloonWordEntity::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun sessionDao(): SessionDao
    abstract fun wordErrorDao(): WordErrorDao
    abstract fun badgeDao(): BadgeDao
    abstract fun balloonSessionDao(): BalloonSessionDao
    abstract fun customStoryDao(): CustomStoryDao
    abstract fun wordPracticeDao(): WordPracticeDao
    abstract fun balloonWordDao(): BalloonWordDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reading_sessions ADD COLUMN storyLevel INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE reading_sessions ADD COLUMN readingDateIso TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS balloon_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        studentId INTEGER NOT NULL,
                        categoryName TEXT NOT NULL,
                        speedName TEXT NOT NULL,
                        durationSeconds INTEGER NOT NULL,
                        elapsedSeconds INTEGER NOT NULL,
                        poppedWordsCount INTEGER NOT NULL,
                        missedWordsCount INTEGER NOT NULL,
                        wordsPerMinute INTEGER NOT NULL,
                        pointsEarned INTEGER NOT NULL,
                        sessionDateIso TEXT NOT NULL,
                        timestamp INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_balloon_sessions_studentId ON balloon_sessions(studentId)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE student_profiles ADD COLUMN readingLevel TEXT NOT NULL DEFAULT 'BEGINNER'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_stories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        emoji TEXT NOT NULL,
                        difficulty TEXT NOT NULL,
                        focus TEXT NOT NULL,
                        moral TEXT NOT NULL,
                        vocalizedText TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS word_practice_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        studentId INTEGER NOT NULL,
                        normalizedWord TEXT NOT NULL,
                        vocalizedWord TEXT NOT NULL,
                        missCount INTEGER NOT NULL,
                        consecutiveCorrect INTEGER NOT NULL,
                        mastered INTEGER NOT NULL,
                        firstSeenAt INTEGER NOT NULL,
                        lastMissedAt INTEGER NOT NULL,
                        lastPracticedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_word_practice_items_studentId_normalizedWord ON word_practice_items(studentId, normalizedWord)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_word_practice_items_studentId_mastered_missCount ON word_practice_items(studentId, mastered, missCount)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS balloon_word_bank (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        vocalizedWord TEXT NOT NULL,
                        normalizedWord TEXT NOT NULL,
                        category TEXT NOT NULL,
                        difficulty TEXT NOT NULL,
                        enabled INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_balloon_word_bank_normalizedWord ON balloon_word_bank(normalizedWord)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_balloon_word_bank_enabled_category_difficulty ON balloon_word_bank(enabled, category, difficulty)")
            }
        }

        // Rebuild stored normalized words using the stricter Arabic orthographic rules.
        // This preserves distinct final letters (ة/ه and ى/ي) in existing learner data.
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("word_practice_items", "balloon_word_bank").forEach { table ->
                    val updates = mutableListOf<Pair<Long, String>>()
                    db.query("SELECT id, vocalizedWord FROM $table").use { cursor ->
                        while (cursor.moveToNext()) {
                            updates.add(
                                cursor.getLong(0) to
                                    com.example.domain.arabic.ArabicTextAnalyzer.normalizeWord(cursor.getString(1)),
                            )
                        }
                    }
                    updates.forEach { (id, normalized) ->
                        db.execSQL(
                            "UPDATE $table SET normalizedWord = ? WHERE id = ?",
                            arrayOf<Any>(normalized, id),
                        )
                    }
                }
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tahaddi_alqiraah_db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
