package com.artvault.android.data

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.Request
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.util.concurrent.TimeUnit
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query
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
data class CompanionChatMessage(val role: String, val content: String)
data class CompanionChatRequest(
    val botName: String,
    val message: String,
    val history: List<CompanionChatMessage> = emptyList()
)
data class CompanionChatResponse(val reply: String)
data class LikeStatus(val count: Int = 0, val liked: Boolean = false)
data class MembershipStatus(val active: Boolean = false, val plan: String = "YEARLY", val price: Double = 20.0, val startsAt: String? = null, val expiresAt: String? = null)
data class MembershipSubmission(val transactionId: String)
data class MembershipRequestResult(val id: Long, val status: String, val plan: String, val amount: Double, val submittedAt: String? = null)
data class MembershipPaymentRequestItem(val id: Long, val userId: Long, val username: String, val plan: String, val amount: Double, val transactionId: String, val status: String, val submittedAt: String? = null, val reviewedAt: String? = null, val reviewedByUserId: Long? = null)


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

data class TeamEligibleUser(val id: Long, val username: String)
data class TeamMemberItem(val userId: Long, val username: String, val joinedAt: String? = null)
data class TeamItem(val id: Long, val name: String, val description: String = "", val leaderUserId: Long, val leader: String, val memberCount: Int = 0, val maxMembers: Int = 15, val totalCapacity: Int = 16, val members: List<TeamMemberItem> = emptyList(), val createdAt: String? = null)
data class TeamEnvelope(val team: TeamItem? = null)
data class TeamRequest(val name: String, val description: String = "")
data class TeamInvitationItem(val id: Long, val teamId: Long, val teamName: String, val invitedByUserId: Long, val status: String, val createdAt: String? = null)
data class TeamInvitationResponse(val accept: Boolean)
data class TeamReactionItem(val emoji: String, val count: Long, val reactedByMe: Boolean = false)
data class TeamMessageItem(val id: Long, val senderUserId: Long, val sender: String, val body: String, val createdAt: String? = null, val channel: String = "general", val parentMessageId: Long? = null, val imageUrl: String? = null, val replyCount: Long = 0, val reactions: List<TeamReactionItem> = emptyList())
data class TeamMessageRequest(val body: String, val channel: String = "general", val parentMessageId: Long? = null)
data class TeamReactionRequest(val emoji: String)
data class TeamReactionResponse(val messageId: Long, val reactions: List<TeamReactionItem> = emptyList())
data class TeamMatchItem(val id: Long, val opponent: String, val result: String, val points: Int, val playedAt: String? = null)
data class TeamMatchRequest(val opponent: String, val result: String, val points: Int = 0, val playedAt: String? = null)
data class TeamActivityItem(val id: Long, val actorUserId: Long, val actor: String, val action: String, val details: String = "", val createdAt: String? = null)
data class TeamLeaderboardItem(val teamId: Long, val teamName: String, val leader: String, val matches: Int, val points: Long, val wins: Long)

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


    @GET("api/membership/me")
    suspend fun membershipStatus(): MembershipStatus

    @POST("api/membership/request")
    suspend fun submitMembershipRequest(@Body request: MembershipSubmission): MembershipRequestResult

    @GET("api/membership/admin/requests")
    suspend fun membershipPaymentRequests(): List<MembershipPaymentRequestItem>

    @POST("api/membership/admin/{id}/approve")
    suspend fun approveMembershipRequest(@Path("id") id: Long): MembershipPaymentRequestItem

    @POST("api/membership/admin/{id}/reject")
    suspend fun rejectMembershipRequest(@Path("id") id: Long): MembershipPaymentRequestItem

    // Registration is not created here; the account is created only after admin payment approval.
    @POST("api/payments/request")
    suspend fun submitPaymentRequest(@Body request: PaymentRequestSubmission): PaymentRequestItem

    @POST("api/ai/generate")
    suspend fun generateAi(@Body request: AiRequest): AiResponse

    @POST("api/companion/chat")
    suspend fun companionChat(@Body request: CompanionChatRequest): CompanionChatResponse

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

    @GET("api/teams")
    suspend fun teams(): List<TeamItem>
    @GET("api/teams/me")
    suspend fun myTeam(): TeamEnvelope
    @POST("api/teams")
    suspend fun createTeam(@Body request: TeamRequest): TeamItem
    @GET("api/teams/invitations/me")
    suspend fun myTeamInvitations(): List<TeamInvitationItem>
    @GET("api/teams/{teamId}/eligible-users")
    suspend fun eligibleTeamUsers(@Path("teamId") teamId: Long, @Query("q") query: String? = null): List<TeamEligibleUser>
    @POST("api/teams/{teamId}/invitations/{userId}")
    suspend fun inviteToTeam(@Path("teamId") teamId: Long, @Path("userId") userId: Long): MessageResponse
    @POST("api/teams/invitations/{invitationId}/respond")
    suspend fun respondToTeamInvitation(@Path("invitationId") invitationId: Long, @Body request: TeamInvitationResponse): MessageResponse
    @PUT("api/teams/{teamId}")
    suspend fun updateTeam(@Path("teamId") teamId: Long, @Body request: TeamRequest): TeamItem
    @DELETE("api/teams/{teamId}/members/{userId}")
    suspend fun removeTeamMember(@Path("teamId") teamId: Long, @Path("userId") userId: Long): MessageResponse
    @POST("api/teams/{teamId}/leave")
    suspend fun leaveTeam(@Path("teamId") teamId: Long): MessageResponse
    @DELETE("api/teams/{teamId}")
    suspend fun deleteTeam(@Path("teamId") teamId: Long): MessageResponse
    @GET("api/teams/{teamId}/messages")
    suspend fun teamMessages(@Path("teamId") teamId: Long, @Query("channel") channel: String = "general", @Query("parentId") parentId: Long? = null): List<TeamMessageItem>
    @POST("api/teams/{teamId}/messages")
    suspend fun sendTeamMessage(@Path("teamId") teamId: Long, @Body request: TeamMessageRequest): TeamMessageItem
    @POST("api/teams/{teamId}/messages/{messageId}/reactions")
    suspend fun toggleTeamMessageReaction(@Path("teamId") teamId: Long, @Path("messageId") messageId: Long, @Body request: TeamReactionRequest): TeamReactionResponse
    @Multipart
    @POST("api/teams/{teamId}/messages/attachment")
    suspend fun uploadTeamMessageAttachment(
        @Path("teamId") teamId: Long,
        @Part file: MultipartBody.Part,
        @Part("channel") channel: RequestBody,
        @Part("caption") caption: RequestBody,
        @Part("parentMessageId") parentMessageId: RequestBody? = null
    ): TeamMessageItem
    @GET("api/teams/{teamId}/matches")
    suspend fun teamMatches(@Path("teamId") teamId: Long): List<TeamMatchItem>
    @POST("api/teams/{teamId}/matches")
    suspend fun addTeamMatch(@Path("teamId") teamId: Long, @Body request: TeamMatchRequest): TeamMatchItem
    @GET("api/teams/{teamId}/activity")
    suspend fun teamActivity(@Path("teamId") teamId: Long): List<TeamActivityItem>
    @GET("api/teams/leaderboard")
    suspend fun teamLeaderboard(): List<TeamLeaderboardItem>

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
    private lateinit var httpClient: OkHttpClient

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
        httpClient = client

        apiInstance = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ArtVaultApi::class.java)
    }

    fun observeTeamMessages(teamId: Long, channel: String, onChange: () -> Unit): EventSource {
        check(::httpClient.isInitialized) { "ApiClient must be initialized before observing team messages." }
        val request = Request.Builder()
            .url("${BASE_URL}api/teams/${teamId}/messages/events?channel=${channel}")
            .get()
            .build()
        val streamingClient = httpClient.newBuilder().readTimeout(0, TimeUnit.MILLISECONDS).build()
        return EventSources.createFactory(streamingClient).newEventSource(request, object : EventSourceListener() {
            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                if (type == "team-chat") onChange()
            }
        })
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
