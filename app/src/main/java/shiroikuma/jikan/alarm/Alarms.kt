package shiroikuma.jikan.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import org.json.JSONArray
import org.json.JSONObject
import shiroikuma.jikan.MainActivity
import shiroikuma.jikan.diag.Diag
import shiroikuma.jikan.ui.AppState

/**
 * One alarm. [days] has a bit for every day of the week it rings on, Monday the lowest; none
 * means once, at the next time the clock shows [hour]:[minute], after which it switches itself off.
 */
data class Alarm(
    val id: Int, val hour: Int, val minute: Int, val days: Int = 0, val label: String = "",
    val enabled: Boolean = true, val sound: String = "", val vibrate: Boolean = true, val soundName: String = "",
) {
    /** The next moment after [from] at which this alarm rings. */
    fun next(from: ZonedDateTime): ZonedDateTime {
        var t = from.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (!t.isAfter(from)) t = t.plusDays(1)
        if (days != 0) repeat(7) {
            if (days and (1 shl (t.dayOfWeek.value - 1)) != 0) return t
            t = t.plusDays(1)
        }
        return t
    }

    fun toJson(): JSONObject = JSONObject().put("id", id).put("h", hour).put("m", minute).put("days", days).put("label", label)
        .put("on", enabled).put("sound", sound).put("vibrate", vibrate).put("soundName", soundName)

    companion object {
        fun of(o: JSONObject) = Alarm(o.optInt("id"), o.optInt("h"), o.optInt("m"), o.optInt("days"), o.optString("label"),
            o.optBoolean("on", true), o.optString("sound"), o.optBoolean("vibrate", true), o.optString("soundName"))
    }
}

/**
 * The alarms: kept, scheduled and rung. They live in device-protected storage, so that an alarm
 * rings after a restart before the phone is first unlocked; a copy in the app's own state travels
 * in Export / Import.
 */
object Alarms {
    const val ACTION_FIRE = "shiroikuma.jikan.alarm.FIRE"
    private const val FILE = "shiroikuma_alarms"
    private const val DATA = "data"
    private const val MIRROR = "alarms"
    private const val UNMIRRORED = "unmirrored"
    private const val SNOOZE_AT = "snooze_at"
    private const val SNOOZE_ID = "snooze_id"
    private const val NEXT_AT = "next_at"
    private const val NEXT_ID = "next_id"

    val alarms = mutableStateListOf<Alarm>()

    /** How long a snooze lasts, and after how long an alarm nobody answers snoozes itself; in minutes. */
    var snoozeMinutes by mutableIntStateOf(10)
        private set
    var silenceMinutes by mutableIntStateOf(10)
        private set

    /** Whether an alarm starts quietly and grows to the full volume. */
    var rising by mutableStateOf(true)
        private set

    fun setRising(context: Context, on: Boolean) { rising = on; save(context) }

    /** The alarm that is ringing now, for the screen that shows it. */
    val ringing = mutableStateOf<Alarm?>(null)

    /** Raised at every change of what rings next, so that a screen showing it is drawn again. */
    var revision by mutableIntStateOf(0)
        private set

    private var loaded = false

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.createDeviceProtectedStorageContext().getSharedPreferences(FILE, Context.MODE_PRIVATE)

    @Synchronized
    fun load(context: Context) {
        val p = prefs(context)
        // The copy in the app's own state wins where it differs — it differs after an import —
        // unless the alarms were changed while that state could not be written.
        val mirror = if (AppState.ready) AppState.string(MIRROR) else ""
        val own = p.getString(DATA, "").orEmpty()
        if (loaded && (mirror.isEmpty() || mirror == own)) return
        val data = if (mirror.isNotEmpty() && mirror != own && !p.getBoolean(UNMIRRORED, false)) mirror.also { p.edit().putString(DATA, it).apply() } else own
        parse(data)
        loaded = true
        if (AppState.ready && data.isNotEmpty() && AppState.string(MIRROR) != data) { AppState.set(MIRROR, data); p.edit().remove(UNMIRRORED).apply() }
    }

    private fun parse(data: String) {
        val o = runCatching { JSONObject(data) }.getOrNull() ?: JSONObject()
        val list = o.optJSONArray("alarms") ?: JSONArray()
        alarms.clear()
        alarms.addAll(List(list.length()) { Alarm.of(list.getJSONObject(it)) }.sortedBy { it.hour * 60 + it.minute })
        snoozeMinutes = o.optInt("snooze", 10).coerceIn(1, 60)
        silenceMinutes = o.optInt("silence", 10).coerceIn(1, 60)
        rising = o.optBoolean("rising", true)
    }

