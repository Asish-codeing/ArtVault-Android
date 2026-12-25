package com.artvault.android.data

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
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
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

private const val BASE_URL = "https://artvault-backend-w0nl.onrender.com/"

data class FreeFireRegistrationRequest(
    val leaderGameName: String,
    val leaderEmail: String,
    val memberTwoId: String,
    val memberThreeId: String,
    val memberFourId: String,
    val upiTransactionId: String
)
data class FreeFireRegistration(
    val id: Long,
    val leaderGameName: String,
    val leaderEmail: String,
    val memberTwoId: String,
    val memberThreeId: String,
    val memberFourId: String,
    val amount: Double? = null,
    val upiTransactionId: String,
    val status: String,
    val submittedAt: String? = null
)

data class LoginRequest(val identity: String, val password: String)
data class RegisterRequest(
    val username: String,
    val email: String,
    val password: String
)
data class AuthResponse(
    val message: String? = null,
    val username: String? = null,
    val role: String? = null,
    val userId: Long? = null
)
data class PaymentRegistrationResponse(val message: String? = null, val detail: String? = null)
data class PaymentRequestSubmission(
    val username: String,
    val email: String,
    val password: String,
    val upiTransactionId: String
)
data class AiRequest(
    val mode: String,
    val prompt: String,
    val imageBase64: String? = null,
    val mimeType: String? = null
)
data class AiResponse(
    val text: String? = null,
    val imageBase64: String? = null,
    val mimeType: String? = null
)
data class LikeStatus(val count: Int = 0, val liked: Boolean = false)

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
data class AdminStatus(val isAdmin: Boolean = false, val isOwner: Boolean = false)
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
    val isOwner: Boolean = false,
    val createdAt: String? = null
)
data class UserRoleUpdateRequest(val role: String)
data class MessageResponse(val message: String? = null)
data class ChallengeProgress(val completedTaskKeys: List<String> = emptyList(), val totalXp: Int = 0, val weeklyXp: Int = 0, val lifetimeXp: Int = 0, val weekStart: String? = null)
data class ChallengeCompleteRequest(val taskKey: String)
data class ChallengeCompleteResponse(val taskKey: String? = null, val xpAwarded: Int = 0, val totalXp: Int = 0, val weeklyXp: Int = 0, val lifetimeXp: Int = 0)
data class LeaderboardEntry(val userId: Long, val username: String, val totalXp: Int, val completedChallenges: Int)

interface ArtVaultApi {
    @POST("api/tournaments/freefire/register")
    suspend fun registerFreeFireTeam(@Body request: FreeFireRegistrationRequest): FreeFireRegistration

    @GET("api/tournaments/freefire/admin/registrations")
    suspend fun freeFireRegistrations(): List<FreeFireRegistration>

    @POST("api/tournaments/freefire/admin/{id}/approve")
    suspend fun approveFreeFireTeam(@retrofit2.http.Path("id") id: Long): FreeFireRegistration

    @POST("api/tournaments/freefire/admin/{id}/reject")
    suspend fun rejectFreeFireTeam(@retrofit2.http.Path("id") id: Long): FreeFireRegistration

    @POST("api/tournaments/freefire/admin/{id}/resend-confirmation")
    suspend fun resendFreeFireConfirmation(@Path("id") id: Long): FreeFireRegistration

    @DELETE("api/tournaments/freefire/admin/{id}")
    suspend fun deleteFreeFireRegistration(@Path("id") id: Long): MessageResponse

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout(): MessageResponse

    @GET("api/auth/me")
    suspend fun currentUser(): AuthResponse

    // Registration is not created here; the account is created only after admin payment approval.
    @POST("api/payments/request")
    suspend fun submitPaymentRequest(@Body request: PaymentRequestSubmission): PaymentRequestItem

    @POST("api/ai/generate")
    suspend fun generateAi(@Body request: AiRequest): AiResponse

    @GET("api/drawings")
    suspend fun drawings(): List<Drawing>

    @GET("api/likes/{drawingId}")
    suspend fun likeStatus(@Path("drawingId") drawingId: Long): LikeStatus

    @POST("api/likes/{drawingId}")
    suspend fun toggleLike(@Path("drawingId") drawingId: Long): LikeStatus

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

    @PUT("api/admin/users/{id}/role")
    suspend fun updateUserRole(@Path("id") id: Long, @Body request: UserRoleUpdateRequest): MessageResponse

    @DELETE("api/admin/users/{id}")
    suspend fun deleteUserAccount(@Path("id") id: Long): MessageResponse

    @DELETE("api/drawings/{id}")
    suspend fun deleteDrawing(@Path("id") id: Long): MessageResponse
}

private class PersistentCookieJar(context: Context) : CookieJar {
    private val preferences: SharedPreferences =
        context.getSharedPreferences("artvault_http_session", Context.MODE_PRIVATE)
    private val lock = Any()
    private var cookies: List<Cookie> = readCookies()

    override fun saveFromResponse(url: HttpUrl, newCookies: List<Cookie>) {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val updated = cookies.filter { it.expiresAt > now && newCookies.none { fresh ->
                fresh.name == it.name && fresh.domain == it.domain && fresh.path == it.path
            } } + newCookies.filter { it.expiresAt > now }
            cookies = updated
            writeCookies(updated)
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(lock) {
        cookies = cookies.filter { it.expiresAt > System.currentTimeMillis() }
        writeCookies(cookies)
        cookies.filter { it.matches(url) }
    }

    fun clear() = synchronized(lock) {
        cookies = emptyList()
        preferences.edit().remove("cookies").apply()
    }

    private fun readCookies(): List<Cookie> {
        val raw = preferences.getString("cookies", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val builder = Cookie.Builder()
                        .name(item.getString("name"))
                        .value(item.getString("value"))
                        .path(item.optString("path", "/"))
                    if (item.optBoolean("hostOnly", false)) {
                        builder.hostOnlyDomain(item.getString("domain"))
                    } else {
                        builder.domain(item.getString("domain"))
                    }
                    if (item.has("expiresAt")) builder.expiresAt(item.getLong("expiresAt"))
                    if (item.optBoolean("secure")) builder.secure()
                    if (item.optBoolean("httpOnly")) builder.httpOnly()
                    builder.build().takeIf { it.expiresAt > System.currentTimeMillis() }?.let(::add)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeCookies(values: List<Cookie>) {
        val array = JSONArray()
        values.forEach { cookie ->
            array.put(JSONObject().apply {
                put("name", cookie.name)
                put("value", cookie.value)
                put("domain", cookie.domain)
                put("path", cookie.path)
                put("hostOnly", cookie.hostOnly)
                put("expiresAt", cookie.expiresAt)
                put("secure", cookie.secure)
                put("httpOnly", cookie.httpOnly)
            })
        }
        preferences.edit().putString("cookies", array.toString()).apply()
    }
}

object ApiClient {
    private lateinit var cookieJar: PersistentCookieJar
    private lateinit var apiInstance: ArtVaultApi

    fun initialize(context: Context) {
        if (::apiInstance.isInitialized) return
        cookieJar = PersistentCookieJar(context.applicationContext)
        val client = OkHttpClient.Builder()
            .cookieJar(cookieJar)
            // Render's free instance may need time to wake from idle.
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(150, TimeUnit.SECONDS)
            .build()

        apiInstance = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ArtVaultApi::class.java)
    }

    val api: ArtVaultApi
        get() {
            check(::apiInstance.isInitialized) { "ApiClient must be initialized before use." }
            return apiInstance
        }

    fun clearSession() {
        if (::cookieJar.isInitialized) cookieJar.clear()
    }
}
