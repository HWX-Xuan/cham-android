package io.github.hwx_xuan.cham.core.privileged

/**
 * Switches the system UI language.
 *
 * Android 13 (API 33) added `cmd locale set-device-locale`; before that there is
 * no reliable shell-only way to change the device language without a reboot, so
 * Cham reports [LocaleOutcome.Unsupported] and the UI offers the system settings
 * screen instead of pretending it worked.
 */
class LocaleSwitcher(private val runner: ShellRunner) {

    suspend fun current(): String? =
        runner.run(ShellCommands.READ_DEVICE_LOCALE)
            .takeIf { it.succeeded }
            ?.output
            ?.trim()
            ?.ifBlank { null }

    suspend fun isSupported(): Boolean = current() != null

    suspend fun apply(languageTag: String): LocaleOutcome {
        if (languageTag.isBlank()) return LocaleOutcome.Failed("empty language tag")

        val before = runner.run(ShellCommands.READ_DEVICE_LOCALE)
        if (!before.succeeded) {
            return LocaleOutcome.Unsupported
        }

        val set = runner.run(ShellCommands.setDeviceLocale(languageTag))
        val after = current()
        if (after != null && sameLocale(after, languageTag)) {
            return LocaleOutcome.Applied(after)
        }

        return LocaleOutcome.Failed(
            buildString {
                append("could not set $languageTag")
                append("; exit=")
                append(set.exitCode)
                if (set.error.isNotBlank()) {
                    append("; ")
                    append(set.error.trim().take(120))
                }
                append("; readback=")
                append(after ?: "unknown")
            },
        )
    }

    /**
     * Android may canonicalise a tag: asking for `zh-CN` and reading back
     * `zh-Hans-CN` is the same language. Compare language and region, ignoring
     * an inserted script subtag.
     */
    private fun sameLocale(actual: String, requested: String): Boolean {
        val left = actual.replace('_', '-').split('-')
        val right = requested.replace('_', '-').split('-')
        if (left.first().lowercase() != right.first().lowercase()) return false
        val leftRegion = left.drop(1).lastOrNull { it.length == 2 && it.all(Char::isLetter) }
        val rightRegion = right.drop(1).lastOrNull { it.length == 2 && it.all(Char::isLetter) }
        return leftRegion == null || rightRegion == null || leftRegion.equals(rightRegion, ignoreCase = true)
    }
}

sealed interface LocaleOutcome {
    data class Applied(val languageTag: String) : LocaleOutcome

    /** The platform cannot do it from a shell; the caller should open settings. */
    data object Unsupported : LocaleOutcome

    data class Failed(val reason: String) : LocaleOutcome
}
