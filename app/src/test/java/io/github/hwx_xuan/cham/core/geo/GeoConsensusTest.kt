package io.github.hwx_xuan.cham.core.geo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoConsensusTest {

    private val known = setOf("JP", "KR", "US")
    private val validZones = setOf("Asia/Tokyo", "Asia/Seoul", "America/New_York")

    private fun resolve(vararg results: GeoResult) = GeoConsensus.resolve(
        results.toList(),
        known,
        { it in validZones },
        { code -> if (code == "JP") "Asia/Tokyo" else null },
    )

    @Test
    fun `all providers agree`() {
        val consensus = resolve(
            GeoResult("a", countryCode = "JP", timezoneId = "Asia/Tokyo"),
            GeoResult("b", countryCode = "JP", timezoneId = "Asia/Tokyo", city = "Chiyoda"),
            GeoResult("c", countryCode = "jp", timezoneId = "Asia/Tokyo"),
        )
        assertEquals(ConsensusStatus.UNANIMOUS, consensus.status)
        assertEquals("JP", consensus.countryCode)
        assertEquals(1, consensus.candidates.size)
        assertEquals(3, consensus.candidates.first().votes)
        assertEquals("Asia/Tokyo", consensus.candidates.first().timeZoneId)
    }

    @Test
    fun `split vote becomes a conflict ordered by votes`() {
        val consensus = resolve(
            GeoResult("a", countryCode = "JP", timezoneId = "Asia/Tokyo"),
            GeoResult("b", countryCode = "KR", timezoneId = "Asia/Seoul"),
            GeoResult("c", countryCode = "KR", timezoneId = "Asia/Seoul"),
        )
        assertEquals(ConsensusStatus.CONFLICT, consensus.status)
        assertEquals(listOf("KR", "JP"), consensus.candidates.map { it.countryCode })
        assertEquals(2, consensus.candidates[0].votes)
        assertEquals(1, consensus.candidates[1].votes)
    }

    @Test
    fun `every provider failing is a failed status`() {
        val consensus = GeoConsensus.resolve(emptyList(), known, { true }, { null })
        assertEquals(ConsensusStatus.FAILED, consensus.status)
        assertTrue(consensus.candidates.isEmpty())
    }

    @Test
    fun `unknown countries are dropped`() {
        val consensus = resolve(
            GeoResult("a", countryCode = "XX", timezoneId = "Asia/Tokyo"),
            GeoResult("b", countryCode = "JP", timezoneId = "Asia/Tokyo"),
        )
        assertEquals(ConsensusStatus.UNANIMOUS, consensus.status)
        assertEquals(1, consensus.results.size)
    }

    @Test
    fun `invalid time zones are dropped together with their result`() {
        val consensus = resolve(
            GeoResult("a", countryCode = "KR", timezoneId = "Mars/Olympus"),
            GeoResult("b", countryCode = "JP", timezoneId = "Asia/Tokyo"),
        )
        assertEquals(ConsensusStatus.UNANIMOUS, consensus.status)
        assertEquals("JP", consensus.countryCode)
    }

    @Test
    fun `blank country codes are ignored`() {
        val consensus = resolve(GeoResult("a", countryCode = "", timezoneId = null))
        assertEquals(ConsensusStatus.FAILED, consensus.status)
    }

    @Test
    fun `time zone follows the majority inside one country`() {
        val consensus = GeoConsensus.resolve(
            listOf(
                GeoResult("a", countryCode = "US", timezoneId = "America/New_York"),
                GeoResult("b", countryCode = "US", timezoneId = "America/New_York"),
                GeoResult("c", countryCode = "US", timezoneId = "America/Chicago"),
            ),
            known,
            { it in validZones || it == "America/Chicago" },
            { null },
        )
        assertEquals("America/New_York", consensus.candidates.first().timeZoneId)
    }

    @Test
    fun `a single result falls back to the country default zone`() {
        val consensus = resolve(GeoResult("a", countryCode = "JP", timezoneId = null))
        assertEquals("Asia/Tokyo", consensus.candidates.first().timeZoneId)
    }

    @Test
    fun `missing provider names are filled in`() {
        val consensus = resolve(GeoResult("", countryCode = "JP"))
        assertEquals("unknown", consensus.candidates.first().providers.single())
    }
}
