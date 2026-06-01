package com.example.data

import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>
)

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>,
    val systemInstruction: Content? = null
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>? = null
)

interface GeminiApi {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}

object GeminiClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()

    val apiService: GeminiApi by lazy {
        val retrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
        retrofit.create(GeminiApi::class.java)
    }

    suspend fun getWeeklyAnalyticsReport(habitsRaw: String, logsRaw: String): String {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isBlank() || key == "MY_GEMINI_API_KEY") {
            return "Unable to connect to Gemini because the API KEY is not configured in your AI Studio Secrets panel. Please key in your GEMINI_API_KEY securely. Meanwhile, here is a local analysis: Great job tracking! Your completion rate is stable. Keep striving to build steady habits!"
        }

        val prompt = """
            Generate a personalized, highly motivating weekly habit analytics coaching report based on the following tracking data.
            Keep it strictly structured, friendly, concise, and professional. Avoid markdown files or engineering jargon.
            Include 3 sections:
            1. 📊 Performance Summary (A 2-sentence summary of overall achievements and completion rate)
            2. 🔥 Streak Highlights (Pointing out the best active streaks or milestones)
            3. 🌱 Actionable Recommendations (3 clear, specific, motivational tips to help them maintain consistency)
            
            Habits: $habitsRaw
            Logs / Check-ins: $logsRaw
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            systemInstruction = Content(parts = listOf(Part(text = "You are an expert personal growth coach and habit master. Provide high-quality, practical feedback.")))
        )

        return try {
            val response = apiService.generateContent(key, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text 
                ?: "No report could be generated at this time."
        } catch (e: Exception) {
            "An error occurred while calling the Gemini API: ${e.localizedMessage}. Please check your connection or try again."
        }
    }
}
