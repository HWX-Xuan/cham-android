package io.github.hwx_xuan.cham.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.core.geo.ConsensusStatus
import io.github.hwx_xuan.cham.core.privileged.BackendKind
import io.github.hwx_xuan.cham.core.settings.CountryProfile
import io.github.hwx_xuan.cham.data.Country
import io.github.hwx_xuan.cham.ui.components.ExpressiveWavyIndicator
import io.github.hwx_xuan.cham.ui.components.Flag
import io.github.hwx_xuan.cham.ui.components.HDivider
import io.github.hwx_xuan.cham.ui.components.Pill
import io.github.hwx_xuan.cham.ui.components.SectionCard
import io.github.hwx_xuan.cham.ui.components.SwitchRow
import io.github.hwx_xuan.cham.ui.components.appLanguage
import io.github.hwx_xuan.cham.ui.components.liveLocalTimeLabel
import io.github.hwx_xuan.cham.ui.components.utcOffsetLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountrySheet(state: ChamUiState, vm: AppViewModel, snackbar: SnackbarHostState) {
    val country = state.selected ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val language = appLanguage()
    val profile = state.settings.profiles[country.code.uppercase()] ?: CountryProfile()

    ModalBottomSheet(
        onDismissRequest = vm::dismissSelection,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CountryHeader(country, language, state, vm)

                // Saved per-country config status + reset action
                if (profile.hasCustomSelection) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.profile_saved_badge),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            TextButton(onClick = vm::resetSelectedCountryProfile) {
                                Icon(
                                    Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.profile_reset))
                            }
                        }
                    }
                }

                // Segmented TimeZone + Language Pickers
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ZonePicker(state, vm)
                    LanguagePicker(state, vm)
                }

                // Primary Expressive Apply Action right above the fold
                ApplyBlock(state, vm, profile)

                // Per-country scope toggles
                ProfileScope(profile, vm)

                // Compact IP Lookup & Manual IP section
                IpSection(state, vm, language)

                if (state.settings.history.isNotEmpty()) {
                    SectionCard(
                        title = stringResource(R.string.settings_history),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Text(
                            text = lastHistoryLine(state),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun CountryHeader(
    country: Country,
    language: String,
    state: ChamUiState,
    vm: AppViewModel,
) {
    val localClock = liveLocalTimeLabel(state.selectedTimeZone)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Flag(country.code, 62.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = country.displayName(language),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    if (country.name.native.isNotBlank()) append(country.name.native)
                    if (isNotEmpty()) append(" · ")
                    append(country.code)
                    if (country.alpha3.isNotBlank()) append(" / ${country.alpha3}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (localClock.isNotBlank()) {
                    Pill(
                        text = localClock,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Pill(text = utcOffsetLabel(state.selectedTimeZone))
                Pill(
                    text = "${stringResource(R.string.timezone_label)} ${country.timeZones.size}",
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        FilledTonalIconButton(
            onClick = { vm.toggleFavorite(country) },
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = if (state.isFavorite) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ),
        ) {
            Icon(
                imageVector = if (state.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = stringResource(
                    if (state.isFavorite) R.string.favorite_remove else R.string.favorite_add,
                ),
                tint = if (state.isFavorite) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZonePicker(state: ChamUiState, vm: AppViewModel) {
    val country = state.selected ?: return
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        TextField(
            value = buildString {
                append(state.selectedTimeZone)
                val offset = utcOffsetLabel(state.selectedTimeZone)
                if (offset.isNotEmpty()) append("  $offset")
            },
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.timezone_label)) },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = shape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            country.timeZones.forEach { zone ->
                val timeStr = liveLocalTimeLabel(zone.id)
                val isSelected = zone.id == state.selectedTimeZone
                DropdownMenuItem(
                    text = {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = buildString {
                                    append(zone.id)
                                    val offset = utcOffsetLabel(zone.id)
                                    if (offset.isNotEmpty()) append("  $offset")
                                },
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            )
                            if (timeStr.isNotBlank()) {
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    onClick = {
                        vm.chooseTimeZone(zone.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguagePicker(state: ChamUiState, vm: AppViewModel) {
    val country = state.selected ?: return
    var expanded by remember { mutableStateOf(false) }
    val chosen = country.languages.firstOrNull { it.tag == state.selectedLanguage }
    val keepSelected = state.selectedLanguage.isBlank()
    val shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        TextField(
            value = chosen?.let {
                val name = it.name.zhHans.ifBlank { it.name.en }
                val suffix = if (it.isOfficial) {
                    stringResource(R.string.language_official)
                } else {
                    stringResource(R.string.language_also)
                }
                "$name · ${it.tag} · $suffix"
            } ?: stringResource(R.string.language_keep),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.language_label)) },
            leadingIcon = {
                Icon(
                    Icons.Rounded.Language,
                    contentDescription = null,
                    tint = if (keepSelected) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
            shape = shape,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.language_keep),
                        fontWeight = if (keepSelected) FontWeight.Bold else FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                trailingIcon = if (keepSelected) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else {
                    null
                },
                onClick = {
                    vm.chooseLanguage("")
                    expanded = false
                },
            )
            country.languages.forEach { language ->
                val isSelected = language.tag == state.selectedLanguage
                DropdownMenuItem(
                    text = {
                        Text(
                            text = buildString {
                                append(language.name.zhHans.ifBlank { language.name.en })
                                append(" · ")
                                append(language.tag)
                                if (language.isOfficial) {
                                    append(" · ")
                                    append(stringResource(R.string.language_official))
                                }
                            },
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    onClick = {
                        vm.chooseLanguage(language.tag)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ApplyBlock(state: ChamUiState, vm: AppViewModel, profile: CountryProfile) {
    val langSummary = if (!profile.switchLanguage || state.selectedLanguage.isBlank()) {
        stringResource(R.string.apply_preview_keep)
    } else {
        state.selectedLanguage
    }
    val zoneSummary = if (profile.switchTimeZone) {
        state.selectedTimeZone.substringAfterLast('/').replace('_', ' ')
    } else {
        "—"
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = vm::applySelection,
            enabled = !state.applying,
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            if (state.applying) {
                Text(
                    text = stringResource(R.string.applying),
                    style = MaterialTheme.typography.titleMedium,
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(R.string.apply),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "$zoneSummary · $langSummary",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                    )
                }
            }
        }
        if (state.applying) {
            ExpressiveWavyIndicator()
        }
        if (state.backend == BackendKind.NONE) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.backend_none_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun ProfileScope(profile: CountryProfile, vm: AppViewModel) {
    SectionCard(title = stringResource(R.string.profile_scope_title)) {
        SwitchRow(
            title = stringResource(R.string.profile_switch_time_zone),
            subtitle = stringResource(R.string.profile_switch_time_zone_desc),
            checked = profile.switchTimeZone,
            onCheckedChange = vm::setProfileSwitchTimeZone,
        )
        HDivider()
        SwitchRow(
            title = stringResource(R.string.profile_switch_language),
            subtitle = stringResource(R.string.profile_switch_language_desc),
            checked = profile.switchLanguage,
            onCheckedChange = vm::setProfileSwitchLanguage,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IpSection(state: ChamUiState, vm: AppViewModel, language: String) {
    var ipText by remember(state.selected?.code) { mutableStateOf("") }

    SectionCard(title = stringResource(R.string.detect_title)) {
        Column(
            Modifier.padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (val detect = state.detect) {
                DetectUi.Idle -> Text(
                    stringResource(R.string.detect_idle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                DetectUi.Loading -> {
                    Text(stringResource(R.string.detecting), style = MaterialTheme.typography.bodyMedium)
                    ExpressiveWavyIndicator()
                }

                DetectUi.Failed -> Text(
                    text = stringResource(R.string.detect_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )

                is DetectUi.Done -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (detect.consensus.status == ConsensusStatus.UNANIMOUS) {
                        val name = state.selected?.displayName(language) ?: detect.consensus.countryCode
                        Text(
                            stringResource(R.string.detect_unanimous, name ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                    } else {
                        Text(
                            stringResource(R.string.detect_conflict, detect.consensus.candidates.size),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            detect.consensus.candidates.take(4).forEach { candidate ->
                                FilterChip(
                                    selected = false,
                                    onClick = { vm.selectCandidate(candidate.countryCode) },
                                    leadingIcon = { Flag(candidate.countryCode, 18.dp) },
                                    label = { Text(candidate.countryCode) },
                                )
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.detect_vpn_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalButton(
                    onClick = { vm.detectLocation() },
                    shape = CircleShape,
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(
                            if (state.detect is DetectUi.Idle) R.string.detect_button else R.string.detect_again,
                        ),
                    )
                }
            }

            TextField(
                value = ipText,
                onValueChange = { ipText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)),
                label = { Text(stringResource(R.string.ip_hint)) },
                placeholder = { Text("203.0.113.7") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                ),
                trailingIcon = {
                    TextButton(onClick = { vm.detectLocation(ipText) }) { Text("IP") }
                },
            )
        }
    }
}

private fun lastHistoryLine(state: ChamUiState): String {
    val entry = state.settings.history.firstOrNull() ?: return ""
    val parts = listOf(entry.fromTimeZone, entry.toTimeZone, entry.toLocale).filter { it.isNotBlank() }
    return parts.joinToString(" → ")
}
