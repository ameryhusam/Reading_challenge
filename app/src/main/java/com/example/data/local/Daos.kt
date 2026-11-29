package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class CategoryErrorCount(
    val errorCategory: String,
    val count: Int,
)

@Dao
interface StudentDao {
    @Query("SELECT * FROM student_profiles ORDER BY createdAt ASC")
    fun observeAllStudents(): Flow<List<StudentProfileEntity>>

    @Query("SELECT * FROM student_profiles WHERE id = :studentId")
    fun observeStudentById(studentId: Long): Flow<StudentProfileEntity?>

    @Query("SELECT * FROM student_profiles WHERE id = :studentId")
    suspend fun getStudentById(studentId: Long): StudentProfileEntity?

    @Query("SELECT * FROM student_profiles ORDER BY createdAt ASC LIMIT 1")
    suspend fun getFirstStudent(): StudentProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudent(student: StudentProfileEntity): Long

    @Update
    suspend fun updateStudent(student: StudentProfileEntity)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM reading_sessions WHERE studentId = :studentId ORDER BY timestamp DESC")
    fun observeSessionsForStudent(studentId: Long): Flow<List<ReadingSessionEntity>>

    @Query("SELECT * FROM reading_sessions WHERE id = :sessionId")
    suspend fun getSessionById(sessionId: Long): ReadingSessionEntity?

    @Query("SELECT * FROM reading_sessions WHERE studentId = :studentId")
    suspend fun getSessionsForStudent(studentId: Long): List<ReadingSessionEntity>

    @Query("SELECT * FROM reading_sessions WHERE studentId = :studentId AND storyId = :storyId ORDER BY timestamp DESC")
    suspend fun getSessionsForStory(studentId: Long, storyId: Int): List<ReadingSessionEntity>

    @Query("SELECT COUNT(*) FROM reading_sessions WHERE studentId = :studentId")
    suspend fun getSessionCount(studentId: Long): Int

    @Query("SELECT MAX(wpm) FROM reading_sessions WHERE studentId = :studentId")
    suspend fun getBestWpm(studentId: Long): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ReadingSessionEntity): Long

    @Update
    suspend fun updateSession(session: ReadingSessionEntity)
}

@Dao
interface WordErrorDao {
    @Query("SELECT errorCategory, COUNT(*) as count FROM word_error_logs WHERE studentId = :studentId GROUP BY errorCategory")
    fun observeErrorBreakdown(studentId: Long): Flow<List<CategoryErrorCount>>

    @Query("SELECT * FROM word_error_logs WHERE studentId = :studentId ORDER BY timestamp DESC LIMIT 30")
    fun observeRecentErrors(studentId: Long): Flow<List<WordErrorLogEntity>>

    @Query("DELETE FROM word_error_logs WHERE sessionId = :sessionId")
    suspend fun deleteErrorsForSession(sessionId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(errors: List<WordErrorLogEntity>)
}

@Dao
interface BadgeDao {
    @Query("SELECT * FROM unlocked_badges WHERE studentId = :studentId ORDER BY unlockedAt DESC")
    fun observeBadgesForStudent(studentId: Long): Flow<List<UnlockedBadgeEntity>>

    @Query("SELECT badgeId FROM unlocked_badges WHERE studentId = :studentId")
    suspend fun getUnlockedBadgeIds(studentId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBadges(badges: List<UnlockedBadgeEntity>)
}

@Dao
interface BalloonSessionDao {
    @Query("SELECT * FROM balloon_sessions WHERE studentId = :studentId ORDER BY timestamp DESC")
    fun observeBalloonSessions(studentId: Long): Flow<List<BalloonSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalloonSession(session: BalloonSessionEntity): Long
}


@Dao
interface CustomStoryDao {
    @Query("SELECT * FROM custom_stories ORDER BY createdAt ASC, id ASC")
    fun observeAllCustomStories(): Flow<List<CustomStoryEntity>>

    @Query("SELECT * FROM custom_stories WHERE id = :storyId")
    suspend fun getCustomStoryById(storyId: Long): CustomStoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomStory(story: CustomStoryEntity): Long

    @Update
    suspend fun updateCustomStory(story: CustomStoryEntity)

    @Query("DELETE FROM custom_stories WHERE id = :storyId")
    suspend fun deleteCustomStory(storyId: Long)
}


@Dao
interface WordPracticeDao {
    @Query("SELECT * FROM word_practice_items WHERE studentId = :studentId ORDER BY mastered ASC, missCount DESC, lastMissedAt DESC")
    fun observeForStudent(studentId: Long): Flow<List<WordPracticeEntity>>
    @Query("SELECT * FROM word_practice_items WHERE studentId = :studentId ORDER BY mastered ASC, missCount DESC, lastMissedAt DESC")
    suspend fun getForStudent(studentId: Long): List<WordPracticeEntity>

    @Query("SELECT * FROM word_practice_items WHERE studentId = :studentId AND normalizedWord = :normalizedWord LIMIT 1")
    suspend fun find(studentId: Long, normalizedWord: String): WordPracticeEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: WordPracticeEntity): Long

    @Update
    suspend fun update(item: WordPracticeEntity)
}


@Dao
interface BalloonWordDao {
    @Query("SELECT * FROM balloon_word_bank ORDER BY difficulty ASC, vocalizedWord COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<BalloonWordEntity>>

    @Query("SELECT * FROM balloon_word_bank WHERE enabled = 1 ORDER BY difficulty ASC")
    suspend fun getEnabled(): List<BalloonWordEntity>

    @Query("SELECT * FROM balloon_word_bank WHERE normalizedWord = :normalized LIMIT 1")
    suspend fun findByNormalized(normalized: String): BalloonWordEntity?

    @Query("SELECT * FROM balloon_word_bank WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): BalloonWordEntity?

    @Query("SELECT COUNT(*) FROM balloon_word_bank WHERE enabled = 1")
    suspend fun countEnabled(): Int

    @Query("SELECT COUNT(*) FROM balloon_word_bank")
    suspend fun countAll(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: BalloonWordEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaults(items: List<BalloonWordEntity>): List<Long>

    @Update
    suspend fun update(item: BalloonWordEntity)

    @Query("DELETE FROM balloon_word_bank WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE balloon_word_bank SET enabled = :enabled, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long = System.currentTimeMillis())
}
