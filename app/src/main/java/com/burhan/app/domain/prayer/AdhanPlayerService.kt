package com.burhan.app.domain.prayer

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.burhan.app.notifications.PrayerNotificationManager

/**
 * بيشغّل الأذان بـ Media3 (ExoPlayer) كـ Foreground Service نوعها mediaPlayback.
 * الصوت بيتقرا من res/raw بالاسم: adhan_fajr (للفجر) و adhan_normal (لباقي الصلوات).
 * مفيش ملفات صوتية متضمنة في الكود. لو الملف مش موجود أو حصل خطأ → Fallback إشعار + اهتزاز + نص الأذان.
 */
class AdhanPlayerService : Service() {

    private var player: ExoPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notifications = PrayerNotificationManager(this)
        val stopPi = PendingIntent.getService(
            this, 0,
            Intent(this, AdhanPlayerService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val prayer = Prayer.fromKey(intent?.getStringExtra(EXTRA_PRAYER))

        // لازم startForeground الأول (خلال 5 ثواني من startForegroundService)
        val notification = notifications.buildPlayback(prayer, stopPi)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                PrayerNotificationManager.PLAYBACK_NOTIFICATION_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(PrayerNotificationManager.PLAYBACK_NOTIFICATION_ID, notification)
        }

        if (intent?.action == ACTION_STOP || prayer == null) {
            stopPlayback()
            return START_NOT_STICKY
        }

        val resId = audioResId(this, prayer)
        if (resId == 0) {
            notifications.showAdhanAlert(prayer)
            stopPlayback()
            return START_NOT_STICKY
        }

        try {
            startPlayback(prayer, resId, notifications)
        } catch (e: Exception) {
            Log.e(TAG, "Playback start failed", e)
            notifications.showAdhanAlert(prayer)
            stopPlayback()
        }
        return START_NOT_STICKY
    }

    private fun startPlayback(prayer: Prayer, resId: Int, notifications: PrayerNotificationManager) {
        player?.release()
        val exo = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_ALARM)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .build()
        exo.setWakeMode(C.WAKE_MODE_LOCAL)
        exo.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) stopPlayback()
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG, "Player error", error)
                notifications.showAdhanAlert(prayer)
                stopPlayback()
            }
        })
        exo.setMediaItem(MediaItem.fromUri(Uri.parse("android.resource://$packageName/$resId")))
        exo.prepare()
        exo.playWhenReady = true
        player = exo
    }

    private fun stopPlayback() {
        player?.release()
        player = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AdhanPlayerService"
        private const val ACTION_STOP = "com.burhan.app.action.STOP_ADHAN"
        private const val EXTRA_PRAYER = "prayer_key"

        fun audioResId(context: Context, prayer: Prayer): Int {
            val res = context.resources
            val pkg = context.packageName
            val specific = if (prayer == Prayer.FAJR) {
                res.getIdentifier("adhan_fajr", "raw", pkg)
            } else 0
            return if (specific != 0) specific else res.getIdentifier("adhan_normal", "raw", pkg)
        }

        fun hasAnyAudio(context: Context): Boolean =
            Prayer.values().any { audioResId(context, it) != 0 }

        /** @return false لو مفيش ملف صوتي أو أندرويد منع تشغيل الخدمة؛ ساعتها المستدعي يعمل Fallback. */
        fun start(context: Context, prayer: Prayer): Boolean {
            if (audioResId(context, prayer) == 0) return false
            return try {
                val intent = Intent(context, AdhanPlayerService::class.java)
                    .putExtra(EXTRA_PRAYER, prayer.key)
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (e: Exception) {
                Log.w(TAG, "Cannot start foreground service", e)
                false
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AdhanPlayerService::class.java))
        }
    }
}
