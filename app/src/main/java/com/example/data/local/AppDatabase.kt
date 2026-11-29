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
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentDao(): StudentDao
    abstract fun sessionDao(): SessionDao
    abstract fun wordErrorDao(): WordErrorDao
    abstract fun badgeDao(): BadgeDao
    abstract fun balloonSessionDao(): BalloonSessionDao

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

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tahaddi_alqiraah_db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
