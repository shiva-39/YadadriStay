package com.yadadristay.admin

import com.squareup.moshi.Json
import com.yadadristay.data.model.ApiResponse
import com.yadadristay.data.model.Pagination
import com.yadadristay.data.model.User
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import javax.inject.Inject
import javax.inject.Singleton

const val ROLE_ADMIN = "super_admin"

// ---------------------------------------------------------------------------
// Login (OTP, super admin role only)
// ---------------------------------------------------------------------------

data class AdminOtpRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "purpose") val purpose: String = "login",
    @Json(name = "role") val role: String = ROLE_ADMIN
)

data class AdminOtpVerify(
    @Json(name = "phone") val phone: String,
    @Json(name = "code") val code: String,
    @Json(name = "purpose") val purpose: String = "login",
    @Json(name = "role") val role: String = ROLE_ADMIN
)

data class AdminOtpData(
    @Json(name = "phone") val phone: String = "",
    @Json(name = "expiresInSeconds") val expiresInSeconds: Int = 300,
    @Json(name = "resendAfterSeconds") val resendAfterSeconds: Int = 30,
    @Json(name = "smsSent") val smsSent: Boolean = false,
    @Json(name = "devMode") val devMode: Boolean = false,
    @Json(name = "devCode") val devCode: String? = null
)

data class AdminAuthData(
    @Json(name = "user") val user: User,
    @Json(name = "accessToken") val accessToken: String,
    @Json(name = "refreshToken") val refreshToken: String
)

data class AdminMessage(@Json(name = "message") val message: String? = null)

// ---------------------------------------------------------------------------
// Dashboard
// ---------------------------------------------------------------------------

data class AdminDashboardData(
    @Json(name = "stats") val stats: AdminStats = AdminStats(),
    @Json(name = "recent") val recent: AdminRecent = AdminRecent()
)

data class AdminRecent(
    @Json(name = "bookings") val bookings: List<AdminRecentBooking> = emptyList()
)

data class AdminRecentBooking(
    @Json(name = "_id") val id: String = "",
    @Json(name = "bookingId") val bookingNumber: String = "",
    @Json(name = "status") val status: String = "",
    @Json(name = "checkInDate") val checkInDate: String = "",
    @Json(name = "checkOutDate") val checkOutDate: String = "",
    @Json(name = "rooms") val rooms: Int = 1,
    @Json(name = "customer") val customer: AdminPerson? = null,
    @Json(name = "lodge") val lodge: AdminNamed? = null,
    @Json(name = "roomCategory") val roomCategory: AdminNamed? = null
)

data class AdminStats(
    @Json(name = "users") val users: AdminUsersStats = AdminUsersStats(),
    @Json(name = "lodges") val lodges: AdminLodgesStats = AdminLodgesStats(),
    @Json(name = "bookings") val bookings: AdminBookingsStats = AdminBookingsStats(),
    @Json(name = "payments") val payments: AdminPaymentsStats = AdminPaymentsStats(),
    @Json(name = "complaints") val complaints: AdminComplaintsStats = AdminComplaintsStats(),
    @Json(name = "reviews") val reviews: AdminPendingStats = AdminPendingStats(),
    @Json(name = "settlements") val settlements: AdminPendingStats = AdminPendingStats()
)

data class AdminUsersStats(
    @Json(name = "total") val total: Int = 0,
    @Json(name = "customers") val customers: Int = 0,
    @Json(name = "lodgeOwners") val lodgeOwners: Int = 0,
    @Json(name = "pendingLodgeOwners") val pendingLodgeOwners: Int = 0
)

data class AdminLodgesStats(
    @Json(name = "total") val total: Int = 0,
    @Json(name = "approved") val approved: Int = 0,
    @Json(name = "pending") val pending: Int = 0
)

data class AdminBookingsStats(
    @Json(name = "total") val total: Int = 0,
    @Json(name = "confirmed") val confirmed: Int = 0,
    @Json(name = "pendingPayment") val pendingPayment: Int = 0
)

data class AdminPaymentsStats(
    @Json(name = "total") val total: Int = 0,
    @Json(name = "verified") val verified: Int = 0,
    @Json(name = "failed") val failed: Int = 0,
    @Json(name = "totalRevenue") val totalRevenue: Double = 0.0
)

data class AdminComplaintsStats(
    @Json(name = "total") val total: Int = 0,
    @Json(name = "open") val open: Int = 0
)

data class AdminPendingStats(
    @Json(name = "total") val total: Int = 0,
    @Json(name = "pending") val pending: Int = 0
)

