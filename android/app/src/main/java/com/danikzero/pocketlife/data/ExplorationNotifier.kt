package com.danikzero.pocketlife.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.danikzero.pocketlife.MainActivity
import com.danikzero.pocketlife.R
import com.danikzero.pocketlife.engine.ExplorationUpdate
import com.danikzero.pocketlife.overlay.PetOverlayService

object ExplorationNotifier {
    private const val CHANNEL_ID = "exploration_events"
    private const val CLUE_NOTIFICATION_ID = 42
    private const val DISCOVERY_NOTIFICATION_ID = 43

    fun prepare(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        createChannel(context, manager)
    }

    fun notifyIfScreenIsOff(context: Context, update: ExplorationUpdate) {
        if (update.newClues == 0 && update.newEncounters == 0) return

        val powerManager = context.getSystemService(PowerManager::class.java) ?: return
        if (powerManager.isInteractive) {
            val emotion = if (update.newEncounters > 0) "19_sparkles" else "06_idea"
            PetOverlayService.showEmotion(context, emotion)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        createChannel(context, manager)

        val isDiscovery = update.newEncounters > 0
        val notificationId = if (isDiscovery) DISCOVERY_NOTIFICATION_ID else CLUE_NOTIFICATION_ID
        val title = context.getString(if (isDiscovery) R.string.exploration_notification_discovery_title else R.string.exploration_notification_clue_title)
        val body = context.getString(if (isDiscovery) R.string.exploration_notification_discovery_body else R.string.exploration_notification_clue_body)
        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        manager.notify(notificationId, notification)
    }

    private fun createChannel(context: Context, manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, context.getString(R.string.exploration_notification_channel), NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
    }
}
