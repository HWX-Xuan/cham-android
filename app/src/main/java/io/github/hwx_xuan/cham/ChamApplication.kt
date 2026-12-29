package io.github.hwx_xuan.cham

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.hwx_xuan.cham.core.geo.GeoProviders
import io.github.hwx_xuan.cham.core.geo.GeoResolver
import io.github.hwx_xuan.cham.core.privileged.BackendResolver
import io.github.hwx_xuan.cham.core.settings.FileCountryProfilesStorage
import io.github.hwx_xuan.cham.core.settings.SettingsRepository
import io.github.hwx_xuan.cham.core.settings.SettingsStorage
import io.github.hwx_xuan.cham.data.CountryCatalog
import io.github.hwx_xuan.cham.data.CountryDataset
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import rikka.shizuku.Shizuku

private val Context.settingsDataStore by preferencesDataStore(name = "cham-settings")

/** JSON persisted in a single DataStore key so the whole model stays atomic. */
class DataStoreSettingsStorage(private val context: Context) : SettingsStorage {

    override fun read(): String? = runBlocking {
        runCatching { context.settingsDataStore.data.first() }
            .getOrNull()
            ?.get(KEY)
    }

    override fun write(value: String) {
        runBlocking {
            context.settingsDataStore.edit { it[KEY] = value }
        }
    }

    private companion object {
        val KEY = stringPreferencesKey("settings-json")
    }
}

/**
 * Small hand-rolled service locator. The app is one activity and three screens;
 * a DI framework would add more indirection than it removes.
 */
class AppContainer(context: Context) {

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    val catalog: CountryCatalog = runCatching {
        val text = context.assets.open("data/countries.json").bufferedReader().use { it.readText() }
        CountryCatalog(json.decodeFromString<CountryDataset>(text).countries)
    }.getOrElse { CountryCatalog(emptyList()) }

    val profilesConfigFile = File(context.filesDir, "country_profiles.json")

    val settings = SettingsRepository(
        storage = DataStoreSettingsStorage(context),
        profilesStorage = FileCountryProfilesStorage(profilesConfigFile),
    )

    val backends = BackendResolver(shizukuGranted = { shizukuReady() })

    val geo = GeoResolver(GeoProviders.defaults())

    fun isKnownCountry(code: String) = catalog.find(code) != null

    fun isValidZone(zone: String): Boolean =
        catalog.countries.any { country -> country.timeZones.any { it.id == zone } }

    fun defaultZoneFor(countryCode: String): String? =
        catalog.find(countryCode)?.let { catalog.defaultTimeZone(it) }

    fun shizukuReady(): Boolean = runCatching {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)
}

class ChamApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Convenience for screens: `context.container`. */
val Context.container: AppContainer
    get() = (applicationContext as ChamApplication).container
