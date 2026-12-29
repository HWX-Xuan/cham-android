package io.github.hwx_xuan.cham.service

import io.github.hwx_xuan.cham.AppContainer
import io.github.hwx_xuan.cham.core.geo.Consensus
import io.github.hwx_xuan.cham.core.geo.ConsensusStatus
import io.github.hwx_xuan.cham.core.privileged.LocaleOutcome
import io.github.hwx_xuan.cham.core.privileged.TimeZoneOutcome
import io.github.hwx_xuan.cham.core.settings.SwitchSource
import io.github.hwx_xuan.cham.data.Country

/** Result of a switch triggered from outside the activity (tile, notification, widget). */
sealed interface QuickResult {
    data class Switched(
        val country: Country,
        val zoneId: String,
        val languageTag: String?,
        val languageFailed: Boolean,
    ) : QuickResult

    data class AskBeforeSwitch(val country: Country, val zoneId: String) : QuickResult
    data class NeedsChoice(val consensus: Consensus) : QuickResult
    data class Failed(val reason: String) : QuickResult
    data object Unchanged : QuickResult
    data object NoBackend : QuickResult
}

/**
 * Detects the current country and applies it without any UI, so the tile, the
 * notification action, automatic network switching and the activity all share one code path.
 */
class SwitchEngine(private val container: AppContainer) {

    suspend fun detectAndSwitch(): QuickResult {
        val consensus = container.geo.resolve(
            ip = null,
            knownCountries = container.catalog.countries.map { it.code }.toSet(),
            isValidZone = container::isValidZone,
            defaultZone = container::defaultZoneFor,
        )

        val code = consensus.candidates.firstOrNull()?.countryCode
        val country = code?.let { countryCode ->
            container.catalog.countries.firstOrNull { it.code.equals(countryCode, ignoreCase = true) }
        } ?: return QuickResult.Failed("no_consensus")

        return when (consensus.status) {
            ConsensusStatus.FAILED -> QuickResult.Failed("no_consensus")
            ConsensusStatus.CONFLICT -> QuickResult.NeedsChoice(consensus)
            ConsensusStatus.UNANIMOUS -> applyCountry(country, consensus, source = SwitchSource.IP_DETECTION)
        }
    }

    /**
     * Background auto-switch entry point honoring [AppSettings.autoSwitch],
     * the 10-minute cooldown, and [AppSettings.notifyOnly].
     */
    suspend fun detectAndAutoSwitch(): QuickResult {
        val settings = container.settings.load()
        if (!settings.autoSwitch) return QuickResult.Unchanged

        val consensus = container.geo.resolve(
            ip = null,
            knownCountries = container.catalog.countries.map { it.code }.toSet(),
            isValidZone = container::isValidZone,
            defaultZone = container::defaultZoneFor,
        )
        if (consensus.status != ConsensusStatus.UNANIMOUS) {
            return if (consensus.status == ConsensusStatus.CONFLICT) {
                QuickResult.NeedsChoice(consensus)
            } else {
                QuickResult.Failed("no_consensus")
            }
        }

        val code = consensus.candidates.firstOrNull()?.countryCode ?: return QuickResult.Failed("no_consensus")
        val country = container.catalog.find(code) ?: return QuickResult.Failed("no_country")
        if (!container.settings.shouldAutoSwitchTo(country.code)) {
            return QuickResult.Unchanged
        }

        container.settings.markAutoSwitchTriggered(country.code)

        val defaultZone = consensus.candidates.firstOrNull()?.timeZoneId
            ?: container.defaultZoneFor(country.code)
            ?: return QuickResult.Failed("no_zone")
        val zone = container.settings.resolveTimeZoneFor(
            code = country.code,
            validZoneIds = country.timeZones.map { it.id },
            catalogDefaultZone = defaultZone,
        )

        if (settings.notifyOnly) {
            return QuickResult.AskBeforeSwitch(country, zone)
        }

        return applyCountry(country, consensus, source = SwitchSource.IP_DETECTION)
    }

    suspend fun applyCountry(
        country: Country,
        consensus: Consensus? = null,
        source: SwitchSource = SwitchSource.TILE,
    ): QuickResult {
        val backend = container.backends.resolve()
        if (!backend.isPrivileged) return QuickResult.NoBackend

        val profile = container.settings.profile(country.code)

        val defaultZone = consensus?.candidates?.firstOrNull()?.timeZoneId
            ?: container.defaultZoneFor(country.code)
            ?: return QuickResult.Failed("no_zone")
        val zone = container.settings.resolveTimeZoneFor(
            code = country.code,
            validZoneIds = country.timeZones.map { it.id },
            catalogDefaultZone = defaultZone,
        )

        val previousZone = backend.timeZone.current().orEmpty()
        val previousLocale = backend.locale.current().orEmpty()

        val appliedZone: String? = if (profile.switchTimeZone) {
            when (val result = backend.timeZone.apply(zone)) {
                is TimeZoneOutcome.Failed -> return QuickResult.Failed(result.reason)
                is TimeZoneOutcome.Applied -> result.zoneId
            }
        } else {
            null
        }

        val catalogDefaultLang = country.languages.firstOrNull { it.isDefault }?.tag
            ?: country.languages.firstOrNull()?.tag
            ?: country.defaultLanguage
        val resolvedLanguage = container.settings.resolveLanguageFor(country.code, catalogDefaultLang)
        val localeOutcome = if (profile.switchLanguage && resolvedLanguage.isNotBlank()) {
            backend.locale.apply(withRegion(resolvedLanguage, country.code))
        } else {
            null
        }
        val appliedLocale = (localeOutcome as? LocaleOutcome.Applied)?.languageTag
        val languageFailed = localeOutcome is LocaleOutcome.Failed

        container.settings.recordSwitch(
            fromTimeZone = previousZone,
            fromLocale = previousLocale,
            toTimeZone = appliedZone ?: previousZone,
            toLocale = appliedLocale ?: previousLocale,
            source = source,
            countryCode = country.code,
        )

        return QuickResult.Switched(
            country = country,
            zoneId = appliedZone ?: previousZone,
            languageTag = appliedLocale,
            languageFailed = languageFailed,
        )
    }

    /** A bare language tag such as `ja` becomes `ja-JP`; `cmd locale` needs the region. */
    private fun withRegion(tag: String, countryCode: String): String =
        if (tag.isBlank() || tag.contains('-')) tag else "$tag-$countryCode"
}
