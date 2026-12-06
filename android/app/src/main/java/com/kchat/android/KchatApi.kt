package com.kchat.android

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

data class LoginRequest(val phone_number: String, val password: String)
data class LoginResponse(val success: Boolean = false, val token: String? = null, val username: String? = null, val phone_number: String? = null, val error: String? = null)
data class SessionResponse(val success: Boolean = false, val username: String? = null, val phone_number: String? = null, val error: String? = null)
data class ContactsResponse(val contacts: List<String> = emptyList(), val error: String? = null)
data class BasicResponse(val success: Boolean = false, val error: String? = null)
data class GroupsResponse(val groups: List<KchatGroup> = emptyList(), val error: String? = null)
data class KchatGroup(val id: Long, val name: String, val member_count: Int = 0, val role: String = "member")
data class MessagesResponse(val messages: List<KchatMessage> = emptyList(), val error: String? = null)
data class KchatMessage(val id: String = "", val username: String = "", val text: String = "", val status: String = "", val created_at: String = "")
data class SendMessageRequest(val recipient: String, val text: String)
data class SendMessageResponse(val success: Boolean = false, val message: KchatMessage? = null, val error: String? = null)

interface KchatApi {
    @POST("api/login") suspend fun login(@Body request: LoginRequest): LoginResponse
    @GET("api/session") suspend fun session(@Header("Authorization") bearer: String): SessionResponse
    @GET("api/contacts") suspend fun contacts(@Header("Authorization") bearer: String): ContactsResponse
    @GET("api/groups") suspend fun groups(@Header("Authorization") bearer: String): GroupsResponse
    @GET("api/messages/{username}") suspend fun messages(@Header("Authorization") bearer: String, @Path("username") username: String): MessagesResponse
    @POST("api/messages") suspend fun sendMessage(@Header("Authorization") bearer: String, @Body request: SendMessageRequest): SendMessageResponse
    @POST("api/logout") suspend fun logout(@Header("Authorization") bearer: String): BasicResponse
}

object KchatApiFactory {
    val httpClient: OkHttpClient = OkHttpClient.Builder().build()
    fun create(): KchatApi = Retrofit.Builder()
        .baseUrl(BuildConfig.KCHAT_BASE_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(KchatApi::class.java)
}
