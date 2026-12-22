package com.yadadristay.data.repository

import com.yadadristay.data.api.ApiClient
import com.yadadristay.data.api.ApiService
import com.yadadristay.data.model.*
import com.yadadristay.domain.model.*
import com.yadadristay.domain.model.BookingStatus
import com.yadadristay.domain.model.PaymentInfo
import com.yadadristay.domain.model.Review
import com.yadadristay.domain.model.TransportRequest
import com.yadadristay.domain.model.TransportRequestResponse
import com.yadadristay.domain.model.AvailableRoom
import com.yadadristay.domain.model.GatewayOrderInfo
import com.yadadristay.domain.model.GatewayStatusInfo
import com.yadadristay.domain.model.PaymentOptions
import com.yadadristay.domain.model.UpiApp
import com.yadadristay.domain.model.ReviewSummary
import com.yadadristay.domain.repository.AuthRepository
import com.yadadristay.domain.repository.AuthState
import com.yadadristay.domain.repository.NotRegisteredException
import com.yadadristay.domain.repository.OtpRequestInfo
import com.yadadristay.domain.repository.AvailabilityInfo
import com.yadadristay.domain.repository.BookingRepository
import com.yadadristay.domain.repository.CalendarDayInfo
import com.yadadristay.domain.util.Result
import com.yadadristay.domain.repository.CreateBookingRequest
import com.yadadristay.domain.repository.CreateReviewRequest
import com.yadadristay.domain.repository.LodgeRepository
import com.yadadristay.domain.repository.NotificationRepository
import com.yadadristay.domain.repository.Notification as DomainNotification
import com.yadadristay.domain.repository.PaginatedResult
import com.yadadristay.domain.repository.PaymentRepository
import com.yadadristay.domain.repository.PaymentRequest
import com.yadadristay.domain.repository.PaymentResponse
import com.yadadristay.domain.repository.ProfileRepository
import com.yadadristay.domain.repository.RegisterRequest
import com.yadadristay.domain.repository.ReviewRepository
import com.yadadristay.domain.repository.SettingsRepository
import com.yadadristay.domain.repository.TransportRepository
import com.yadadristay.domain.repository.UpdateProfileRequest
import com.yadadristay.domain.model.SearchFilters
import com.yadadristay.domain.model.SortOption
import com.yadadristay.util.Constants
import com.yadadristay.util.DateUtils
import com.yadadristay.util.TokenManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.File

/**
 * Reads the human readable error out of a failed API response so the UI can show
 * the real reason (validation messages, conflicts, ...) instead of a null message.
 */
