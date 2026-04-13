package com.darzi.app.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.darzi.app.R
import com.darzi.app.admin.AdminDashboardActivity
import com.darzi.app.firebase.FirestoreService
import java.util.concurrent.TimeUnit

class DeliveryReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        return try {
            val orders = FirestoreService.getAllOrders()
            val now = System.currentTimeMillis()
            val twoDays = TimeUnit.DAYS.toMillis(2)

            val upcoming = orders.filter { order ->
                order.estimatedDelivery > 0 &&
                order.status != "Delivered" &&
                (order.estimatedDelivery - now) in 0..twoDays
            }

            if (upcoming.isNotEmpty()) {
                showNotification(upcoming.size, upcoming.joinToString(", ") { it.customerName })
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun showNotification(count: Int, names: String) {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Delivery Reminders", NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = "Upcoming order delivery alerts" }
            )
        }

        val intent = Intent(applicationContext, AdminDashboardActivity::class.java)
            .apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK }
        val pending = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (count == 1) "1 delivery due soon" else "$count deliveries due soon"
        val text = "Orders for: $names"

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "delivery_reminders"
        const val NOTIFICATION_ID = 1001
        const val WORK_NAME = "DailyDeliveryReminder"
    }
}
