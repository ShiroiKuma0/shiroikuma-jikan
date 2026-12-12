package shiroikuma.jikan.sk

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlin.concurrent.thread
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shiroikuma.jikan.R
import shiroikuma.jikan.diag.Diag

/**
 * Diagnostics: what the app has recorded, and what is done with it. The app records nothing yet,
 * so there is no switch here; each recording that is added gets its own, off by default, in a
 * sub-section by theme above "Recorded data".
 */
@Composable
internal fun DiagSection() {
    val context = LocalContext.current
    val app = context.applicationContext
    val scope = rememberCoroutineScope()
    var again by remember { mutableIntStateOf(0) }
    var inventory by remember { mutableStateOf<Diag.Inventory?>(null) }
    var confirmPurge by remember { mutableStateOf(false) }
    LaunchedEffect(again) { inventory = withContext(Dispatchers.IO) { Diag.inventory(app) } }
    // What is past its days goes when the page is left, as it does at every start.
    DisposableEffect(Unit) { onDispose { val days = SkUi.diagKeepDays; thread { Diag.cleanUp(app, days) } } }

    val nothing = stringResource(R.string.sk_diag_nothing)
    val exportFailed = stringResource(R.string.sk_diag_export_failed)
    val noShare = stringResource(R.string.sk_diag_no_share)
    val exportPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { Diag.exportTo(app, tree) } }.getOrNull()
            SkToast.show(result?.let { context.getString(R.string.sk_diag_exported, it.second, it.first) } ?: exportFailed, long = true)
        }
    }

    SubHeader(stringResource(R.string.sk_diag_sub_alarm))
    var alarmOn by remember { mutableStateOf(Diag.isOn(app, Diag.ALARM)) }
    ToggleRow(stringResource(R.string.sk_diag_alarm), alarmOn, description = stringResource(R.string.sk_diag_alarm_note), level = 2, icon = Icons.Rounded.Alarm, tint = SkRole.ICON_BLOCK) {
        Diag.setOn(app, Diag.ALARM, it); alarmOn = it; shiroikuma.jikan.diag.DiagNote.update(app); again++
    }
    SubHeader(stringResource(R.string.sk_diag_sub_data))
    val found = inventory
    val has = found != null && found.files > 0
    ValueRow(
        stringResource(R.string.sk_diag_stored),
        when {
            found == null -> "…"
            !has -> nothing
            else -> stringResource(R.string.sk_diag_stored_value, found.files, SkBackup.humanSize(found.bytes), found.firstDay, found.lastDay)
        },
        level = 2, icon = Icons.Rounded.Storage,
    )
    val everything = stringResource(R.string.sk_diag_keep_all)
    val daysText = stringResource(R.string.sk_diag_keep_days_value)
    NumberRow(
        stringResource(R.string.sk_diag_keep), SkUi.diagKeepDays, 0, 0, SkUi.DIAG_KEEP_MAX, 1,
        text = { if (it == 0) everything else String.format(daysText, it) }, level = 2, icon = Icons.Rounded.Event,
        onReset = { SkUi.storeDiagKeepDays(0) },
    ) { SkUi.storeDiagKeepDays(it) }
    ActionRow(stringResource(R.string.sk_diag_export), Icons.Rounded.SaveAlt, SkRole.ICON_SHARE, description = stringResource(R.string.sk_diag_export_note),
        level = 2, main = true, opens = true, enabled = has) { runCatching { exportPicker.launch(Diag.exportStart()) } }
    ActionRow(stringResource(R.string.sk_diag_share), Icons.Rounded.Share, SkRole.ICON_SHARE, description = stringResource(R.string.sk_diag_share_note),
        level = 2, opens = true, enabled = has) {
        val send = Diag.shareIntent(app)
        if (send == null || runCatching { context.startActivity(Intent.createChooser(send, null)) }.isFailure) SkToast.show(noShare, long = true)
    }
    ActionRow(stringResource(R.string.sk_diag_purge), Icons.Rounded.DeleteForever, description = stringResource(R.string.sk_diag_purge_note),
        level = 2, destructive = true, enabled = has) { confirmPurge = true }

    if (confirmPurge && found != null) {
        SkDialog(
            onDismiss = { confirmPurge = false },
            title = stringResource(R.string.sk_diag_purge),
            icon = Icons.Rounded.DeleteForever, iconTint = SkUi.color(SkRole.PILL_DESTRUCTIVE),
            warns = true,
            buttons = {
                SkPill(stringResource(R.string.sk_cancel)) { confirmPurge = false }
                SkPill(stringResource(R.string.sk_diag_purge_confirm), main = true, destructive = true) {
                    confirmPurge = false
                    scope.launch { withContext(Dispatchers.IO) { Diag.purge(app) }; again++ }
                }
            },
        ) {
            Text(stringResource(R.string.sk_diag_purge_ask, found.files, SkBackup.humanSize(found.bytes)))
            found.kinds.forEach { k ->
                Text(stringResource(R.string.sk_diag_purge_kind, k.kind, k.files, SkBackup.humanSize(k.bytes), k.firstDay, k.lastDay),
                    color = SkUi.color(SkRole.TEXT_NOTE), fontSize = noteSp())
            }
        }
    }
}