    private fun save(context: Context) {
        val data = JSONObject().put("alarms", JSONArray().apply { alarms.forEach { put(it.toJson()) } }).put("snooze", snoozeMinutes).put("silence", silenceMinutes).put("rising", rising).toString()
        val edit = prefs(context).edit().putString(DATA, data)
        if (AppState.ready) { AppState.set(MIRROR, data); edit.remove(UNMIRRORED) } else edit.putBoolean(UNMIRRORED, true)
        edit.apply()
    }

    fun put(context: Context, alarm: Alarm) {
        load(context)
        val at = alarms.indexOfFirst { it.id == alarm.id }
        if (at >= 0) alarms[at] = alarm else alarms.add(alarm)
        alarms.sortBy { it.hour * 60 + it.minute }
        save(context); schedule(context, "changed")
    }

    fun remove(context: Context, id: Int) {
        load(context)
        alarms.removeAll { it.id == id }
        val p = prefs(context)
        if (p.getInt(SNOOZE_ID, -1) == id) p.edit().remove(SNOOZE_AT).remove(SNOOZE_ID).apply()
        save(context); schedule(context, "removed")
    }

    fun newId(): Int = (alarms.maxOfOrNull { it.id } ?: 0) + 1

    fun setTimes(context: Context, snooze: Int, silence: Int) {
        snoozeMinutes = snooze.coerceIn(1, 60); silenceMinutes = silence.coerceIn(1, 60)
        save(context)
    }

    fun snooze(context: Context, alarm: Alarm) {
        prefs(context).edit().putLong(SNOOZE_AT, System.currentTimeMillis() + snoozeMinutes * 60_000L).putInt(SNOOZE_ID, alarm.id).apply()
        schedule(context, "snoozed")
    }

    fun clearSnooze(context: Context) {
        prefs(context).edit().remove(SNOOZE_AT).remove(SNOOZE_ID).apply()
    }

    /** What rings next: the moment and the alarm; null when nothing is set. */
    fun next(context: Context, now: Long = System.currentTimeMillis()): Pair<Long, Alarm>? {
        load(context)
        val from = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())
        val p = prefs(context)
        val set = alarms.filter { it.enabled }.map { it.next(from).toInstant().toEpochMilli() to it }.toMutableList()
        val snoozeAt = p.getLong(SNOOZE_AT, 0)
        if (snoozeAt > now) alarms.firstOrNull { it.id == p.getInt(SNOOZE_ID, -1) }?.let { set.add(snoozeAt to it) }
        return set.minByOrNull { it.first }
    }

    private fun fire(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, AlarmReceiver::class.java).setAction(ACTION_FIRE), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Hands the next ring to the system, as an alarm clock: exact, shown by the system, and let through Doze. */
    fun schedule(context: Context, why: String) {
        val app = context.applicationContext
        val manager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val p = prefs(app)
        // A ring that has just come due is on its way to the receiver; it is not written over at the start of the app.
        if (why == "app start" && p.getLong(NEXT_AT, 0).let { it != 0L && System.currentTimeMillis() - it in 0..60_000 }) return
        val next = next(app)
        revision++
        if (next == null) {
            manager.cancel(fire(app))
            p.edit().remove(NEXT_AT).remove(NEXT_ID).apply()
            Diag.trace(app, Diag.ALARM, "schedule ($why): nothing set")
            return
        }
        p.edit().putLong(NEXT_AT, next.first).putInt(NEXT_ID, next.second.id).apply()
        val show = PendingIntent.getActivity(app, 2, Intent(app, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val how = try {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(next.first, show), fire(app)); "alarm clock"
        } catch (e: SecurityException) {
            // Exact alarms are withheld from this app: the nearest the system still gives.
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.first, fire(app)); "inexact, exact alarms withheld"
        }
        Diag.trace(app, Diag.ALARM, "schedule ($why): #${next.second.id} at ${Instant.ofEpochMilli(next.first).atZone(ZoneId.systemDefault()).toLocalDateTime()} as $how")
    }

    /** What the system woke us for: the alarm whose time has come, or null when it woke us early or for nothing. */
    fun due(context: Context): Alarm? {
        load(context)
        val p = prefs(context)
        val at = p.getLong(NEXT_AT, 0)
        if (at == 0L || System.currentTimeMillis() < at - 30_000) return null
        val alarm = alarms.firstOrNull { it.id == p.getInt(NEXT_ID, -1) } ?: return null
        // A snooze is spent by ringing; an alarm set for once switches itself off.
        if (p.getInt(SNOOZE_ID, -1) == alarm.id) clearSnooze(context)
        if (alarm.days == 0 && alarm.enabled) {
            val at2 = alarms.indexOf(alarm)
            if (at2 >= 0) alarms[at2] = alarm.copy(enabled = false)
            save(context)
        }
        p.edit().remove(NEXT_AT).remove(NEXT_ID).apply()
        return alarm
    }
}
