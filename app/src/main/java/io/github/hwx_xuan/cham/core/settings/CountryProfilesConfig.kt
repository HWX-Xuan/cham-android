package io.github.hwx_xuan.cham.core.settings

import java.io.File
import kotlinx.serialization.Serializable

/**
 * Dedicated human-readable configuration file (`country_profiles.json`) storing
 * each country's remembered time zone, language preference (including "" for
 * "Keep current language"), and per-country switch toggles.
 */
@Serializable
data class CountryProfilesConfig(
    val version: Int = 1,
    val defaultKeepLanguage: Boolean = false,
    val countries: Map<String, CountryProfile> = emptyMap(),
)

/** Storage seam for the per-country config file so JVM unit tests stay pure. */
interface CountryProfilesStorage {
    fun read(): String?
    fun write(value: String)
}

/** Persists [CountryProfilesConfig] to an atomic pretty-printed JSON file on device. */
class FileCountryProfilesStorage(private val file: File) : CountryProfilesStorage {

    override fun read(): String? = runCatching {
        if (file.isFile) file.readText(Charsets.UTF_8) else null
    }.getOrNull()

    override fun write(value: String) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(value, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(value, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
