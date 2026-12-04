package io.github.hwx_xuan.cham.core.privileged

/**
 * What a privileged backend can actually do on this device. The UI uses this to
 * decide whether to offer a direct switch or to fall back to a settings intent.
 */
enum class BackendKind {
    SHIZUKU,
    ROOT,
    NONE,
}

data class ShellResult(
    val exitCode: Int,
    val output: String,
    val error: String,
) {
    val succeeded: Boolean get() = exitCode == 0
}

/** Runs a shell command with whatever identity the backend has. */
fun interface ShellRunner {
    suspend fun run(command: String): ShellResult
}

/**
 * The exact commands Cham depends on. Kept in one place so the behaviour can be
 * unit tested without a device and reviewed against the platform docs.
 */
object ShellCommands {
    const val READ_TIME_ZONE = "getprop persist.sys.timezone"
    const val DISABLE_AUTO_TIME_ZONE = "settings put global auto_time_zone 0"
    const val READ_DEVICE_LOCALE = "cmd locale get-device-locale"

    fun setTimeZone(zoneId: String): String = "cmd alarm set-timezone $zoneId"

    fun setTimeZoneFallback(zoneId: String): String = "setprop persist.sys.timezone $zoneId"

    fun setDeviceLocale(languageTag: String): String = "cmd locale set-device-locale $languageTag"
}
