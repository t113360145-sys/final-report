package com.example.plantcare.reminder

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.plantcare.MainActivity
import com.example.plantcare.R
import com.example.plantcare.data.PlantDatabase
import com.example.plantcare.data.daysUntilWater
import com.example.plantcare.data.waterStatus
import java.time.LocalDate
import java.time.ZoneId

/**
 * 澆水提醒服務。啟動時先檢查一次，之後每 30 分鐘檢查一次，
 * 發現該澆水的植物就發通知並存進通知紀錄。每棵植物一天最多提醒一次。
 */
class ReminderService : Service() {

    private val handler = Handler(Looper.getMainLooper())

    private val checkTask = object : Runnable {
        override fun run() {
            checkPlants()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
        isRunning = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 前景服務啟動後必須立刻顯示常駐通知，否則系統會強制結束 App
        startForeground(
            SERVICE_NOTIFICATION_ID,
            NotificationCompat.Builder(this, CHANNEL_SERVICE)
                .setSmallIcon(R.drawable.ic_leaf)
                .setContentTitle("澆水提醒執行中")
                .setContentIntent(openAppIntent())
                .setOngoing(true)
                .build()
        )
        handler.removeCallbacks(checkTask)
        handler.post(checkTask)
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(checkTask)
        isRunning = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("MissingPermission") // 開啟服務前 MainActivity 已經要求過通知權限
    private fun checkPlants() {
        val database = PlantDatabase.get(this)
        val startOfToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault())
            .toInstant().toEpochMilli()

        for (plant in database.plants()) {
            val days = daysUntilWater(plant)
            val needsWater = days == null || days <= 0
            val remindedToday = database.lastReminded(plant.id) >= startOfToday
            if (!needsWater || remindedToday) continue

            val title = "${plant.name}該澆水了"
            val message = waterStatus(days)
            NotificationManagerCompat.from(this).notify(
                REMINDER_ID_BASE + plant.id.toInt(),
                NotificationCompat.Builder(this, CHANNEL_REMINDER)
                    .setSmallIcon(R.drawable.ic_leaf)
                    .setContentTitle(title)
                    .setContentText(message)
                    .setContentIntent(openAppIntent())
                    .setAutoCancel(true)
                    .build()
            )
            database.addNotice(title, message)
            database.setLastReminded(plant.id, System.currentTimeMillis())
        }
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
    )

    private fun createChannels() {
        val manager = NotificationManagerCompat.from(this)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(
                CHANNEL_SERVICE, NotificationManagerCompat.IMPORTANCE_LOW
            ).setName("提醒服務狀態").build()
        )
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(
                CHANNEL_REMINDER, NotificationManagerCompat.IMPORTANCE_DEFAULT
            ).setName("澆水提醒").build()
        )
    }

    companion object {
        private const val CHANNEL_SERVICE = "service"
        private const val CHANNEL_REMINDER = "reminder"
        private const val SERVICE_NOTIFICATION_ID = 1
        private const val REMINDER_ID_BASE = 1000
        private const val CHECK_INTERVAL_MS = 30 * 60 * 1000L

        @Volatile
        var isRunning = false
            private set

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context, Intent(context, ReminderService::class.java)
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ReminderService::class.java))
        }
    }
}
