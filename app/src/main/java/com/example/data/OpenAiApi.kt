package com.example.data

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.HeaderMap
import retrofit2.http.POST
import retrofit2.http.Url

data class ChatRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val temperature: Double? = null,
    val max_tokens: Int? = null,
    val max_completion_tokens: Int? = null
)

data class ChatMessage(
    val role: String,
    val content: String
)

data class ChatResponse(
    val choices: List<Choice>?,
    val usage: Usage?,
    val error: Any?
)

data class Choice(
    val message: ChatMessage?,
    val finish_reason: String?
)

data class Usage(
    val prompt_tokens: Int?,
    val completion_tokens: Int?,
    val prompt_tokens_details: PromptTokensDetails?
)

data class PromptTokensDetails(
    val cached_tokens: Int?
)

data class ModelsResponse(
    val data: List<ModelItem>?,
    val models: List<Any>?
)

data class ModelItem(
    val id: String?,
    val name: String?
)

interface OpenAiApi {
    @POST
    suspend fun chatCompletions(
        @Url url: String,
        @HeaderMap headers: Map<String, String>,
        @Body request: ChatRequest
    ): Response<ChatResponse>

    @GET
    suspend fun getModels(
        @Url url: String,
        @HeaderMap headers: Map<String, String>
    ): Response<ResponseBody>
}
