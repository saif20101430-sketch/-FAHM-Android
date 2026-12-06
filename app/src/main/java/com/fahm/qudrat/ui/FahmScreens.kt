package com.fahm.qudrat.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.fahm.qudrat.data.local.entity.AnswerOptionEntity
import com.fahm.qudrat.data.local.entity.LessonEntity
import com.fahm.qudrat.data.local.entity.QuestionEntity
import com.fahm.qudrat.data.local.entity.SolutionStepEntity
import com.fahm.qudrat.data.local.entity.TopicEntity
import com.fahm.qudrat.domain.engine.AdaptiveLearningEngine
import com.fahm.qudrat.domain.engine.FirstStepCoachEngine
import com.fahm.qudrat.domain.engine.FirstStepDiagnosis
import com.fahm.qudrat.domain.engine.FirstStepEvaluationResult
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

sealed class FahmScreen {
    data object Dashboard : FahmScreen()
    data class Curriculum(val subjectId: String) : FahmScreen()
    data class LessonDetail(val topic: TopicEntity) : FahmScreen()
    data class Practice(
        val titleAr: String,
        val questions: List<QuestionEntity>,
        val useFirstStep: Boolean,
        val mode: String = "PRACTICE",
        val topicId: String? = null,
        val timeLimitSec: Int? = null
    ) : FahmScreen()
    data object MockExams : FahmScreen()
    data object Mistakes : FahmScreen()
    data object Bookmarks : FahmScreen()
    data object Stats : FahmScreen()
    data object StudyPlan : FahmScreen()
    data object AiTutor : FahmScreen()
    data object Settings : FahmScreen()
    data object Admin : FahmScreen()
}

private data class ParsedFirstStepChoice(
    val labelAr: String,
    val diagnosis: FirstStepDiagnosis,
    val feedbackAr: String?
)

private data class ParsedFormula(
    val titleAr: String,
    val expression: String,
    val whenToUseAr: String
)

private data class ParsedExample(
    val problemAr: String,
    val stepsAr: List<String>,
    val answerAr: String
)

