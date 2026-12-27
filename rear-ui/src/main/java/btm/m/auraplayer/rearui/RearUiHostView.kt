// SPDX-License-Identifier: AGPL-3.0-or-later
package btm.m.auraplayer.rearui

import android.content.BroadcastReceiver
import android.content.ComponentCallbacks
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.graphics.Color
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay
import android.widget.TextView
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import btm.m.auraplayer.AuraApplication
import btm.m.auraplayer.AuraViewModel
import btm.m.auraplayer.rear.RearScreenOffPage

/**
 * A context whose resources come from the installed LSPosed module APK while its
 * applicationContext is the module's AuraApplication stand-in.
 */
internal class RearUiResourceContext(
    hostContext: Context,
    modulePackage: String,
    private val auraApp: AuraApplication,
) : ContextWrapper(moduleContext(hostContext, modulePackage)) {
    override fun getApplicationContext(): Context = auraApp

    // Compose's ComposeViewContext calls registerComponentCallbacks on the view context.
    // The cross-package module Context can have a null application context, so route
    // these through the host-attached stand-in Application instead.
    override fun registerComponentCallbacks(callback: ComponentCallbacks) {
        auraApp.registerComponentCallbacks(callback)
    }

    override fun unregisterComponentCallbacks(callback: ComponentCallbacks) {
        auraApp.unregisterComponentCallbacks(callback)
    }

    private companion object {
        fun moduleContext(hostContext: Context, modulePackage: String): Context {
            val module = runCatching {
                hostContext.createPackageContext(modulePackage, Context.CONTEXT_IGNORE_SECURITY)
            }.getOrNull() ?: hostContext
            return module.createDisplayContext(hostContext.display)
        }
    }
}

private class RearUiHostOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val registry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedState = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = registry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    fun create() {
        savedState.performAttach()
        savedState.performRestore(null)
        registry.currentState = Lifecycle.State.CREATED
    }

    fun resume() {
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        registry.currentState = Lifecycle.State.DESTROYED
        store.clear()
    }
}

/**
 * A Compose host that can be put into the system music card's MamlView.
 *
 * The UI runs in the back-screen-center process; only the resources come from the module APK.
 * The caller supplies the shared media-session model so all mounted views observe one source.
 */
