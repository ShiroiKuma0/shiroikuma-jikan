package shiroikuma.jikan.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateMapOf
import shiroikuma.jikan.sk.SkUi

/**
 * What the app remembers across closing: the open tab, the order of the tabs and which are shown,
 * and each tab's own view. One preferences file ("shiroikuma_jikan"), mirrored into Compose state;
 * it travels in Export / Import as a whole.
 */
object AppState {
    const val OPEN_TAB = "open_tab"
    const val TAB_ORDER = "tab_order"
    const val TABS_HIDDEN = "tabs_hidden"

    /** How a clock writes the time: 0 is 24-hour digits, 1 is 12-hour digits, 2 is Japanese text. */
    const val BIG_FORMAT = "big_format"
    const val BIG_SECONDS = "big_seconds"
    const val BIG_DATE = "big_date"
    const val STUDIO_FORMAT = "studio_format"
    const val STUDIO_SECONDS = "studio_seconds"
    const val STUDIO_DATE = "studio_date"
    const val BIG_AWAKE = "big_awake"

    // The stopwatch: whether it runs, the clock time it was last started at, the time gathered before that, and the laps' totals.
    const val SW_RUNNING = "sw_running"
    const val SW_STARTED = "sw_started"
    const val SW_GATHERED = "sw_gathered"
    const val SW_LAPS = "sw_laps"
    const val STUDIO_AWAKE = "studio_awake"
    const val BEDSIDE_SHIFT = "bedside_shift"
    const val BEDSIDE_DARK_SCREEN = "bedside_dark_screen"

    /** Which clock the screensaver shows: 0 the big clock, 1 the studio clock. */
    const val DREAM_CLOCK = "dream_clock"

    private var prefs: SharedPreferences? = null
    private val values = mutableStateMapOf<String, Any>()

    /** True once the app's own storage is open: only then is anything written. Between a restart and the first unlock it is not. */
    val ready: Boolean get() = prefs != null

    /** The same as [ready]: places, clocks and countdowns lie in the app's own storage only, which is locked until the first unlock. */
    val readable: Boolean get() = prefs != null

    /** The copy that +026 to +030 kept in device-protected storage. It is deleted at the first start with the storage open (白い熊, 2026-12-12). */
    private const val EARLY_PREFS = "shiroikuma_jikan_early"

    fun init(context: Context) {
        if (prefs != null) return
        if (!SkUi.unlocked(context)) return
        val p = context.applicationContext.getSharedPreferences(SkUi.APP_PREFS, Context.MODE_PRIVATE)
        prefs = p
        values.clear()
        p.all.forEach { (k, v) -> if (v != null) values[k] = v }
        runCatching { context.applicationContext.createDeviceProtectedStorageContext().deleteSharedPreferences(EARLY_PREFS) }
    }

    fun bool(key: String, default: Boolean): Boolean = values[key] as? Boolean ?: default
    fun int(key: String, default: Int): Int = values[key] as? Int ?: default
    fun string(key: String, default: String = ""): String = values[key] as? String ?: default
    fun list(key: String): List<String> = string(key).split(',').filter { it.isNotBlank() }

    fun set(key: String, value: Boolean) { values[key] = value; prefs?.edit()?.putBoolean(key, value)?.apply() }
    fun set(key: String, value: Int) { values[key] = value; prefs?.edit()?.putInt(key, value)?.apply() }
    fun set(key: String, value: String) { values[key] = value; prefs?.edit()?.putString(key, value)?.apply() }
    fun set(key: String, value: List<String>) = set(key, value.joinToString(","))

    fun remove(key: String) { values.remove(key); prefs?.edit()?.remove(key)?.apply() }
}