private fun parseFirstStepChoices(raw: String?): List<ParsedFirstStepChoice> {
    if (raw.isNullOrBlank()) return emptyList()
    val trimmed = raw.trim()
    if (trimmed.startsWith("[")) {
        return runCatching {
            val arr = JSONArray(trimmed)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val diagName = o.optString("diagnosisType", "WRONG_CONCEPT")
                    val diag = runCatching { FirstStepDiagnosis.valueOf(diagName) }
                        .getOrDefault(FirstStepDiagnosis.WRONG_CONCEPT)
                    add(
                        ParsedFirstStepChoice(
                            labelAr = o.optString("labelAr"),
                            diagnosis = diag,
                            feedbackAr = o.optString("feedbackAr").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
    return trimmed.split("|").mapIndexed { index, label ->
        ParsedFirstStepChoice(
            labelAr = label,
            diagnosis = if (index == 0) FirstStepDiagnosis.CORRECT_OPTIMAL else FirstStepDiagnosis.WRONG_CONCEPT,
            feedbackAr = null
        )
    }
}

private fun parseHintsAndKeywords(raw: String?): Pair<List<String>, List<String>> {
    if (raw.isNullOrBlank()) return emptyList<String>() to listOf("مقام", "ضرب", "قسمة", "10%")
    val trimmed = raw.trim()
    if (trimmed.startsWith("{")) {
        return runCatching {
            val obj = JSONObject(trimmed)
            val hArr = obj.optJSONArray("hintsAr") ?: JSONArray()
            val kArr = obj.optJSONArray("expectedKeywordsAr") ?: JSONArray()
            val hints = (0 until hArr.length()).map { hArr.getString(it) }
            val kws = (0 until kArr.length()).map { kArr.getString(it) }
            hints to kws.ifEmpty { listOf("مقام", "ضرب", "قسمة", "10%") }
        }.getOrDefault(emptyList<String>() to listOf("مقام", "ضرب", "قسمة", "10%"))
    }
    return trimmed.split("|") to listOf("مقام", "ضرب", "قسمة", "10%")
}

@Composable
fun FahmAppRoot(vm: FahmViewModel) {
    val profile by vm.profile.collectAsState()
    val showFirstRunAdminSetup by vm.showFirstRunAdminSetup.collectAsState()
    var currentScreen by remember { mutableStateOf<FahmScreen>(FahmScreen.Dashboard) }
    var openedAdminBeforeOnboarding by remember { mutableStateOf(false) }

    if (showFirstRunAdminSetup) {
        FirstRunAdminSetupScreen(
            vm = vm,
            onClaimedGoAdmin = {
                openedAdminBeforeOnboarding = true
                currentScreen = FahmScreen.Admin
            },
            onSkip = { vm.skipFirstRunAdminSetup() }
        )
        return
    }

    if ((profile == null || profile?.onboardingCompleted != true) && !(openedAdminBeforeOnboarding && currentScreen is FahmScreen.Admin)) {
        OnboardingScreen(
            onComplete = { nick, focus, goal ->
                vm.completeOnboarding(nick, focus, goal)
            },
            onOpenAdmin = {
                openedAdminBeforeOnboarding = true
                currentScreen = FahmScreen.Admin
            }
        )
        return
    }

    val allQuestions by vm.publishedQuestions.collectAsState()

    Scaffold(
        bottomBar = {
            if (!openedAdminBeforeOnboarding || currentScreen !is FahmScreen.Admin) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentScreen is FahmScreen.Dashboard,
                        onClick = { currentScreen = FahmScreen.Dashboard },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("الرئيسية") }
                    )
                    NavigationBarItem(
                        selected = currentScreen is FahmScreen.Curriculum && (currentScreen as FahmScreen.Curriculum).subjectId == "QUANTITATIVE",
                        onClick = { currentScreen = FahmScreen.Curriculum("QUANTITATIVE") },
                        icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                        label = { Text("الكمي") }
                    )
                    NavigationBarItem(
                        selected = currentScreen is FahmScreen.Curriculum && (currentScreen as FahmScreen.Curriculum).subjectId == "VERBAL",
                        onClick = { currentScreen = FahmScreen.Curriculum("VERBAL") },
                        icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                        label = { Text("اللفظي") }
                    )
                    NavigationBarItem(
                        selected = currentScreen is FahmScreen.MockExams,
                        onClick = { currentScreen = FahmScreen.MockExams },
                        icon = { Icon(Icons.Default.Quiz, contentDescription = null) },
                        label = { Text("الاختبارات") }
                    )
                    NavigationBarItem(
                        selected = currentScreen is FahmScreen.AiTutor,
                        onClick = { currentScreen = FahmScreen.AiTutor },
                        icon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
                        label = { Text("المعلم") }
                    )
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when (val screen = currentScreen) {
                is FahmScreen.Dashboard -> DashboardScreen(
                    vm = vm,
                    onNavigate = { currentScreen = it },
                    onStartFirstStep = {
                        val quant = allQuestions.filter { it.subjectId == "QUANTITATIVE" }
                        if (quant.isNotEmpty()) {
                            currentScreen = FahmScreen.Practice(
                                titleAr = "مدرب أول خطوة",
                                questions = quant.take(6),
                                useFirstStep = true,
                                mode = "FIRST_STEP"
                            )
                        }
                    }
                )
                is FahmScreen.Curriculum -> CurriculumScreen(
                    vm = vm,
                    subjectId = screen.subjectId,
                    onSelectTopic = { currentScreen = FahmScreen.LessonDetail(it) }
                )
                is FahmScreen.LessonDetail -> LessonDetailScreen(
                    vm = vm,
                    topic = screen.topic,
                    onBack = { currentScreen = FahmScreen.Curriculum(screen.topic.subjectId) },
                    onStartPractice = { qs, firstStep ->
                        currentScreen = FahmScreen.Practice(
                            titleAr = screen.topic.titleAr,
                            questions = qs,
                            useFirstStep = firstStep,
                            mode = if (firstStep) "FIRST_STEP" else "PRACTICE",
                            topicId = screen.topic.id
                        )
                    }
                )
                is FahmScreen.Practice -> PracticeScreen(
                    vm = vm,
                    config = screen,
                    onExit = { currentScreen = FahmScreen.Dashboard }
                )
                is FahmScreen.MockExams -> MockExamsScreen(
                    vm = vm,
                    onStartExam = { title, qs, limitSec ->
                        currentScreen = FahmScreen.Practice(
                            titleAr = title,
                            questions = qs,
                            useFirstStep = false,
                            mode = "MOCK_EXAM",
                            timeLimitSec = limitSec
                        )
                    }
                )
                is FahmScreen.Mistakes -> MistakesScreen(
                    vm = vm,
                    onRetryQuestion = { q ->
                        currentScreen = FahmScreen.Practice(
                            titleAr = "مراجعة خطأ",
                            questions = listOf(q),
                            useFirstStep = q.subjectId == "QUANTITATIVE",
                            mode = "MISTAKE_REVIEW",
                            topicId = q.topicId
                        )
                    }
                )
                is FahmScreen.Bookmarks -> BookmarksScreen(
                    vm = vm,
                    onBack = { currentScreen = FahmScreen.Dashboard },
                    onPracticeQuestion = { q ->
                        currentScreen = FahmScreen.Practice(
                            titleAr = "تدريب من المحفوظات",
                            questions = listOf(q),
                            useFirstStep = q.subjectId == "QUANTITATIVE",
                            mode = "PRACTICE",
                            topicId = q.topicId
                        )
                    }
                )
                is FahmScreen.Stats -> StatsScreen(
                    vm = vm,
                    onBack = { currentScreen = FahmScreen.Dashboard }
                )
                is FahmScreen.StudyPlan -> StudyPlanScreen(
                    vm = vm,
                    onBack = { currentScreen = FahmScreen.Dashboard },
                    onSelectTopic = { currentScreen = FahmScreen.LessonDetail(it) }
                )
                is FahmScreen.AiTutor -> AiTutorScreen(vm = vm)
                is FahmScreen.Settings -> SettingsScreen(
                    vm = vm,
                    onBack = { currentScreen = FahmScreen.Dashboard },
                    onOpenAdmin = { currentScreen = FahmScreen.Admin }
                )
                is FahmScreen.Admin -> AdminScreen(
                    vm = vm,
                    onBack = {
                        openedAdminBeforeOnboarding = false
                        currentScreen = FahmScreen.Dashboard
                    }
                )
            }
        }
    }
}

@Composable
fun FirstRunAdminSetupScreen(
    vm: FahmViewModel,
    onClaimedGoAdmin: () -> Unit,
    onSkip: () -> Unit
) {
    var passcode by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }
    val busy by vm.adminBusy.collectAsState()
    val serverFeedback by vm.adminFeedback.collectAsState()

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("الإعداد الأولي للمدير — فَهْم", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text(
                    "هذه الخطوة اختيارية لمالك التطبيق. يمكنك إنشاء رمز دخول الإدارة من داخل التطبيق الآن، أو التخطي والمتابعة فوراً كطالب دون أي قيود.",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = passcode,
                    onValueChange = { passcode = it; localError = null; vm.clearAdminFeedback() },
                    label = { Text("إنشاء رمز الإدارة (٨ أحرف على الأقل)") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it; localError = null },
                    label = { Text("تأكيد رمز الإدارة") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                val err = localError ?: serverFeedback
                if (err != null) {
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    enabled = !busy,
                    onClick = {
                        if (passcode.trim().length < 8) {
                            localError = "يجب أن لا يقل رمز الإدارة عن ٨ أحرف أو أرقام."
                        } else if (passcode.trim() != confirm.trim()) {
                            localError = "رمز الإدارة وتأكيده غير متطابقين."
                        } else {
                            vm.claimAdminPasscode(passcode)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ الرمز والمتابعة للتطبيق")
                }
                OutlinedButton(
                    enabled = !busy,
                    onClick = {
                        if (passcode.trim().length < 8) {
                            localError = "يجب أن لا يقل رمز الإدارة عن ٨ أحرف أو أرقام."
                        } else if (passcode.trim() != confirm.trim()) {
                            localError = "رمز الإدارة وتأكيده غير متطابقين."
                        } else {
                            vm.claimAdminPasscode(passcode, onSuccess = onClaimedGoAdmin)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حفظ الرمز وفتح لوحة الإدارة")
                }
                TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
                    Text("تخطي الآن (متابعة كطالب)")
                }
            }
        }
    }
}

@Composable
fun OnboardingScreen(
    onComplete: (String, String, Int) -> Unit,
    onOpenAdmin: () -> Unit
) {
    var nickname by remember { mutableStateOf("") }
    var focus by remember { mutableStateOf("BOTH") }
    var goal by remember { mutableIntStateOf(10) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("فَهْم — مدرب القدرات", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("تعلّم كيف تفكر وتحل الأسئلة بنفسك دون حفظ أعمى.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(
            value = nickname,
            onValueChange = { nickname = it },
            label = { Text("اللقب أو الاسم (اختياري)") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("BOTH" to "شامل", "QUANTITATIVE" to "كمي", "VERBAL" to "لفظي").forEach { (id, label) ->
                FilterChip(selected = focus == id, onClick = { focus = id }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 20, 30).forEach { count ->
                FilterChip(selected = goal == count, onClick = { goal = count }, label = { Text("$count أسئلة/يوم") })
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(onClick = { onComplete(nickname, focus, goal) }, modifier = Modifier.fillMaxWidth()) {
            Text("ابدأ التعلم")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onOpenAdmin) {
            Text("إعداد أو دخول إدارة المحتوى")
        }
    }
}

@Composable
fun DashboardScreen(
    vm: FahmViewModel,
    onNavigate: (FahmScreen) -> Unit,
    onStartFirstStep: () -> Unit
) {
    val profile by vm.profile.collectAsState()
    val attempts by vm.attempts.collectAsState()
    val mistakes by vm.mistakes.collectAsState()
    val topics by vm.topics.collectAsState()
    val mastery by vm.masteryRecords.collectAsState()
    val goal by vm.dailyGoal.collectAsState()
    val settings by vm.settings.collectAsState()
    val fmt = { s: String -> AdaptiveLearningEngine.formatArabicDigits(s, settings.useArabicNumerals) }

    val accuracy = if (attempts.isEmpty()) 0 else (attempts.count { it.isCorrect } * 100) / attempts.size
    val activeMistakes = mistakes.count { !it.understood }
    val recommendedTopic = remember(topics, mastery, profile) {
        val preferred = topics.filter {
            profile?.focusArea == "BOTH" || profile?.focusArea == null || it.subjectId == profile?.focusArea
        }
        preferred.firstOrNull { t -> mastery.none { m -> m.topicId == t.id && m.isMastered } }
            ?: topics.firstOrNull()
    }
    val weakestTopics = remember(topics, mastery) {
        topics.mapNotNull { t ->
            val rec = mastery.find { it.topicId == t.id }
            if (rec != null && !rec.isMastered) t to rec.accuracy else null
        }.sortedBy { it.second }.take(3)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (profile?.nickname.isNullOrBlank()) "أهلاً بك في فَهْم" else "أهلاً ${profile?.nickname}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Row {
                    IconButton(onClick = { onNavigate(FahmScreen.Admin) }) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = "إدارة المحتوى")
                    }
                    IconButton(onClick = { onNavigate(FahmScreen.Settings) }) {
                        Icon(Icons.Default.Settings, contentDescription = "الإعدادات")
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "هدف اليوم: ${fmt((goal?.completedQuestions ?: 0).toString())} / ${fmt(settings.dailyGoalQuestions.toString())} أسئلة",
                        fontWeight = FontWeight.Bold
                    )
                    LinearProgressIndicator(
                        progress = { ((goal?.completedQuestions ?: 0).toFloat() / settings.dailyGoalQuestions.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onStartFirstStep) { Text("مدرب أول خطوة") }
                        OutlinedButton(onClick = { onNavigate(FahmScreen.AiTutor) }) { Text("المعلم الذكي") }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("الأسئلة", style = MaterialTheme.typography.labelMedium)
                        Text(fmt(attempts.size.toString()), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("الدقة", style = MaterialTheme.typography.labelMedium)
                        Text(if (attempts.isEmpty()) "—" else "${fmt(accuracy.toString())}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Card(onClick = { onNavigate(FahmScreen.Mistakes) }, modifier = Modifier.weight(1f)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("أخطائي", style = MaterialTheme.typography.labelMedium)
                        Text(fmt(activeMistakes.toString()), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (recommendedTopic != null) {
            item {
                Card(
                    onClick = { onNavigate(FahmScreen.LessonDetail(recommendedTopic)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("الدرس المقترح التالي", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(recommendedTopic.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(recommendedTopic.shortDescAr, style = MaterialTheme.typography.bodySmall)
                        Text("اضغط لمتابعة التعلم", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        if (weakestTopics.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("مواضيع تحتاج تركيزاً", fontWeight = FontWeight.Bold)
                        weakestTopics.forEach { (topic, acc) ->
                            TextButton(onClick = { onNavigate(FahmScreen.LessonDetail(topic)) }) {
                                Text("${topic.titleAr} — الدقة ${fmt(acc.toString())}%")
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onNavigate(FahmScreen.Mistakes) }, modifier = Modifier.weight(1f)) {
                    Text("الأخطاء")
                }
                OutlinedButton(onClick = { onNavigate(FahmScreen.Bookmarks) }, modifier = Modifier.weight(1f)) {
                    Text("المحفوظات")
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onNavigate(FahmScreen.Stats) }, modifier = Modifier.weight(1f)) {
                    Text("الإحصائيات")
                }
                OutlinedButton(onClick = { onNavigate(FahmScreen.StudyPlan) }, modifier = Modifier.weight(1f)) {
                    Text("خطة الدراسة")
                }
            }
        }
    }
}

@Composable
fun CurriculumScreen(vm: FahmViewModel, subjectId: String, onSelectTopic: (TopicEntity) -> Unit) {
    val topics by vm.topics.collectAsState()
    val mastery by vm.masteryRecords.collectAsState()
    val list = topics.filter { it.subjectId == subjectId }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                text = if (subjectId == "QUANTITATIVE") "القسم الكمي (١٥ وحدة)" else "القسم اللفظي (٦ مهارات)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        items(list, key = { it.id }) { topic ->
            val rec = mastery.find { it.topicId == topic.id }
            Card(onClick = { onSelectTopic(topic) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("${topic.orderIndex}. ${topic.titleAr}", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(topic.shortDescAr, style = MaterialTheme.typography.bodySmall)
                    if (rec != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(if (rec.isMastered) "مُتقَن" else "الدقة: ${rec.accuracy}%", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun LessonDetailScreen(
    vm: FahmViewModel,
    topic: TopicEntity,
    onBack: () -> Unit,
    onStartPractice: (List<QuestionEntity>, Boolean) -> Unit
) {
    var lesson by remember { mutableStateOf<LessonEntity?>(null) }
    val allQuestions by vm.publishedQuestions.collectAsState()
    val topicQuestions = allQuestions.filter { it.topicId == topic.id }

    LaunchedEffect(topic.id) {
        lesson = vm.getLessonForTopic(topic.id)
    }

    val formulas = remember(lesson) {
        runCatching {
            val arr = JSONArray(lesson?.formulasJson ?: "[]")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ParsedFormula(o.optString("titleAr"), o.optString("expression"), o.optString("whenToUseAr"))
            }
        }.getOrDefault(emptyList())
    }

    val examples = remember(lesson) {
        runCatching {
            val arr = JSONArray(lesson?.workedExamplesJson ?: "[]")
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val stepsArr = o.optJSONArray("stepsAr") ?: JSONArray()
                ParsedExample(
                    problemAr = o.optString("problemAr"),
                    stepsAr = (0 until stepsArr.length()).map { idx -> stepsArr.getString(idx) },
                    answerAr = o.optString("answerAr")
                )
            }
        }.getOrDefault(emptyList())
    }

    val mistakesList = remember(lesson) {
        runCatching {
            val arr = JSONArray(lesson?.commonMistakesJson ?: "[]")
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
            Text(lesson?.titleAr ?: topic.titleAr, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(lesson?.simpleExplanationAr ?: topic.shortDescAr, style = MaterialTheme.typography.bodyLarge)
        }
        if (formulas.isNotEmpty()) {
            item { Text("القوانين الأساسية ومتى نستخدمها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(formulas) { f ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(f.titleAr, fontWeight = FontWeight.Bold)
                        Text(f.expression, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(f.whenToUseAr, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (examples.isNotEmpty()) {
            item { Text("أمثلة محلولة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(examples) { ex ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(ex.problemAr, fontWeight = FontWeight.Bold)
                        ex.stepsAr.forEachIndexed { idx, s -> Text("${idx + 1}. $s", style = MaterialTheme.typography.bodySmall) }
                        Text("الناتج: ${ex.answerAr}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        if (mistakesList.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("أخطاء شائعة احذر منها", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        mistakesList.forEach { m -> Text("• $m", style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
        if (topicQuestions.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (topic.subjectId == "QUANTITATIVE") {
                        Button(onClick = { onStartPractice(topicQuestions, true) }, modifier = Modifier.fillMaxWidth()) {
                            Text("تدرّب مع مدرب أول خطوة (${topicQuestions.size} أسئلة)")
                        }
                    }
                    OutlinedButton(onClick = { onStartPractice(topicQuestions, false) }, modifier = Modifier.fillMaxWidth()) {
                        Text("اختبار إتقان الوحدة مباشرة")
                    }
                }
            }
        }
    }
}

@Composable
fun PracticeScreen(
    vm: FahmViewModel,
    config: FahmScreen.Practice,
    onExit: () -> Unit
) {
    val questions = config.questions
    var idx by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var sessionRecorded by remember { mutableStateOf(false) }
    val bookmarks by vm.bookmarks.collectAsState()

    LaunchedEffect(config) {
        while (idx < questions.size) {
            delay(1000)
            elapsedSec += 1
            if (config.timeLimitSec != null && elapsedSec >= config.timeLimitSec) {
                idx = questions.size
            }
        }
    }

    val q = questions.getOrNull(idx)
    if (q == null) {
        LaunchedEffect(Unit) {
            if (!sessionRecorded && questions.isNotEmpty()) {
                sessionRecorded = true
                vm.recordStudySession(config.mode, config.topicId, questions.size, correctCount, elapsedSec)
            }
        }
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("انتهت الجلسة بنجاح!", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text("النتيجة: $correctCount من ${questions.size} • المدة: $elapsedSec ثانية")
            Spacer(Modifier.height(16.dp))
            Button(onClick = onExit) { Text("العودة للرئيسية") }
        }
        return
    }

    var options by remember { mutableStateOf<List<AnswerOptionEntity>>(emptyList()) }
    var steps by remember { mutableStateOf<List<SolutionStepEntity>>(emptyList()) }
    var selectedOptKey by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }
    var firstStepUnlocked by remember { mutableStateOf(!config.useFirstStep || q.firstStepPromptAr == null) }
    var reasoningText by remember { mutableStateOf("") }
    var firstStepEval by remember { mutableStateOf<FirstStepEvaluationResult?>(null) }
    var attemptNum by remember { mutableIntStateOf(0) }
    val isBookmarked = bookmarks.any { it.questionId == q.id }

    LaunchedEffect(q.id) {
        options = vm.getOptionsForQuestion(q.id)
        steps = vm.getStepsForQuestion(q.id)
        selectedOptKey = null
        submitted = false
        firstStepUnlocked = !config.useFirstStep || q.firstStepPromptAr == null
        reasoningText = ""
        firstStepEval = null
        attemptNum = 0
    }

    val coachChoices = remember(q.id) { parseFirstStepChoices(q.firstStepOptionsJson) }
    val (hints, keywords) = remember(q.id) { parseHintsAndKeywords(q.firstStepHintsJson) }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${config.titleAr} (${idx + 1}/${questions.size})", fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (config.timeLimitSec != null) {
                        val rem = (config.timeLimitSec - elapsedSec).coerceAtLeast(0)
                        Text("${rem / 60}:${(rem % 60).toString().padStart(2, '0')}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                    }
                    IconButton(onClick = { vm.toggleBookmark(q, isBookmarked) }) {
                        Icon(if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, contentDescription = "حفظ السؤال")
                    }
                    TextButton(onClick = onExit) { Text("إنهاء") }
                }
            }
        }
        item {
            Text(q.promptAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (!firstStepUnlocked && q.firstStepPromptAr != null) {
            item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("مدرب أول خطوة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text(q.firstStepPromptAr!!)
                        coachChoices.forEach { choice ->
                            OutlinedButton(
                                onClick = {
                                    attemptNum += 1
                                    val baseEval = FirstStepCoachEngine.evaluate(
                                        choice.diagnosis, reasoningText, keywords, hints, attemptNum
                                    )
                                    firstStepEval = if (choice.feedbackAr != null) {
                                        baseEval.copy(feedbackAr = choice.feedbackAr)
                                    } else baseEval
                                    if (firstStepEval!!.isPassing || attemptNum >= 2) firstStepUnlocked = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(choice.labelAr) }
                        }
                        OutlinedTextField(
                            value = reasoningText,
                            onValueChange = { reasoningText = it },
                            label = { Text("أو اكتب خطوتك الأولى هنا") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                attemptNum += 1
                                firstStepEval = FirstStepCoachEngine.evaluate(
                                    null, reasoningText, keywords, hints, attemptNum
                                )
                                if (firstStepEval!!.isPassing || attemptNum >= 2) firstStepUnlocked = true
                            }) { Text("تحليل تفكيري") }
                            TextButton(onClick = { firstStepUnlocked = true }) { Text("إظهار الخيارات") }
                        }
                        firstStepEval?.let { ev ->
                            Text(ev.diagnosis.titleAr, fontWeight = FontWeight.Bold)
                            Text(ev.feedbackAr)
                            Text("تلميح: ${ev.hintAr}", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        } else {
            items(options, key = { it.id }) { opt ->
                val isSelected = selectedOptKey == opt.optionKey
                val container = when {
                    submitted && opt.optionKey == q.correctOptionId -> MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    submitted && isSelected && opt.optionKey != q.correctOptionId -> MaterialTheme.colorScheme.error.copy(alpha = 0.22f)
                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme.surface
                }
                Card(
                    onClick = { if (!submitted) selectedOptKey = opt.optionKey },
                    colors = CardDefaults.cardColors(containerColor = container),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(opt.textAr, modifier = Modifier.padding(16.dp))
                }
            }
            item {
                if (!submitted) {
                    Button(
                        enabled = selectedOptKey != null,
                        onClick = {
                            val chosen = options.find { it.optionKey == selectedOptKey }
                            val correct = options.find { it.optionKey == q.correctOptionId }
                            if (chosen != null && correct != null) {
                                if (chosen.optionKey == q.correctOptionId) correctCount += 1
                                vm.recordAttempt(q, chosen.optionKey, chosen.textAr, correct.textAr, 20, attemptNum > 0)
                                submitted = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("تحقق من الإجابة") }
                } else {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(q.explanationAr, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            steps.forEach { step ->
                                Text("${step.stepNumber}. ${step.titleAr}: ${step.detailAr}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { idx += 1 }, modifier = Modifier.fillMaxWidth()) { Text("التالي") }
                }
            }
        }
    }
}

@Composable
fun MockExamsScreen(
    vm: FahmViewModel,
    onStartExam: (String, List<QuestionEntity>, Int) -> Unit
) {
    val questions by vm.publishedQuestions.collectAsState()
    val sessions by vm.studySessions.collectAsState()
    val examSessions = sessions.filter { it.mode == "MOCK_EXAM" }

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("الاختبارات التجريبية المحاكية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختبار كمي تجريبي (١٠ أسئلة • ١٢ دقيقة)", fontWeight = FontWeight.Bold)
                    Button(
                        enabled = questions.any { it.subjectId == "QUANTITATIVE" },
                        onClick = {
                            onStartExam("اختبار كمي تجريبي", questions.filter { it.subjectId == "QUANTITATIVE" }.shuffled().take(10), 12 * 60)
                        }
                    ) { Text("بدء الاختبار الكمي") }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختبار لفظي تجريبي (١٠ أسئلة • ١٠ دقائق)", fontWeight = FontWeight.Bold)
                    Button(
                        enabled = questions.any { it.subjectId == "VERBAL" },
                        onClick = {
                            onStartExam("اختبار لفظي تجريبي", questions.filter { it.subjectId == "VERBAL" }.shuffled().take(10), 10 * 60)
                        }
                    ) { Text("بدء الاختبار اللفظي") }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("محاكاة اختبار قدرات شامل (٢٠ سؤالاً • ٢٢ دقيقة)", fontWeight = FontWeight.Bold)
                    Button(
                        enabled = questions.isNotEmpty(),
                        onClick = {
                            onStartExam("محاكاة شاملة", questions.shuffled().take(20), 22 * 60)
                        }
                    ) { Text("بدء المحاكاة الشاملة") }
                }
            }
        }
        if (examSessions.isNotEmpty()) {
            item { Text("نتائج الاختبارات السابقة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(examSessions, key = { it.id }) { s ->
                val pct = if (s.questionsCount == 0) 0 else (s.correctCount * 100) / s.questionsCount
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text("${s.correctCount}/${s.questionsCount} ($pct%) • المدة ${s.durationSec}ث", modifier = Modifier.padding(14.dp))
                }
            }
        }
    }
}

@Composable
fun MistakesScreen(vm: FahmViewModel, onRetryQuestion: (QuestionEntity) -> Unit) {
    val mistakes by vm.mistakes.collectAsState()
    val questions by vm.publishedQuestions.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("دفتر أخطائي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) }
        if (mistakes.isEmpty()) {
            item { Text("لا توجد أخطاء مسجلة بعد.") }
        } else {
            items(mistakes, key = { it.id }) { m ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(m.questionPromptAr, fontWeight = FontWeight.Bold)
                        Text("إجابتك: ${m.studentAnswerAr} | الصحيح: ${m.correctAnswerAr}")
                        Text(m.explanationAr, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { vm.markMistakeUnderstood(m.id, !m.understood) }) {
                                Text(if (m.understood) "تم الفهم (إعادة)" else "تحديد كمفهوم")
                            }
                            val q = questions.find { it.id == m.questionId }
                            if (q != null) {
                                TextButton(onClick = { onRetryQuestion(q) }) { Text("إعادة التدرب") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    vm: FahmViewModel,
    onBack: () -> Unit,
    onPracticeQuestion: (QuestionEntity) -> Unit
) {
    val bookmarks by vm.bookmarks.collectAsState()
    val questions by vm.publishedQuestions.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
                Text("الأسئلة المحفوظة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        if (bookmarks.isEmpty()) {
            item { Text("لم تحفظ أي سؤال للمراجعة بعد.") }
        } else {
            items(bookmarks, key = { it.questionId }) { bm ->
                val q = questions.find { it.id == bm.questionId }
                if (q != null) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(q.promptAr, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onPracticeQuestion(q) }) { Text("حل السؤال") }
                                TextButton(onClick = { vm.toggleBookmark(q, true) }) { Text("إزالة") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatsScreen(vm: FahmViewModel, onBack: () -> Unit) {
    val attempts by vm.attempts.collectAsState()
    val mastery by vm.masteryRecords.collectAsState()
    val sessions by vm.studySessions.collectAsState()
    val quantAttempts = attempts.filter { it.subjectId == "QUANTITATIVE" }
    val verbalAttempts = attempts.filter { it.subjectId == "VERBAL" }
    val quantAcc = if (quantAttempts.isEmpty()) 0 else (quantAttempts.count { it.isCorrect } * 100) / quantAttempts.size
    val verbalAcc = if (verbalAttempts.isEmpty()) 0 else (verbalAttempts.count { it.isCorrect } * 100) / verbalAttempts.size

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
                Text("إحصائيات الأداء والإتقان", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("إجمالي المحاولات: ${attempts.size}", fontWeight = FontWeight.Bold)
                    Text("دقة القسم الكمي: $quantAcc% (${quantAttempts.size} سؤال)")
                    Text("دقة القسم اللفظي: $verbalAcc% (${verbalAttempts.size} سؤال)")
                    Text("الوحدات المُتقَنة: ${mastery.count { it.isMastered }} / ٢١")
                    Text("الجلسات المكتملة: ${sessions.size}")
                }
            }
        }
    }
}

@Composable
fun StudyPlanScreen(
    vm: FahmViewModel,
    onBack: () -> Unit,
    onSelectTopic: (TopicEntity) -> Unit
) {
    val topics by vm.topics.collectAsState()
    val mastery by vm.masteryRecords.collectAsState()
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
                Text("خطة الدراسة والتكرار المتباعد", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
        }
        items(topics, key = { it.id }) { topic ->
            val rec = mastery.find { it.topicId == topic.id }
            val statusText = when {
                rec == null -> "لم يبدأ بعد"
                rec.isMastered -> "مُتقَن (مراجعة كل ${rec.intervalDays} أيام)"
                else -> "قيد التدريب — الدقة ${rec.accuracy}%"
            }
            Card(onClick = { onSelectTopic(topic) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(topic.titleAr, fontWeight = FontWeight.Bold)
                    Text(statusText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun AiTutorScreen(vm: FahmViewModel) {
    val messages by vm.tutorMessages.collectAsState()
    val loading by vm.tutorLoading.collectAsState()
    val error by vm.tutorError.collectAsState()
    var input by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("المعلم الذكي", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        LazyColumn(modifier = Modifier.weight(1f).padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages) { msg ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(msg.text, modifier = Modifier.padding(12.dp))
                }
            }
        }
        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), label = { Text("اكتب سؤالك") })
            Button(onClick = { vm.sendTutorMessage(input); input = "" }, enabled = !loading && input.isNotBlank()) {
                Text("إرسال")
            }
        }
    }
}

@Composable
fun SettingsScreen(
    vm: FahmViewModel,
    onBack: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    val settings by vm.settings.collectAsState()
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع") }
        Text("الإعدادات والخصوصية", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("الوضع الليلي")
            Switch(checked = settings.darkMode, onCheckedChange = { vm.toggleDarkMode() })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("الأرقام العربية المشرقية (١٢٣)")
            Switch(checked = settings.useArabicNumerals, onCheckedChange = { vm.toggleArabicNumerals() })
        }
        Button(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AdminPanelSettings, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("فتح لوحة الإدارة وإعداد الرمز")
        }
        OutlinedButton(onClick = { vm.clearAllLocalProgress() }, modifier = Modifier.fillMaxWidth()) {
            Text("حذف جميع البيانات المحلية")
        }
    }
}

@Composable
fun AdminScreen(vm: FahmViewModel, onBack: () -> Unit) {
    val status by vm.adminStatus.collectAsState()
    val token by vm.adminToken.collectAsState()
    val busy by vm.adminBusy.collectAsState()
    val feedback by vm.adminFeedback.collectAsState()
    val cms by vm.adminCms.collectAsState()

    var passcode by remember { mutableStateOf("") }
    var newTopicSubject by remember { mutableStateOf("QUANTITATIVE") }
    var newTopicTitle by remember { mutableStateOf("") }
    var newTopicDesc by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        vm.refreshAdminStatus()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                    Text("لوحة إدارة المحتوى", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                if (token != null) {
                    TextButton(onClick = { vm.logoutAdmin() }) { Text("خروج") }
                }
            }
        }

        if (token == null) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(if (status.hasConfiguredAdmin) Icons.Default.Lock else Icons.Default.Key, contentDescription = null)
                            Text(
                                text = if (status.hasConfiguredAdmin) "تسجيل دخول الإدارة" else "إنشاء رمز دخول الإدارة لأول مرة",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (!status.reachable) {
                                "تعذر الاتصال بالخادم حالياً. تعمل جميع الدروس والاختبارات المحلية دون إنترنت، وعند توفر الخادم يمكنك إعداد أو تسجيل دخول الإدارة هنا."
                            } else if (status.hasConfiguredAdmin) {
                                "أدخل رمز الإدارة المسجل للوصول إلى إدارة المواضيع والأسئلة."
                            } else {
                                "لم يُنشأ رمز إدارة بعد. يمكنك إنشاء رمز الإدارة مباشرة من هنا (٨ أحرف على الأقل)."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = passcode,
                            onValueChange = { passcode = it; vm.clearAdminFeedback() },
                            label = { Text(if (status.hasConfiguredAdmin) "رمز الإدارة" else "رمز الإدارة الجديد (٨ أحرف+)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (feedback != null) {
                            Text(feedback!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            enabled = !busy && status.reachable,
                            onClick = {
                                if (status.hasConfiguredAdmin) vm.loginAdmin(passcode)
                                else vm.claimAdminPasscode(passcode)
                                passcode = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (status.hasConfiguredAdmin) "دخول الإدارة" else "حفظ رمز الإدارة والدخول")
                        }
                    }
                }
            }
        } else {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("إضافة موضوع جديد", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = newTopicSubject == "QUANTITATIVE",
                                onClick = { newTopicSubject = "QUANTITATIVE" },
                                label = { Text("كمي") }
                            )
                            FilterChip(
                                selected = newTopicSubject == "VERBAL",
                                onClick = { newTopicSubject = "VERBAL" },
                                label = { Text("لفظي") }
                            )
                        }
                        OutlinedTextField(
                            value = newTopicTitle,
                            onValueChange = { newTopicTitle = it },
                            label = { Text("عنوان الموضوع") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newTopicDesc,
                            onValueChange = { newTopicDesc = it },
                            label = { Text("وصف مختصر") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (feedback != null) {
                            Text(feedback!!, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            enabled = !busy && newTopicTitle.isNotBlank(),
                            onClick = {
                                vm.createAdminTopic(newTopicSubject, newTopicTitle, newTopicDesc)
                                newTopicTitle = ""
                                newTopicDesc = ""
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("حفظ الموضوع الجديد")
                        }
                    }
                }
            }

            item {
                Text(
                    text = "أسئلة الخادم (${cms?.questions?.size ?: 0}) • مسودات الذكاء (${cms?.draftsCount ?: 0})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(cms?.questions.orEmpty(), key = { it.id }) { q ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(q.promptAr, fontWeight = FontWeight.Bold)
                        Text("الحالة: ${if (q.status == "PUBLISHED") "منشور" else "مسودة"}", style = MaterialTheme.typography.labelSmall)
                        OutlinedButton(
                            enabled = !busy,
                            onClick = { vm.toggleAdminQuestionPublish(q.id, q.status != "PUBLISHED") }
                        ) {
                            Text(if (q.status == "PUBLISHED") "تحويل إلى مسودة" else "نشر السؤال")
                        }
                    }
                }
            }
        }
    }
}
