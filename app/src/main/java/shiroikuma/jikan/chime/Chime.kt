package shiroikuma.jikan.chime

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.time.ZonedDateTime
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import shiroikuma.jikan.diag.Diag

/**
 * 時報, the time signal on the hour: three short pips in the last three seconds and a long,
 * higher one on the hour itself. Its switch and its hours are kept in device-protected storage,
 * beside the alarms, so that it also sounds before the first unlock.
 */
class Chime : BroadcastReceiver() {
    companion object {
        private const val ON = "chime_on"
        private const val FROM = "chime_from"
        private const val TO = "chime_to"
        private const val RATE = 22_050

        private fun prefs(context: Context) = shiroikuma.jikan.alarm.Alarms.prefs(context)
        fun isOn(context: Context) = prefs(context).getBoolean(ON, false)
        fun fromHour(context: Context) = prefs(context).getInt(FROM, 7)
        fun toHour(context: Context) = prefs(context).getInt(TO, 22)
        fun set(context: Context, on: Boolean, from: Int, to: Int) { prefs(context).edit().putBoolean(ON, on).putInt(FROM, from.coerceIn(0, 23)).putInt(TO, to.coerceIn(0, 23)).apply(); schedule(context) }

        /** Whether the chime sounds at [hour]: from the first hour to the last, both included, also across midnight. */
        fun sounds(hour: Int, from: Int, to: Int): Boolean = if (from <= to) hour in from..to else hour >= from || hour <= to

        /** Hands the next signal to the system: three seconds before the next hour at which it sounds. */
        fun schedule(context: Context) {
            val app = context.applicationContext
            val manager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val fire = PendingIntent.getBroadcast(app, 7, Intent(app, Chime::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            if (!isOn(app)) { manager.cancel(fire); return }
            val from = fromHour(app); val to = toHour(app)
            var hour = ZonedDateTime.now().plusSeconds(4).withMinute(0).withSecond(0).withNano(0).plusHours(1)
            repeat(24) { if (!sounds(hour.hour, from, to)) hour = hour.plusHours(1) }
            val at = hour.toInstant().toEpochMilli() - 3_000
            try { manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire) } catch (e: SecurityException) { manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, fire) }
        }

        /** One tone of [millis] at [hz], fading out, into [out] from sample [at]. */
        private fun tone(out: ShortArray, at: Int, hz: Double, millis: Int, fade: Double) {
            val n = RATE * millis / 1000
            for (i in 0 until n) {
                if (at + i >= out.size) return
                val t = i / RATE.toDouble()
                val edge = minOf(1.0, i / (RATE * 0.005), (n - i) / (RATE * 0.005))
                out[at + i] = (sin(2 * PI * hz * t) * exp(-t * fade) * edge * 0.6 * Short.MAX_VALUE).toInt().toShort()
            }
        }

        /** Plays the signal so that the long tone begins at [hourMillis]; from now on if that has passed. */
        fun play(hourMillis: Long) {
            val lead = (hourMillis - System.currentTimeMillis()).coerceIn(0, 3_000)
            val samples = ShortArray(RATE * (lead.toInt() + 2_200) / 1000)
            for (k in 3 downTo 1) { val at = lead - k * 1000L; if (at >= 0) tone(samples, (RATE * at / 1000).toInt(), 440.0, 100, 0.0) }
            tone(samples, (RATE * lead / 1000).toInt(), 880.0, 2_000, 1.6)
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(samples.size * 2).build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep(samples.size * 1000L / RATE + 200)
            track.release()
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val hour = ZonedDateTime.now().plusSeconds(30).withMinute(0).withSecond(0).withNano(0)
        thread(name = "chime") {
            runCatching {
                if (isOn(context) && sounds(hour.hour, fromHour(context), toHour(context))) {
                    Diag.trace(context, Diag.ALARM, "chime for ${hour.toLocalTime()}")
                    play(hour.toInstant().toEpochMilli())
                }
            }
            runCatching { schedule(context) }
            pending.finish()
        }
    }
}
