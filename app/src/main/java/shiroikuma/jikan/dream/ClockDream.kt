package shiroikuma.jikan.dream

import android.content.Context
import android.service.dreams.DreamService
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import shiroikuma.jikan.sk.SkLanguage
import shiroikuma.jikan.sk.SkTheme
import shiroikuma.jikan.sk.SkUi
import shiroikuma.jikan.ui.AppState
import shiroikuma.jikan.ui.ClockSurface

/**
 * The screensaver: one of the two clocks, drawn as in bedside mode — dimmer, and wandering a
 * little against burn-in. A touch ends it, as the system has it.
 */
class ClockDream : DreamService(), LifecycleOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    override fun attachBaseContext(base: Context) = super.attachBaseContext(SkLanguage.wrap(base))

    override fun onCreate() {
        super.onCreate()
        saved.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        SkUi.init(this)
        AppState.init(this)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        isScreenBright = false
        setContentView(ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@ClockDream)
            setViewTreeSavedStateRegistryOwner(this@ClockDream)
            setContent { SkTheme { ClockSurface(studio = AppState.int(AppState.DREAM_CLOCK, 0) == 1, bedside = true) } }
        })
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onDreamingStopped() {
        registry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        super.onDreamingStopped()
    }

    override fun onDestroy() {
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }
}
