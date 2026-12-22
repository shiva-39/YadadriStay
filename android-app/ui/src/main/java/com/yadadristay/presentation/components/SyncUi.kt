package com.yadadristay.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yadadristay.util.SyncMonitor

/**
 * A counter that grows when server data changes or the app returns to the
 * foreground. Use it as a LaunchedEffect key to reload read-only screens.
 */
@Composable
fun rememberSyncTick(): Long {
    val tick by SyncMonitor.tick.collectAsStateWithLifecycle()
    return tick
}
