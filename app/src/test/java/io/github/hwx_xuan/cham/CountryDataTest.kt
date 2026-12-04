package io.github.hwx_xuan.cham

import io.github.hwx_xuan.cham.data.CountryCatalog
import io.github.hwx_xuan.cham.data.CountryDataset
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.ZoneId

class CountryDataTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val dataset: CountryDataset by lazy {
        val file = File("src/main/assets/data/countries.json")
        assertTrue("countries.json is missing at ${file.absolutePath}", file.exists())
        json.decodeFromString(CountryDataset.serializer(), file.readText())
    }

    private val catalog by lazy { CountryCatalog(dataset.countries) }

    @Test
    fun datasetHasEnoughCountries() {
        assertTrue("expected at least 200 countries, got ${dataset.countries.size}", dataset.countries.size >= 200)
        assertEquals(dataset.countries.size, dataset.countryCount)
    }

    @Test
    fun codesAreUniqueAndUpper() {
        val codes = dataset.countries.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(codes.all { it.length == 2 && it == it.uppercase() })
    }

    @Test
    fun everyTimeZoneIsKnownToJava() {
        val ids = dataset.countries.flatMap { it.timeZones }.map { it.id }.toSet()
        assertTrue(ids.isNotEmpty())
        ids.forEach { assertNotNull("unknown zone $it", ZoneId.of(it)) }
    }

    @Test
    fun everyCountryHasDefaultsAndFlags() {
        dataset.countries.forEach { country ->
            assertTrue("${country.code} has no zones", country.timeZones.isNotEmpty())
            assertNotNull("${country.code} has no default zone", catalog.defaultTimeZone(country))
            assertTrue("${country.code} has no default language", country.defaultLanguage.isNotBlank())
            listOf("circle", "rect").forEach { shape ->
                val flag = File("src/main/assets/flags/$shape/${country.code.lowercase()}.png")
                assertTrue("${country.code} misses $shape flag", flag.exists())
            }
        }
    }

    @Test
    fun japanIsComplete() {
        val japan = catalog.find("JP")
        assertNotNull(japan)
        requireNotNull(japan)
        assertEquals("日本", japan.name.zhHans)
        assertEquals("Japan", japan.name.en)
        assertEquals("riben", japan.pinyin.full)
        assertEquals("rb", japan.pinyin.initials)
        assertEquals("Asia/Tokyo", catalog.defaultTimeZone(japan))
        assertTrue(japan.timeZones.any { it.id == "Asia/Tokyo" && it.isDefault })
        assertTrue(japan.languages.any { it.tag == "ja" && it.isDefault })
    }

    @Test
    fun searchMatchesPinyinEnglishAndCode() {
        assertEquals("JP", catalog.search("riben", "zh").firstOrNull()?.code)
        assertEquals("JP", catalog.search("japan", "en").firstOrNull()?.code)
        assertEquals("JP", catalog.search("JPN", "en").firstOrNull()?.code)
        assertEquals("CN", catalog.search("中国", "zh").firstOrNull()?.code)
    }
}
