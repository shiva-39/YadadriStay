package com.yadadristay.util

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Keeps app screens in step with the server and the other apps.
 *
 * While the app is in the foreground it asks the public /api/sync/state
 * endpoint every few seconds whether data changed. Any change (a booking
 * from the web, an admin action, a booking that expired, a price update)
 * bumps [tick], and screens reload their data.
 *
 * Uses a plain OkHttp call so it has no dependency on login state.
 */
object SyncMonitor {

    private const val POLL_INTERVAL_MS = 8_000L

    private val _tick = MutableStateFlow(0L)
    val tick: StateFlow<Long> = _tick

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    private var pollJob: Job? = null
    private var lastSignature: String? = null

    private val stateUrl: String
        get() = Constants.BASE_URL.trimEnd('/') + "/sync/state"

    /** Called when the app comes to the foreground. */
    @Synchronized
    fun onAppForeground() {
        // Returning to the app refreshes the open screen once.
        if (lastSignature != null) {
            _tick.value = _tick.value + 1
        }
        if (pollJob?.isActive == true) return

        pollJob = scope.launch {
            while (isActive) {
                checkNow()
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    /** Called when the app goes to the background. */
    @Synchronized
    fun onAppBackground() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun checkNow() {
        try {
            val request = Request.Builder()
                .url(stateUrl)
                .header("Accept", "application/json")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return
                val body = response.body?.string() ?: return
                val data = JSONObject(body).optJSONObject("data") ?: return
                val signature = "${data.optLong("seq", 0)}:${data.optLong("at", 0)}"
                val previous = lastSignature
                lastSignature = signature
                if (previous != null && previous != signature) {
                    _tick.value = _tick.value + 1
                }
            }
        } catch (_: Exception) {
            // Offline, or the server does not have the sync endpoint yet.
            // The app keeps working and tries again on the next poll.
        }
    }
}
