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

    /** Single reusable listener so repeated permission taps never leak this ViewModel. */
    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        if (grantResult == PackageManager.PERMISSION_GRANTED) {
            refreshBackend()
        }
    }
    private var shizukuListenerRegistered = false

    private fun effectiveLanguage(settings: AppSettings = _state.value.settings): String =
        when (settings.languageMode) {
            "zh" -> "zh"
            "en" -> "en"
            else -> Locale.getDefault().language
        }

    init {
        viewModelScope.launch { load() }
    }

    override fun onCleared() {
        if (shizukuListenerRegistered) {
            runCatching { Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener) }
            shizukuListenerRegistered = false
        }
        super.onCleared()
    }

    private suspend fun load() {
        val loaded = withContext(Dispatchers.IO) {
            val settings = repository.load()
            val backend = backends.resolve().kind
            val timeZone = backends.timeZoneOrNull()?.current() ?: TimeZone.getDefault().id
            val locale = backends.localeOrNull()?.current() ?: Locale.getDefault().toLanguageTag()
            runCatching { ShortcutPublisher.sync(getApplication()) }
            LoadedSnapshot(settings, backend, timeZone, locale)
        }
        _state.update {
            it.copy(
                ready = true,
                settings = loaded.settings,
                favorites = favoriteCountries(loaded.settings),
                results = filter(loaded.settings, "", true),
                backend = loaded.backend,
                currentTimeZone = loaded.timeZone,
                currentLocale = loaded.locale,
            )
        }
        if (loaded.settings.autoDetectOnStartup) {
            detectLocation(fromStartup = true)
        }
    }

    private data class LoadedSnapshot(
        val settings: AppSettings,
        val backend: BackendKind,
        val timeZone: String,
        val locale: String,
    )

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
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) { repository.toggleFavorite(code) }
            val nowFavorite = settings.favorites.contains(code)
            val lang = effectiveLanguage(settings)
            _state.update {
                it.copy(
                    settings = settings,
                    favorites = favoriteCountries(settings),
                    results = filter(settings, it.query, it.showFavorites),
                    message = UiMessage(
                        if (nowFavorite) R.string.favorite_added else R.string.favorite_removed,
                        listOf(country.displayName(lang)),
                    ),
                )
            }
            refreshShortcuts()
        }
    }

    // ---- selection --------------------------------------------------------

    fun select(country: Country) {
        val settings = _state.value.settings
        val zone = resolveZoneFrom(settings, country)
        val lang = resolveLanguageFrom(settings, country)
        _state.update {
            it.copy(selected = country, selectedTimeZone = zone, selectedLanguage = lang)
        }
    }

    fun dismissSelection() = _state.update { it.copy(selected = null) }

    fun chooseTimeZone(zone: String) {
        val country = _state.value.selected
        _state.update { it.copy(selectedTimeZone = zone) }
        if (country != null) {
            viewModelScope.launch {
                val settings = withContext(Dispatchers.IO) { repository.rememberTimeZone(country.code, zone) }
                _state.update { it.copy(settings = settings) }
            }
        }
    }

    fun chooseLanguage(tag: String) {
        val country = _state.value.selected
        _state.update { it.copy(selectedLanguage = tag) }
        if (country != null) {
            viewModelScope.launch {
                val settings = withContext(Dispatchers.IO) { repository.rememberLanguage(country.code, tag) }
                _state.update { it.copy(settings = settings) }
            }
        }
    }

    fun resetSelectedCountryProfile() {
        val country = _state.value.selected ?: return
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) { repository.resetProfile(country.code) }
            val defaultZone = catalog.defaultTimeZone(country)
            val defaultLang = if (settings.lastKeepLanguage) "" else defaultLanguageOf(country)
            val lang = effectiveLanguage(settings)
            _state.update {
                it.copy(
                    settings = settings,
                    selectedTimeZone = defaultZone,
                    selectedLanguage = defaultLang,
                    message = UiMessage(R.string.profile_reset_done, listOf(country.displayName(lang))),
                )
            }
        }
    }

    fun clearAllCountryProfiles() {
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) { repository.clearAllProfiles() }
            _state.update {
                it.copy(
                    settings = settings,
                    message = UiMessage(R.string.profiles_cleared),
                )
            }
        }
    }

    fun selectCandidate(countryCode: String) {
        catalog.find(countryCode)?.let(::select)
    }

    // ---- ip detection -----------------------------------------------------

    fun detectLocation(ip: String? = null, fromStartup: Boolean = false) {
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

            if (consensus.status == ConsensusStatus.FAILED) {
                _state.update { it.copy(detect = DetectUi.Failed) }
                return@launch
            }

            val first = consensus.countryCode?.let { catalog.find(it) }
            if (first != null && consensus.status == ConsensusStatus.UNANIMOUS) {
                val detectedZone = consensus.candidates.first().timeZoneId
                    ?: catalog.defaultTimeZone(first)
                val (zone, lang, settings, shouldAutoApply) = withContext(Dispatchers.IO) {
                    val resolvedZone = repository.resolveTimeZoneFor(
                        code = first.code,
                        validZoneIds = first.timeZones.map { it.id },
                        catalogDefaultZone = detectedZone,
                    )
                    val resolvedLang = repository.resolveLanguageFor(
                        code = first.code,
                        catalogDefaultLanguage = defaultLanguageOf(first),
                    )
                    val autoTrigger = fromStartup && repository.shouldAutoSwitchTo(first.code)
                    val updated = if (autoTrigger) {
                        repository.markAutoSwitchTriggered(first.code)
                    } else {
                        repository.update { it.copy(lastDetectedCountry = first.code) }
                    }
                    AutoDetectOutcome(resolvedZone, resolvedLang, updated, autoTrigger && !updated.notifyOnly)
                }

                _state.update { current ->
                    current.copy(
                        detect = DetectUi.Done(consensus, typed),
                        selected = first,
                        selectedTimeZone = zone,
                        selectedLanguage = lang,
                        settings = settings,
                    )
                }
                if (shouldAutoApply) {
                    applySelection(source = SwitchSource.IP_DETECTION)
                }
            } else {
                _state.update { it.copy(detect = DetectUi.Done(consensus, typed)) }
            }
        }
    }

    private data class AutoDetectOutcome(
        val zone: String,
        val lang: String,
        val settings: AppSettings,
        val shouldAutoApply: Boolean,
    )

    fun clearDetect() = _state.update { it.copy(detect = DetectUi.Idle) }

    // ---- backend ----------------------------------------------------------

    fun requestShizukuPermission() {
        val bound = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        if (!bound) {
            _state.update { it.copy(message = UiMessage(R.string.backend_shizuku_missing, isError = true)) }
            return
        }
        runCatching {
            if (!Shizuku.isPreV11()) {
                if (!shizukuListenerRegistered) {
                    Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
                    shizukuListenerRegistered = true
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
            val kind = withContext(Dispatchers.IO) {
                backends.invalidate()
                backends.resolve(force = true).kind
            }
            _state.update { it.copy(backend = kind) }
        }
    }

    // ---- applying ---------------------------------------------------------

    fun applySelection(source: SwitchSource = SwitchSource.MANUAL) {
        val current = _state.value
        val country = current.selected ?: return
        if (current.applying) return

        _state.update { it.copy(applying = true) }
        viewModelScope.launch {
            val backendState = withContext(Dispatchers.IO) { backends.resolve(force = true) }
            if (backendState.kind == BackendKind.NONE) {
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

            val zone = current.selectedTimeZone
            val localeTag = normalizeLocaleTag(current.selectedLanguage, country.code)
            val result = withContext(Dispatchers.IO) {
                repository.rememberCountrySelection(
                    code = country.code,
                    timeZoneId = zone,
                    languageTag = current.selectedLanguage,
                )
                val profile = repository.profile(country.code)
                val beforeZone = backendState.timeZone.current()
                val beforeLocale = backendState.locale.current()

                val appliedZone: String? = if (profile.switchTimeZone) {
                    when (val zoneOutcome = backendState.timeZone.apply(zone)) {
                        is TimeZoneOutcome.Failed -> {
                            return@withContext ApplyResult.ZoneFailed(zoneOutcome.reason)
                        }
                        is TimeZoneOutcome.Applied -> zoneOutcome.zoneId
                    }
                } else {
                    null
                }

                val localeOutcome: LocaleOutcome? = if (profile.switchLanguage && localeTag.isNotBlank()) {
                    backendState.locale.apply(localeTag)
                } else {
                    null
                }

                val settings = repository.recordSwitch(
                    fromTimeZone = beforeZone.orEmpty(),
                    fromLocale = beforeLocale.orEmpty(),
                    toTimeZone = appliedZone ?: beforeZone.orEmpty(),
                    toLocale = (localeOutcome as? LocaleOutcome.Applied)?.languageTag ?: beforeLocale.orEmpty(),
                    source = source,
                    countryCode = country.code,
                )

                val currentZoneAfter = backendState.timeZone.current()
                val currentLocaleAfter = backendState.locale.current()
                ApplyResult.Done(
                    settings = settings,
                    shownZone = appliedZone ?: beforeZone ?: zone,
                    currentZone = currentZoneAfter,
                    currentLocale = currentLocaleAfter,
                    localeOutcome = localeOutcome,
                )
            }

            when (result) {
                is ApplyResult.ZoneFailed -> {
                    _state.update {
                        it.copy(
                            applying = false,
                            backend = backendState.kind,
                            message = UiMessage(
                                R.string.apply_failed,
                                listOf(result.reason),
                                isError = true,
                            ),
                        )
                    }
                }

                is ApplyResult.Done -> {
                    if (result.settings.keepNotification) ChamService.sync(getApplication())
                    val lang = effectiveLanguage(result.settings)
                    _state.update {
                        when (val localeOutcome = result.localeOutcome) {
                            is LocaleOutcome.Applied -> it.copy(
                                applying = false,
                                backend = backendState.kind,
                                settings = result.settings,
                                currentTimeZone = result.currentZone,
                                currentLocale = localeOutcome.languageTag,
                                selected = null,
                                message = UiMessage(
                                    R.string.apply_success,
                                    listOf(country.displayName(lang), result.shownZone),
                                ),
                            )

                            LocaleOutcome.Unsupported -> it.copy(
                                applying = false,
                                backend = backendState.kind,
                                settings = result.settings,
                                currentTimeZone = result.currentZone,
                                message = UiMessage(
                                    R.string.apply_time_zone_only,
                                    listOf(result.shownZone),
                                    action = MessageAction.OPEN_LANGUAGE_SETTINGS,
                                ),
                            )

                            is LocaleOutcome.Failed -> it.copy(
                                applying = false,
                                backend = backendState.kind,
                                settings = result.settings,
                                currentTimeZone = result.currentZone,
                                message = UiMessage(
                                    R.string.apply_failed,
                                    listOf(localeOutcome.reason),
                                    isError = true,
                                ),
                            )

                            null -> it.copy(
                                applying = false,
                                backend = backendState.kind,
                                settings = result.settings,
                                currentTimeZone = result.currentZone,
                                currentLocale = result.currentLocale,
                                selected = null,
                                message = UiMessage(
                                    R.string.apply_success,
                                    listOf(country.displayName(lang), result.shownZone),
                                ),
                            )
                        }
                    }
                }
            }
        }
    }

    private sealed interface ApplyResult {
        data class ZoneFailed(val reason: String) : ApplyResult
        data class Done(
            val settings: AppSettings,
            val shownZone: String,
            val currentZone: String?,
            val currentLocale: String?,
            val localeOutcome: LocaleOutcome?,
        ) : ApplyResult
    }

    fun undoLastSwitch() {
        viewModelScope.launch {
            val snapshot = withContext(Dispatchers.IO) { repository.undoLastSwitch() } ?: return@launch
            val backendState = withContext(Dispatchers.IO) { backends.resolve() }
            if (!backendState.isPrivileged) {
                _state.update {
                    it.copy(
                        message = UiMessage(
                            R.string.apply_needs_backend,
                            isError = true,
                            action = MessageAction.OPEN_SETTINGS,
                        ),
                    )
                }
                return@launch
            }
            val (zoneAfter, localeAfter, settings) = withContext(Dispatchers.IO) {
                var ok = true
                if (snapshot.timeZoneId.isNotBlank()) {
                    ok = backendState.timeZone.apply(snapshot.timeZoneId) is TimeZoneOutcome.Applied
                }
                if (ok && snapshot.locale.isNotBlank()) {
                    backendState.locale.apply(snapshot.locale)
                }
                Triple(backendState.timeZone.current(), backendState.locale.current(), repository.load())
            }
            if (settings.keepNotification) ChamService.sync(getApplication())
            _state.update {
                it.copy(
                    currentTimeZone = zoneAfter,
                    currentLocale = localeAfter,
                    settings = settings,
                )
            }
        }
    }

    // ---- settings ---------------------------------------------------------

    fun setTheme(mode: String) = updateSettings { it.copy(themeMode = mode) }

    fun setAutoDetect(enabled: Boolean) = updateSettings { it.copy(autoDetectOnStartup = enabled) }

    fun setAutoSwitch(enabled: Boolean) {
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) {
                repository.update { it.copy(autoSwitch = enabled, detectOnNetworkChange = enabled) }
            }
            _state.update { it.copy(settings = settings, favorites = favoriteCountries(settings)) }
            ChamService.syncAutoSwitch(getApplication(), enabled, settings.keepNotification)
        }
    }

    fun setNotifyOnly(enabled: Boolean) = updateSettings { it.copy(notifyOnly = enabled) }

    fun setAppLanguageMode(mode: String) = updateSettings { it.copy(languageMode = mode) }

    fun setTileFavoriteCount(count: Int) = updateSettings { it.copy(tileFavoriteCount = count.coerceIn(1, 5)) }

    fun setProfileSwitchTimeZone(enabled: Boolean) {
        val code = _state.value.selected?.code ?: return
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) {
                repository.setProfile(code, switchTimeZone = enabled)
            }
            _state.update { it.copy(settings = settings, favorites = favoriteCountries(settings)) }
        }
    }

    fun setProfileSwitchLanguage(enabled: Boolean) {
        val country = _state.value.selected ?: return
        val nextLang = if (!enabled) {
            ""
        } else {
            _state.value.selectedLanguage.ifBlank { defaultLanguageOf(country) }
        }
        _state.update { it.copy(selectedLanguage = nextLang) }
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) {
                repository.rememberLanguage(country.code, nextLang)
            }
            _state.update { it.copy(settings = settings, favorites = favoriteCountries(settings)) }
        }
    }

    fun moveFavorite(code: String, delta: Int) {
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) { repository.moveFavorite(code, delta) }
            _state.update {
                it.copy(
                    settings = settings,
                    favorites = favoriteCountries(settings),
                    results = filter(settings, it.query, it.showFavorites),
                )
            }
            refreshShortcuts()
        }
    }

    fun setKeepNotification(enabled: Boolean) {
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) {
                repository.update { it.copy(keepNotification = enabled) }
            }
            _state.update { it.copy(settings = settings, favorites = favoriteCountries(settings)) }
            val context = getApplication<Application>()
            if (enabled || settings.autoSwitch) {
                ChamService.start(context)
            } else {
                ChamService.stop(context)
            }
        }
    }

    private fun updateSettings(block: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            val settings = withContext(Dispatchers.IO) { repository.update(block) }
            _state.update {
                it.copy(settings = settings, favorites = favoriteCountries(settings))
            }
            refreshShortcuts()
        }
    }

    /** Keeps the launcher shortcuts in step with favourites and their order. */
    private fun refreshShortcuts() {
        val context = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) { ShortcutPublisher.sync(context) }
    }

    // ---- helpers ----------------------------------------------------------

    private fun resolveZoneFrom(settings: AppSettings, country: Country): String {
        val saved = settings.profiles[country.code.uppercase(Locale.ROOT)]?.timeZoneId
        val valid = country.timeZones.map { it.id }
        return if (!saved.isNullOrBlank() && (valid.isEmpty() || saved in valid)) {
            saved
        } else {
            catalog.defaultTimeZone(country)
        }
    }

    private fun resolveLanguageFrom(settings: AppSettings, country: Country): String {
        val profile = settings.profiles[country.code.uppercase(Locale.ROOT)]
        if (profile != null) {
            if (profile.languageTag != null) return profile.languageTag
            if (!profile.switchLanguage) return ""
        }
        return if (settings.lastKeepLanguage) "" else defaultLanguageOf(country)
    }

    private fun favoriteCountries(settings: AppSettings): List<Country> =
        settings.favorites.mapNotNull { catalog.find(it) }

    private fun filter(settings: AppSettings, query: String, onlyFavorites: Boolean): List<Country> {
        val base = if (onlyFavorites) favoriteCountries(settings) else catalog.countries
        if (query.isBlank()) {
            return if (onlyFavorites) base else base.sortedBy { it.pinyin.full }
        }
        val matched = catalog.search(query, effectiveLanguage(settings))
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
