package io.github.hwx_xuan.cham.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.hwx_xuan.cham.R
import io.github.hwx_xuan.cham.core.geo.ConsensusStatus
import io.github.hwx_xuan.cham.data.Country
import io.github.hwx_xuan.cham.ui.components.Flag
import io.github.hwx_xuan.cham.ui.components.appLanguage
import io.github.hwx_xuan.cham.ui.components.HDivider
import io.github.hwx_xuan.cham.ui.components.Pill
import io.github.hwx_xuan.cham.ui.components.SectionCard
import io.github.hwx_xuan.cham.ui.components.SwitchRow
import io.github.hwx_xuan.cham.ui.components.utcOffsetLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CountrySheet(state: ChamUiState, vm: AppViewModel, snackbar: SnackbarHostState) {
    val country = state.selected ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val language = appLanguage()

    ModalBottomSheet(
        onDismissRequest = vm::dismissSelection,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CountryHeader(country, language, state, vm)

                IpSection(state, vm, language)

                ZonePicker(state, vm)
                LanguagePicker(state, vm)
                ProfileScope(state, vm, country)

                ApplyRow(state, vm, country)

                if (state.settings.history.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_history),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = lastHistoryLine(state),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // The sheet lives in its own window, so the scaffold's snackbar host
            // would be hidden behind it; host a second one here.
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        Flag(country.code, 60.dp)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(country.displayName(language), style = MaterialTheme.typography.headlineSmall)
            Text(
                buildString {
                    if (country.name.native.isNotBlank()) append(country.name.native)
                    if (isNotEmpty()) append(" · ")
                    append(country.code)
                    if (country.alpha3.isNotBlank()) append(" / ${country.alpha3}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(
                    stringResource(
                        R.string.timezone_label,
                    ) + " ${country.timeZones.size}",
                )
                Pill(utcOffsetLabel(country.defaultTimeZone))
            }
        }
        IconButton(onClick = { vm.toggleFavorite(country) }) {
            Icon(
                imageVector = if (state.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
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

@Composable
private fun IpSection(state: ChamUiState, vm: AppViewModel, language: String) {
    var ipText by remember(state.selected?.code) { mutableStateOf("") }

    SectionCard(title = stringResource(R.string.detect_title)) {
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (val detect = state.detect) {
                DetectUi.Idle -> Text(
                    stringResource(R.string.detect_idle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                DetectUi.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.detecting), style = MaterialTheme.typography.bodyMedium)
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
                        )
                    } else {
                        Text(
                            stringResource(R.string.detect_conflict, detect.consensus.candidates.size),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            detect.consensus.candidates.take(4).forEach { candidate ->
                                FilterChip(
                                    selected = false,
                                    onClick = { vm.selectCandidate(candidate.countryCode) },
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
                FilledTonalButton(onClick = { vm.detectLocation() }) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(
                            if (state.detect is DetectUi.Idle) R.string.detect_button else R.string.detect_again,
                        ),
                    )
                }
            }

            OutlinedTextField(
                value = ipText,
                onValueChange = { ipText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.ip_hint)) },
                placeholder = { Text("203.0.113.7") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done,
                ),
                trailingIcon = {
                    androidx.compose.material3.TextButton(
                        onClick = { vm.detectLocation(ipText) },
                    ) { Text("IP") }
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

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = buildString {
                append(state.selectedTimeZone)
                val offset = utcOffsetLabel(state.selectedTimeZone)
                if (offset.isNotEmpty()) append("  $offset")
            },
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.timezone_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            shape = RoundedCornerShape(14.dp),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            country.timeZones.forEach { zone ->
                DropdownMenuItem(
                    text = {
                        Text(
                            buildString {
                                append(zone.id)
                                val offset = utcOffsetLabel(zone.id)
                                if (offset.isNotEmpty()) append("  $offset")
                            },
                        )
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

    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = chosen?.let {
                val name = it.name.zhHans.ifBlank { it.name.en }
                val suffix = if (it.isOfficial) {
                    stringResource(R.string.language_official)
                } else {
                    stringResource(R.string.language_also)
                }
                "$name  ·  ${it.tag}  ·  $suffix"
            } ?: stringResource(R.string.language_keep),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.language_label)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            shape = RoundedCornerShape(14.dp),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.language_keep)) },
                onClick = {
                    vm.chooseLanguage("")
                    expanded = false
                },
            )
            country.languages.forEach { language ->
                DropdownMenuItem(
                    text = {
                        Text(
                            buildString {
                                append(language.name.zhHans.ifBlank { language.name.en })
                                append("  ·  ")
                                append(language.tag)
                                if (language.isOfficial) {
                                    append("  ·  ")
                                    append(stringResource(R.string.language_official))
                                }
                            },
                        )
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
private fun ProfileScope(state: ChamUiState, vm: AppViewModel, country: Country) {
    val profile = state.settings.profiles[country.code.uppercase()]
        ?: io.github.hwx_xuan.cham.core.settings.CountryProfile()
    SectionCard(title = stringResource(R.string.profile_scope_title)) {
        Column(Modifier.padding(vertical = 4.dp)) {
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
}

@Composable
private fun ApplyRow(state: ChamUiState, vm: AppViewModel, country: Country) {
    Button(
        onClick = vm::applySelection,
        enabled = !state.applying,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        if (state.applying) {
            CircularProgressIndicator(
                Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.applying))
        } else {
            Text(stringResource(R.string.apply))
        }
    }
    if (state.backend == io.github.hwx_xuan.cham.core.privileged.BackendKind.NONE) {
        HDivider()
        Text(
            stringResource(R.string.backend_none_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun lastHistoryLine(state: ChamUiState): String {
    val entry = state.settings.history.firstOrNull() ?: return ""
    val parts = listOf(entry.fromTimeZone, entry.toTimeZone, entry.toLocale).filter { it.isNotBlank() }
    return parts.joinToString(" → ")
}
