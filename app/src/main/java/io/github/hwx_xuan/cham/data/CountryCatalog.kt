package io.github.hwx_xuan.cham.data

import java.text.Normalizer
import java.util.Locale

/** Pure-Kotlin view over the generated country dataset; no Android types. */
class CountryCatalog(val countries: List<Country>) {

    private val byCode = countries.associateBy { it.code.uppercase(Locale.ROOT) }

    fun find(code: String): Country? = byCode[code.uppercase(Locale.ROOT)]

    fun defaultTimeZone(country: Country) = country.timeZones.firstOrNull { it.isDefault }?.id
        ?: country.timeZones.firstOrNull()?.id
        ?: country.defaultTimeZone

    /**
     * Matches Chinese, English, native name, pinyin and ISO codes; time zones and
     * languages are searched too but rank below a country-name hit (otherwise
     * "japan" would return Brazil, which lists Japanese as a language).
     */
    fun search(query: String, language: String): List<Country> {
        val term = Normalizer.normalize(query.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT)
        if (term.isEmpty()) return countries
        return countries
            .mapNotNull { country -> score(country, term)?.let { country to it } }
            .sortedWith(compareByDescending<Pair<Country, Int>> { it.second }.thenBy { it.first.pinyin.full })
            .map { it.first }
    }

    private fun score(country: Country, term: String): Int? {
        if (country.code.equals(term, true) || country.alpha3.equals(term, true)) return 100
        val zh = country.name.zhHans.lowercase(Locale.ROOT)
        val en = country.name.en.lowercase(Locale.ROOT)
        val native = country.name.native.lowercase(Locale.ROOT)
        val full = country.pinyin.full.lowercase(Locale.ROOT)
        val initials = country.pinyin.initials.lowercase(Locale.ROOT)

        if (zh == term || en == term || native == term) return 95
        if (full == term || initials == term) return 90
        if (zh.startsWith(term) || en.startsWith(term)) return 80
        if (full.startsWith(term) || initials == term) return 75
        if (zh.contains(term) || en.contains(term) || native.contains(term)) return 60
        if (country.timeZones.any { it.id.lowercase(Locale.ROOT).contains(term) }) return 40
        if (country.languages.any {
                it.tag.lowercase(Locale.ROOT).startsWith(term) ||
                    it.name.en.lowercase(Locale.ROOT).contains(term) ||
                    it.name.zhHans.contains(term)
            }
        ) {
            return 20
        }
        return null
    }
}
