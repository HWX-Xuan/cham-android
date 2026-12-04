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

    /** Matches Chinese, English, native name, pinyin and ISO codes. */
    fun search(query: String, language: String): List<Country> {
        val term = Normalizer.normalize(query.trim(), Normalizer.Form.NFC).lowercase(Locale.ROOT)
        if (term.isEmpty()) return countries
        return countries.filter { c ->
            c.code.equals(term, true) ||
                c.alpha3.equals(term, true) ||
                c.name.en.lowercase(Locale.ROOT).contains(term) ||
                c.name.zhHans.contains(term) ||
                c.name.native.lowercase(Locale.ROOT).contains(term) ||
                c.pinyin.full.startsWith(term) ||
                c.pinyin.initials == term ||
                c.timeZones.any { it.id.lowercase(Locale.ROOT).contains(term) } ||
                c.languages.any {
                    it.tag.lowercase(Locale.ROOT).startsWith(term) ||
                        it.name.en.lowercase(Locale.ROOT).contains(term) ||
                        it.name.zhHans.contains(term)
                }
        }
    }
}
