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

    data class NeedsChoice(val consensus: Consensus) : QuickResult
    data class Failed(val reason: String) : QuickResult
    data object NoBackend : QuickResult
}

/**
 * Detects the current country and applies it without any UI, so the tile, the
 * notification action and the activity all share one code path.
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
            ConsensusStatus.UNANIMOUS -> applyCountry(country, consensus)
        }
    }

    suspend fun applyCountry(country: Country, consensus: Consensus? = null): QuickResult {
        val backend = container.backends.resolve()
        if (!backend.isPrivileged) return QuickResult.NoBackend

        val zone = consensus?.candidates?.firstOrNull()?.timeZoneId
            ?: container.defaultZoneFor(country.code)
            ?: return QuickResult.Failed("no_zone")

        val previousZone = backend.timeZone.current().orEmpty()
        val previousLocale = backend.locale.current().orEmpty()

        when (val result = backend.timeZone.apply(zone)) {
            is TimeZoneOutcome.Failed -> return QuickResult.Failed(result.reason)
            is TimeZoneOutcome.Applied -> Unit
        }

        val language = country.languages.firstOrNull()?.tag
        val localeOutcome = language?.let { backend.locale.apply(it) }
        val appliedLocale = (localeOutcome as? LocaleOutcome.Applied)?.languageTag
        val languageFailed = localeOutcome is LocaleOutcome.Failed

        container.settings.recordSwitch(
            fromTimeZone = previousZone,
            fromLocale = previousLocale,
            toTimeZone = zone,
            toLocale = appliedLocale ?: previousLocale,
            source = SwitchSource.TILE,
            countryCode = country.code,
        )

        return QuickResult.Switched(
            country = country,
            zoneId = zone,
            languageTag = appliedLocale,
            languageFailed = languageFailed,
        )
    }
}
