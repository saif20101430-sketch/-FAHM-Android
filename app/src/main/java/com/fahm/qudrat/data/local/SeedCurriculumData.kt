package com.fahm.qudrat.data.local

import android.content.Context
import com.fahm.qudrat.data.local.entity.*
import org.json.JSONArray
import org.json.JSONObject

data class CurriculumSeedBundle(
    val subjects: List<SubjectEntity>,
    val topics: List<TopicEntity>,
    val lessons: List<LessonEntity>,
    val questions: List<QuestionEntity>,
    val options: List<AnswerOptionEntity>,
    val steps: List<SolutionStepEntity>
)

object SeedCurriculumData {
    val subjects = listOf(
        SubjectEntity(
            id = "QUANTITATIVE",
            titleAr = "القسم الكمي",
            subtitleAr = "١٥ وحدة تأسيسية ومتقدمة",
            descriptionAr = "بناء الفهم الرياضي من الصفر عبر الشرح المبسط والقوانين ومدرب أول خطوة."
        ),
        SubjectEntity(
            id = "VERBAL",
            titleAr = "القسم اللفظي",
            subtitleAr = "٦ مهارات لغوية وتحليلية",
            descriptionAr = "التناظر اللفظي، الخطأ السياقي، إكمال الجمل، استيعاب المقروء، المفردات، والعلاقات."
        )
    )

    val topics = listOf(
        TopicEntity("q_fractions", "QUANTITATIVE", 1, "الكسور", "فهم البسط والمقام وتوحيد المقامات.", 15),
        TopicEntity("q_arithmetic", "QUANTITATIVE", 2, "الحساب الأساسي", "أولوية العمليات والاختصار الذهني.", 15),
        TopicEntity("q_percentages", "QUANTITATIVE", 3, "النسب المئوية", "حساب النسبة والزيادة والخصم.", 20),
        TopicEntity("q_ratios", "QUANTITATIVE", 4, "النسبة والتناسب", "تقسيم الأجزاء والتناسب الطردي والعكسي.", 20),
        TopicEntity("q_averages", "QUANTITATIVE", 5, "المتوسط الحسابي", "قانون المجموع وإيجاد القيمة المفقودة.", 15),
        TopicEntity("q_speed", "QUANTITATIVE", 6, "السرعة والزمن والمسافة", "مثلث الحركة والسرعة النسبية.", 20),
        TopicEntity("q_work", "QUANTITATIVE", 7, "مسائل العمل والإنتاج", "العمل المشترك وتناسب العمال والإنتاج.", 20),
        TopicEntity("q_probability", "QUANTITATIVE", 8, "الاحتمالات", "احتمال الحدث البسيط والمتمم.", 15),
        TopicEntity("q_counting", "QUANTITATIVE", 9, "العد والمصافحات", "قانون المصافحات والترتيب.", 15),
        TopicEntity("q_geometry", "QUANTITATIVE", 10, "الهندسة", "زوايا المثلث والخط المستقيم.", 20),
        TopicEntity("q_area_perimeter", "QUANTITATIVE", 11, "المساحة والمحيط", "مساحة ومحيط الأشكال الهندسية.", 20),
        TopicEntity("q_algebra", "QUANTITATIVE", 12, "المعادلات والجبر", "حل المعادلات الخطية بمتغير واحد.", 20),
        TopicEntity("q_number_props", "QUANTITATIVE", 13, "خصائص الأعداد", "الأعداد الزوجية والفردية وباقي القسمة.", 15),
        TopicEntity("q_sequences", "QUANTITATIVE", 14, "المتتابعات العددية", "الأنماط الحسابية والهندسية والفروق.", 15),
        TopicEntity("q_reasoning", "QUANTITATIVE", 15, "الاستدلال الرياضي والمسائل اللفظية", "مسائل الأعمار وتكوين المعادلات.", 20),
        TopicEntity("v_analogy", "VERBAL", 1, "التناظر اللفظي", "الجملة الرابطة والاتجاه الصحيح.", 15),
        TopicEntity("v_contextual_error", "VERBAL", 2, "الخطأ السياقي", "تحديد الكلمة المناقضة للمعنى العام.", 15),
        TopicEntity("v_sentence_completion", "VERBAL", 3, "إكمال الجمل", "أدوات الربط والتوافق الدلالي.", 15),
        TopicEntity("v_reading", "VERBAL", 4, "استيعاب المقروء", "الفكرة الرئيسة والاستنتاج من النص.", 20),
        TopicEntity("v_vocabulary", "VERBAL", 5, "المفردات في السياق", "استنباط المعنى من القرائن.", 15),
        TopicEntity("v_word_relations", "VERBAL", 6, "العلاقات الدلالية بين الكلمات", "الترادف والتضاد والتدرج.", 15)
    )

