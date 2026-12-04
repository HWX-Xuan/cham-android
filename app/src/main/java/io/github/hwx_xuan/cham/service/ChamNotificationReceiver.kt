package io.github.hwx_xuan.cham.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.hwx_xuan.cham.MainActivity

/** Receives the ongoing notification's actions. */
class ChamNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DETECT -> ChamService.startDetect(context)
            ACTION_OPEN -> context.startActivity(
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            )
        }
    }

    companion object {
        const val ACTION_DETECT = "io.github.hwx_xuan.cham.ACTION_DETECT"
        const val ACTION_OPEN = "io.github.hwx_xuan.cham.ACTION_OPEN"
    }
}
