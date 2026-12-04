package io.github.hwx_xuan.cham.core.geo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GeoProvidersTest {

    private fun fixture(name: String): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("fixtures/$name")) {
            "missing fixture $name"
        }.bufferedReader().use { it.readText() }

    @Test
    fun `ipwhois parses a successful answer`() {
        val result = IpWhoIs().parse(fixture("ipwhois_ok.json"), null)
        assertNotNull(result)
        assertEquals("JP", result!!.countryCode)
        assertEquals("Asia/Tokyo", result.timezoneId)
        assertEquals("ipwho.is", result.provider)
        assertEquals("Chiyoda, Tokyo, JP", result.place)
    }

    @Test
    fun `ipwhois rejects an unsuccessful answer`() {
        assertNull(IpWhoIs().parse("""{"success":false,"message":"reserved range"}""", null))
    }

    @Test
    fun `ipapi parses and reports errors`() {
        val provider = IpApiCo()
        val ok = provider.parse(fixture("ipapi_ok.json"), null)
        assertEquals("JP", ok?.countryCode)
        assertEquals("Asia/Tokyo", ok?.timezoneId)
        assertNull(provider.parse(fixture("ipapi_error.json"), null))
        assertEquals(true, provider.parseError(fixture("ipapi_error.json")))
    }

    @Test
    fun `ipinfo geojs freeipapi and countryis all normalise`() {
        val ipinfo = IpInfo().parse(fixture("ipinfo_ok.json"), null)
        val geojs = GeoJs().parse(fixture("geojs_ok.json"), null)
        val freeipapi = FreeIpApi().parse(fixture("freeipapi_ok.json"), null)
        val countryis = CountryIs().parse(fixture("countryis_ok.json"), null)

        assertEquals("JP", ipinfo?.countryCode)
        assertEquals("Tokyo", ipinfo?.region)
        assertEquals("JP", geojs?.countryCode)
        assertEquals("Asia/Tokyo", geojs?.timezoneId)
        assertEquals("JP", freeipapi?.countryCode)
        assertEquals("Chiyoda", freeipapi?.city)
        assertEquals("Asia/Tokyo", freeipapi?.timezoneId)
        assertEquals("JP", countryis?.countryCode)
        assertNull(countryis?.timezoneId)
    }

    @Test
    fun `malformed json never throws`() {
        listOf(IpWhoIs(), IpApiCo(), IpInfo(), GeoJs(), FreeIpApi(), CountryIs()).forEach { provider ->
            assertNull(provider.parse("<html>502</html>", null))
            assertNull(provider.parse("", null))
            assertNull(provider.parse("{}", null))
        }
    }

    @Test
    fun `manual ip goes into the request url`() {
        assertEquals("https://ipwho.is/203.0.113.7", IpWhoIs().url("203.0.113.7"))
        assertEquals("https://ipapi.co/203.0.113.7/json/", IpApiCo().url("203.0.113.7"))
        assertEquals("https://ipinfo.io/203.0.113.7/json", IpInfo().url("203.0.113.7"))
        assertEquals("https://api.country.is/203.0.113.7", CountryIs().url("203.0.113.7"))
        assertEquals("https://ipinfo.io/json", IpInfo().url(null))
    }
}
