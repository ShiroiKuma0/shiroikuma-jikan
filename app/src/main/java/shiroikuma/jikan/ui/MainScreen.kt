package shiroikuma.jikan.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The app's first screen: the tab bar and, under it, the open tab. A tap on a clock sets the bar
 * aside for bedside mode, in which the clock has the whole screen; a second tap brings it back.
 */
@Composable
fun MainScreen(bedside: Boolean, onBedside: (Boolean) -> Unit, onOpenUi: () -> Unit) {
    val tab = Tabs.current()
    val full = bedside && tab.isClock
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val room = maxHeight
    Column(Modifier.fillMaxSize()) {
        if (!full) FolderTabBar(room = room, onOpenUi = onOpenUi)
        // A swipe sideways, where the open tab does not use it itself, opens the tab beside it.
        val swipe = if (full) Modifier else Modifier.pointerInput(tab) {
            var run = 0f
            detectHorizontalDragGestures(onDragStart = { run = 0f }, onDragEnd = {
                val tabs = Tabs.visible()
                val at = tabs.indexOf(tab)
                val to = if (run <= -72.dp.toPx()) at + 1 else if (run >= 72.dp.toPx()) at - 1 else at
                if (at >= 0 && to != at && to in tabs.indices) Tabs.open(tabs[to])
            }) { _, dx -> run += dx }
        }
        Box(Modifier.fillMaxWidth().weight(1f).then(swipe)) {
            when (tab) {
                JikanTab.WORLD -> shiroikuma.jikan.ui.world.WorldScreen()
                JikanTab.NICHIJI -> NichijiScreen()
                JikanTab.ALARM -> shiroikuma.jikan.alarm.AlarmScreen()
                JikanTab.BIG -> ClockSurface(studio = false, bedside = full, awakeKey = AppState.BIG_AWAKE) { onBedside(!full) }
                JikanTab.STOPWATCH -> StopwatchScreen()
                JikanTab.TOOLS -> shiroikuma.jikan.ui.tools.ToolsScreen()
                JikanTab.KOYOMI -> shiroikuma.jikan.ui.koyomi.KoyomiScreen()
                JikanTab.SUMO -> shiroikuma.jikan.ui.koyomi.SumoScreen()
                JikanTab.WORK -> shiroikuma.jikan.ui.koyomi.WorkCalendarScreen()
                JikanTab.SVATKY -> shiroikuma.jikan.ui.koyomi.SvatkyScreen()
                JikanTab.SETTIME -> shiroikuma.jikan.ui.timeset.SetTimeScreen()
                JikanTab.WADOKEI -> shiroikuma.jikan.ui.sky.WadokeiScreen()
                JikanTab.SUNMOON -> shiroikuma.jikan.ui.sky.SunMoonScreen()
                JikanTab.STUDIO -> ClockSurface(studio = true, bedside = full, awakeKey = AppState.STUDIO_AWAKE) { onBedside(!full) }
            }
        }
    }
    }
}
