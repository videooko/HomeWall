package com.homewall.kiosk.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale
import java.util.UUID

class AudioTtsController(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    @Volatile private var ttsReady = false
    @Volatile private var currentLocaleTag: String = ""
    private var mediaPlayer: MediaPlayer? = null

    private fun acquireShortWakeLock() {
        try {
            val wl = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HomeWall:AudioWakeLock")
            wl.acquire(12_000L)
        } catch (e: Exception) {
            Log.w(TAG, "Failed acquiring audio wake lock", e)
        }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        if (!ttsReady) {
            Log.e(TAG, "TTS initialization failed with status=$status")
            return
        }
        val engine = tts ?: return
        try {
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val defaultLocale = Locale.getDefault()
            val langRes = engine.setLanguage(defaultLocale)
            currentLocaleTag = defaultLocale.toLanguageTag()
            val avail = try {
                engine.availableLanguages?.map { it.toLanguageTag() }?.sorted()?.take(15)?.joinToString(",")
            } catch (_: Exception) {
                "unknown"
            }
            Log.i(TAG, "TTS ready: defaultEngine=${engine.defaultEngine} defaultLocale=$currentLocaleTag langRes=$langRes sampleLangs=$avail")
        } catch (e: Exception) {
            Log.w(TAG, "TTS post-init setup error", e)
        }
    }

    fun getTtsStatus(): String {
        return if (ttsReady) {
            if (currentLocaleTag.isNotEmpty()) "ready ($currentLocaleTag)" else "ready"
        } else {
            "not_ready"
        }
    }

    fun speak(text: String, localeTag: String? = null, queue: Boolean = false): String {
        if (text.isBlank()) return "Error: Empty text"
        var engine = tts
        if (engine == null || !ttsReady) {
            Log.w(TAG, "TTS not ready when speak() called; attempting re-init")
            try {
                tts?.shutdown()
            } catch (_: Exception) {
            }
            tts = TextToSpeech(appContext, this)
            return "Error: TTS engine not ready"
        }
        return try {
            val requested = if (!localeTag.isNullOrBlank()) {
                Locale.forLanguageTag(localeTag.replace('_', '-'))
            } else {
                Locale.getDefault()
            }
            var actual = requested
            var res = engine.setLanguage(requested)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "TTS locale ${requested.toLanguageTag()} unavailable (res=$res), trying fallback")
                val fallback = if (requested != Locale.getDefault()) Locale.getDefault() else Locale.US
                res = engine.setLanguage(fallback)
                actual = fallback
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    res = engine.setLanguage(Locale.US)
                    actual = Locale.US
                }
            }
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e(TAG, "Missing TTS voice data for ${requested.toLanguageTag()} (res=$res)")
                return "Error: Missing TTS voice data for ${requested.toLanguageTag()}"
            }
            currentLocaleTag = actual.toLanguageTag()

            val mode = if (queue) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            acquireShortWakeLock()
            val rc = engine.speak(text, mode, params, UUID.randomUUID().toString())
            Log.i(TAG, "TTS speak(text=\"$text\", locale=${actual.toLanguageTag()}, queue=$queue) -> rc=$rc")
            if (rc == TextToSpeech.SUCCESS) {
                "Speaking (${actual.toLanguageTag()})"
            } else {
                "Error: TTS speak failed ($rc)"
            }
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak error", e)
            "Error: ${e.message ?: "TTS error"}"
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
        acquireShortWakeLock()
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
            Log.i(TAG, "Volume set to $levelPercent% ($target/$max) on stream $streamType")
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