    val lessons = topics.map { t ->
        LessonEntity(
            id = "lesson_${t.id}",
            topicId = t.id,
            titleAr = "تأسيس وفهم: ${t.titleAr}",
            simpleExplanationAr = "${t.shortDescAr} ركّز على فهم القاعدة قبل الحفظ، وتحقق من المعطيات والمطلوب بدقة.",
            formulasJson = "[]",
            workedExamplesJson = "[]",
            commonMistakesJson = "[]"
        )
    }

    val questions = listOf(
        QuestionEntity(
            id = "qq_frac_1",
            topicId = "q_fractions",
            subjectId = "QUANTITATIVE",
            difficulty = "EASY",
            promptAr = "ما ناتج جمع الكسرين: 1/2 + 1/4 ؟",
            correctOptionId = "o2",
            explanationAr = "نوحد المقامات بجعل 1/2 = 2/4، ثم نجمع 2/4 + 1/4 = 3/4.",
            conceptTagAr = "توحيد المقامات",
            firstStepPromptAr = "ما أول خطوة صحيحة لجمع 1/2 + 1/4؟",
            firstStepOptionsJson = "توحيد المقامين ليصبح كلاهما 4|جمع البسط والمقام مباشرة",
            firstStepHintsJson = "اجعل المقامين متساويين على 4|اضرب 1/2 بسطاً ومقاماً في 2|اجمع 2/4 + 1/4",
            verificationKind = "FRACTION_SUM",
            verificationParamsJson = "{\"a\":1,\"b\":2,\"c\":1,\"d\":4}",
            expectedNumericAnswer = 0.75,
            status = "PUBLISHED"
        )
    )

    val options = listOf(
        AnswerOptionEntity("qq_frac_1_o1", "qq_frac_1", "o1", "2/6", null),
        AnswerOptionEntity("qq_frac_1_o2", "qq_frac_1", "o2", "3/4", 0.75),
        AnswerOptionEntity("qq_frac_1_o3", "qq_frac_1", "o3", "1/8", null),
        AnswerOptionEntity("qq_frac_1_o4", "qq_frac_1", "o4", "2/4", null)
    )

    val steps = listOf(
        SolutionStepEntity("s_frac_1", "qq_frac_1", 1, "توحيد المقام", "1/2 = 2/4"),
        SolutionStepEntity("s_frac_2", "qq_frac_1", 2, "الجمع", "2/4 + 1/4 = 3/4")
    )

