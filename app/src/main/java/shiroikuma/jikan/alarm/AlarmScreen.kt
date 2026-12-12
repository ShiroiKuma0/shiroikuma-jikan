package shiroikuma.jikan.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Environment
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import shiroikuma.jikan.sk.skIndent
import shiroikuma.jikan.ui.AppState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import shiroikuma.jikan.R
import shiroikuma.jikan.sk.ActionRow
import shiroikuma.jikan.sk.NumberRow
import shiroikuma.jikan.sk.SkDialog
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkSwitch
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.skPillWidth
import shiroikuma.jikan.sk.SubHeader
import shiroikuma.jikan.sk.ToggleRow
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.clockFamily
import shiroikuma.jikan.ui.rememberSecondTick
import shiroikuma.jikan.ui.world.SkField

/** 白い熊 自由作業盤, which opens the phone's launch manager for us. */
private const val JIYU = "shiroikuma.jiyusagyoban"
/** Whether 白い熊 has confirmed the launch-manager setting, which the phone does not let an app read. */
private const val LAUNCH_SET = "alarm_launch_set"
private const val WEEKDAYS = 31
private const val WEEKEND = 96
private const val EVERY_DAY = 127

/** On which days an alarm rings, in words. */
@Composable
private fun daysText(days: Int): String = when (days) {
    0 -> stringResource(R.string.alarm_once)
    EVERY_DAY -> stringResource(R.string.alarm_every_day)
    WEEKDAYS -> stringResource(R.string.alarm_weekdays)
    WEEKEND -> stringResource(R.string.alarm_weekend)
    else -> {
        val locale = appLocale()
        DayOfWeek.entries.filter { days and (1 shl (it.value - 1)) != 0 }.joinToString(" ") { it.getDisplayName(TextStyle.SHORT, locale) }
    }
}

/** The alarm tab: what rings next, the alarms, and what the phone must allow for them to ring. */
@Composable
fun AlarmScreen() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Alarms.load(context) }
    var editing by remember { mutableStateOf<Alarm?>(null) }
    val now by rememberSecondTick()
    val minute = now / 60_000
    val revision = Alarms.revision
    val next = remember(revision, minute, Alarms.alarms.toList()) { Alarms.next(context, now) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            val line = if (next == null) stringResource(R.string.alarm_next_none) else {
                val left = ((next.first - now) / 60_000).coerceAtLeast(0)
                val at = Instant.ofEpochMilli(next.first).atZone(ZoneId.systemDefault())
                stringResource(R.string.alarm_next_at, at.dayOfWeek.getDisplayName(TextStyle.SHORT, appLocale()), "%02d:%02d".format(at.hour, at.minute), left / 60, left % 60)
            }
            Text(line, color = SkUi.color(SkRole.ALARM_NEXT), fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
            SkPill(stringResource(R.string.alarm_add), main = true, icon = Icons.Rounded.Add, iconTint = SkUi.color(SkRole.ICON_CALL)) {
                editing = Alarm(0, 7, 0)
            }
        }
        Alarms.alarms.forEach { alarm ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(SkUi.color(SkRole.LIST_DIVIDER)))
            Row(Modifier.fillMaxWidth().clickable { editing = alarm }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val ink = SkUi.color(if (alarm.enabled) SkRole.ALARM_TIME else SkRole.ALARM_TIME_OFF)
                Text("%02d:%02d".format(alarm.hour, alarm.minute), color = ink, fontFamily = clockFamily(), fontSize = (SkUi.size(SkSize.LABEL_SIZE) * 2.6f).sp, modifier = Modifier.padding(end = 12.dp))
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    if (alarm.label.isNotEmpty()) Text(alarm.label, color = ink, fontSize = SkUi.size(SkSize.LABEL_SIZE).sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(daysText(alarm.days), color = SkUi.color(if (alarm.enabled) SkRole.LIST_SECONDARY else SkRole.ALARM_TIME_OFF), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp)
                }
                SkSwitch(alarm.enabled, { Alarms.put(context, alarm.copy(enabled = it)) })
            }
        }
        if (Alarms.alarms.isEmpty()) Text(stringResource(R.string.alarm_none), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.padding(vertical = 12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(SkUi.color(SkRole.LIST_DIVIDER)))
        Setup(now / 2000)
    }
    editing?.let { EditDialog(it) { editing = null } }
}

