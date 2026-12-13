package app.auraisland.core.engine

import app.auraisland.core.model.CardType
import app.auraisland.core.model.DisplayViewMode
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.IslandSettings
import app.auraisland.core.model.ViewProfileConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

enum class IslandVisualState {
    HIDDEN,
    IDLE,
    COMPACT,
    SPLIT,
    EXPANDED
}

data class DeviceContextState(
    val isScreenOff: Boolean = false,
    val isFullscreen: Boolean = false,
    val isLandscape: Boolean = false,
    val isInGame: Boolean = false,
    val isDndActive: Boolean = false,
    val isLocked: Boolean = false,
    val isFoldableDevice: Boolean = false,
    val isUnfoldedInnerScreen: Boolean = false,
    val detectedCutoutSummary: String? = null,
    val foregroundPackage: String = "",
    val cutoutCalibrationGuideActive: Boolean = false
) {
    val activeViewMode: DisplayViewMode
        get() = when {
            isUnfoldedInnerScreen && isLandscape -> DisplayViewMode.UNFOLDED_LANDSCAPE
            isUnfoldedInnerScreen -> DisplayViewMode.UNFOLDED_PORTRAIT
            isLandscape -> DisplayViewMode.LANDSCAPE
            else -> DisplayViewMode.PORTRAIT
        }
}

data class ChargingOverlayState(
    val isCharging: Boolean = false,
    val batteryPercent: Int = 0,
    val isFastCharging: Boolean = false,
    val isWireless: Boolean = false,
    val temperatureC: Float? = null,
    val chargeTimeRemainingMillis: Long? = null,
    val isFullOrDone: Boolean = false,
    val isDoneChargingDismissed: Boolean = false
) {
    val isDoneCharging: Boolean
        get() = isCharging && (isFullOrDone || batteryPercent >= 100)

    val showChargingCard: Boolean
        get() = isCharging && !(isDoneCharging && isDoneChargingDismissed)
}

data class IslandUiState(
    val visualState: IslandVisualState = IslandVisualState.IDLE,
    val primaryActivity: IslandActivity? = null,
    val secondaryActivity: IslandActivity? = null,
    val activeStack: List<IslandActivity> = emptyList(),
    val selectedIndex: Int = 0,
    val isQuickReplyFocused: Boolean = false,
    val suppressedReason: String? = null,
    val activeViewMode: DisplayViewMode = DisplayViewMode.PORTRAIT,
    val activeProfile: ViewProfileConfig = ViewProfileConfig(),
    val isFoldableDevice: Boolean = false,
    val detectedCutoutSummary: String? = null,
    val chargingState: ChargingOverlayState = ChargingOverlayState(),
    val settings: IslandSettings = IslandSettings(),
    val cutoutCalibrationGuideActive: Boolean = false
)

