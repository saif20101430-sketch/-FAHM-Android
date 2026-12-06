package com.fahm.qudrat.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fahm.qudrat.data.local.FahmDatabase
import com.fahm.qudrat.data.local.SeedCurriculumData
import com.fahm.qudrat.data.local.SettingsDataStore
import com.fahm.qudrat.data.local.UserSettings
import com.fahm.qudrat.data.local.entity.*
import com.fahm.qudrat.data.remote.AdminCmsSummary
import com.fahm.qudrat.data.remote.AdminStatusResult
import com.fahm.qudrat.data.remote.FahmApiClient
import com.fahm.qudrat.data.remote.TutorMessage
import com.fahm.qudrat.data.remote.TutorResponse
import com.fahm.qudrat.domain.engine.AdaptiveLearningEngine
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate

class FahmViewModel(application: Application) : AndroidViewModel(application) {
    private val db = FahmDatabase.getInstance(application)
    private val curriculumDao = db.curriculumDao()
    private val progressDao = db.progressDao()
    val settingsStore = SettingsDataStore(application)
    private val apiClient = FahmApiClient()

    val settings: StateFlow<UserSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val profile: StateFlow<UserProfileEntity?> = progressDao.observeProfile()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val topics: StateFlow<List<TopicEntity>> = curriculumDao.observeAllTopics()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val publishedQuestions: StateFlow<List<QuestionEntity>> = curriculumDao.observeAllPublishedQuestions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val attempts: StateFlow<List<UserAttemptEntity>> = progressDao.observeAttempts()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val mistakes: StateFlow<List<MistakeEntity>> = progressDao.observeMistakes()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bookmarks: StateFlow<List<BookmarkEntity>> = progressDao.observeBookmarks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val masteryRecords: StateFlow<List<MasteryRecordEntity>> = progressDao.observeMasteryRecords()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val dailyGoal: StateFlow<DailyGoalEntity?> = progressDao.observeDailyGoal(LocalDate.now().toString())
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val studySessions: StateFlow<List<StudySessionEntity>> = progressDao.observeStudySessions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _tutorMessages = MutableStateFlow(
        listOf(TutorMessage(false, "أهلاً بك في المعلم الذكي لمنصة فَهْم. اسألني وسأرشدك خطوة بخطوة."))
    )
    val tutorMessages: StateFlow<List<TutorMessage>> = _tutorMessages.asStateFlow()

    private val _tutorLoading = MutableStateFlow(false)
    val tutorLoading: StateFlow<Boolean> = _tutorLoading.asStateFlow()

    private val _tutorError = MutableStateFlow<String?>(null)
    val tutorError: StateFlow<String?> = _tutorError.asStateFlow()

    // Admin state — token stored strictly in ViewModel memory (never in DataStore)
    private val _showFirstRunAdminSetup = MutableStateFlow(false)
    val showFirstRunAdminSetup: StateFlow<Boolean> = _showFirstRunAdminSetup.asStateFlow()

    private val _adminStatus = MutableStateFlow(
        AdminStatusResult(reachable = false, hasConfiguredAdmin = false, usingEnvOverride = false)
    )
    val adminStatus: StateFlow<AdminStatusResult> = _adminStatus.asStateFlow()

    private val _adminToken = MutableStateFlow<String?>(null)
    val adminToken: StateFlow<String?> = _adminToken.asStateFlow()

    private val _adminBusy = MutableStateFlow(false)
    val adminBusy: StateFlow<Boolean> = _adminBusy.asStateFlow()

    private val _adminFeedback = MutableStateFlow<String?>(null)
    val adminFeedback: StateFlow<String?> = _adminFeedback.asStateFlow()

    private val _adminCms = MutableStateFlow<AdminCmsSummary?>(null)
    val adminCms: StateFlow<AdminCmsSummary?> = _adminCms.asStateFlow()

    init {
        viewModelScope.launch {
            if (curriculumDao.topicCount() == 0 || curriculumDao.questionCount() < 10) {
                val bundle = SeedCurriculumData.loadBundle(getApplication())
                curriculumDao.insertSubjects(bundle.subjects)
                curriculumDao.insertTopics(bundle.topics)
                curriculumDao.insertLessons(bundle.lessons)
                curriculumDao.insertQuestions(bundle.questions)
                curriculumDao.insertOptions(bundle.options)
                curriculumDao.insertSolutionSteps(bundle.steps)
            }
        }
        viewModelScope.launch {
            val savedSettings = settingsStore.settingsFlow.first()
            val status = apiClient.checkAdminStatus()
            _adminStatus.value = status
            if (!savedSettings.adminSetupDismissed && status.reachable && !status.hasConfiguredAdmin) {
                _showFirstRunAdminSetup.value = true
            }
        }
    }

