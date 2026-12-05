package io.github.hwx_xuan.cham.ui

import android.app.Application
import android.content.pm.PackageManager
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.container
import io.github.hwx_xuan.cham.core.geo.Consensus
import io.github.hwx_xuan.cham.core.geo.ConsensusStatus
import io.github.hwx_xuan.cham.core.privileged.BackendKind
import io.github.hwx_xuan.cham.core.privileged.LocaleOutcome
import io.github.hwx_xuan.cham.core.privileged.TimeZoneOutcome
import io.github.hwx_xuan.cham.core.settings.AppSettings
import io.github.hwx_xuan.cham.core.settings.SwitchSource
import io.github.hwx_xuan.cham.data.Country
import io.github.hwx_xuan.cham.service.ChamService
import io.github.hwx_xuan.cham.service.ShortcutPublisher
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

enum class Screen { HOME, SETTINGS }

/** A message the UI shows in a snackbar; text is resolved at composition time. */
data class UiMessage(
    @StringRes val text: Int,
    val args: List<Any> = emptyList(),
    val isError: Boolean = false,
    val action: MessageAction = MessageAction.NONE,
)

enum class MessageAction { NONE, OPEN_SETTINGS, OPEN_LANGUAGE_SETTINGS }

sealed interface DetectUi {
    data object Idle : DetectUi
    data object Loading : DetectUi
    data class Done(val consensus: Consensus, val ip: String?) : DetectUi
    data object Failed : DetectUi
}

