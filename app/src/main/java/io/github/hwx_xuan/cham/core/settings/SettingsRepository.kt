package io.github.hwx_xuan.cham.core.settings

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Storage seam so the JVM tests do not need Android; DataStore implements it later. */
interface SettingsStorage {
    fun read(): String?
    fun write(value: String)
}

/** Pure logic over [AppSettings]: favourites order, presets, history and undo. */
class SettingsRepository(
    private val storage: SettingsStorage,
    private val maxHistory: Int = 100,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private var cache: AppSettings? = null

    fun load(): AppSettings {
        cache?.let { return it }
        val raw = storage.read()
        val loaded = if (raw.isNullOrBlank()) {
            AppSettings()
        } else {
            runCatching { json.decodeFromString<AppSettings>(raw) }.getOrElse { AppSettings() }
        }
        cache = loaded
        return loaded
    }

    fun save(settings: AppSettings) {
        cache = settings
        storage.write(json.encodeToString(settings))
    }

    fun update(block: (AppSettings) -> AppSettings): AppSettings {
        val next = block(load())
        save(next)
        return next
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

    // ---- per-country profiles --------------------------------------------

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

    /** Number of favourites the tile walks through, clamped to what exists. */
    fun tileFavoriteCount(): Int = load().tileFavoriteCount.coerceIn(1, 5)

    fun setTileFavoriteCount(count: Int): AppSettings =
        update { it.copy(tileFavoriteCount = count.coerceIn(1, 5)) }

    /**
     * The favourite the tile should switch to next: the one after [lastCode] in
     * favourite order, wrapping inside the first N favourites.
     */
    fun nextTileFavorite(lastCode: String?): String? {
        val settings = load()
        val limit = tileFavoriteCount()
        val cycle = settings.favorites.take(limit)
        if (cycle.isEmpty()) return null
        val index = cycle.indexOf(lastCode?.uppercase())
        return cycle[(index + 1) % cycle.size]
    }

    fun tileFavoriteAt(index: Int): String? =
        load().favorites.take(tileFavoriteCount()).getOrNull(index)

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
}
