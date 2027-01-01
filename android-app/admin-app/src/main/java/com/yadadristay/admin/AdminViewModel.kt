package com.yadadristay.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yadadristay.data.model.ApiResponse
import com.yadadristay.util.TokenManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.Response
import javax.inject.Inject

data class AdminUiState(
    val checkingSession: Boolean = true,
    val loggedIn: Boolean = false,
    val adminName: String = "",
    val phone: String = "",
    val otpSent: Boolean = false,
    val otp: String = "",
    val devCode: String? = null,
    val resendIn: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
    val info: String? = null,
    val tab: Int = AdminViewModel.TAB_HOME,
    val refreshing: Boolean = false,
    val dashboard: AdminStats = AdminStats(),
    val recentBookings: List<AdminRecentBooking> = emptyList(),
    val owners: List<AdminOwner> = emptyList(),
    val ownerFilter: String = "pending",
    val lodges: List<AdminLodge> = emptyList(),
    val lodgeFilter: String = "",
    val payments: List<AdminPayment> = emptyList(),
    val users: List<AdminUser> = emptyList(),
    val userSearch: String = "",
    val userRoleFilter: String = "",
    val settings: AdminSettings = AdminSettings(),
    val settingsBusinessName: String = "",
    val actingOn: String? = null
)

/**
 * Super admin session: OTP login limited to the super_admin role, plus the
 * existing admin APIs for dashboard, lodges, payments, users and settings.
 */
