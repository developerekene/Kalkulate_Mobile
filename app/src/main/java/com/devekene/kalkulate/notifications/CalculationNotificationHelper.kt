package com.devekene.kalkulate.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.devekene.kalkulate.MainActivity
import com.devekene.kalkulate.R
import java.util.concurrent.atomic.AtomicInteger

object CalculationNotificationHelper {

  const val CHANNEL_ID = "kalkulate_calculations_channel"
  private const val GROUP_KEY_CALCULATIONS = "com.devekene.kalkulate.CALCULATIONS"
  private const val ROYAL_BLUE_ARGB = 0xFF1D4ED8.toInt()
  private val notificationIdCounter = AtomicInteger(1000)

  fun ensureChannelCreated(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val name = context.getString(R.string.notif_channel_name)
      val descriptionText = context.getString(R.string.notif_channel_desc)
      val channel =
        NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH).apply {
          description = descriptionText
          enableVibration(true)
          setShowBadge(true)
        }
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      manager?.createNotificationChannel(channel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    val runtimeGranted =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
  }

  fun notifyCalculationCompleted(
    context: Context,
    expression: String,
    result: String,
    angleMode: String,
  ): Boolean {
    val cleanExpr = expression.trim()
    val cleanResult = result.trim()
    if (cleanExpr.isEmpty() || cleanResult.isEmpty()) return false

    val summaryText = "$cleanExpr = $cleanResult"
    val expandedText = "$cleanExpr = $cleanResult\nAngle Mode: $angleMode"
    return postNotification(
      context = context,
      title = context.getString(R.string.notif_calc_title),
      shortText = summaryText,
      bigText = expandedText,
    )
  }

  fun notifyTestNotification(context: Context): Boolean {
    return postNotification(
      context = context,
      title = context.getString(R.string.notif_test_title),
      shortText = context.getString(R.string.notif_test_body),
      bigText = context.getString(R.string.notif_test_body),
    )
  }

  private fun postNotification(
    context: Context,
    title: String,
    shortText: String,
    bigText: String,
  ): Boolean {
    ensureChannelCreated(context)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }

    val notificationManager = NotificationManagerCompat.from(context)
    if (!notificationManager.areNotificationsEnabled()) return false

    val launchIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        0,
        launchIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_kalkulate)
        .setColor(ROYAL_BLUE_ARGB)
        .setContentTitle(title)
        .setContentText(shortText)
        .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        .setGroup(GROUP_KEY_CALCULATIONS)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .build()

    val id = notificationIdCounter.incrementAndGet()
    notificationManager.notify(id, notification)
    return true
  }
}
