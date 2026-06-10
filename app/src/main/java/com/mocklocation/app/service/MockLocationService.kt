package com.mocklocation.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.mocklocation.app.ui.MainActivity

class MockLocationService : Service() {

    private lateinit var mockProvider: MockLocationProvider
    private val handler = Handler(Looper.getMainLooper())
    private var updateRunnable: Runnable? = null

    private var targetLatitude: Double = 0.0
    private var targetLongitude: Double = 0.0
    private var updateIntervalMs: Long = 2000L

    companion object {
        const val CHANNEL_ID = "mock_location_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.mocklocation.app.START_MOCK"
        const val ACTION_STOP = "com.mocklocation.app.STOP_MOCK"
        const val EXTRA_LATITUDE = "latitude"
        const val EXTRA_LONGITUDE = "longitude"
        const val EXTRA_INTERVAL = "interval"

        private var isRunning = false

        fun isServiceRunning(): Boolean = isRunning

        fun start(context: Context, latitude: Double, longitude: Double, intervalMs: Long = 2000L) {
            val intent = Intent(context, MockLocationService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_LATITUDE, latitude)
                putExtra(EXTRA_LONGITUDE, longitude)
                putExtra(EXTRA_INTERVAL, intervalMs)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MockLocationService::class.java))
        }
    }

    override fun onCreate() {
        super.onCreate()
        mockProvider = MockLocationProvider(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                targetLatitude = intent.getDoubleExtra(EXTRA_LATITUDE, 0.0)
                targetLongitude = intent.getDoubleExtra(EXTRA_LONGITUDE, 0.0)
                updateIntervalMs = intent.getLongExtra(EXTRA_INTERVAL, 2000L)
                startMocking()
            }
            ACTION_STOP -> {
                stopMocking()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                if (targetLatitude != 0.0 && targetLongitude != 0.0) {
                    startMocking()
                }
            }
        }
        return START_STICKY
    }

    private fun startMocking() {
        if (mockProvider.setupProvider()) {
            isRunning = true
            val notification = buildNotification()
            startForeground(NOTIFICATION_ID, notification)

            val runnable = object : Runnable {
                override fun run() {
                    mockProvider.pushLocation(targetLatitude, targetLongitude)
                    handler.postDelayed(this, updateIntervalMs)
                }
            }
            updateRunnable = runnable
            handler.post(runnable)
        }
    }

    private fun stopMocking() {
        isRunning = false
        updateRunnable?.let { handler.removeCallbacks(it) }
        updateRunnable = null
        mockProvider.tearDownProvider()
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopMocking()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, MockLocationService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("定位修改器运行中")
            .setContentText("模拟位置: %.6f, %.6f".format(targetLatitude, targetLongitude))
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_media_pause, "停止", stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "定位模拟", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "显示定位模拟运行状态"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
}
