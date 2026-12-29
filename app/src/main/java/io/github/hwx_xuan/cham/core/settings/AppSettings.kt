package io.github.hwx_xuan.cham.core.settings

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Where a switch came from; the spec asks every entry to record this. */
enum class SwitchSource { MANUAL, IP_DETECTION, PRESET, TILE, NOTIFICATION, WIDGET, SHORTCUT }

/** The state right before the last applied switch, used by "undo last switch". */
@Serializable
data class SwitchSnapshot(
    val timeZoneId: String = "",
    val locale: String = "",
    val countryCode: String = "",
    val at: Long = 0,
)

@Serializable
data class Preset(
    val id: String,
    val name: String,
    val countryCode: String,
    val timeZoneId: String,
    val languageTag: String,
)

@Serializable
data class HistoryEntry(
    val id: String,
    val at: Long,
    val fromTimeZone: String = "",
    val fromLocale: String = "",
    val toTimeZone: String = "",
    val toLocale: String = "",
    val source: SwitchSource = SwitchSource.MANUAL,
)

/**
 * Per-country configuration saved into `country_profiles.json` (and mirrored in
 * [AppSettings.profiles]).
 *
 * - [timeZoneId]: preferred IANA time zone for this country; `null` uses the catalog default.
 * - [languageTag]: preferred BCP-47 tag for this country.
 *   - `null`: not explicitly configured yet (falls back to [AppSettings.lastKeepLanguage] or default).
 *   - `""` (empty string): explicitly chose "Keep current language" (保持当前语言).
 *   - non-empty (e.g. `"ja-JP"` / `"en"`): explicitly chose that language.
 */
@Serializable
data class CountryProfile(
    val switchTimeZone: Boolean = true,
    val switchLanguage: Boolean = true,
    val timeZoneId: String? = null,
    val languageTag: String? = null,
) {
    val hasCustomSelection: Boolean
        get() = timeZoneId != null || languageTag != null || !switchTimeZone || !switchLanguage
}

@Serializable
data class AppSettings(
    val version: Int = 2,
    @SerialName("themeMode") val themeMode: String = "system",
    @SerialName("languageMode") val languageMode: String = "system",
    val favorites: List<String> = emptyList(),
    val aliases: Map<String, String> = emptyMap(),
    val presets: List<Preset> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val lastSwitch: SwitchSnapshot? = null,
    val autoSwitch: Boolean = false,
    val manualOnly: Boolean = false,
    val silentBackground: Boolean = true,
    val notifyOnly: Boolean = false,
    val alwaysOpenSettingsForLanguage: Boolean = false,
    val lastDetectedCountry: String? = null,
    val lastAutoSwitchAt: Long = 0L,
    /** Disabled by default so Cham never auto-queries or auto-updates without user opt-in. */
    val autoDetectOnStartup: Boolean = false,
    val detectOnNetworkChange: Boolean = false,
    val autoCheckUpdate: Boolean = false,
    val keepNotification: Boolean = true,
    /** Remembers whether the user's most recent switch chose "Keep current language". */
    val lastKeepLanguage: Boolean = false,
    /** Per-country switch preferences, keyed by upper-case ISO code. */
    val profiles: Map<String, CountryProfile> = emptyMap(),
    /** How many favourites the quick settings tile cycles through (1..5). */
    val tileFavoriteCount: Int = 1,
)
