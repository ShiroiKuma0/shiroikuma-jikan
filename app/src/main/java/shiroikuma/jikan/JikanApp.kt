package shiroikuma.jikan

import android.app.Application
import android.content.Context
import kotlin.concurrent.thread
import shiroikuma.jikan.diag.Diag
import shiroikuma.jikan.sk.SkLanguage
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.ui.AppState

class JikanApp : Application() {
    // Below Android 13 the chosen language does not reach the application context by itself, and
    // what is built off it (a notification, a widget) would come out in the system's language.
    override fun attachBaseContext(base: Context) = super.attachBaseContext(SkLanguage.wrap(base))

    override fun onCreate() {
        super.onCreate()
        SkUi.init(this)
        shiroikuma.jikan.sk.SkTagStore.load(this)
        AppState.init(this)
        // Asserted at every start: the system forgets the per-app language over a sideloaded update.
        if (SkUi.unlocked(this)) SkLanguage.reassert(this)
        val keepDays = SkUi.diagKeepDays
        thread(name = "diag-clean-up") { runCatching { Diag.cleanUp(this, keepDays) } }
        // What rings next is handed to the system again at every start: an import or a stopped app may have lost it.
        runCatching { shiroikuma.jikan.alarm.Alarms.schedule(this, "app start") }
        runCatching { shiroikuma.jikan.diag.DiagNote.update(this) }
        runCatching { shiroikuma.jikan.chime.Chime.schedule(this) }
        shiroikuma.jikan.ui.tools.CountdownNote.schedule(this)
        runCatching { shiroikuma.jikan.ui.koyomi.SumoStore.load(this) }
        shiroikuma.jikan.widget.KoyomiWidget.updateAll(this)
    }
}
