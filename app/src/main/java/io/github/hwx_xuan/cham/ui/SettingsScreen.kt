package io.github.hwx_xuan.cham.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.hwx_xuan.cham.BuildConfig
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.core.privileged.BackendKind
import io.github.hwx_xuan.cham.ui.components.Flag
import io.github.hwx_xuan.cham.ui.components.appLanguage
import io.github.hwx_xuan.cham.ui.components.HDivider
import io.github.hwx_xuan.cham.ui.components.SectionCard
import io.github.hwx_xuan.cham.ui.components.SwitchRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(state: ChamUiState, vm: AppViewModel) {
    val context = LocalContext.current

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                navigationIcon = {
                    IconButton(onClick = vm::openHome) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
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
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            SectionCard(title = stringResource(R.string.backend_title)) {
                BackendBlock(state, vm)
            }

            SectionCard(title = stringResource(R.string.settings_appearance)) {
                Text(
                    stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Row(
                    Modifier.padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "system" to R.string.theme_system,
                        "light" to R.string.theme_light,
                        "dark" to R.string.theme_dark,
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = state.settings.themeMode == mode,
                            onClick = { vm.setTheme(mode) },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
            }

            SectionCard(title = stringResource(R.string.settings_app_language)) {
                Text(
                    stringResource(R.string.settings_app_language_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "system" to R.string.app_language_system,
                        "zh" to R.string.app_language_zh,
                        "en" to R.string.app_language_en,
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = state.settings.languageMode == mode,
                            onClick = { vm.setAppLanguageMode(mode) },
                            label = { Text(stringResource(label)) },
                        )
                    }
                }
                TextButton(
                    onClick = {
                        context.startActivity(Intent(android.provider.Settings.ACTION_LOCALE_SETTINGS))
                    },
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    Text(stringResource(R.string.open_language_settings))
                }
            }

            SectionCard(title = stringResource(R.string.settings_shortcuts)) {
                Text(
                    stringResource(R.string.settings_shortcuts_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Row(
                    Modifier.padding(top = 8.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (1..5).forEach { count ->
                        FilterChip(
                            selected = state.settings.tileFavoriteCount == count,
                            onClick = { vm.setTileFavoriteCount(count) },
                            label = { Text(count.toString()) },
                        )
                    }
                }
            }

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
            }

            SectionCard(title = stringResource(R.string.settings_favorites)) {
                if (state.favorites.isEmpty()) {
                    Text(
                        stringResource(R.string.favorites_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )
                }
                state.favorites.forEachIndexed { index, country ->
                    if (index > 0) HDivider()
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Flag(country.code, 32.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            country.displayName(appLanguage()),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { vm.moveFavorite(country.code, -1) },
                            enabled = index > 0,
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.move_up),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = { vm.moveFavorite(country.code, 1) },
                            enabled = index < state.favorites.lastIndex,
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.move_down),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { vm.toggleFavorite(country) }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = stringResource(R.string.favorite_remove),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            SectionCard(title = stringResource(R.string.settings_history)) {
                if (state.settings.history.isEmpty()) {
                    Text(
                        stringResource(R.string.history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 14.dp),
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
                    TextButton(onClick = vm::undoLastSwitch) {
                        Text(stringResource(R.string.history_undo))
                    }
                }
            }

            SectionCard(title = stringResource(R.string.about_title)) {
                Text(
                    stringResource(R.string.about_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
                TextButton(
                    onClick = {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://github.com/HWX_Xuan/cham-android"),
                            ),
                        )
                    },
                ) {
                    Text("github.com/HWX_Xuan/cham-android")
                }
                Text(
                    stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun BackendBlock(state: ChamUiState, vm: AppViewModel) {
    val context = LocalContext.current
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

    Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { vm.refreshBackend() },
            ) { Text(stringResource(R.string.backend_refresh)) }
            if (state.backend != BackendKind.SHIZUKU) {
                TextButton(
                    onClick = { vm.requestShizukuPermission() },
                ) { Text(stringResource(R.string.backend_grant)) }
            }
        }
        if (state.backend == BackendKind.NONE) {
            Text(
                stringResource(R.string.backend_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val shizuku = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
            if (shizuku != null) {
                TextButton(onClick = { context.startActivity(shizuku) }) {
                    Text(stringResource(R.string.backend_open_shizuku))
                }
            }
        }
        HorizontalDivider()
    }
}

private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
