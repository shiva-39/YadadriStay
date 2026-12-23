package com.yadadristay.owner

import android.content.Context
import androidx.lifecycle.ViewModel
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
import java.time.Instant
import javax.inject.Inject

data class OwnerUiState(
    val checkingSession: Boolean = true,
    val loggedIn: Boolean = false,
    val ownerName: String = "",
    val phone: String = "",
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
    val banner: String? = null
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
        if (tokenManager.isLoggedIn() && user?.role == ROLE_OWNER) {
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
            info = null
        )
    }

    fun onOtpChange(value: String) {
        _state.value = _state.value.copy(otp = value.filter { it.isDigit() }.take(6), error = null)
    }

    fun changeNumber() {
        timerJob?.cancel()
        _state.value = _state.value.copy(otpSent = false, otp = "", resendIn = 0, error = null, info = null, devCode = null)
    }

    fun sendOtp() {
        val phone = _state.value.phone
        if (!Regex("^[6-9]\\d{9}$").matches(phone)) {
            _state.value = _state.value.copy(error = "Enter a valid 10 digit mobile number.")
            return
        }
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, error = null, info = null)

        viewModelScope.launch {
            val response = runCatching { api.service.requestOtp(OwnerOtpRequest(phone)) }.getOrNull()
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
                _state.value = _state.value.copy(
                    loading = false,
                    error = response?.let { api.errorMessage(it) }
                        ?: "Could not connect. Check your internet and try again."
                )
            }
        }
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
        _state.value = current.copy(loading = true, error = null)

        viewModelScope.launch {
            val response = runCatching {
                api.service.verifyOtp(OwnerOtpVerify(phone = current.phone, code = current.otp))
            }.getOrNull()
            val body = response?.body()
            val data = body?.data

            if (response != null && response.isSuccessful && body?.success == true && data != null) {
                if (data.user.role != ROLE_OWNER) {
                    // Never keep a session for a customer or admin account.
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
                _state.value = _state.value.copy(
                    loading = false,
                    error = response?.let { api.errorMessage(it) }
                        ?: "Could not connect. Check your internet and try again."
                )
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

    private fun sessionExpired(message: String) {
        pollJob?.cancel()
        tokenManager.clearAuthData()
        _state.value = OwnerUiState(checkingSession = false, error = message, resendIn = 0)
    }

    // --------------------------------------------------------------- Bookings

    private fun startSession() {
        pollJob?.cancel()
        refreshBookings(silent = true)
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
            } else if (response?.code() == 401) {
                sessionExpired("Your session expired. Please log in again.")
            } else {
                _state.value = _state.value.copy(
                    refreshing = false,
                    error = if (silent) _state.value.error
                    else response?.let { api.errorMessage(it) } ?: "Could not refresh bookings."
                )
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
            } else if (response?.code() == 401) {
                sessionExpired("Your session expired. Please log in again.")
            } else {
                _state.value = _state.value.copy(
                    actingOn = null,
                    error = response?.let { api.errorMessage(it) } ?: "Could not check in the guest. Try again."
                )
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
            } else if (response?.code() == 401) {
                sessionExpired("Your session expired. Please log in again.")
            } else {
                _state.value = _state.value.copy(
                    actingOn = null,
                    error = response?.let { api.errorMessage(it) } ?: "Could not check out the guest. Try again."
                )
            }
        }
    }

    fun dismissMessage() {
        _state.value = _state.value.copy(error = null, info = null, banner = null)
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
