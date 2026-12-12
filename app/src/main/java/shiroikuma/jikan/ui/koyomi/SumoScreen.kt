package shiroikuma.jikan.ui.koyomi

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import shiroikuma.jikan.R
import shiroikuma.jikan.koyomi.Sumo
import shiroikuma.jikan.sk.SkDivider
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.rememberSecondTick

/** 大相撲: a month with what Sumō has on each day, and under it the month's entries in full. A tap on an entry opens its description. */
@Composable
fun SumoScreen() {
    val locale = appLocale()
    val now by rememberSecondTick()
    val today = remember(now / 60_000) { LocalDate.now() }
    var month by remember { mutableStateOf(YearMonth.from(LocalDate.now())) }
    var chosen by remember { mutableStateOf(LocalDate.now()) }
    var open by remember { mutableStateOf<List<Sumo.Event>?>(null) }
    open?.let { SumoDialog(it) { open = null } }
    val version = SumoStore.version
    val entries = remember(month, version) { Sumo.all().filterKeys { YearMonth.from(it) == month }.toSortedMap() }
    val update = rememberSumoUpdate()
    val label = SkUi.size(SkSize.LABEL_SIZE)
    val stamp = remember(locale) { DateTimeFormatter.ofPattern(when (locale.language) { "ja" -> "M月d日（E）"; "cs" -> "EEE d. M."; else -> "EEE d MMM" }, locale) }

    val dateWidth = stampWidth(stamp, label)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp)) {
        PeriodBar(monthTitle(month, locale), { month = month.minusMonths(1) }) { month = month.plusMonths(1) }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            SkPill(stringResource(R.string.koyomi_today), main = true, icon = Icons.Rounded.Today, iconTint = SkUi.color(SkRole.ICON_CALL)) { month = YearMonth.from(today); chosen = today }
            Spacer(Modifier.width(8.dp))
            SkPill(stringResource(if (SumoStore.busy) R.string.koyomi_sumo_busy else R.string.koyomi_sumo_update), icon = Icons.Rounded.CloudDownload, iconTint = SkUi.color(SkRole.ICON_CALL), enabled = !SumoStore.busy, onClick = update)
        }
        val weekStart = weekStart()
        WeekdayLine(weekStart)
        MonthSquares(month, weekStart) { date, inMonth ->
            val events = remember(date, version) { Sumo.on(date) }
            DaySquare(date, inMonth, date == today, date == chosen, dayRole(date.dayOfWeek, false), { chosen = date; if (!inMonth) month = YearMonth.from(date); if (events.isNotEmpty()) open = events }) {
                events.take(3).forEach { e ->
                    Text(e.word(locale.language), color = SkUi.color(if (inMonth) SkRole.KOYOMI_SUMO else SkRole.KOYOMI_OTHER), fontSize = (label - 4).sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, textAlign = TextAlign.Center)
                }
                // A square without an entry is as tall as one with one line.
                if (events.isEmpty()) Text("", fontSize = (label - 4).sp, maxLines = 1)
            }
        }
        Spacer(Modifier.padding(top = 10.dp))
        if (entries.isEmpty()) Text(stringResource(R.string.sumo_none), color = SkUi.color(SkRole.KOYOMI_SMALL), fontSize = label.sp, modifier = Modifier.padding(8.dp))
        entries.forEach { (date, events) ->
            events.forEach { e ->
                Row(Modifier.fillMaxWidth().clickable { chosen = date; open = listOf(e) }.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(date.format(stamp), color = SkUi.color(dayRole(date.dayOfWeek, false)), fontSize = label.sp, maxLines = 1, softWrap = false, modifier = Modifier.width(dateWidth))
                    Text(e.name(locale.language), color = SkUi.color(SkRole.KOYOMI_SUMO), fontSize = label.sp, fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.weight(1f))
                    Text("›", color = SkUi.color(SkRole.KOYOMI_SMALL), fontSize = label.sp)
                }
                SkDivider()
            }
        }
    }
}
