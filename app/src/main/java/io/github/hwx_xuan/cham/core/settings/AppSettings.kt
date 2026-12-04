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

@Serializable
data class AppSettings(
    val version: Int = 1,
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
    val autoDetectOnStartup: Boolean = true,
    val detectOnNetworkChange: Boolean = true,
    val keepNotification: Boolean = true,
)
