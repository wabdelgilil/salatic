package com.salatic.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import com.salatic.app.R
import com.salatic.app.data.local.SettingsDataStore
import com.salatic.app.data.model.AdhanSoundOption
import com.salatic.app.data.model.PrayerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PlaybackState {
    data object Idle : PlaybackState()
    data class Playing(
        val prayer: PrayerType,
        val isIqama: Boolean,
        val isTest: Boolean
    ) : PlaybackState()
    data object SilencedByFlip : PlaybackState()
}

class AdhanPlaybackService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var flipDetector: FlipToSilenceDetector? = null
    private var vibrateOnFlip = true

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlayback(silencedByFlip = false)
                return START_NOT_STICKY
            }
            ACTION_PLAY -> {
                val prayer = PrayerType.fromKey(intent.getStringExtra(EXTRA_PRAYER)) ?: PrayerType.FAJR
                val isIqama = intent.getBooleanExtra(EXTRA_IS_IQAMA, false)
                val isTakbir = intent.getBooleanExtra(EXTRA_IS_TAKBIR, false)
                val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)

                val notification = NotificationHelper.buildPlaybackNotification(
                    context = this,
                    prayer = prayer,
                    isIqama = isIqama,
                    isTest = isTest
                )
                ServiceCompat.startForeground(
                    this,
                    NotificationHelper.PLAYBACK_NOTIFICATION_ID,
                    notification,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    } else {
                        0
                    }
                )

                startPlayback(prayer, isIqama, isTakbir, isTest)
            }
        }
        return START_NOT_STICKY
    }

    private fun startPlayback(
        prayer: PrayerType,
        isIqama: Boolean,
        isTakbir: Boolean,
        isTest: Boolean
    ) {
        releaseMediaAndSensor()

        serviceScope.launch {
            val prefs = SettingsDataStore(applicationContext).getPreferences()
            vibrateOnFlip = prefs.vibrateOnFlip

            val rawResId = when {
                isIqama -> R.raw.iqama_chime
                isTakbir -> R.raw.takbir_short
                prefs.adhanSound == AdhanSoundOption.TAKBIR_SHORT -> R.raw.takbir_short
                else -> R.raw.adhan_soft
            }

            try {
                val afd = resources.openRawResourceFd(rawResId)
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    afd.close()
                    isLooping = isTest // Loop during flip test so user has time to flip the phone
                    setOnCompletionListener {
                        stopPlayback(silencedByFlip = false)
                    }
                    setOnErrorListener { _, _, _ ->
                        stopPlayback(silencedByFlip = false)
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = player
                _playbackState.value = PlaybackState.Playing(prayer, isIqama, isTest)

                if (prefs.flipToSilenceEnabled || isTest) {
                    flipDetector = FlipToSilenceDetector(applicationContext) {
                        serviceScope.launch {
                            if (vibrateOnFlip) triggerShortVibration()
                            stopPlayback(silencedByFlip = true)
                        }
                    }.also { it.start() }
                }
            } catch (_: Exception) {
                stopPlayback(silencedByFlip = false)
            }
        }
    }

    private fun stopPlayback(silencedByFlip: Boolean) {
        releaseMediaAndSensor()
        _playbackState.value = if (silencedByFlip) PlaybackState.SilencedByFlip else PlaybackState.Idle
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun releaseMediaAndSensor() {
        flipDetector?.stop()
        flipDetector = null
        mediaPlayer?.run {
            runCatching {
                if (isPlaying) stop()
                release()
            }
        }
        mediaPlayer = null
    }

    @Suppress("DEPRECATION")
    private fun triggerShortVibration() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator.vibrate(VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    override fun onDestroy() {
        releaseMediaAndSensor()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.salatic.app.action.PLAY"
        const val ACTION_STOP = "com.salatic.app.action.STOP"
        const val EXTRA_PRAYER = "extra_prayer"
        const val EXTRA_IS_IQAMA = "extra_is_iqama"
        const val EXTRA_IS_TAKBIR = "extra_is_takbir"
        const val EXTRA_IS_TEST = "extra_is_test"

        private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
        val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

        fun resetState() {
            if (_playbackState.value is PlaybackState.SilencedByFlip) {
                _playbackState.value = PlaybackState.Idle
            }
        }

        fun startAudio(
            context: Context,
            prayer: PrayerType,
            isIqama: Boolean = false,
            isTakbir: Boolean = false,
            isTest: Boolean = false
        ) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_PRAYER, prayer.key)
                putExtra(EXTRA_IS_IQAMA, isIqama)
                putExtra(EXTRA_IS_TAKBIR, isTakbir)
                putExtra(EXTRA_IS_TEST, isTest)
            }
            context.startForegroundService(intent)
        }

        fun stopAudio(context: Context) {
            val intent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
