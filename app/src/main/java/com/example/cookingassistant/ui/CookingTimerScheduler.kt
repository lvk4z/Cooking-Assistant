package com.example.cookingassistant.ui

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.cookingassistant.R

class CookingTimerScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = requireNotNull(appContext.getSystemService(AlarmManager::class.java)) {
        "AlarmManager is unavailable"
    }

    fun schedule(
        recipeId: Int,
        recipeTitle: String,
        stepIndex: Int,
        endTimeMillis: Long,
        timerDoneText: String? = null
    ) {
        createNotificationChannel(appContext)
        notificationManager(appContext).cancel(notificationId(recipeId, stepIndex))
        val operation = getPendingIntent(appContext, recipeId, recipeTitle, stepIndex, timerDoneText)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    endTimeMillis,
                    operation
                )
            } catch (error: SecurityException) {
                Log.w("CookingTimer", "Exact alarm unavailable; using an inexact alarm", error)
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    endTimeMillis,
                    operation
                )
            }
        } else {
            Log.w("CookingTimer", "Exact alarm access not granted; using an inexact alarm")
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                endTimeMillis,
                operation
            )
        }
    }

    fun cancel(recipeId: Int, recipeTitle: String, stepIndex: Int) {
        val operation = getPendingIntent(appContext, recipeId, recipeTitle, stepIndex)
        alarmManager.cancel(operation)
        notificationManager(appContext).cancel(notificationId(recipeId, stepIndex))
    }

    companion object {
        private const val CHANNEL_ID = "cooking_timer"
        private const val EXTRA_RECIPE_ID = "recipe_id"
        private const val EXTRA_RECIPE_TITLE = "recipe_title"
        private const val EXTRA_STEP_INDEX = "step_index"
        private const val EXTRA_TIMER_DONE_TEXT = "timer_done_text"
        private const val ACTION_TIMER_FINISHED = "com.example.cookingassistant.TIMER_FINISHED"

        fun hasExactAlarmAccess(context: Context): Boolean {
            val alarmManager = requireNotNull(context.getSystemService(AlarmManager::class.java)) {
                "AlarmManager is unavailable"
            }
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
        }

        fun notificationPermissionGranted(context: Context): Boolean {
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        }

        private fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.timer_notification_channel),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.timer_notification_channel_description)
                setSound(
                    sound,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
            }
            notificationManager(context).createNotificationChannel(channel)
        }

        private fun getPendingIntent(
            context: Context,
            recipeId: Int,
            recipeTitle: String,
            stepIndex: Int,
            timerDoneText: String? = null
        ): PendingIntent {
            val intent = Intent(context, CookingTimerFinishedReceiver::class.java).apply {
                action = ACTION_TIMER_FINISHED
                data = Uri.parse("cooking-assistant://timer/$recipeId/$stepIndex")
                putExtra(EXTRA_RECIPE_ID, recipeId)
                putExtra(EXTRA_RECIPE_TITLE, recipeTitle)
                putExtra(EXTRA_STEP_INDEX, stepIndex)
                if (!timerDoneText.isNullOrBlank()) {
                    putExtra(EXTRA_TIMER_DONE_TEXT, timerDoneText)
                }
            }
            return PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun notificationManager(context: Context): NotificationManager {
            return requireNotNull(context.getSystemService(NotificationManager::class.java)) {
                "NotificationManager is unavailable"
            }
        }

        private fun notificationId(recipeId: Int, stepIndex: Int) = recipeId * 1000 + stepIndex

        internal fun showFinishedNotification(
            context: Context,
            recipeId: Int,
            recipeTitle: String,
            stepIndex: Int,
            timerDoneText: String? = null
        ) {
            createNotificationChannel(context)
            if (!notificationPermissionGranted(context)) {
                Log.w("CookingTimer", "Timer finished, but notification permission is not granted")
                return
            }
            val contentText = if (timerDoneText.isNullOrBlank()) {
                context.getString(R.string.timer_notification_text, stepIndex + 1)
            } else {
                context.getString(
                    R.string.timer_notification_text_with_action,
                    stepIndex + 1,
                    timerDoneText
                )
            }
            val notification = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle(context.getString(R.string.timer_notification_title, recipeTitle))
                .setContentText(contentText)
                .setStyle(Notification.BigTextStyle().bigText(contentText))
                .setCategory(Notification.CATEGORY_ALARM)
                .setAutoCancel(true)
                .build()
            notificationManager(context).notify(notificationId(recipeId, stepIndex), notification)
            Log.d("CookingTimer", "Timer finished for step ${stepIndex + 1}")
        }
    }
}

class CookingTimerFinishedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val recipeId = intent.getIntExtra("recipe_id", -1)
        val recipeTitle = intent.getStringExtra("recipe_title")
        val stepIndex = intent.getIntExtra("step_index", -1)
        val timerDoneText = intent.getStringExtra("timer_done_text")
        if (recipeId < 0 || stepIndex < 0 || recipeTitle.isNullOrBlank()) {
            Log.e("CookingTimer", "Timer alarm received invalid data")
            return
        }
        CookingTimerScheduler.showFinishedNotification(
            context,
            recipeId,
            recipeTitle,
            stepIndex,
            timerDoneText
        )
    }
}
