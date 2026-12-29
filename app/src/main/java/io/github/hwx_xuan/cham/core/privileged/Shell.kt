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
 *
 * Every interpolated argument is checked against a strict character allowlist
 * so no shell metacharacters can ever reach `sh -c`.
 */
object ShellCommands {
    const val READ_TIME_ZONE = "getprop persist.sys.timezone"
    const val DISABLE_AUTO_TIME_ZONE = "settings put global auto_time_zone 0"
    const val READ_DEVICE_LOCALE = "cmd locale get-device-locale"

    private val SAFE_ZONE_REGEX = Regex("^[A-Za-z0-9_/+.-]{1,64}$")
    private val SAFE_LOCALE_REGEX = Regex("^[A-Za-z0-9_-]{2,35}$")

    fun isValidTimeZoneId(zoneId: String): Boolean =
        zoneId.isNotBlank() && !zoneId.startsWith("-") && SAFE_ZONE_REGEX.matches(zoneId)

    fun isValidLanguageTag(languageTag: String): Boolean =
        languageTag.isNotBlank() && !languageTag.startsWith("-") && SAFE_LOCALE_REGEX.matches(languageTag)

    fun setTimeZone(zoneId: String): String {
        require(isValidTimeZoneId(zoneId)) { "Unsafe time zone id: $zoneId" }
        return "cmd alarm set-timezone $zoneId"
    }

    fun setTimeZoneFallback(zoneId: String): String {
        require(isValidTimeZoneId(zoneId)) { "Unsafe time zone id: $zoneId" }
        return "setprop persist.sys.timezone $zoneId"
    }

    fun setDeviceLocale(languageTag: String): String {
        require(isValidLanguageTag(languageTag)) { "Unsafe language tag: $languageTag" }
        return "cmd locale set-device-locale $languageTag"
    }
}
