package io.github.hwx_xuan.cham.core.geo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL

/** A single HTTPS provider. Implementations only parse; networking lives here. */
interface GeoProvider {
    val name: String

    /** Public IP providers ignore [ip]; the manual lookup passes it in the path/query. */
    fun url(ip: String?): String

    fun parse(body: String, ip: String?): GeoResult?

    fun parseError(body: String): Boolean = false
}

abstract class JsonGeoProvider : GeoProvider {

    protected val json = Json { ignoreUnknownKeys = true; isLenient = true }

    protected fun JsonObject.str(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull.orEmpty()

    protected fun JsonObject.bool(key: String): Boolean =
        this[key]?.jsonPrimitive?.booleanOrNull ?: false

    override fun parse(body: String, ip: String?): GeoResult? = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        fromJson(root, ip)?.takeIf { it.countryCode.isNotBlank() }
    }.getOrNull()

    protected abstract fun fromJson(root: JsonObject, ip: String?): GeoResult?

    override fun parseError(body: String): Boolean = runCatching {
        val root = json.parseToJsonElement(body).jsonObject
        root.str("error").isNotBlank() || root.str("status") == "fail"
    }.getOrDefault(false)
}

/** Fetches one URL with a per-call timeout; returns null instead of throwing. */
internal fun httpGet(url: String, timeoutMillis: Int, userAgent: String): String? {
    var connection: HttpURLConnection? = null
    return try {
        connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMillis
            readTimeout = timeoutMillis
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", userAgent)
        }
        if (connection.responseCode !in 200..299) return null
        connection.inputStream.bufferedReader().use { it.readText() }
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}

class IpWhoIs : JsonGeoProvider() {
    override val name = "ipwho.is"
    override fun url(ip: String?) = if (ip.isNullOrBlank()) "https://ipwho.is/" else "https://ipwho.is/$ip"
    override fun fromJson(root: JsonObject, ip: String?): GeoResult? {
        if (!root.bool("success")) return null
        val tz = root["timezone"]?.jsonObject
        return GeoResult(
            provider = name,
            ip = root.str("ip").ifBlank { ip.orEmpty() },
            countryCode = root.str("country_code"),
            region = root.str("region"),
            city = root.str("city"),
            timezoneId = tz?.str("id")?.takeIf { it.isNotBlank() },
        )
    }
}

class IpApiCo : JsonGeoProvider() {
    override val name = "ipapi.co"
    override fun url(ip: String?) = if (ip.isNullOrBlank()) "https://ipapi.co/json/" else "https://ipapi.co/$ip/json/"
    override fun fromJson(root: JsonObject, ip: String?): GeoResult? {
        if (root["error"]?.jsonPrimitive?.booleanOrNull == true) return null
        return GeoResult(
            provider = name,
            ip = root.str("ip").ifBlank { ip.orEmpty() },
            countryCode = root.str("country_code"),
            region = root.str("region"),
            city = root.str("city"),
            timezoneId = root.str("timezone").takeIf { it.isNotBlank() },
        )
    }
}

class IpInfo : JsonGeoProvider() {
    override val name = "ipinfo.io"
    override fun url(ip: String?) = if (ip.isNullOrBlank()) "https://ipinfo.io/json" else "https://ipinfo.io/$ip/json"
    override fun fromJson(root: JsonObject, ip: String?): GeoResult? = GeoResult(
        provider = name,
        ip = root.str("ip").ifBlank { ip.orEmpty() },
        countryCode = root.str("country"),
        region = root.str("region"),
        city = root.str("city"),
        timezoneId = root.str("timezone").takeIf { it.isNotBlank() },
    )
}

class GeoJs : JsonGeoProvider() {
    override val name = "geojs.io"
    override fun url(ip: String?) = if (ip.isNullOrBlank()) "https://get.geojs.io/v1/ip/geo.json" else "https://get.geojs.io/v1/ip/geo/$ip.json"
    override fun fromJson(root: JsonObject, ip: String?): GeoResult? = GeoResult(
        provider = name,
        ip = root.str("ip").ifBlank { ip.orEmpty() },
        countryCode = root.str("country_code"),
        region = root.str("region"),
        city = root.str("city"),
        timezoneId = root.str("timezone").takeIf { it.isNotBlank() },
    )
}

class FreeIpApi : JsonGeoProvider() {
    override val name = "freeipapi.com"
    override fun url(ip: String?) = if (ip.isNullOrBlank()) "https://freeipapi.com/api/json" else "https://freeipapi.com/api/json/$ip"
    override fun fromJson(root: JsonObject, ip: String?): GeoResult? = GeoResult(
        provider = name,
        ip = root.str("ipAddress").ifBlank { ip.orEmpty() },
        countryCode = root.str("countryCode"),
        region = root.str("regionName"),
        city = root.str("cityName"),
        timezoneId = root.str("timeZone").takeIf { it.isNotBlank() },
    )
}

class CountryIs : JsonGeoProvider() {
    override val name = "country.is"
    override fun url(ip: String?) = if (ip.isNullOrBlank()) "https://api.country.is/" else "https://api.country.is/$ip"
    override fun fromJson(root: JsonObject, ip: String?): GeoResult? = GeoResult(
        provider = name,
        ip = root.str("ip").ifBlank { ip.orEmpty() },
        countryCode = root.str("country"),
    )
}

object GeoProviders {
    fun defaults(): List<GeoProvider> = listOf(IpWhoIs(), IpApiCo(), IpInfo(), GeoJs(), FreeIpApi(), CountryIs())
}
