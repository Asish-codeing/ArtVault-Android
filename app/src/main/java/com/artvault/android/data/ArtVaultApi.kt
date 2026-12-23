package com.artvault.android.data

import okhttp3.JavaNetCookieJar
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import java.util.concurrent.TimeUnit
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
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
data class PaymentRegistrationResponse(val message: String? = null, val detail: String? = null)
data class Drawing(
    val id: Long,
    val title: String,
    val description: String? = null,
    val imageUrl: String,
    val ownerUserId: Long,
    val artistUsername: String,
    val uploadedAt: String? = null
)
data class CommentRequest(val commentText: String)
data class CommentItem(
    val id: Long,
    val drawingId: Long,
    val userId: Long,
    val commentText: String,
    val createdAt: String? = null
)
data class CommentResponse(val message: String? = null, val id: Long? = null, val commentText: String? = null)
data class AdminStatus(val isAdmin: Boolean = false)
data class PaymentRequestItem(
    val id: Long,
    val username: String,
    val email: String,
    val amount: Double? = null,
    val upiTransactionId: String,
    val status: String,
    val submittedAt: String? = null
)
data class ApprovalResponse(val message: String? = null, val userId: Long? = null, val username: String? = null)
data class AdminUser(
    val id: Long,
    val username: String,
    val email: String,
    val role: String,
    val createdAt: String? = null
)
data class MessageResponse(val message: String? = null)
data class ChallengeProgress(val completedTaskKeys: List<String> = emptyList(), val totalXp: Int = 0)
data class ChallengeCompleteRequest(val taskKey: String)
data class ChallengeCompleteResponse(val taskKey: String? = null, val xpAwarded: Int = 0, val totalXp: Int = 0)
data class LeaderboardEntry(val userId: Long, val username: String, val totalXp: Int, val completedChallenges: Int)

interface ArtVaultApi {
    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout(): MessageResponse

    @GET("api/auth/me")
    suspend fun currentUser(): AuthResponse

    @POST("api/payments/request")
    suspend fun requestMembershipRegistration(@Body request: PaymentRegistrationRequest): PaymentRegistrationResponse

    @GET("api/drawings")
    suspend fun drawings(): List<Drawing>

    @GET("api/challenges/me")
    suspend fun myChallengeProgress(): ChallengeProgress

    @POST("api/challenges/complete")
    suspend fun completeChallenge(@Body request: ChallengeCompleteRequest): ChallengeCompleteResponse

    @GET("api/challenges/leaderboard")
    suspend fun challengeLeaderboard(): List<LeaderboardEntry>

    @Multipart
    @POST("api/drawings/upload")
    suspend fun uploadDrawing(
        @Part("title") title: RequestBody,
        @Part("description") description: RequestBody,
        @Part file: MultipartBody.Part
    ): MessageResponse

    @GET("api/comments/{drawingId}")
    suspend fun comments(@Path("drawingId") drawingId: Long): List<CommentItem>

    @POST("api/comments/{drawingId}")
    suspend fun addComment(@Path("drawingId") drawingId: Long, @Body request: CommentRequest): CommentResponse

    @GET("api/payments/admin/requests")
    suspend fun paymentRequests(): List<PaymentRequestItem>

    @POST("api/payments/admin/{id}/approve")
    suspend fun approvePayment(@Path("id") id: Long): ApprovalResponse

    @POST("api/payments/admin/{id}/reject")
    suspend fun rejectPayment(@Path("id") id: Long): PaymentRequestItem

    @GET("api/admin/status")
    suspend fun adminStatus(): AdminStatus

    @GET("api/admin/users")
    suspend fun adminUsers(): List<AdminUser>

    @DELETE("api/drawings/{id}")
    suspend fun deleteDrawing(@Path("id") id: Long): MessageResponse
}

object ApiClient {
    private val cookieManager = CookieManager().apply { setCookiePolicy(CookiePolicy.ACCEPT_ALL) }
    private val client = OkHttpClient.Builder()
        .cookieJar(JavaNetCookieJar(cookieManager))
        // Render's free instance may need time to wake from idle.
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(150, TimeUnit.SECONDS)
        .build()

    val api: ArtVaultApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ArtVaultApi::class.java)
}
