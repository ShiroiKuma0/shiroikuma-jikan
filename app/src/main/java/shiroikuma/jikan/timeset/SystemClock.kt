package shiroikuma.jikan.timeset

import android.content.Context
import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import java.io.IOException
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku

/**
 * Sets the system's clock and zone. An app may not; the shell may, so the commands run through
 * Shizuku, as the shell's `cmd alarm set-time` and `cmd alarm set-timezone`.
 */
object SystemClock {
    /** The Shizuku this device has: 白い熊's own, or the original. */
    val MANAGERS = listOf("shiroikuma.shizuku", "moe.shizuku.privileged.api")

    enum class Access { MISSING, STOPPED, UNASKED, READY }

    /** Whether the commands can run now. */
    fun access(context: Context): Access = when {
        !runCatching { Shizuku.pingBinder() }.getOrDefault(false) ->
            if (manager(context) == null) Access.MISSING else Access.STOPPED
        runCatching { Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED }.getOrDefault(false) -> Access.READY
        else -> Access.UNASKED
    }

    /** The package of the Shizuku that is installed; null without one. */
    fun manager(context: Context): String? =
        MANAGERS.firstOrNull { runCatching { context.packageManager.getPackageInfo(it, 0) }.isSuccess }

    /** Asks 白い熊 to allow this app in Shizuku; the answer comes to [onResult]. */
    fun ask(onResult: (Boolean) -> Unit) {
        val code = 4711
        val listener = object : Shizuku.OnRequestPermissionResultListener {
            override fun onRequestPermissionResult(requestCode: Int, grantResult: Int) {
                if (requestCode != code) return
                Shizuku.removeRequestPermissionResultListener(this)
                onResult(grantResult == PackageManager.PERMISSION_GRANTED)
            }
        }
        runCatching { Shizuku.addRequestPermissionResultListener(listener); Shizuku.requestPermission(code) }
            .onFailure { Shizuku.removeRequestPermissionResultListener(listener); onResult(false) }
    }

    /** The zone, as an Olson id. Blocks. */
    fun setZone(id: String): Result<Unit> {
        require(id.matches(Regex("[A-Za-z0-9_+\\-/]+"))) { "not a zone id: $id" }
        return run(listOf("cmd", "alarm", "set-timezone", id))
    }

    /** The clock, as milliseconds since 1970 that [millis] returns at the moment it is asked. Blocks. */
    fun setTime(millis: () -> Long): Result<Unit> = runCatching {
        val service = service()
        // Asked as late as possible: what follows is one call into the shell.
        run(service, listOf("cmd", "alarm", "set-time", millis().toString()))
    }

    private fun run(command: List<String>): Result<Unit> = runCatching { run(service(), command) }

    private fun service(): IShizukuService =
        IShizukuService.Stub.asInterface(Shizuku.getBinder()) ?: throw IOException("Shizuku is not running")

    /** `newProcess` hands the words straight to `Runtime.exec`, so nothing needs quoting. */
    private fun run(service: IShizukuService, command: List<String>) {
        val process = service.newProcess(command.toTypedArray(), null, null)
        ParcelFileDescriptor.AutoCloseOutputStream(process.outputStream).close()
        val errors = StringBuilder()
        val reader = Thread { runCatching { ParcelFileDescriptor.AutoCloseInputStream(process.errorStream).bufferedReader().use { errors.append(it.readText()) } } }
        reader.start()
        val out = ParcelFileDescriptor.AutoCloseInputStream(process.inputStream).bufferedReader().use { it.readText() }.trim()
        val exit = process.waitFor()
        reader.join(2000)
        val said = errors.toString().trim().ifBlank { out }
        // The shell answers a refusal in words, and not every system gives it an exit code.
        if (exit != 0 || said.contains("Exception") || said.contains("denied", ignoreCase = true)) throw IOException(said.ifBlank { "exit $exit" })
    }
}
