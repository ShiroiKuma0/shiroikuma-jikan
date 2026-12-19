package shiroikuma.jikan.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTimeFilled
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Update
import androidx.compose.ui.graphics.vector.ImageVector
import shiroikuma.jikan.R
import shiroikuma.jikan.sk.SkRole

/** The tabs this build has. A tab arrives with the stage that builds its screen. */
enum class JikanTab(val key: String, @StringRes val label: Int, val icon: ImageVector, val tint: SkRole) {
    WORLD("world", R.string.tab_world, Icons.Rounded.Public, SkRole.TAB_ICON_WORLD),
    NICHIJI("nichiji", R.string.tab_nichiji, Icons.Rounded.Today, SkRole.TAB_ICON_NICHIJI),
    ALARM("alarm", R.string.tab_alarm, Icons.Rounded.Alarm, SkRole.TAB_ICON_ALARM),
    BIG("big", R.string.tab_big, Icons.Rounded.AccessTimeFilled, SkRole.TAB_ICON_BIG),
    STUDIO("studio", R.string.tab_studio, Icons.Rounded.Timelapse, SkRole.TAB_ICON_STUDIO),
    STOPWATCH("stopwatch", R.string.tab_stopwatch, Icons.Rounded.Timer, SkRole.TAB_ICON_STOPWATCH),
    KOYOMI("koyomi", R.string.tab_koyomi, Icons.Rounded.CalendarMonth, SkRole.TAB_ICON_KOYOMI),
    WADOKEI("wadokei", R.string.tab_wadokei, Icons.Rounded.Brightness4, SkRole.TAB_ICON_WADOKEI),
    SUNMOON("sunmoon", R.string.tab_sunmoon, Icons.Rounded.NightsStay, SkRole.TAB_ICON_SUNMOON),
    TOOLS("tools", R.string.tab_tools, Icons.Rounded.Handyman, SkRole.TAB_ICON_TOOLS),
    SUMO("sumo", R.string.tab_sumo, Icons.Rounded.SportsKabaddi, SkRole.TAB_ICON_SUMO),
    WORK("work", R.string.tab_work, Icons.Rounded.Work, SkRole.TAB_ICON_WORK),
    SVATKY("svatky", R.string.tab_svatky, Icons.Rounded.Celebration, SkRole.TAB_ICON_SVATKY),
    SETTIME("settime", R.string.tab_settime, Icons.Rounded.Update, SkRole.TAB_ICON_SETTIME);

    val isClock: Boolean get() = this == BIG || this == STUDIO
}

object Tabs {
    /** Every tab in the stored order; one this build has gained goes to the end. */
    fun ordered(): List<JikanTab> {
        val byKey = JikanTab.entries.associateBy { it.key }
        val stored = AppState.list(AppState.TAB_ORDER).mapNotNull { byKey[it] }.distinct()
        return stored + JikanTab.entries.filter { it !in stored }
    }

    fun hidden(): Set<String> = AppState.list(AppState.TABS_HIDDEN).toSet()

    /** The tabs of the bar. Never empty: with every tab hidden the first one shows. */
    fun visible(): List<JikanTab> {
        val hidden = hidden()
        val all = ordered()
        return all.filter { it.key !in hidden }.ifEmpty { all.take(1) }
    }

    /** The open tab; the first of the bar while none is stored or the stored one is hidden. */
    fun current(): JikanTab {
        val shown = visible()
        val key = AppState.string(AppState.OPEN_TAB)
        return shown.firstOrNull { it.key == key } ?: shown.first()
    }

    fun open(tab: JikanTab) = AppState.set(AppState.OPEN_TAB, tab.key)

    /** Stores the bar's new order; the hidden tabs keep their places after the shown ones. */
    fun storeVisibleOrder(shown: List<JikanTab>) =
        AppState.set(AppState.TAB_ORDER, (shown + ordered().filter { it !in shown }).map { it.key })

    /** Every tab back in the bar. */
    fun showAll() = AppState.remove(AppState.TABS_HIDDEN)

    fun setShown(tab: JikanTab, shown: Boolean) {
        val hidden = hidden()
        AppState.set(AppState.TABS_HIDDEN, (if (shown) hidden - tab.key else hidden + tab.key).toList())
    }
}
