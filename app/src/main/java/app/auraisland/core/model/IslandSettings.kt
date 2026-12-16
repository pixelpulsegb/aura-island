package app.auraisland.core.model

enum class GestureAction(val label: String) {
    EXPAND_OR_COLLAPSE("Expand / Collapse Island"),
    OPEN_ACTIVE_APP("Open Active App"),
    TAKE_SCREENSHOT("Take Screenshot"),
    TOGGLE_FLASHLIGHT("Toggle Flashlight"),
    CYCLE_RINGER_MODE("Cycle Sound / Vibrate / Silent"),
    OPEN_VOLUME_CARD("Open Volume Card"),
    OPEN_BRIGHTNESS_CARD("Open Brightness Card"),
    OPEN_AUDIO_SWITCHER("Audio Output Switcher"),
    LAUNCH_ASSISTANT("Launch Digital Assistant"),
    LAUNCH_APP("Launch Selected App"),
    TOGGLE_PINNED_NOTE("Show / Hide Pinned Note"),
    LOCK_SCREEN("Lock Screen"),
    NONE("Do Nothing")
}

enum class HapticPattern(val label: String, val description: String) {
    EXPRESSIVE_SPRING("Expressive Spring", "Crisp double-pulse tactile snap"),
    CRISP_TICK("Crisp Tick", "Single sharp mechanical click"),
    SOFT_THUD("Soft Thud", "Gentle low-frequency cushion"),
    DOUBLE_PULSE("Double Pulse", "Two balanced confirmation pulses"),
    OFF("Off", "No haptic feedback")
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class PillOutlineMode(val label: String, val description: String) {
    CHARGING_ONLY("Charging Only", "Animated ring while charging; stealth black otherwise"),
    ALWAYS_ON("Always On", "Subtle AMOLED-safe outline at all times; animates while charging"),
    OFF("Off", "Pure stealth black pill with no outline or charging ring")
}

data class PillOutlinePreset(val name: String, val argb: Long)

val PillOutlineColorPresets = listOf(
    PillOutlinePreset("Aurora Violet", 0xFFD0BCFFL),
    PillOutlinePreset("Emerald Mint", 0xFF4ADE80L),
    PillOutlinePreset("Cyber Cyan", 0xFF38BDF8L),
    PillOutlinePreset("Sunset Coral", 0xFFFB7185L),
    PillOutlinePreset("Solar Gold", 0xFFFBBF24L),
    PillOutlinePreset("Ice White", 0xFFF4F4F5L)
)

enum class BurnInProtectionLevel(
    val label: String,
    val description: String,
    val delaySeconds: Int,
    val dimmedAlpha: Float
) {
    OFF("Off", "Keep island at full brightness", 0, 1.0f),
    SUBTLE("Subtle", "Minimal dimming of persistent content", 25, 0.86f),
    BALANCED("Balanced", "Gradual dimming of content & edge glow", 15, 0.72f),
    ENHANCED("Enhanced", "Earlier and more noticeable OLED protection", 8, 0.56f)
}

enum class DisplayViewMode(val shortLabel: String, val fullLabel: String, val isFoldableOnly: Boolean = false) {
    PORTRAIT("Portrait", "Portrait (Outer / Phone)"),
    LANDSCAPE("Landscape", "Landscape"),
    UNFOLDED_PORTRAIT("Inner Port.", "Foldable Inner Portrait", isFoldableOnly = true),
    UNFOLDED_LANDSCAPE("Inner Land.", "Foldable Inner Landscape", isFoldableOnly = true)
}

data class ViewProfileConfig(
    val enabled: Boolean = true,
    val showWhenIdle: Boolean = true,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 16f,
    val baseWidthDp: Float = 34f,
    val baseHeightDp: Float = 34f,
    val cornerRadiusDp: Float = 24f
)

data class IslandSettings(
    val islandEnabled: Boolean = true,

    // Cutout positioning & geometry (dp) — active portrait defaults (mirrored in viewProfiles)
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 16f,
    val baseWidthDp: Float = 34f,
    val baseHeightDp: Float = 34f,
    val cornerRadiusDp: Float = 24f,
    val hasAutoDetectedCutout: Boolean = false,
    // Easy Island pill size boost (expands the capsule cleanly without distorting camera cutout dead-zone)
    val pillWidthBoostDp: Float = 0f,
    val pillHeightBoostDp: Float = 0f,

    // Per-view profiles (Portrait, Landscape, Foldable Inner Portrait, Foldable Inner Landscape)
    val viewProfiles: Map<DisplayViewMode, ViewProfileConfig> = defaultViewProfiles(),

    // Charging edge progress ring & custom pill outline
    val showChargingEdgeRing: Boolean = true,
    val pillOutlineMode: PillOutlineMode = PillOutlineMode.CHARGING_ONLY,
    val pillOutlineUseDynamicColor: Boolean = true,
    val pillOutlineColorArgb: Long = 0xFF4ADE80L,
    val pillOutlineWidthDp: Float = 1.5f,

    // Appearance & OLED protection
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val pureBlackDarkTheme: Boolean = true,
    val burnInProtection: BurnInProtectionLevel = BurnInProtectionLevel.BALANCED,
    val burnInDimmedOpacityPercent: Int = 72,
    val burnInDimUntilTap: Boolean = false,

    // Inactive paused media auto-hide delay in seconds (0 = Never)
    val pausedMediaDismissSec: Int = 30,

    // Multi-activity upgrade
    val enableMultiActivitySplit: Boolean = true,

    // Shizuku elevated integration
    val shizukuSuppressHeadsUp: Boolean = false,
    val shizukuHideStatusBarNotifIcons: Boolean = false,

    // Notification management — pop-out cards enabled by default like Expressive Island
    val defaultNotificationsExpanded: Boolean = true,
    val notificationAutoCollapseSec: Int = 5,
    val blockSilentNotifications: Boolean = true,
    val blockLowImportanceNotifications: Boolean = true,
    val useAppAllowlist: Boolean = false,
    val allowedPackages: Set<String> = emptySet(),
    val perAppAccentColors: Map<String, Long> = emptyMap(),

    // Smart context rules upgrade
    val hideInFullscreen: Boolean = true,
    val hideInLandscape: Boolean = true,
    val hideInGames: Boolean = true,
    val hideOnLockScreen: Boolean = false,
    val respectDndFocus: Boolean = true,
    val focusAllowedPackages: Set<String> = emptySet(),

    // Gestures & shortcuts
    val singleTapWhenIdle: GestureAction = GestureAction.OPEN_VOLUME_CARD,
    val longPressAction: GestureAction = GestureAction.TOGGLE_FLASHLIGHT,
    val shortcutAppPackage: String = "",
    val hapticPattern: HapticPattern = HapticPattern.EXPRESSIVE_SPRING,

    // Card integrations & order
    val enabledCardTypes: Set<CardType> = CardType.entries.filter { it.defaultEnabled }.toSet(),
    val cardOrder: List<CardType> = CardType.defaultOrder,

    // Extensible custom card API & pinned note upgrade
    val customIntentApiEnabled: Boolean = true,
    val customApiSecretToken: String = "",
    val pinnedNoteText: String = "",
    val pinnedNoteVisible: Boolean = false
) {
    fun effectiveBurnInDimmedAlpha(): Float =
        if (burnInProtection == BurnInProtectionLevel.OFF) {
            1.0f
        } else {
            burnInDimmedOpacityPercent.coerceIn(10, 90) / 100f
        }

    fun profileFor(mode: DisplayViewMode): ViewProfileConfig =
        viewProfiles[mode] ?: defaultViewProfiles().getValue(mode)

    fun withUpdatedProfile(
        mode: DisplayViewMode,
        transform: (ViewProfileConfig) -> ViewProfileConfig
    ): IslandSettings {
        val current = profileFor(mode)
        val updated = transform(current)
        val nextMap = viewProfiles + (mode to updated)
        return if (mode == DisplayViewMode.PORTRAIT) {
            copy(
                offsetXDp = updated.offsetXDp,
                offsetYDp = updated.offsetYDp,
                baseWidthDp = updated.baseWidthDp,
                baseHeightDp = updated.baseHeightDp,
                cornerRadiusDp = updated.cornerRadiusDp,
                viewProfiles = nextMap
            )
        } else {
            copy(viewProfiles = nextMap)
        }
    }

    companion object {
        fun defaultViewProfiles(
            portraitX: Float = 0f,
            portraitY: Float = 16f,
            portraitW: Float = 34f,
            portraitH: Float = 34f,
            portraitCorner: Float = 24f,
            landscapeEnabled: Boolean = false
        ): Map<DisplayViewMode, ViewProfileConfig> = mapOf(
            DisplayViewMode.PORTRAIT to ViewProfileConfig(
                enabled = true,
                showWhenIdle = true,
                offsetXDp = portraitX,
                offsetYDp = portraitY,
                baseWidthDp = portraitW,
                baseHeightDp = portraitH,
                cornerRadiusDp = portraitCorner
            ),
            DisplayViewMode.LANDSCAPE to ViewProfileConfig(
                enabled = landscapeEnabled,
                showWhenIdle = false,
                offsetXDp = 0f,
                offsetYDp = 8f,
                baseWidthDp = 30f,
                baseHeightDp = 30f,
                cornerRadiusDp = 20f
            ),
            DisplayViewMode.UNFOLDED_PORTRAIT to ViewProfileConfig(
                enabled = true,
                showWhenIdle = true,
                offsetXDp = 0f,
                offsetYDp = 12f,
                baseWidthDp = 32f,
                baseHeightDp = 32f,
                cornerRadiusDp = 22f
            ),
            DisplayViewMode.UNFOLDED_LANDSCAPE to ViewProfileConfig(
                enabled = false,
                showWhenIdle = false,
                offsetXDp = 0f,
                offsetYDp = 8f,
                baseWidthDp = 30f,
                baseHeightDp = 30f,
                cornerRadiusDp = 20f
            )
        )
    }
}
