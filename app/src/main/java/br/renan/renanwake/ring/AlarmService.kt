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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import br.renan.renanwake.R
import br.renan.renanwake.alarm.Alarm
import br.renan.renanwake.alarm.AlarmScheduler
import br.renan.renanwake.alarm.DEFAULT_PUSHUPS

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
            val pushups = intent?.getIntExtra(EXTRA_PUSHUPS, DEFAULT_PUSHUPS) ?: DEFAULT_PUSHUPS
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
            startSound(intent?.getStringExtra(EXTRA_SOUND_URI))
            handler.postDelayed(reopenTicker, REOPEN_INTERVAL_MS)
        }
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        handler.removeCallbacks(reopenTicker)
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
            .setSmallIcon(R.drawable.ic_launcher_foreground)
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

    private fun startSound(soundUri: String?) {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager = am
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        // Volume de alarme no máximo; o original volta no fim.
        runCatching {
            savedVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0)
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
