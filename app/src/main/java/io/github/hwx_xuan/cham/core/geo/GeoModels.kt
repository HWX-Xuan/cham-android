package io.github.hwx_xuan.cham.core.geo

import kotlinx.serialization.Serializable

/** One provider's answer, normalised across the different JSON shapes. */
@Serializable
data class GeoResult(
    val provider: String,
    val ip: String = "",
    val countryCode: String = "",
    val region: String = "",
    val city: String = "",
    val timezoneId: String? = null,
) {
    val place: String
        get() = listOf(city, region, countryCode).filter { it.isNotBlank() }.joinToString(", ")
}

enum class ConsensusStatus { UNANIMOUS, CONFLICT, FAILED }

data class ConsensusCandidate(
    val countryCode: String,
    val votes: Int,
    val providers: List<String>,
    val timeZoneId: String?,
)

data class Consensus(
    val status: ConsensusStatus,
    val candidates: List<ConsensusCandidate>,
    val results: List<GeoResult>,
) {
    val countryCode: String? get() = candidates.firstOrNull()?.countryCode

    companion object {
        val Failed = Consensus(ConsensusStatus.FAILED, emptyList(), emptyList())
    }
}
