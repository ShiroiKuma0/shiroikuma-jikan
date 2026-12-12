package shiroikuma.jikan.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import shiroikuma.jikan.R
import shiroikuma.jikan.sk.SkDivider
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi

/** The stopwatch's state, kept in the app's own state so that it runs on while the app is closed. */
object Stopwatch {
    private fun long(key: String) = AppState.string(key).toLongOrNull() ?: 0L
    val running: Boolean get() = AppState.bool(AppState.SW_RUNNING, false)
    val laps: List<Long> get() = AppState.list(AppState.SW_LAPS).mapNotNull { it.toLongOrNull() }

    /** The time on the stopwatch at the clock time [now], in milliseconds. */
    fun elapsed(now: Long): Long = long(AppState.SW_GATHERED) + if (running) (now - long(AppState.SW_STARTED)).coerceAtLeast(0) else 0

    fun start() {
        if (running) return
        AppState.set(AppState.SW_STARTED, System.currentTimeMillis().toString())
        AppState.set(AppState.SW_RUNNING, true)
    }

    fun stop() {
        if (!running) return
        AppState.set(AppState.SW_GATHERED, elapsed(System.currentTimeMillis()).toString())
        AppState.set(AppState.SW_RUNNING, false)
    }

    fun lap() = AppState.set(AppState.SW_LAPS, (laps + elapsed(System.currentTimeMillis())).map { it.toString() })

    fun reset() {
        AppState.set(AppState.SW_RUNNING, false)
        AppState.set(AppState.SW_GATHERED, "0")
        AppState.set(AppState.SW_LAPS, emptyList())
    }

    /** "12:34" below an hour, "1:02:03" from an hour on. */
    fun main(ms: Long): String {
        val s = ms / 1000
        return if (s >= 3600) "%d:%02d:%02d".format(Locale.ROOT, s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(Locale.ROOT, s / 60, s % 60)
    }

    /** The hundredths of the running second. */
    fun hundredths(ms: Long): String = "%02d".format(Locale.ROOT, ms / 10 % 100)
}

/**
 * The stopwatch, written as the big clock writes the time: minutes and seconds large, the
 * hundredths under them where the clock has its seconds. Under it the pills that run it, and
 * the laps, the newest first.
 */
@Composable
fun StopwatchScreen() {
    val running = Stopwatch.running
    val frame by rememberFrameTick()
    val elapsed = Stopwatch.elapsed(if (running) frame else System.currentTimeMillis())
    val laps = Stopwatch.laps
    val digits = fitStyle(clockFamily())
    Column(Modifier.fillMaxSize().background(SkUi.color(SkRole.CLOCK_GROUND))) {
        DigitsFace(FitLine(Stopwatch.main(elapsed), digits), FitLine(Stopwatch.hundredths(elapsed), digits), FitLine("", digits), Modifier.fillMaxWidth().weight(1f))
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
            if (running) SkPill(stringResource(R.string.sw_stop), main = true, icon = Icons.Rounded.Pause, iconTint = SkUi.color(SkRole.ICON_BLOCK)) { Stopwatch.stop() }
            else SkPill(stringResource(if (elapsed > 0) R.string.sw_resume else R.string.sw_start), main = true, icon = Icons.Rounded.PlayArrow, iconTint = SkUi.color(SkRole.ICON_CALL)) { Stopwatch.start() }
            SkPill(stringResource(R.string.sw_lap), icon = Icons.Rounded.Flag, iconTint = SkUi.color(SkRole.ICON_VIEW), enabled = running) { Stopwatch.lap() }
            SkPill(stringResource(R.string.sw_reset), icon = Icons.Rounded.RestartAlt, iconTint = SkUi.color(SkRole.ICON_CALL), enabled = !running && (elapsed > 0 || laps.isNotEmpty())) { Stopwatch.reset() }
        }
        if (laps.isNotEmpty()) {
            SkDivider()
            Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
                val size = SkUi.size(SkSize.LABEL_SIZE).sp
                laps.indices.reversed().forEach { i ->
                    val lap = laps[i] - if (i > 0) laps[i - 1] else 0L
                    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.sw_lap_number, i + 1), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = size, modifier = Modifier.width(96.dp))
                        Text(Stopwatch.main(lap) + "." + Stopwatch.hundredths(lap), color = SkUi.color(SkRole.TEXT_BODY), fontSize = size, fontFamily = FontFamily.Monospace)
                        Spacer(Modifier.weight(1f))
                        Text(Stopwatch.main(laps[i]) + "." + Stopwatch.hundredths(laps[i]), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = size, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }
    }
}