data class ChamUiState(
    val ready: Boolean = false,
    val screen: Screen = Screen.HOME,
    val settings: AppSettings = AppSettings(),
    val query: String = "",
    val showFavorites: Boolean = true,
    val results: List<Country> = emptyList(),
    val favorites: List<Country> = emptyList(),
    val selected: Country? = null,
    val selectedTimeZone: String = "",
    val selectedLanguage: String = "",
    val backend: BackendKind = BackendKind.NONE,
    val detect: DetectUi = DetectUi.Idle,
    val applying: Boolean = false,
    val currentTimeZone: String? = null,
    val currentLocale: String? = null,
    val message: UiMessage? = null,
) {
    val isFavorite: Boolean
        get() = selected?.let { settings.favorites.contains(it.code.uppercase(Locale.ROOT)) } ?: false
}

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val container = application.container
    private val catalog = container.catalog
    private val repository = container.settings
    private val backends = container.backends

    private val _state = MutableStateFlow(ChamUiState())
    val state: StateFlow<ChamUiState> = _state.asStateFlow()

    private val language: String
        get() = Locale.getDefault().language

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() = withContext(Dispatchers.IO) {
        val settings = repository.load()
        val backend = backends.resolve().kind
        val timeZone = backends.timeZoneOrNull()?.current() ?: TimeZone.getDefault().id
        val locale = backends.localeOrNull()?.current() ?: Locale.getDefault().toLanguageTag()
        _state.update {
            it.copy(
                ready = true,
                settings = settings,
                favorites = favoriteCountries(settings),
                results = filter(settings, "", true),
                backend = backend,
                currentTimeZone = timeZone,
                currentLocale = locale,
            )
        }
        // Favourites may have changed while the app was closed.
        runCatching { ShortcutPublisher.sync(getApplication()) }
    }

    // ---- navigation -------------------------------------------------------

    fun openSettings() = _state.update { it.copy(screen = Screen.SETTINGS) }

    fun openHome() = _state.update { it.copy(screen = Screen.HOME) }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    // ---- list -------------------------------------------------------------

    fun onQueryChange(query: String) = _state.update {
        it.copy(query = query, results = filter(it.settings, query, it.showFavorites))
    }

    fun showFavorites(onlyFavorites: Boolean) = _state.update {
        it.copy(showFavorites = onlyFavorites, results = filter(it.settings, it.query, onlyFavorites))
    }

    fun toggleFavorite(country: Country) {
        val code = country.code.uppercase(Locale.ROOT)
        val settings = repository.toggleFavorite(code)
        val nowFavorite = settings.favorites.contains(code)
        _state.update {
            it.copy(
                settings = settings,
                favorites = favoriteCountries(settings),
                results = filter(settings, it.query, it.showFavorites),
                message = UiMessage(
                    if (nowFavorite) R.string.favorite_added else R.string.favorite_removed,
                    listOf(country.displayName(language)),
                ),
            )
        }
        refreshShortcuts()
    }

    // ---- selection --------------------------------------------------------

    fun select(country: Country) {
        val defaultZone = catalog.defaultTimeZone(country)
        val defaultLanguage = country.languages.firstOrNull { it.isDefault }?.tag
            ?: country.languages.firstOrNull()?.tag
            ?: country.defaultLanguage
        _state.update {
            it.copy(selected = country, selectedTimeZone = defaultZone, selectedLanguage = defaultLanguage)
        }
    }

    fun dismissSelection() = _state.update { it.copy(selected = null) }

    fun chooseTimeZone(zone: String) = _state.update { it.copy(selectedTimeZone = zone) }

    fun chooseLanguage(tag: String) = _state.update { it.copy(selectedLanguage = tag) }

    fun selectCandidate(countryCode: String) {
        catalog.find(countryCode)?.let(::select)
    }

    // ---- ip detection -----------------------------------------------------

    fun detectLocation(ip: String? = null) {
        val typed = ip?.trim()?.takeIf { it.isNotEmpty() }
        if (typed != null && !looksLikeIp(typed)) {
            _state.update { it.copy(message = UiMessage(R.string.ip_invalid, isError = true)) }
            return
        }
        _state.update { it.copy(detect = DetectUi.Loading) }
        viewModelScope.launch {
            val consensus = runCatching {
                container.geo.resolve(
                    ip = typed,
                    knownCountries = catalog.countries.map { it.code.uppercase(Locale.ROOT) }.toSet(),
                    isValidZone = container::isValidZone,
                    defaultZone = container::defaultZoneFor,
                )
            }.getOrDefault(Consensus.Failed)

            _state.update { current ->
                when (consensus.status) {
                    ConsensusStatus.FAILED -> current.copy(detect = DetectUi.Failed)
                    else -> {
                        val first = consensus.countryCode?.let { catalog.find(it) }
                        if (first != null && consensus.status == ConsensusStatus.UNANIMOUS) {
                            val zone = consensus.candidates.first().timeZoneId
                                ?: catalog.defaultTimeZone(first)
                            val settings = repository.update {
                                it.copy(lastDetectedCountry = first.code)
                            }
                            current.copy(
                                detect = DetectUi.Done(consensus, typed),
                                selected = first,
                                selectedTimeZone = zone,
                                selectedLanguage = defaultLanguageOf(first),
                                settings = settings,
                            )
                        } else {
                            current.copy(detect = DetectUi.Done(consensus, typed))
                        }
                    }
                }
            }
        }
    }

    fun clearDetect() = _state.update { it.copy(detect = DetectUi.Idle) }

    // ---- backend ----------------------------------------------------------

    /**
     * Asks Shizuku for the binder permission. The dialog is drawn by Shizuku itself, so all we can
     * do is fire the request and tell the user what to look for.
     */
    fun requestShizukuPermission() {
        val bound = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!bound) {
            _state.update { it.copy(message = UiMessage(R.string.backend_shizuku_missing, isError = true)) }
            return
        }
        runCatching {
            if (!Shizuku.isPreV11()) {
                Shizuku.addRequestPermissionResultListener { _, grantResult ->
                    if (grantResult == PackageManager.PERMISSION_GRANTED) refreshBackend()
                }
                Shizuku.requestPermission(0)
            } else {
                Shizuku.requestPermission(0)
            }
        }.onSuccess {
            _state.update { it.copy(message = UiMessage(R.string.backend_shizuku_requested)) }
        }.onFailure {
            _state.update { it.copy(message = UiMessage(R.string.backend_shizuku_missing, isError = true)) }
        }
    }

    fun refreshBackend() {
        viewModelScope.launch {
            backends.invalidate()
            val kind = backends.resolve(force = true).kind
            _state.update { it.copy(backend = kind) }
        }
    }

    // ---- applying ---------------------------------------------------------

    fun applySelection() {
        val current = _state.value
        val country = current.selected ?: return
        if (current.applying) return

        _state.update { it.copy(applying = true) }
        viewModelScope.launch {
            val state = backends.resolve(force = true)
            if (state.kind == BackendKind.NONE) {
                _state.update {
                    it.copy(
                        applying = false,
                        message = UiMessage(
                            R.string.apply_needs_backend,
                            isError = true,
                            action = MessageAction.OPEN_SETTINGS,
                        ),
                    )
                }
                return@launch
            }

            val profile = repository.profile(country.code)
            val beforeZone = state.timeZone.current()
            val beforeLocale = state.locale.current()
            val zone = current.selectedTimeZone
            val localeTag = normalizeLocaleTag(current.selectedLanguage, country.code)

            val appliedZone: String? = if (profile.switchTimeZone) {
                when (val zoneOutcome = state.timeZone.apply(zone)) {
                    is TimeZoneOutcome.Failed -> {
                        _state.update {
                            it.copy(
                                applying = false,
                                backend = state.kind,
                                message = UiMessage(
                                    R.string.apply_failed,
                                    listOf(zoneOutcome.reason),
                                    isError = true,
                                ),
                            )
                        }
                        return@launch
                    }

                    is TimeZoneOutcome.Applied -> zoneOutcome.zoneId
                }
            } else {
                null
            }

            val localeOutcome: LocaleOutcome? = if (profile.switchLanguage && localeTag.isNotBlank()) {
                state.locale.apply(localeTag)
            } else {
                null
            }

            val settings = repository.recordSwitch(
                fromTimeZone = beforeZone.orEmpty(),
                fromLocale = beforeLocale.orEmpty(),
                toTimeZone = appliedZone ?: beforeZone.orEmpty(),
                toLocale = (localeOutcome as? LocaleOutcome.Applied)?.languageTag ?: beforeLocale.orEmpty(),
                source = SwitchSource.MANUAL,
                countryCode = country.code,
            )

            if (settings.keepNotification) ChamService.sync(getApplication())

            val shownZone = appliedZone ?: beforeZone ?: zone
            _state.update {
                when (localeOutcome) {
                    is LocaleOutcome.Applied -> it.copy(
                        applying = false,
                        backend = state.kind,
                        settings = settings,
                        currentTimeZone = state.timeZone.current(),
                        currentLocale = localeOutcome.languageTag,
                        selected = null,
                        message = UiMessage(
                            R.string.apply_success,
                            listOf(country.displayName(language), shownZone),
                        ),
                    )

                    LocaleOutcome.Unsupported -> it.copy(
                        applying = false,
                        backend = state.kind,
                        settings = settings,
                        currentTimeZone = state.timeZone.current(),
                        message = UiMessage(
                            R.string.apply_time_zone_only,
                            listOf(shownZone),
                            action = MessageAction.OPEN_LANGUAGE_SETTINGS,
                        ),
                    )

                    is LocaleOutcome.Failed -> it.copy(
                        applying = false,
                        backend = state.kind,
                        settings = settings,
                        currentTimeZone = state.timeZone.current(),
                        message = UiMessage(
                            R.string.apply_failed,
                            listOf(localeOutcome.reason),
                            isError = true,
                        ),
                    )

                    null -> it.copy(
                        applying = false,
                        backend = state.kind,
                        settings = settings,
                        currentTimeZone = state.timeZone.current(),
                        currentLocale = state.locale.current(),
                        selected = null,
                        message = UiMessage(
                            R.string.apply_success,
                            listOf(country.displayName(language), shownZone),
                        ),
                    )
                }
            }
        }
    }

    fun undoLastSwitch() {
        val snapshot = repository.undoLastSwitch() ?: return
        viewModelScope.launch {
            val state = backends.resolve()
            if (!state.isPrivileged) {
                _state.update {
                    it.copy(message = UiMessage(R.string.apply_needs_backend, isError = true, action = MessageAction.OPEN_SETTINGS))
                }
                return@launch
            }
            var ok = true
            if (snapshot.timeZoneId.isNotBlank()) {
                ok = state.timeZone.apply(snapshot.timeZoneId) is TimeZoneOutcome.Applied
            }
            if (ok && snapshot.locale.isNotBlank()) {
                state.locale.apply(snapshot.locale)
            }
            _state.update {
                it.copy(
                    currentTimeZone = state.timeZone.current(),
                    currentLocale = state.locale.current(),
                    settings = repository.load(),
                )
            }
        }
    }

    // ---- settings ---------------------------------------------------------

    fun setTheme(mode: String) = updateSettings { it.copy(themeMode = mode) }

    fun setAutoDetect(enabled: Boolean) = updateSettings { it.copy(autoDetectOnStartup = enabled) }

    fun setAutoSwitch(enabled: Boolean) = updateSettings { it.copy(autoSwitch = enabled) }

    fun setNotifyOnly(enabled: Boolean) = updateSettings { it.copy(notifyOnly = enabled) }

    fun setAppLanguageMode(mode: String) = updateSettings { it.copy(languageMode = mode) }

    fun setTileFavoriteCount(count: Int) = updateSettings { it.copy(tileFavoriteCount = count.coerceIn(1, 5)) }

    fun setProfileSwitchTimeZone(enabled: Boolean) {
        val code = _state.value.selected?.code ?: return
        updateSettings { repository.setProfile(code, switchTimeZone = enabled) }
    }

    fun setProfileSwitchLanguage(enabled: Boolean) {
        val code = _state.value.selected?.code ?: return
        updateSettings { repository.setProfile(code, switchLanguage = enabled) }
    }

    fun moveFavorite(code: String, delta: Int) {
        val settings = repository.moveFavorite(code, delta)
        _state.update {
            it.copy(
                settings = settings,
                favorites = favoriteCountries(settings),
                results = filter(settings, it.query, it.showFavorites),
            )
        }
        refreshShortcuts()
    }

    fun setKeepNotification(enabled: Boolean) {
        updateSettings { it.copy(keepNotification = enabled) }
        val context = getApplication<Application>()
        if (enabled) ChamService.start(context) else ChamService.stop(context)
    }

    private fun updateSettings(block: (AppSettings) -> AppSettings) {
        val settings = repository.update(block)
        _state.update {
            it.copy(settings = settings, favorites = favoriteCountries(settings))
        }
        refreshShortcuts()
    }

    /** Keeps the launcher shortcuts in step with favourites and their order. */
    private fun refreshShortcuts() {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) { ShortcutPublisher.sync(context) }
    }

    // ---- helpers ----------------------------------------------------------

    private fun favoriteCountries(settings: AppSettings): List<Country> =
        settings.favorites.mapNotNull { catalog.find(it) }

    private fun filter(settings: AppSettings, query: String, onlyFavorites: Boolean): List<Country> {
        val base = if (onlyFavorites) favoriteCountries(settings) else catalog.countries
        if (query.isBlank()) {
            return if (onlyFavorites) base else base.sortedBy { it.pinyin.full }
        }
        // Keep the ranking the catalog produced instead of catalog order.
        val matched = catalog.search(query, language)
        if (!onlyFavorites) return matched
        val allowed = base.map { it.code }.toSet()
        return matched.filter { it.code in allowed }
    }

    private fun defaultLanguageOf(country: Country): String =
        country.languages.firstOrNull { it.isDefault }?.tag
            ?: country.languages.firstOrNull()?.tag
            ?: country.defaultLanguage

    private fun looksLikeIp(value: String): Boolean =
        value.matches(Regex("""^(\d{1,3}\.){3}\d{1,3}$""")) ||
            value.contains(':') && value.matches(Regex("""^[0-9a-fA-F:]+$"""))
}

private suspend fun io.github.hwx_xuan.cham.core.privileged.BackendResolver.timeZoneOrNull() =
    resolve().takeIf { it.isPrivileged }?.timeZone

private suspend fun io.github.hwx_xuan.cham.core.privileged.BackendResolver.localeOrNull() =
    resolve().takeIf { it.isPrivileged }?.locale

/** `cmd locale` wants a full BCP-47 tag, so a bare language gains the country region. */
private fun normalizeLocaleTag(tag: String, countryCode: String): String =
    if (tag.isBlank() || tag.contains('-')) tag else "$tag-$countryCode"
