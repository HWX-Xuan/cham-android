package io.github.hwx_xuan.cham.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.hwx_xuan.cham.BuildConfig
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.core.privileged.BackendKind
import io.github.hwx_xuan.cham.ui.components.ExpressiveConnectedGroup
import io.github.hwx_xuan.cham.ui.components.Flag
import io.github.hwx_xuan.cham.ui.components.HDivider
import io.github.hwx_xuan.cham.ui.components.Pill
import io.github.hwx_xuan.cham.ui.components.SectionCard
import io.github.hwx_xuan.cham.ui.components.SectionTitle
import io.github.hwx_xuan.cham.ui.components.SwitchRow
import io.github.hwx_xuan.cham.ui.components.appLanguage
import io.github.hwx_xuan.cham.ui.components.openSystemLanguageSettings
import io.github.hwx_xuan.cham.ui.components.segmentedItemShape

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(state: ChamUiState, vm: AppViewModel) {
    val context = LocalContext.current
    val customProfileCount = state.settings.profiles.values.count { it.hasCustomSelection }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    FilledTonalIconButton(
                        onClick = vm::openHome,
                        modifier = Modifier.padding(start = 10.dp, end = 6.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Permission Status Hero Card
            BackendBlock(state, vm)

            // Appearance (Expressive Connected Button Group)
            SectionCard(title = stringResource(R.string.settings_appearance)) {
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                )
                ExpressiveConnectedGroup(
                    options = listOf(
                        "system" to stringResource(R.string.theme_system),
                        "light" to stringResource(R.string.theme_light),
                        "dark" to stringResource(R.string.theme_dark),
                    ),
                    selected = state.settings.themeMode,
                    onSelect = vm::setTheme,
                )
                Spacer(Modifier.height(10.dp))
            }

            // App Language
            SectionCard(title = stringResource(R.string.settings_app_language)) {
                Text(
                    text = stringResource(R.string.settings_app_language_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                )
                ExpressiveConnectedGroup(
                    options = listOf(
                        "system" to stringResource(R.string.app_language_system),
                        "zh" to stringResource(R.string.app_language_zh),
                        "en" to stringResource(R.string.app_language_en),
                    ),
                    selected = state.settings.languageMode,
                    onSelect = vm::setAppLanguageMode,
                )
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = { openSystemLanguageSettings(context) },
                ) {
                    Text(stringResource(R.string.open_language_settings))
                }
            }

            // Country Config File Summary (country_profiles.json)
            SectionCard(title = stringResource(R.string.profiles_config_title)) {
                Column(
                    Modifier.padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.profiles_config_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Pill(
                            text = stringResource(R.string.profiles_saved_count, customProfileCount),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Pill(
                            text = stringResource(
                                if (state.settings.lastKeepLanguage) {
                                    R.string.profiles_keep_lang_active
                                } else {
                                    R.string.profiles_keep_lang_inactive
                                },
                            ),
                            containerColor = if (state.settings.lastKeepLanguage) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = if (state.settings.lastKeepLanguage) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                    if (customProfileCount > 0 || state.settings.lastKeepLanguage) {
                        FilledTonalButton(
                            onClick = vm::clearAllCountryProfiles,
                            shape = CircleShape,
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.profiles_clear_all))
                        }
                    }
                }
            }

            // Launcher Icon Shortcuts Count
            SectionCard(title = stringResource(R.string.settings_shortcuts)) {
                Text(
                    text = stringResource(R.string.settings_shortcuts_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 10.dp),
                )
                ExpressiveConnectedGroup(
                    options = (1..5).map { it to it.toString() },
                    selected = state.settings.tileFavoriteCount,
                    onSelect = vm::setTileFavoriteCount,
                )
                Spacer(Modifier.height(10.dp))
            }

            // Behaviour Switches (Auto-detect & Auto-update OFF by default)
            SectionCard(title = stringResource(R.string.settings_behaviour)) {
                SwitchRow(
                    title = stringResource(R.string.settings_auto_detect),
                    subtitle = stringResource(R.string.settings_auto_detect_desc),
                    checked = state.settings.autoDetectOnStartup,
                    onCheckedChange = vm::setAutoDetect,
                )
                HDivider()
                SwitchRow(
                    title = stringResource(R.string.settings_auto_switch),
                    subtitle = stringResource(R.string.settings_auto_switch_desc),
                    checked = state.settings.autoSwitch,
                    onCheckedChange = vm::setAutoSwitch,
                )
                HDivider()
                SwitchRow(
                    title = stringResource(R.string.settings_notify_only),
                    subtitle = stringResource(R.string.settings_notify_only_desc),
                    checked = state.settings.notifyOnly,
                    onCheckedChange = { vm.setNotifyOnly(it) },
                    enabled = state.settings.autoSwitch,
                )
                HDivider()
                SwitchRow(
                    title = stringResource(R.string.settings_keep_notification),
                    subtitle = stringResource(R.string.settings_keep_notification_desc),
                    checked = state.settings.keepNotification,
                    onCheckedChange = vm::setKeepNotification,
                )
                HDivider()
                Text(
                    text = stringResource(R.string.settings_auto_update_off),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 10.dp),
                )
            }

            // Segmented Favourites Reorder List
            Column(Modifier.fillMaxWidth()) {
                SectionTitle(stringResource(R.string.settings_favorites))
                if (state.favorites.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(R.string.favorites_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        state.favorites.forEachIndexed { index, country ->
                            Surface(
                                shape = segmentedItemShape(index, state.favorites.size),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Flag(country.code, 34.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        country.displayName(appLanguage()),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { vm.moveFavorite(country.code, -1) },
                                        enabled = index > 0,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.KeyboardArrowUp,
                                            contentDescription = stringResource(R.string.move_up),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { vm.moveFavorite(country.code, 1) },
                                        enabled = index < state.favorites.lastIndex,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.KeyboardArrowDown,
                                            contentDescription = stringResource(R.string.move_down),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { vm.toggleFavorite(country) },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.favorite_remove),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent History
            SectionCard(title = stringResource(R.string.settings_history)) {
                if (state.settings.history.isEmpty()) {
                    Text(
                        stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    state.settings.history.take(5).forEachIndexed { index, entry ->
                        if (index > 0) HDivider()
                        Text(
                            listOf(entry.fromTimeZone, entry.toTimeZone, entry.toLocale)
                                .filter { it.isNotBlank() }
                                .joinToString("  →  "),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 10.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    FilledTonalButton(
                        onClick = vm::undoLastSwitch,
                        shape = CircleShape,
                        modifier = Modifier.padding(bottom = 6.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.history_undo))
                    }
                }
            }

            // About
            SectionCard(title = stringResource(R.string.about_title)) {
                Text(
                    stringResource(R.string.about_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp),
                )
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/HWX-Xuan/cham-android"),
                            ),
                        )
                    },
                ) {
                    Text("github.com/HWX-Xuan/cham-android")
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                }
                Text(
                    stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun BackendBlock(state: ChamUiState, vm: AppViewModel) {
    val context = LocalContext.current
    val ready = state.backend != BackendKind.NONE
    val label = when (state.backend) {
        BackendKind.SHIZUKU -> stringResource(R.string.backend_shizuku)
        BackendKind.ROOT -> stringResource(R.string.backend_root)
        BackendKind.NONE -> stringResource(R.string.backend_none)
    }
    val description = when (state.backend) {
        BackendKind.SHIZUKU -> stringResource(R.string.backend_shizuku_ready)
        BackendKind.ROOT -> stringResource(R.string.backend_root_ready)
        BackendKind.NONE -> stringResource(R.string.backend_none_desc)
    }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.backend_title))
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = if (ready) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
            },
            contentColor = if (ready) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onTertiaryContainer
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (ready) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Column {
                        Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(description, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { vm.refreshBackend() },
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.backend_refresh))
                    }
                    if (state.backend != BackendKind.SHIZUKU) {
                        FilledTonalButton(
                            onClick = { vm.requestShizukuPermission() },
                            shape = CircleShape,
                        ) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.backend_grant))
                        }
                    }
                }
                if (state.backend == BackendKind.NONE) {
                    Text(
                        stringResource(R.string.backend_hint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    val shizuku = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
                    if (shizuku != null) {
                        TextButton(onClick = { context.startActivity(shizuku) }) {
                            Text(stringResource(R.string.backend_open_shizuku))
                        }
                    }
                }
            }
        }
    }
}

private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