    fun loadBundle(context: Context): CurriculumSeedBundle {
        return runCatching {
            val raw = context.assets.open("curriculum_seed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(raw)

            val parsedSubjects = buildList {
                val arr = root.optJSONArray("subjects") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SubjectEntity(
                            id = o.getString("id"),
                            titleAr = o.getString("titleAr"),
                            subtitleAr = o.getString("subtitleAr"),
                            descriptionAr = o.getString("descriptionAr")
                        )
                    )
                }
            }

            val parsedTopics = buildList {
                val arr = root.optJSONArray("topics") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        TopicEntity(
                            id = o.getString("id"),
                            subjectId = o.getString("subjectId"),
                            orderIndex = o.optInt("order", i + 1),
                            titleAr = o.getString("titleAr"),
                            shortDescAr = o.getString("shortDescAr"),
                            estimatedMinutes = o.optInt("estimatedMinutes", 15)
                        )
                    )
                }
            }

            val parsedLessons = buildList {
                val arr = root.optJSONArray("lessons") ?: JSONArray()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        LessonEntity(
                            id = o.getString("id"),
                            topicId = o.getString("topicId"),
                            titleAr = o.getString("titleAr"),
                            simpleExplanationAr = o.getString("simpleExplanationAr"),
                            formulasJson = (o.optJSONArray("formulas") ?: JSONArray()).toString(),
                            workedExamplesJson = (o.optJSONArray("workedExamples") ?: JSONArray()).toString(),
                            commonMistakesJson = (o.optJSONArray("commonMistakesAr") ?: JSONArray()).toString()
                        )
                    )
                }
            }

            val parsedQuestions = mutableListOf<QuestionEntity>()
            val parsedOptions = mutableListOf<AnswerOptionEntity>()
            val parsedSteps = mutableListOf<SolutionStepEntity>()

            val qArr = root.optJSONArray("questions") ?: JSONArray()
            for (i in 0 until qArr.length()) {
                val q = qArr.getJSONObject(i)
                val qId = q.getString("id")
                val fsc = q.optJSONObject("firstStepConfig")
                val vSpec = q.optJSONObject("verificationSpec")

                val fscOptionsJson = fsc?.optJSONArray("options")?.toString()
                val fscMetaJson = if (fsc != null) {
                    JSONObject().apply {
                        put("hintsAr", fsc.optJSONArray("hintsAr") ?: JSONArray())
                        put("expectedKeywordsAr", fsc.optJSONArray("expectedKeywordsAr") ?: JSONArray())
                    }.toString()
                } else null

                parsedQuestions.add(
                    QuestionEntity(
                        id = qId,
                        topicId = q.getString("topicId"),
                        subjectId = q.getString("subjectId"),
                        difficulty = q.getString("difficulty"),
                        promptAr = q.getString("promptAr"),
                        correctOptionId = q.getString("correctOptionId"),
                        explanationAr = q.getString("explanationAr"),
                        conceptTagAr = q.optString("conceptTagAr", ""),
                        firstStepPromptAr = fsc?.optString("promptAr"),
                        firstStepOptionsJson = fscOptionsJson,
                        firstStepHintsJson = fscMetaJson,
                        verificationKind = vSpec?.optString("kind"),
                        verificationParamsJson = vSpec?.optJSONObject("params")?.toString(),
                        expectedNumericAnswer = if (vSpec != null && vSpec.has("expectedNumericAnswer")) vSpec.getDouble("expectedNumericAnswer") else null,
                        status = q.optString("status", "PUBLISHED")
                    )
                )

                val optsArr = q.optJSONArray("options") ?: JSONArray()
                for (j in 0 until optsArr.length()) {
                    val opt = optsArr.getJSONObject(j)
                    val optKey = opt.getString("id")
                    parsedOptions.add(
                        AnswerOptionEntity(
                            id = "${qId}_$optKey",
                            questionId = qId,
                            optionKey = optKey,
                            textAr = opt.getString("textAr"),
                            numericValue = if (opt.has("numericValue") && !opt.isNull("numericValue")) opt.getDouble("numericValue") else null
                        )
                    )
                }

                val stepsArr = q.optJSONArray("solutionSteps") ?: JSONArray()
                for (s in 0 until stepsArr.length()) {
                    val step = stepsArr.getJSONObject(s)
                    val stepNum = step.optInt("stepNumber", s + 1)
                    parsedSteps.add(
                        SolutionStepEntity(
                            id = "${qId}_s$stepNum",
                            questionId = qId,
                            stepNumber = stepNum,
                            titleAr = step.getString("titleAr"),
                            detailAr = step.getString("detailAr")
                        )
                    )
                }
            }

            CurriculumSeedBundle(
                subjects = parsedSubjects.ifEmpty { subjects },
                topics = parsedTopics.ifEmpty { topics },
                lessons = parsedLessons.ifEmpty { lessons },
                questions = parsedQuestions.ifEmpty { questions },
                options = parsedOptions.ifEmpty { options },
                steps = parsedSteps.ifEmpty { steps }
            )
        }.getOrElse {
            CurriculumSeedBundle(subjects, topics, lessons, questions, options, steps)
        }
    }
}
