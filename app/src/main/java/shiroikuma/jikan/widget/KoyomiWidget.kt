package shiroikuma.jikan.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.widget.RemoteViews
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import shiroikuma.jikan.MainActivity
import shiroikuma.jikan.R
import shiroikuma.jikan.jtext.JapaneseText
import shiroikuma.jikan.koyomi.Holidays
import shiroikuma.jikan.koyomi.Koyomi
import shiroikuma.jikan.sk.SkLanguage
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkUi

/**
 * 時間's own widget: today in the old calendar — the date, the 旧暦 day under its month's old name,
 * 六曜, the day's 干支 and the 節気 or 候, and a holiday or 暦注 where the day has one.
 *
 * It changes once a day, so it is drawn here; what ticks is drawn by 白い熊 自由作業盤. The whole
 * widget is one picture painted from the colour roles, redrawn at midnight, when the clock or the
 * zone is set, after a restart and when the app is left.
 */
class KoyomiWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { draw(context, manager, it) }
        schedule(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = draw(context, manager, id)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == REFRESH) updateAll(context)
    }

    companion object {
        const val REFRESH = "shiroikuma.jikan.widget.REFRESH"
        private var table: Map<LocalDate, String>? = null

        /** Every placed widget anew, and the next midnight asked for. Nothing happens while none is placed. */
        fun updateAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, KoyomiWidget::class.java))
                if (ids.isEmpty()) return
                ids.forEach { draw(context, manager, it) }
                schedule(context)
            }
        }

        private fun schedule(context: Context) {
            val at = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 5_000
            val intent = PendingIntent.getBroadcast(context, 0, Intent(context, KoyomiWidget::class.java).setAction(REFRESH), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            // The phone is not woken for it: the picture is right again as soon as the screen can be seen.
            runCatching { alarms.setExact(AlarmManager.RTC, at, intent) }.onFailure { runCatching { alarms.set(AlarmManager.RTC, at, intent) } }
        }

        private fun draw(context: Context, manager: AppWidgetManager, id: Int) {
            runCatching {
                SkUi.init(context)
                val options = manager.getAppWidgetOptions(id)
                val density = context.resources.displayMetrics.density
                val portrait = context.resources.configuration.orientation != Configuration.ORIENTATION_LANDSCAPE
                val widthDp = options.getInt(if (portrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).takeIf { it > 0 } ?: 250
                val heightDp = options.getInt(if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).takeIf { it > 0 } ?: 110
                // A picture handed to the launcher must stay small: past a million and a half points it is scaled down.
                var w = widthDp * density; var h = heightDp * density
                val over = w * h / 1_500_000f
                if (over > 1f) { val s = kotlin.math.sqrt(over); w /= s; h /= s }
                val views = RemoteViews(context.packageName, R.layout.widget_koyomi)
                views.setImageViewBitmap(R.id.widget_image, render(context, w.toInt().coerceAtLeast(64), h.toInt().coerceAtLeast(48), LocalDate.now()))
                val open = Intent(context, MainActivity::class.java).putExtra(MainActivity.OPEN_KOYOMI, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                views.setOnClickPendingIntent(R.id.widget_image, PendingIntent.getActivity(context, 1, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                manager.updateAppWidget(id, views)
            }
        }

        /** The widget's picture for [date], [w] by [h] points, in the colours of the roles. */
        fun render(context: Context, w: Int, h: Int, date: LocalDate): Bitmap {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val unit = minOf(w / 250f, h / 110f)
            val stroke = 2.5f * unit
            val corner = 16f * unit
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.style = Paint.Style.FILL; paint.color = SkUi.argb(SkRole.WIDGET_GROUND)
            canvas.drawRoundRect(stroke / 2, stroke / 2, w - stroke / 2, h - stroke / 2, corner, corner, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = stroke; paint.color = SkUi.argb(SkRole.WIDGET_FRAME)
            canvas.drawRoundRect(stroke / 2, stroke / 2, w - stroke / 2, h - stroke / 2, corner, corner, paint)
            paint.style = Paint.Style.FILL; paint.textAlign = Paint.Align.CENTER

            val tag = runCatching { SkLanguage.tag(context) }.getOrDefault("").ifEmpty { context.resources.configuration.locales[0].toLanguageTag() }
            val locale = Locale.forLanguageTag(tag)
            val language = locale.language
            val holidays = table ?: runCatching { Holidays.parse(context.assets.open("holidays_jp.tsv").bufferedReader().readText()) }.getOrDefault(emptyMap()).also { table = it }
            val day = date.toEpochDay()
            val k = Koyomi.kyureki(day)
            val holiday = Holidays.on(date, holidays)
            val notes = listOfNotNull(if (Koyomi.isTenshabi(day)) "天赦日" else null, if (Koyomi.isManbaibi(day)) "一粒万倍日" else null,
                if (Koyomi.isFujojubi(k)) "不成就日" else null, if (Koyomi.isSanrinbo(day)) "三隣亡" else null)
            val western = if (language == "ja") "${date.monthValue}月${date.dayOfMonth}日（${JapaneseText.weekday(date.dayOfWeek).take(1)}）" else date.format(DateTimeFormatter.ofPattern("EEE d MMM", locale))
            val old = (if (k.leap) "閏" else "") + Koyomi.MONTH_NAMES[k.month - 1] + " " + JapaneseText.numeral(k.day) + "日"
            val term = Koyomi.sekkiOn(day).let { if (it >= 0) Koyomi.SEKKI[it] else Koyomi.KO[Koyomi.koOf(day)] }
            val third = Koyomi.ROKUYO[Koyomi.rokuyo(k)] + "・" + Koyomi.kanshiName(Koyomi.dayKanshi(day)) + "・" + term
            val fourth = holiday?.let { Holidays.label(it, language) } ?: notes.joinToString("・").ifEmpty { JapaneseText.imperialDate(date).orEmpty() }
            val red = holiday != null || date.dayOfWeek == DayOfWeek.SUNDAY

            // Four lines share the height; each is as large as its share allows and no wider than the widget.
            class Line(val text: String, val share: Float, val role: SkRole, val bold: Boolean)
            val lines = listOf(Line(western, 0.21f, if (red) SkRole.WIDGET_HOLIDAY else SkRole.WIDGET_DATE, false), Line(old, 0.36f, SkRole.WIDGET_MAIN, true),
                Line(third, 0.22f, SkRole.WIDGET_SUB, false), Line(fourth, 0.21f, if (holiday != null) SkRole.WIDGET_HOLIDAY else SkRole.WIDGET_SUB, false))
            // The font of the headings, as chosen on the UI page.
            val heading = runCatching { shiroikuma.jikan.sk.SkFonts.typefaceFor(context, SkUi.font(shiroikuma.jikan.sk.SkFont.HEADING)) }.getOrNull()
            val pad = 9f * unit
            val innerW = w - 2 * pad - 2 * stroke
            val innerH = h - 2 * pad
            var top = pad
            lines.forEach { line ->
                val room = innerH * line.share
                paint.typeface = if (line.bold) Typeface.create(heading ?: Typeface.DEFAULT, Typeface.BOLD) else heading ?: Typeface.DEFAULT
                paint.color = SkUi.argb(line.role)
                paint.textSize = room * 0.82f
                val wide = paint.measureText(line.text)
                if (wide > innerW) paint.textSize *= innerW / wide
                val metrics = paint.fontMetrics
                canvas.drawText(line.text, w / 2f, top + room / 2 - (metrics.ascent + metrics.descent) / 2, paint)
                top += room
            }
            return bitmap
        }
    }
}

/** The sample of the UI page: the widget as it is today. */
@Composable
fun WidgetPreview() {
    val context = LocalContext.current
    // Read so that a changed colour draws the sample anew.
    val colours = listOf(SkRole.WIDGET_GROUND, SkRole.WIDGET_FRAME, SkRole.WIDGET_DATE, SkRole.WIDGET_MAIN, SkRole.WIDGET_SUB, SkRole.WIDGET_HOLIDAY).map { SkUi.color(it) }
    val picture = remember(colours) { KoyomiWidget.render(context, 750, 330, LocalDate.now()).asImageBitmap() }
    Image(picture, null, Modifier.fillMaxWidth().padding(vertical = 4.dp).height(132.dp))
}
