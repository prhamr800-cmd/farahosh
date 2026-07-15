package com.example.data

import android.content.Context
import android.os.Build
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// --- Gemini API Data Classes for Moshi ---
@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig? = null,
    val systemInstruction: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    val mimeType: String,
    val data: String
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val temperature: Float? = null,
    val topP: Float? = null,
    val topK: Int? = null
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>?
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent?
)

interface GeminiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

class AppRepository(private val context: Context) {
    private val appDao = AppDatabase.getDatabase(context).appDao()

    // --- Local DB Operations ---
    val userFlow: Flow<UserEntity?> = appDao.getUserFlow()
    val documentsFlow: Flow<List<DocumentEntity>> = appDao.getAllDocuments()
    val chatMessagesFlow: Flow<List<ChatMessageEntity>> = appDao.getAllChatMessages()
    val transcriptionsFlow: Flow<List<TranscriptionEntity>> = appDao.getAllTranscriptions()

    suspend fun getOrCreateUser(): UserEntity = withContext(Dispatchers.IO) {
        var user = appDao.getUserSync()
        if (user == null) {
            user = UserEntity()
            appDao.insertUser(user)
        }
        user
    }

    suspend fun updateUser(user: UserEntity) = withContext(Dispatchers.IO) {
        appDao.insertUser(user)
    }

    suspend fun saveDocument(doc: DocumentEntity): Int = withContext(Dispatchers.IO) {
        appDao.insertDocument(doc).toInt()
    }

    suspend fun updateDocument(doc: DocumentEntity) = withContext(Dispatchers.IO) {
        appDao.updateDocument(doc)
    }

    suspend fun deleteDocument(id: Int) = withContext(Dispatchers.IO) {
        appDao.deleteDocumentById(id)
    }

    fun getChatMessagesForSessionFlow(chatId: Int): Flow<List<ChatMessageEntity>> {
        return appDao.getChatMessagesForSession(chatId)
    }

    suspend fun saveChatMessage(role: String, message: String, chatId: Int = 0) = withContext(Dispatchers.IO) {
        appDao.insertChatMessage(ChatMessageEntity(role = role, message = message, chatId = chatId))
    }

    suspend fun clearChatMessagesForSession(chatId: Int) = withContext(Dispatchers.IO) {
        appDao.clearChatMessagesForSession(chatId)
    }

    suspend fun clearChat() = withContext(Dispatchers.IO) {
        appDao.clearChat()
    }

    suspend fun saveTranscription(title: String, text: String, type: String) = withContext(Dispatchers.IO) {
        appDao.insertTranscription(TranscriptionEntity(title = title, text = text, type = type))
    }

    suspend fun deleteTranscription(id: Int) = withContext(Dispatchers.IO) {
        appDao.deleteTranscriptionById(id)
    }

    // --- Retrofit & API Setup ---
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val geminiService = retrofit.create(GeminiService::class.java)

    // --- Plan Check & AI Limits ---
    suspend fun checkAndIncrementAiUsage(): Boolean = withContext(Dispatchers.IO) {
        val user = getOrCreateUser()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        var count = user.dailyAiCount
        if (user.lastRequestDate != todayStr) {
            count = 0
        }

        // Check limit based on plan
        val maxLimit = when (user.plan) {
            "FREE" -> 3
            "BRONZE" -> 25
            "SILVER" -> 60
            "GOLD" -> 150
            "DIAMOND" -> Int.MAX_VALUE
            else -> 3
        }

        if (count >= maxLimit) {
            return@withContext false
        }

        val updatedUser = user.copy(
            dailyAiCount = count + 1,
            lastRequestDate = todayStr
        )
        appDao.insertUser(updatedUser)
        return@withContext true
    }

    // --- Gemini Call Helper ---
    suspend fun generateAiContent(
        prompt: String,
        systemInstruction: String? = null,
        audioFile: File? = null,
        audioMimeType: String = "audio/wav"
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val apiKey = BuildConfig.GEMINI_API_KEY
            if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
                return@withContext Result.failure(Exception("کلید API هوش مصنوعی در تنظیمات برنامه ثبت نشده است."))
            }

            // Check limit
            val hasAccess = checkAndIncrementAiUsage()
            if (!hasAccess) {
                return@withContext Result.failure(Exception("محدودیت استفاده روزانه شما از هوش مصنوعی به پایان رسیده است. برای دسترسی بیشتر طرح خود را ارتقا دهید."))
            }

            val parts = mutableListOf<GeminiPart>()
            parts.add(GeminiPart(text = prompt))

            if (audioFile != null && audioFile.exists()) {
                val bytes = audioFile.readBytes()
                val base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP)
                parts.add(GeminiPart(inlineData = GeminiInlineData(mimeType = audioMimeType, data = base64Data)))
            }

            val systemContent = systemInstruction?.let {
                GeminiContent(parts = listOf(GeminiPart(text = it)))
            }

            val request = GeminiRequest(
                contents = listOf(GeminiContent(parts = parts)),
                generationConfig = GeminiGenerationConfig(temperature = 0.4f),
                systemInstruction = systemContent
            )

            val response = geminiService.generateContent(apiKey, request)
            val responseText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "خطا در دریافت پاسخ از سرور هوش مصنوعی"
            Result.success(responseText)
        } catch (e: Exception) {
            Log.e("Repository", "API Error: ${e.message}", e)
            Result.failure(Exception("بروز خطا در برقراری ارتباط با هوش مصنوعی: ${e.localizedMessage ?: "محیط اینترنت قطع است"}"))
        }
    }
}