/** What the phone must allow for an alarm to ring when the app is closed, each with its present state where the system tells it. */
@Composable
private fun Setup(tick: Long) {
    val context = LocalContext.current
    val pkg = context.packageName
    fun open(vararg intents: Intent) { intents.firstOrNull { runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess } }
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
    @Composable fun note(text: Int, @Suppress("UNUSED_PARAMETER") state: Boolean?) = stringResource(text)
    val notes = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    var asked by remember { mutableIntStateOf(0) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked++ }
    val notesOn = remember(tick, asked) { notes.areNotificationsEnabled() }
    val batteryOn = remember(tick) { power.isIgnoringBatteryOptimizations(pkg) }
    val exactOn = remember(tick) { Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms() }

    val launchMissing = stringResource(R.string.alarm_launch_missing)
    val launchOpening = stringResource(R.string.alarm_launch_opening)
    val launchError = stringResource(R.string.alarm_launch_error)
    val appLabel = stringResource(R.string.app_name)
    val launchSet = AppState.bool(LAUNCH_SET, false)
    val fullOn = remember(tick) { Build.VERSION.SDK_INT < 34 || notes.canUseFullScreenIntent() }
    // Only what is still to be done is shown; with everything allowed the whole block is gone.
    if (notesOn && batteryOn && launchSet && exactOn && fullOn) return
    SubHeader(stringResource(R.string.alarm_setup))
    if (!notesOn) State(false)
    if (!notesOn) ActionRow(stringResource(R.string.alarm_setup_notifications), Icons.Rounded.Notifications, description = note(R.string.alarm_setup_notifications_note, notesOn), descriptionWarns = !notesOn, level = 2, opens = true) {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED && asked == 0) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        else open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg), details)
    }
    if (!batteryOn) State(false)
    if (!batteryOn) ActionRow(stringResource(R.string.alarm_setup_battery), Icons.Rounded.BatteryChargingFull, SkRole.ICON_CALL, description = note(R.string.alarm_setup_battery_note, batteryOn), descriptionWarns = !batteryOn, level = 2, opens = true) {
        if (batteryOn) open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), details)
        else open(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$pkg")), Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), details)
    }
    if (!launchSet) State(null)
    if (!launchSet) ActionRow(stringResource(R.string.alarm_setup_autostart), Icons.Rounded.RocketLaunch, SkRole.ICON_SHARE, description = note(R.string.alarm_setup_autostart_note, null), level = 2, opens = true) {
        // No ordinary app may open the phone's launch manager, by name or by action. 白い熊 自由作業盤
        // can: its accessibility service drives the page, as it does for 白い熊 応用管理. The settings
        // page it starts from is brought to the front here, because a start of its own would open behind us.
        if (runCatching { context.packageManager.getPackageInfo(JIYU, 0) }.isFailure) { shiroikuma.jikan.sk.SkToast.show(launchMissing, long = true); open(details) }
        else {
            open(Intent().setClassName("com.android.settings", "com.android.settings.Settings\$AppAndNotificationDashboardActivity"))
            shiroikuma.jikan.sk.SkToast.show(String.format(launchOpening, appLabel))
            val app = context.applicationContext
            kotlin.concurrent.thread(name = "launch-manager") {
                val result = runCatching {
                    app.contentResolver.call(Uri.parse("content://$JIYU.automation"), "run_task", null, android.os.Bundle().apply {
                        putString("task", "起動マネージャーを開く"); putString("project", "アプリ起動")
                        putString("target_package", pkg); putString("target_label", appLabel)
                    })?.getString("result") ?: "ERROR:no answer"
                }.getOrElse { "ERROR:" + (it.message ?: it.javaClass.simpleName) }
                if (result.startsWith("ERROR:")) shiroikuma.jikan.sk.SkToast.show(String.format(launchError, result.removePrefix("ERROR:").trim()), long = true)
            }
        }
    }
    if (!launchSet) ToggleRow(stringResource(R.string.alarm_setup_autostart_done), launchSet, level = 2, icon = Icons.Rounded.RocketLaunch, tint = SkRole.ICON_SHARE) { AppState.set(LAUNCH_SET, it) }
    if (!exactOn) State(false)
    if (!exactOn) ActionRow(stringResource(R.string.alarm_setup_exact), Icons.Rounded.Schedule, description = note(R.string.alarm_setup_exact_note, false), descriptionWarns = true, level = 2, opens = true) {
        open(Intent("android.settings.REQUEST_SCHEDULE_EXACT_ALARM", Uri.parse("package:$pkg")), details)
    }
    if (!fullOn) {
        val full = false
        State(full)
        ActionRow(stringResource(R.string.alarm_setup_fullscreen), Icons.Rounded.Fullscreen, description = note(R.string.alarm_setup_fullscreen_note, full), descriptionWarns = !full, level = 2, opens = true) {
            open(Intent("android.settings.MANAGE_APP_USE_FULL_SCREEN_INTENT", Uri.parse("package:$pkg")), details)
        }
    }
}

