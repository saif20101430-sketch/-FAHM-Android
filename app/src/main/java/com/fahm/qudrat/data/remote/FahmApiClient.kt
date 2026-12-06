package com.fahm.qudrat.data.remote

import com.fahm.qudrat.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class TutorMessage(val isUser: Boolean, val text: String)

sealed class TutorResponse {
    data class Success(val reply: String) : TutorResponse()
    data class Unavailable(val messageAr: String) : TutorResponse()
}

data class AdminStatusResult(
    val reachable: Boolean,
    val hasConfiguredAdmin: Boolean,
    val usingEnvOverride: Boolean
)

data class AdminAuthResult(
    val ok: Boolean,
    val token: String? = null,
    val messageAr: String? = null
)

data class AdminActionResult(
    val ok: Boolean,
    val messageAr: String
)

data class AdminQuestionSummary(
    val id: String,
    val topicId: String,
    val promptAr: String,
    val status: String
)

data class AdminCmsSummary(
    val topicsCount: Int,
    val questions: List<AdminQuestionSummary>,
    val draftsCount: Int
)

class FahmApiClient(
    private val baseUrl: String = BuildConfig.FAHM_BACKEND_URL
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun askTutor(
        history: List<TutorMessage>,
        topicTitle: String? = null,
        questionPrompt: String? = null
    ): TutorResponse = withContext(Dispatchers.IO) {
        try {
            val msgsArray = JSONArray()
            history.takeLast(12).forEach { m ->
                msgsArray.put(
                    JSONObject().apply {
                        put("role", if (m.isUser) "user" else "assistant")
                        put("content", m.text)
                    }
                )
            }
            val payload = JSONObject().apply {
                put("messages", msgsArray)
                put(
                    "context",
                    JSONObject().apply {
                        if (topicTitle != null) put("topicTitle", topicTitle)
                        if (questionPrompt != null) put("questionPrompt", questionPrompt)
                    }
                )
            }

            val req = Request.Builder()
                .url("$baseUrl/api/tutor/chat")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(raw) }.getOrNull()
                if (resp.isSuccessful && json?.optBoolean("ok") == true) {
                    val reply = json.optString("reply")
                    if (reply.isNotBlank()) return@withContext TutorResponse.Success(reply)
                }
                val errMsg = json?.optString("message").orEmpty().ifBlank {
                    "تعذر الاتصال بالمعلم الذكي حالياً. بقية الدروس والاختبارات تعمل دون إنترنت."
                }
                TutorResponse.Unavailable(errMsg)
            }
        } catch (_: Exception) {
            TutorResponse.Unavailable(
                "خدمة المعلم الذكي تتطلب اتصالاً بالإنترنت. يمكنك مواصلة الدراسة وحل الأسئلة دون اتصال."
            )
        }
    }

    suspend fun checkAdminStatus(): AdminStatusResult = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$baseUrl/api/admin/status")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext AdminStatusResult(reachable = false, hasConfiguredAdmin = false, usingEnvOverride = false)
                }
                val json = runCatching { JSONObject(resp.body?.string().orEmpty()) }.getOrNull()
                AdminStatusResult(
                    reachable = json != null,
                    hasConfiguredAdmin = json?.optBoolean("hasConfiguredAdmin") == true,
                    usingEnvOverride = json?.optBoolean("usingEnvOverride") == true
                )
            }
        } catch (_: Exception) {
            AdminStatusResult(reachable = false, hasConfiguredAdmin = false, usingEnvOverride = false)
        }
    }

    suspend fun claimAdminPasscode(passcode: String): AdminAuthResult =
        postAdminAuth("/api/admin/claim", passcode)

    suspend fun loginAdmin(passcode: String): AdminAuthResult =
        postAdminAuth("/api/admin/login", passcode)

    private suspend fun postAdminAuth(path: String, passcode: String): AdminAuthResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply { put("passcode", passcode) }
            val req = Request.Builder()
                .url("$baseUrl$path")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val json = runCatching { JSONObject(resp.body?.string().orEmpty()) }.getOrNull()
                val token = json?.optString("token").orEmpty()
                if (resp.isSuccessful && json?.optBoolean("ok") == true && token.isNotBlank()) {
                    AdminAuthResult(ok = true, token = token)
                } else {
                    AdminAuthResult(
                        ok = false,
                        messageAr = json?.optString("message").orEmpty().ifBlank { "تعذر التحقق من رمز الإدارة." }
                    )
                }
            }
        } catch (_: Exception) {
            AdminAuthResult(ok = false, messageAr = "تعذر الاتصال بالخادم. يمكنك المتابعة كطالب دون إنترنت.")
        }
    }

    suspend fun logoutAdmin(token: String) = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/admin/logout")
                .header("Authorization", "Bearer $token")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().close()
        }
    }

    suspend fun fetchAdminCms(token: String): AdminCmsSummary? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$baseUrl/api/admin/cms")
                .header("Authorization", "Bearer $token")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val json = runCatching { JSONObject(resp.body?.string().orEmpty()) }.getOrNull() ?: return@withContext null
                val cms = json.optJSONObject("cms") ?: return@withContext null
                val topicsArr = cms.optJSONArray("topics") ?: JSONArray()
                val qArr = cms.optJSONArray("questions") ?: JSONArray()
                val draftsArr = cms.optJSONArray("aiDrafts") ?: JSONArray()
                val questions = buildList {
                    for (i in 0 until qArr.length()) {
                        val obj = qArr.optJSONObject(i) ?: continue
                        add(
                            AdminQuestionSummary(
                                id = obj.optString("id"),
                                topicId = obj.optString("topicId"),
                                promptAr = obj.optString("promptAr"),
                                status = obj.optString("status", "DRAFT")
                            )
                        )
                    }
                }
                AdminCmsSummary(topicsArr.length(), questions, draftsArr.length())
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun createAdminTopic(
        token: String,
        subjectId: String,
        titleAr: String,
        shortDescAr: String
    ): AdminActionResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("subjectId", subjectId)
                put("titleAr", titleAr)
                put("shortDescAr", shortDescAr)
            }
            val req = Request.Builder()
                .url("$baseUrl/api/admin/topics")
                .header("Authorization", "Bearer $token")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val json = runCatching { JSONObject(resp.body?.string().orEmpty()) }.getOrNull()
                if (resp.isSuccessful && json?.optBoolean("ok") == true) {
                    AdminActionResult(true, "تمت إضافة الموضوع بنجاح.")
                } else {
                    AdminActionResult(false, json?.optString("message").orEmpty().ifBlank { "تعذر إضافة الموضوع." })
                }
            }
        } catch (_: Exception) {
            AdminActionResult(false, "تعذر الاتصال بالخادم.")
        }
    }

    suspend fun togglePublishQuestion(
        token: String,
        questionId: String,
        publish: Boolean
    ): AdminActionResult = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("status", if (publish) "PUBLISHED" else "DRAFT")
            }
            val req = Request.Builder()
                .url("$baseUrl/api/admin/questions/$questionId")
                .header("Authorization", "Bearer $token")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val json = runCatching { JSONObject(resp.body?.string().orEmpty()) }.getOrNull()
                if (resp.isSuccessful && json?.optBoolean("ok") == true) {
                    val status = json.optJSONObject("question")?.optString("status")
                    val msg = if (status == "PUBLISHED") "تم نشر السؤال بنجاح." else "حُفظ السؤال كمسودة بانتظار التحقق."
                    AdminActionResult(true, msg)
                } else {
                    AdminActionResult(false, json?.optString("message").orEmpty().ifBlank { "تعذر تحديث حالة السؤال." })
                }
            }
        } catch (_: Exception) {
            AdminActionResult(false, "تعذر الاتصال بالخادم.")
        }
    }
}
