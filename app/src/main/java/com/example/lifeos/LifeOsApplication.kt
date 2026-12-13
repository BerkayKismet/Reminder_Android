package com.example.lifeos

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.lifeos.notification.BluetoothContextMonitor
import com.example.lifeos.notification.NotificationChannels
import com.example.lifeos.notification.WifiContextMonitor
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LifeOsApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var wifiContextMonitor: WifiContextMonitor

    @Inject
    lateinit var bluetoothContextMonitor: BluetoothContextMonitor

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureTaskRemindersChannel(this)
        NotificationChannels.ensureDailyDigestChannel(this)
        wifiContextMonitor.start()
        bluetoothContextMonitor.start()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}