/** The state of one thing the phone must allow, as a mark and a word above its row: allowed, not allowed, or — where the phone does not tell — not confirmed. */
@Composable
private fun State(state: Boolean?) {
    val role = when (state) { true -> SkRole.ALARM_STATE_OK; false -> SkRole.ALARM_STATE_NEEDED; null -> SkRole.ALARM_STATE_UNKNOWN }
    val size = SkUi.size(SkSize.LABEL_SIZE)
    Row(Modifier.padding(start = skIndent(2), top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(when (state) { true -> Icons.Rounded.CheckCircle; false -> Icons.Rounded.Error; null -> Icons.AutoMirrored.Rounded.HelpOutline }, null, tint = SkUi.color(role), modifier = Modifier.size((size * 1.25f).dp))
        Text(stringResource(when (state) { true -> R.string.alarm_state_ok; false -> R.string.alarm_state_needed; null -> R.string.alarm_state_unknown }),
            color = SkUi.color(role), fontSize = size.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp))
    }
}

/** A time typed as digits — 730, 0730 or 7:30 — and handed on as soon as it is a time of day. */
@Composable
internal fun TimeTyped(modifier: Modifier = Modifier, onTime: (Int, Int) -> Unit) {
    var text by remember { mutableStateOf("") }
    shiroikuma.jikan.ui.world.SkField(text, { typed ->
        text = typed.filter { it.isDigit() || it == ':' }.take(5)
        val digits = text.filter { it.isDigit() }
        val parsed = when {
            ':' in text -> text.split(':').takeIf { it.size == 2 && it[1].length == 2 }?.let { (it[0].toIntOrNull() ?: -1) to (it[1].toIntOrNull() ?: -1) }
            digits.length in 3..4 -> digits.dropLast(2).toInt() to digits.takeLast(2).toInt()
            else -> null
        }
        parsed?.let { (h, m) -> if (h in 0..23 && m in 0..59) onTime(h, m) }
    }, stringResource(R.string.time_type), modifier.width(190.dp), number = true)
}

/** One of the two numbers of the time: a wheel that turns without end, the chosen number large between two lines, its neighbours dim above and below. */
@Composable
internal fun Wheel(count: Int, initial: Int, onChange: (Int) -> Unit) {
    val item = 54.dp
    val state = rememberLazyListState(count * 500 + initial - 1)
    val px = with(LocalDensity.current) { item.toPx() }
    val centre by remember { derivedStateOf { state.firstVisibleItemIndex + 1 + if (state.firstVisibleItemScrollOffset > px / 2) 1 else 0 } }
    LaunchedEffect(centre) { onChange(centre % count) }
    val scope = rememberCoroutineScope()
    val base = SkUi.size(SkSize.LABEL_SIZE)
    LazyColumn(state = state, flingBehavior = rememberSnapFlingBehavior(state), modifier = Modifier.height(item * 3).width(104.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        items(count * 1000) { i ->
            val on = i == centre
            Box(Modifier.height(item).fillMaxWidth().clickable { scope.launch { state.animateScrollToItem((i - 1).coerceAtLeast(0)) } }, contentAlignment = Alignment.Center) {
                Text("%02d".format(i % count), color = SkUi.color(if (on) SkRole.ALARM_TIME else SkRole.ALARM_TIME_OFF), fontFamily = clockFamily(),
                    fontSize = (base * if (on) 2.8f else 1.6f).sp, maxLines = 1, softWrap = false)
            }
        }
    }
}

/** A sound of the phone, or a file: what the picker lists and an alarm keeps. */
private class Sound(val name: String, val uri: String)

private val AUDIO = setOf("mp3", "ogg", "oga", "opus", "m4a", "aac", "flac", "wav", "mid", "amr", "3gp")
private const val SOUND_DIR = "alarm_sound_dir"

/** Plays what is tapped in the picker, on the alarm's own volume, one sound at a time. */
private class Preview(private val context: Context) {
    private var player: MediaPlayer? = null
    fun play(uri: String) {
        stop()
        val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        val source = if (uri.isEmpty()) Settings.System.DEFAULT_ALARM_ALERT_URI else Uri.parse(uri)
        player = runCatching { MediaPlayer().apply { setAudioAttributes(attributes); setDataSource(context, source); prepare(); start() } }.getOrNull()
    }
    fun stop() { runCatching { player?.stop() }; runCatching { player?.release() }; player = null }
}

/** A row of a picker: an icon by what the row is, its name, and a mark on the chosen one. */
@Composable
private fun PickRow(name: String, icon: ImageVector, tint: SkRole, chosen: Boolean, onClick: () -> Unit) {
    val size = SkUi.size(SkSize.LABEL_SIZE)
    Row(Modifier.fillMaxWidth().clip(CircleShape).then(if (chosen) Modifier.border(skPillWidth(true), SkUi.color(SkRole.PILL_FRAME), CircleShape) else Modifier).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = SkUi.color(tint), modifier = Modifier.size((size * 1.25f).dp))
        Text(name, color = SkUi.color(SkRole.LIST_PRIMARY), fontSize = size.sp, fontWeight = if (chosen) FontWeight.Bold else null, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 10.dp))
        if (chosen) Icon(Icons.Rounded.CheckCircle, null, tint = SkUi.color(SkRole.ALARM_STATE_OK), modifier = Modifier.size((size * 1.25f).dp))
    }
}

