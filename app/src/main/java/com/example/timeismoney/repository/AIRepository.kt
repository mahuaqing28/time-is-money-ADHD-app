package com.example.timeismoney.repository

import com.example.timeismoney.BuildConfig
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

// 用于解析 Do It Now 结果的数据类
data class DoItNowResult(
    val taskId: Int,
    val reason: String
)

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

    // ================= 功能 2: Do It Now (立刻行动) =================

    /**
     * @param allTasks 任务列表
     * @param userState 用户输入的状态 (如: "有点累")
     * @param freeTimeDuration 用户输入的空闲时长 (如: "1小时")
     * @param currentTimeString 系统当前时间 (如: "周五 20:00")
     */
    suspend fun getDoItNowTask(
        allTasks: List<Task>,
        userState: String,
        freeTimeDuration: String,
        currentTimeString: String
    ): Result<DoItNowResult?> {
        return try {
            val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

            // 1. 构造更详细的任务上下文 (包含 DDL 和 描述)
            val tasksContext = allTasks.joinToString("\n") { task ->
                val ddl = task.deadline?.let { sdf.format(Date(it)) } ?: "无截止"
                val desc = if (!task.description.isNullOrEmpty()) "备注: ${task.description}" else ""
                "[ID: ${task.id}] 任务: ${task.title} (截止: $ddl) $desc"
            }

            // 2. 构造 Prompt
            val systemPrompt = """
                你是一个计算机科学与技术专业大学生的智能时间管理助手。
                你的任务是根据用户的当前状态、空闲时间和任务列表，**只推荐唯一一个**最适合现在立刻去做的任务。
                
                思考逻辑：
                1. CS专业相关性：如果是学习状态，优先推荐编程、算法、课程相关任务。
                2. 截止时间：如有即将过期的任务，优先级最高。
                3. 精力匹配：如果用户累了，推荐简单机械的任务（如整理、提交表格）；如果精力充沛，推荐高认知负荷任务（如写代码）。
                4. 耗时匹配：任务预估耗时不能明显超过用户的空闲时间。
                
                **输出要求：**
                请严格只返回一个 JSON 对象，格式如下，不要包含任何 Markdown 标记：
                { "taskId": 123, "reason": "理由简述（一句话，语气亲切）" }
            """.trimIndent()

            val userPrompt = """
                当前时间：$currentTimeString
                用户状态：$userState
                可用空闲时长：$freeTimeDuration
                
                待选任务列表：
                $tasksContext
                
                请给出立刻行动的建议：
            """.trimIndent()

            val request = ChatRequest(
                model = "qwen-flash",
                messages = listOf(
                    Message("system", systemPrompt),
                    Message("user", userPrompt)
                )
            )

            val response = openAiApiService.getChatCompletions(request)

            if (response.choices.isNotEmpty()) {
                val content = response.choices[0].message.content

                // 3. 正则提取 JSON 对象 { ... }
                val pattern = Pattern.compile("\\{.*\\}", Pattern.DOTALL)
                val matcher = pattern.matcher(content)

                if (matcher.find()) {
                    val jsonString = matcher.group()
                    val result = Gson().fromJson(jsonString, DoItNowResult::class.java)

                    // 校验任务是否存在
                    val exists = allTasks.any { it.id == result.taskId }
                    if (exists) {
                        Result.success(result)
                    } else {
                        Result.failure(Exception("AI 推荐了不存在的任务 ID"))
                    }
                } else {
                    Result.failure(Exception("无法从 AI 回复中解析 JSON"))
                }
            } else {
                Result.failure(Exception("AI 响应为空"))
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }
}