@HiltViewModel
class AdminViewModel @Inject constructor(
    private val api: AdminApi,
    private val tokenManager: TokenManager
) : ViewModel() {

    companion object {
        const val TAB_HOME = 0
        const val TAB_OWNERS = 1
        const val TAB_LODGES = 2
        const val TAB_PAYMENTS = 3
        const val TAB_USERS = 4
        const val TAB_SETTINGS = 5
    }

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state

    private var timerJob: Job? = null

    init {
        val user = tokenManager.getUser()
        if (tokenManager.isLoggedIn() && user?.role == ROLE_ADMIN) {
            _state.value = AdminUiState(
                checkingSession = false,
                loggedIn = true,
                adminName = user.fullName,
                phone = user.phone
            )
            loadDashboard()
        } else {
            if (tokenManager.isLoggedIn()) tokenManager.clearAuthData()
            _state.value = AdminUiState(checkingSession = false)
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
        _state.value = _state.value.copy(
            otpSent = false,
            otp = "",
            resendIn = 0,
            error = null,
            info = null,
            devCode = null
        )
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
            val response = runCatching { api.service.requestOtp(AdminOtpRequest(phone)) }.getOrNull()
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
                api.service.verifyOtp(AdminOtpVerify(phone = current.phone, code = current.otp))
            }.getOrNull()
            val body = response?.body()
            val data = body?.data

            if (response != null && response.isSuccessful && body?.success == true && data != null) {
                if (data.user.role != ROLE_ADMIN) {
                    // Never keep a session for a customer or lodge owner account.
                    tokenManager.clearAuthData()
                    _state.value = _state.value.copy(
                        loading = false,
                        error = "This app is only for the super admin account."
                    )
                    return@launch
                }
                tokenManager.saveAuthData(data.accessToken, data.refreshToken, data.user)
                _state.value = AdminUiState(
                    checkingSession = false,
                    loggedIn = true,
                    adminName = data.user.fullName,
                    phone = data.user.phone,
                    info = "Welcome, ${data.user.fullName.ifBlank { "Admin" }}"
                )
                loadDashboard()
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
        timerJob?.cancel()
        viewModelScope.launch {
            runCatching { api.service.logout() }
            tokenManager.clearAuthData()
            _state.value = AdminUiState(checkingSession = false)
        }
    }

    private fun sessionExpired(message: String) {
        tokenManager.clearAuthData()
        _state.value = AdminUiState(checkingSession = false, error = message)
    }

    // --------------------------------------------------------------- Top level

    fun selectTab(tab: Int) {
        if (_state.value.tab != tab) {
            _state.value = _state.value.copy(tab = tab, error = null, info = null)
        }
        refreshTab(tab)
    }

    fun refresh() = refreshTab(_state.value.tab)

    private fun refreshTab(tab: Int) {
        when (tab) {
            TAB_HOME -> loadDashboard()
            TAB_OWNERS -> loadOwners()
            TAB_LODGES -> loadLodges()
            TAB_PAYMENTS -> loadPayments()
            TAB_USERS -> loadUsers()
            TAB_SETTINGS -> loadSettings()
        }
    }

    fun dismissMessage() {
        _state.value = _state.value.copy(error = null, info = null)
    }

    private fun failed(response: Response<*>?, fallback: String) {
        if (response == null) {
            _state.value = _state.value.copy(
                refreshing = false,
                actingOn = null,
                loading = false,
                error = fallback
            )
            return
        }
        val (code, message) = api.parseError(response)
        if (response.code() == 401 || code == "ADMIN_LOGIN_BLOCKED" || code == "ACCOUNT_DEACTIVATED") {
            sessionExpired(
                if (response.code() == 401) "Your session expired. Please log in again." else message
            )
            return
        }
        _state.value = _state.value.copy(
            refreshing = false,
            actingOn = null,
            loading = false,
            error = message
        )
    }

    /**
     * Runs one admin change (approve, verify, activate and so on). The second
     * argument is the message to show when the backend sends no message.
     */
    private fun runAction(
        id: String,
        fallback: String,
        after: () -> Unit,
        call: suspend () -> Response<ApiResponse<AdminMessage>>
    ) {
        if (_state.value.actingOn != null) return
        _state.value = _state.value.copy(actingOn = id, error = null, info = null)
        viewModelScope.launch {
            val response = runCatching { call() }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    actingOn = null,
                    info = body.message?.takeIf { it.isNotBlank() } ?: fallback
                )
                after()
            } else {
                failed(response, "Could not connect. Check your internet and try again.")
            }
        }
    }

    // -------------------------------------------------------------- Dashboard

    fun loadDashboard(silent: Boolean = false) {
        if (!_state.value.loggedIn) return
        viewModelScope.launch {
            if (!silent) _state.value = _state.value.copy(refreshing = true)
            val response = runCatching { api.service.dashboard() }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    dashboard = body.data?.stats ?: AdminStats(),
                    recentBookings = body.data?.recent?.bookings ?: emptyList(),
                    refreshing = false
                )
            } else if (response?.code() == 401) {
                sessionExpired("Your session expired. Please log in again.")
            } else if (!silent) {
                failed(response, "Could not load the dashboard. Check your internet and try again.")
            }
        }
    }

    // ---------------------------------------------------------- Owner approvals

    fun setOwnerFilter(filter: String) {
        if (_state.value.ownerFilter != filter) {
            _state.value = _state.value.copy(ownerFilter = filter, error = null, info = null)
        }
        loadOwners()
    }

    fun loadOwners(silent: Boolean = false) {
        if (!_state.value.loggedIn) return
        viewModelScope.launch {
            if (!silent) _state.value = _state.value.copy(refreshing = true)
            val status = _state.value.ownerFilter.ifBlank { null }
            val response = runCatching { api.service.owners(status = status) }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    owners = body.data?.owners ?: emptyList(),
                    refreshing = false
                )
            } else if (response?.code() == 401) {
                sessionExpired("Your session expired. Please log in again.")
            } else if (!silent) {
                failed(response, "Could not load lodge owners. Check your internet and try again.")
            }
        }
    }

    fun approveOwner(id: String, notes: String) = runAction(
        id = id,
        fallback = "Lodge owner approved",
        after = {
            loadOwners(silent = true)
            loadUsers(silent = true)
            loadDashboard(silent = true)
        }
    ) {
        api.service.updateOwnerVerification(
            id,
            AdminOwnerVerificationRequest(action = "approve", notes = notes.ifBlank { null })
        )
    }

    fun rejectOwner(id: String, reason: String) = runAction(
        id = id,
        fallback = "Lodge owner request rejected",
        after = {
            loadOwners(silent = true)
            loadUsers(silent = true)
            loadDashboard(silent = true)
        }
    ) {
        api.service.updateOwnerVerification(
            id,
            AdminOwnerVerificationRequest(action = "reject", reason = reason)
        )
    }

    fun suspendOwner(id: String, reason: String) = runAction(
        id = id,
        fallback = "Lodge owner suspended",
        after = {
            loadOwners(silent = true)
            loadUsers(silent = true)
            loadDashboard(silent = true)
        }
    ) {
        api.service.updateOwnerVerification(
            id,
            AdminOwnerVerificationRequest(action = "suspend", reason = reason)
        )
    }

    // ----------------------------------------------------------------- Lodges

    fun setLodgeFilter(filter: String) {
        if (_state.value.lodgeFilter != filter) {
            _state.value = _state.value.copy(lodgeFilter = filter, error = null, info = null)
        }
        loadLodges()
    }

    fun loadLodges() {
        if (!_state.value.loggedIn) return
        viewModelScope.launch {
            _state.value = _state.value.copy(refreshing = true)
            val status = _state.value.lodgeFilter.ifBlank { null }
            val response = runCatching { api.service.lodges(status = status) }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    lodges = body.data?.lodges ?: emptyList(),
                    refreshing = false
                )
            } else {
                failed(response, "Could not load lodges. Check your internet and try again.")
            }
        }
    }

    fun approveLodge(id: String) = runAction(
        id = id,
        fallback = "Lodge approved successfully",
        after = {
            loadLodges()
            loadDashboard(silent = true)
        }
    ) { api.service.approveLodge(id) }

    fun rejectLodge(id: String, reason: String) = runAction(
        id = id,
        fallback = "Lodge rejected",
        after = {
            loadLodges()
            loadDashboard(silent = true)
        }
    ) { api.service.rejectLodge(id, AdminRejectLodgeRequest(reason)) }

    fun suspendLodge(id: String) = runAction(
        id = id,
        fallback = "Lodge suspended",
        after = {
            loadLodges()
            loadDashboard(silent = true)
        }
    ) { api.service.updateLodgeStatus(id, AdminStatusRequest("suspended")) }

    // --------------------------------------------------------------- Payments

    fun loadPayments() {
        if (!_state.value.loggedIn) return
        viewModelScope.launch {
            _state.value = _state.value.copy(refreshing = true)
            val response = runCatching { api.service.payments() }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    payments = body.data?.payments ?: emptyList(),
                    refreshing = false
                )
            } else {
                failed(response, "Could not load payments. Check your internet and try again.")
            }
        }
    }

    // ------------------------------------------------------------------ Users

    fun onUserSearchChange(value: String) {
        _state.value = _state.value.copy(userSearch = value, error = null)
    }

    fun setUserRoleFilter(filter: String) {
        if (_state.value.userRoleFilter != filter) {
            _state.value = _state.value.copy(userRoleFilter = filter, error = null, info = null)
        }
        loadUsers()
    }

    fun loadUsers(silent: Boolean = false) {
        if (!_state.value.loggedIn) return
        viewModelScope.launch {
            if (!silent) _state.value = _state.value.copy(refreshing = true)
            val search = _state.value.userSearch.trim().ifBlank { null }
            val role = _state.value.userRoleFilter.ifBlank { null }
            val response = runCatching { api.service.users(search = search, role = role) }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                _state.value = _state.value.copy(
                    users = body.data?.users ?: emptyList(),
                    refreshing = false
                )
            } else if (response?.code() == 401) {
                sessionExpired("Your session expired. Please log in again.")
            } else if (!silent) {
                failed(response, "Could not load users. Check your internet and try again.")
            }
        }
    }

    fun setUserActive(id: String, active: Boolean) = runAction(
        id = id,
        fallback = if (active) "User activated" else "User deactivated",
        after = {
            loadUsers(silent = true)
            loadDashboard(silent = true)
        }
    ) { api.service.updateUser(id, AdminUserUpdateRequest(isActive = active)) }

    fun setUserRole(id: String, role: String) {
        if (role != "customer" && role != "lodge_owner") {
            _state.value = _state.value.copy(error = "This role cannot be changed from the app.")
            return
        }
        runAction(
            id = id,
            fallback = "User role updated",
            after = {
                loadUsers(silent = true)
                loadOwners(silent = true)
                loadDashboard(silent = true)
            }
        ) { api.service.updateUser(id, AdminUserUpdateRequest(role = role)) }
    }

    // --------------------------------------------------------------- Settings

    fun onSettingsBusinessNameChange(value: String) {
        _state.value = _state.value.copy(settingsBusinessName = value, error = null, info = null)
    }

    fun loadSettings() {
        if (!_state.value.loggedIn) return
        viewModelScope.launch {
            _state.value = _state.value.copy(refreshing = true)
            val response = runCatching { api.service.settings() }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                val settings = body.data?.settings ?: AdminSettings()
                _state.value = _state.value.copy(
                    settings = settings,
                    settingsBusinessName = settings.business.businessName,
                    refreshing = false
                )
            } else {
                failed(response, "Could not load settings. Check your internet and try again.")
            }
        }
    }

    fun saveSettings() {
        if (_state.value.loading) return
        val businessName = _state.value.settingsBusinessName.trim()
        _state.value = _state.value.copy(loading = true, error = null, info = null)
        viewModelScope.launch {
            val response = runCatching {
                api.service.updateSettings(
                    AdminSettingsUpdate(business = AdminBusinessUpdate(businessName = businessName))
                )
            }.getOrNull()
            val body = response?.body()
            if (response != null && response.isSuccessful && body?.success == true) {
                val settings = body.data?.settings ?: _state.value.settings
                _state.value = _state.value.copy(
                    loading = false,
                    settings = settings,
                    settingsBusinessName = settings.business.businessName,
                    info = "Settings saved"
                )
            } else if (response?.code() == 401) {
                sessionExpired("Your session expired. Please log in again.")
            } else {
                failed(response, "Could not save settings. Check your internet and try again.")
            }
        }
    }
}
