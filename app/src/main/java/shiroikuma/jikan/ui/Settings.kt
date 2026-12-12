package shiroikuma.jikan.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import shiroikuma.jikan.R
import shiroikuma.jikan.sk.ActionRow
import shiroikuma.jikan.sk.RowNote
import shiroikuma.jikan.sk.SkDialog
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkToast
import shiroikuma.jikan.sk.SubHeader
import shiroikuma.jikan.sk.ToggleRow

/** The rows of the UI page's "Tabs" section that are not colours or measures: which tabs show, and their order. */
@Composable
internal fun TabsSettings() {
    RowNote(stringResource(R.string.tabs_note))
    SubHeader(stringResource(R.string.tabs_shown))
    val hidden = Tabs.hidden()
    val shownCount = JikanTab.entries.count { it.key !in hidden }
    ActionRow(stringResource(R.string.tabs_show_all), Icons.Rounded.Visibility, SkRole.ICON_CALL, description = stringResource(R.string.tabs_show_all_note)) { Tabs.showAll() }
    JikanTab.entries.forEach { tab ->
        val shown = tab.key !in hidden
        ToggleRow(stringResource(tab.label), shown, level = 2, icon = tab.icon, tint = tab.tint) { on ->
            // The last tab stays: a bar with none would leave nothing to open.
            if (on || shownCount > 1) Tabs.setShown(tab, on)
        }
    }
    ActionRow(stringResource(R.string.tabs_reset_order), Icons.Rounded.RestartAlt, SkRole.ICON_CALL, description = stringResource(R.string.tabs_reset_order_note)) {
        AppState.remove(AppState.TAB_ORDER)
    }
}

/** A choice of one among few: every option a full-width pill, the chosen one the thick one. */
@Composable
internal fun ChoiceRow(title: Int, options: List<Int>, chosen: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, level: Int = 2, onChoose: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ActionRow(stringResource(R.string.choice_row, stringResource(title), stringResource(options[chosen.coerceIn(options.indices)])), icon, level = level, opens = true) { open = true }
    if (open) {
        SkDialog(onDismiss = { open = false }, title = stringResource(title), icon = icon, buttons = { SkPill(stringResource(R.string.sk_cancel)) { open = false } }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEachIndexed { i, label ->
                    SkPill(stringResource(label), main = i == chosen, fillWidth = true) { onChoose(i); open = false }
                }
            }
        }
    }
}

/** The rows of the UI page's "Clocks" section that are not colours or measures. */
@Composable
internal fun ClocksSettings() {
    val context = LocalContext.current
    SubHeader(stringResource(R.string.tab_big))
    ChoiceRow(R.string.clock_format, listOf(R.string.clock_format_24, R.string.clock_format_12, R.string.clock_format_words), AppState.int(AppState.BIG_FORMAT, 0), Icons.Rounded.Schedule) {
        AppState.set(AppState.BIG_FORMAT, it)
    }
    ToggleRow(stringResource(R.string.clock_seconds), AppState.bool(AppState.BIG_SECONDS, true), level = 2, icon = Icons.Rounded.Timer) { AppState.set(AppState.BIG_SECONDS, it) }
    ToggleRow(stringResource(R.string.clock_date), AppState.bool(AppState.BIG_DATE, true), level = 2, icon = Icons.Rounded.Event) { AppState.set(AppState.BIG_DATE, it) }
    ToggleRow(stringResource(R.string.clock_awake), AppState.bool(AppState.BIG_AWAKE, false), description = stringResource(R.string.clock_awake_note), level = 2,
        icon = Icons.Rounded.Lightbulb) { AppState.set(AppState.BIG_AWAKE, it) }

    SubHeader(stringResource(R.string.tab_studio))
    ChoiceRow(R.string.clock_format, listOf(R.string.clock_format_24, R.string.clock_format_12), AppState.int(AppState.STUDIO_FORMAT, 0), Icons.Rounded.Schedule) {
        AppState.set(AppState.STUDIO_FORMAT, it)
    }
    ToggleRow(stringResource(R.string.clock_seconds), AppState.bool(AppState.STUDIO_SECONDS, true), level = 2, icon = Icons.Rounded.Timer) { AppState.set(AppState.STUDIO_SECONDS, it) }
    ToggleRow(stringResource(R.string.clock_date), AppState.bool(AppState.STUDIO_DATE, false), level = 2, icon = Icons.Rounded.Event) { AppState.set(AppState.STUDIO_DATE, it) }
    ToggleRow(stringResource(R.string.clock_awake), AppState.bool(AppState.STUDIO_AWAKE, false), description = stringResource(R.string.clock_awake_note), level = 2,
        icon = Icons.Rounded.Lightbulb) { AppState.set(AppState.STUDIO_AWAKE, it) }

    SubHeader(stringResource(R.string.bedside_title))
    RowNote(stringResource(R.string.bedside_note), level = 2)
    ToggleRow(stringResource(R.string.bedside_shift), AppState.bool(AppState.BEDSIDE_SHIFT, true), description = stringResource(R.string.bedside_shift_note), level = 2,
        icon = Icons.Rounded.OpenWith) { AppState.set(AppState.BEDSIDE_SHIFT, it) }
    ToggleRow(stringResource(R.string.bedside_dark_screen), AppState.bool(AppState.BEDSIDE_DARK_SCREEN, false), description = stringResource(R.string.bedside_dark_screen_note), level = 2,
        icon = Icons.Rounded.Brightness2) { AppState.set(AppState.BEDSIDE_DARK_SCREEN, it) }

    SubHeader(stringResource(R.string.dream_title))
    RowNote(stringResource(R.string.dream_note), level = 2)
    ChoiceRow(R.string.dream_clock, listOf(R.string.tab_big, R.string.tab_studio), AppState.int(AppState.DREAM_CLOCK, 0), Icons.Rounded.Bedtime) { AppState.set(AppState.DREAM_CLOCK, it) }
    val missing = stringResource(R.string.dream_settings_missing)
    ActionRow(stringResource(R.string.dream_settings), Icons.Rounded.Wallpaper, description = stringResource(R.string.dream_settings_note), level = 2, opens = true) {
        try { context.startActivity(Intent(Settings.ACTION_DREAM_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        catch (_: ActivityNotFoundException) { SkToast.show(missing, long = true) }
    }
}

/** The big clock, small: what the colours and the font of the section change. */
@Composable
internal fun ClocksPreview() {
    Box(Modifier.fillMaxWidth().height(130.dp)) { ClockSurface(studio = false, bedside = false) }
}
