package com.artvault.android.data

import okhttp3.JavaNetCookieJar
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.net.CookieManager
import java.net.CookiePolicy

private const val BASE_URL = "https://artvault-backend-w0nl.onrender.com/"

data class LoginRequest(val identity: String, val password: String)
data class PaymentRegistrationRequest(
    val username: String,
    val email: String,
    val password: String,
    val upiTransactionId: String
)
data class AuthResponse(
    val message: String? = null,
    val username: String? = null,
    val role: String? = null,
    val userId: Long? = null
)
data class PaymentRegistrationResponse(
    val message: String? = null,
    val detail: String? = null
)

interface ArtVaultApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/payments/request")
    suspend fun requestMembershipRegistration(
        @Body request: PaymentRegistrationRequest
    ): PaymentRegistrationResponse

    @GET("api/auth/me")
    suspend fun currentUser(): AuthResponse
}

object ApiClient {
    private val cookieManager = CookieManager().apply {
        setCookiePolicy(CookiePolicy.ACCEPT_ALL)
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(JavaNetCookieJar(cookieManager))
        .build()

    val api: ArtVaultApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ArtVaultApi::class.java)
}
