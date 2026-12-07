package com.burhan.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burhan.app.R
import com.burhan.app.domain.prayer.NextPrayer
import com.burhan.app.domain.prayer.NextPrayerFinder
import com.burhan.app.domain.prayer.PrayerCities
import com.burhan.app.ui.components.BurhanCard
import com.burhan.app.ui.components.BurhanMessage
import com.burhan.app.ui.components.BurhanSecondaryButton
import com.burhan.app.ui.components.BurhanTopBar
import com.burhan.app.ui.components.LoadingBlock
import com.burhan.app.ui.components.MessageType
import com.burhan.app.ui.components.SectionTitle
import com.burhan.app.ui.prayer.LocationStatusMessage
import com.burhan.app.ui.prayer.PrayerGrid
import com.burhan.app.ui.prayer.PrayerViewModel
import com.burhan.app.ui.prayer.TimesUiState
import com.burhan.app.ui.prayer.openAppSettings
import com.burhan.app.ui.prayer.rememberNowMillis
import com.burhan.app.util.TimeFormat
import java.time.LocalDate

@Composable
fun HomeScreen(vm: PrayerViewModel, onOpenCalendar: () -> Unit) {
    val state by vm.times.collectAsStateWithLifecycle()
    val status by vm.locationStatus.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val now by rememberNowMillis()
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        BurhanTopBar(stringResource(R.string.tab_home))
        when (val current = state) {
            TimesUiState.Loading -> LoadingBlock()
            is TimesUiState.Ready -> {
                val date = LocalDate.parse(current.today.dateKey)
                val next = NextPrayerFinder.find(current.today, current.tomorrow, now)
                val place = if (current.location.isDevice) {
                    stringResource(R.string.location_current)
                } else {
                    current.location.name
                }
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
                        fallbackCityName = PrayerCities.byId(prefs?.cityId).name,
                        onRetry = vm::refreshDeviceLocation,
                        onOpenSettings = { openAppSettings(context) },
                    )

                    if (next != null) {
                        NextPrayerCard(next = next, nowMillis = now)
                    } else {
                        BurhanMessage(stringResource(R.string.prayer_updating), MessageType.Info)
                    }

                    SectionTitle(stringResource(R.string.home_today_times))
                    PrayerGrid(
                        day = current.today,
                        highlight = next?.takeIf { !it.isTomorrow }?.type,
                    )

                    Spacer(Modifier.height(4.dp))
                    BurhanSecondaryButton(
                        text = stringResource(R.string.prayer_open_calendar),
                        onClick = onOpenCalendar,
                        icon = Icons.Filled.CalendarMonth,
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun NextPrayerCard(next: NextPrayer, nowMillis: Long) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = colors.primaryContainer,
        border = BorderStroke(1.5.dp, colors.primary),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.home_next_prayer),
                style = MaterialTheme.typography.titleMedium,
                color = colors.primary,
            )
            val name = stringResource(next.type.labelRes)
            Text(
                text = if (next.isTomorrow) stringResource(R.string.home_tomorrow_format, name) else name,
                style = MaterialTheme.typography.headlineLarge,
                color = colors.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
            Text(
                text = TimeFormat.clock(next.timeMillis),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_remaining),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = TimeFormat.countdown(next.timeMillis - nowMillis),
                style = MaterialTheme.typography.displayLarge,
                color = colors.onPrimaryContainer,
                maxLines = 1,
            )
        }
    }
}
