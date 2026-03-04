package com.example.timeismoney.network

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.POST

data class ChatRequest(
    val model: String,
    val messages: List<Message>
)

data class Message(
    val role: String,
    val content: String
)

data class ChatResponse(
    val choices: List<Choice>
)

data class Choice(
    val message: Message
)

interface OpenAiApiService {
    @POST("chat/completions")
    suspend fun getChatCompletions(@Body request: ChatRequest): ChatResponse
}
