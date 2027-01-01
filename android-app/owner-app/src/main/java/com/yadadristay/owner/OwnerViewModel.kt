package com.yadadristay.owner

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.lifecycle.viewModelScope
import com.yadadristay.util.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.Response
import java.time.Instant
import javax.inject.Inject

data class OwnerUiState(
    val checkingSession: Boolean = true,
    val loggedIn: Boolean = false,
    val ownerName: String = "",
    val phone: String = "",
    val authMode: String = "login",
    val fullName: String = "",
    val registeredForApproval: Boolean = false,
    val authNotice: String? = null,
    val otpSent: Boolean = false,
    val otp: String = "",
    val devCode: String? = null,
    val resendIn: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val bookings: List<OwnerBooking> = emptyList(),
    val refreshing: Boolean = false,
    val actingOn: String? = null,
    val banner: String? = null,
    val addingLodge: Boolean = false,
    val stats: OwnerStats = OwnerStats()
)

/**
 * Lodge owner session: OTP login limited to the lodge_owner role, today's
 * bookings, check-in/check-out, and booking alerts.
 */
@HiltViewModel
class OwnerViewModel @Inject constructor(
    private val api: OwnerApi,
    private val tokenManager: TokenManager,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _state = MutableStateFlow(OwnerUiState())
    val state: StateFlow<OwnerUiState> = _state

    private val alertPrefs = appContext.getSharedPreferences("owner_alerts", Context.MODE_PRIVATE)
    private var pollJob: Job? = null
    private var timerJob: Job? = null

    companion object {
        private const val POLL_MS = 20_000L
        private const val KEY_LAST_SEEN = "last_seen_ms"
        private const val KEY_BASELINE = "baseline_done"
    }

    init {
        val user = tokenManager.getUser()
        if (tokenManager.isLoggedIn() && user != null && isOwnerAppRole(user.role)) {
            _state.value = _state.value.copy(
                checkingSession = false,
                loggedIn = true,
                ownerName = user.fullName,
                phone = user.phone
            )
            seedAlertBaseline()
            startSession()
        } else {
            if (tokenManager.isLoggedIn()) tokenManager.clearAuthData()
            _state.value = _state.value.copy(checkingSession = false)
        }
    }

    // ------------------------------------------------------------------ Login

    fun onPhoneChange(value: String) {
        _state.value = _state.value.copy(
            phone = value.filter { it.isDigit() }.take(10),
            error = null,
            info = null,
            authNotice = null
        )
    }

    fun onFullNameChange(value: String) {
        _state.value = _state.value.copy(fullName = value, error = null, authNotice = null)
    }

    /** Switches between the log in form and the sign up form. */
    fun switchAuthMode(mode: String) {
        timerJob?.cancel()
        _state.value = _state.value.copy(
            authMode = if (mode == "register") "register" else "login",
            otpSent = false,
            otp = "",
            devCode = null,
            resendIn = 0,
            loading = false,
            error = null,
            info = null,
            authNotice = null,
            registeredForApproval = false
        )
    }

    fun backToLogin() {
        switchAuthMode("login")
    }

    fun onOtpChange(value: String) {
        _state.value = _state.value.copy(otp = value.filter { it.isDigit() }.take(6), error = null)
    }

    fun changeNumber() {
        timerJob?.cancel()
        _state.value = _state.value.copy(
            otpSent = false,
            otp = "",
            resendIn = 0,
            error = null,
            info = null,
            devCode = null,
            authNotice = null
        )
    }

    fun sendOtp() {
        val current = _state.value
        val phone = current.phone
        val isRegister = current.authMode == "register"
        if (!Regex("^[6-9]\\d{9}$").matches(phone)) {
            _state.value = current.copy(error = "Enter a valid 10 digit mobile number.")
            return
        }
        if (isRegister && current.fullName.trim().length < 2) {
            _state.value = current.copy(error = "Enter your full name.")
            return
        }
        if (current.loading) return
        _state.value = current.copy(loading = true, error = null, info = null, authNotice = null)

        viewModelScope.launch {
            val response = runCatching {
                api.service.requestOtp(
                    OwnerOtpRequest(
                        phone = phone,
                        purpose = if (isRegister) "register" else "login"
                    )
                )
            }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                val data = body.data
                _state.value = _state.value.copy(
                    loading = false,
                    otpSent = true,
                    otp = "",
                    devCode = data?.devCode,
                    resendIn = data?.resendAfterSeconds ?: 30,
                    info = "OTP sent to +91 $phone"
                )
                startResendTimer()
            } else {
                showAuthFailure(response)
            }
        }
    }

    /** Shows a login or sign up error. Owner approval blocks show as a notice. */
    private fun showAuthFailure(response: Response<*>?) {
        val (code, message) = if (response != null) {
            api.parseError(response)
        } else {
            null to "Could not connect. Check your internet and try again."
        }
        val notice = if (code?.startsWith("OWNER_") == true) message else null
        _state.value = _state.value.copy(
            loading = false,
            error = if (notice == null) message else null,
            authNotice = notice
        )
    }

    private fun startResendTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _state.value.resendIn > 0) {
                delay(1_000)
                _state.value = _state.value.copy(resendIn = (_state.value.resendIn - 1).coerceAtLeast(0))
            }
        }
    }

    fun verifyOtp() {
        val current = _state.value
        if (current.otp.length != 6) {
            _state.value = current.copy(error = "Enter the 6 digit OTP.")
            return
        }
        if (current.loading) return
        if (current.authMode == "register") {
            if (current.fullName.trim().length < 2) {
                _state.value = current.copy(error = "Enter your full name.")
                return
            }
            _state.value = current.copy(loading = true, error = null, authNotice = null)
            verifyRegister(current)
            return
        }
        _state.value = current.copy(loading = true, error = null, authNotice = null)

        viewModelScope.launch {
            val response = runCatching {
                api.service.verifyOtp(OwnerOtpVerify(phone = current.phone, code = current.otp))
            }.getOrNull()
            val body = response?.body()
            val data = body?.data

            if (response != null && response.isSuccessful && body?.success == true && data != null) {
                if (!isOwnerAppRole(data.user.role)) {
                    // Never keep a session for a customer account.
                    tokenManager.clearAuthData()
                    _state.value = _state.value.copy(
                        loading = false,
                        error = "This app is only for lodge owners. Use the Yadadri Stay app instead."
                    )
                    return@launch
                }
                tokenManager.saveAuthData(data.accessToken, data.refreshToken, data.user)
                seedAlertBaseline()
                _state.value = OwnerUiState(
                    checkingSession = false,
                    loggedIn = true,
                    ownerName = data.user.fullName,
                    phone = data.user.phone,
                    info = "Welcome, ${data.user.fullName.ifBlank { "Owner" }}"
                )
                startSession()
            } else {
                showAuthFailure(response)
            }
        }
    }

    /** New lodge owner sign up: the account waits for admin approval, no session yet. */
    private fun verifyRegister(current: OwnerUiState) {
        viewModelScope.launch {
            val response = runCatching {
                api.service.verifyRegister(
                    OwnerRegisterVerify(
                        phone = current.phone,
                        code = current.otp,
                        fullName = current.fullName.trim()
                    )
                )
            }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                timerJob?.cancel()
                _state.value = _state.value.copy(
                    loading = false,
                    otpSent = false,
                    otp = "",
                    devCode = null,
                    resendIn = 0,
                    error = null,
                    info = null,
                    authNotice = null,
                    registeredForApproval = true
                )
            } else {
                showAuthFailure(response)
            }
        }
    }

    fun logout() {
        pollJob?.cancel()
        timerJob?.cancel()
        viewModelScope.launch {
            runCatching { api.service.logout() }
            tokenManager.clearAuthData()
            _state.value = OwnerUiState(checkingSession = false)
        }
    }

    private fun sessionExpired(message: String, notice: Boolean = false) {
        pollJob?.cancel()
        timerJob?.cancel()
        tokenManager.clearAuthData()
        _state.value = OwnerUiState(
            checkingSession = false,
            phone = _state.value.phone,
            error = if (notice) null else message,
            authNotice = if (notice) message else null
        )
    }

    /**
     * Logs out when the server rejects the session: an expired token, a deactivated
     * account, or an owner who was suspended or rejected after login.
     */
    private fun handleSessionBlock(response: Response<*>, code: String?, message: String): Boolean {
        val ownerBlocked = code?.startsWith("OWNER_") == true
        val blocked = response.code() == 401 || code == "ACCOUNT_DEACTIVATED" || ownerBlocked
        if (!blocked) return false
        sessionExpired(
            if (response.code() == 401) "Your session expired. Please log in again." else message,
            notice = ownerBlocked
        )
        return true
    }

    // --------------------------------------------------------------- Bookings

    private fun startSession() {
        pollJob?.cancel()
        refreshBookings(silent = true)
        loadStats()
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(POLL_MS)
                checkAlerts()
                refreshBookings(silent = true)
            }
        }
    }

    fun refreshBookings(silent: Boolean = false) {
        if (!_state.value.loggedIn) return
        viewModelScope.launch {
            if (!silent) _state.value = _state.value.copy(refreshing = true, error = null)
            val response = runCatching { api.service.ownerBookings() }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    bookings = body.data?.bookings ?: emptyList(),
                    refreshing = false
                )
                loadStats()
            } else if (response == null) {
                _state.value = _state.value.copy(
                    refreshing = false,
                    error = if (silent) _state.value.error else "Could not refresh bookings."
                )
            } else {
                val (code, message) = api.parseError(response)
                if (!handleSessionBlock(response, code, message)) {
                    _state.value = _state.value.copy(
                        refreshing = false,
                        error = if (silent) _state.value.error else message
                    )
                }
            }
        }
    }

    fun checkIn(bookingId: String) {
        if (_state.value.actingOn != null) return
        _state.value = _state.value.copy(actingOn = bookingId, error = null, info = null, banner = null)
        viewModelScope.launch {
            val response = runCatching { api.service.checkIn(bookingId) }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    actingOn = null,
                    info = body.data?.message ?: "Guest checked in successfully"
                )
                refreshBookings(silent = true)
            } else if (response == null) {
                _state.value = _state.value.copy(actingOn = null, error = "Could not check in the guest. Try again.")
            } else {
                val (code, message) = api.parseError(response)
                if (!handleSessionBlock(response, code, message)) {
                    _state.value = _state.value.copy(actingOn = null, error = message)
                }
            }
        }
    }

    fun checkOut(bookingId: String) {
        if (_state.value.actingOn != null) return
        _state.value = _state.value.copy(actingOn = bookingId, error = null, info = null, banner = null)
        viewModelScope.launch {
            val response = runCatching { api.service.checkOut(bookingId) }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    actingOn = null,
                    info = body.data?.message ?: "Guest checked out successfully"
                )
                refreshBookings(silent = true)
            } else if (response == null) {
                _state.value = _state.value.copy(actingOn = null, error = "Could not check out the guest. Try again.")
            } else {
                val (code, message) = api.parseError(response)
                if (!handleSessionBlock(response, code, message)) {
                    _state.value = _state.value.copy(actingOn = null, error = message)
                }
            }
        }
    }

    fun dismissMessage() {
        _state.value = _state.value.copy(error = null, info = null, banner = null)
    }

    /** Loads the owner dashboard summary: rooms, arrivals and bookings. */
    fun loadStats() {
        if (!_state.value.loggedIn) return
        viewModelScope.launch {
            val response = runCatching { api.service.ownerStats() }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(stats = body.data?.stats ?: OwnerStats())
            } else if (response != null) {
                val (code, message) = api.parseError(response)
                handleSessionBlock(response, code, message)
            }
        }
    }

    // ----------------------------------------------------------- Add lodge

    /**
     * Creates a lodge, adds its first room category, uploads one photo and
     * submits the lodge for admin approval, all in one step.
     */
    fun createLodge(
        name: String,
        street: String,
        city: String,
        pincode: String,
        phone: String,
        description: String,
        googleMapsLink: String = "",
        roomName: String,
        roomPrice: String,
        totalRooms: String,
        imageUri: String?
    ) {
        if (_state.value.addingLodge) return
        val cleanName = name.trim()
        val cleanStreet = street.trim()
        val cleanCity = city.trim()
        val cleanPin = pincode.trim()
        val cleanPhone = phone.trim()
        val cleanRoom = roomName.trim()
        val price = roomPrice.trim().toDoubleOrNull() ?: 0.0
        val rooms = totalRooms.trim().toIntOrNull() ?: 0

        val problem = when {
            cleanName.length < 2 -> "Enter the lodge name."
            cleanStreet.length < 2 -> "Enter the street address."
            cleanCity.length < 2 -> "Enter the city."
            !Regex("^\\d{6}$").matches(cleanPin) -> "Enter a valid 6 digit pincode."
            !Regex("^[6-9]\\d{9}$").matches(cleanPhone) -> "Enter a valid 10 digit contact phone."
            cleanRoom.length < 2 -> "Enter the room type name."
            price <= 0.0 -> "Enter a valid price per night."
            rooms < 1 -> "Enter at least 1 room."
            imageUri.isNullOrBlank() -> "Choose one lodge photo."
            else -> null
        }
        if (problem != null) {
            _state.value = _state.value.copy(error = problem, info = null)
            return
        }

        _state.value = _state.value.copy(addingLodge = true, error = null, info = null, banner = null)
        viewModelScope.launch {
            val lodgeResponse = runCatching {
                api.service.createLodge(
                    OwnerCreateLodgeRequest(
                        name = cleanName,
                        description = description.trim().ifBlank { null },
                        address = OwnerLodgeAddress(
                            street = cleanStreet,
                            city = cleanCity,
                            pincode = cleanPin,
                            googleMapsLink = googleMapsLink.trim()
                        ),
                        contact = OwnerLodgeContact(phone = cleanPhone)
                    )
                )
            }.getOrNull()
            val lodgeBody = lodgeResponse?.body()
            val lodgeId = lodgeBody?.data?.lodge?.id.orEmpty()
            if (lodgeResponse == null || !lodgeResponse.isSuccessful || lodgeBody?.success != true || lodgeId.isBlank()) {
                _state.value = _state.value.copy(
                    addingLodge = false,
                    error = lodgeResponse?.let { api.errorMessage(it) }
                        ?: "Could not create the lodge. Check your internet and try again."
                )
                return@launch
            }

            val imagePart = runCatching { buildLodgeImagePart(imageUri!!) }.getOrNull()
            if (imagePart == null) {
                _state.value = _state.value.copy(
                    addingLodge = false,
                    error = "Could not read the chosen photo. Choose it again."
                )
                return@launch
            }
            val uploadResponse = runCatching { api.service.uploadLodgeImage(lodgeId, imagePart) }.getOrNull()
            if (uploadResponse == null || !uploadResponse.isSuccessful) {
                _state.value = _state.value.copy(
                    addingLodge = false,
                    error = uploadResponse?.let { api.errorMessage(it) } ?: "Could not upload the lodge photo."
                )
                return@launch
            }

            val roomResponse = runCatching {
                api.service.createRoom(
                    OwnerCreateRoomRequest(
                        lodgeId = lodgeId,
                        name = cleanRoom,
                        description = "Added from the owner app",
                        pricing = OwnerRoomPricing(basePrice = price),
                        totalRooms = rooms
                    )
                )
            }.getOrNull()
            if (roomResponse == null || !roomResponse.isSuccessful || roomResponse.body()?.success != true) {
                _state.value = _state.value.copy(
                    addingLodge = false,
                    error = roomResponse?.let { api.errorMessage(it) } ?: "Could not add the room."
                )
                return@launch
            }

            val submitResponse = runCatching { api.service.submitLodge(lodgeId) }.getOrNull()
            if (submitResponse == null || !submitResponse.isSuccessful || submitResponse.body()?.success != true) {
                _state.value = _state.value.copy(
                    addingLodge = false,
                    error = submitResponse?.let { api.errorMessage(it) }
                        ?: "Could not submit the lodge for approval."
                )
                return@launch
            }

            _state.value = _state.value.copy(
                addingLodge = false,
                info = "Lodge submitted for admin approval"
            )
            loadStats()
        }
    }

    private fun buildLodgeImagePart(uriString: String): MultipartBody.Part? {
        val resolver = appContext.contentResolver
        val uri = Uri.parse(uriString)
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (bytes.isEmpty()) return null
        val mime = resolver.getType(uri) ?: "image/jpeg"
        val ext = when {
            mime.contains("png") -> "png"
            mime.contains("webp") -> "webp"
            else -> "jpg"
        }
        val body = bytes.toRequestBody(mime.toMediaTypeOrNull())
        return MultipartBody.Part.createFormData("images", "lodge.$ext", body)
    }

    // ---------------------------------------------------------------- Alerts

    /** The first login records the current time, so old alerts do not fire. */
    private fun seedAlertBaseline() {
        if (!alertPrefs.getBoolean(KEY_BASELINE, false) || alertPrefs.getLong(KEY_LAST_SEEN, 0L) == 0L) {
            alertPrefs.edit()
                .putBoolean(KEY_BASELINE, true)
                .putLong(KEY_LAST_SEEN, System.currentTimeMillis())
                .apply()
        }
    }

    /**
     * Checks the owner's notifications for new booking events. Each new event
     * raises a phone alert and a banner, then the booking list refreshes.
     */
    private suspend fun checkAlerts() {
        val response = runCatching { api.service.notifications(limit = 30) }.getOrNull() ?: return
        if (!response.isSuccessful) return
        val list = response.body()?.data?.notifications ?: return

        val lastSeen = alertPrefs.getLong(KEY_LAST_SEEN, 0L)
        val fresh = list.filter { parseMillis(it.createdAt) > lastSeen }
        if (fresh.isEmpty()) return

        val bookingEvents = fresh.filter { notification ->
            val type = notification.type.lowercase()
            type.startsWith("booking") || type.startsWith("checkin") || type.startsWith("checkout")
        }
        bookingEvents.sortedBy { parseMillis(it.createdAt) }.forEach { note ->
            BookingAlerts.show(appContext, note.title, note.message)
        }
        if (bookingEvents.isNotEmpty()) {
            val newest = bookingEvents.last()
            _state.value = _state.value.copy(banner = "${newest.title}: ${newest.message}")
            refreshBookings(silent = true)
        }
        val newestAt = fresh.maxOf { parseMillis(it.createdAt) }
        alertPrefs.edit().putLong(KEY_LAST_SEEN, newestAt).apply()
    }

    private fun parseMillis(value: String): Long =
        runCatching { Instant.parse(value).toEpochMilli() }.getOrDefault(0L)
}

/** Lodge owners and the single platform admin can use the owner app. */
private fun isOwnerAppRole(role: String?): Boolean = role == ROLE_OWNER || role == "super_admin"
