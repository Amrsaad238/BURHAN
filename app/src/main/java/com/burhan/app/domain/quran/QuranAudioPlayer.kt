package com.burhan.app.domain.quran

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class QuranReciter(val id: String, val displayName: String, val bitrate: Int)

object QuranReciters {
    const val DEFAULT_ID = "ar.alafasy"

    // الـ bitrate لكل قارئ حسب الموجود فعلًا على cdn.islamic.network
    val all: List<QuranReciter> = listOf(
        QuranReciter("ar.alafasy", "مشاري العفاسي", 128),
        QuranReciter("ar.minshawi", "محمد صديق المنشاوي (مرتل)", 128),
        QuranReciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد (مرتل)", 192)
    )

    fun byId(id: String?): QuranReciter = all.firstOrNull { it.id == id } ?: all.first()
}

class QuranAudioPlayer(context: Context) {
    private val appContext = context.applicationContext
    private var exoPlayer: ExoPlayer? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying

    private val _currentAyahId = MutableStateFlow<Int?>(null)
    val currentAyahId: StateFlow<Int?> = _currentAyahId

    private fun getPlayer(): ExoPlayer {
        return exoPlayer ?: ExoPlayer.Builder(appContext).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                    .build(),
                true
            )
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _isPlaying.value = isPlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        _currentAyahId.value = null
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    _isPlaying.value = false
                    _currentAyahId.value = null
                }
            })
            exoPlayer = this
        }
    }

    fun ayahUrl(ayahId: Int, reciterId: String): String {
        val reciter = QuranReciters.byId(reciterId)
        return "https://cdn.islamic.network/quran/audio/${reciter.bitrate}/${reciter.id}/$ayahId.mp3"
    }

    fun playAyah(ayahId: Int, reciterId: String) {
        if (ayahId !in 1..6236) return
        val player = getPlayer()
        player.setMediaItem(MediaItem.fromUri(ayahUrl(ayahId, reciterId)))
        player.prepare()
        player.play()
        _currentAyahId.value = ayahId
    }

    fun pause() {
        exoPlayer?.pause()
    }

    fun stop() {
        exoPlayer?.stop()
        _currentAyahId.value = null
    }

    fun release() {
        exoPlayer?.release()
        exoPlayer = null
        _isPlaying.value = false
        _currentAyahId.value = null
    }
}
