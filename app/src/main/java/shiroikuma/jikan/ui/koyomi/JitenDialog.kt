package shiroikuma.jikan.ui.koyomi

import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shiroikuma.jikan.R
import shiroikuma.jikan.koyomi.Jiten
import shiroikuma.jikan.sk.SkDialog
import shiroikuma.jikan.sk.SkDivider
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.skPillWidth
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.headingFamily

/** The lists a tap on a word of the old calendar or the old hours opens. */
enum class JitenList(val title: Int, val parts: List<Pair<Int?, List<Jiten.Entry>>>) {
    MONTHS(R.string.jiten_months, listOf(null to Jiten.MONTHS)),
    SIGNS(R.string.jiten_signs, listOf(null to Jiten.SIGNS)),
    ROKUYO(R.string.jiten_rokuyo, listOf(null to Jiten.ROKUYO)),
    KANSHI(R.string.jiten_kanshi, listOf(R.string.jiten_stems to Jiten.STEMS, R.string.jiten_branches to Jiten.BRANCHES)),
    SEKKI(R.string.jiten_sekki, listOf(null to Jiten.SEKKI)),
    CHOKU(R.string.jiten_choku, listOf(null to Jiten.CHOKU)),
    KO(R.string.jiten_ko, listOf(null to Jiten.KO)),
}

/** A word with its reading above it, as furigana. */
@Composable
internal fun Ruby(kanji: String, reading: String, size: Int, modifier: Modifier = Modifier, bold: Boolean = true) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(reading, color = SkUi.color(SkRole.KOYOMI_READING), fontSize = (size * 0.42f).coerceAtLeast(10f).sp, maxLines = 1)
        Text(kanji, color = SkUi.color(SkRole.KOYOMI_TITLE), fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontFamily = headingFamily(), maxLines = 1)
    }
}

/**
 * One of the lists, nearly as tall as the screen: every word with its reading and a line on what
 * it means, copied by a long touch; the words of [current] — places in the list as a whole — are framed, and the list opens on the first of them.
 */
@Composable
fun JitenDialog(list: JitenList, current: Set<Int>, onDismiss: () -> Unit) {
    val language = appLocale().language
    val label = SkUi.size(SkSize.LABEL_SIZE)
    // Flattened: a heading where a part has one, then its words, each with its place in the whole.
    val rows = ArrayList<Triple<Int?, Jiten.Entry?, Int>>()
    var n = 0
    list.parts.forEach { (heading, entries) -> if (heading != null) rows += Triple(heading, null, -1); entries.forEach { rows += Triple(null, it, n++) } }
    val first = rows.indexOfFirst { it.third in current }.coerceAtLeast(0)
    val state = rememberLazyListState((first - 2).coerceAtLeast(0))
    val shape = RoundedCornerShape(14.dp)
    val copy = shiroikuma.jikan.sk.rememberCopy()
    SkDialog(onDismiss = onDismiss, title = stringResource(list.title), icon = Icons.AutoMirrored.Rounded.MenuBook, wide = true, buttons = { SkPill(stringResource(R.string.sk_close)) { onDismiss() } }) {
        LazyColumn(Modifier.fillMaxWidth().height((LocalConfiguration.current.screenHeightDp * 0.72f).dp), state = state) {
            itemsIndexed(rows) { i, (heading, entry, place) ->
                if (heading != null) Text(stringResource(heading), color = SkUi.color(SkRole.KOYOMI_SEKKI), fontSize = (label + 1).sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp, bottom = 4.dp))
                else if (entry != null) {
                    val on = place in current
                    if (!on && i > 0 && rows[i - 1].second != null && rows[i - 1].third !in current) SkDivider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).pointerInput(entry) { detectTapGestures(onLongPress = { copy(entry.kanji + "（" + entry.reading + "）" + entry.note(language).let { n -> if (n.isEmpty()) "" else " " + n }) }) }.then(if (on) Modifier.border(skPillWidth(true), SkUi.color(SkRole.PILL_FRAME), shape) else Modifier).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Ruby(entry.kanji, entry.reading, label + 12, Modifier.widthIn(min = 118.dp))
                        val note = entry.note(language)
                        if (note.isNotEmpty()) Text(note, color = SkUi.color(SkRole.DIALOG_TEXT), fontSize = label.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.padding(start = 12.dp).weight(1f))
                    }
                }
            }
        }
    }
}