    fun refreshAdminStatus() {
        viewModelScope.launch {
            _adminStatus.value = apiClient.checkAdminStatus()
        }
    }

    fun skipFirstRunAdminSetup() {
        viewModelScope.launch {
            settingsStore.setAdminSetupDismissed(true)
            _showFirstRunAdminSetup.value = false
        }
    }

    fun claimAdminPasscode(passcode: String, onSuccess: () -> Unit = {}) {
        val trimmed = passcode.trim()
        if (trimmed.length < 8) {
            _adminFeedback.value = "يجب أن لا يقل رمز الإدارة عن ٨ أحرف أو أرقام."
            return
        }
        viewModelScope.launch {
            _adminBusy.value = true
            _adminFeedback.value = null
            val res = apiClient.claimAdminPasscode(trimmed)
            if (res.ok && res.token != null) {
                _adminToken.value = res.token
                _adminStatus.value = _adminStatus.value.copy(reachable = true, hasConfiguredAdmin = true)
                settingsStore.setAdminSetupDismissed(true)
                _showFirstRunAdminSetup.value = false
                _adminCms.value = apiClient.fetchAdminCms(res.token)
                onSuccess()
            } else {
                _adminFeedback.value = res.messageAr ?: "تعذر حفظ رمز الإدارة."
            }
            _adminBusy.value = false
        }
    }

    fun loginAdmin(passcode: String) {
        val trimmed = passcode.trim()
        if (trimmed.isEmpty()) {
            _adminFeedback.value = "أدخل رمز الإدارة."
            return
        }
        viewModelScope.launch {
            _adminBusy.value = true
            _adminFeedback.value = null
            val res = apiClient.loginAdmin(trimmed)
            if (res.ok && res.token != null) {
                _adminToken.value = res.token
                _adminCms.value = apiClient.fetchAdminCms(res.token)
            } else {
                _adminFeedback.value = res.messageAr ?: "رمز الإدارة غير صحيح."
            }
            _adminBusy.value = false
        }
    }

    fun logoutAdmin() {
        val tok = _adminToken.value
        _adminToken.value = null
        _adminCms.value = null
        if (tok != null) {
            viewModelScope.launch { apiClient.logoutAdmin(tok) }
        }
    }

    fun createAdminTopic(subjectId: String, titleAr: String, shortDescAr: String) {
        val tok = _adminToken.value ?: return
        if (titleAr.isBlank()) {
            _adminFeedback.value = "أدخل عنوان الموضوع أولاً."
            return
        }
        viewModelScope.launch {
            _adminBusy.value = true
            val res = apiClient.createAdminTopic(tok, subjectId, titleAr.trim(), shortDescAr.trim())
            _adminFeedback.value = res.messageAr
            if (res.ok) {
                curriculumDao.insertTopics(
                    listOf(
                        TopicEntity(
                            id = "custom_topic_${System.currentTimeMillis()}",
                            subjectId = subjectId,
                            orderIndex = 99,
                            titleAr = titleAr.trim(),
                            shortDescAr = shortDescAr.trim().ifBlank { "موضوع مضاف من لوحة الإدارة" },
                            estimatedMinutes = 15
                        )
                    )
                )
                _adminCms.value = apiClient.fetchAdminCms(tok)
            }
            _adminBusy.value = false
        }
    }

    fun toggleAdminQuestionPublish(questionId: String, publish: Boolean) {
        val tok = _adminToken.value ?: return
        viewModelScope.launch {
            _adminBusy.value = true
            val res = apiClient.togglePublishQuestion(tok, questionId, publish)
            _adminFeedback.value = res.messageAr
            _adminCms.value = apiClient.fetchAdminCms(tok)
            _adminBusy.value = false
        }
    }

    fun clearAdminFeedback() {
        _adminFeedback.value = null
    }

    fun completeOnboarding(nickname: String, focusArea: String, dailyGoalQuestions: Int) {
        viewModelScope.launch {
            settingsStore.setDailyGoalQuestions(dailyGoalQuestions)
            progressDao.upsertProfile(
                UserProfileEntity(
                    id = "local_student",
                    nickname = nickname.trim(),
                    focusArea = focusArea,
                    dailyGoalQuestions = dailyGoalQuestions,
                    dailyGoalMinutes = dailyGoalQuestions * 2,
                    onboardingCompleted = true,
                    createdAtIso = Instant.now().toString()
                )
            )
        }
    }

    suspend fun getLessonForTopic(topicId: String): LessonEntity? =
        curriculumDao.getLessonForTopic(topicId)

    suspend fun getOptionsForQuestion(questionId: String): List<AnswerOptionEntity> =
        curriculumDao.getOptionsForQuestion(questionId)

