package com.homewall.kiosk.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale
import java.util.UUID

class AudioTtsController(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var ttsReady = false
    private var mediaPlayer: MediaPlayer? = null

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (!ttsReady) {
            Log.w(TAG, "TTS initialization failed with status=$status")
        }
    }

    fun speak(text: String, localeTag: String? = null, queue: Boolean = false) {
        val engine = tts ?: return
        if (!ttsReady || text.isBlank()) return
        try {
            if (!localeTag.isNullOrBlank()) {
                val locale = Locale.forLanguageTag(localeTag.replace('_', '-'))
                engine.language = locale
            }
            val mode = if (queue) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH
            engine.speak(text, mode, null, UUID.randomUUID().toString())
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak error", e)
        }
    }

    fun stopSpeech() {
        try {
            tts?.stop()
        } catch (_: Exception) {
        }
    }

    fun playSound(url: String, stream: Int? = null) {
        stopSound()
        if (url.isBlank()) return
        try {
            val streamType = stream ?: AudioManager.STREAM_MUSIC
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setLegacyStreamType(streamType)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    it.release()
                    if (mediaPlayer === it) mediaPlayer = null
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    if (mediaPlayer === mp) mediaPlayer = null
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed playing sound: $url", e)
        }
    }

    fun stopSound() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun setVolume(levelPercent: Int, stream: Int? = null) {
        val streamType = stream ?: AudioManager.STREAM_MUSIC
        try {
            val max = audioManager.getStreamMaxVolume(streamType)
            val target = ((levelPercent.coerceIn(0, 100) * max) / 100f).toInt().coerceIn(0, max)
            audioManager.setStreamVolume(streamType, target, 0)
        } catch (e: Exception) {
            Log.w(TAG, "Failed setting audio volume", e)
        }
    }

    fun shutdown() {
        stopSound()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
        ttsReady = false
    }

    companion object {
        private const val TAG = "HomeWallAudio"
    }
}
