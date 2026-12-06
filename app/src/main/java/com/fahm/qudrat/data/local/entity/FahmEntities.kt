package com.fahm.qudrat.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String = "local_student",
    val nickname: String = "",
    val focusArea: String = "BOTH", // QUANTITATIVE | VERBAL | BOTH
    val dailyGoalQuestions: Int = 10,
    val dailyGoalMinutes: Int = 20,
    val onboardingCompleted: Boolean = false,
    val createdAtIso: String
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey val id: String, // QUANTITATIVE | VERBAL
    val titleAr: String,
    val subtitleAr: String,
    val descriptionAr: String
)

@Entity(tableName = "topics")
data class TopicEntity(
    @PrimaryKey val id: String,
    val subjectId: String,
    val orderIndex: Int,
    val titleAr: String,
    val shortDescAr: String,
    val estimatedMinutes: Int
)

@Entity(tableName = "lessons")
data class LessonEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val titleAr: String,
    val simpleExplanationAr: String,
    val formulasJson: String,
    val workedExamplesJson: String,
    val commonMistakesJson: String
)

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val topicId: String,
    val subjectId: String,
    val difficulty: String, // EASY | MEDIUM | HARD
    val promptAr: String,
    val correctOptionId: String,
    val explanationAr: String,
    val conceptTagAr: String,
    val firstStepPromptAr: String?,
    val firstStepOptionsJson: String?,
    val firstStepHintsJson: String?,
    val verificationKind: String?,
    val verificationParamsJson: String?,
    val expectedNumericAnswer: Double?,
    val status: String = "PUBLISHED" // PUBLISHED | DRAFT
)

@Entity(
    tableName = "answer_options",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("questionId")]
)
data class AnswerOptionEntity(
    @PrimaryKey val id: String,
    val questionId: String,
    val optionKey: String, // o1..o4
    val textAr: String,
    val numericValue: Double?
)

@Entity(
    tableName = "solution_steps",
    foreignKeys = [
        ForeignKey(
            entity = QuestionEntity::class,
            parentColumns = ["id"],
            childColumns = ["questionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("questionId")]
)
data class SolutionStepEntity(
    @PrimaryKey val id: String,
    val questionId: String,
    val stepNumber: Int,
    val titleAr: String,
    val detailAr: String
)

@Entity(tableName = "user_attempts")
data class UserAttemptEntity(
    @PrimaryKey val id: String,
    val questionId: String,
    val topicId: String,
    val subjectId: String,
    val difficulty: String,
    val selectedOptionId: String,
    val isCorrect: Boolean,
    val timeSpentSec: Int,
    val usedFirstStepCoach: Boolean,
    val firstStepDiagnosis: String?,
    val errorCategory: String?,
    val timestampIso: String
)

@Entity(tableName = "mistakes")
data class MistakeEntity(
    @PrimaryKey val id: String,
    val questionId: String,
    val topicId: String,
    val subjectId: String,
    val questionPromptAr: String,
    val studentAnswerAr: String,
    val correctAnswerAr: String,
    val explanationAr: String,
    val errorCategory: String,
    val createdAtIso: String,
    val understood: Boolean = false,
    val retryCount: Int = 0
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val questionId: String,
    val topicId: String,
    val savedAtIso: String
)

@Entity(tableName = "mastery_records")
data class MasteryRecordEntity(
    @PrimaryKey val topicId: String,
    val accuracy: Int,
    val totalAttempts: Int,
    val distinctQuestionsCorrect: Int,
    val isMastered: Boolean,
    val intervalDays: Int, // 1, 3, or 7
    val nextReviewAtIso: String,
    val lastPracticedAtIso: String
)

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val mode: String,
    val topicId: String?,
    val questionsCount: Int,
    val correctCount: Int,
    val durationSec: Int,
    val completedAtIso: String
)

@Entity(tableName = "daily_goals")
data class DailyGoalEntity(
    @PrimaryKey val dateKey: String,
    val targetQuestions: Int,
    val completedQuestions: Int,
    val targetMinutes: Int,
    val completedMinutes: Int
)
