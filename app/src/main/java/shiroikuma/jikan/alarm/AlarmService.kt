package shiroikuma.jikan.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import shiroikuma.jikan.R
import shiroikuma.jikan.diag.Diag

/** Rings an alarm: sound, vibration, the notification with its two answers, and the screen over the lock screen. */
class AlarmService : Service() {
    companion object {
        const val RING = "shiroikuma.jikan.alarm.RING"
        const val SNOOZE = "shiroikuma.jikan.alarm.SNOOZE"
        const val DISMISS = "shiroikuma.jikan.alarm.DISMISS"
        const val ID = "id"
        private const val CHANNEL = "alarm"
        private const val NOTE = 41

        /** A clock face drawn in code, for the status bar: the system tints it, so it carries no colour of its own. */
        fun smallIcon(): Icon {
            val s = 96
            val bitmap = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 9f; strokeCap = Paint.Cap.ROUND; color = -1 }
            Canvas(bitmap).apply {
                drawCircle(s / 2f, s / 2f + 4, 32f, paint)
                drawLine(s / 2f, s / 2f + 4, s / 2f, s / 2f - 14, paint)
                drawLine(s / 2f, s / 2f + 4, s / 2f + 14, s / 2f + 12, paint)
                drawLine(18f, 24f, 32f, 12f, paint); drawLine(s - 18f, 24f, s - 32f, 12f, paint)
            }
            return Icon.createWithBitmap(bitmap)
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var tone: ToneGenerator? = null
    private var wake: PowerManager.WakeLock? = null
    private var alarm: Alarm? = null
    private val giveUp = Runnable { Diag.trace(this, Diag.ALARM, "nobody answered, snoozing"); answer(snooze = true) }
    private val beep = object : Runnable {
        override fun run() { tone?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 800); handler.postDelayed(this, 1500) }
    }

    private var swellStart = 0L
    private val swell = object : Runnable {
        override fun run() {
            val part = ((android.os.SystemClock.elapsedRealtime() - swellStart) / 30_000f).coerceIn(0f, 1f)
            val volume = 0.08f + 0.92f * part * part
            runCatching { player?.setVolume(volume, volume) }
            if (part < 1f) handler.postDelayed(this, 500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            RING -> {
                Alarms.load(this)
                val found = Alarms.alarms.firstOrNull { it.id == intent.getIntExtra(ID, -1) }
                if (found == null) { foreground(Alarm(0, 0, 0)); stopNow(); return START_NOT_STICKY }
                ring(found)
            }
            SNOOZE -> answer(snooze = true)
            DISMISS -> answer(snooze = false)
            else -> if (alarm == null) { foreground(Alarm(0, 0, 0)); stopNow() }
        }
        return START_NOT_STICKY
    }

    private fun ring(found: Alarm) {
        quiet()
        alarm = found
        Alarms.ringing.value = found
        foreground(found)
        if (wake == null) wake = (getSystemService(Context.POWER_SERVICE) as PowerManager).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "jikan:alarm").apply { acquire(30 * 60_000L) }
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        val sounds = listOfNotNull(
            found.sound.takeIf { it.isNotEmpty() }?.let(Uri::parse), RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM), Settings.System.DEFAULT_ALARM_ALERT_URI)
        player = sounds.firstNotNullOfOrNull { uri ->
            runCatching { MediaPlayer().apply { setAudioAttributes(attributes); setDataSource(this@AlarmService, uri); isLooping = true; prepare(); start() } }.getOrNull()
        }
        // Quiet at first, the full volume after half a minute — unless that is switched off.
        handler.removeCallbacks(swell)
        if (player != null && Alarms.rising) { swellStart = android.os.SystemClock.elapsedRealtime(); handler.post(swell) }
        if (player == null) {
            // No sound can be read — before the first unlock the chosen one may be out of reach: a plain tone instead.
            tone = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 100) }.getOrNull()
            handler.post(beep)
        }
        if (found.vibrate) runCatching {
            @Suppress("DEPRECATION") val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 500), 0), attributes)
        }
        Diag.trace(this, Diag.ALARM, "ringing #${found.id}: sound ${if (player != null) "playing" else "plain tone"}, vibration ${found.vibrate}")
        handler.removeCallbacks(giveUp)
        handler.postDelayed(giveUp, Alarms.silenceMinutes * 60_000L)
        runCatching { startActivity(Intent(this, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private fun answer(snooze: Boolean) {
        val was = alarm
        if (was == null) { foreground(Alarm(0, 0, 0)); stopNow(); return }
        Diag.trace(this, Diag.ALARM, if (snooze) "snoozed #${was.id} for ${Alarms.snoozeMinutes} min" else "dismissed #${was.id}")
        if (snooze) Alarms.snooze(this, was) else { Alarms.clearSnooze(this); Alarms.schedule(this, "dismissed") }
        stopNow()
    }

    private fun quiet() {
        handler.removeCallbacks(giveUp); handler.removeCallbacks(beep); handler.removeCallbacks(swell)
        runCatching { player?.stop() }; runCatching { player?.release() }; player = null
        runCatching { tone?.release() }; tone = null
        runCatching { @Suppress("DEPRECATION") (getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).cancel() }
    }

    private fun stopNow() {
        quiet()
        alarm = null
        Alarms.ringing.value = null
        runCatching { wake?.release() }; wake = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() { quiet(); Alarms.ringing.value = null; runCatching { wake?.release() }; super.onDestroy() }

    private fun foreground(found: Alarm) {
        val text = application
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(NotificationChannel(CHANNEL, text.getString(R.string.alarm_channel), NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null); enableVibration(false); lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        })
        val screen = PendingIntent.getActivity(this, 3, Intent(this, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        fun act(action: String, code: Int) = PendingIntent.getService(this, code, Intent(this, AlarmService::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val time = "%02d:%02d".format(found.hour, found.minute)
        val note = Notification.Builder(this, CHANNEL)
            .setSmallIcon(smallIcon())
            .setContentTitle(if (found.label.isEmpty()) text.getString(R.string.alarm_ringing, time) else "$time  ${found.label}")
            .setContentText(text.getString(R.string.alarm_ringing_note))
            .setCategory(Notification.CATEGORY_ALARM).setOngoing(true).setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(screen).setFullScreenIntent(screen, true)
            .addAction(Notification.Action.Builder(null, text.getString(R.string.alarm_snooze_for, Alarms.snoozeMinutes), act(SNOOZE, 4)).build())
            .addAction(Notification.Action.Builder(null, text.getString(R.string.alarm_dismiss), act(DISMISS, 5)).build())
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTE, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED) else startForeground(NOTE, note)
    }
}
