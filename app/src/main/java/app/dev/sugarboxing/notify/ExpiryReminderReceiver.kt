package app.dev.sugarboxing.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import app.dev.sugarboxing.R
import app.dev.sugarboxing.data.SugarRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class ExpiryReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val today = LocalDate.now()
                val reminderDays = context.getSharedPreferences("sugar_settings", Context.MODE_PRIVATE)
                    .getInt("expiry_reminder_days", 7)
                val expiring = SugarRepository(context).membersForReminder().filter { member ->
                    val end = runCatching { LocalDate.parse(member.endDate) }.getOrNull()
                    end != null && ChronoUnit.DAYS.between(today, end) in 0..reminderDays
                }
                if (expiring.isNotEmpty()) notify(context, expiring.size, reminderDays)
            }
            pendingResult.finish()
        }
    }

    private fun notify(context: Context, count: Int, reminderDays: Int) {
        val channelId = "membership_expiry"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "만료 임박 회원",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("슈가복싱")
            .setContentText("운동 종료일이 ${reminderDays}일 이내인 회원이 ${count}명 있습니다.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(2026, notification)
    }
}