/** The app's own sound picker: the phone's sounds in three groups, and a file from a directory. A tap chooses a sound and plays it. */
@Composable
private fun SoundDialog(current: Sound, onDismiss: () -> Unit, onChoose: (Sound) -> Unit) {
    val context = LocalContext.current
    val preview = remember { Preview(context.applicationContext) }
    DisposableEffect(Unit) { onDispose { preview.stop() } }
    var chosen by remember { mutableStateOf(current) }
    var browsing by remember { mutableStateOf(false) }
    val groups by produceState(emptyList<Pair<Int, List<Sound>>>()) {
        value = withContext(Dispatchers.IO) {
            listOf(R.string.alarm_sound_sub_alarm to RingtoneManager.TYPE_ALARM, R.string.alarm_sound_sub_ring to RingtoneManager.TYPE_RINGTONE, R.string.alarm_sound_sub_note to RingtoneManager.TYPE_NOTIFICATION).map { (title, type) ->
                title to runCatching {
                    val manager = RingtoneManager(context.applicationContext).apply { setType(type) }
                    val cursor = manager.cursor
                    List(cursor.count) { at -> cursor.moveToPosition(at); Sound(cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX).orEmpty(), manager.getRingtoneUri(at).toString()) }
                }.getOrDefault(emptyList())
            }
        }
    }
    fun pick(sound: Sound) { chosen = sound; preview.play(sound.uri) }
    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.alarm_sound_title), icon = Icons.Rounded.MusicNote, wide = true,
        buttons = {
            SkPill(stringResource(R.string.sk_cancel)) { onDismiss() }
            SkPill(stringResource(R.string.sk_ok), main = true) { onChoose(chosen) }
        },
    ) {
        val isFile = chosen.uri.startsWith("file:")
        Box(Modifier.padding(bottom = 6.dp)) {
            SkPill(if (isFile) stringResource(R.string.alarm_sound_file_chosen, chosen.name) else stringResource(R.string.alarm_sound_file), main = isFile, opens = true, icon = Icons.Rounded.FolderOpen, iconTint = SkUi.color(SkRole.ICON_SHARE)) { preview.stop(); browsing = true }
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
            item { PickRow(stringResource(R.string.alarm_sound_default), Icons.Rounded.Alarm, SkRole.TAB_ICON_ALARM, chosen.uri.isEmpty()) { pick(Sound("", "")) } }
            groups.forEach { (title, sounds) ->
                if (sounds.isNotEmpty()) {
                    item { SubHeader(stringResource(title), level = 0) }
                    items(sounds.size) { at -> val sound = sounds[at]; PickRow(sound.name, Icons.Rounded.MusicNote, SkRole.ICON_VIEW, chosen.uri == sound.uri) { pick(sound) } }
                }
            }
        }
    }
    if (browsing) FileDialog(chosen.takeIf { it.uri.startsWith("file:") }, preview, onDismiss = { preview.stop(); browsing = false }) { chosen = it; browsing = false }
}

