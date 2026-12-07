package com.burhan.app.ui.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burhan.app.R
import com.burhan.app.domain.prayer.NextPrayerFinder
import com.burhan.app.domain.prayer.PrayerCities
import com.burhan.app.domain.prayer.PrayerType
import com.burhan.app.ui.components.BurhanCard
import com.burhan.app.ui.components.BurhanSecondaryButton
import com.burhan.app.ui.components.BurhanTopBar
import com.burhan.app.ui.components.LoadingBlock
import com.burhan.app.ui.components.SectionTitle
import com.burhan.app.ui.theme.BurhanDimens
import com.burhan.app.util.TimeFormat
import java.time.LocalDate

/** Today's times (list), plus the real prayer settings: city, automatic location, calculation method. */
@Composable
fun PrayerTimesScreen(
    vm: PrayerViewModel,
    onOpenCalendar: () -> Unit,
    onRequestLocationPermission: () -> Unit,
) {
    val state by vm.times.collectAsStateWithLifecycle()
    val status by vm.locationStatus.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val now by rememberNowMillis()
    val context = LocalContext.current
    var showCityDialog by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        BurhanTopBar(stringResource(R.string.prayer_times_title))
        val current = state
        val currentPrefs = prefs
        if (current !is TimesUiState.Ready || currentPrefs == null) {
            LoadingBlock()
        } else {
            val next = NextPrayerFinder.find(current.today, current.tomorrow, now)
            val highlight = next?.takeIf { !it.isTomorrow }?.type
            val date = LocalDate.parse(current.today.dateKey)
            val place = if (current.location.isDevice) {
                stringResource(R.string.location_current)
            } else {
                current.location.name
            }
            val chosenCity = PrayerCities.byId(currentPrefs.cityId)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BurhanCard {
                    Text(TimeFormat.gregorian(date), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = TimeFormat.hijri(date),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.location_label, place),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                LocationStatusMessage(
                    status = status,
                    fallbackCityName = chosenCity.name,
                    onRetry = vm::refreshDeviceLocation,
                    onOpenSettings = { openAppSettings(context) },
                )

                BurhanCard {
                    PrayerType.entries.forEach { type ->
                        PrayerRow(
                            name = stringResource(type.labelRes),
                            time = TimeFormat.clock(current.today.timeOf(type)),
                            isNext = type == highlight,
                        )
                    }
                }

                BurhanSecondaryButton(
                    text = stringResource(R.string.prayer_open_calendar),
                    onClick = onOpenCalendar,
                    icon = Icons.Filled.CalendarMonth,
                )

                SectionTitle(stringResource(R.string.prayer_settings_section))
                BurhanCard {
                    Text(stringResource(R.string.prayer_calc_method), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = stringResource(R.string.prayer_calc_method_value),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                BurhanCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.prayer_auto_location),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(
                                    if (currentPrefs.autoLocation) R.string.prayer_auto_location_on
                                    else R.string.prayer_auto_location_off,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = currentPrefs.autoLocation,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    vm.setAutoLocation(false)
                                } else if (vm.hasLocationPermission()) {
                                    vm.setAutoLocation(true)
                                } else {
                                    onRequestLocationPermission()
                                }
                            },
                        )
                    }
                }

                BurhanCard {
                    Text(stringResource(R.string.prayer_city), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = chosenCity.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (currentPrefs.autoLocation) {
                        Text(
                            text = stringResource(R.string.prayer_city_fallback_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BurhanSecondaryButton(
                        text = stringResource(R.string.prayer_city_choose),
                        onClick = { showCityDialog = true },
                    )
                }
                Spacer(Modifier.height(16.dp))
            }

            if (showCityDialog) {
                CityPickerDialog(
                    selectedId = chosenCity.id,
                    onSelect = { id ->
                        vm.selectCity(id)
                        showCityDialog = false
                    },
                    onDismiss = { showCityDialog = false },
                )
            }
        }
    }
}

@Composable
private fun PrayerRow(name: String, time: String, isNext: Boolean) {
    val color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = if (isNext) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = color,
            modifier = Modifier.weight(1f),
        )
        if (isNext) {
            Text(
                text = stringResource(R.string.prayer_next_badge),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = time,
            style = if (isNext) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = color,
        )
    }
}

@Composable
private fun CityPickerDialog(selectedId: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.prayer_city_dialog_title), style = MaterialTheme.typography.titleLarge) },
        text = {
            LazyColumn(Modifier.heightIn(max = 380.dp)) {
                items(PrayerCities.all, key = { it.id }) { city ->
                    val selected = city.id == selectedId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BurhanDimens.MinTouch)
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(city.id) })
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(city.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = BurhanDimens.MinTouch)) {
                Text(stringResource(R.string.cancel), style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}
