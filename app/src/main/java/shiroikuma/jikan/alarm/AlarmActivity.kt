package shiroikuma.jikan.alarm

import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Text
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import shiroikuma.jikan.R
import shiroikuma.jikan.sk.SkLanguage
import shiroikuma.jikan.sk.SkPill
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkSize
import shiroikuma.jikan.sk.SkTheme
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.ui.DigitsFace
import shiroikuma.jikan.ui.FitLine
import shiroikuma.jikan.ui.appLocale
import shiroikuma.jikan.ui.clockFamily
import shiroikuma.jikan.ui.dateLine
import shiroikuma.jikan.ui.fitStyle
import shiroikuma.jikan.ui.headingFamily
import shiroikuma.jikan.ui.rememberSecondTick
import shiroikuma.jikan.ui.timeLine
import shiroikuma.jikan.ui.zoned

/** The ringing alarm, over the lock screen: the time, what the alarm is called, and its two answers. */
class AlarmActivity : ComponentActivity() {
    // Before the first unlock the stored language cannot be read; the system's is used then.
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(runCatching { SkLanguage.wrap(newBase) }.getOrDefault(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        SkUi.init(this)
        window.setBackgroundDrawable(ColorDrawable(SkUi.argb(SkRole.ALARM_GROUND)))
        fun answer(action: String) = startService(Intent(this, AlarmService::class.java).setAction(action))
        setContent {
            SkTheme {
                val alarm = Alarms.ringing.value
                LaunchedEffect(alarm) { if (alarm == null) finish() }
                val now by rememberSecondTick()
                val time = zoned(now)
                val digits = fitStyle(clockFamily())
                val words = fitStyle(headingFamily(), FontWeight.Bold)
                val label = alarm?.label.orEmpty().ifEmpty { stringResource(R.string.tab_alarm) }
                val stop: @Composable (Modifier) -> Unit = { m -> Answer(stringResource(R.string.alarm_dismiss), Icons.Rounded.AlarmOff, m) { answer(AlarmService.DISMISS) } }
                val snooze: @Composable (Modifier) -> Unit = { m -> Answer(stringResource(R.string.alarm_snooze_for, Alarms.snoozeMinutes), Icons.Rounded.Snooze, m) { answer(AlarmService.SNOOZE) } }
                val name: @Composable () -> Unit = {
                    Text(label, color = SkUi.color(SkRole.ALARM_LABEL), fontSize = (SkUi.size(SkSize.HEADING_SIZE) + 8).sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
                val face: @Composable (Modifier) -> Unit = { m -> DigitsFace(FitLine(timeLine(time, 0), digits), FitLine("", digits), FitLine(dateLine(time, appLocale()), words), m) }
                BoxWithConstraints(Modifier.fillMaxSize().background(SkUi.color(SkRole.ALARM_GROUND)).systemBarsPadding().padding(12.dp)) {
                    val tall = maxHeight
                    if (maxWidth > tall) {
                        // Lying on its side: the clock from top to bottom in the middle, an answer on either side of it.
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            snooze(Modifier.fillMaxHeight().weight(0.22f))
                            Column(Modifier.fillMaxHeight().weight(0.56f), horizontalAlignment = Alignment.CenterHorizontally) { name(); face(Modifier.fillMaxWidth().weight(1f)) }
                            stop(Modifier.fillMaxHeight().weight(0.22f))
                        }
                    } else {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                            name()
                            face(Modifier.fillMaxWidth().weight(1f))
                            Row(Modifier.fillMaxWidth().height(tall * 0.28f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                snooze(Modifier.fillMaxHeight().weight(1f))
                                stop(Modifier.fillMaxHeight().weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent) }
}

/** One of the two answers to a ringing alarm: a large framed block with rounded corners, its bold words as large as the block lets them be. */
@Composable
private fun Answer(text: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    val ink = SkUi.color(SkRole.ALARM_BUTTON_TEXT)
    val measurer = rememberTextMeasurer()
    val family = headingFamily()
    BoxWithConstraints(modifier.clip(shape).background(SkUi.color(SkRole.ALARM_BUTTON_GROUND)).border(shiroikuma.jikan.sk.skPillWidth(true), SkUi.color(SkRole.ALARM_BUTTON_FRAME), shape).clickable(onClick = onClick).padding(10.dp), contentAlignment = Alignment.Center) {
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val glyph = minOf(maxWidth, maxHeight) * 0.26f
        val room = h - with(LocalDensity.current) { glyph.toPx() }.toInt()
        // The largest size at which every word stays whole on its line and all lines fit under the icon.
        val size = remember(text, w, h, family) {
            val words = text.split(' ')
            (200 downTo 12 step 2).firstOrNull { sp ->
                val style = TextStyle(fontSize = sp.sp, lineHeight = (sp * 1.1f).sp, fontWeight = FontWeight.Bold, fontFamily = family, letterSpacing = 0.sp)
                // A twentieth of the width is kept free, so that a word that just fits is never broken by rounding.
                words.all { measurer.measure(it, style, softWrap = false, maxLines = 1).size.width <= w * 0.95f } &&
                    measurer.measure(text, style, constraints = Constraints(maxWidth = w)).let { it.size.height <= room && it.lineCount <= words.size }
            } ?: 12
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(glyph))
            Text(text, style = TextStyle(color = ink, fontSize = size.sp, lineHeight = (size * 1.1f).sp, fontWeight = FontWeight.Bold, fontFamily = family, letterSpacing = 0.sp, textAlign = TextAlign.Center))
        }
    }
}
