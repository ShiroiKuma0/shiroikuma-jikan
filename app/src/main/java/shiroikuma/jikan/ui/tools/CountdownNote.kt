package shiroikuma.jikan.ui.tools

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import shiroikuma.jikan.MainActivity
import shiroikuma.jikan.R
import shiroikuma.jikan.alarm.AlarmService
import shiroikuma.jikan.sk.SkLanguage
import shiroikuma.jikan.ui.AppState

/**
 * Says in a notification that a countdown has reached its moment. One exact wake-up is asked for,
 * for the countdown that comes next; when it has come, the one after it is asked for.
 *
 * Between a restart and the first unlock the countdowns cannot be read: they lie in the app's own
 * storage only. A moment reached in that time is announced by [missed] once the phone is unlocked.
 */
class CountdownNote : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        AppState.init(context)
        if (!AppState.readable) return
        val now = System.currentTimeMillis()
        if (AppState.bool(ON, true)) Countdowns.parse(AppState.string(Countdowns.KEY)).filter { it.at in (now - WINDOW)..now }.forEach { announce(context, it) }
        schedule(context)
    }

    companion object {
        const val ON = "countdown_notify"
        private const val CHANNEL = "countdown"
        private const val WINDOW = 15 * 60_000L

        /** After the first unlock: announces what was reached since the phone started, while the countdowns could not be read. */
        fun missed(context: Context) {
            runCatching {
                AppState.init(context)
                if (!AppState.readable || !AppState.bool(ON, true)) return
                val now = System.currentTimeMillis()
                val started = now - android.os.SystemClock.elapsedRealtime()
                Countdowns.parse(AppState.string(Countdowns.KEY)).filter { it.at in started..now }.forEach { announce(context, it) }
            }
        }

        /** Asks for the wake-up at the next moment still ahead, or takes it back where there is none or the switch is off. */
        fun schedule(context: Context) {
            runCatching {
                AppState.init(context)
                if (!AppState.readable) return
                val alarms = context.getSystemService(AlarmManager::class.java) ?: return
                val intent = PendingIntent.getBroadcast(context, 0, Intent(context, CountdownNote::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                alarms.cancel(intent)
                if (!AppState.bool(ON, true)) return
                val now = System.currentTimeMillis()
                val next = Countdowns.parse(AppState.string(Countdowns.KEY)).map { it.at }.filter { it > now }.minOrNull() ?: return
                runCatching { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, intent) }.onFailure { runCatching { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, intent) } }
            }
        }

        private fun announce(context: Context, countdown: Countdown) {
            runCatching {
                val text = SkLanguage.wrap(context)
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                manager.createNotificationChannel(NotificationChannel(CHANNEL, text.getString(R.string.countdown_channel), NotificationManager.IMPORTANCE_HIGH))
                val open = PendingIntent.getActivity(context, 2, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val stamp = Instant.ofEpochMilli(countdown.at).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
                val note = Notification.Builder(context, CHANNEL).setSmallIcon(AlarmService.smallIcon())
                    .setContentTitle(countdown.name.ifEmpty { text.getString(R.string.tools_countdown_unnamed) })
                    .setContentText(text.getString(R.string.countdown_reached, stamp))
                    .setWhen(countdown.at).setShowWhen(true).setAutoCancel(true).setContentIntent(open).build()
                manager.notify(20_000 + (countdown.id % 10_000).toInt(), note)
            }
        }
    }
}
