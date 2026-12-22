package com.yadadristay.data.api

import com.yadadristay.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

/**
 * Retrofit contract for the YadadriStay API.
 *
 * Every path, query parameter and response envelope here mirrors the
 * backend route definitions exactly. The backend wraps payloads in
 * `{ success, message, data }` and several endpoints return an extra
 * named envelope inside `data` (e.g. `{ lodge }`, `{ booking }`,
 * `{ lodge, categories }`), so those names are modelled explicitly.
 */
interface ApiService {

    // ------------------------------------------------------------------ Auth
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<ApiResponse<AuthResponse>>

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<ApiResponse<AuthResponse>>

    @POST("auth/otp/request")
    suspend fun requestOtp(@Body request: OtpRequestRequest): Response<ApiResponse<OtpRequestData>>

    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body request: OtpVerifyRequest): Response<ApiResponse<AuthResponse>>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<ApiResponse<RefreshTokenResponse>>

    /** Synchronous variant used by the OkHttp refresh interceptor. */
    @POST("auth/refresh")
    fun refreshTokenSync(@Body request: RefreshTokenRequest): retrofit2.Call<ApiResponse<RefreshTokenResponse>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiResponse<SimpleResponse>>

    @GET("auth/me")
    suspend fun getCurrentUser(): Response<ApiResponse<UserEnvelope>>

    // ------------------------------------------------------------------ Sync
    /** Public change feed used to refresh screens when data changes elsewhere. */
    @GET("sync/state")
    suspend fun getSyncState(): Response<ApiResponse<SyncStateData>>

    // ---------------------------------------------------------------- Lodges
    @GET("lodges")
    suspend fun searchLodges(
        @Query("checkInDate") checkInDate: String? = null,
        @Query("checkOutDate") checkOutDate: String? = null,
        @Query("adults") adults: Int = 1,
        @Query("children") children: Int = 0,
        @Query("rooms") rooms: Int = 1,
        @Query("query") query: String? = null,
        @Query("city") city: String? = null,
        @Query("minPrice") minPrice: Double? = null,
        @Query("maxPrice") maxPrice: Double? = null,
        @Query("minRating") minRating: Double? = null,
        @Query("amenities") amenities: List<String> = emptyList(),
        @Query("roomType") roomType: String? = null,
        @Query("sortBy") sortBy: String = "relevance",
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<LodgeSearchResponse>>

    @GET("lodges/{id}")
    suspend fun getLodgeDetail(
        @Path("id") id: String,
        @Query("checkInDate") checkInDate: String? = null,
        @Query("checkOutDate") checkOutDate: String? = null
    ): Response<ApiResponse<LodgeEnvelope>>

    @GET("lodges/featured")
    suspend fun getFeaturedLodges(
        @Query("limit") limit: Int = 10
    ): Response<ApiResponse<LodgeSearchResponse>>

    @GET("lodges/nearby")
    suspend fun getNearbyLodges(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("radiusKm") radiusKm: Int = 10,
        @Query("limit") limit: Int = 10
    ): Response<ApiResponse<LodgeSearchResponse>>

    // ------------------------------------------------------- Room categories
    @GET("lodges/{lodgeId}/rooms")
    suspend fun getRoomCategories(
        @Path("lodgeId") lodgeId: String
    ): Response<ApiResponse<RoomCategoriesEnvelope>>

    @GET("lodges/{lodgeId}/rooms/{roomId}")
    suspend fun getRoomCategoryDetail(
        @Path("lodgeId") lodgeId: String,
        @Path("roomId") roomId: String
    ): Response<ApiResponse<RoomCategory>>

    // -------------------------------------------------------------- Inventory
    @GET("inventory/availability")
    suspend fun checkAvailability(
        @Query("lodgeId") lodgeId: String,
        @Query("roomCategoryId") roomCategoryId: String,
        @Query("checkIn") checkIn: String,
        @Query("checkOut") checkOut: String,
        @Query("rooms") rooms: Int = 1
    ): Response<ApiResponse<AvailabilityResponse>>

    @GET("inventory/calendar")
    suspend fun getCalendarInventory(
        @Query("lodgeId") lodgeId: String,
        @Query("roomCategoryId") roomCategoryId: String,
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String
    ): Response<ApiResponse<List<RoomInventory>>>

    // --------------------------------------------------------------- Bookings
    @POST("bookings")
    suspend fun createBooking(
        @Header("Authorization") authHeader: String,
        @Body request: CreateBookingRequest
    ): Response<ApiResponse<CreateBookingResponse>>

    @GET("bookings")
    suspend fun getMyBookings(
        @Header("Authorization") authHeader: String,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<MyBookingsEnvelope>>

    @GET("bookings/{id}")
    suspend fun getBookingDetail(
        @Header("Authorization") authHeader: String,
        @Path("id") id: String
    ): Response<ApiResponse<BookingEnvelope>>

    @PATCH("bookings/{id}/cancel")
    suspend fun cancelBooking(
        @Header("Authorization") authHeader: String,
        @Path("id") id: String,
        @Body request: CancelBookingRequest
    ): Response<ApiResponse<CancelBookingEnvelope>>

    @POST("bookings/{id}/rebook")
    suspend fun rebookBooking(
        @Header("Authorization") authHeader: String,
        @Path("id") id: String
    ): Response<ApiResponse<BookingEnvelope>>

    // --------------------------------------------------------------- Payments
    /**
     * The API accepts the payment proof as multipart data: the screenshot file plus
     * `bookingId`, an optional `transactionId` and an `upi` JSON object whose `vpa`
     * identifies the account that paid.
     */
    @Multipart
    @POST("payments")
    suspend fun submitPayment(
        @Header("Authorization") authHeader: String,
        @Part("bookingId") bookingId: RequestBody,
        @Part("transactionId") transactionId: RequestBody?,
        @Part("upi") upi: RequestBody,
        @Part screenshot: MultipartBody.Part
    ): Response<ApiResponse<PaymentEnvelope>>

    @GET("payments/{paymentId}")
    suspend fun getPaymentDetail(
        @Header("Authorization") authHeader: String,
        @Path("paymentId") paymentId: String
    ): Response<ApiResponse<PaymentEnvelope>>

    @GET("payments/booking/{bookingId}/options")
    suspend fun getPaymentOptions(
        @Header("Authorization") authHeader: String,
        @Path("bookingId") bookingId: String
    ): Response<ApiResponse<PaymentOptions>>

    /** Creates a gateway order for the advance amount. The server keeps the order id. */
    @POST("payments/booking/{bookingId}/gateway-order")
    suspend fun createGatewayOrder(
        @Header("Authorization") authHeader: String,
        @Path("bookingId") bookingId: String
    ): Response<ApiResponse<GatewayOrder>>

    /** Confirms the payment from the signed result the checkout returns. */
    @POST("payments/gateway/verify")
    suspend fun verifyGatewayPayment(
        @Header("Authorization") authHeader: String,
        @Body request: GatewayVerifyRequest
    ): Response<ApiResponse<GatewayVerifyResult>>

    /** Payment state to poll after the checkout closes. */
    @GET("payments/booking/{bookingId}/status")
    suspend fun getGatewayStatus(
        @Header("Authorization") authHeader: String,
        @Path("bookingId") bookingId: String
    ): Response<ApiResponse<GatewayStatus>>

    @POST("payments/{paymentId}/verify")
    suspend fun verifyPayment(
        @Header("Authorization") authHeader: String,
        @Path("paymentId") paymentId: String,
        @Body request: VerifyPaymentRequest
    ): Response<ApiResponse<PaymentEnvelope>>

    // ----------------------------------------------------------------- Upload
    @Multipart
    @POST("upload/image")
    suspend fun uploadImage(
        @Header("Authorization") authHeader: String,
        @Part("image") image: MultipartBody.Part
    ): Response<ApiResponse<UploadResponse>>

    // ---------------------------------------------------------------- Reviews
    @GET("lodges/{lodgeId}/reviews")
    suspend fun getLodgeReviews(
        @Path("lodgeId") lodgeId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10
    ): Response<ApiResponse<ReviewsEnvelope>>

    @GET("reviews/lodge/{lodgeId}/stats")
    suspend fun getLodgeReviewStats(
        @Path("lodgeId") lodgeId: String
    ): Response<ApiResponse<ReviewStatsEnvelope>>

    @POST("reviews")
    suspend fun createReview(
        @Header("Authorization") authHeader: String,
        @Body request: CreateReviewRequest
    ): Response<ApiResponse<ReviewEnvelope>>

    // ---------------------------------------------------------------- Profile
    @GET("users/profile")
    suspend fun getProfile(
        @Header("Authorization") authHeader: String
    ): Response<ApiResponse<UserEnvelope>>

    @PATCH("users/profile")
    suspend fun updateProfile(
        @Header("Authorization") authHeader: String,
        @Body request: UpdateProfileRequest
    ): Response<ApiResponse<UserEnvelope>>

    @PUT("auth/change-password")
    suspend fun changePassword(
        @Header("Authorization") authHeader: String,
        @Body request: ChangePasswordRequest
    ): Response<ApiResponse<SimpleResponse>>

    @GET("users/favorites")
    suspend fun getFavorites(
        @Header("Authorization") authHeader: String
    ): Response<ApiResponse<FavoritesEnvelope>>

    @POST("users/favorites/{lodgeId}")
    suspend fun toggleFavorite(
        @Header("Authorization") authHeader: String,
        @Path("lodgeId") lodgeId: String
    ): Response<ApiResponse<ToggleFavoriteResponse>>

    // --------------------------------------------------------------- Settings
    @GET("settings/public")
    suspend fun getPublicSettings(): Response<ApiResponse<AppSettings>>

    // -------------------------------------------------------------- Transport
    @POST("transport")
    suspend fun createTransportRequest(
        @Header("Authorization") authHeader: String,
        @Body request: CreateTransportRequest
    ): Response<ApiResponse<TransportCreatedEnvelope>>

    @GET("transport")
    suspend fun getTransportRequests(
        @Header("Authorization") authHeader: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<TransportEnvelope>>

    @PUT("transport/{requestId}/cancel")
    suspend fun cancelTransportRequest(
        @Header("Authorization") authHeader: String,
        @Path("requestId") requestId: String
    ): Response<ApiResponse<SimpleResponse>>

    // ---------------------------------------------------------- Notifications
    @GET("notifications")
    suspend fun getNotifications(
        @Header("Authorization") authHeader: String,
        @Query("unreadOnly") unreadOnly: Boolean = false,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<ApiResponse<NotificationsEnvelope>>

    @PUT("notifications/{id}/read")
    suspend fun markNotificationRead(
        @Header("Authorization") authHeader: String,
        @Path("id") id: String
    ): Response<ApiResponse<SimpleResponse>>

    @PUT("notifications/read-all")
    suspend fun markAllNotificationsRead(
        @Header("Authorization") authHeader: String
    ): Response<ApiResponse<SimpleResponse>>
}