class IslandStateEngine(
    private val scope: CoroutineScope
) {
    private val _activities = MutableStateFlow<Map<String, IslandActivity>>(emptyMap())
    private val _settings = MutableStateFlow(IslandSettings())
    private val _contextState = MutableStateFlow(DeviceContextState())
    private val _chargingState = MutableStateFlow(ChargingOverlayState())
    private val _isExpanded = MutableStateFlow(false)
    private val _isQuickReplyFocused = MutableStateFlow(false)
    private val _selectedId = MutableStateFlow<String?>(null)
    private val _petCompanionActive = MutableStateFlow(false)

    private val dismissJobs = ConcurrentHashMap<String, Job>()
    private var autoCollapseJob: Job? = null
    @Volatile
    private var doneChargingDismissed: Boolean = false

    val uiState: StateFlow<IslandUiState> = combine(
        _activities,
        _settings,
        _contextState,
        combine(_isExpanded, _chargingState, _petCompanionActive) { exp, chg, pet -> Triple(exp, chg, pet) },
        combine(_isQuickReplyFocused, _selectedId) { qr, sel -> qr to sel }
    ) { activitiesMap, settings, context, (expanded, charging, petActive), (quickReply, selectedId) ->
        computeUiState(
            activitiesMap = activitiesMap,
            settings = settings,
            context = context,
            chargingState = charging,
            petCompanionActive = petActive,
            isExpanded = expanded,
            isQuickReplyFocused = quickReply,
            selectedId = selectedId
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = IslandUiState()
    )

    fun setPetCompanionActive(active: Boolean) {
        _petCompanionActive.value = active
        if (!active) {
            removeActivity(IslandActivity.Pet.PET_HUB_ID)
            removeActivity(IslandActivity.Pet.PET_MILESTONE_ID)
        }
    }

    fun openPetHub(
        petName: String,
        speciesId: String,
        accentArgb: Long
    ) {
        val hub = IslandActivity.Pet(
            id = IslandActivity.Pet.PET_HUB_ID,
            petName = petName,
            speciesId = speciesId,
            isMilestone = false,
            accentColorArgb = accentArgb
        )
        upsertActivity(hub)
        _selectedId.value = hub.id
        expand()
    }

    fun updateChargingState(state: ChargingOverlayState) {
        val resetDismissal = !state.isCharging || (!state.isFullOrDone && state.batteryPercent < 100)
        if (resetDismissal) {
            doneChargingDismissed = false
        }
        _chargingState.value = state.copy(isDoneChargingDismissed = doneChargingDismissed)
    }

    fun dismissDoneChargingCard() {
        doneChargingDismissed = true
        _chargingState.update { it.copy(isDoneChargingDismissed = true) }
        removeActivity("charging_status")
    }

    fun updateSettings(newSettings: IslandSettings) {
        val prevPausedDismissSec = _settings.value.pausedMediaDismissSec
        _settings.value = newSettings
        if (prevPausedDismissSec != newSettings.pausedMediaDismissSec) {
            _activities.value.values
                .filterIsInstance<IslandActivity.Media>()
                .filter { !it.isPlaying }
                .forEach { media ->
                    if (newSettings.pausedMediaDismissSec <= 0) {
                        dismissJobs.remove(media.id)?.cancel()
                    } else {
                        scheduleDismiss(media.id, newSettings.pausedMediaDismissSec * 1000L)
                    }
                }
        }
        if (newSettings.pinnedNoteVisible && newSettings.pinnedNoteText.isNotBlank()) {
            upsertActivity(IslandActivity.PinnedNote(text = newSettings.pinnedNoteText))
        } else {
            removeActivity("pinned_note")
        }
    }

    fun updateContext(transform: (DeviceContextState) -> DeviceContextState) {
        _contextState.update(transform)
    }

    fun getActivity(id: String): IslandActivity? = _activities.value[id]

    fun upsertActivity(activity: IslandActivity) {
        val currentSettings = _settings.value
        val previous = _activities.value[activity.id]
        val withPreservedDuration = if (
            activity is IslandActivity.Timer &&
            previous is IslandActivity.Timer &&
            !activity.isStopwatch &&
            !previous.isStopwatch &&
            kotlin.math.abs(previous.endTimeMillis - activity.endTimeMillis) <= 5_000L
        ) {
            activity.copy(
                totalDurationMillis = maxOf(previous.totalDurationMillis, activity.totalDurationMillis)
            )
        } else {
            activity
        }
        val enriched = applyPerAppAccentIfNeeded(withPreservedDuration, currentSettings)

        _activities.update { map -> map + (enriched.id to enriched) }

        // If a transient notification or quick control arrives, surface it right away —
        // ONLY when the notification is actually allowed (e.g. notifications toggle is ON & not filtered!)
        if (enriched is IslandActivity.Notification) {
            if (!isActivityAllowed(enriched, currentSettings, _contextState.value)) {
                return
            }
            _selectedId.value = enriched.id
            if (currentSettings.defaultNotificationsExpanded) {
                expand(autoCollapseSec = currentSettings.notificationAutoCollapseSec)
            }
            val dismissMs = (currentSettings.notificationAutoCollapseSec.coerceAtLeast(2) * 1000L)
            if (enriched.isTransient) {
                scheduleDismiss(enriched.id, dismissMs)
            }
        } else if (enriched is IslandActivity.Media) {
            if (!enriched.isPlaying && currentSettings.pausedMediaDismissSec > 0) {
                val alreadyPausedCountdown = previous is IslandActivity.Media &&
                    !previous.isPlaying &&
                    dismissJobs.containsKey(enriched.id)
                if (!alreadyPausedCountdown) {
                    scheduleDismiss(enriched.id, currentSettings.pausedMediaDismissSec * 1000L)
                }
            } else {
                dismissJobs.remove(enriched.id)?.cancel()
            }
        } else if (enriched is IslandActivity.QuickControl) {
            if (!isActivityAllowed(enriched, currentSettings, _contextState.value)) {
                return
            }
            _selectedId.value = enriched.id
            expand(autoCollapseSec = 4)
            scheduleDismiss(enriched.id, enriched.autoDismissMillis ?: 4_000L)
        } else if (enriched.isTransient && enriched.autoDismissMillis != null) {
            if (!isActivityAllowed(enriched, currentSettings, _contextState.value)) {
                return
            }
            // Never hijack an open Pet Hub/mini-game, Quick Reply, or already-expanded card
            // when a background transient (e.g. Bluetooth or Charging) arrives.
            val currentSelected = _selectedId.value
            val isProtectingUserFocus = _isQuickReplyFocused.value ||
                (_isExpanded.value && (currentSelected == IslandActivity.Pet.PET_HUB_ID || (currentSelected != null && currentSelected != enriched.id)))
            val isSameUpdate = previous != null && previous.id == enriched.id
            if (!isProtectingUserFocus && !isSameUpdate) {
                _selectedId.value = enriched.id
            }
            if (!isSameUpdate || !dismissJobs.containsKey(enriched.id)) {
                scheduleDismiss(enriched.id, enriched.autoDismissMillis!!)
            }
        } else {
            dismissJobs.remove(enriched.id)?.cancel()
        }
    }

    fun removeActivity(id: String) {
        dismissJobs.remove(id)?.cancel()
        _activities.update { map -> map - id }
        if (_selectedId.value == id) {
            _selectedId.value = null
            _isQuickReplyFocused.value = false
        }
        val hasVisibleActivity = _activities.value.values.any {
            isActivityAllowed(it, _settings.value, _contextState.value)
        }
        if (!hasVisibleActivity && !_chargingState.value.showChargingCard) {
            autoCollapseJob?.cancel()
            _isQuickReplyFocused.value = false
            _isExpanded.value = false
        }
    }

    fun clearAllTransient() {
        val transientIds = _activities.value.values.filter { it.isTransient }.map { it.id }
        transientIds.forEach { removeActivity(it) }
    }

    fun expand(autoCollapseSec: Int? = null) {
        if (_activities.value.isEmpty() && !_chargingState.value.showChargingCard) return
        _isExpanded.value = true
        autoCollapseJob?.cancel()
        if (autoCollapseSec != null && autoCollapseSec > 0) {
            autoCollapseJob = scope.launch {
                delay(autoCollapseSec * 1000L)
                if (!_isQuickReplyFocused.value) {
                    collapse()
                }
            }
        }
    }

    fun collapse() {
        autoCollapseJob?.cancel()
        _isQuickReplyFocused.value = false
        _isExpanded.value = false
        if (_activities.value.containsKey(IslandActivity.Pet.PET_HUB_ID)) {
            removeActivity(IslandActivity.Pet.PET_HUB_ID)
        }
    }

    fun toggleExpanded() {
        if (_isExpanded.value) collapse() else expand()
    }

    fun setQuickReplyFocused(focused: Boolean) {
        _isQuickReplyFocused.value = focused
        if (focused) {
            // Cancel auto-collapse & transient dismissal while user is typing a reply!
            autoCollapseJob?.cancel()
            val activeId = _selectedId.value ?: uiState.value.primaryActivity?.id
            if (activeId != null) {
                dismissJobs.remove(activeId)?.cancel()
            }
        }
    }

    fun selectActivity(id: String) {
        if (_activities.value.containsKey(id)) {
            _selectedId.value = id
        }
    }

    fun swapPrimaryAndSecondary() {
        val state = uiState.value
        val secondary = state.secondaryActivity ?: return
        _selectedId.value = secondary.id
    }

    fun cycleActivity(delta: Int) {
        val stack = uiState.value.activeStack
        if (stack.size <= 1) return
        val currentIdx = uiState.value.selectedIndex
        val nextIdx = (currentIdx + delta).mod(stack.size)
        _selectedId.value = stack[nextIdx].id
    }

    private fun scheduleDismiss(id: String, delayMillis: Long) {
        dismissJobs.remove(id)?.cancel()
        dismissJobs[id] = scope.launch {
            delay(delayMillis)
            if (!(_isExpanded.value && uiState.value.primaryActivity?.id == id && _isQuickReplyFocused.value)) {
                removeActivity(id)
            }
        }
    }

    private fun applyPerAppAccentIfNeeded(
        activity: IslandActivity,
        settings: IslandSettings
    ): IslandActivity {
        if (activity is IslandActivity.Notification) {
            val customColor = settings.perAppAccentColors[activity.packageName]
            if (customColor != null) {
                return activity.copy(accentColorArgb = customColor)
            }
        }
        return activity
    }

    private fun computeUiState(
        activitiesMap: Map<String, IslandActivity>,
        settings: IslandSettings,
        context: DeviceContextState,
        chargingState: ChargingOverlayState,
        petCompanionActive: Boolean,
        isExpanded: Boolean,
        isQuickReplyFocused: Boolean,
        selectedId: String?
    ): IslandUiState {
        val viewMode = context.activeViewMode
        val profile = settings.profileFor(viewMode)

        if (!settings.islandEnabled) {
            return IslandUiState(
                visualState = IslandVisualState.HIDDEN,
                suppressedReason = "Island disabled",
                activeViewMode = viewMode,
                activeProfile = profile,
                isFoldableDevice = context.isFoldableDevice,
                detectedCutoutSummary = context.detectedCutoutSummary,
                chargingState = chargingState,
                settings = settings,
                cutoutCalibrationGuideActive = context.cutoutCalibrationGuideActive
            )
        }

        // Per-view enablement + Smart Context Rules evaluation
        val suppression = evaluateSuppression(settings, context, viewMode, profile)
        if (suppression != null) {
            return IslandUiState(
                visualState = IslandVisualState.HIDDEN,
                suppressedReason = suppression,
                activeViewMode = viewMode,
                activeProfile = profile,
                isFoldableDevice = context.isFoldableDevice,
                detectedCutoutSummary = context.detectedCutoutSummary,
                chargingState = chargingState,
                settings = settings,
                cutoutCalibrationGuideActive = context.cutoutCalibrationGuideActive
            )
        }

        val orderMap = settings.cardOrder.withIndex().associate { (idx, type) -> type to idx }

        val filteredSorted = activitiesMap.values
            .filter { activity ->
                isActivityAllowed(activity, settings, context) &&
                    !(activity is IslandActivity.Charging && chargingState.isDoneCharging && chargingState.isDoneChargingDismissed)
            }
            .sortedWith(
                compareBy<IslandActivity>(
                    // QuickControls always surface first while open
                    { if (it is IslandActivity.QuickControl) -2 else 0 },
                    // Fresh transient notifications surface ahead of ongoing activities
                    { if (it is IslandActivity.Notification && it.isTransient) -1 else 0 },
                    // User-configured card order
                    { orderMap[it.cardType] ?: Int.MAX_VALUE },
                    // Actively playing media ahead of paused media
                    { if (it is IslandActivity.Media && it.isPlaying) 0 else 1 },
                    // Most recent first within same card type
                    { -it.timestampMillis }
                )
            )

        if (filteredSorted.isEmpty()) {
            val hasChargingRing = chargingState.isCharging && settings.showChargingEdgeRing
            val visual = when {
                isExpanded && chargingState.showChargingCard -> IslandVisualState.EXPANDED
                profile.showWhenIdle || hasChargingRing || petCompanionActive -> IslandVisualState.IDLE
                else -> IslandVisualState.HIDDEN
            }
            return IslandUiState(
                visualState = visual,
                activeViewMode = viewMode,
                activeProfile = profile,
                isFoldableDevice = context.isFoldableDevice,
                detectedCutoutSummary = context.detectedCutoutSummary,
                chargingState = chargingState,
                settings = settings,
                cutoutCalibrationGuideActive = context.cutoutCalibrationGuideActive
            )
        }

        val selectedIdx = selectedId
            ?.let { id -> filteredSorted.indexOfFirst { it.id == id } }
            ?.takeIf { it >= 0 }
            ?: 0

        val primary = filteredSorted[selectedIdx]
        val secondary = if (settings.enableMultiActivitySplit && filteredSorted.size >= 2) {
            // Pair primary with a different card type in the compact pill (multiple media apps share the swipeable media slot)
            filteredSorted.firstOrNull { it.id != primary.id && it.cardType != primary.cardType }
        } else {
            null
        }

        val visualState = when {
            isExpanded -> IslandVisualState.EXPANDED
            secondary != null -> IslandVisualState.SPLIT
            else -> IslandVisualState.COMPACT
        }

        return IslandUiState(
            visualState = visualState,
            primaryActivity = primary,
            secondaryActivity = secondary,
            activeStack = filteredSorted,
            selectedIndex = selectedIdx,
            isQuickReplyFocused = isQuickReplyFocused,
            suppressedReason = null,
            activeViewMode = viewMode,
            activeProfile = profile,
            isFoldableDevice = context.isFoldableDevice,
            detectedCutoutSummary = context.detectedCutoutSummary,
            chargingState = chargingState,
            settings = settings,
            cutoutCalibrationGuideActive = context.cutoutCalibrationGuideActive
        )
    }

    private fun evaluateSuppression(
        settings: IslandSettings,
        context: DeviceContextState,
        viewMode: DisplayViewMode,
        profile: ViewProfileConfig
    ): String? {
        if (context.isScreenOff) return "Screen off"
        if (!profile.enabled) return "Disabled in ${viewMode.shortLabel} view"
        if (settings.hideOnLockScreen && context.isLocked) return "Hidden on lock screen"
        if (settings.hideInGames && context.isInGame) return "Auto-hidden in game"
        if (settings.hideInFullscreen && context.isFullscreen) return "Auto-hidden in fullscreen"
        if (settings.hideInLandscape && context.isLandscape) return "Auto-hidden in landscape"
        return null
    }

    private fun isActivityAllowed(
        activity: IslandActivity,
        settings: IslandSettings,
        context: DeviceContextState
    ): Boolean {
        if (activity is IslandActivity.QuickControl) return true
        if (activity is IslandActivity.Pet) return true
        if (activity.cardType !in settings.enabledCardTypes) return false

        if (activity is IslandActivity.Notification) {
            if (settings.blockSilentNotifications && activity.isSilentOrLow) return false
            if (settings.useAppAllowlist && activity.packageName !in settings.allowedPackages) {
                return false
            }
            if (settings.respectDndFocus && context.isDndActive) {
                if (activity.packageName !in settings.focusAllowedPackages) return false
            }
        }
        return true
    }
}