/** The directory browser for a sound file: directories first, then the sound files of the directory; a tap on a file chooses and plays it. */
@Composable
private fun FileDialog(current: Sound?, preview: Preview, onDismiss: () -> Unit, onChoose: (Sound) -> Unit) {
    val context = LocalContext.current
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
    var allowed by remember { mutableStateOf(context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed = it }
    val root = remember { Environment.getExternalStorageDirectory() }
    var dir by remember { mutableStateOf(current?.let { Uri.parse(it.uri).path }?.let { File(it).parentFile }?.takeIf { it.isDirectory } ?: File(AppState.string(SOUND_DIR)).takeIf { it.isDirectory } ?: root) }
    var chosen by remember { mutableStateOf(current) }
    val entries by produceState(emptyList<File>(), dir, allowed) {
        value = withContext(Dispatchers.IO) {
            dir.listFiles().orEmpty().filter { !it.name.startsWith(".") && (it.isDirectory || it.extension.lowercase() in AUDIO) }
                .sortedWith(compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() })
        }
    }
    SkDialog(
        onDismiss = onDismiss, title = stringResource(R.string.alarm_sound_file_title), icon = Icons.Rounded.FolderOpen, iconTint = SkUi.color(SkRole.ICON_SHARE), wide = true,
        buttons = {
            SkPill(stringResource(R.string.sk_cancel)) { onDismiss() }
            SkPill(stringResource(R.string.sk_ok), main = true, enabled = chosen != null) { chosen?.let { AppState.set(SOUND_DIR, dir.path); preview.stop(); onChoose(it) } }
        },
    ) {
        if (!allowed) {
            Text(stringResource(R.string.alarm_sound_need_permission), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.padding(bottom = 6.dp))
            SkPill(stringResource(R.string.alarm_sound_allow), main = true, icon = Icons.Rounded.CheckCircle, iconTint = SkUi.color(SkRole.ICON_CALL)) { ask.launch(permission) }
        } else {
            Text(dir.path, color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(bottom = 4.dp))
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                if (dir != root && dir.parentFile != null) item { PickRow(stringResource(R.string.alarm_sound_up), Icons.Rounded.ArrowUpward, SkRole.ICON_VIEW, false) { dir.parentFile?.let { dir = it } } }
                items(entries.size) { at ->
                    val file = entries[at]
                    if (file.isDirectory) PickRow(file.name, Icons.Rounded.Folder, SkRole.ICON_SHARE, false) { dir = file }
                    else { val uri = Uri.fromFile(file).toString(); PickRow(file.name, Icons.Rounded.MusicNote, SkRole.ICON_VIEW, chosen?.uri == uri) { chosen = Sound(file.nameWithoutExtension, uri); preview.play(uri) } }
                }
                if (entries.isEmpty()) item { Text(stringResource(R.string.alarm_sound_no_files), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.padding(8.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditDialog(alarm: Alarm, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val isNew = alarm.id == 0
    var hour by remember { mutableIntStateOf(alarm.hour) }
    var minute by remember { mutableIntStateOf(alarm.minute) }
    var days by remember { mutableIntStateOf(alarm.days) }
    var label by remember { mutableStateOf(alarm.label) }
    var sound by remember { mutableStateOf(Sound(alarm.soundName, alarm.sound)) }
    var vibrate by remember { mutableStateOf(alarm.vibrate) }
    var picking by remember { mutableStateOf(false) }
    val leftText = stringResource(R.string.alarm_rings_in)
    SkDialog(
        onDismiss = onDismiss,
        title = stringResource(if (isNew) R.string.alarm_new else R.string.alarm_edit),
        icon = Icons.Rounded.Alarm, iconTint = SkUi.color(SkRole.TAB_ICON_ALARM), wide = true,
        buttons = {
            if (!isNew) SkPill(stringResource(R.string.alarm_delete), destructive = true, icon = Icons.Rounded.DeleteForever) { Alarms.remove(context, alarm.id); onDismiss() }
            SkPill(stringResource(R.string.sk_cancel)) { onDismiss() }
            SkPill(stringResource(R.string.alarm_save), main = true) {
                val saved = alarm.copy(id = if (isNew) Alarms.newId() else alarm.id, hour = hour, minute = minute, days = days, label = label.trim(), sound = sound.uri, soundName = sound.name, vibrate = vibrate, enabled = true)
                Alarms.put(context, saved)
                val left = (saved.next(java.time.ZonedDateTime.now()).toInstant().toEpochMilli() - System.currentTimeMillis()) / 60_000
                shiroikuma.jikan.sk.SkToast.show(String.format(leftText, left / 60, left % 60))
                onDismiss()
            }
        },
    ) {
        val line = SkUi.color(SkRole.ALARM_TIME)
        var wheels by remember { androidx.compose.runtime.mutableIntStateOf(0) }       // raised to set the wheels anew
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.drawBehind {
                val w = 1.25.dp.toPx()
                drawLine(line, Offset(0f, size.height / 3), Offset(size.width, size.height / 3), w)
                drawLine(line, Offset(0f, size.height * 2 / 3), Offset(size.width, size.height * 2 / 3), w)
            }, verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.runtime.key(wheels) { Wheel(24, if (wheels == 0) alarm.hour else hour) { hour = it } }
                Text(":", color = line, fontFamily = clockFamily(), fontSize = (SkUi.size(SkSize.LABEL_SIZE) * 2.8f).sp)
                androidx.compose.runtime.key(wheels) { Wheel(60, if (wheels == 0) alarm.minute else minute) { minute = it } }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) { TimeTyped { h, m -> hour = h; minute = m; wheels++ } }
        val locale = appLocale()
        @Composable fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
            val ink = SkUi.color(if (on) SkRole.ALARM_DAY_ON else SkRole.ALARM_DAY_OFF)
            Box(Modifier.clip(CircleShape).border(skPillWidth(on), ink, CircleShape).clickable(onClick = onClick).padding(horizontal = 11.dp, vertical = 7.dp), contentAlignment = Alignment.Center) {
                Text(text, color = ink, fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, fontWeight = if (on) FontWeight.Bold else null, maxLines = 1, softWrap = false)
            }
        }
        FlowRow(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Chip(stringResource(R.string.alarm_every_day), days == EVERY_DAY) { days = if (days == EVERY_DAY) 0 else EVERY_DAY }
            DayOfWeek.entries.forEach { day ->
                val bit = 1 shl (day.value - 1)
                Chip(day.getDisplayName(TextStyle.SHORT, locale), days and bit != 0) { days = days xor bit }
            }
        }
        Text(daysText(days), color = SkUi.color(SkRole.TEXT_NOTE), fontSize = SkUi.size(SkSize.NOTE_SIZE).sp, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        SkField(label, { label = it.take(60) }, stringResource(R.string.alarm_label_hint), Modifier.fillMaxWidth())
        Box(Modifier.padding(top = 8.dp)) {
            SkPill(stringResource(R.string.alarm_sound, sound.name.ifEmpty { stringResource(R.string.alarm_sound_default) }), opens = true, icon = Icons.Rounded.MusicNote, iconTint = SkUi.color(SkRole.ICON_VIEW)) { picking = true }
        }
        ToggleRow(stringResource(R.string.alarm_vibrate), vibrate, level = 0, icon = Icons.Rounded.Vibration) { vibrate = it }
    }
    if (picking) SoundDialog(sound, onDismiss = { picking = false }) { sound = it; picking = false }
}

/** The alarm's two lengths of time, on the UI page. */
@Composable
fun AlarmSettings() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { Alarms.load(context) }
    val minutes = stringResource(R.string.alarm_minutes_value)
    SubHeader(stringResource(R.string.chime_title))
    var chimeOn by remember { mutableStateOf(shiroikuma.jikan.chime.Chime.isOn(context)) }
    var chimeFrom by remember { mutableIntStateOf(shiroikuma.jikan.chime.Chime.fromHour(context)) }
    var chimeTo by remember { mutableIntStateOf(shiroikuma.jikan.chime.Chime.toHour(context)) }
    fun chime() = shiroikuma.jikan.chime.Chime.set(context, chimeOn, chimeFrom, chimeTo)
    val oclock = stringResource(R.string.chime_hour_value)
    ToggleRow(stringResource(R.string.chime_on), chimeOn, description = stringResource(R.string.chime_on_note), level = 2, icon = Icons.Rounded.Notifications, tint = SkRole.ICON_BLOCK) { chimeOn = it; chime() }
    NumberRow(stringResource(R.string.chime_from), chimeFrom, 7, 0, 23, 1, text = { String.format(oclock, it) }, level = 2, icon = Icons.Rounded.Schedule, onReset = { chimeFrom = 7; chime() }) { chimeFrom = it; chime() }
    NumberRow(stringResource(R.string.chime_to), chimeTo, 22, 0, 23, 1, text = { String.format(oclock, it) }, level = 2, icon = Icons.Rounded.Schedule, onReset = { chimeTo = 22; chime() }) { chimeTo = it; chime() }
    ActionRow(stringResource(R.string.chime_test), Icons.AutoMirrored.Rounded.VolumeUp, level = 2) { kotlin.concurrent.thread { runCatching { shiroikuma.jikan.chime.Chime.play(System.currentTimeMillis() + 3_000) } } }
    SubHeader(stringResource(R.string.tab_alarm))
    ToggleRow(stringResource(R.string.alarm_launch_confirmed), AppState.bool(LAUNCH_SET, false), description = stringResource(R.string.alarm_launch_confirmed_note), level = 2, icon = Icons.Rounded.RocketLaunch, tint = SkRole.ICON_SHARE) { AppState.set(LAUNCH_SET, it) }
    ToggleRow(stringResource(R.string.alarm_rising), Alarms.rising, description = stringResource(R.string.alarm_rising_note), level = 2, icon = Icons.AutoMirrored.Rounded.VolumeUp) { Alarms.setRising(context, it) }
    NumberRow(stringResource(R.string.alarm_snooze_length), Alarms.snoozeMinutes, 10, 1, 60, 1, text = { String.format(minutes, it) }, level = 2, icon = Icons.Rounded.Snooze,
        onReset = { Alarms.setTimes(context, 10, Alarms.silenceMinutes) }) { Alarms.setTimes(context, it, Alarms.silenceMinutes) }
    NumberRow(stringResource(R.string.alarm_silence_after), Alarms.silenceMinutes, 10, 1, 60, 1, text = { String.format(minutes, it) }, level = 2, icon = Icons.Rounded.TimerOff,
        onReset = { Alarms.setTimes(context, Alarms.snoozeMinutes, 10) }) { Alarms.setTimes(context, Alarms.snoozeMinutes, it) }
}

/** The sample of the UI page: the next-ring line, a time on and off, day marks on and off, the three states, and an answer block on the ringing screen's ground. */
@Composable
fun AlarmPreview() {
    val label = SkUi.size(SkSize.LABEL_SIZE)
    Column {
        Text(stringResource(R.string.alarm_next_at, java.time.DayOfWeek.MONDAY.getDisplayName(TextStyle.SHORT, appLocale()), "07:00", 8, 15), color = SkUi.color(SkRole.ALARM_NEXT), fontSize = label.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("07:00", color = SkUi.color(SkRole.ALARM_TIME), fontFamily = clockFamily(), fontSize = (label * 2.6f).sp, modifier = Modifier.padding(end = 14.dp))
            Text("22:30", color = SkUi.color(SkRole.ALARM_TIME_OFF), fontFamily = clockFamily(), fontSize = (label * 2.6f).sp, modifier = Modifier.padding(end = 14.dp))
            listOf(java.time.DayOfWeek.MONDAY to true, java.time.DayOfWeek.TUESDAY to false).forEach { (day, on) ->
                val ink = SkUi.color(if (on) SkRole.ALARM_DAY_ON else SkRole.ALARM_DAY_OFF)
                Box(Modifier.padding(end = 6.dp).clip(CircleShape).border(skPillWidth(on), ink, CircleShape).padding(horizontal = 11.dp, vertical = 6.dp)) {
                    Text(day.getDisplayName(TextStyle.SHORT, appLocale()), color = ink, fontSize = label.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        State(true); State(false); State(null)
        val shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp).background(SkUi.color(SkRole.ALARM_GROUND)).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.tab_alarm), color = SkUi.color(SkRole.ALARM_LABEL), fontSize = (label + 2).sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box(Modifier.clip(shape).background(SkUi.color(SkRole.ALARM_BUTTON_GROUND)).border(skPillWidth(true), SkUi.color(SkRole.ALARM_BUTTON_FRAME), shape).padding(horizontal = 22.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.alarm_dismiss), color = SkUi.color(SkRole.ALARM_BUTTON_TEXT), fontSize = (label + 8).sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
