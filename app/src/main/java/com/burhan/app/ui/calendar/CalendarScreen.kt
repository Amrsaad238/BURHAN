package com.burhan.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.burhan.app.R
import com.burhan.app.domain.prayer.DayTimes
import com.burhan.app.domain.prayer.PrayerCalculator
import com.burhan.app.domain.prayer.PrayerLocation
import com.burhan.app.domain.prayer.PrayerType
import com.burhan.app.ui.components.BurhanTopBar
import com.burhan.app.ui.components.LoadingBlock
import com.burhan.app.ui.prayer.PrayerViewModel
import com.burhan.app.ui.theme.BurhanDimens
import com.burhan.app.ui.theme.BurhanTheme
import com.burhan.app.util.TimeFormat
import java.time.LocalDate
import java.time.YearMonth

/** Month view: Gregorian + Hijri dates and all six times for every day, with previous/next month buttons. */
@Composable
fun CalendarScreen(vm: PrayerViewModel, onBack: () -> Unit) {
    val location by vm.location.collectAsStateWithLifecycle()
    val loc = location

    if (loc == null) {
        LoadingBlock()
    } else {
        val month = YearMonth.now()
        val days = remember(loc, month) {
            (1..month.lengthOfMonth()).map { day ->
                PrayerCalculator.compute(month.atDay(day), loc.latitude, loc.longitude)
            }
        }
        val today = LocalDate.now()

        Column(Modifier.fillMaxSize()) {
            BurhanTopBar(stringResource(R.string.calendar_title), onBack = onBack)
            MonthHeader(
                month = month,
                onPrevious = { },
                onNext = { },
                onToday = { },
            )
            val listState = rememberLazyListState()
            LaunchedEffect(Unit) {
                val index = today.dayOfMonth - 1
                listState.scrollToItem(index.coerceIn(0, (days.size - 1).coerceAtLeast(0)))
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(days, key = { it.dateKey }) { day ->
                    DayCard(day = day, isToday = day.dateKey == today.toString())
                }
            }
        }
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(BurhanDimens.MinTouch)) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.calendar_prev_month),
                    modifier = Modifier.size(32.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = TimeFormat.gregorianMonth(month),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                val hijriRange = TimeFormat.hijriRange(month)
                if (hijriRange.isNotEmpty()) {
                    Text(
                        text = hijriRange,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(BurhanDimens.MinTouch)) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.calendar_next_month),
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        if (month != YearMonth.now()) {
            TextButton(onClick = onToday, modifier = Modifier.heightIn(min = BurhanDimens.MinTouch)) {
                Text(stringResource(R.string.calendar_go_current), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun DayCard(day: DayTimes, isToday: Boolean) {
    val colors = MaterialTheme.colorScheme
    val date = LocalDate.parse(day.dateKey)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (isToday) colors.primaryContainer else colors.surface,
        border = BorderStroke(
            width = if (isToday) 2.dp else 1.dp,
            color = if (isToday) colors.primary else BurhanTheme.colors.cardBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isToday) colors.primary else colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isToday) colors.onPrimary else colors.primary,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        text = TimeFormat.weekday(date) + if (isToday) " · " + stringResource(R.string.calendar_today) else "",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                    )
                    Text(
                        text = TimeFormat.hijri(date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            PrayerType.entries.chunked(3).forEach { rowTypes ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowTypes.forEach { type ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(type.labelRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primary,
                                maxLines = 1,
                            )
                            Text(
                                text = TimeFormat.clock(day.timeOf(type)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
