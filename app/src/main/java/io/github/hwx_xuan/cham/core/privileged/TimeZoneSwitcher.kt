package io.github.hwx_xuan.cham.core.privileged

/**
 * Switches the system time zone and verifies it by reading the property back.
 *
 * On Android 13+ `cmd alarm set-timezone` is the supported route: it updates the
 * property and notifies the clock/alarm services. On older builds it may be
 * missing, in which case `setprop persist.sys.timezone` is the honest fallback —
 * it persists but some processes only pick it up on the next broadcast/boot.
 */
class TimeZoneSwitcher(private val runner: ShellRunner) {

    suspend fun current(): String? =
        runner.run(ShellCommands.READ_TIME_ZONE).output.trim().ifBlank { null }

    suspend fun apply(zoneId: String): TimeZoneOutcome {
        if (zoneId.isBlank()) return TimeZoneOutcome.Failed("empty zone id")
        if (!ShellCommands.isValidTimeZoneId(zoneId)) {
            return TimeZoneOutcome.Failed("invalid zone id: $zoneId")
        }

        runner.run(ShellCommands.DISABLE_AUTO_TIME_ZONE)

        val direct = runner.run(ShellCommands.setTimeZone(zoneId))
        if (direct.succeeded && current() == zoneId) {
            return TimeZoneOutcome.Applied(zoneId, usedFallback = false)
        }

        val fallback = runner.run(ShellCommands.setTimeZoneFallback(zoneId))
        val now = current()
        if (now == zoneId) {
            return TimeZoneOutcome.Applied(zoneId, usedFallback = true)
        }

        return TimeZoneOutcome.Failed(
            buildString {
                append("could not set $zoneId")
                append("; alarm=")
                append(direct.exitCode)
                append('/')
                append(direct.error.trim().take(80))
                append("; setprop=")
                append(fallback.exitCode)
                append("; readback=")
                append(now ?: "unknown")
            },
        )
    }
}

sealed interface TimeZoneOutcome {
    data class Applied(val zoneId: String, val usedFallback: Boolean) : TimeZoneOutcome

    data class Failed(val reason: String) : TimeZoneOutcome
}
