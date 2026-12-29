package io.github.hwx_xuan.cham.core.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsRepositoryTest {

    private class MemoryStorage(var value: String? = null) : SettingsStorage {
        override fun read(): String? = value
        override fun write(value: String) {
            this.value = value
        }
    }

    private var clock = 1_000L
    private fun repo(storage: MemoryStorage = MemoryStorage()) =
        SettingsRepository(storage, maxHistory = 3, now = { clock })

    @Test
    fun `fresh storage yields defaults`() {
        val settings = repo().load()
        assertEquals("system", settings.themeMode)
        assertEquals("system", settings.languageMode)
        assertTrue(settings.favorites.isEmpty())
        assertFalse(settings.autoSwitch)
        assertFalse(settings.autoDetectOnStartup)
        assertFalse(settings.detectOnNetworkChange)
        assertFalse(settings.autoCheckUpdate)
        assertFalse(settings.lastKeepLanguage)
        assertFalse(settings.manualOnly)
    }

    @Test
    fun `per-country config persists time zone, keep-language choice and reloads from config file`() {
        val storage = MemoryStorage()
        var profilesRaw: String? = null
        val profilesStorage = object : CountryProfilesStorage {
            override fun read(): String? = profilesRaw
            override fun write(value: String) {
                profilesRaw = value
            }
        }
        val repository = SettingsRepository(storage, maxHistory = 3, now = { clock }, profilesStorage = profilesStorage)

        // User chooses a specific US zone and "Keep current language" ("").
        repository.rememberCountrySelection("us", "America/Los_Angeles", "")
        assertTrue(profilesRaw?.contains("America/Los_Angeles") == true)
        assertTrue(profilesRaw?.contains("\"defaultKeepLanguage\": true") == true)

        // Fresh repository reading back from storage + country_profiles.json:
        val reloaded = SettingsRepository(storage, maxHistory = 3, now = { clock }, profilesStorage = profilesStorage)
        assertEquals(
            "America/Los_Angeles",
            reloaded.resolveTimeZoneFor("US", listOf("America/New_York", "America/Los_Angeles"), "America/New_York"),
        )
        // Reopening US defaults to "Keep current language" ("").
        assertEquals("", reloaded.resolveLanguageFor("US", "en"))
        // Opening another unconfigured country (JP) also defaults to "Keep current language" because last switch chose it.
        assertEquals("", reloaded.resolveLanguageFor("JP", "ja"))

        // Now user explicitly selects Japanese for JP.
        reloaded.rememberLanguage("JP", "ja")
        assertEquals("ja", reloaded.resolveLanguageFor("JP", "ja"))
        // US still keeps its own saved "Keep current language" choice!
        assertEquals("", reloaded.resolveLanguageFor("US", "en"))
        // A brand-new country DE now falls back to its default language since last switch was not keep-language.
        assertEquals("de", reloaded.resolveLanguageFor("DE", "de"))
        // Choosing "Keep current language" syncs switchLanguage to false; choosing a real language flips it back to true.
        assertFalse(reloaded.profile("US").switchLanguage)
        assertTrue(reloaded.profile("JP").switchLanguage)
    }

    @Test
    fun `auto-switch enforces opt-in, country change, and 10-minute cooldown`() {
        val repository = repo()
        // Disabled by default
        assertFalse(repository.shouldAutoSwitchTo("JP"))

        repository.update { it.copy(autoSwitch = true) }
        assertTrue(repository.shouldAutoSwitchTo("JP"))

        // Triggering records cooldown and last country
        repository.markAutoSwitchTriggered("JP")
        assertFalse(repository.shouldAutoSwitchTo("JP"))
        assertFalse(repository.shouldAutoSwitchTo("US")) // within 10-minute cooldown

        // After 10 minutes, switching to a new country is allowed, same country still skipped
        clock += SettingsRepository.AUTO_SWITCH_COOLDOWN_MS
        assertFalse(repository.shouldAutoSwitchTo("JP"))
        assertTrue(repository.shouldAutoSwitchTo("US"))
    }

    @Test
    fun `favourites keep insertion order and survive a reload`() {
        val storage = MemoryStorage()
        val repository = repo(storage)
        repository.toggleFavorite("jp")
        repository.toggleFavorite("kr")
        repository.toggleFavorite("us")

        val reloaded = repo(storage).load()
        assertEquals(listOf("JP", "KR", "US"), reloaded.favorites)

        repository.toggleFavorite("kr")
        assertEquals(listOf("JP", "US"), repository.load().favorites)
    }

    @Test
    fun `favourites can be moved and are clamped at the ends`() {
        val repository = repo()
        listOf("JP", "KR", "US").forEach(repository::toggleFavorite)
        repository.moveFavorite("US", -1)
        assertEquals(listOf("JP", "US", "KR"), repository.load().favorites)
        repository.moveFavorite("JP", -5)
        assertEquals(listOf("JP", "US", "KR"), repository.load().favorites)
        repository.moveFavorite("KR", 99)
        assertEquals(listOf("JP", "US", "KR"), repository.load().favorites)
        repository.moveFavorite("XX", 1)
        assertEquals(listOf("JP", "US", "KR"), repository.load().favorites)
    }

    @Test
    fun `aliases are trimmed and dropped when a favourite is removed`() {
        val repository = repo()
        repository.toggleFavorite("JP")
        repository.renameFavorite("jp", "  出差日本  ")
        assertEquals("出差日本", repository.displayName("JP", "日本"))
        repository.renameFavorite("JP", "   ")
        assertEquals("日本", repository.displayName("JP", "日本"))

        repository.renameFavorite("JP", "东京")
        repository.toggleFavorite("JP")
        assertNull(repository.load().aliases["JP"])
    }

    @Test
    fun `presets can be added upserted and removed`() {
        val repository = repo()
        val preset = Preset("p1", "出差日本", "JP", "Asia/Tokyo", "ja-JP")
        repository.addPreset(preset)
        repository.addPreset(preset.copy(name = "日本出差"))
        assertEquals(1, repository.load().presets.size)
        assertEquals("日本出差", repository.load().presets.single().name)

        repository.addPreset(Preset("p2", "韩国", "KR", "Asia/Seoul", "ko-KR"))
        assertEquals(2, repository.load().presets.size)
        repository.removePreset("p1")
        assertEquals(listOf("p2"), repository.load().presets.map { it.id })
    }

    @Test
    fun `history is newest first and capped`() {
        val repository = repo()
        repeat(5) { index ->
            clock = 2_000L + index
            repository.recordSwitch(
                fromTimeZone = "UTC",
                fromLocale = "en-US",
                toTimeZone = "Asia/Tokyo",
                toLocale = "ja-JP",
                source = SwitchSource.MANUAL,
            )
        }
        val history = repository.load().history
        assertEquals(3, history.size)
        assertEquals(2_004L, history.first().at)
        assertEquals(2_002L, history.last().at)
    }

    @Test
    fun `the last switch is kept for undo`() {
        val repository = repo()
        clock = 42L
        repository.recordSwitch("Europe/London", "en-GB", "Asia/Tokyo", "ja-JP", SwitchSource.IP_DETECTION, countryCode = "JP")
        val snapshot = repository.undoLastSwitch()
        assertEquals("Europe/London", snapshot?.timeZoneId)
        assertEquals("en-GB", snapshot?.locale)
        assertEquals("JP", snapshot?.countryCode)
        assertEquals("JP", repository.load().lastDetectedCountry)
    }

    @Test
    fun `history can be cleared without losing the undo point`() {
        val repository = repo()
        repository.recordSwitch("UTC", "en-US", "Asia/Tokyo", "ja-JP", SwitchSource.PRESET)
        repository.clearHistory()
        assertTrue(repository.load().history.isEmpty())
        assertEquals("UTC", repository.undoLastSwitch()?.timeZoneId)
    }

    @Test
    fun `corrupt storage falls back to defaults`() {
        val storage = MemoryStorage("{not json")
        val settings = repo(storage).load()
        assertTrue(settings.favorites.isEmpty())
    }

    @Test
    fun `v1 settings migrate auto-detect defaults to off`() {
        val storage = MemoryStorage("""{"version":1,"autoDetectOnStartup":true,"detectOnNetworkChange":true,"favorites":["JP"]}""")
        val settings = repo(storage).load()
        assertEquals(2, settings.version)
        assertFalse(settings.autoDetectOnStartup)
        assertFalse(settings.detectOnNetworkChange)
        assertFalse(settings.autoCheckUpdate)
        assertEquals(listOf("JP"), settings.favorites)
    }

    @Test
    fun `unknown fields in a newer file are ignored`() {
        val storage = MemoryStorage("""{"version":9,"favorites":["JP"],"futureField":{"a":1}}""")
        assertEquals(listOf("JP"), repo(storage).load().favorites)
    }
}
