package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "student_profiles")
data class StudentProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarEmoji: String,
    val age: Int,
    val totalPoints: Int = 0,
    val totalStars: Int = 0,
    val bestWpm: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'BEGINNER'") val readingLevel: String = "BEGINNER",
)

@Entity(
    tableName = "reading_sessions",
    indices = [Index(value = ["studentId"]), Index(value = ["storyId"])],
)
data class ReadingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val storyId: Int,
    val storyTitle: String,
    val durationModeSeconds: Int,
    val elapsedSeconds: Int,
    val totalWords: Int,
    val correctWords: Int,
    val wrongWords: Int,
    val wpm: Int,
    val accuracyPercent: Int,
    val pointsEarned: Int,
    val starsEarned: Int,
    val improvedOverPrevious: Boolean,
    val recordingPath: String? = null,
    val storyLevel: Int = 1,
    val readingDateIso: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "word_error_logs",
    indices = [Index(value = ["studentId"]), Index(value = ["sessionId"])],
)
data class WordErrorLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val studentId: Long,
    val storyId: Int,
    val wordIndex: Int,
    val vocalizedWord: String,
    val errorCategory: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "unlocked_badges",
    indices = [Index(value = ["studentId", "badgeId"], unique = true)],
)
data class UnlockedBadgeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val badgeId: String,
    val unlockedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "balloon_sessions",
    indices = [Index(value = ["studentId"])],
)
data class BalloonSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val categoryName: String,
    val speedName: String,
    val durationSeconds: Int,
    val elapsedSeconds: Int,
    val poppedWordsCount: Int,
    val missedWordsCount: Int,
    val wordsPerMinute: Int,
    val pointsEarned: Int,
    val sessionDateIso: String = "",
    val timestamp: Long = System.currentTimeMillis(),
)


@Entity(tableName = "custom_stories")
data class CustomStoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val emoji: String = "📖",
    val difficulty: String,
    val focus: String,
    val moral: String = "",
    val vocalizedText: String,
    val createdAt: Long = System.currentTimeMillis(),
)


@Entity(
    tableName = "word_practice_items",
    indices = [Index(value = ["studentId", "normalizedWord"], unique = true), Index(value = ["studentId", "mastered", "missCount"])],
)
data class WordPracticeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val studentId: Long,
    val normalizedWord: String,
    val vocalizedWord: String,
    val missCount: Int = 1,
    val consecutiveCorrect: Int = 0,
    val mastered: Boolean = false,
    val firstSeenAt: Long = System.currentTimeMillis(),
    val lastMissedAt: Long = System.currentTimeMillis(),
    val lastPracticedAt: Long = 0L,
)


@Entity(
    tableName = "balloon_word_bank",
    indices = [Index(value = ["normalizedWord"], unique = true), Index(value = ["enabled", "category", "difficulty"])],
)
data class BalloonWordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vocalizedWord: String,
    val normalizedWord: String,
    val category: String,
    val difficulty: String,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
