package com.burhan.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import android.content.Intent
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.burhan.app.MainActivity
import com.burhan.app.R
import com.burhan.app.ui.theme.BurhanPalette
import kotlinx.coroutines.CancellationException

/** Home-screen widget: next prayer + today's five prayers. Always dark (navy + gold), independent of the app theme. */
class PrayerWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = try {
            WidgetDataLoader.load(context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        val title = context.getString(R.string.home_next_prayer)
        val tomorrowFormat = context.getString(R.string.home_tomorrow_format, "%s")
        val errorText = context.getString(R.string.widget_error)
        provideContent {
            WidgetContent(context, data, title, tomorrowFormat, errorText)
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        data: WidgetData?,
        title: String,
        tomorrowFormat: String,
        errorText: String,
    ) {
        val gold = BurhanPalette.Gold
        val ivory = BurhanPalette.IvoryText
        val muted = BurhanPalette.IvoryMuted

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(BurhanPalette.NavyDeep)
                .cornerRadius(20.dp)
                .padding(12.dp)
                .clickable(actionStartActivity(intent = Intent(context, MainActivity::class.java))),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (data == null) {
                Text(text = errorText, style = textStyle(ivory, 16, bold = true))
            } else {
                Text(text = title, style = textStyle(gold, 14))
                val name = if (data.isTomorrow) tomorrowFormat.replace("%s", data.nextLabel) else data.nextLabel
                Text(text = name, style = textStyle(ivory, 26, bold = true))
                Text(text = data.nextTime, style = textStyle(gold, 18, bold = true))
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    data.today.forEach { (label, time) ->
                        Column(
                            modifier = GlanceModifier.defaultWeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(text = label, style = textStyle(muted, 12))
                            Text(text = time, style = textStyle(ivory, 13, bold = true))
                        }
                    }
                }
                Text(text = data.placeName, style = textStyle(muted, 12))
            }
        }
    }

    private fun textStyle(color: Color, sizeSp: Int, bold: Boolean = false) = TextStyle(
        color = ColorProvider(color),
        fontSize = sizeSp.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    )
}
