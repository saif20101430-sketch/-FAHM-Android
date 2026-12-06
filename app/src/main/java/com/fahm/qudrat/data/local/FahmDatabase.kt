package com.fahm.qudrat.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.fahm.qudrat.data.local.dao.CurriculumDao
import com.fahm.qudrat.data.local.dao.ProgressDao
import com.fahm.qudrat.data.local.entity.*

@Database(
    entities = [
        UserProfileEntity::class,
        SubjectEntity::class,
        TopicEntity::class,
        LessonEntity::class,
        QuestionEntity::class,
        AnswerOptionEntity::class,
        SolutionStepEntity::class,
        UserAttemptEntity::class,
        MistakeEntity::class,
        BookmarkEntity::class,
        MasteryRecordEntity::class,
        StudySessionEntity::class,
        DailyGoalEntity::class,
    ],
    version = 1,
    exportSchema = false
)
abstract class FahmDatabase : RoomDatabase() {
    abstract fun curriculumDao(): CurriculumDao
    abstract fun progressDao(): ProgressDao

    companion object {
        @Volatile
        private var INSTANCE: FahmDatabase? = null

        fun getInstance(context: Context): FahmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FahmDatabase::class.java,
                    "fahm_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
