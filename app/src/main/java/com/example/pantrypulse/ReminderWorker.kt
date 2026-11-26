package com.example.pantrypulse

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val localized = applicationContext.localizedContext()
        val store = PantryStore(applicationContext)
        if (!store.prefs.getBoolean("reminders",false)) return Result.success()
        val now = System.currentTimeMillis()
        val today = SimpleDateFormat("yyyy-MM-dd",Locale.US).format(now)
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        // Doze can delay work. Never deliver yesterday's trigger in the morning.
        if (hour < 16 || store.prefs.getString("lastReminder","") == today) return Result.success()
        val urgent = store.load().filter { !it.demo && it.remaining(now) in 1..(2*DAY) }
        if (urgent.isEmpty()) return Result.success()
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(applicationContext,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return Result.success()
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(
            NotificationChannel("dinner",localized.localizedText("Daily dinner idea"),NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(applicationContext,0,
            Intent(applicationContext,MainActivity::class.java).putExtra("meal",true),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val recipe = MealPlanner.local(urgent)
        val text = recipe?.let { localized.localizedText("%1\$s · %2\$d min. Use your ingredients while they’re fresh.", localized.localizedText(it.title), it.minutes) }
            ?: localized.localizedText("Your ingredients may need using soon. Plan dinner.")
        manager.notify(430,NotificationCompat.Builder(applicationContext,"dinner")
            .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(localized.localizedText("Your fridge has dinner plans"))
            .setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open).addAction(0,localized.localizedText("See dinner"),open).setAutoCancel(true).build())
        store.prefs.edit().putString("lastReminder",today).apply()
        return Result.success()
    }
    companion object {
        fun schedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context)
            if(!enabled) { wm.cancelUniqueWork("dinner"); return }
            val now = Calendar.getInstance()
            val next = (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY,16); set(Calendar.MINUTE,30); set(Calendar.SECOND,0)
                if(timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR,1)
            }
            wm.enqueueUniquePeriodicWork("dinner",ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<ReminderWorker>(24,TimeUnit.HOURS)
                    .setInitialDelay(next.timeInMillis-now.timeInMillis,TimeUnit.MILLISECONDS).build())
        }
    }
}
