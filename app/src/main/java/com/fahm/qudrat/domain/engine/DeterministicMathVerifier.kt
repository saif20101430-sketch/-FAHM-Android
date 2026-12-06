package com.fahm.qudrat.domain.engine

import com.fahm.qudrat.data.local.entity.AnswerOptionEntity
import com.fahm.qudrat.data.local.entity.QuestionEntity
import kotlin.math.abs

object DeterministicMathVerifier {

    data class VerificationResult(
        val valid: Boolean,
        val computedValue: Double? = null,
        val reasonAr: String
    )

    fun computeExpected(kind: String, params: Map<String, Double>): Double? {
        return when (kind) {
            "FRACTION_SUM" -> {
                val b = params["b"] ?: return null
                val d = params["d"] ?: return null
                if (b == 0.0 || d == 0.0) return null
                (params["a"] ?: 0.0) / b + (params["c"] ?: 0.0) / d
            }
            "PERCENT_OF" -> ((params["percent"] ?: 0.0) / 100.0) * (params["total"] ?: 0.0)
            "RATIO_PART" -> {
                val r1 = params["r1"] ?: 0.0
                val r2 = params["r2"] ?: 0.0
                val sum = r1 + r2
                if (sum == 0.0) return null
                val unit = (params["total"] ?: 0.0) / sum
                if ((params["pick"] ?: 1.0) == 2.0) unit * r2 else unit * r1
            }
            "AVERAGE" -> {
                val count = params["count"] ?: return null
                if (count == 0.0) return null
                (params["sum"] ?: 0.0) / count
            }
            "SPEED_DISTANCE" -> (params["speed"] ?: 0.0) * (params["time"] ?: 0.0)
            "WORK_COMBINED" -> {
                val t1 = params["t1"] ?: 0.0
                val t2 = params["t2"] ?: 0.0
                if (t1 + t2 == 0.0) return null
                (t1 * t2) / (t1 + t2)
            }
            "HANDSHAKES" -> {
                val n = params["n"] ?: 0.0
                (n * (n - 1.0)) / 2.0
            }
            "TRIANGLE_ANGLE" -> 180.0 - ((params["a1"] ?: 0.0) + (params["a2"] ?: 0.0))
            "LINEAR_EQUATION" -> {
                val a = params["a"] ?: return null
                if (a == 0.0) return null
                ((params["c"] ?: 0.0) - (params["b"] ?: 0.0)) / a
            }
            "SEQUENCE_ARITH" -> (params["last"] ?: 0.0) + (params["step"] ?: 0.0)
            else -> null
        }
    }

    fun verify(
        question: QuestionEntity,
        options: List<AnswerOptionEntity>,
        params: Map<String, Double>
    ): VerificationResult {
        if (options.size != 4) {
            return VerificationResult(false, reasonAr = "يجب توفر 4 خيارات بالضبط.")
        }
        val correctOpt = options.find { it.optionKey == question.correctOptionId }
            ?: return VerificationResult(false, reasonAr = "معرف الخيار الصحيح غير موجود.")

        if (question.subjectId == "QUANTITATIVE") {
            val kind = question.verificationKind
                ?: return VerificationResult(false, reasonAr = "مواصفة التحقق غير متوفرة.")
            val expected = question.expectedNumericAnswer
                ?: return VerificationResult(false, reasonAr = "الناتج المتوقع غير محدد.")
            val computed = computeExpected(kind, params)
                ?: return VerificationResult(false, reasonAr = "تعذر حساب القيمة الحتمية.")
            if (abs(computed - expected) > 0.001) {
                return VerificationResult(false, computed, "تعارض في الحساب الحتمي.")
            }
            val optVal = correctOpt.numericValue
            if (optVal != null && abs(optVal - computed) > 0.001) {
                return VerificationResult(false, computed, "قيمة الخيار الصحيح لا تطابق الحساب.")
            }
            return VerificationResult(true, computed, "تم التحقق الرياضي الحتمي بنجاح.")
        }
        return VerificationResult(true, reasonAr = "تم التحقق من بنية السؤال اللفظي.")
    }
}
