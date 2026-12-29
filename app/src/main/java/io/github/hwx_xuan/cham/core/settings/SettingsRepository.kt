package io.github.hwx_xuan.cham.core.settings

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Storage seam so the JVM tests do not need Android; DataStore implements it later. */
interface SettingsStorage {
    fun read(): String?
    fun write(value: String)
}

/**
 * Thread-safe pure logic over [AppSettings]: favourites order, per-country config,
 * presets, history, auto-switch cooldown policy, and undo.
 */
class SettingsRepository(
    private val storage: SettingsStorage,
    private val maxHistory: Int = 100,
    private val now: () -> Long = System::currentTimeMillis,
    private val profilesStorage: CountryProfilesStorage? = null,
) {
    private val lock = Any()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val prettyJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private var cache: AppSettings? = null

    fun load(): AppSettings = synchronized(lock) {
        loadLocked()
    }

    private fun loadLocked(): AppSettings {
        cache?.let { return it }
        val raw = storage.read()
        var loaded = if (raw.isNullOrBlank()) {
            AppSettings()
        } else {
            runCatching { json.decodeFromString<AppSettings>(raw) }.getOrElse { AppSettings() }
        }

        // Migrate v1 settings (from 0.3.x) so auto-detect / auto-update defaults are off.
        var migrated = false
        if (!raw.isNullOrBlank() && loaded.version < 2) {
            loaded = loaded.copy(
                version = 2,
                autoDetectOnStartup = false,
                detectOnNetworkChange = false,
                autoCheckUpdate = false,
            )
            migrated = true
        }

        // Merge dedicated country_profiles.json config file if present.
        if (profilesStorage != null) {
            val rawProfiles = profilesStorage.read()
            if (!rawProfiles.isNullOrBlank()) {
                val fileConfig = runCatching {
                    prettyJson.decodeFromString<CountryProfilesConfig>(rawProfiles)
                }.getOrNull()
                if (fileConfig != null) {
                    val mergedProfiles = loaded.profiles + fileConfig.countries.mapKeys { it.key.uppercase() }
                    loaded = loaded.copy(
                        profiles = mergedProfiles,
                        lastKeepLanguage = fileConfig.defaultKeepLanguage,
                    )
                }
            } else if (loaded.profiles.isNotEmpty() || loaded.lastKeepLanguage) {
                writeProfilesFile(loaded)
            }
        }

        cache = loaded
        if (migrated) {
            storage.write(json.encodeToString(loaded))
            writeProfilesFile(loaded)
        }
        return loaded
    }

    fun save(settings: AppSettings) = synchronized(lock) {
        saveLocked(settings)
    }

    private fun saveLocked(settings: AppSettings) {
        cache = settings
        storage.write(json.encodeToString(settings))
        writeProfilesFile(settings)
    }

    private fun writeProfilesFile(settings: AppSettings) {
        val target = profilesStorage ?: return
        val config = CountryProfilesConfig(
            version = 1,
            defaultKeepLanguage = settings.lastKeepLanguage,
            countries = settings.profiles.toSortedMap(),
        )
        target.write(prettyJson.encodeToString(config))
    }

    fun update(block: (AppSettings) -> AppSettings): AppSettings = synchronized(lock) {
        val next = block(loadLocked())
        saveLocked(next)
        next
    }

    // ---- favourites -------------------------------------------------------

    fun toggleFavorite(code: String): AppSettings = update { settings ->
        val upper = code.uppercase()
        val favorites = if (upper in settings.favorites) {
            settings.favorites - upper
        } else {
            settings.favorites + upper
        }
        val aliases = settings.aliases.filterKeys { it in favorites }
        settings.copy(favorites = favorites, aliases = aliases)
    }

    fun moveFavorite(code: String, delta: Int): AppSettings = update { settings ->
        val favorites = settings.favorites.toMutableList()
        val from = favorites.indexOf(code.uppercase())
        if (from < 0) return@update settings
        val to = (from + delta).coerceIn(0, favorites.lastIndex)
        if (to == from) return@update settings
        val moved = favorites.removeAt(from)
        favorites.add(to, moved)
        settings.copy(favorites = favorites)
    }

    fun renameFavorite(code: String, alias: String?): AppSettings = update { settings ->
        val upper = code.uppercase()
        if (upper !in settings.favorites) return@update settings
        val aliases = settings.aliases.toMutableMap()
        if (alias.isNullOrBlank()) aliases.remove(upper) else aliases[upper] = alias.trim()
        settings.copy(aliases = aliases)
    }

    fun displayName(code: String, fallback: String): String =
        load().aliases[code.uppercase()] ?: fallback

    // ---- per-country profiles (country_profiles.json) --------------------

    fun profile(code: String): CountryProfile =
        load().profiles[code.uppercase()] ?: CountryProfile()

    fun setProfile(
        code: String,
        switchTimeZone: Boolean? = null,
        switchLanguage: Boolean? = null,
    ): AppSettings = update { settings ->
        val key = code.uppercase()
        val current = settings.profiles[key] ?: CountryProfile()
        val next = current.copy(
            switchTimeZone = switchTimeZone ?: current.switchTimeZone,
            switchLanguage = switchLanguage ?: current.switchLanguage,
        )
        settings.copy(profiles = settings.profiles + (key to next))
    }

    /**
     * Saves the user's chosen time zone for [code] into the per-country config file.
     */
    fun rememberTimeZone(code: String, timeZoneId: String): AppSettings = update { settings ->
        val key = code.uppercase()
        val current = settings.profiles[key] ?: CountryProfile()
        val next = current.copy(timeZoneId = timeZoneId.trim().ifBlank { null })
        settings.copy(profiles = settings.profiles + (key to next))
    }

    /**
     * Saves the user's chosen language tag for [code] into the per-country config file.
     * Passing `""` (blank) persists "Keep current language" (保持当前语言), syncs
     * `switchLanguage = false`, and sets [AppSettings.lastKeepLanguage] so the next
     * switch defaults to it too.
     */
    fun rememberLanguage(code: String, languageTag: String): AppSettings = update { settings ->
        val key = code.uppercase()
        val trimmed = languageTag.trim()
        val keepLanguage = trimmed.isEmpty()
        val current = settings.profiles[key] ?: CountryProfile()
        val next = current.copy(
            languageTag = trimmed,
            switchLanguage = !keepLanguage,
        )
        settings.copy(
            lastKeepLanguage = keepLanguage,
            profiles = settings.profiles + (key to next),
        )
    }

    /**
     * Persists both selected time zone and language together on Apply so future visits,
     * shortcuts, and quick-settings tile taps reuse the exact user choice.
     */
    fun rememberCountrySelection(
        code: String,
        timeZoneId: String?,
        languageTag: String,
    ): AppSettings = update { settings ->
        val key = code.uppercase()
        val trimmedLang = languageTag.trim()
        val keepLanguage = trimmedLang.isEmpty()
        val current = settings.profiles[key] ?: CountryProfile()
        val next = current.copy(
            timeZoneId = timeZoneId?.trim()?.ifBlank { null } ?: current.timeZoneId,
            languageTag = trimmedLang,
            switchLanguage = !keepLanguage,
        )
        settings.copy(
            lastKeepLanguage = keepLanguage,
            profiles = settings.profiles + (key to next),
        )
    }

    /**
     * Resolves which language tag should be pre-selected for [code]:
     * 1. Explicit per-country saved choice (`""` = keep current language, non-empty = that tag)
     * 2. If per-country `switchLanguage` is disabled -> `""`
     * 3. If the user's most recent switch chose "Keep current language" -> `""`
     * 4. Otherwise fall back to [catalogDefaultLanguage].
     */
    fun resolveLanguageFor(code: String, catalogDefaultLanguage: String): String {
        val settings = load()
        val profile = settings.profiles[code.uppercase()]
        if (profile != null) {
            if (profile.languageTag != null) return profile.languageTag
            if (!profile.switchLanguage) return ""
        }
        return if (settings.lastKeepLanguage) "" else catalogDefaultLanguage
    }

    /**
     * Resolves which time zone should be pre-selected for [code], preferring the
     * user's saved per-country time zone when valid.
     */
    fun resolveTimeZoneFor(
        code: String,
        validZoneIds: Collection<String>,
        catalogDefaultZone: String,
    ): String {
        val saved = profile(code).timeZoneId
        if (!saved.isNullOrBlank() && (validZoneIds.isEmpty() || saved in validZoneIds)) {
            return saved
        }
        return catalogDefaultZone
    }

    fun resetProfile(code: String): AppSettings = update { settings ->
        settings.copy(profiles = settings.profiles - code.uppercase())
    }

    fun clearAllProfiles(): AppSettings = update { settings ->
        settings.copy(profiles = emptyMap(), lastKeepLanguage = false)
    }

    // ---- auto-switch policy (10-minute cooldown) -------------------------

    /**
     * Returns true when [autoSwitch] is enabled, the detected [countryCode] differs
     * from the last applied/detected country, and at least [cooldownMs] has elapsed
     * since the previous automatic trigger.
     */
    fun shouldAutoSwitchTo(
        countryCode: String,
        cooldownMs: Long = AUTO_SWITCH_COOLDOWN_MS,
    ): Boolean {
        val settings = load()
        if (!settings.autoSwitch) return false
        val upper = countryCode.uppercase()
        if (upper.isBlank()) return false
        val currentCountry = settings.lastSwitch?.countryCode?.uppercase()
            ?: settings.lastDetectedCountry?.uppercase()
        if (currentCountry == upper) return false
        val elapsed = now() - settings.lastAutoSwitchAt
        return settings.lastAutoSwitchAt == 0L || elapsed >= cooldownMs
    }

    fun markAutoSwitchTriggered(countryCode: String): AppSettings = update { settings ->
        settings.copy(
            lastAutoSwitchAt = now(),
            lastDetectedCountry = countryCode.uppercase(),
        )
    }

    /** How many favourites get an app-icon shortcut, clamped to 1..5. */
    fun shortcutCount(): Int = load().tileFavoriteCount.coerceIn(1, 5)

    fun setTileFavoriteCount(count: Int): AppSettings =
        update { it.copy(tileFavoriteCount = count.coerceIn(1, 5)) }

    /**
     * The favourite the tile should switch to next: the one after [lastCode] in
     * favourite order, wrapping inside the first N favourites.
     */
    fun nextTileFavorite(lastCode: String?, limit: Int = 2): String? {
        val settings = load()
        val cycle = settings.favorites.take(limit.coerceAtLeast(1))
        if (cycle.isEmpty()) return null
        val index = cycle.indexOf(lastCode?.uppercase())
        return cycle[(index + 1) % cycle.size]
    }

    fun tileFavoriteAt(index: Int): String? =
        load().favorites.take(shortcutCount()).getOrNull(index)

    // ---- presets ----------------------------------------------------------

    fun addPreset(preset: Preset): AppSettings = update { settings ->
        val existing = settings.presets.filterNot { it.id == preset.id }
        settings.copy(presets = existing + preset)
    }

    fun removePreset(id: String): AppSettings = update { settings ->
        settings.copy(presets = settings.presets.filterNot { it.id == id })
    }

    // ---- history ----------------------------------------------------------

    fun recordSwitch(
        fromTimeZone: String,
        fromLocale: String,
        toTimeZone: String,
        toLocale: String,
        source: SwitchSource,
        countryCode: String = "",
    ): AppSettings = update { settings ->
        val entry = HistoryEntry(
            id = "${now()}-${settings.history.size}",
            at = now(),
            fromTimeZone = fromTimeZone,
            fromLocale = fromLocale,
            toTimeZone = toTimeZone,
            toLocale = toLocale,
            source = source,
        )
        val history = (listOf(entry) + settings.history).take(maxHistory)
        settings.copy(
            history = history,
            lastSwitch = SwitchSnapshot(fromTimeZone, fromLocale, countryCode, entry.at),
            lastDetectedCountry = countryCode.ifBlank { settings.lastDetectedCountry },
        )
    }

    fun clearHistory(): AppSettings = update { it.copy(history = emptyList()) }

    fun undoLastSwitch(): SwitchSnapshot? = load().lastSwitch

    companion object {
        const val AUTO_SWITCH_COOLDOWN_MS = 10 * 60 * 1000L
    }
}
