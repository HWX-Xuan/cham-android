package io.github.hwx_xuan.cham.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.container
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.TimeZone

/**
 * Hosts the ongoing status notification. Foreground service so the entry stays
 * in the shade even when the activity is gone; the tile and the notification
 * action both land here.
 */
class ChamService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var notifier: ChamNotifier

    override fun onCreate() {
        super.onCreate()
        notifier = ChamNotifier(this)
        goForeground(statusText())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DETECT -> scope.launch { runDetect() }
            ACTION_SWITCH_FAVORITE -> {
                val code = intent.getStringExtra(EXTRA_COUNTRY)
                if (code != null) scope.launch { switchFavorite(code) }
            }
            ACTION_REFRESH -> scope.launch { notifier.update(statusText()) }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun goForeground(status: String) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notifier.build(status),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notifier.build(status))
            }
        }
    }

    private suspend fun runDetect() {
        notifier.update(getString(R.string.notification_detecting))
        val result = SwitchEngine(application.container).detectAndSwitch()
        val text = when (result) {
            is QuickResult.Switched ->
                "${result.country.code} · ${result.zoneId}" +
                    (result.languageTag?.let { " · $it" } ?: "")

            is QuickResult.NeedsChoice -> getString(R.string.notification_needs_choice)
            is QuickResult.NoBackend -> getString(R.string.notification_no_backend)
            is QuickResult.Failed -> getString(R.string.notification_failed)
        }
        notifier.update(text)
    }

    private suspend fun switchFavorite(code: String) {
        notifier.update(getString(R.string.notification_switching))
        val container = application.container
        val country = container.catalog.find(code)
        val result = if (country == null) {
            QuickResult.Failed("no_country")
        } else {
            SwitchEngine(container).applyCountry(country)
        }
        notifier.update(
            when (result) {
                is QuickResult.Switched ->
                    "${result.country.code} · ${result.zoneId}" +
                        (result.languageTag?.let { " · $it" } ?: "")

                is QuickResult.Failed -> getString(R.string.notification_failed)
                is QuickResult.NoBackend -> getString(R.string.notification_no_backend)
                is QuickResult.NeedsChoice -> getString(R.string.notification_needs_choice)
            },
        )
    }

    private fun statusText(): String =
        "${TimeZone.getDefault().id} · ${Locale.getDefault().toLanguageTag()}"

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_DETECT = "io.github.hwx_xuan.cham.service.DETECT"
        const val ACTION_REFRESH = "io.github.hwx_xuan.cham.service.REFRESH"
        const val ACTION_SWITCH_FAVORITE = "io.github.hwx_xuan.cham.service.SWITCH_FAVORITE"
        const val EXTRA_COUNTRY = "country"

        fun sync(context: Context) {
            context.startService(Intent(context, ChamService::class.java).setAction(ACTION_REFRESH))
        }

        fun start(context: Context) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(Intent(context, ChamService::class.java))
                } else {
                    context.startService(Intent(context, ChamService::class.java))
                }
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ChamService::class.java))
        }

        fun switchFavorite(context: Context, countryCode: String) {
            runCatching {
                val intent = Intent(context, ChamService::class.java)
                    .setAction(ACTION_SWITCH_FAVORITE)
                    .putExtra(EXTRA_COUNTRY, countryCode)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }

        fun startDetect(context: Context) {
            runCatching {
                val intent = Intent(context, ChamService::class.java).setAction(ACTION_DETECT)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            }
        }
    }
}
