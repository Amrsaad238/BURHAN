package com.burhan.app.ui.prayer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.burhan.app.R
import com.burhan.app.domain.prayer.DayTimes
import com.burhan.app.domain.prayer.PrayerType
import com.burhan.app.ui.components.BurhanMessage
import com.burhan.app.ui.components.BurhanSecondaryButton
import com.burhan.app.ui.components.MessageType
import com.burhan.app.ui.theme.BurhanTheme
import com.burhan.app.util.TimeFormat
import kotlinx.coroutines.delay

/** Current time, refreshed every [intervalMs]. Keep it in small composables so little recomposes. */
@Composable
fun rememberNowMillis(intervalMs: Long = 1_000L): State<Long> =
    produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(intervalMs)
            value = System.currentTimeMillis()
        }
    }

/** The six times of a day as a 3 x 2 grid; [highlight] marks the next prayer. */
@Composable
fun PrayerGrid(day: DayTimes, highlight: PrayerType?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PrayerType.entries.chunked(3).forEach { rowTypes ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowTypes.forEach { type ->
                    PrayerTimeTile(
                        name = stringResource(type.labelRes),
                        time = TimeFormat.clock(day.timeOf(type)),
                        highlighted = type == highlight,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerTimeTile(name: String, time: String, highlighted: Boolean, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = if (highlighted) colors.primaryContainer else colors.surface,
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.dp,
            color = if (highlighted) colors.primary else BurhanTheme.colors.cardBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = if (highlighted) colors.onPrimaryContainer else colors.primary,
                maxLines = 1,
            )
            Text(
                text = time,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

/** Explains why a fixed city is used instead of the phone location. Shows nothing when everything is fine. */
@Composable
fun LocationStatusMessage(
    status: LocationStatus,
    fallbackCityName: String,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (status) {
        LocationStatus.Idle -> Unit
        LocationStatus.Locating ->
            BurhanMessage(stringResource(R.string.prayer_status_locating), MessageType.Info, modifier)
        LocationStatus.Denied -> Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BurhanMessage(stringResource(R.string.prayer_status_denied, fallbackCityName), MessageType.Info)
            BurhanSecondaryButton(stringResource(R.string.prayer_open_app_settings), onOpenSettings)
        }
        LocationStatus.Unavailable -> Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            BurhanMessage(stringResource(R.string.prayer_status_unavailable, fallbackCityName), MessageType.Info)
            BurhanSecondaryButton(stringResource(R.string.prayer_retry_location), onRetry)
        }
    }
}

fun openAppSettings(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
