package com.yadadristay.owner

import com.squareup.moshi.Json
import com.yadadristay.data.model.ApiResponse
import com.yadadristay.data.model.User
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import javax.inject.Inject
import javax.inject.Singleton

// ---------------------------------------------------------------------------
// Login (OTP, lodge owner role only)
// ---------------------------------------------------------------------------

data class OwnerOtpRequest(
    @Json(name = "phone") val phone: String,
    @Json(name = "purpose") val purpose: String = "login",
    @Json(name = "role") val role: String = ROLE_OWNER
)

data class OwnerOtpVerify(
    @Json(name = "phone") val phone: String,
    @Json(name = "code") val code: String,
    @Json(name = "purpose") val purpose: String = "login",
    @Json(name = "role") val role: String = ROLE_OWNER
)

data class OwnerOtpData(
    @Json(name = "phone") val phone: String = "",
    @Json(name = "expiresInSeconds") val expiresInSeconds: Int = 300,
    @Json(name = "resendAfterSeconds") val resendAfterSeconds: Int = 30,
    @Json(name = "smsSent") val smsSent: Boolean = false,
    @Json(name = "devMode") val devMode: Boolean = false,
    @Json(name = "devCode") val devCode: String? = null
)

data class OwnerAuthData(
    @Json(name = "user") val user: User,
    @Json(name = "accessToken") val accessToken: String,
    @Json(name = "refreshToken") val refreshToken: String
)

// ---------------------------------------------------------------------------
// Owner bookings
// ---------------------------------------------------------------------------

data class OwnerBookingsData(
    @Json(name = "bookings") val bookings: List<OwnerBooking> = emptyList()
)

data class OwnerBooking(
    @Json(name = "_id") val id: String = "",
    @Json(name = "bookingId") val bookingNumber: String = "",
    @Json(name = "checkInDate") val checkInDate: String = "",
    @Json(name = "checkOutDate") val checkOutDate: String = "",
    @Json(name = "nights") val nights: Int = 1,
    @Json(name = "rooms") val rooms: Int = 1,
    @Json(name = "status") val status: String = "pending",
    @Json(name = "guests") val guests: OwnerGuests? = null,
    @Json(name = "customer") val customer: OwnerCustomer? = null,
    @Json(name = "lodge") val lodge: OwnerNamed? = null,
    @Json(name = "roomCategory") val roomCategory: OwnerNamed? = null,
    @Json(name = "pricing") val pricing: OwnerPricing = OwnerPricing(),
    @Json(name = "payment") val payment: OwnerPayment? = null,
    @Json(name = "specialRequests") val specialRequests: String? = null,
    @Json(name = "contactPhone") val contactPhone: String? = null,
    @Json(name = "createdAt") val createdAt: String = ""
) {
    val checkInDay: String get() = checkInDate.take(10)
    val checkOutDay: String get() = checkOutDate.take(10)
    val guestName: String get() = customer?.fullName?.takeIf { it.isNotBlank() } ?: "Guest"
    val guestPhone: String get() = customer?.phone?.takeIf { it.isNotBlank() } ?: contactPhone.orEmpty()

    /** True when the booking needs the owner today: arrival today or guest is staying. */
    fun isActiveToday(today: String): Boolean = when (status) {
        "checked_in" -> true
        "confirmed", "pending_verification", "pending_payment", "pending" ->
            checkInDay == today || (checkInDay <= today && checkOutDay > today)
        else -> checkInDay == today
    }
}

data class OwnerGuests(
    @Json(name = "adults") val adults: Int = 0,
    @Json(name = "children") val children: Int = 0,
    @Json(name = "total") val total: Int = 0
)

data class OwnerCustomer(
    @Json(name = "fullName") val fullName: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "email") val email: String? = null
)

data class OwnerNamed(
    @Json(name = "_id") val id: String = "",
    @Json(name = "name") val name: String = ""
)

data class OwnerPricing(
    @Json(name = "totalRoomCharges") val totalRoomCharges: Double = 0.0,
    @Json(name = "totalAmount") val totalAmount: Double = 0.0,
    @Json(name = "advanceAmount") val advanceAmount: Double = 0.0,
    @Json(name = "remainingAmount") val remainingAmount: Double = 0.0
)

data class OwnerPayment(
    @Json(name = "paymentId") val paymentId: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "amount") val amount: Double = 0.0
)

data class OwnerMessage(
    @Json(name = "message") val message: String? = null
)

data class SimpleOk(
    @Json(name = "success") val success: Boolean = true
)

// ---------------------------------------------------------------------------
// Notifications
// ---------------------------------------------------------------------------

data class OwnerNotificationsData(
    @Json(name = "notifications") val notifications: List<OwnerNotification> = emptyList(),
    @Json(name = "unreadCount") val unreadCount: Int = 0
)

data class OwnerNotification(
    @Json(name = "_id") val id: String = "",
    @Json(name = "title") val title: String = "",
    @Json(name = "message") val message: String = "",
    @Json(name = "type") val type: String = "",
    @Json(name = "isRead") val isRead: Boolean = false,
    @Json(name = "createdAt") val createdAt: String = "",
    @Json(name = "relatedEntity") val relatedEntity: OwnerRelated? = null
)

data class OwnerRelated(
    @Json(name = "entityType") val entityType: String? = null,
    @Json(name = "entityId") val entityId: String? = null
)

// ---------------------------------------------------------------------------
// Service
// ---------------------------------------------------------------------------

interface OwnerApiService {
    @POST("auth/otp/request")
    suspend fun requestOtp(@Body body: OwnerOtpRequest): Response<ApiResponse<OwnerOtpData>>

    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body body: OwnerOtpVerify): Response<ApiResponse<OwnerAuthData>>

    @GET("bookings/owner")
    suspend fun ownerBookings(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<ApiResponse<OwnerBookingsData>>

    @POST("bookings/owner/{id}/checkin")
    suspend fun checkIn(@Path("id") id: String): Response<ApiResponse<OwnerMessage>>

    @POST("bookings/owner/{id}/checkout")
    suspend fun checkOut(@Path("id") id: String): Response<ApiResponse<OwnerMessage>>

    @GET("notifications")
    suspend fun notifications(@Query("limit") limit: Int = 30): Response<ApiResponse<OwnerNotificationsData>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<SimpleOk>>
}

@Singleton
class OwnerApi @Inject constructor(retrofit: Retrofit) {
    val service: OwnerApiService = retrofit.create(OwnerApiService::class.java)

    /** Reads the backend `message` from an error body, with a plain fallback. */
    fun errorMessage(response: Response<*>): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        if (!raw.isNullOrBlank()) {
            val message = runCatching { org.json.JSONObject(raw).optString("message") }.getOrNull()
            if (!message.isNullOrBlank()) return message
        }
        return when (response.code()) {
            401 -> "Your session expired. Please log in again."
            403 -> "This account is not allowed to use the owner app."
            429 -> "Too many requests. Please wait and try again."
            else -> "Request failed (${response.code()}). Please try again."
        }
    }
}

const val ROLE_OWNER = "lodge_owner"
