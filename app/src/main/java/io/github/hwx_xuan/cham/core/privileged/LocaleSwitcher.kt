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
        if (!ShellCommands.isValidLanguageTag(languageTag)) {
            return LocaleOutcome.Failed("invalid language tag: $languageTag")
        }

        val before = runner.run(ShellCommands.READ_DEVICE_LOCALE)
        if (!before.succeeded) {
            return LocaleOutcome.Unsupported
        }

        var lastExit = -1
        var lastError = ""
        for (candidate in candidates(languageTag)) {
            val set = runner.run(ShellCommands.setDeviceLocale(candidate))
            lastExit = set.exitCode
            lastError = set.error
            val after = current()
            if (after != null && sameLocale(after, candidate)) {
                return LocaleOutcome.Applied(after)
            }
        }

        val readback = current() ?: "unknown"
        return LocaleOutcome.Failed(
            buildString {
                append("could not set $languageTag")
                append("; exit=")
                append(lastExit)
                if (lastError.isNotBlank()) {
                    append("; ")
                    append(lastError.trim().take(120))
                }
                append("; readback=")
                append(readback)
            },
        )
    }

    /**
     * `cmd locale` is strict: it rejects `zh-CN` and wants the script subtag
     * (`zh-Hans-CN`). We try the most specific spelling first, then fall back to
     * the plain language-region form for platforms that accept it.
     */
    private fun candidates(languageTag: String): List<String> {
        val normalized = languageTag.replace('_', '-')
        val parts = normalized.split('-')
        val language = parts.first().lowercase()
        val region = parts.drop(1)
            .lastOrNull { it.length == 2 && it.all(Char::isLetter) }
            ?.uppercase()
            ?: defaultRegion(language)
        val script = scriptFor(language, region)

        val specific = if (script != null) "$language-$script-$region" else null
        return listOfNotNull(specific, "$language-$region", normalized)
            .filter { it.isNotBlank() }
            .distinct()
    }

    private fun scriptFor(language: String, region: String): String? = when (language) {
        "zh" -> if (region in setOf("TW", "HK", "MO")) "Hant" else "Hans"
        "sr" -> "Cyrl"
        else -> null
    }

    private fun defaultRegion(language: String): String = when (language) {
        "zh" -> "CN"
        "ja" -> "JP"
        "ko" -> "KR"
        "de" -> "DE"
        "fr" -> "FR"
        "es" -> "ES"
        "pt" -> "BR"
        "ru" -> "RU"
        "it" -> "IT"
        "ar" -> "SA"
        "hi" -> "IN"
        "th" -> "TH"
        "vi" -> "VN"
        "id" -> "ID"
        "tr" -> "TR"
        "nl" -> "NL"
        "pl" -> "PL"
        "sv" -> "SE"
        "da" -> "DK"
        "fi" -> "FI"
        "no" -> "NO"
        "cs" -> "CZ"
        "el" -> "GR"
        "he" -> "IL"
        "uk" -> "UA"
        else -> language.uppercase()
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
