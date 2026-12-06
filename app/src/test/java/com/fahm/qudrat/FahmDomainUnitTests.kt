package com.fahm.qudrat

import com.fahm.qudrat.data.local.SeedCurriculumData
import com.fahm.qudrat.data.local.entity.UserAttemptEntity
import com.fahm.qudrat.domain.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class FahmDomainUnitTests {

    @Test
    fun curriculumContainsAll15QuantAnd6VerbalTopics() {
        val quant = SeedCurriculumData.topics.filter { it.subjectId == "QUANTITATIVE" }
        val verbal = SeedCurriculumData.topics.filter { it.subjectId == "VERBAL" }
        assertEquals(15, quant.size)
        assertEquals(6, verbal.size)
    }

    @Test
    fun deterministicMathVerifierValidatesSeededQuestions() {
        val fracQ = SeedCurriculumData.questions.first { it.id == "qq_frac_1" }
        val opts = SeedCurriculumData.options.filter { it.questionId == fracQ.id }
        val result = DeterministicMathVerifier.verify(
            fracQ,
            opts,
            mapOf("a" to 1.0, "b" to 2.0, "c" to 1.0, "d" to 4.0)
        )
        assertTrue(result.valid)
        assertEquals(0.75, result.computedValue!!, 0.001)
    }

    @Test
    fun masteryRequiresThreeDistinctCorrectAndHighAccuracy() {
        val now = Instant.now()
        val twoAttempts = listOf(
            UserAttemptEntity("1", "q1", "q_fractions", "QUANTITATIVE", "EASY", "o2", true, 10, true, null, null, now.toString()),
            UserAttemptEntity("2", "q2", "q_fractions", "QUANTITATIVE", "MEDIUM", "o2", true, 12, true, null, null, now.toString())
        )
        assertFalse(AdaptiveLearningEngine.computeMastery("q_fractions", twoAttempts, now).isMastered)

        val threeAttempts = twoAttempts + UserAttemptEntity("3", "q3", "q_fractions", "QUANTITATIVE", "HARD", "o2", true, 14, true, null, null, now.toString())
        val mastered = AdaptiveLearningEngine.computeMastery("q_fractions", threeAttempts, now)
        assertTrue(mastered.isMastered)
        assertEquals(7, mastered.intervalDays)
    }

    @Test
    fun firstStepCoachDiagnosesArabicReasoning() {
        val result = FirstStepCoachEngine.evaluate(
            selectedDiagnosis = null,
            freeTextReasoning = "نقوم بتوحيد المقامين أولاً",
            expectedKeywords = listOf("توحيد", "مقام"),
            hints = listOf("تلميح ١"),
            attemptNumber = 1
        )
        assertEquals(FirstStepDiagnosis.CORRECT_OPTIMAL, result.diagnosis)
        assertTrue(result.isPassing)
    }

    @Test
    fun defaultUserSettingsKeepOfflineAndFirstRunSetupDefaultsSafe() {
        val defaults = com.fahm.qudrat.data.local.UserSettings()
        assertFalse(defaults.adminSetupDismissed)
        assertEquals(10, defaults.dailyGoalQuestions)
        assertTrue(defaults.darkMode)
    }
}
