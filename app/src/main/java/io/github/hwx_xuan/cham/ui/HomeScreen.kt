package io.github.hwx_xuan.cham.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.content.Context
import android.content.Intent
import android.provider.Settings
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.core.geo.ConsensusStatus
import io.github.hwx_xuan.cham.data.Country
import io.github.hwx_xuan.cham.ui.components.BrandMark
import io.github.hwx_xuan.cham.ui.components.Flag
import io.github.hwx_xuan.cham.ui.components.appLanguage
import io.github.hwx_xuan.cham.ui.components.SectionCard
import io.github.hwx_xuan.cham.ui.components.utcOffsetLabel

@Composable
fun HomeScreen(state: ChamUiState, vm: AppViewModel) {
    val language = appLanguage()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(key = "header") {
            Header(state, vm)
        }

        item(key = "search") {
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { vm.onQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
        }

        item(key = "filters") {
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = state.showFavorites,
                    onClick = { vm.showFavorites(true) },
                    label = { Text(stringResource(R.string.filter_favorites)) },
                    colors = FilterChipDefaults.filterChipColors(),
                )
                Spacer(Modifier.width(8.dp))
                FilterChip(
                    selected = !state.showFavorites,
                    onClick = { vm.showFavorites(false) },
                    label = { Text(stringResource(R.string.filter_all)) },
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = state.results.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item(key = "detect") {
            DetectCard(state, vm, language)
        }

        if (state.results.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(
                        if (state.showFavorites) R.string.favorites_empty else R.string.search_empty,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 36.dp),
                )
            }
        }

        items(state.results, key = { it.code }) { country ->
            CountryRow(
                country = country,
                language = language,
                favorite = state.settings.favorites.contains(country.code.uppercase()),
                selected = state.selected?.code == country.code,
                reorderable = state.showFavorites && state.query.isBlank(),
                canMoveUp = state.favorites.indexOfFirst { it.code == country.code } > 0,
                canMoveDown = state.favorites.indexOfFirst { it.code == country.code } in
                    0 until state.favorites.lastIndex,
                onClick = { vm.select(country) },
                onLongClick = { vm.toggleFavorite(country) },
                onMoveUp = { vm.moveFavorite(country.code, -1) },
                onMoveDown = { vm.moveFavorite(country.code, 1) },
            )
        }
    }
}

@Composable
private fun Header(state: ChamUiState, vm: AppViewModel) {
    val context = LocalContext.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandMark(48.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Cham", style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { vm.detectLocation() }) {
                Icon(Icons.Outlined.MyLocation, contentDescription = stringResource(R.string.detect_button))
            }
            IconButton(onClick = { openSystemLanguageSettings(context) }) {
                Icon(
                    Icons.Outlined.Translate,
                    contentDescription = stringResource(R.string.open_language_settings),
                )
            }
            IconButton(onClick = vm::openSettings) {
                Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title))
            }
        }

        Spacer(Modifier.height(14.dp))
        if (state.currentTimeZone != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
            ) {
                Text(
                    text = stringResource(
                        R.string.current_state,
                        state.currentTimeZone.orEmpty(),
                        state.currentLocale ?: "—",
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun DetectCard(state: ChamUiState, vm: AppViewModel, language: String) {
    val detect = state.detect
    if (detect is DetectUi.Idle) return

    Spacer(Modifier.height(12.dp))
    SectionCard(title = stringResource(R.string.detect_title)) {
        Column(Modifier.padding(vertical = 12.dp)) {
            when (detect) {
                DetectUi.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.detecting), style = MaterialTheme.typography.bodyMedium)
                }

                DetectUi.Failed -> Text(
                    stringResource(R.string.detect_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )

                is DetectUi.Done -> {
                    val consensus = detect.consensus
                    if (consensus.status == ConsensusStatus.UNANIMOUS) {
                        val name = state.selected?.displayName(language)
                            ?: consensus.countryCode
                            ?: ""
                        Text(
                            stringResource(R.string.detect_unanimous, name),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        Text(
                            stringResource(R.string.detect_conflict, consensus.candidates.size),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            consensus.candidates.take(4).forEach { candidate ->
                                val country = state.results.firstOrNull {
                                    it.code == candidate.countryCode
                                }
                                FilterChip(
                                    selected = state.selected?.code == candidate.countryCode,
                                    onClick = {
                                        country?.let(vm::select)
                                    },
                                    label = { Text(country?.displayName(language) ?: candidate.countryCode) },
                                )
                            }
                        }
                    }
                }

                DetectUi.Idle -> Unit
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CountryRow(
    country: Country,
    language: String,
    favorite: Boolean,
    selected: Boolean,
    reorderable: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            Color.Transparent
        },
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Flag(country.code, 42.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = country.displayName(language),
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        if (country.name.native.isNotBlank()) append(country.name.native)
                        if (isNotEmpty()) append(" · ")
                        append(country.code)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = utcOffsetLabel(country.defaultTimeZone),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (favorite) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Default.Star,
                    contentDescription = stringResource(R.string.favorite_remove),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (reorderable) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.move_up),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(34.dp)) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.move_down),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(2.dp))
            }
        }
    }
}

private fun openSystemLanguageSettings(context: Context) {
    // Some Chinese ROMs do not resolve ACTION_LOCALE_SETTINGS, so try the
    // vendor-specific and generic settings entry points before giving up.
    val candidates = listOf(
        Intent(Settings.ACTION_LOCALE_SETTINGS),
        Intent("android.settings.LANGUAGE_SETTINGS"),
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (context.packageManager.resolveActivity(intent, 0) == null) continue
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
}