    suspend fun getStepsForQuestion(questionId: String): List<SolutionStepEntity> =
        curriculumDao.getStepsForQuestion(questionId)

    fun recordAttempt(
        question: QuestionEntity,
        selectedOptionId: String,
        selectedAnswerText: String,
        correctAnswerText: String,
        timeSpentSec: Int,
        usedFirstStep: Boolean
    ) {
        viewModelScope.launch {
            val nowIso = Instant.now().toString()
            val isCorrect = selectedOptionId == question.correctOptionId
            progressDao.insertAttempt(
                UserAttemptEntity(
                    id = "att_${System.currentTimeMillis()}",
                    questionId = question.id,
                    topicId = question.topicId,
                    subjectId = question.subjectId,
                    difficulty = question.difficulty,
                    selectedOptionId = selectedOptionId,
                    isCorrect = isCorrect,
                    timeSpentSec = timeSpentSec,
                    usedFirstStepCoach = usedFirstStep,
                    firstStepDiagnosis = null,
                    errorCategory = if (isCorrect) null else "CONCEPT_ERROR",
                    timestampIso = nowIso
                )
            )
            if (!isCorrect) {
                progressDao.upsertMistake(
                    MistakeEntity(
                        id = "msk_${System.currentTimeMillis()}",
                        questionId = question.id,
                        topicId = question.topicId,
                        subjectId = question.subjectId,
                        questionPromptAr = question.promptAr,
                        studentAnswerAr = selectedAnswerText,
                        correctAnswerAr = correctAnswerText,
                        explanationAr = question.explanationAr,
                        errorCategory = if (question.subjectId == "VERBAL") "VERBAL_CONTEXT" else "CONCEPT_ERROR",
                        createdAtIso = nowIso,
                        understood = false
                    )
                )
            }
            val topicAttempts = progressDao.getAttemptsForTopic(question.topicId)
            val updatedMastery = AdaptiveLearningEngine.computeMastery(question.topicId, topicAttempts)
            progressDao.upsertMastery(updatedMastery)

            val todayKey = LocalDate.now().toString()
            val currentGoal = dailyGoal.value
            val targetQ = settings.value.dailyGoalQuestions
            progressDao.upsertDailyGoal(
                DailyGoalEntity(
                    dateKey = todayKey,
                    targetQuestions = targetQ,
                    completedQuestions = (currentGoal?.completedQuestions ?: 0) + 1,
                    targetMinutes = targetQ * 2,
                    completedMinutes = (currentGoal?.completedMinutes ?: 0) + 1
                )
            )
        }
    }

    fun recordStudySession(
        mode: String,
        topicId: String?,
        questionsCount: Int,
        correctCount: Int,
        durationSec: Int
    ) {
        viewModelScope.launch {
            progressDao.insertStudySession(
                StudySessionEntity(
                    id = "sess_${System.currentTimeMillis()}",
                    mode = mode,
                    topicId = topicId,
                    questionsCount = questionsCount,
                    correctCount = correctCount,
                    durationSec = durationSec,
                    completedAtIso = Instant.now().toString()
                )
            )
        }
    }

    fun markMistakeUnderstood(mistakeId: String, understood: Boolean) {
        viewModelScope.launch { progressDao.setMistakeUnderstood(mistakeId, understood) }
    }

    fun toggleBookmark(question: QuestionEntity, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            if (currentlyBookmarked) {
                progressDao.deleteBookmark(question.id)
            } else {
                progressDao.upsertBookmark(
                    BookmarkEntity(question.id, question.topicId, Instant.now().toString())
                )
            }
        }
    }

    fun sendTutorMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val updatedHistory = _tutorMessages.value + TutorMessage(true, trimmed)
        _tutorMessages.value = updatedHistory
        _tutorError.value = null
        _tutorLoading.value = true

        viewModelScope.launch {
            when (val res = apiClient.askTutor(updatedHistory)) {
                is TutorResponse.Success -> {
                    _tutorMessages.value = _tutorMessages.value + TutorMessage(false, res.reply)
                }
                is TutorResponse.Unavailable -> {
                    _tutorError.value = res.messageAr
                }
            }
            _tutorLoading.value = false
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch { settingsStore.setDarkMode(!settings.value.darkMode) }
    }

    fun toggleArabicNumerals() {
        viewModelScope.launch { settingsStore.setArabicNumerals(!settings.value.useArabicNumerals) }
    }

    fun clearAllLocalProgress() {
        viewModelScope.launch {
            progressDao.clearAttempts()
            progressDao.clearMistakes()
            progressDao.clearBookmarks()
            progressDao.clearMastery()
            progressDao.clearSessions()
            progressDao.clearDailyGoals()
        }
    }
}
