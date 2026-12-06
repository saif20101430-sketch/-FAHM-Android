package com.fahm.qudrat.domain.engine

enum class FirstStepDiagnosis(val titleAr: String) {
    CORRECT_OPTIMAL("تفكير ممتاز وخطوة أولى دقيقة"),
    INEFFICIENT_VALID("طريق صحيح لكن توجد خطوة أسرع للقدرات"),
    WRONG_CONCEPT("تحتاج مراجعة المفهوم الرياضي المناسب"),
    WRONG_FORMULA("القانون المختار لا يطابق معطيات السؤال"),
    MISUNDERSTOOD_QUESTION("انتبه للمطلوب الدقيق في نص السؤال"),
    ARITHMETIC_SLIP("فكرتك سليمة مع ملاحظة حسابية بسيطة")
}

data class FirstStepEvaluationResult(
    val diagnosis: FirstStepDiagnosis,
    val isPassing: Boolean,
    val feedbackAr: String,
    val hintAr: String
)

object FirstStepCoachEngine {
    fun evaluate(
        selectedDiagnosis: FirstStepDiagnosis?,
        freeTextReasoning: String,
        expectedKeywords: List<String>,
        hints: List<String>,
        attemptNumber: Int
    ): FirstStepEvaluationResult {
        val hintIndex = (attemptNumber - 1).coerceIn(0, (hints.size - 1).coerceAtLeast(0))
        val hint = hints.getOrNull(hintIndex) ?: "اقرأ المعطيات وحدد المطلوب بوضوح أولاً."

        val diagnosis = selectedDiagnosis ?: run {
            val normalized = freeTextReasoning.trim()
                .replace('أ', 'ا')
                .replace('إ', 'ا')
                .replace('آ', 'ا')
                .replace('ة', 'ه')
            val hasKeyword = expectedKeywords.any { kw ->
                normalized.contains(
                    kw.replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ة', 'ه')
                )
            }
            when {
                hasKeyword -> FirstStepDiagnosis.CORRECT_OPTIMAL
                normalized.any { it.isDigit() } -> FirstStepDiagnosis.ARITHMETIC_SLIP
                else -> FirstStepDiagnosis.MISUNDERSTOOD_QUESTION
            }
        }

        val feedback = when (diagnosis) {
            FirstStepDiagnosis.CORRECT_OPTIMAL ->
                "أحسنت! هذه هي الخطوة الأولى المثالية لحل المسألة بسرعة ودقة."
            FirstStepDiagnosis.INEFFICIENT_VALID ->
                "فكرتك توصلك للحل الصحيح، ومع التدريب ستلاحظ اختصاراً أسرع يوفّر وقت الاختبار."
            FirstStepDiagnosis.WRONG_CONCEPT ->
                "لا بأس أبداً؛ حاول التركيز على العملية الأساسية التي تربط معطيات المسألة قبل الحساب."
            FirstStepDiagnosis.WRONG_FORMULA ->
                "محاولة طيبة! تأكد من أن القانون المختار يطابق المطلوب في السؤال تماماً."
            FirstStepDiagnosis.MISUNDERSTOOD_QUESTION ->
                "أعد قراءة المطلوب في نهاية السؤال بهدوء لتحديد ما تبحث عنه بدقة."
            FirstStepDiagnosis.ARITHMETIC_SLIP ->
                "تفكيرك في الاتجاه السليم، راجع الأرقام والخطوة الحسابية الأولى فقط."
        }

        val passing = diagnosis == FirstStepDiagnosis.CORRECT_OPTIMAL ||
            diagnosis == FirstStepDiagnosis.INEFFICIENT_VALID

        return FirstStepEvaluationResult(
            diagnosis = diagnosis,
            isPassing = passing,
            feedbackAr = feedback,
            hintAr = hint
        )
    }
}
