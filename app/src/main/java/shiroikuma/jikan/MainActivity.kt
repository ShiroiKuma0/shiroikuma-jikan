package shiroikuma.jikan

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.activity.compose.BackHandler
import android.view.WindowManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.MainScreen
import shiroikuma.jikan.ui.Tabs
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import shiroikuma.jikan.sk.SkFilesAtStart
import shiroikuma.jikan.sk.SkLanguage
import shiroikuma.jikan.sk.SkRole
import shiroikuma.jikan.sk.SkTheme
import shiroikuma.jikan.sk.SkShareHost
import shiroikuma.jikan.sk.SkToastHost
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.sk.SkUiScreen

/**
 * The app's one window. It paints the window's ground and the strips under the status and
 * navigation bars from their roles, and hosts the screens between them: the tabs, and the UI page
 * over them.
 */
class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(SkLanguage.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SkUi.init(this)
        AppState.init(this)
        // A start by hand asks for the access to all files where it is missing: a new window, or the one brought back from the
        // recent apps after the process had ended — not one turned or resized, and not a tap on the widget.
        val fresh = !started; started = true
        val byHand = (savedInstanceState == null || fresh) && intent?.getBooleanExtra(OPEN_KOYOMI, false) != true
        openAsked(intent)
        // The theme can only say black before any code runs; from here on the role decides.
        window.setBackgroundDrawable(ColorDrawable(SkUi.argb(SkRole.GROUND)))
        setContent {
            SkTheme {
                val ground = SkUi.color(SkRole.GROUND)
                val status = SkUi.color(SkRole.BAR_STATUS)
                val navigation = SkUi.color(SkRole.BAR_NAVIGATION)
                var page by rememberSaveable { mutableStateOf(false) }
                var bedside by rememberSaveable { mutableStateOf(false) }
                val full = bedside && !page && Tabs.current().isClock
                val darkScreen = AppState.bool(AppState.BEDSIDE_DARK_SCREEN, false)
                // Bedside mode: the clock alone on the screen, which stays on; the system's bars come back with a swipe.
                // A clock whose stay-on switch is on keeps the screen awake while it is the open tab.
                val shown = Tabs.current()
                val awake = full || (!page && shown.isClock && AppState.bool(if (shown == shiroikuma.jikan.ui.JikanTab.STUDIO) AppState.STUDIO_AWAKE else AppState.BIG_AWAKE, false))
                LaunchedEffect(full, darkScreen, awake) {
                    val bars = WindowCompat.getInsetsController(window, window.decorView)
                    bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    if (full) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
                    if (awake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    window.attributes = window.attributes.apply {
                        screenBrightness = if (full && darkScreen) 0.01f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                    }
                }
                // The system draws its bars' marks light or dark; which one is read off the role behind them.
                SideEffect {
                    window.setBackgroundDrawable(ColorDrawable(SkUi.argb(SkRole.GROUND)))
                    enableEdgeToEdge(statusBarStyle = barStyle(status.luminance() > 0.5f), navigationBarStyle = barStyle(navigation.luminance() > 0.5f))
                }
                Box(Modifier.fillMaxSize().background(ground)) {
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(status))
                        Box(Modifier.fillMaxWidth().weight(1f).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
                            if (page) SkUiScreen(onBack = { page = false }, onOpenAppSettings = null)
                            else {
                                // Back leaves bedside mode first; on the first screen it leaves the app, as the system has it.
                                BackHandler(enabled = full) { bedside = false }
                                MainScreen(bedside = full, onBedside = { bedside = it }, onOpenUi = { page = true })
                            }
                        }
                        Box(Modifier.fillMaxWidth().windowInsetsBottomHeight(WindowInsets.navigationBars).background(navigation))
                    }
                    SkFilesAtStart(byHand)
                    SkShareHost()
                    SkToastHost(Modifier.windowInsetsPadding(WindowInsets.safeDrawing))
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); openAsked(intent) }

    /** A tap on the widget opens 暦. */
    private fun openAsked(intent: android.content.Intent?) {
        if (intent?.getBooleanExtra(OPEN_KOYOMI, false) == true) { intent.removeExtra(OPEN_KOYOMI); Tabs.open(shiroikuma.jikan.ui.JikanTab.KOYOMI) }
    }

    // A colour or the language may have changed: the widget is drawn anew when the app is left.
    override fun onStop() { super.onStop(); shiroikuma.jikan.widget.KoyomiWidget.updateAll(this) }

    companion object {
        const val OPEN_KOYOMI = "open_koyomi"
        /** Whether this process has opened the window before. */
        private var started = false
    }

    /** A bar the window draws behind itself: nothing of the system's own over it, only its marks. */
    private fun barStyle(lightGround: Boolean): SystemBarStyle =
        if (lightGround) SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        else SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
}
