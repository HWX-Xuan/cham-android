package io.github.hwx_xuan.cham.core.geo

/**
 * Agreement rules from the spec:
 *  * results whose country is unknown or whose time zone is invalid are dropped;
 *  * one country  -> UNANIMOUS;
 *  * several     -> CONFLICT with candidates ordered by votes;
 *  * none left   -> FAILED.
 *
 * The time zone inside a country is decided by majority, then by the country's
 * own default zone, and finally by the first valid zone seen.
 */
object GeoConsensus {

    fun resolve(
        results: List<GeoResult>,
        knownCountries: Set<String>,
        isValidZone: (String) -> Boolean,
        defaultZone: (String) -> String?,
    ): Consensus {
        val usable = results.filter { result ->
            val code = result.countryCode.uppercase()
            code.isNotBlank() && code in knownCountries &&
                (result.timezoneId == null || isValidZone(result.timezoneId))
        }.map { it.copy(countryCode = it.countryCode.uppercase(), provider = it.provider.ifBlank { "unknown" }) }

        if (usable.isEmpty()) return Consensus.Failed

        val candidates = usable
            .groupBy { it.countryCode }
            .map { (code, entries) ->
                val zoneVotes = entries.mapNotNull { it.timezoneId }.groupingBy { it }.eachCount()
                val majority = zoneVotes.entries
                    .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                    .firstOrNull()
                    ?.takeIf { it.value >= 2 || entries.size == 1 }
                    ?.key
                ConsensusCandidate(
                    countryCode = code,
                    votes = entries.size,
                    providers = entries.map { it.provider },
                    timeZoneId = majority ?: defaultZone(code) ?: zoneVotes.keys.firstOrNull(),
                )
            }
            .sortedWith(compareByDescending<ConsensusCandidate> { it.votes }.thenBy { it.countryCode })

        val status = if (candidates.size == 1) ConsensusStatus.UNANIMOUS else ConsensusStatus.CONFLICT
        return Consensus(status, candidates, usable)
    }
}
