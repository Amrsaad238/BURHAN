package com.burhan.app.notifications

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.burhan.app.R
import com.burhan.app.domain.prayer.Prayer
import com.burhan.app.domain.prayer.PrayerTimeScheduler

class PrayerNotificationManager(context: Context) {

    private val ctx = context.applicationContext
    private val nm = NotificationManagerCompat.from(ctx)

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val system = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        system.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDER, "تذكيرات الصلاة", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "تذكير قبل الصلاة وعند الإقامة"
            }
        )
        system.createNotificationChannel(
            NotificationChannel(CHANNEL_ADHAN_ALERT, "تنبيه الأذان (إشعار واهتزاز)", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "إشعار وقت الأذان لما الصوت مش شغال"
                enableVibration(true)
                vibrationPattern = VIBRATION
            }
        )
        system.createNotificationChannel(
            NotificationChannel(CHANNEL_PLAYBACK, "تشغيل الأذان", NotificationManager.IMPORTANCE_LOW).apply {
                description = "إشعار أثناء تشغيل صوت الأذان"
                setSound(null, null)
            }
        )
    }

    private fun openAppIntent(): PendingIntent? {
        val launch = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName) ?: return null
        launch.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            ctx, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun base(channel: String, title: String, text: String): NotificationCompat.Builder =
        NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notification_prayer)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)

    @SuppressLint("MissingPermission")
    private fun post(id: Int, builder: NotificationCompat.Builder) {
        if (!nm.areNotificationsEnabled()) return
        try {
            nm.notify(id, builder.build())
        } catch (_: SecurityException) {
        }
    }

    private fun id(prayer: Prayer, type: String) =
        NOTIFICATION_BASE + prayer.ordinal * 10 + PrayerTimeScheduler.typeIndex(type)

    fun showPreAdhan(prayer: Prayer, minutes: Int) {
        post(
            id(prayer, PrayerTimeScheduler.TYPE_PRE),
            base(CHANNEL_REMINDER, "اقتربت صلاة ${prayer.arabicName}", "باقي $minutes دقيقة على أذان ${prayer.arabicName}")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        )
    }

    /** إشعار بسيط وقت الصلاة (من غير أذان). */
    fun showPrayerTime(prayer: Prayer) {
        post(
            id(prayer, PrayerTimeScheduler.TYPE_ADHAN),
            base(CHANNEL_REMINDER, "حان وقت صلاة ${prayer.arabicName}", "حان الآن موعد أذان ${prayer.arabicName}")
        )
    }

    /** Fallback الأذان: إشعار عالي الأهمية + اهتزاز + نص الأذان. */
    fun showAdhanAlert(prayer: Prayer) {
        val text = if (prayer == Prayer.FAJR) ADHAN_TEXT_FAJR else ADHAN_TEXT
        post(
            id(prayer, PrayerTimeScheduler.TYPE_ADHAN),
            base(CHANNEL_ADHAN_ALERT, "حان الآن وقت صلاة ${prayer.arabicName}", text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVibrate(VIBRATION)
        )
    }

    fun showIqamah(prayer: Prayer) {
        post(
            id(prayer, PrayerTimeScheduler.TYPE_IQAMAH),
            base(CHANNEL_REMINDER, "إقامة صلاة ${prayer.arabicName}", "حان الآن وقت إقامة الصلاة")
        )
    }

    /** إشعار الـ Foreground أثناء تشغيل الأذان، فيه زر إيقاف. */
    fun buildPlayback(prayer: Prayer?, stopIntent: PendingIntent): Notification {
        val title = prayer?.let { "أذان ${it.arabicName}" } ?: "الأذان"
        return NotificationCompat.Builder(ctx, CHANNEL_PLAYBACK)
            .setSmallIcon(R.drawable.ic_notification_prayer)
            .setContentTitle(title)
            .setContentText("جاري تشغيل الأذان")
            .setContentIntent(openAppIntent())
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "إيقاف", stopIntent)
            .build()
    }

    companion object {
        const val CHANNEL_REMINDER = "burhan_prayer_reminders"
        const val CHANNEL_ADHAN_ALERT = "burhan_adhan_alert"
        const val CHANNEL_PLAYBACK = "burhan_adhan_playback"
        const val PLAYBACK_NOTIFICATION_ID = 20001
        private const val NOTIFICATION_BASE = 10000
        private val VIBRATION = longArrayOf(0, 500, 250, 500, 250, 800)

        private const val ADHAN_TEXT =
            "الله أكبر الله أكبر، الله أكبر الله أكبر\nأشهد أن لا إله إلا الله، أشهد أن لا إله إلا الله\n" +
                "أشهد أن محمداً رسول الله، أشهد أن محمداً رسول الله\nحيّ على الصلاة، حيّ على الصلاة\n" +
                "حيّ على الفلاح، حيّ على الفلاح\nالله أكبر الله أكبر\nلا إله إلا الله"
        private const val ADHAN_TEXT_FAJR =
            "الله أكبر الله أكبر، الله أكبر الله أكبر\nأشهد أن لا إله إلا الله، أشهد أن لا إله إلا الله\n" +
                "أشهد أن محمداً رسول الله، أشهد أن محمداً رسول الله\nحيّ على الصلاة، حيّ على الصلاة\n" +
                "حيّ على الفلاح، حيّ على الفلاح\nالصلاة خير من النوم، الصلاة خير من النوم\n" +
                "الله أكبر الله أكبر\nلا إله إلا الله"
    }
}
