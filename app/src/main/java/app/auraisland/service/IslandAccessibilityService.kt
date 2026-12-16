package app.auraisland.service

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.auraisland.AuraIslandApp
import app.auraisland.core.engine.DisplayCutoutDetector
import app.auraisland.core.engine.IslandAction
import app.auraisland.core.engine.IslandVisualState
import app.auraisland.core.model.GestureAction
import app.auraisland.core.model.IslandActivity
import app.auraisland.pet.PET_PERCH_HEADROOM_DP
import app.auraisland.pet.PetPlacementMode
import app.auraisland.ui.overlay.IslandOverlayRoot
import app.auraisland.ui.overlay.OverlayLayerMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class IslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var windowManager: WindowManager? = null
    private var displayManager: DisplayManager? = null
    private var pillOverlayView: View? = null
    private var pillOverlayParams: WindowManager.LayoutParams? = null
    private var cardOverlayView: View? = null
    private var cardOverlayParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var isCardWindowFocusable: Boolean = false
    private var collapseHideCardJob: Job? = null
    private var userPresentRegistered: Boolean = false
    private var lastForegroundPkg: String = ""
    private var wasNotificationShadeOpen: Boolean = false
    private var wasExpandedForAutoDismiss: Boolean = false
    private var lastExpandedAtElapsedMs: Long = 0L

    private val userPresentReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val app = AuraIslandApp.instance
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    app.stateEngine.collapse()
                    app.stateEngine.updateContext { it.copy(isScreenOff = true, isLocked = true) }
                }
                Intent.ACTION_SCREEN_ON -> {
                    val locked = (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
                    app.stateEngine.updateContext { it.copy(isScreenOff = false, isLocked = locked) }
                }
                Intent.ACTION_USER_PRESENT -> {
                    app.stateEngine.updateContext { it.copy(isScreenOff = false, isLocked = false) }
                    app.petEngine.triggerPlayfulPulse(force = true)
                }
            }
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshDisplayAndFoldState()
        override fun onDisplayRemoved(displayId: Int) = refreshDisplayAndFoldState()
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY) {
                refreshDisplayAndFoldState()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = AuraIslandApp.instance
        app.hardwareController.startMonitoring()
        app.stepCounterManager.startOrRefresh()

        val powerMgr = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val keyguardMgr = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        app.stateEngine.updateContext {
            it.copy(
                isScreenOff = powerMgr?.isInteractive == false,
                isLocked = keyguardMgr?.isKeyguardLocked == true
            )
        }

        displayManager = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        displayManager?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))

        if (!userPresentRegistered) {
            runCatching {
                val filter = IntentFilter().apply {
                    addAction(Intent.ACTION_USER_PRESENT)
                    addAction(Intent.ACTION_SCREEN_OFF)
                    addAction(Intent.ACTION_SCREEN_ON)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(userPresentReceiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    @Suppress("UnspecifiedRegisterReceiverFlag")
                    registerReceiver(userPresentReceiver, filter)
                }
                userPresentRegistered = true
            }
        }

        attachOverlay()
        refreshDisplayAndFoldState()
        observeEngineAndActions()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val app = AuraIslandApp.instance
        if (event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            val shadeOpenNow = detectNotificationShadeOpenFromWindows()
            if (shadeOpenNow &&
                !wasNotificationShadeOpen &&
                app.stateEngine.uiState.value.visualState == IslandVisualState.EXPANDED
            ) {
                app.stateEngine.collapse()
            }
            wasNotificationShadeOpen = shadeOpenNow
            return
        }
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString().orEmpty()
            val ui = app.stateEngine.uiState.value
            val isExpanded = ui.visualState == IslandVisualState.EXPANDED
            val elapsedSinceExpand = SystemClock.elapsedRealtime() - lastExpandedAtElapsedMs
            val className = event.className?.toString().orEmpty()
            val eventText = event.text.joinToString(" ") { it?.toString().orEmpty() }
            val contentDesc = event.contentDescription?.toString().orEmpty()

            if (shouldAutoCollapseOnWindowStateChange(
                    packageName = pkg,
                    className = className,
                    eventText = eventText,
                    contentDesc = contentDesc,
                    ownPackage = packageName,
                    isExpanded = isExpanded,
                    isQuickReplyFocused = ui.isQuickReplyFocused,
                    elapsedSinceExpandMs = elapsedSinceExpand
                )
            ) {
                app.stateEngine.collapse()
            }

            if (pkg.isBlank() || pkg == packageName || pkg == "com.android.systemui") {
                return
            }

            val isGame = runCatching {
                val info = packageManager.getApplicationInfo(pkg, 0)
                info.category == ApplicationInfo.CATEGORY_GAME
            }.getOrDefault(false)

            val isLauncher = isHomeLauncherPackage(pkg)
            val isLandscape = computeIsLandscape()
            val isFullscreen = !isLauncher && isLandscape && detectFullscreenFromWindows()
            val isLocked = (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true

            app.stateEngine.updateContext { ctx ->
                ctx.copy(
                    foregroundPackage = pkg,
                    isInGame = isGame,
                    isLandscape = isLandscape,
                    isFullscreen = isFullscreen,
                    isLocked = isLocked
                )
            }

            // Wake pet gently when returning to the Home Screen or switching apps (12s cooldown)
            if (pkg != lastForegroundPkg && !isLocked && !isFullscreen && !isGame) {
                lastForegroundPkg = pkg
                app.petEngine.triggerPlayfulPulse(force = false)
            }
        }
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        refreshDisplayAndFoldState()
    }

    override fun onDestroy() {
        runCatching { displayManager?.unregisterDisplayListener(displayListener) }
        if (userPresentRegistered) {
            runCatching { unregisterReceiver(userPresentReceiver) }
            userPresentRegistered = false
        }
        detachOverlay()
        val app = AuraIslandApp.instance
        val s = app.stateEngine.uiState.value.settings
        if (s.shizukuSuppressHeadsUp) {
            app.shizukuBridge.setHeadsUpSuppressed(false)
        }
        if (s.shizukuHideStatusBarNotifIcons) {
            app.shizukuBridge.setStatusBarNotifIconsHidden(false)
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun attachOverlay() {
        if (pillOverlayView != null) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val owner = OverlayLifecycleOwner().apply {
            performRestore()
            handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            handleLifecycleEvent(Lifecycle.Event.ON_START)
            handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }
        lifecycleOwner = owner

        val cutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL

        val app = AuraIslandApp.instance

        // Window 1 (added FIRST -> lower Z-order): Fullscreen cards + dim backdrop scrim.
        // Stays permanently MATCH_PARENT and toggles View.GONE/VISIBLE -> ZERO SurfaceFlinger resize!
        val cardParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            baseFlags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            layoutInDisplayCutoutMode = cutoutMode
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        val cardView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            addOnUnhandledKeyEventListener { _, event ->
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    app.stateEngine.collapse()
                    true
                } else {
                    false
                }
            }
            setContent {
                IslandOverlayRoot(
                    stateEngine = app.stateEngine,
                    actionBus = app.actionBus,
                    petEngine = app.petEngine,
                    layerMode = OverlayLayerMode.CARDS_ONLY
                )
            }
        }
        val cardContainer = wrapWithAutoCollapseContainer(
            child = cardView,
            app = app,
            owner = owner,
            treatAllTouchesAsTopEdge = false
        ).apply {
            visibility = View.GONE
        }
        cardOverlayParams = cardParams
        cardOverlayView = cardContainer
        runCatching { wm.addView(cardContainer, cardParams) }

        // Window 2 (added SECOND -> higher Z-order): Permanent WRAP_CONTENT pill window on top of scrim.
        // NEVER resizes on expand/collapse so the pill can NEVER jump or flicker!
        val pillParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            baseFlags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            layoutInDisplayCutoutMode = cutoutMode
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }
        val pillView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                IslandOverlayRoot(
                    stateEngine = app.stateEngine,
                    actionBus = app.actionBus,
                    petEngine = app.petEngine,
                    layerMode = OverlayLayerMode.PILL_ONLY
                )
            }
        }
        val pillContainer = wrapWithAutoCollapseContainer(
            child = pillView,
            app = app,
            owner = owner,
            treatAllTouchesAsTopEdge = true
        )
        pillOverlayParams = pillParams
        pillOverlayView = pillContainer
        runCatching { wm.addView(pillContainer, pillParams) }
    }

    private fun wrapWithAutoCollapseContainer(
        child: ComposeView,
        app: AuraIslandApp,
        owner: OverlayLifecycleOwner,
        treatAllTouchesAsTopEdge: Boolean
    ): FrameLayout {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val topEdgeZonePx = density * 56f
        return object : FrameLayout(this) {
            private var downY = 0f
            private var downInTopEdge = false

            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downY = ev.rawY
                        downInTopEdge = treatAllTouchesAsTopEdge || ev.rawY <= topEdgeZonePx
                    }
                    MotionEvent.ACTION_MOVE,
                    MotionEvent.ACTION_CANCEL,
                    MotionEvent.ACTION_OUTSIDE -> {
                        val ui = app.stateEngine.uiState.value
                        val isExpanded = ui.visualState == IslandVisualState.EXPANDED
                        val elapsed = SystemClock.elapsedRealtime() - lastExpandedAtElapsedMs
                        if (shouldAutoCollapseOnOverlayTouch(
                                actionMasked = ev.actionMasked,
                                downInTopEdge = downInTopEdge,
                                deltaY = ev.rawY - downY,
                                isExpanded = isExpanded,
                                isQuickReplyFocused = ui.isQuickReplyFocused,
                                elapsedSinceExpandMs = elapsed
                            )
                        ) {
                            downInTopEdge = false
                            app.stateEngine.collapse()
                        }
                    }
                }
                return super.dispatchTouchEvent(ev)
            }
        }.apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            addView(
                child,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
        }
    }

    private fun detachOverlay() {
        collapseHideCardJob?.cancel()
        collapseHideCardJob = null
        pillOverlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        cardOverlayView?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        lifecycleOwner?.apply {
            handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        pillOverlayView = null
        pillOverlayParams = null
        cardOverlayView = null
        cardOverlayParams = null
        lifecycleOwner = null
    }

    private fun observeEngineAndActions() {
        val app = AuraIslandApp.instance

        // Dual-window zero-flicker management:
        // - Pill window stays WRAP_CONTENT at fixed (xPx, constYPx) across BOTH collapsed & expanded.
        // - Card+scrim window stays MATCH_PARENT and simply flips VISIBLE / GONE (after 210ms exit).
        serviceScope.launch {
            combine(
                app.stateEngine.uiState,
                app.petEngine.state
            ) { uiState, petState ->
                uiState to petState
            }.collect { (uiState, petState) ->
                val isHidden = uiState.visualState == IslandVisualState.HIDDEN
                val isExpanded = uiState.visualState == IslandVisualState.EXPANDED
                if (isExpanded && !wasExpandedForAutoDismiss) {
                    lastExpandedAtElapsedMs = SystemClock.elapsedRealtime()
                }
                wasExpandedForAutoDismiss = isExpanded
                val needsFocus = isExpanded && uiState.isQuickReplyFocused
                val profile = uiState.activeProfile
                val density = resources.displayMetrics.density
                val xPx = (profile.offsetXDp * density).toInt()
                val constYPx = 0

                if (isHidden) {
                    collapseHideCardJob?.cancel()
                    collapseHideCardJob = null
                    pillOverlayView?.visibility = View.GONE
                    cardOverlayView?.visibility = View.GONE
                    updateCardWindowFocus(focusable = false)
                } else {
                    pillOverlayView?.visibility = View.VISIBLE
                    updatePillWindowPosition(offsetXPx = xPx, offsetYPx = constYPx)

                    if (isExpanded) {
                        collapseHideCardJob?.cancel()
                        collapseHideCardJob = null
                        cardOverlayView?.visibility = View.VISIBLE
                        updateCardWindowFocus(focusable = needsFocus)
                    } else {
                        updateCardWindowFocus(focusable = false)
                        if (cardOverlayView?.visibility == View.VISIBLE && collapseHideCardJob == null) {
                            collapseHideCardJob = serviceScope.launch {
                                delay(210L)
                                collapseHideCardJob = null
                                cardOverlayView?.visibility = View.GONE
                            }
                        }
                    }
                }
            }
        }

        // Handle hardware & global gesture actions
        serviceScope.launch {
            app.actionBus.actions.collect { action ->
                when (action) {
                    IslandAction.ToggleFlashlight -> app.hardwareController.toggleFlashlight()
                    is IslandAction.SetFlashlightStrength -> app.hardwareController.setFlashlightStrength(action.level)
                    is IslandAction.SetVolume -> app.hardwareController.setMediaVolume(action.fraction)
                    is IslandAction.SetBrightness -> app.hardwareController.setBrightness(action.fraction)
                    IslandAction.ToggleAdaptiveBrightness -> app.hardwareController.toggleAdaptiveBrightness()
                    IslandAction.CycleRingerMode -> app.hardwareController.cycleRingerMode()
                    is IslandAction.SelectAudioRoute -> app.hardwareController.selectAudioRoute(action.routeId)
                    IslandAction.OpenSystemMediaOutput -> app.hardwareController.openSystemMediaOutputSwitcher()
                    IslandAction.PerformHaptic -> {
                        val pattern = app.stateEngine.uiState.value.settings.hapticPattern
                        app.hardwareController.performHaptic(pattern)
                    }
                    is IslandAction.OpenUri -> openExternalUri(action.uri)
                    is IslandAction.MediaOpenApp -> {
                        if (!IslandNotificationListenerService.isConnected) {
                            launchAppPackage(action.packageName)
                        }
                    }
                    is IslandAction.OpenActivityApp -> {
                        if (!IslandNotificationListenerService.isConnected) {
                            launchAppPackage(action.packageName)
                        }
                    }
                    IslandAction.OpenNotificationShade -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
                    is IslandAction.ExecuteGesture -> executeGestureAction(action.action)
                    else -> Unit
                }
            }
        }
    }

    private fun updatePillWindowPosition(offsetXPx: Int, offsetYPx: Int) {
        val view = pillOverlayView ?: return
        val params = pillOverlayParams ?: return
        if (params.x == offsetXPx && params.y == offsetYPx) return
        params.x = offsetXPx
        params.y = offsetYPx
        runCatching { windowManager?.updateViewLayout(view, params) }
    }

    private fun updateCardWindowFocus(focusable: Boolean) {
        val view = cardOverlayView ?: return
        val params = cardOverlayParams ?: return
        if (focusable == isCardWindowFocusable) return
        isCardWindowFocusable = focusable
        params.flags = if (focusable) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        runCatching { windowManager?.updateViewLayout(view, params) }
    }

    private fun executeGestureAction(action: GestureAction) {
        val app = AuraIslandApp.instance
        app.hardwareController.performHaptic(app.stateEngine.uiState.value.settings.hapticPattern)
        when (action) {
            GestureAction.EXPAND_OR_COLLAPSE -> app.stateEngine.toggleExpanded()
            GestureAction.OPEN_ACTIVE_APP -> openActiveActivityApp()
            GestureAction.TAKE_SCREENSHOT -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            GestureAction.LOCK_SCREEN -> performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            GestureAction.TOGGLE_FLASHLIGHT -> app.hardwareController.toggleFlashlight()
            GestureAction.CYCLE_RINGER_MODE -> app.hardwareController.cycleRingerMode()
            GestureAction.OPEN_VOLUME_CARD -> app.hardwareController.openVolumeCard()
            GestureAction.OPEN_BRIGHTNESS_CARD -> app.hardwareController.openBrightnessCard()
            GestureAction.OPEN_AUDIO_SWITCHER -> app.hardwareController.openAudioOutputSwitcher()
            GestureAction.LAUNCH_ASSISTANT -> {
                val intent = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { startActivity(intent) }
            }
            GestureAction.LAUNCH_APP -> {
                val pkg = app.stateEngine.uiState.value.settings.shortcutAppPackage
                if (pkg.isNotBlank()) {
                    launchAppPackage(pkg)
                }
            }
            GestureAction.TOGGLE_PINNED_NOTE -> {
                serviceScope.launch {
                    app.settingsRepository.update { s ->
                        s.copy(pinnedNoteVisible = !s.pinnedNoteVisible)
                    }
                }
            }
            GestureAction.NONE -> Unit
        }
    }

    private fun openActiveActivityApp() {
        val app = AuraIslandApp.instance
        val uiState = app.stateEngine.uiState.value
        val active = uiState.primaryActivity
        when (active) {
            is IslandActivity.Media -> {
                if (IslandNotificationListenerService.isConnected) {
                    app.actionBus.emit(IslandAction.MediaOpenApp(active.packageName))
                } else {
                    launchAppPackage(active.packageName)
                }
            }
            is IslandActivity.Notification -> {
                if (IslandNotificationListenerService.isConnected && active.notificationKey.isNotBlank()) {
                    app.actionBus.emit(IslandAction.NotificationOpen(active.notificationKey))
                } else {
                    launchAppPackage(active.packageName)
                }
            }
            is IslandActivity.Progress -> {
                if (IslandNotificationListenerService.isConnected) {
                    app.actionBus.emit(IslandAction.OpenActivityApp(active.sourcePackage, active.notificationKey))
                } else {
                    launchAppPackage(active.sourcePackage)
                }
            }
            is IslandActivity.Timer -> {
                if (IslandNotificationListenerService.isConnected) {
                    app.actionBus.emit(IslandAction.OpenActivityApp(active.sourcePackage, active.notificationKey))
                } else {
                    launchAppPackage(active.sourcePackage)
                }
            }
            is IslandActivity.Navigation -> {
                if (IslandNotificationListenerService.isConnected) {
                    app.actionBus.emit(IslandAction.OpenActivityApp(active.sourcePackage, active.notificationKey))
                } else {
                    launchAppPackage(active.sourcePackage)
                }
            }
            is IslandActivity.Recorder -> {
                if (IslandNotificationListenerService.isConnected) {
                    app.actionBus.emit(IslandAction.OpenActivityApp(active.sourcePackage, active.notificationKey))
                } else {
                    launchAppPackage(active.sourcePackage)
                }
            }
            is IslandActivity.CustomCard -> {
                val uri = active.actionUri
                if (!uri.isNullOrBlank()) {
                    openExternalUri(uri)
                } else {
                    app.stateEngine.toggleExpanded()
                }
            }
            is IslandActivity.Pet,
            is IslandActivity.PinnedNote -> launchAppPackage(packageName)
            null -> {
                val fallbackPkg = uiState.settings.shortcutAppPackage
                if (fallbackPkg.isNotBlank()) {
                    launchAppPackage(fallbackPkg)
                }
            }
            else -> {
                val pkg = active.activeAppPackageName()
                if (!pkg.isNullOrBlank()) {
                    launchAppPackage(pkg)
                } else {
                    app.stateEngine.toggleExpanded()
                }
            }
        }
    }

    private fun launchAppPackage(pkg: String) {
        if (pkg.isBlank()) return
        val launchIntent = packageManager.getLaunchIntentForPackage(pkg)
        if (launchIntent != null) {
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )
            runCatching { startActivity(launchIntent) }
        }
        AuraIslandApp.instance.stateEngine.collapse()
    }

    private fun openExternalUri(uriString: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
            AuraIslandApp.instance.stateEngine.collapse()
        }
    }

    private fun refreshDisplayAndFoldState() {
        val isLandscape = computeIsLandscape()
        val isFoldable = packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE) ||
            (displayManager?.displays?.size ?: 1) > 1
        val bounds = windowManager?.currentWindowMetrics?.bounds
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val smallestWidthDp = if (bounds != null) {
            minOf(bounds.width(), bounds.height()) / density
        } else {
            resources.configuration.smallestScreenWidthDp.toFloat()
        }
        val isUnfoldedInner = isFoldable && smallestWidthDp >= 580f
        val isLocked = (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true

        val metrics = windowManager?.currentWindowMetrics
        val detectedCutout = if (metrics != null) {
            val insets = metrics.windowInsets
            val statusTop = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
            DisplayCutoutDetector.detectFromWindowInsets(
                cutout = insets.displayCutout,
                statusBarTopPx = statusTop,
                screenWidthPx = metrics.bounds.width(),
                screenHeightPx = metrics.bounds.height(),
                density = density
            )
        } else {
            null
        }

        val app = AuraIslandApp.instance
        app.stateEngine.updateContext { ctx ->
            ctx.copy(
                isLandscape = isLandscape,
                isFoldableDevice = isFoldable,
                isUnfoldedInnerScreen = isUnfoldedInner,
                isLocked = isLocked,
                detectedCutoutSummary = detectedCutout?.summary ?: ctx.detectedCutoutSummary
            )
        }

        // First-run auto-calibration if the service starts before MainActivity auto-detected
        if (detectedCutout != null && !app.stateEngine.uiState.value.settings.hasAutoDetectedCutout && !isLandscape) {
            val targetMode = app.stateEngine.uiState.value.activeViewMode
            serviceScope.launch {
                app.settingsRepository.update { s ->
                    if (s.hasAutoDetectedCutout) s
                    else s.withUpdatedProfile(targetMode) { p ->
                        p.copy(
                            offsetXDp = detectedCutout.offsetXDp,
                            offsetYDp = detectedCutout.offsetYDp,
                            baseWidthDp = detectedCutout.widthDp,
                            baseHeightDp = detectedCutout.heightDp,
                            cornerRadiusDp = detectedCutout.cornerRadiusDp
                        )
                    }.copy(hasAutoDetectedCutout = true)
                }
            }
        }
    }

    private fun computeIsLandscape(): Boolean {
        val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
        val rotatedLandscape = rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
        val bounds = windowManager?.currentWindowMetrics?.bounds
        val boundsLandscape = bounds != null && bounds.width() > bounds.height()
        val configLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        return rotatedLandscape || boundsLandscape || configLandscape
    }

    private fun isHomeLauncherPackage(pkg: String): Boolean = runCatching {
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(homeIntent, 0)
        resolved?.activityInfo?.packageName == pkg
    }.getOrDefault(false)

    private fun detectFullscreenFromWindows(): Boolean {
        val activeWindows = runCatching { windows }.getOrNull() ?: return false
        val hasStatusBar = activeWindows.any {
            it.type == AccessibilityWindowInfo.TYPE_SYSTEM
        }
        return activeWindows.isNotEmpty() && !hasStatusBar
    }

    private fun detectNotificationShadeOpenFromWindows(): Boolean {
        val isLocked = (getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true
        if (isLocked) return false
        val screenHeight = windowManager?.currentWindowMetrics?.bounds?.height()
            ?: resources.displayMetrics.heightPixels
        if (screenHeight <= 0) return false
        val activeWindows = runCatching { windows }.getOrNull() ?: return false
        val bounds = android.graphics.Rect()
        return activeWindows.any { win ->
            if (win.type != AccessibilityWindowInfo.TYPE_SYSTEM) return@any false
            val title = win.title?.toString()?.lowercase().orEmpty()
            if ("volume" in title || "navigation" in title || "pip" in title) return@any false
            if ("notification" in title || "shade" in title || "quick settings" in title) {
                return@any true
            }
            win.getBoundsInScreen(bounds)
            bounds.top <= 24 && bounds.height() >= (screenHeight * 0.45f)
        }
    }

    companion object {
        internal fun shouldAutoCollapseOnWindowStateChange(
            packageName: String,
            className: String,
            eventText: String,
            contentDesc: String,
            ownPackage: String,
            isExpanded: Boolean,
            isQuickReplyFocused: Boolean,
            elapsedSinceExpandMs: Long
        ): Boolean {
            if (!isExpanded || elapsedSinceExpandMs < 250L) return false
            if (packageName.isBlank() || packageName == ownPackage) return false
            val pkgLower = packageName.lowercase()
            val combined = "$className $eventText $contentDesc".lowercase()
            if ("toast" in combined || "snackbar" in combined) return false
            val isIme = "inputmethod" in pkgLower || "keyboard" in pkgLower || "gboard" in pkgLower || "ime" in combined
            if (isIme) return false
            if (packageName == "com.android.systemui") {
                if ("volume" in combined || "biometric" in combined) return false
                return true
            }
            if (isQuickReplyFocused) return false
            return true
        }

        internal fun shouldAutoCollapseOnOverlayTouch(
            actionMasked: Int,
            downInTopEdge: Boolean,
            deltaY: Float,
            isExpanded: Boolean,
            isQuickReplyFocused: Boolean,
            elapsedSinceExpandMs: Long
        ): Boolean {
            if (!isExpanded || isQuickReplyFocused || elapsedSinceExpandMs < 150L) return false
            return when (actionMasked) {
                MotionEvent.ACTION_CANCEL,
                MotionEvent.ACTION_OUTSIDE -> true
                MotionEvent.ACTION_MOVE -> downInTopEdge && deltaY > 16f
                else -> false
            }
        }
    }

    private class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
        private val lifecycleRegistry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val savedStateController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle get() = lifecycleRegistry
        override val viewModelStore: ViewModelStore get() = store
        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun performRestore() {
            savedStateController.performRestore(null)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            lifecycleRegistry.handleLifecycleEvent(event)
        }
    }
}
