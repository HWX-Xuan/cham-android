package io.github.hwx_xuan.cham.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.container
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Hosts the ongoing status notification and, only when the user opts into
 * [AppSettings.autoSwitch], watches network changes to trigger cooldown-gated
 * location checks.
 */
class ChamService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var notifier: ChamNotifier
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var networkDebounceJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        notifier = ChamNotifier(this)
        goForeground(fallbackStatusText())
        scope.launch {
            notifier.update(resolveLiveStatusText())
            syncNetworkWatcher()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DETECT -> scope.launch { runDetect() }
            ACTION_SWITCH_FAVORITE -> {
                val code = intent.getStringExtra(EXTRA_COUNTRY)
                if (code != null) scope.launch { switchFavorite(code) }
            }
            ACTION_REFRESH -> scope.launch {
                notifier.update(resolveLiveStatusText())
                syncNetworkWatcher()
            }
            ACTION_SYNC_AUTO_SWITCH -> scope.launch {
                syncNetworkWatcher()
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterNetworkWatcher()
        scope.cancel()
        super.onDestroy()
    }

    private fun syncNetworkWatcher() {
        val enabled = runCatching { application.container.settings.load().autoSwitch }.getOrDefault(false)
        if (enabled && networkCallback == null) {
            registerNetworkWatcher()
        } else if (!enabled && networkCallback != null) {
            unregisterNetworkWatcher()
        }
    }

    private fun registerNetworkWatcher() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                networkDebounceJob?.cancel()
                networkDebounceJob = scope.launch {
                    delay(3_000L)
                    runAutoSwitch()
                }
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching {
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        }
    }

    private fun unregisterNetworkWatcher() {
        networkDebounceJob?.cancel()
        networkDebounceJob = null
        val cb = networkCallback ?: return
        networkCallback = null
        runCatching {
            getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb)
        }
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

    private suspend fun runAutoSwitch() {
        val result = SwitchEngine(application.container).detectAndAutoSwitch()
        val lang = effectiveLanguage()
        when (result) {
            is QuickResult.Switched -> notifier.update(
                "${result.country.code} · ${result.zoneId}" +
                    (result.languageTag?.let { " · $it" } ?: ""),
            )
            is QuickResult.AskBeforeSwitch -> notifier.update(
                getString(R.string.notification_ask_switch, result.country.displayName(lang)),
            )
            is QuickResult.NeedsChoice -> notifier.update(getString(R.string.notification_needs_choice))
            QuickResult.Unchanged, QuickResult.NoBackend, is QuickResult.Failed -> Unit
        }
    }

    private suspend fun runDetect() {
        notifier.update(getString(R.string.notification_detecting))
        val result = SwitchEngine(application.container).detectAndSwitch()
        val text = when (result) {
            is QuickResult.Switched ->
                "${result.country.code} · ${result.zoneId}" +
                    (result.languageTag?.let { " · $it" } ?: "")

            is QuickResult.AskBeforeSwitch ->
                getString(R.string.notification_ask_switch, result.country.displayName(effectiveLanguage()))

            is QuickResult.NeedsChoice -> getString(R.string.notification_needs_choice)
            is QuickResult.NoBackend -> getString(R.string.notification_no_backend)
            is QuickResult.Failed -> getString(R.string.notification_failed)
            QuickResult.Unchanged -> resolveLiveStatusText()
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

                is QuickResult.AskBeforeSwitch ->
                    getString(R.string.notification_ask_switch, result.country.displayName(effectiveLanguage()))

                is QuickResult.Failed -> getString(R.string.notification_failed)
                is QuickResult.NoBackend -> getString(R.string.notification_no_backend)
                is QuickResult.NeedsChoice -> getString(R.string.notification_needs_choice)
                QuickResult.Unchanged -> resolveLiveStatusText()
            },
        )
    }

    private fun effectiveLanguage(): String {
        val mode = runCatching { application.container.settings.load().languageMode }.getOrDefault("system")
        return when (mode) {
            "zh" -> "zh"
            "en" -> "en"
            else -> Locale.getDefault().language
        }
    }

    private suspend fun resolveLiveStatusText(): String {
        val backend = runCatching { application.container.backends.resolve() }.getOrNull()
        val zone = backend?.takeIf { it.isPrivileged }?.timeZone?.current()
            ?: TimeZone.getDefault().id
        val locale = backend?.takeIf { it.isPrivileged }?.locale?.current()
            ?: Locale.getDefault().toLanguageTag()
        return "$zone · $locale"
    }

    private fun fallbackStatusText(): String =
        "${TimeZone.getDefault().id} · ${Locale.getDefault().toLanguageTag()}"

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_DETECT = "io.github.hwx_xuan.cham.service.DETECT"
        const val ACTION_REFRESH = "io.github.hwx_xuan.cham.service.REFRESH"
        const val ACTION_SYNC_AUTO_SWITCH = "io.github.hwx_xuan.cham.service.SYNC_AUTO_SWITCH"
        const val ACTION_SWITCH_FAVORITE = "io.github.hwx_xuan.cham.service.SWITCH_FAVORITE"
        const val EXTRA_COUNTRY = "country"

        fun sync(context: Context) {
            runCatching {
                context.startService(Intent(context, ChamService::class.java).setAction(ACTION_REFRESH))
            }
        }

        fun syncAutoSwitch(context: Context, enabled: Boolean, keepNotification: Boolean) {
            if (enabled || keepNotification) {
                runCatching {
                    val intent = Intent(context, ChamService::class.java).setAction(ACTION_SYNC_AUTO_SWITCH)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                }
            } else {
                stop(context)
            }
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
