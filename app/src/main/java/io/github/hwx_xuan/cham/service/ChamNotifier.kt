package io.github.hwx_xuan.cham.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import io.github.hwx_xuan.cham.MainActivity
import io.github.hwx_xuan.cham.R

/** Builds the ongoing status notification and its channel. */
class ChamNotifier(private val context: Context) {

    private val manager = context.getSystemService(NotificationManager::class.java)

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (manager.getNotificationChannel(CHANNEL) != null) return
        val channel = NotificationChannel(
            CHANNEL,
            context.getString(R.string.notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun build(status: String): Notification {
        ensureChannel()

        val open = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

        val detect = PendingIntent.getBroadcast(
            context,
            2,
            Intent(context, ChamNotificationReceiver::class.java).setAction(ChamNotificationReceiver.ACTION_DETECT),
            PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_cham)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(status)
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(R.drawable.ic_stat_cham, context.getString(R.string.notification_action_detect), detect)
            .build()
    }

    fun update(status: String) {
        runCatching { manager.notify(ChamService.NOTIFICATION_ID, build(status)) }
    }

    companion object {
        const val CHANNEL = "cham_status"
    }
}
