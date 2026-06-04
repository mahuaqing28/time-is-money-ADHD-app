package com.example.timeismoney.repository

import com.example.timeismoney.data.AnalyzeMutteringsResult
import com.example.timeismoney.BuildConfig
import com.example.timeismoney.data.Muttering
import com.example.timeismoney.data.MutteringAnalysisResult
import com.example.timeismoney.data.Task
import com.example.timeismoney.network.ChatRequest
import com.example.timeismoney.network.Message
import com.example.timeismoney.network.OpenAiApiService
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

class AIRepository {

    // 请确保 local.properties 里配置了 AI_API_KEY
    private val API_KEY = BuildConfig.AI_API_KEY

    // 拦截器：添加 Authorization 头
    private val authInterceptor = Interceptor { chain ->
        val originalRequest = chain.request()
        val newRequest = originalRequest.newBuilder()
            .header("Authorization", "Bearer $API_KEY")
            .header("Content-Type", "application/json")
            .build()
        chain.proceed(newRequest)
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // 构建 Retrofit 服务
    private val openAiApiService: OpenAiApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1/") // Qwen Base URL
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenAiApiService::class.java)
    }

    // ================= 功能 1: Top 5 重点任务 =================

    suspend fun getTop5ImportantTasks(allTasks: List<Task>): Result<List<Task>> {
        return try {
            // 构造上下文，包含 ID、标题、描述
            val promptContext = allTasks.joinToString("\n") {
                "[ID: ${it.id}] Title: ${it.title}, Desc: ${it.description ?: "无"}"
            }

            val systemPrompt = """
                You are an AI assistant for a Computer Science student. 
                Based on the following list of tasks (including titles and descriptions), select the top 5 most important tasks based on academic priority and deadline urgency.
                Return ONLY a JSON integer array of their IDs, e.g., [2, 1, 5]. Do not include any explanation.
            """.trimIndent()

            val request = ChatRequest(
                model = "qwen-flash",
                messages = listOf(
                    Message("system", systemPrompt),
                    Message("user", "Tasks:\n$promptContext")
                )
            )

            val response = openAiApiService.getChatCompletions(request)

            if (response.choices.isNotEmpty()) {
                val content = response.choices[0].message.content
                // 提取 JSON 数组 [ ... ]
                val pattern = Pattern.compile("\\[.*?\\]", Pattern.DOTALL)
                val matcher = pattern.matcher(content)

                if (matcher.find()) {
                    val jsonArrayString = matcher.group()
                    val type = object : TypeToken<List<Int>>() {}.type
                    val taskIds = Gson().fromJson<List<Int>>(jsonArrayString, type)

                    // 映射回 Task 对象并保持顺序
                    val taskMap = allTasks.associateBy { it.id }
                    val sortedTasks = taskIds.mapNotNull { taskMap[it] }
                    Result.success(sortedTasks)
                } else {
                    Result.success(emptyList()) // 解析失败，返回空列表
                }
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    // ================= 功能 2: 碎碎念自动整理 (Midnight Agent) =================

    suspend fun analyzeMutterings(
        mutterings: List<Muttering>
    ): Result<AnalyzeMutteringsResult> {
        return try {
            // 1. 构造碎碎念上下文
            val mutteringContext = mutterings.joinToString("\n") {
                "[ID: ${it.id}] 内容: ${it.rawContent}"
            }

            val systemPrompt = """
            你是一个计算机专业大学生的思维管家。现在有用户今日的碎碎念列表。

            **分类规则：**
            1. BREAKPOINT: 用户记录的卡点、待继续点、下一步动作。
            2. IDEA: 独立的新想法（对知识的理解、技术、学校、探索、对待事件观点相关）。
            3. NOISE: 琐事、废话或无意义记录。
            4. EMOTION: 纯粹的情绪宣泄。

            **任务：**
            1. 识别每条碎碎念的分类。
            2. 给 IDEA 和 BREAKPOINT 评分（0-100）。

            **输出要求：**
            只返回一个 JSON 数组，格式如下：
            [{"id": 1, "category": "BREAKPOINT", "relatedTaskId": null, "priorityScore": 85, "summary": "xxx"}]
        """.trimIndent()

            val request = ChatRequest(
                model = "qwen-flash",
                messages = listOf(
                    Message("system", systemPrompt),
                    Message("user", "碎碎念：\n$mutteringContext")
                )
            )

            val response = openAiApiService.getChatCompletions(request)
            val content = response.choices.getOrNull(0)?.message?.content ?: ""

            // 正则提取 JSON 数组
            val pattern = Pattern.compile("\\[.*?\\]", Pattern.DOTALL)
            val matcher = pattern.matcher(content)

            if (matcher.find()) {
                val jsonArrayString = matcher.group()
                val type = object : TypeToken<List<MutteringAnalysisResult>>() {}.type
                val results = Gson().fromJson<List<MutteringAnalysisResult>>(jsonArrayString, type)
                val emotionSummary = summarizeEmotionMutterings(mutterings, results).getOrNull()
                Result.success(
                    AnalyzeMutteringsResult(
                        analysisList = results,
                        emotionSummary = emotionSummary
                    )
                )
            } else {
                Result.failure(Exception("AI 回复格式错误"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun summarizeEmotionMutterings(
        mutterings: List<Muttering>,
        analysisList: List<MutteringAnalysisResult>
    ): Result<String?> {
        val emotionMutterings = analysisList
            .filter { it.category == "EMOTION" }
            .mapNotNull { analysis -> mutterings.find { it.id == analysis.id } }

        if (emotionMutterings.isEmpty()) {
            return Result.success(null)
        }

        return try {
            val emotionContext = emotionMutterings.joinToString("\n") {
                "- ${it.rawContent}"
            }

            val request = ChatRequest(
                model = "qwen-flash",
                messages = listOf(
                    Message(
                        "system",
                        """
                        你是一个温和、简洁的情绪整理助手。
                        请把用户这一批情绪类碎碎念总结成一句中文反馈。
                        要求：
                        1. 只输出一句话。
                        2. 可以使用 1-2 个 emoji。
                        3. 不要说教，不要分点，不要使用 Markdown。
                        4. 语气像理解用户当下状态的陪伴式反馈。
                        """.trimIndent()
                    ),
                    Message("user", "请总结下面这些情绪碎碎念：\n$emotionContext")
                )
            )

            val response = openAiApiService.getChatCompletions(request)
            val content = response.choices.getOrNull(0)?.message?.content?.trim().orEmpty()
            Result.success(content.ifBlank { null })
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
