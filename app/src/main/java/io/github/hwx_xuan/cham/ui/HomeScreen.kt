package io.github.hwx_xuan.cham.ui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.core.geo.ConsensusStatus
import io.github.hwx_xuan.cham.core.privileged.BackendKind
import io.github.hwx_xuan.cham.core.settings.CountryProfile
import io.github.hwx_xuan.cham.data.Country
import io.github.hwx_xuan.cham.ui.components.BrandMark
import io.github.hwx_xuan.cham.ui.components.ExpressiveConnectedGroup
import io.github.hwx_xuan.cham.ui.components.ExpressiveWavyIndicator
import io.github.hwx_xuan.cham.ui.components.Flag
import io.github.hwx_xuan.cham.ui.components.Pill
import io.github.hwx_xuan.cham.ui.components.SectionCard
import io.github.hwx_xuan.cham.ui.components.appLanguage
import io.github.hwx_xuan.cham.ui.components.liveLocalTimeLabel
import io.github.hwx_xuan.cham.ui.components.openSystemLanguageSettings
import io.github.hwx_xuan.cham.ui.components.segmentedItemShape
import io.github.hwx_xuan.cham.ui.components.utcOffsetLabel
import java.time.Instant
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(state: ChamUiState, vm: AppViewModel) {
    val language = appLanguage()
    val context = LocalContext.current
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Instant.now()
            delay(15_000L)
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            item(key = "header") {
                ExpressiveHeader(vm, context)
            }

            item(key = "hero") {
                Spacer(Modifier.height(10.dp))
                LiveStatusHeroCard(state, vm, context, now)
            }

            item(key = "search") {
                Spacer(Modifier.height(10.dp))
                ExpressiveSearchBar(
                    query = state.query,
                    onQueryChange = vm::onQueryChange,
                )
            }

            item(key = "filters") {
                Spacer(Modifier.height(8.dp))
                val favLabel = if (state.favorites.isNotEmpty()) {
                    "${stringResource(R.string.filter_favorites)} · ${state.favorites.size}"
                } else {
                    stringResource(R.string.filter_favorites)
                }
                val allLabel = stringResource(R.string.filter_all)
                ExpressiveConnectedGroup(
                    options = listOf(true to favLabel, false to allLabel),
                    selected = state.showFavorites,
                    onSelect = vm::showFavorites,
                )
                Spacer(Modifier.height(6.dp))
            }

            item(key = "detect") {
                AnimatedVisibility(
                    visible = state.detect !is DetectUi.Idle,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically(),
                ) {
                    Column {
                        DetectCard(state, vm, language)
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            if (state.results.isEmpty()) {
                item(key = "empty") {
                    EmptyStateCard(
                        isFavorites = state.showFavorites,
                        onBrowseAll = { vm.showFavorites(false) },
                    )
                }
            }

            itemsIndexed(state.results, key = { _, c -> c.code }) { index, country ->
                val upperCode = country.code.uppercase()
                val profile = state.settings.profiles[upperCode]
                CountrySegmentedRow(
                    country = country,
                    index = index,
                    totalCount = state.results.size,
                    language = language,
                    favorite = state.settings.favorites.contains(upperCode),
                    selected = state.selected?.code == country.code,
                    profile = profile,
                    reorderable = state.showFavorites && state.query.isBlank(),
                    canMoveUp = state.favorites.indexOfFirst { it.code == country.code } > 0,
                    canMoveDown = state.favorites.indexOfFirst { it.code == country.code } in
                        0 until state.favorites.lastIndex,
                    onClick = { vm.select(country) },
                    onLongClick = { vm.toggleFavorite(country) },
                    onToggleFavorite = { vm.toggleFavorite(country) },
                    onMoveUp = { vm.moveFavorite(country.code, -1) },
                    onMoveDown = { vm.moveFavorite(country.code, 1) },
                )
            }
        }

        // Expressive Squircle FAB for one-tap IP location detection
        FloatingActionButton(
            onClick = { vm.detectLocation() },
            shape = RoundedCornerShape(20.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MyLocation,
                contentDescription = stringResource(R.string.detect_button),
            )
        }
    }
}

@Composable
private fun ExpressiveHeader(vm: AppViewModel, context: Context) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BrandMark(48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "Cham",
                style = MaterialTheme.typography.headlineMedium,
                maxLines = 1,
            )
            Text(
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalIconButton(
            onClick = { openSystemLanguageSettings(context) },
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Icon(
                Icons.Rounded.Translate,
                contentDescription = stringResource(R.string.open_language_settings),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(6.dp))
        FilledTonalIconButton(
            onClick = vm::openSettings,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Icon(
                Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.settings_title),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveStatusHeroCard(
    state: ChamUiState,
    vm: AppViewModel,
    context: Context,
    now: Instant,
) {
    val zoneId = state.currentTimeZone.orEmpty()
    val liveClock = liveLocalTimeLabel(zoneId, now).ifBlank { "--:--" }
    val utc = utcOffsetLabel(zoneId)
    val isReady = state.backend != BackendKind.NONE

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = liveClock,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append(zoneId.ifBlank { "—" })
                            if (utc.isNotBlank()) append("  ·  $utc")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Tappable Backend Permission Status Pill
                Surface(
                    shape = CircleShape,
                    color = if (isReady) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                    contentColor = if (isReady) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = vm::openSettings),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = when (state.backend) {
                                BackendKind.SHIZUKU -> stringResource(R.string.hero_ready_shizuku)
                                BackendKind.ROOT -> stringResource(R.string.hero_ready_root)
                                BackendKind.NONE -> stringResource(R.string.hero_needs_setup)
                            },
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }

            // Locale + Saved Preference Pills + Quick Actions (uniform centerline alignment)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Text(
                        text = state.currentLocale ?: "—",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
                if (state.settings.lastKeepLanguage) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    ) {
                        Text(
                            text = stringResource(R.string.profile_keep_lang_badge),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
                if (state.settings.lastSwitch != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = vm::undoLastSwitch),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.hero_undo),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { openSystemLanguageSettings(context) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.hero_system_lang),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveSearchBar(query: String, onQueryChange: (String) -> Unit) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp)),
        placeholder = {
            Text(
                text = stringResource(R.string.search_hint),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        leadingIcon = {
            Icon(
                Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetectCard(state: ChamUiState, vm: AppViewModel, language: String) {
    val detect = state.detect
    if (detect is DetectUi.Idle) return

    SectionCard(
        title = stringResource(R.string.detect_title),
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
    ) {
        Column(
            Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (detect) {
                DetectUi.Loading -> {
                    Text(
                        stringResource(R.string.detecting),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    ExpressiveWavyIndicator()
                }

                DetectUi.Failed -> Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        stringResource(R.string.detect_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = vm::clearDetect, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                    }
                }

                is DetectUi.Done -> {
                    val consensus = detect.consensus
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (consensus.status == ConsensusStatus.UNANIMOUS) {
                                val name = state.selected?.displayName(language)
                                    ?: consensus.countryCode
                                    ?: ""
                                stringResource(R.string.detect_unanimous, name)
                            } else {
                                stringResource(R.string.detect_conflict, consensus.candidates.size)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = vm::clearDetect, modifier = Modifier.size(30.dp)) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.close),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (consensus.status != ConsensusStatus.UNANIMOUS) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            consensus.candidates.take(4).forEach { candidate ->
                                FilterChip(
                                    selected = state.selected?.code == candidate.countryCode,
                                    onClick = { vm.selectCandidate(candidate.countryCode) },
                                    leadingIcon = { Flag(candidate.countryCode, 18.dp) },
                                    label = { Text(candidate.countryCode) },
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

@Composable
private fun EmptyStateCard(isFavorites: Boolean, onBrowseAll: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Text(
                text = stringResource(
                    if (isFavorites) R.string.favorites_empty else R.string.search_empty,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isFavorites) {
                FilledTonalButton(
                    onClick = onBrowseAll,
                    shape = CircleShape,
                ) {
                    Text(stringResource(R.string.filter_all))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CountrySegmentedRow(
    country: Country,
    index: Int,
    totalCount: Int,
    language: String,
    favorite: Boolean,
    selected: Boolean,
    profile: CountryProfile?,
    reorderable: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val shape = segmentedItemShape(index = index, count = totalCount, selected = selected)
    val bgColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(220),
        label = "rowBg",
    )
    val effectiveZone = profile?.timeZoneId?.takeIf { it.isNotBlank() } ?: country.defaultTimeZone
    val keepsLang = profile != null && (profile.languageTag == "" || !profile.switchLanguage)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = shape,
        color = bgColor,
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Flag(country.code, 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = country.displayName(language),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (keepsLang) {
                        Pill(
                            text = stringResource(R.string.profile_keep_lang_badge),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    } else if (profile?.hasCustomSelection == true) {
                        Pill(
                            text = stringResource(R.string.profile_saved_badge),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        if (country.name.native.isNotBlank()) append(country.name.native)
                        if (isNotEmpty()) append(" · ")
                        append(country.code)
                        val city = effectiveZone.substringAfterLast('/').replace('_', ' ')
                        if (city.isNotBlank() && profile?.timeZoneId != null) {
                            append(" · ")
                            append(city)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Pill(
                text = utcOffsetLabel(effectiveZone),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (reorderable) {
                IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.move_up),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.move_down),
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else {
                IconButton(onClick = onToggleFavorite, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (favorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = stringResource(
                            if (favorite) R.string.favorite_remove else R.string.favorite_add,
                        ),
                        tint = if (favorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
