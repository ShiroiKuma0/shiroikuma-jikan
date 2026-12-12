package shiroikuma.jikan.diag

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale

/**
 * Where recorded diagnostics live and what is done with them: counted, kept for a number of days,
 * exported, shared, purged. A recording writes one file
 * per kind and day here, named "jikan-<kind>_<yyyy-MM-dd>.txt" (or .tsv, .jsonl), behind a switch
 * of its own that is off by default.
 *
 * A file is never named "*.log": the phone's nightly clean-up deletes those.
 */
object Diag {
    private const val APP = "jikan"

    /** The alarm trace: what was handed to the system, what it woke us for, and what the ringing did. */
    const val ALARM = "alarm"
    val KINDS = listOf(ALARM)
    private const val SWITCHES = "shiroikuma_diag"
    private const val MARKS = "marks"
    private const val CAP = 8L * 1024 * 1024

    // The switches live in device-protected storage: the alarm path reads them before the first unlock.
    private fun switches(context: Context) = context.applicationContext.createDeviceProtectedStorageContext().getSharedPreferences(SWITCHES, Context.MODE_PRIVATE)

    fun isOn(context: Context, kind: String): Boolean = runCatching { switches(context).getBoolean(kind, false) }.getOrDefault(false)

    fun setOn(context: Context, kind: String, on: Boolean) {
        if (!on) trace(context, kind, "diag $kind off")
        switches(context).edit().putBoolean(kind, on).apply()
        if (on) trace(context, kind, "diag $kind on, ${shiroikuma.jikan.BuildConfig.VERSION_NAME}")
    }

    /** Writes a numbered mark into every recording that is on. Returns its number. */
    fun mark(context: Context): Int {
        val n = switches(context).getInt(MARKS, 0) + 1
        switches(context).edit().putInt(MARKS, n).apply()
        KINDS.forEach { trace(context, it, "mark #$n") }
        return n
    }

    /**
     * One line into today's file of [kind], when its switch is on. The file is opened for every
     * line, so one that was deleted meanwhile is simply made again. Before the first unlock the
     * storage is not there and the line is lost.
     */
    @Synchronized
    fun trace(context: Context, kind: String, line: String) {
        if (!isOn(context, kind)) return
        runCatching {
            val now = Date()
            val file = File(dir(context) ?: return, "$APP-${kind}_${SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(now)}.txt")
            if (file.length() < CAP) file.appendText(SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT).format(now) + " " + line + "\n")
        }
    }
    private val NAME = Regex("^$APP-([a-z0-9-]+)_(\\d{4}-\\d{2}-\\d{2})\\.(txt|tsv|jsonl)$")

    /** Raised after a clean-up or a purge, so that a writer holding a file open knows to open it again. */
    @Volatile
    var generation = 0
        private set

    /** The app's own diag directory, readable over adb without a permission; null while the storage is not there. */
    fun dir(context: Context): File? = runCatching { context.getExternalFilesDir(null) }.getOrNull()?.let { File(it, "diag").apply { mkdirs() } }

    class Entry(val file: File, val kind: String, val day: String)

    /** One kind of recording: its files, their size, and its first and last day. */
    class Kind(val kind: String, val files: Int, val bytes: Long, val firstDay: String, val lastDay: String)

    class Inventory(val entries: List<Entry>) {
        val files: Int get() = entries.size
        val bytes: Long = entries.sumOf { it.file.length() }
        val firstDay: String = entries.minOfOrNull { it.day }.orEmpty()
        val lastDay: String = entries.maxOfOrNull { it.day }.orEmpty()
        val kinds: List<Kind> = entries.groupBy { it.kind }.toSortedMap().map { (kind, list) ->
            Kind(kind, list.size, list.sumOf { it.file.length() }, list.minOf { it.day }, list.maxOf { it.day })
        }
    }

    /** Everything in the directory. A file named otherwise than the pattern counts under its own name's day of change. */
    fun inventory(context: Context): Inventory {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
        return Inventory(dir(context)?.listFiles().orEmpty().filter { it.isFile }.sortedBy { it.name }.map { file ->
            val match = NAME.find(file.name)
            Entry(file, match?.groupValues?.get(1) ?: "other", match?.groupValues?.get(2) ?: day.format(Date(file.lastModified())))
        })
    }

    /** Deletes what is older than [keepDays] days; 0 keeps everything. Returns the files deleted. */
    fun cleanUp(context: Context, keepDays: Int): Int {
        if (keepDays <= 0) return 0
        val oldest = LocalDate.now().minusDays(keepDays.toLong()).toString()
        val gone = inventory(context).entries.count { it.day < oldest && it.file.delete() }
        if (gone > 0) generation++
        return gone
    }

    /** Deletes every recorded file. Returns the files deleted. */
    fun purge(context: Context): Int {
        val gone = inventory(context).entries.count { it.file.delete() }
        generation++
        return gone
    }

    /** Where the export's directory picker opens first: "tmp" on the device's own storage. */
    fun exportStart(): Uri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:tmp")

    /**
     * Copies every file into a new subdirectory of [tree], named by the time of the export.
     * Returns the subdirectory's name and the files copied.
     */
    fun exportTo(context: Context, tree: Uri): Pair<String, Int> {
        val resolver = context.contentResolver
        val name = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(Date()) + "_$APP-diag"
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val target = DocumentsContract.createDocument(resolver, parent, DocumentsContract.Document.MIME_TYPE_DIR, name) ?: error("no directory")
        var copied = 0
        inventory(context).entries.forEach { entry ->
            // A type the provider knows no extension for keeps the name as it is given.
            val mime = when (entry.file.extension) { "txt" -> "text/plain"; "tsv" -> "text/tab-separated-values"; else -> "application/octet-stream" }
            val document = DocumentsContract.createDocument(resolver, target, mime, entry.file.name) ?: return@forEach
            resolver.openOutputStream(document)?.use { out -> entry.file.inputStream().use { it.copyTo(out) } } ?: return@forEach
            copied++
        }
        return name to copied
    }

    /** An intent that hands every file to another app; null when there is none. */
    fun shareIntent(context: Context): Intent? {
        val uris = inventory(context).entries.map { FileProvider.getUriForFile(context, context.packageName + ".files", it.file) }
        if (uris.isEmpty()) return null
        return Intent(Intent.ACTION_SEND_MULTIPLE).setType("text/plain")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}
