package io.github.hwx_xuan.cham.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One entry of assets/data/countries.json. */
@Serializable
data class CountryDataset(
    val version: Int = 1,
    val cldrVersion: String = "",
    val countryCount: Int = 0,
    val countries: List<Country> = emptyList(),
)

@Serializable
data class Country(
    val code: String,
    val alpha3: String = "",
    val numeric: String = "",
    val name: CountryName,
    val pinyin: Pinyin = Pinyin(),
    @SerialName("defaultTimeZone") val defaultTimeZone: String = "",
    @SerialName("defaultLanguage") val defaultLanguage: String = "",
    val timeZones: List<TimeZoneOption> = emptyList(),
    val languages: List<LanguageOption> = emptyList(),
) {
    fun displayName(language: String): String = when {
        language.startsWith("zh") -> name.zhHans.ifBlank { name.en }
        else -> name.en.ifBlank { name.zhHans }
    }
}

@Serializable
data class CountryName(
    @SerialName("zh-Hans") val zhHans: String = "",
    val en: String = "",
    val native: String = "",
    val nativeLanguage: String = "",
)

@Serializable
data class Pinyin(val full: String = "", val initials: String = "")

@Serializable
data class TimeZoneOption(
    val id: String,
    val windowsId: String = "",
    @SerialName("legacyWindowsId") val legacyWindowsId: String? = null,
    val isDefault: Boolean = false,
)

@Serializable
data class LanguageOption(
    val tag: String,
    val name: LocalizedName = LocalizedName(),
    val isDefault: Boolean = false,
    val isOfficial: Boolean = true,
    val populationPercent: Double = 0.0,
)

@Serializable
data class LocalizedName(
    val en: String = "",
    @SerialName("zh-Hans") val zhHans: String = "",
)
