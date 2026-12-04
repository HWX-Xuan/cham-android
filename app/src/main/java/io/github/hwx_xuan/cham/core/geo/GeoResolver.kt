package io.github.hwx_xuan.cham.core.geo

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Queries every provider in parallel: 5 s per request, 8 s overall. A provider
 * that throws, times out or returns junk simply contributes nothing. The fetch
 * runs interruptible so a hung socket cannot hold the whole lookup.
 */
class GeoResolver(
    private val providers: List<GeoProvider> = GeoProviders.defaults(),
    private val perRequestTimeoutMillis: Int = 5_000,
    private val overallTimeoutMillis: Long = 8_000,
    private val userAgent: String = "Cham/0.1 (Android)",
    private val fetch: (String, Int, String) -> String? = ::httpGet,
) {

    suspend fun resolve(
        ip: String? = null,
        knownCountries: Set<String>,
        isValidZone: (String) -> Boolean,
        defaultZone: (String) -> String?,
    ): Consensus = withContext(Dispatchers.IO) {
        val results = withTimeoutOrNull(overallTimeoutMillis) {
            coroutineScope {
                providers.map { provider ->
                    async {
                        val body = runCatching {
                            withTimeout(perRequestTimeoutMillis.toLong()) {
                                runInterruptible { fetch(provider.url(ip), perRequestTimeoutMillis, userAgent) }
                            }
                        }.getOrNull() ?: return@async null
                        if (provider.parseError(body)) null else provider.parse(body, ip)
                    }
                }.awaitAll().filterNotNull()
            }
        }.orEmpty()

        GeoConsensus.resolve(results, knownCountries, isValidZone, defaultZone)
    }
}
