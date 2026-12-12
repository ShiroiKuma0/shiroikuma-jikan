package shiroikuma.jikan.diag

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import shiroikuma.jikan.R
import shiroikuma.jikan.alarm.AlarmService
import shiroikuma.jikan.sk.SkLanguage
import shiroikuma.jikan.sk.SkToast

/** The notification that stays while anything is recorded, with its two actions: a numbered mark, and everything off. */
class DiagNote : BroadcastReceiver() {
    companion object {
        private const val MARK = "shiroikuma.jikan.diag.MARK"
        private const val OFF = "shiroikuma.jikan.diag.OFF"
        private const val CHANNEL = "diag"
        private const val NOTE = 42

        fun update(context: Context, lastMark: Int = 0) {
            val app = context.applicationContext
            val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Diag.KINDS.none { Diag.isOn(app, it) }) { manager.cancel(NOTE); return }
            val text = runCatching { SkLanguage.wrap(app) }.getOrDefault(app)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, text.getString(R.string.diag_channel), NotificationManager.IMPORTANCE_LOW))
            fun act(action: String, code: Int) = PendingIntent.getBroadcast(app, code, Intent(app, DiagNote::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val note = Notification.Builder(app, CHANNEL).setSmallIcon(AlarmService.smallIcon())
                .setContentTitle(text.getString(R.string.diag_recording))
                .setContentText(if (lastMark > 0) text.getString(R.string.diag_mark_done, lastMark) else text.getString(R.string.diag_recording_note))
                .setOngoing(true).setShowWhen(false)
                .addAction(Notification.Action.Builder(null, text.getString(R.string.diag_mark), act(MARK, 1)).build())
                .addAction(Notification.Action.Builder(null, text.getString(R.string.diag_all_off), act(OFF, 2)).build())
                .build()
            runCatching { manager.notify(NOTE, note) }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            MARK -> {
                val n = Diag.mark(context)
                SkToast.show(runCatching { SkLanguage.wrap(context) }.getOrDefault(context).getString(R.string.diag_mark_done, n))
                update(context, n)
            }
            OFF -> { Diag.KINDS.forEach { Diag.setOn(context, it, false) }; update(context) }
        }
    }
}
