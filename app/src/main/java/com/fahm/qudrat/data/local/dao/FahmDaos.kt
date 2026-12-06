package com.fahm.qudrat.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fahm.qudrat.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CurriculumDao {
    @Query("SELECT * FROM subjects")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM topics WHERE subjectId = :subjectId ORDER BY orderIndex ASC")
    fun observeTopicsBySubject(subjectId: String): Flow<List<TopicEntity>>

    @Query("SELECT * FROM topics ORDER BY orderIndex ASC")
    fun observeAllTopics(): Flow<List<TopicEntity>>

    @Query("SELECT * FROM lessons WHERE topicId = :topicId LIMIT 1")
    suspend fun getLessonForTopic(topicId: String): LessonEntity?

    @Query("SELECT * FROM questions WHERE topicId = :topicId AND status = 'PUBLISHED'")
    suspend fun getPublishedQuestionsForTopic(topicId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE status = 'PUBLISHED'")
    fun observeAllPublishedQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM answer_options WHERE questionId = :questionId")
    suspend fun getOptionsForQuestion(questionId: String): List<AnswerOptionEntity>

    @Query("SELECT * FROM solution_steps WHERE questionId = :questionId ORDER BY stepNumber ASC")
    suspend fun getStepsForQuestion(questionId: String): List<SolutionStepEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(items: List<SubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTopics(items: List<TopicEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(items: List<LessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(items: List<QuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOptions(items: List<AnswerOptionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSolutionSteps(items: List<SolutionStepEntity>)

    @Query("SELECT COUNT(*) FROM topics")
    suspend fun topicCount(): Int

    @Query("SELECT COUNT(*) FROM questions")
    suspend fun questionCount(): Int
}

@Dao
interface ProgressDao {
    @Query("SELECT * FROM user_profiles WHERE id = 'local_student' LIMIT 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: UserAttemptEntity)

    @Query("SELECT * FROM user_attempts ORDER BY timestampIso DESC")
    fun observeAttempts(): Flow<List<UserAttemptEntity>>

    @Query("SELECT * FROM user_attempts WHERE topicId = :topicId ORDER BY timestampIso ASC")
    suspend fun getAttemptsForTopic(topicId: String): List<UserAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistake(mistake: MistakeEntity)

    @Query("SELECT * FROM mistakes ORDER BY createdAtIso DESC")
    fun observeMistakes(): Flow<List<MistakeEntity>>

    @Query("UPDATE mistakes SET understood = :understood WHERE id = :mistakeId")
    suspend fun setMistakeUnderstood(mistakeId: String, understood: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE questionId = :questionId")
    suspend fun deleteBookmark(questionId: String)

    @Query("SELECT * FROM bookmarks ORDER BY savedAtIso DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMastery(record: MasteryRecordEntity)

    @Query("SELECT * FROM mastery_records")
    fun observeMasteryRecords(): Flow<List<MasteryRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySession(session: StudySessionEntity)

    @Query("SELECT * FROM study_sessions ORDER BY completedAtIso DESC")
    fun observeStudySessions(): Flow<List<StudySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyGoal(goal: DailyGoalEntity)

    @Query("SELECT * FROM daily_goals WHERE dateKey = :dateKey LIMIT 1")
    fun observeDailyGoal(dateKey: String): Flow<DailyGoalEntity?>

    @Query("DELETE FROM user_attempts")
    suspend fun clearAttempts()

    @Query("DELETE FROM mistakes")
    suspend fun clearMistakes()

    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    @Query("DELETE FROM mastery_records")
    suspend fun clearMastery()

    @Query("DELETE FROM study_sessions")
    suspend fun clearSessions()

    @Query("DELETE FROM daily_goals")
    suspend fun clearDailyGoals()
}
