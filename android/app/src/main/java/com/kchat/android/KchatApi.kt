package com.kchat.android

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

data class LoginRequest(
    val phone_number: String,
    val password: String
)

data class LoginResponse(
    val success: Boolean = false,
    val token: String? = null,
    val username: String? = null,
    val phone_number: String? = null,
    val error: String? = null
)

data class SessionResponse(
    val success: Boolean = false,
    val username: String? = null,
    val phone_number: String? = null,
    val error: String? = null
)

data class ContactsResponse(
    val contacts: List<String> = emptyList(),
    val error: String? = null
)

data class BasicResponse(
    val success: Boolean = false,
    val error: String? = null
)

interface KchatApi {
    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @GET("api/session")
    suspend fun session(@Header("Authorization") bearer: String): SessionResponse

    @GET("api/contacts")
    suspend fun contacts(@Header("Authorization") bearer: String): ContactsResponse

    @POST("api/logout")
    suspend fun logout(@Header("Authorization") bearer: String): BasicResponse
}

object KchatApiFactory {
    fun create(): KchatApi = Retrofit.Builder()
        .baseUrl(BuildConfig.KCHAT_BASE_URL)
        .client(OkHttpClient.Builder().build())
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(KchatApi::class.java)
}