private fun readErrorMessage(response: Response<*>): String {
    val raw = try {
        response.errorBody()?.string()
    } catch (e: Exception) {
        null
    }
    if (!raw.isNullOrBlank()) {
        try {
            val obj = org.json.JSONObject(raw)
            val errors = obj.optJSONObject("details")?.optJSONArray("errors")
            if (errors != null && errors.length() > 0) {
                val message = errors.getJSONObject(0).optString("message")
                if (message.isNotBlank()) return message
            }
            val message = obj.optString("message")
            if (message.isNotBlank()) return message
        } catch (ignored: Exception) {
            // Fall through to the generic message below.
        }
    }
    return "Request failed (${response.code()})"
}

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient,
    private val tokenManager: TokenManager
) : AuthRepository {

    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    override fun observeAuthState(): Flow<AuthState> = _authState.asStateFlow()

    override suspend fun login(phone: String, password: String): Result<UserProfile> {
        return try {
            val response = apiClient.apiService.login(LoginRequest(phone, password))
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                tokenManager.saveAuthData(data.accessToken, data.refreshToken, data.user)
                _authState.value = AuthState.Authenticated(UserProfile.fromApi(data.user))
                Result.success(UserProfile.fromApi(data.user))
            } else {
                val error = response.body()?.message ?: "Login failed"
                Result.error(Exception(error))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun register(request: RegisterRequest): Result<UserProfile> {
        return try {
            val apiRequest = LoginRequest(request.phone, request.password) // Note: API uses LoginRequest for register too? Check ApiService
            val response = apiClient.apiService.register(
                com.yadadristay.data.model.RegisterRequest(
                    request.fullName, request.phone, request.email, request.password, request.role
                )
            )
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                tokenManager.saveAuthData(data.accessToken, data.refreshToken, data.user)
                _authState.value = AuthState.Authenticated(UserProfile.fromApi(data.user))
                Result.success(UserProfile.fromApi(data.user))
            } else {
                val error = response.body()?.message ?: "Registration failed"
                Result.error(Exception(error))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun requestOtp(phone: String, purpose: String): Result<OtpRequestInfo> {
        return try {
            val response = apiClient.apiService.requestOtp(
                com.yadadristay.data.model.OtpRequestRequest(phone, purpose)
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                val data = body.data
                Result.success(
                    OtpRequestInfo(
                        expiresInSeconds = data.expiresInSeconds,
                        resendAfterSeconds = data.resendAfterSeconds,
                        smsSent = data.smsSent,
                        devCode = data.devCode
                    )
                )
            } else if (response.code() == 404) {
                val message = body?.message
                    ?: "This mobile number is not registered. Please register first."
                Result.error(NotRegisteredException(message))
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun verifyOtp(
        phone: String,
        code: String,
        purpose: String,
        fullName: String?
    ): Result<UserProfile> {
        return try {
            val response = apiClient.apiService.verifyOtp(
                com.yadadristay.data.model.OtpVerifyRequest(phone, code, purpose, fullName)
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                val data = body.data
                tokenManager.saveAuthData(data.accessToken, data.refreshToken, data.user)
                val profile = UserProfile.fromApi(data.user)
                _authState.value = AuthState.Authenticated(profile)
                Result.success(profile)
            } else if (response.code() == 404) {
                val message = body?.message
                    ?: "This mobile number is not registered. Please register first."
                Result.error(NotRegisteredException(message))
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun logout() {
        try {
            apiClient.apiService.logout()
        } catch (e: Exception) {
            // Ignore
        }
        tokenManager.clearAuthData()
        _authState.value = AuthState.Unauthenticated()
    }

    override suspend fun refreshToken(): Result<String> {
        return try {
            val refreshToken = tokenManager.getRefreshToken() ?: return Result.error(Exception("No refresh token"))
            val response = apiClient.apiService.refreshToken(RefreshTokenRequest(refreshToken))
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                tokenManager.updateAccessToken(data.accessToken)
                Result.success(data.accessToken)
            } else {
                tokenManager.clearAuthData()
                _authState.value = AuthState.Unauthenticated("Session expired")
                Result.error(Exception("Token refresh failed"))
            }
        } catch (e: Exception) {
            tokenManager.clearAuthData()
            _authState.value = AuthState.Unauthenticated("Session expired")
            Result.error(e)
        }
    }

    override fun getCurrentUser(): UserProfile? = tokenManager.getUser()?.let { UserProfile.fromApi(it) }

    override fun getAccessToken(): String? = tokenManager.getAccessToken()

    override fun isLoggedIn(): Boolean = tokenManager.isLoggedIn()

    init {
        if (tokenManager.isLoggedIn()) {
            val user = tokenManager.getUser()
            if (user != null) {
                _authState.value = AuthState.Authenticated(UserProfile.fromApi(user))
            } else {
                _authState.value = AuthState.Unauthenticated()
            }
        } else {
            _authState.value = AuthState.Unauthenticated()
        }
    }
}

@Singleton
class LodgeRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient
) : LodgeRepository {

    override suspend fun searchLodges(filters: SearchFilters): Result<PaginatedResult<LodgeSummary>> {
        return try {
            val response = apiClient.apiService.searchLodges(
                checkInDate = filters.checkIn.ifBlank { null }, checkOutDate = filters.checkOut.ifBlank { null }, adults = filters.guests,
                children = 0, rooms = filters.rooms, query = filters.query, city = filters.city,
                minPrice = filters.minPrice, maxPrice = filters.maxPrice,
                minRating = filters.minRating, amenities = filters.amenities,
                roomType = filters.roomType, sortBy = filters.sortBy.value,
                page = 1, limit = 20
            )
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                val items = data.lodges.map { LodgeSummary.fromApi(it) }
                val pageInfo = data.pagination
                Result.success(PaginatedResult(items, pageInfo.total, pageInfo.page, pageInfo.pages, pageInfo.page < pageInfo.pages))
            } else {
                val error = readErrorMessage(response)
                Result.error(Exception(error))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getLodgeDetail(lodgeId: String, checkIn: String?, checkOut: String?): Result<LodgeDetail> {
        return try {
            val response = apiClient.apiService.getLodgeDetail(lodgeId, checkIn, checkOut)
            if (response.isSuccessful && response.body()?.success == true) {
                val lodge = response.body()!!.data?.lodge
                    ?: return Result.error(Exception("Lodge not found"))
                Result.success(LodgeDetail.fromApi(lodge))
            } else {
                val error = response.body()?.message ?: "Failed to load lodge details"
                Result.error(Exception(error))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getFeaturedLodges(limit: Int): Result<List<LodgeSummary>> {
        return try {
            val response = apiClient.apiService.getFeaturedLodges(limit)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(response.body()!!.data?.lodges.orEmpty().map { LodgeSummary.fromApi(it) })
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load featured lodges"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getNearbyLodges(lat: Double, lng: Double, radiusKm: Int): Result<List<LodgeSummary>> {
        return try {
            val response = apiClient.apiService.getNearbyLodges(lat, lng, radiusKm, 10)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(response.body()!!.data?.lodges.orEmpty().map { LodgeSummary.fromApi(it) })
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load nearby lodges"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getRoomCategories(lodgeId: String): Result<List<RoomCategoryDetail>> {
        return try {
            val response = apiClient.apiService.getRoomCategories(lodgeId)
            if (response.isSuccessful && response.body()?.success == true) {
                val categories = response.body()!!.data?.categories ?: emptyList()
                Result.success(categories.map { RoomCategoryDetail.fromApi(it) })
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load room categories"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun checkAvailability(lodgeId: String, roomCategoryId: String, checkIn: String, checkOut: String, rooms: Int): Result<AvailabilityInfo> {
        return try {
            val response = apiClient.apiService.checkAvailability(lodgeId, roomCategoryId, checkIn, checkOut, rooms)
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                Result.success(AvailabilityInfo(data.isBookable, data.availableRooms, data.totalRooms, data.pricePerNight, data.totalPrice))
            } else {
                Result.error(Exception(response.body()?.message ?: "Availability check failed"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getCalendarInventory(lodgeId: String, roomCategoryId: String, startDate: String, endDate: String): Result<List<CalendarDayInfo>> {
        return try {
            val response = apiClient.apiService.getCalendarInventory(lodgeId, roomCategoryId, startDate, endDate)
            if (response.isSuccessful && response.body()?.success == true) {
                val items = response.body()!!.data!!.map { inv ->
                    CalendarDayInfo(inv.date, inv.totalRooms, inv.availableRooms, inv.blockedRooms, inv.isClosed, inv.priceSnapshot?.basePrice)
                }
                Result.success(items)
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load calendar"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    /**
     * The API keeps availability as a date-wise room count per category (there is no
     * per-room-number endpoint), so the free units reported for the selected dates are
     * surfaced as the selectable slots.
     */
    override suspend fun getAvailableRooms(lodgeId: String, roomCategoryId: String, checkIn: String, checkOut: String): Result<List<AvailableRoom>> {
        return try {
            val response = apiClient.apiService.checkAvailability(lodgeId, roomCategoryId, checkIn, checkOut, 1)
            if (response.isSuccessful && response.body()?.success == true) {
                val available = response.body()?.data?.availableRooms ?: 0
                val items = (1..available).map { index ->
                    AvailableRoom(
                        id = "$roomCategoryId-$index",
                        number = index.toString(),
                        floorDescription = "",
                        isAvailable = true,
                        features = emptyList()
                    )
                }
                Result.success(items)
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }
}

@Singleton
class BookingRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient,
    private val tokenManager: TokenManager
) : BookingRepository {

    private val _bookings = MutableStateFlow<PaginatedResult<BookingDetail>?>(null)

    private val authHeader: String
        get() = "Bearer ${tokenManager.getAccessToken() ?: ""}"

    override suspend fun createBooking(request: CreateBookingRequest): Result<BookingDetail> {
        return try {
            val apiRequest = com.yadadristay.data.model.CreateBookingRequest(
                request.lodgeId, request.roomCategoryId, request.checkIn, request.checkOut,
                com.yadadristay.data.model.GuestInfo(request.guests, 0), request.rooms, request.customerName, request.customerPhone,
                request.customerEmail, request.specialRequests, request.paymentMethod
            )
            val response = apiClient.apiService.createBooking(authHeader, apiRequest)
            if (response.isSuccessful && response.body()?.success == true) {
                val booking = response.body()!!.data?.booking
                    ?: return Result.error(Exception("Booking could not be created"))
                Result.success(BookingDetail.fromApi(booking))
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getMyBookings(status: BookingStatus?, page: Int): Result<PaginatedResult<BookingDetail>> {
        return try {
            val response = apiClient.apiService.getMyBookings(authHeader, status?.value, page, 20)
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                val items = data.bookings.map { BookingDetail.fromApi(it) }
                val pageInfo = data.pagination
                val result = PaginatedResult(items, pageInfo.total, pageInfo.page, pageInfo.pages, pageInfo.page < pageInfo.pages)
                if (page == 1) _bookings.value = result
                Result.success(result)
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load bookings"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getBookingDetail(bookingId: String): Result<BookingDetail> {
        return try {
            val response = apiClient.apiService.getBookingDetail(authHeader, bookingId)
            if (response.isSuccessful && response.body()?.success == true) {
                val booking = response.body()!!.data?.booking
                    ?: return Result.error(Exception("Booking not found"))
                Result.success(BookingDetail.fromApi(booking))
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun cancelBooking(bookingId: String, reason: String): Result<Unit> {
        return try {
            val response = apiClient.apiService.cancelBooking(authHeader, bookingId, CancelBookingRequest(reason))
            if (response.isSuccessful && response.body()?.success == true) {
                // The cancel response is not populated like the detail response, so
                // it is not parsed as a booking. The caller reloads the list after this.
                Result.success(Unit)
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun rebookBooking(bookingId: String): Result<BookingDetail> {
        return try {
            val response = apiClient.apiService.rebookBooking(authHeader, bookingId)
            if (response.isSuccessful && response.body()?.success == true) {
                val booking = response.body()!!.data?.booking
                    ?: return Result.error(Exception("Booking not found"))
                Result.success(BookingDetail.fromApi(booking))
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override fun observeBookings(): Flow<PaginatedResult<BookingDetail>> = _bookings.filterNotNull()
}

@Singleton
class PaymentRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient,
    private val tokenManager: TokenManager
) : PaymentRepository {

    private val authHeader: String
        get() = "Bearer ${tokenManager.getAccessToken() ?: ""}"

    override suspend fun createPayment(request: PaymentRequest): Result<PaymentResponse> {
        return try {
            val screenshotPath = request.screenshot
            if (screenshotPath.isNullOrBlank()) {
                return Result.error(Exception("Please attach the payment screenshot"))
            }
            val file = File(screenshotPath)
            if (!file.exists() || file.length() == 0L) {
                return Result.error(Exception("The selected screenshot could not be read"))
            }
            if (request.upiId.isNullOrBlank()) {
                return Result.error(Exception("Please enter the UPI ID you paid from"))
            }

            val mediaType = if (file.extension.equals("png", ignoreCase = true)) {
                "image/png".toMediaTypeOrNull()
            } else {
                "image/jpeg".toMediaTypeOrNull()
            }
            val screenshotPart = MultipartBody.Part.createFormData(
                "screenshot", file.name, file.asRequestBody(mediaType)
            )
            val textType = "text/plain".toMediaTypeOrNull()!!
            val upiJson = org.json.JSONObject().apply {
                put("vpa", request.upiId)
                put("transactionRef", request.transactionId ?: "")
            }.toString()

            val response = apiClient.apiService.submitPayment(
                authHeader = authHeader,
                bookingId = request.bookingId.toRequestBody(textType),
                transactionId = request.transactionId?.takeIf { it.isNotBlank() }?.toRequestBody(textType),
                upi = upiJson.toRequestBody(textType),
                screenshot = screenshotPart
            )
            if (response.isSuccessful && response.body()?.success == true) {
                val payment = response.body()!!.data?.payment
                Result.success(
                    PaymentResponse(
                        paymentId = payment?.paymentId ?: "",
                        status = payment?.status ?: "pending_verification",
                        message = response.body()?.message ?: "Payment submitted"
                    )
                )
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    private fun PaymentDetail.toDomainPayment(): PaymentInfo = PaymentInfo(
        paymentId = paymentId.ifBlank { id },
        amount = amount,
        paymentMethod = "upi",
        status = status,
        transactionId = upi?.transactionRef,
        upiId = upi?.vpa,
        screenshot = screenshot?.url,
        paidAt = paidAt,
        verifiedAt = verifiedAt
    )

    override suspend fun verifyPayment(paymentId: String, screenshot: String?, transactionId: String?): Result<PaymentInfo> {
        return try {
            val response = apiClient.apiService.verifyPayment(authHeader, paymentId, VerifyPaymentRequest(screenshot, transactionId))
            if (response.isSuccessful && response.body()?.success == true) {
                val payment = response.body()!!.data?.payment
                    ?: return Result.error(Exception("Payment not found"))
                Result.success(payment.toDomainPayment())
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getPaymentDetail(paymentId: String): Result<PaymentInfo> {
        return try {
            val response = apiClient.apiService.getPaymentDetail(authHeader, paymentId)
            if (response.isSuccessful && response.body()?.success == true) {
                val payment = response.body()!!.data?.payment
                    ?: return Result.error(Exception("Payment not found"))
                Result.success(payment.toDomainPayment())
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun uploadPaymentScreenshot(paymentId: String, imagePath: String): Result<String> {
        return try {
            val file = File(imagePath)
            val mediaType = "image/*".toMediaTypeOrNull()!!
            val requestFile = file.asRequestBody(mediaType)
            val part = MultipartBody.Part.createFormData("image", file.name, requestFile)

            val response = apiClient.apiService.uploadImage(authHeader, part)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(response.body()!!.data?.url ?: "")
            } else {
                Result.error(Exception(readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getPaymentOptions(bookingId: String): Result<PaymentOptions> {
        return try {
            val response = apiClient.apiService.getPaymentOptions(authHeader, bookingId)
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                Result.success(PaymentOptions(
                    totalAmount = data.totalAmount,
                    advanceAmount = data.advanceAmount,
                    upiId = data.upiId,
                    qrCodeUrl = data.qrCodeUrl,
                    upiApps = data.upiApps.map { UpiApp(it.name, it.icon) }
                ))
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load payment options"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun createGatewayOrder(bookingId: String): Result<GatewayOrderInfo> {
        return try {
            val response = apiClient.apiService.createGatewayOrder(authHeader, bookingId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val data = body.data
                    ?: return Result.error(Exception("The gateway order was not returned"))
                Result.success(
                    GatewayOrderInfo(
                        keyId = data.keyId,
                        orderId = data.orderId,
                        amountPaise = data.amount,
                        currency = data.currency.ifBlank { "INR" },
                        customerName = data.prefill?.name.orEmpty(),
                        customerContact = data.prefill?.contact.orEmpty()
                    )
                )
            } else {
                Result.error(Exception(body?.message ?: readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun confirmGatewayPayment(
        orderId: String,
        paymentId: String,
        signature: String
    ): Result<GatewayStatusInfo> {
        return try {
            val response = apiClient.apiService.verifyGatewayPayment(
                authHeader,
                GatewayVerifyRequest(orderId = orderId, paymentId = paymentId, signature = signature)
            )
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val data = body.data
                Result.success(
                    GatewayStatusInfo(
                        paid = data?.paymentStatus == "verified",
                        paymentStatus = data?.paymentStatus.orEmpty(),
                        gatewayStatus = if (data?.paymentStatus == "verified") "captured" else null,
                        bookingStatus = data?.booking?.status.orEmpty()
                    )
                )
            } else {
                Result.error(Exception(body?.message ?: readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getGatewayStatus(bookingId: String): Result<GatewayStatusInfo> {
        return try {
            val response = apiClient.apiService.getGatewayStatus(authHeader, bookingId)
            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                val data = body.data
                    ?: return Result.error(Exception("Payment status was not returned"))
                Result.success(
                    GatewayStatusInfo(
                        paid = data.paid,
                        paymentStatus = data.paymentStatus,
                        gatewayStatus = data.gatewayStatus,
                        failureReason = data.failureReason,
                        advanceAmount = data.advanceAmount,
                        bookingStatus = data.bookingStatus
                    )
                )
            } else {
                Result.error(Exception(body?.message ?: readErrorMessage(response)))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }
}

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient,
    private val tokenManager: TokenManager
) : ProfileRepository {

    private val _profile = MutableStateFlow<UserProfile?>(null)

    private val authHeader: String
        get() = "Bearer ${tokenManager.getAccessToken() ?: ""}"

    override suspend fun updateProfile(request: UpdateProfileRequest): Result<UserProfile> {
        return try {
            val apiRequest = com.yadadristay.data.model.UpdateProfileRequest(request.fullName, request.email, request.avatar)
            val response = apiClient.apiService.updateProfile(authHeader, apiRequest)
            if (response.isSuccessful && response.body()?.success == true) {
                val apiUser = response.body()!!.data?.user
                    ?: return Result.error(Exception("Profile not returned"))
                val user = UserProfile.fromApi(apiUser)
                _profile.value = user
                tokenManager.updateUser(apiUser)
                Result.success(user)
            } else {
                Result.error(Exception(response.body()?.message ?: "Profile update failed"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getFavorites(): Result<List<LodgeSummary>> {
        return try {
            val response = apiClient.apiService.getFavorites(authHeader)
            if (response.isSuccessful && response.body()?.success == true) {
                val favorites = response.body()!!.data?.favorites ?: emptyList()
                Result.success(favorites.map { LodgeSummary.fromApi(it) })
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load favorites"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        return try {
            val response = apiClient.apiService.changePassword(
                authHeader,
                ChangePasswordRequest(currentPassword, newPassword)
            )
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.error(Exception(response.body()?.message ?: "Could not change password"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun toggleFavorite(lodgeId: String): Result<Boolean> {
        return try {
                            val response = apiClient.apiService.toggleFavorite(authHeader, lodgeId)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(response.body()?.data?.isFavorite ?: false)
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to toggle favorite"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override fun observeProfile(): Flow<UserProfile?> = _profile.asStateFlow()
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : SettingsRepository {

    private val prefs = context.getSharedPreferences(Constants.PREFS_NAME, android.content.Context.MODE_PRIVATE)

    override suspend fun getPublicSettings(): Result<AppConfig> {
        return try {
            val response = apiClient.apiService.getPublicSettings()
            if (response.isSuccessful && response.body()?.success == true) {
                val settings = response.body()!!.data
                    ?: return Result.error(Exception("Settings unavailable"))
                Result.success(AppConfig.fromApi(settings))
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load settings"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override fun getLanguage(): String = prefs.getString(Constants.KEY_LANGUAGE, Constants.DEFAULT_LANGUAGE) ?: Constants.DEFAULT_LANGUAGE
    override fun setLanguage(language: String) = prefs.edit().putString(Constants.KEY_LANGUAGE, language).apply()
    override fun getCurrency(): String = prefs.getString(Constants.KEY_CURRENCY, Constants.DEFAULT_CURRENCY) ?: Constants.DEFAULT_CURRENCY
    override fun setCurrency(currency: String) = prefs.edit().putString(Constants.KEY_CURRENCY, currency).apply()
    override fun isNotificationsEnabled(): Boolean = prefs.getBoolean(Constants.KEY_NOTIFICATIONS_ENABLED, Constants.DEFAULT_NOTIFICATIONS_ENABLED)
    override fun setNotificationsEnabled(enabled: Boolean) = prefs.edit().putBoolean(Constants.KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    override fun isDarkMode(): Boolean = prefs.getBoolean(Constants.KEY_DARK_MODE, false)
    override fun setDarkMode(enabled: Boolean) = prefs.edit().putBoolean(Constants.KEY_DARK_MODE, enabled).apply()
    override fun isFirstLaunch(): Boolean = prefs.getBoolean(Constants.KEY_FIRST_LAUNCH, true)
    override fun setFirstLaunchComplete() = prefs.edit().putBoolean(Constants.KEY_FIRST_LAUNCH, false).apply()
    override fun isOnboardingComplete(): Boolean = prefs.getBoolean(Constants.KEY_ONBOARDING_COMPLETE, false)
    override fun setOnboardingComplete() = prefs.edit().putBoolean(Constants.KEY_ONBOARDING_COMPLETE, true).apply()
}

@Singleton
class ReviewRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient,
    private val tokenManager: TokenManager
) : ReviewRepository {

    private val authHeader: String
        get() = "Bearer ${tokenManager.getAccessToken() ?: ""}"

    override suspend fun getLodgeReviews(lodgeId: String, page: Int): Result<PaginatedResult<Review>> {
        return try {
            val response = apiClient.apiService.getLodgeReviews(lodgeId, page, 10)
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                val items = data.reviews.map { toDomainReview(it) }
                val pageInfo = data.pagination
                Result.success(PaginatedResult(items, pageInfo.total, pageInfo.page, pageInfo.pages, pageInfo.page < pageInfo.pages))
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load reviews"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun createReview(request: CreateReviewRequest): Result<Review> {
        return try {
            val apiRequest = com.yadadristay.data.model.CreateReviewRequest(request.bookingId, request.rating, request.comment, request.images)
            val response = apiClient.apiService.createReview(authHeader, apiRequest)
            if (response.isSuccessful && response.body()?.success == true) {
                val review = response.body()!!.data?.review
                    ?: return Result.error(Exception("Review was not saved"))
                Result.success(toDomainReview(review))
            } else {
                Result.error(Exception(response.body()?.message ?: "Review submission failed"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getReviewSummary(lodgeId: String): Result<ReviewSummary> {
        return try {
            val response = apiClient.apiService.getLodgeReviewStats(lodgeId)
            if (response.isSuccessful && response.body()?.success == true) {
                val stats = response.body()!!.data?.stats
                    ?: return Result.error(Exception("Review statistics unavailable"))
                Result.success(
                    ReviewSummary(
                        overallRating = stats.averageRating.toFloat(),
                        totalReviews = stats.totalReviews,
                        ratingBreakdown = stats.ratingDistribution.mapValues { it.value.toFloat() }
                            .mapKeys { (key, _) -> key.toIntOrNull() ?: 0 },
                        categoryRatings = stats.detailedAverages.mapValues { it.value.toFloat() },
                        averageDetailedRatings = stats.detailedAverages.mapValues { it.value.toFloat() }
                    )
                )
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load review stats"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    private fun toDomainReview(r: com.yadadristay.data.model.Review): Review {
        return Review(
            id = r.id,
            bookingId = r.bookingId ?: "",
            customerId = r.customerId,
            customerName = r.customerName,
            rating = r.rating,
            comment = r.comment,
            images = r.imageUrls,
            createdAt = r.createdAt.take(10)
        )
    }
}

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient,
    private val tokenManager: TokenManager
) : NotificationRepository {

    private val _unreadCount = MutableStateFlow(0)

    private val authHeader: String
        get() = "Bearer ${tokenManager.getAccessToken() ?: ""}"

    override suspend fun getNotifications(unreadOnly: Boolean, page: Int): Result<PaginatedResult<DomainNotification>> {
        return try {
            val response = apiClient.apiService.getNotifications(authHeader, unreadOnly, page, 20)
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data!!
                val items = data.notifications.map { toDomainNotification(it) }
                _unreadCount.value = data.unreadCount
                val pageInfo = data.pagination
                Result.success(PaginatedResult(items, pageInfo.total, pageInfo.page, pageInfo.pages, pageInfo.page < pageInfo.pages))
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load notifications"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun markAsRead(notificationId: String): Result<Unit> {
        return try {
            val response = apiClient.apiService.markNotificationRead(authHeader, notificationId)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to mark as read"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun markAllAsRead(): Result<Unit> {
        return try {
            val response = apiClient.apiService.markAllNotificationsRead(authHeader)
            if (response.isSuccessful && response.body()?.success == true) {
                _unreadCount.value = 0
                Result.success(Unit)
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to mark all as read"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override fun observeUnreadCount(): Flow<Int> = _unreadCount.asStateFlow()

    private fun toDomainNotification(n: com.yadadristay.data.model.Notification): DomainNotification {
        return DomainNotification(
            id = n.id,
            title = n.title,
            message = n.message,
            type = n.type,
            isRead = n.read,
            data = emptyMap(),
            createdAt = n.createdAt
        )
    }
}

@Singleton
class TransportRepositoryImpl @Inject constructor(
    private val apiClient: ApiClient,
    private val tokenManager: TokenManager
) : TransportRepository {

    private val authHeader: String
        get() = "Bearer ${tokenManager.getAccessToken() ?: ""}"

    override suspend fun createTransportRequest(request: TransportRequest): Result<TransportRequestResponse> {
        return try {
            val apiRequest = com.yadadristay.data.model.CreateTransportRequest(
                request.vehicleType,
                request.passengers,
                request.pickupLocation,
                request.destination,
                request.travelTime,
                request.contactPhone,
                request.specialInstructions
            )
            val response = apiClient.apiService.createTransportRequest(authHeader, apiRequest)
            if (response.isSuccessful && response.body()?.success == true) {
                val created = response.body()!!.data?.request
                    ?: return Result.error(Exception("Transport request was not created"))
                Result.success(
                    TransportRequestResponse(
                        requestId = created.requestId.ifBlank { created.id },
                        status = created.status.ifBlank { "pending" },
                        message = response.body()?.message ?: "Transport request submitted",
                        estimatedCallbackTime = ""
                    )
                )
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to submit transport request"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun getTransportRequests(): Result<List<TransportRequestUiModel>> {
        return try {
            val response = apiClient.apiService.getTransportRequests(authHeader, 1, 20)
            if (response.isSuccessful && response.body()?.success == true) {
                val data = response.body()!!.data
                val items = data?.requests?.map { toTransportUiModel(it) } ?: emptyList()
                Result.success(items)
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to load transport requests"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    override suspend fun cancelTransportRequest(requestId: String): Result<Unit> {
        return try {
            val response = apiClient.apiService.cancelTransportRequest(authHeader, requestId)
            if (response.isSuccessful && response.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.error(Exception(response.body()?.message ?: "Failed to cancel transport request"))
            }
        } catch (e: Exception) {
            Result.error(e)
        }
    }

    private fun toTransportUiModel(t: com.yadadristay.data.model.TransportRequest): TransportRequestUiModel {
        return TransportRequestUiModel(
            id = t.id,
            vehicleType = VehicleType.fromString(t.vehicleType),
            route = "${t.pickupLocation} → ${t.destination}",
            pickupLocation = t.pickupLocation,
            dropoffLocation = t.destination,
            pickupTime = t.preferredDateTime ?: t.travelTime,
            dropoffTime = "",
            duration = "",
            distance = "",
            fare = 0,
            status = TransportStatus.fromString(t.status),
            driverName = null,
            driverPhone = null,
            vehicleNumber = null
        )
    }
}