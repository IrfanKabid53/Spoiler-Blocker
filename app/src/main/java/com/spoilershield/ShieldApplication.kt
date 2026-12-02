package com.spoilershield

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.spoilershield.data.ShieldRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class ShieldApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    lateinit var repo: ShieldRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repo = ShieldRepository(this, appScope)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ALERTS, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    companion object { const val CHANNEL_ALERTS = "alerts" }
}