// ---------------------------------------------------------------------------
// Lodges
// ---------------------------------------------------------------------------

data class AdminLodgesData(
    @Json(name = "lodges") val lodges: List<AdminLodge> = emptyList(),
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

data class AdminLodge(
    @Json(name = "_id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "status") val status: String = "",
    @Json(name = "address") val address: AdminAddress? = null,
    @Json(name = "owner") val owner: AdminLodgeOwner? = null,
    @Json(name = "roomCount") val roomCount: Int = 0,
    @Json(name = "bookingCount") val bookingCount: Int = 0,
    @Json(name = "roomCategories") val roomCategories: List<AdminRoomCategory> = emptyList(),
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "rejectionReason") val rejectionReason: String? = null
)

data class AdminRoomCategory(
    @Json(name = "_id") val id: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "totalRooms") val totalRooms: Int = 0
)

data class AdminAddress(
    @Json(name = "street") val street: String = "",
    @Json(name = "city") val city: String = "",
    @Json(name = "state") val state: String = "",
    @Json(name = "pincode") val pincode: String = "",
    @Json(name = "landmark") val landmark: String = "",
    @Json(name = "distanceFromTemple") val distanceFromTemple: Double? = null
)

data class AdminLodgeOwner(
    @Json(name = "fullName") val fullName: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "email") val email: String? = null,
    @Json(name = "verificationStatus") val verificationStatus: String? = null
)

data class AdminRejectLodgeRequest(
    @Json(name = "reason") val reason: String
)

data class AdminStatusRequest(
    @Json(name = "status") val status: String
)

// ---------------------------------------------------------------------------
// Payments
// ---------------------------------------------------------------------------

data class AdminPaymentsData(
    @Json(name = "payments") val payments: List<AdminPayment> = emptyList(),
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

data class AdminPayment(
    @Json(name = "_id") val id: String = "",
    @Json(name = "amount") val amount: Double = 0.0,
    @Json(name = "status") val status: String = "",
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "customer") val customer: AdminPerson? = null,
    @Json(name = "booking") val booking: AdminPaymentBooking? = null,
    @Json(name = "lodge") val lodge: AdminNamed? = null,
    @Json(name = "gateway") val gateway: AdminGatewayInfo? = null
)

data class AdminGatewayInfo(
    @Json(name = "provider") val provider: String? = null,
    @Json(name = "orderId") val orderId: String? = null,
    @Json(name = "paymentId") val paymentId: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "failureReason") val failureReason: String? = null
)

data class AdminPerson(
    @Json(name = "fullName") val fullName: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "email") val email: String? = null
)

data class AdminPaymentBooking(
    @Json(name = "bookingId") val bookingNumber: String = "",
    @Json(name = "checkInDate") val checkInDate: String = "",
    @Json(name = "checkOutDate") val checkOutDate: String = ""
)

data class AdminNamed(
    @Json(name = "_id") val id: String = "",
    @Json(name = "name") val name: String = ""
)

// ---------------------------------------------------------------------------
// Users
// ---------------------------------------------------------------------------

data class AdminUsersData(
    @Json(name = "users") val users: List<AdminUser> = emptyList(),
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

data class AdminUser(
    @Json(name = "_id") val id: String = "",
    @Json(name = "fullName") val fullName: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "email") val email: String? = null,
    @Json(name = "role") val role: String = "customer",
    @Json(name = "isActive") val isActive: Boolean = true,
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "businessName") val businessName: String? = null,
    @Json(name = "verificationStatus") val verificationStatus: String? = null,
    @Json(name = "lodgeCount") val lodgeCount: Int = 0,
    @Json(name = "totalBookings") val totalBookings: Int = 0,
    @Json(name = "totalSpent") val totalSpent: Double = 0.0
)

data class AdminUserUpdateRequest(
    @Json(name = "isActive") val isActive: Boolean? = null,
    @Json(name = "role") val role: String? = null
)

// ---------------------------------------------------------------------------
// Lodge owner approvals
// ---------------------------------------------------------------------------

data class AdminOwnersData(
    @Json(name = "owners") val owners: List<AdminOwner> = emptyList(),
    @Json(name = "pagination") val pagination: Pagination = Pagination()
)

data class AdminOwner(
    @Json(name = "_id") val id: String = "",
    @Json(name = "fullName") val fullName: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "email") val email: String? = null,
    @Json(name = "businessName") val businessName: String? = null,
    @Json(name = "verificationStatus") val verificationStatus: String = "pending",
    @Json(name = "verificationNotes") val verificationNotes: String? = null,
    @Json(name = "lodgeCount") val lodgeCount: Int = 0,
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "verifiedAt") val verifiedAt: String? = null
)

