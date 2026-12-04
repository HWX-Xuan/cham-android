package io.github.hwx_xuan.cham.core.geo

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoResolverTest {

    private val zones = setOf("Asia/Tokyo", "Asia/Seoul")

    private fun resolver(
        bodies: Map<String, String?>,
        timeout: Long = 8_000,
    ): GeoResolver {
        val providers = listOf(IpWhoIs(), IpApiCo(), IpInfo(
        ))
        return GeoResolver(
            providers = providers,
            perRequestTimeoutMillis = 400,
            overallTimeoutMillis = timeout,
            fetch = { url, _, _ -> bodies.entries.firstOrNull { url.startsWith(it.key) }?.value },
        )
    }

    @Test
    fun `two providers agreeing produce a unanimous answer`() = runBlocking {
        val consensus = resolver(
            mapOf(
                "https://ipwho.is" to """{"success":true,"ip":"203.0.113.7","country_code":"JP","timezone":{"id":"Asia/Tokyo"}}""",
                "https://ipapi.co" to """{"ip":"203.0.113.7","country_code":"JP","timezone":"Asia/Tokyo"}""",
            ),
        ).resolve(knownCountries = setOf("JP"), isValidZone = { it in zones }, defaultZone = { null })

        assertEquals(ConsensusStatus.UNANIMOUS, consensus.status)
        assertEquals("JP", consensus.countryCode)
        assertEquals(2, consensus.candidates.first().votes)
    }

    @Test
    fun `nothing reachable is a failed status`() = runBlocking {
        val consensus = resolver(mapOf("https://ipwho.is" to null))
            .resolve(knownCountries = setOf("JP"), isValidZone = { true }, defaultZone = { null })
        assertEquals(ConsensusStatus.FAILED, consensus.status)
    }

    @Test
    fun `a hung provider cannot hold the whole lookup`() = runBlocking {
        val slow = object : GeoProvider {
            override val name = "slow"
            override fun url(ip: String?) = "https://slow.invalid/"
            override fun parse(body: String, ip: String?): GeoResult? = null
        }
        val resolver = GeoResolver(
            providers = listOf(slow),
            perRequestTimeoutMillis = 5_000,
            overallTimeoutMillis = 300,
            fetch = { _, _, _ ->
                Thread.sleep(2_000)
                null
            },
        )
        val started = System.currentTimeMillis()
        val consensus = resolver.resolve(knownCountries = setOf("JP"), isValidZone = { true }, defaultZone = { null })
        val elapsed = System.currentTimeMillis() - started
        assertEquals(ConsensusStatus.FAILED, consensus.status)
        assertTrue("returned after ${elapsed}ms", elapsed < 1_500)
    }
}
