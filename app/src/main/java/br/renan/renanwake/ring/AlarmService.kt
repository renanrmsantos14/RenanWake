package br.renan.renanwake.ring

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import br.renan.renanwake.R
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.alarm.AlarmScheduler
import br.renan.renanwake.alarm.DEFAULT_PUSHUPS
import br.renan.renanwake.settings.Settings
import br.renan.renanwake.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Serviço em primeiro plano que mantém o som em loop e a notificação de tela cheia.
 * Tipo mediaPlayback: a câmera fica com a RingActivity (em primeiro plano), pois no Android 14
 * um serviço do tipo camera não pode ser iniciado em segundo plano por um alarme.
 */
class AlarmService : Service() {
    private var player: MediaPlayer? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null
    private var savedVolume = -1
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var vibrator: Vibrator? = null
    private var riseJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Se o usuário voltar/fechar a tela, reabre (ou reanuncia em tela cheia) até o alarme terminar.
    private val reopenTicker = object : Runnable {
        override fun run() {
            if (!RingState.visible) {
                try {
                    startActivity(ringIntent(this@AlarmService))
                } catch (_: Exception) {
                    // Android pode bloquear a abertura direta em segundo plano; a notificação cobre.
                }
                getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
            }
            handler.postDelayed(this, REOPEN_INTERVAL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!running) {
            val alarmId = intent?.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1) ?: -1
            val pushups = (intent?.getIntExtra(EXTRA_PUSHUPS, DEFAULT_PUSHUPS) ?: DEFAULT_PUSHUPS)
                .coerceIn(Settings.PUSHUPS_RANGE)
            RingState.begin(alarmId, pushups)
            createChannel()
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
            running = true
            acquireWakeLock()
            val soundUri = intent?.getStringExtra(EXTRA_SOUND_URI)
            // As configurações vêm do DataStore (assíncrono); sem elas, vale o padrão e o alarme toca igual.
            scope.launch {
                val settings = runCatching { SettingsStore(applicationContext).current() }.getOrDefault(Settings())
                startSound(soundUri, settings.risingVolume)
                if (settings.vibration) startVibration()
            }
            handler.postDelayed(reopenTicker, REOPEN_INTERVAL_MS)
        }
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        handler.removeCallbacks(reopenTicker)
        scope.cancel()
        riseJob = null
        runCatching { vibrator?.cancel() }
        vibrator = null
        player?.runCatching { stop() }
        player?.release()
        player = null
        focusRequest?.let { audioManager?.abandonAudioFocusRequest(it) }
        restoreVolume()
        wakeLock?.takeIf { it.isHeld }?.release()
        RingState.reset()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Alarme tocando",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Aparece quando um alarme está tocando e abre o desafio de flexões."
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val pending = PendingIntent.getActivity(
            this,
            1,
            ringIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Hora de acordar")
            .setContentText("Faça ${RingState.pushups} flexões para desligar o alarme.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(pending)
            .setFullScreenIntent(pending, true)
            .build()
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RenanWake:alarme")
            .apply { acquire(WAKE_LOCK_TIMEOUT_MS) }
    }

    private fun startSound(soundUri: String?, risingVolume: Boolean) {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager = am
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Volume de alarme no máximo (ou subindo até ele); o original volta no fim.
        runCatching {
            savedVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val start = if (risingVolume) (max * RISING_START_FRACTION).toInt().coerceIn(1, max) else max
            am.setStreamVolume(AudioManager.STREAM_ALARM, start, 0)
            if (start < max) riseJob = scope.launch { rise(am, start, max) }
        }
        focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(attrs)
            .build()
            .also { am.requestAudioFocus(it) }

        val candidates = listOfNotNull(
            soundUri?.let(Uri::parse),
            RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
        )
        for (uri in candidates) {
            val mp = MediaPlayer()
            try {
                mp.setAudioAttributes(attrs)
                mp.setDataSource(this, uri)
                mp.isLooping = true
                mp.prepare()
                mp.start()
                player = mp
                return
            } catch (_: Exception) {
                mp.release()
            }
        }
    }

    /** Sobe o volume de alarme um degrau por vez, chegando ao máximo em [Settings.RISING_VOLUME_MS]. */
    private suspend fun rise(am: AudioManager, start: Int, max: Int) {
        val stepMs = Settings.RISING_VOLUME_MS / (max - start)
        for (volume in start + 1..max) {
            delay(stepMs)
            runCatching { am.setStreamVolume(AudioManager.STREAM_ALARM, volume, 0) }
        }
    }

    /** Vibra em padrão repetido (0,6 s ligado, 0,4 s parado) até o serviço parar. */
    @Suppress("DEPRECATION")
    private fun startVibration() {
        runCatching {
            val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java).defaultVibrator
            } else {
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            vibrator = v
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0), attrs)
        }
    }

    private fun restoreVolume() {
        if (savedVolume >= 0) {
            runCatching { audioManager?.setStreamVolume(AudioManager.STREAM_ALARM, savedVolume, 0) }
        }
    }

    companion object {
        const val EXTRA_PUSHUPS = "pushups"
        const val EXTRA_SOUND_URI = "soundUri"
        private const val CHANNEL_ID = "alarm_ringing"
        private const val NOTIFICATION_ID = 1001
        private const val RISING_START_FRACTION = 0.2f
        private const val REOPEN_INTERVAL_MS = 5_000L
        private const val WAKE_LOCK_TIMEOUT_MS = 60 * 60 * 1000L

        fun ringIntent(context: Context): Intent =
            Intent(context, RingActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        fun start(context: Context, alarm: Alarm) {
            val intent = Intent(context, AlarmService::class.java)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarm.id)
                .putExtra(EXTRA_PUSHUPS, alarm.pushups)
                .putExtra(EXTRA_SOUND_URI, alarm.soundUri)
            ContextCompat.startForegroundService(context, intent)
        }

        /** Para o som, restaura o volume e remove a notificação. */
        fun stop(context: Context) {
            context.stopService(Intent(context, AlarmService::class.java))
        }
    }
}