class RearUiHostView(
    hostContext: Context,
    modulePackage: String,
    val auraApp: AuraApplication,
    val model: AuraViewModel,
    isAodMode: Boolean = false,
    onExit: () -> Unit = {},
    private val onDisposed: () -> Unit = {},
) : FrameLayout(hostContext) {
    private val owner = RearUiHostOwner()
    private val uiContext = RearUiResourceContext(hostContext, modulePackage, auraApp)
    private val composeView = ComposeView(uiContext)
    private val aodState = mutableStateOf(isAodMode)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var displayManager: DisplayManager? = null
    private var targetDisplayId = 1
    private var aodListenersRegistered = false
    private var lastDisplayAod = false
    private var subScreenSignalAod = false
    private var dreamSignalAod = false
    private var sleepTokenAod = false
    private var mainDisplayLastOffAtMs = 0L
    private var requestedFrameRate = Float.NaN
    private var lyricsPageActive = false
    private var overlayActiveField = true
    private var drawnFrames = 0
    private var lastTapUpAt = 0L
    private var lastTapUpX = 0f
    private var lastTapUpY = 0f
    private var tapDownAt = 0L
    private var tapDownX = 0f
    private var tapDownY = 0f
    private var tapMoved = false
    private var suppressForDoubleTap = false
    private var ignoreDoubleTapUntil = 0L
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val doubleTapSlop = (touchSlop * 2).coerceAtLeast(1).toFloat()
    private val doubleTapTimeoutMs = ViewConfiguration.getDoubleTapTimeout().toLong()
    private var lastFpsFrames = 0

    private val fpsView = TextView(hostContext).apply {
        setTextColor(Color.WHITE)
        textSize = 10f
        setBackgroundColor(Color.argb(150, 0, 0, 0))
        setPadding(8, 3, 8, 3)
        visibility = View.GONE
        isClickable = false
        isFocusable = false
    }

    private val drawCounter = ViewTreeObserver.OnDrawListener {
        drawnFrames++
    }

    private val fpsTicker = object : Runnable {
        override fun run() {
            if (!auraApp.rearScreen.state.value.showFps) {
                lastFpsFrames = drawnFrames
                return
            }
            val now = drawnFrames
            val fps = now - lastFpsFrames
            lastFpsFrames = now
            val cap = if (requestedFrameRate.isNaN()) "系统" else requestedFrameRate.toInt().toString()
            fpsView.text = "FPS $fps · 上限 $cap"
            mainHandler.postDelayed(this, 1000L)
        }
    }

    private val aodDisplayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) {
                val mainDisplay = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
                if (mainDisplay != null && mainDisplay.state != Display.STATE_ON) {
                    mainDisplayLastOffAtMs = SystemClock.elapsedRealtime()
                }
                return
            }
            if (displayId == targetDisplayId) updateAodState()
        }
    }

    private val aodReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_SUB_SCREEN_OFF -> {
                    subScreenSignalAod = true
                    updateAodState()
                }
                ACTION_SUB_SCREEN_ON -> {
                    subScreenSignalAod = false
                    dreamSignalAod = false
                    sleepTokenAod = false
                    updateAodState()
                }
                Intent.ACTION_DREAMING_STARTED -> {
                    if (SystemClock.elapsedRealtime() - mainDisplayLastOffAtMs > MAIN_DISPLAY_DREAM_GUARD_MS) {
                        dreamSignalAod = true
                        updateAodState()
                    }
                }
                Intent.ACTION_DREAMING_STOPPED -> {
                    dreamSignalAod = false
                    subScreenSignalAod = false
                    updateAodState()
                }
            }
        }
    }

    private val sleepTokenObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            sleepTokenAod = readSleepTokenActive()
            updateAodState()
        }
    }

    override fun onAttachedToWindow() {
        // Compose's WindowRecomposer looks at the host window root, not at this child.
        // Install the owners before super dispatch attaches the ComposeView children.
        val windowRoot = rootView
        if (windowRoot.findViewTreeLifecycleOwner() == null) {
            windowRoot.setViewTreeLifecycleOwner(owner)
        }
        if (windowRoot.findViewTreeViewModelStoreOwner() == null) {
            windowRoot.setViewTreeViewModelStoreOwner(owner)
        }
        if (windowRoot.findViewTreeSavedStateRegistryOwner() == null) {
            windowRoot.setViewTreeSavedStateRegistryOwner(owner)
        }
        super.onAttachedToWindow()
        runCatching { viewTreeObserver.addOnDrawListener(drawCounter) }
        mainHandler.removeCallbacks(fpsTicker)
        if (auraApp.rearScreen.state.value.showFps) {
            lastFpsFrames = drawnFrames
            mainHandler.postDelayed(fpsTicker, 1000L)
        }
        registerAodListeners()
    }

    override fun onDetachedFromWindow() {
        unregisterAodListeners()
        runCatching {
            if (viewTreeObserver.isAlive) {
                viewTreeObserver.removeOnDrawListener(drawCounter)
            }
        }
        mainHandler.removeCallbacks(fpsTicker)
        keepScreenOn = false
        requestedFrameRate = Float.NaN
        AppFrameRateCap.set(0)
        lyricsPageActive = false
        overlayActiveField = false
        RearGestureGate.setHostVisible(false)
        RearGestureGate.reset()
        RearOverlayController.setActive(false)
        super.onDetachedFromWindow()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!overlayActiveField) {
            resetTapState()
            return false
        }
        val action = ev.actionMasked
        val now = SystemClock.uptimeMillis()
        if (action == MotionEvent.ACTION_DOWN && aodState.value) {
            // AOD double-tap/any tap wakes the rear page as before; don't lock while waking.
            subScreenSignalAod = false
            dreamSignalAod = false
            sleepTokenAod = false
            updateAodState()
            resetTapState()
            ignoreDoubleTapUntil = now + 800L
            return super.dispatchTouchEvent(ev)
        }
        if (now < ignoreDoubleTapUntil) {
            resetTapState()
            return super.dispatchTouchEvent(ev)
        }
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                if (lastTapUpAt > 0L) {
                    val elapsed = now - lastTapUpAt
                    val dx = ev.x - lastTapUpX
                    val dy = ev.y - lastTapUpY
                    if (elapsed <= doubleTapTimeoutMs && dx * dx + dy * dy <= doubleTapSlop * doubleTapSlop) {
                        resetTapState()
                        suppressForDoubleTap = true
                        RearGestureGate.notifyDoubleTapSleep()
                        requestScreenSleep()
                        return true
                    }
                }
                tapDownAt = now
                tapDownX = ev.x
                tapDownY = ev.y
                tapMoved = false
            }
            MotionEvent.ACTION_MOVE -> {
                if (suppressForDoubleTap) return true
                if (kotlin.math.abs(ev.x - tapDownX) > touchSlop ||
                    kotlin.math.abs(ev.y - tapDownY) > touchSlop
                ) {
                    tapMoved = true
                }
            }
            MotionEvent.ACTION_UP -> {
                if (suppressForDoubleTap) {
                    suppressForDoubleTap = false
                    return true
                }
                if (!tapMoved && now - tapDownAt <= doubleTapTimeoutMs) {
                    lastTapUpAt = now
                    lastTapUpX = ev.x
                    lastTapUpY = ev.y
                } else {
                    lastTapUpAt = 0L
                }
            }
            MotionEvent.ACTION_CANCEL -> resetTapState()
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun resetTapState() {
        lastTapUpAt = 0L
        tapMoved = false
        suppressForDoubleTap = false
    }

    private fun requestScreenSleep() {
        Thread {
            // Mirrors the system back-screen double-tap-to-sleep implementation:
            // PowerManager.goToSleep(displayId = 1, uptimeMillis, 0, 0) turns off only the
            // rear display, leaving the main display untouched.
            val displayId = if (targetDisplayId > 0) targetDisplayId else 1
            val slept = runCatching {
                val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    ?: return@runCatching false
                val method = power.javaClass.getDeclaredMethod(
                    "goToSleep",
                    Int::class.javaPrimitiveType,
                    Long::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                    Int::class.javaPrimitiveType,
                )
                method.isAccessible = true
                method.invoke(power, displayId, SystemClock.uptimeMillis(), 0, 0)
                true
            }.onFailure {
                Log.i(AOD_TAG, "rear display goToSleep failed: ${it.message}")
            }.getOrDefault(false)
            Log.i(AOD_TAG, "double-tap rear-display sleep requested (display=$displayId system=$slept)")
        }.start()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        RearGestureGate.setHostVisible(isVisible)
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility != View.VISIBLE) RearGestureGate.setHostVisible(false)
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility != View.VISIBLE) RearGestureGate.setHostVisible(false)
    }

    private fun registerAodListeners() {
        if (aodListenersRegistered) return
        aodListenersRegistered = true
        val manager = context.getSystemService(DisplayManager::class.java)
        displayManager = manager
        targetDisplayId = display?.displayId ?: context.display.displayId
        runCatching { manager?.registerDisplayListener(aodDisplayListener, mainHandler) }
        runCatching {
            context.registerReceiver(
                aodReceiver,
                IntentFilter().apply {
                    addAction(ACTION_SUB_SCREEN_OFF)
                    addAction(ACTION_SUB_SCREEN_ON)
                    addAction(Intent.ACTION_DREAMING_STARTED)
                    addAction(Intent.ACTION_DREAMING_STOPPED)
                },
                Context.RECEIVER_NOT_EXPORTED,
            )
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(SETTING_REAR_SLEEP_TOKEN),
                false,
                sleepTokenObserver,
            )
        }
        sleepTokenAod = readSleepTokenActive()
        updateAodState()
    }

    private fun unregisterAodListeners() {
        if (!aodListenersRegistered) return
        aodListenersRegistered = false
        runCatching { displayManager?.unregisterDisplayListener(aodDisplayListener) }
        runCatching { context.unregisterReceiver(aodReceiver) }
        runCatching { context.contentResolver.unregisterContentObserver(sleepTokenObserver) }
    }

    private fun updateAodState() {
        val currentDisplay = displayManager?.getDisplay(targetDisplayId)
        val state = currentDisplay?.state ?: Display.STATE_ON
        val committedState = readCommittedState(currentDisplay) ?: state
        val displayAod = state != Display.STATE_ON || committedState != Display.STATE_ON
        if (lastDisplayAod && !displayAod) {
            subScreenSignalAod = false
            dreamSignalAod = false
            sleepTokenAod = false
        }
        lastDisplayAod = displayAod
        val next = displayAod || subScreenSignalAod || dreamSignalAod || sleepTokenAod
        if (aodState.value != next) {
            Log.i(AOD_TAG, "AOD=$next displayState=$state committed=$committedState sub=$subScreenSignalAod dream=$dreamSignalAod sleepToken=$sleepTokenAod")
        }
        aodState.value = next
    }

    private fun readCommittedState(targetDisplay: Display?): Int? = runCatching {
        if (targetDisplay == null) return@runCatching null
        Display::class.java.getMethod("getCommittedState").invoke(targetDisplay) as? Int
    }.getOrNull()

    private fun readSleepTokenActive(): Boolean = runCatching {
        Settings.Secure.getInt(context.contentResolver, SETTING_REAR_SLEEP_TOKEN, 0) == 1
    }.getOrDefault(false)

    init {
        AuraImageLoader.install()
        if (auraApp.baseContext == null) {
            auraApp.attachHost(hostContext.applicationContext)
        }
        setBackgroundColor(Color.BLACK)
        owner.create()
        composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        composeView.setViewTreeLifecycleOwner(owner)
        composeView.setViewTreeViewModelStoreOwner(owner)
        composeView.setViewTreeSavedStateRegistryOwner(owner)
        composeView.setContent {
            val rearConfig by auraApp.rearScreen.state.collectAsState()
            val moduleConfig by auraApp.moduleConfig.state.collectAsState()
            val mediaPackage by auraApp.mediaPackage.state.collectAsState()
            // This is the back-screen AOD state only. A dark main display must not trigger
            // the AOD frame cap when the back screen is still awake.
            val physicalAod = aodState.value
            val effectiveAod =
                physicalAod && rearConfig.screenOffPage == RearScreenOffPage.SIMPLIFIED
            val blacklisted = mediaPackage.isNotBlank() &&
                moduleConfig.blacklistApps.contains(mediaPackage)
            val overlayActive = moduleConfig.moduleEnabled && !blacklisted
            overlayActiveField = overlayActive
            composeView.alpha = if (overlayActive) 1f else 0f
            setBackgroundColor(if (overlayActive) Color.BLACK else Color.TRANSPARENT)
            LaunchedEffect(overlayActive) {
                RearOverlayController.setActive(overlayActive)
                if (!overlayActive) {
                    RearGestureGate.reset()
                    AppFrameRateCap.set(0)
                    fpsView.visibility = View.GONE
                    mainHandler.removeCallbacks(fpsTicker)
                    requestedFrameRate = Float.NaN
                }
            }
            LaunchedEffect(
                overlayActive,
                rearConfig.screenOffPage,
                rearConfig.aodFrameRateCap,
                rearConfig.screenOnFrameRateCap,
                rearConfig.showFps,
                physicalAod,
            ) {
                // Never force the back panel awake. Screen sleep/AOD is left to the host;
                // the simplified UI switch only changes what is rendered while the host is in AOD.
                keepScreenOn = false
                if (!overlayActive) {
                    fpsView.visibility = View.GONE
                    AppFrameRateCap.set(0)
                    requestedFrameRate = Float.NaN
                    return@LaunchedEffect
                }
                fpsView.visibility = if (rearConfig.showFps) View.VISIBLE else View.GONE
                mainHandler.removeCallbacks(fpsTicker)
                if (rearConfig.showFps) {
                    lastFpsFrames = drawnFrames
                    mainHandler.postDelayed(fpsTicker, 1000L)
                }
                val cap = if (physicalAod) {
                    rearConfig.aodFrameRateCap
                } else {
                    rearConfig.screenOnFrameRateCap
                }
                requestedFrameRate = if (cap > 0) cap.toFloat() else Float.NaN
                // Software frame limiter: the host main-thread Choreographer drops frames.
                // This stays inside our UI process and does not change display refresh.
                // Let the AOD transition animations finish at the current frame rate before
                // applying the lower AOD cap; waking up restores the screen-on cap immediately.
                if (physicalAod) {
                    delay(AOD_FRAME_CAP_DELAY_MS)
                    AppFrameRateCap.set(cap)
                } else {
                    AppFrameRateCap.set(cap)
                }
            }
            if (overlayActive) {
                RearUiContent(
                    model = model,
                    isAodMode = effectiveAod,
                    isScreenOff = physicalAod,
                    onExit = onExit,
                    onLyricsPageChanged = {
                        lyricsPageActive = it
                        Log.i(AOD_TAG, "lyricsPageActive=$it")
                    },
                )
            }
        }
        addView(
            composeView,
            LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT),
        )
        val fpsParams = LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.END
            val margin = (12 * resources.displayMetrics.density).toInt()
            setMargins(margin, margin, margin, margin)
        }
        addView(fpsView, fpsParams)
        owner.resume()
    }

    private var disposed = false

    /** Call from the main thread after removing this view from its parent. */
    fun dispose() {
        if (disposed) return
        disposed = true
        owner.destroy()
        onDisposed()
    }

    private companion object {
        const val AOD_TAG = "[AliveSmusicRear]"
        private const val AOD_FRAME_CAP_DELAY_MS = 1500L
        const val ACTION_SUB_SCREEN_ON = "miui.intent.action.SUB_SCREEN_ON"
        const val ACTION_SUB_SCREEN_OFF = "miui.intent.action.SUB_SCREEN_OFF"
        const val SETTING_REAR_SLEEP_TOKEN = "has_acquire_sleep_token"
        const val MAIN_DISPLAY_DREAM_GUARD_MS = 1_200L
    }
}