data class AdminOwnerVerificationRequest(
    @Json(name = "action") val action: String,
    @Json(name = "notes") val notes: String? = null,
    @Json(name = "reason") val reason: String? = null
)

// ---------------------------------------------------------------------------
// Settings
// ---------------------------------------------------------------------------

data class AdminSettingsData(
    @Json(name = "settings") val settings: AdminSettings = AdminSettings()
)

data class AdminSettings(
    @Json(name = "business") val business: AdminBusinessSettings = AdminBusinessSettings()
)

data class AdminBusinessSettings(
    @Json(name = "businessName") val businessName: String = ""
)

data class AdminBusinessUpdate(
    @Json(name = "businessName") val businessName: String
)

data class AdminSettingsUpdate(
    @Json(name = "business") val business: AdminBusinessUpdate
)

// ---------------------------------------------------------------------------
// Service
// ---------------------------------------------------------------------------

interface AdminApiService {
    @POST("auth/otp/request")
    suspend fun requestOtp(@Body body: AdminOtpRequest): Response<ApiResponse<AdminOtpData>>

    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body body: AdminOtpVerify): Response<ApiResponse<AdminAuthData>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<AdminMessage>>

    @GET("admin/dashboard")
    suspend fun dashboard(): Response<ApiResponse<AdminDashboardData>>

    @GET("admin/lodges")
    suspend fun lodges(
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<AdminLodgesData>>

    @PUT("admin/lodges/{id}/approve")
    suspend fun approveLodge(@Path("id") id: String): Response<ApiResponse<AdminMessage>>

    @PUT("admin/lodges/{id}/reject")
    suspend fun rejectLodge(
        @Path("id") id: String,
        @Body body: AdminRejectLodgeRequest
    ): Response<ApiResponse<AdminMessage>>

    @PUT("admin/lodges/{id}/status")
    suspend fun updateLodgeStatus(
        @Path("id") id: String,
        @Body body: AdminStatusRequest
    ): Response<ApiResponse<AdminMessage>>

    @GET("admin/payments")
    suspend fun payments(@Query("limit") limit: Int = 100): Response<ApiResponse<AdminPaymentsData>>

    @GET("admin/users")
    suspend fun users(
        @Query("search") search: String? = null,
        @Query("role") role: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<ApiResponse<AdminUsersData>>

    @PUT("admin/users/{id}")
    suspend fun updateUser(
        @Path("id") id: String,
        @Body body: AdminUserUpdateRequest
    ): Response<ApiResponse<AdminMessage>>

    @GET("admin/owners")
    suspend fun owners(
        @Query("status") status: String? = null,
        @Query("search") search: String? = null,
        @Query("limit") limit: Int = 100
    ): Response<ApiResponse<AdminOwnersData>>

    @PUT("admin/owners/{id}/verification")
    suspend fun updateOwnerVerification(
        @Path("id") id: String,
        @Body body: AdminOwnerVerificationRequest
    ): Response<ApiResponse<AdminMessage>>

    @GET("settings")
    suspend fun settings(): Response<ApiResponse<AdminSettingsData>>

    @PUT("settings")
    suspend fun updateSettings(@Body body: AdminSettingsUpdate): Response<ApiResponse<AdminSettingsData>>
}

@Singleton
class AdminApi @Inject constructor(retrofit: Retrofit) {
    val service: AdminApiService = retrofit.create(AdminApiService::class.java)

    /** Reads the backend `code` and `message` from an error body once. */
    fun parseError(response: Response<*>): Pair<String?, String> {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        var message: String? = null
        var code: String? = null
        if (!raw.isNullOrBlank()) {
            runCatching { org.json.JSONObject(raw) }.getOrNull()?.let { json ->
                message = json.optString("message").takeIf { it.isNotBlank() }
                code = json.optString("code").takeIf { it.isNotBlank() }
            }
        }
        val fallback = when (response.code()) {
            401 -> "Your session expired. Please log in again."
            403 -> "This account is not allowed to use the admin app."
            429 -> "Too many requests. Please wait and try again."
            else -> "Request failed (${response.code()}). Please try again."
        }
        return code to (message ?: fallback)
    }

    /** Reads the backend `message` from an error body, with a plain fallback. */
    fun errorMessage(response: Response<*>): String = parseError(response).second
}
