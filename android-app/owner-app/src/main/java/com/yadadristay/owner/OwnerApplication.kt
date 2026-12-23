package com.yadadristay.owner

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class OwnerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        BookingAlerts.ensureChannel(this)
    }
}
