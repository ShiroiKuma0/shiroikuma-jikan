package shiroikuma.jikan.ui.koyomi

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import shiroikuma.jikan.koyomi.Sumo
import shiroikuma.jikan.koyomi.SumoPage
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.ui.AppState

/**
 * The Sumō calendar's rows as downloaded on this device: kept in the app's own files, read at
 * start, and fetched again from the association's monthly pages when 白い熊 asks for it on the UI
 * page. It is the one thing in the app that uses the network.
 */
object SumoStore {
    /** When the pages were last downloaded, in milliseconds, as text. */
    const val UPDATED = "koyomi_sumo_updated"
    private const val FILE = "sumo_pages.tsv"
    /** What +001 to +005 wrote: it could hold one month's rows under several months' names, and is dropped. */
    private const val OLD_FILE = "sumo_rows.tsv"
    /** No more pages than this in one update: the association lists a few months ahead, never years. */
    private const val MOST_PAGES = 14

    /** Rises whenever the calendar's entries change: what shows them reads it and is drawn again. */
    var version by mutableIntStateOf(0)
        private set
    var busy by mutableStateOf(false)
        private set

    /** How an update ended: the pages and rows taken, or why none were. */
    class Outcome(val pages: Int, val rows: Int, val refused: Boolean = false, val error: String? = null, val months: String = "")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private fun stored(context: Context): List<Sumo.Row> = File(context.filesDir, FILE).takeIf { it.exists() }?.readLines()?.mapNotNull { Sumo.parseLine(it) }.orEmpty()

    /** Reads what an earlier update left. The app's own files are locked until the first unlock; until then the carried rows show. */
    fun load(context: Context) {
        if (!SkUi.unlocked(context)) return
        runCatching { File(context.filesDir, OLD_FILE).delete() }
        val rows = runCatching { stored(context) }.getOrDefault(emptyList())
        if (rows.isNotEmpty()) { Sumo.use(rows); version++ }
    }

    /** What an update left on this device, for the backup; null when there was none. */
    fun exported(context: Context): String? = runCatching { File(context.filesDir, FILE).takeIf { it.exists() }?.readText() }.getOrNull()?.takeIf { it.isNotBlank() }

    /** Takes the rows of a backup in place of what is stored. A file is not trusted: only lines that read as rows are kept. */
    fun restore(context: Context, text: String) {
        val rows = text.lineSequence().mapNotNull { Sumo.parseLine(it) }.take(5000).toList()
        if (rows.isEmpty()) return
        runCatching { File(context.filesDir, FILE).writeText(rows.joinToString("\n") { it.line() }) }
        Sumo.use(rows); version++
    }

    /** One page of the schedule, or null when the site turned the request away. */
    private fun fetch(page: YearMonth): String? {
        val connection = URL(SumoPage.url(page)).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000; connection.readTimeout = 20_000
            connection.setRequestProperty("Accept-Language", "ja")
            // A month the association has not put up is answered with an error or sent elsewhere.
            if (connection.responseCode != 200 || "IrohaEventSchedule" !in connection.url.toString()) return null
            val html = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return html.takeIf { SumoPage.isSchedule(it) }
        } finally { connection.disconnect() }
    }

    /**
     * Downloads the pages month by month from last month on, each by its own address, until the
     * association has no more, and takes their rows in place of the carried ones.
     */
    fun update(context: Context, done: (Outcome) -> Unit) {
        if (busy) return
        busy = true
        val app = context.applicationContext
        scope.launch {
            val outcome = withContext(Dispatchers.IO) {
                runCatching {
                    val fresh = ArrayList<Sumo.Row>()
                    val first = YearMonth.now(ZoneId.of("Asia/Tokyo")).minusMonths(1)
                    val seen = ArrayList<YearMonth>()
                    val read = HashSet<List<String>>()
                    for (i in 0 until MOST_PAGES) {
                        val ask = first.plusMonths(i.toLong())
                        // The first month failing means the site turned the app away; a later one, that the pages have run out.
                        val html = (if (i == 0) fetch(ask) else runCatching { fetch(ask) }.getOrNull()) ?: if (i == 0) return@runCatching Outcome(0, 0, refused = true) else break
                        // Past its last month the site may answer with another month's page: one that names another month, or repeats one already read, ends it.
                        val own = SumoPage.monthOf(html)
                        if (own != null && own != ask) break
                        val rows = SumoPage.parse(html, ask)
                        if (rows.isEmpty() || !read.add(rows.map { it.title + "\t" + it.from.dayOfMonth + "\t" + it.to.dayOfMonth })) break
                        seen += ask
                        fresh += rows
                        delay(400)
                    }
                    val pages = fresh.map { it.page }.distinct().size
                    if (fresh.isEmpty()) return@runCatching Outcome(0, 0, error = "no entries")
                    // Months downloaded earlier and not offered any more are kept.
                    val taken = fresh.map { it.page }.toSet()
                    val all = stored(app).filter { it.page !in taken } + fresh
                    val file = File(app.filesDir, FILE); val draft = File(app.filesDir, "$FILE.new")
                    draft.writeText(all.joinToString("\n") { it.line() })
                    if (!draft.renameTo(file)) { file.writeText(draft.readText()); draft.delete() }
                    Sumo.use(all)
                    Outcome(pages, fresh.size, months = seen.sorted().let { if (it.size > 1) "${it.first()} – ${it.last()}" else it.joinToString() })
                }.getOrElse { Outcome(0, 0, error = it.message ?: it.javaClass.simpleName) }
            }
            if (outcome.pages > 0) { AppState.set(UPDATED, System.currentTimeMillis().toString()); version++ }
            busy = false
            done(outcome)
        }
    }
}
