package shiroikuma.jikan.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import shiroikuma.jikan.diag.Diag

/**
 * Woken by the system when an alarm's time has come, and whenever what was handed to it may be
 * lost or wrong: after a restart (also before the first unlock), after an update of the app,
 * and when the clock or the time zone is set.
 */
class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action.orEmpty()
        Diag.trace(context, Diag.ALARM, "received ${action.substringAfterLast('.')}")
        if (action == Alarms.ACTION_FIRE) {
            val alarm = Alarms.due(context)
            if (alarm != null) {
                Diag.trace(context, Diag.ALARM, "due #${alarm.id} ${"%02d:%02d".format(alarm.hour, alarm.minute)}, starting the ringing")
                runCatching { context.startForegroundService(Intent(context, AlarmService::class.java).setAction(AlarmService.RING).putExtra(AlarmService.ID, alarm.id)) }
                    .onFailure { Diag.trace(context, Diag.ALARM, "the ringing could not start: $it") }
            }
        }
        Alarms.schedule(context, action.substringAfterLast('.').lowercase())
        runCatching { shiroikuma.jikan.chime.Chime.schedule(context) }
        if (action == Intent.ACTION_BOOT_COMPLETED) shiroikuma.jikan.ui.tools.CountdownNote.missed(context)
        shiroikuma.jikan.ui.tools.CountdownNote.schedule(context)
        shiroikuma.jikan.widget.KoyomiWidget.updateAll(context)
    }
}
