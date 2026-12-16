package app.auraisland.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.auraisland.core.model.AppThemeMode
import app.auraisland.core.model.BurnInProtectionLevel
import app.auraisland.core.model.CardType
import app.auraisland.core.model.DisplayViewMode
import app.auraisland.core.model.GestureAction
import app.auraisland.core.model.HapticPattern
import app.auraisland.core.model.IslandSettings
import app.auraisland.core.model.PillOutlineMode
import app.auraisland.core.model.ViewProfileConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aura_island_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val BASE_WIDTH = floatPreferencesKey("base_width_dp")
        val BASE_HEIGHT = floatPreferencesKey("base_height_dp")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val AUTO_DETECTED_CUTOUT = booleanPreferencesKey("has_auto_detected_cutout")
        val PILL_WIDTH_BOOST = floatPreferencesKey("pill_width_boost_dp")
        val PILL_HEIGHT_BOOST = floatPreferencesKey("pill_height_boost_dp")
        val VIEW_PROFILES = stringPreferencesKey("view_profiles_v1")
        val CHARGING_EDGE_RING = booleanPreferencesKey("show_charging_edge_ring")
        val PILL_OUTLINE_MODE = stringPreferencesKey("pill_outline_mode")
        val PILL_OUTLINE_DYNAMIC = booleanPreferencesKey("pill_outline_use_dynamic_color")
        val PILL_OUTLINE_COLOR_ARGB = longPreferencesKey("pill_outline_color_argb")
        val PILL_OUTLINE_WIDTH_DP = floatPreferencesKey("pill_outline_width_dp")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PURE_BLACK = booleanPreferencesKey("pure_black_dark_theme")
        val BURN_IN_LEVEL = stringPreferencesKey("burn_in_level")
        val BURN_IN_DIMMED_OPACITY_PCT = intPreferencesKey("burn_in_dimmed_opacity_pct")
        val BURN_IN_DIM_UNTIL_TAP = booleanPreferencesKey("burn_in_dim_until_tap")
        val PAUSED_MEDIA_DISMISS_SEC = intPreferencesKey("paused_media_dismiss_sec")
        val MULTI_ACTIVITY = booleanPreferencesKey("multi_activity_split")
        val SHIZUKU_SUPPRESS_HEADS_UP = booleanPreferencesKey("shizuku_suppress_heads_up")
        val SHIZUKU_HIDE_STATUS_ICONS = booleanPreferencesKey("shizuku_hide_status_icons")

        val NOTIF_EXPANDED = booleanPreferencesKey("notif_expanded")
        val NOTIF_COLLAPSE_SEC = intPreferencesKey("notif_collapse_sec")
        val BLOCK_SILENT = booleanPreferencesKey("block_silent")
        val BLOCK_LOW = booleanPreferencesKey("block_low")
        val USE_ALLOWLIST = booleanPreferencesKey("use_allowlist")
        val ALLOWED_PACKAGES = stringSetPreferencesKey("allowed_packages")
        val PER_APP_COLORS = stringPreferencesKey("per_app_colors")

        val HIDE_FULLSCREEN = booleanPreferencesKey("hide_fullscreen")
        val HIDE_LANDSCAPE = booleanPreferencesKey("hide_landscape")
        val HIDE_GAMES = booleanPreferencesKey("hide_games")
        val HIDE_LOCKSCREEN = booleanPreferencesKey("hide_lockscreen")
        val RESPECT_DND = booleanPreferencesKey("respect_dnd")
        val FOCUS_PACKAGES = stringSetPreferencesKey("focus_packages")

        val SINGLE_TAP_IDLE = stringPreferencesKey("single_tap_idle")
        val LONG_PRESS = stringPreferencesKey("long_press")
        val SHORTCUT_APP = stringPreferencesKey("shortcut_app")
        val HAPTIC_PATTERN = stringPreferencesKey("haptic_pattern")

        val ENABLED_CARDS = stringSetPreferencesKey("enabled_cards")
        val CARD_ORDER = stringPreferencesKey("card_order")

        val CUSTOM_API_ENABLED = booleanPreferencesKey("custom_api_enabled")
        val CUSTOM_API_TOKEN = stringPreferencesKey("custom_api_token")
        val PINNED_NOTE_TEXT = stringPreferencesKey("pinned_note_text")
        val PINNED_NOTE_VISIBLE = booleanPreferencesKey("pinned_note_visible")
    }

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data.map { prefs ->
        prefsToSettings(prefs)
    }

    suspend fun update(transform: (IslandSettings) -> IslandSettings) {
        context.islandDataStore.edit { prefs ->
            val current = prefsToSettings(prefs)
            val next = transform(current)
            prefs[Keys.ISLAND_ENABLED] = next.islandEnabled
            prefs[Keys.OFFSET_X] = next.offsetXDp
            prefs[Keys.OFFSET_Y] = next.offsetYDp
            prefs[Keys.BASE_WIDTH] = next.baseWidthDp
            prefs[Keys.BASE_HEIGHT] = next.baseHeightDp
            prefs[Keys.CORNER_RADIUS] = next.cornerRadiusDp
            prefs[Keys.AUTO_DETECTED_CUTOUT] = next.hasAutoDetectedCutout
            prefs[Keys.PILL_WIDTH_BOOST] = next.pillWidthBoostDp
            prefs[Keys.PILL_HEIGHT_BOOST] = next.pillHeightBoostDp
            prefs[Keys.VIEW_PROFILES] = encodeViewProfiles(next.viewProfiles)
            prefs[Keys.CHARGING_EDGE_RING] = next.showChargingEdgeRing
            prefs[Keys.PILL_OUTLINE_MODE] = next.pillOutlineMode.name
            prefs[Keys.PILL_OUTLINE_DYNAMIC] = next.pillOutlineUseDynamicColor
            prefs[Keys.PILL_OUTLINE_COLOR_ARGB] = next.pillOutlineColorArgb
            prefs[Keys.PILL_OUTLINE_WIDTH_DP] = next.pillOutlineWidthDp
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.PURE_BLACK] = next.pureBlackDarkTheme
            prefs[Keys.BURN_IN_LEVEL] = next.burnInProtection.name
            prefs[Keys.BURN_IN_DIMMED_OPACITY_PCT] = next.burnInDimmedOpacityPercent.coerceIn(10, 90)
            prefs[Keys.BURN_IN_DIM_UNTIL_TAP] = next.burnInDimUntilTap
            prefs[Keys.PAUSED_MEDIA_DISMISS_SEC] = next.pausedMediaDismissSec
            prefs[Keys.MULTI_ACTIVITY] = next.enableMultiActivitySplit
            prefs[Keys.SHIZUKU_SUPPRESS_HEADS_UP] = next.shizukuSuppressHeadsUp
            prefs[Keys.SHIZUKU_HIDE_STATUS_ICONS] = next.shizukuHideStatusBarNotifIcons
            prefs[Keys.NOTIF_EXPANDED] = next.defaultNotificationsExpanded
            prefs[Keys.NOTIF_COLLAPSE_SEC] = next.notificationAutoCollapseSec
            prefs[Keys.BLOCK_SILENT] = next.blockSilentNotifications
            prefs[Keys.BLOCK_LOW] = next.blockLowImportanceNotifications
            prefs[Keys.USE_ALLOWLIST] = next.useAppAllowlist
            prefs[Keys.ALLOWED_PACKAGES] = next.allowedPackages
            prefs[Keys.PER_APP_COLORS] = encodeColorMap(next.perAppAccentColors)
            prefs[Keys.HIDE_FULLSCREEN] = next.hideInFullscreen
            prefs[Keys.HIDE_LANDSCAPE] = next.hideInLandscape
            prefs[Keys.HIDE_GAMES] = next.hideInGames
            prefs[Keys.HIDE_LOCKSCREEN] = next.hideOnLockScreen
            prefs[Keys.RESPECT_DND] = next.respectDndFocus
            prefs[Keys.FOCUS_PACKAGES] = next.focusAllowedPackages
            prefs[Keys.SINGLE_TAP_IDLE] = next.singleTapWhenIdle.name
            prefs[Keys.LONG_PRESS] = next.longPressAction.name
            prefs[Keys.SHORTCUT_APP] = next.shortcutAppPackage
            prefs[Keys.HAPTIC_PATTERN] = next.hapticPattern.name
            prefs[Keys.ENABLED_CARDS] = next.enabledCardTypes.map { it.name }.toSet()
            prefs[Keys.CARD_ORDER] = next.cardOrder.joinToString(",") { it.name }
            prefs[Keys.CUSTOM_API_ENABLED] = next.customIntentApiEnabled
            prefs[Keys.CUSTOM_API_TOKEN] = next.customApiSecretToken
            prefs[Keys.PINNED_NOTE_TEXT] = next.pinnedNoteText
            prefs[Keys.PINNED_NOTE_VISIBLE] = next.pinnedNoteVisible
        }
    }

    private fun prefsToSettings(prefs: Preferences): IslandSettings {
        val default = IslandSettings()
        val enabledCards = prefs[Keys.ENABLED_CARDS]
            ?.mapNotNull { name -> runCatching { CardType.valueOf(name) }.getOrNull() }
            ?.toSet()
            ?: default.enabledCardTypes
        val parsedOrder = prefs[Keys.CARD_ORDER]
            ?.split(",")
            ?.mapNotNull { name -> runCatching { CardType.valueOf(name) }.getOrNull() }
            ?.let { existing -> existing + CardType.entries.filterNot { it in existing } }
            ?: default.cardOrder

        val offsetX = prefs[Keys.OFFSET_X] ?: default.offsetXDp
        val offsetY = prefs[Keys.OFFSET_Y] ?: default.offsetYDp
        val baseW = prefs[Keys.BASE_WIDTH] ?: default.baseWidthDp
        val baseH = prefs[Keys.BASE_HEIGHT] ?: default.baseHeightDp
        val corner = prefs[Keys.CORNER_RADIUS] ?: default.cornerRadiusDp
        val hideLand = prefs[Keys.HIDE_LANDSCAPE] ?: default.hideInLandscape

        val fallbackProfiles = IslandSettings.defaultViewProfiles(
            portraitX = offsetX,
            portraitY = offsetY,
            portraitW = baseW,
            portraitH = baseH,
            portraitCorner = corner,
            landscapeEnabled = !hideLand
        )
        val profiles = decodeViewProfiles(prefs[Keys.VIEW_PROFILES], fallbackProfiles)

        val storedOutlineRaw = prefs[Keys.PILL_OUTLINE_MODE]
        val (migratedOutlineMode, migratedUseDynamic) = when (storedOutlineRaw) {
            "DYNAMIC_ACCENT" -> PillOutlineMode.ALWAYS_ON to true
            "CUSTOM_COLOR" -> PillOutlineMode.ALWAYS_ON to false
            else -> {
                val parsed = storedOutlineRaw?.let { runCatching { PillOutlineMode.valueOf(it) }.getOrNull() }
                    ?: default.pillOutlineMode
                val dyn = prefs[Keys.PILL_OUTLINE_DYNAMIC] ?: default.pillOutlineUseDynamicColor
                parsed to dyn
            }
        }

        val parsedBurnIn = prefs[Keys.BURN_IN_LEVEL]
            ?.let { runCatching { BurnInProtectionLevel.valueOf(it) }.getOrNull() }
            ?: default.burnInProtection
        val defaultOpacityForPreset = (parsedBurnIn.dimmedAlpha * 100f).toInt().coerceIn(10, 90)

        return IslandSettings(
            islandEnabled = prefs[Keys.ISLAND_ENABLED] ?: default.islandEnabled,
            offsetXDp = offsetX,
            offsetYDp = offsetY,
            baseWidthDp = baseW,
            baseHeightDp = baseH,
            cornerRadiusDp = corner,
            hasAutoDetectedCutout = prefs[Keys.AUTO_DETECTED_CUTOUT] ?: default.hasAutoDetectedCutout,
            pillWidthBoostDp = (prefs[Keys.PILL_WIDTH_BOOST] ?: default.pillWidthBoostDp).coerceIn(0f, 96f),
            pillHeightBoostDp = (prefs[Keys.PILL_HEIGHT_BOOST] ?: default.pillHeightBoostDp).coerceIn(0f, 16f),
            viewProfiles = profiles,
            showChargingEdgeRing = prefs[Keys.CHARGING_EDGE_RING] ?: default.showChargingEdgeRing,
            pillOutlineMode = migratedOutlineMode,
            pillOutlineUseDynamicColor = migratedUseDynamic,
            pillOutlineColorArgb = prefs[Keys.PILL_OUTLINE_COLOR_ARGB] ?: default.pillOutlineColorArgb,
            pillOutlineWidthDp = (prefs[Keys.PILL_OUTLINE_WIDTH_DP] ?: default.pillOutlineWidthDp).coerceIn(1f, 2.5f),
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: default.themeMode,
            pureBlackDarkTheme = prefs[Keys.PURE_BLACK] ?: default.pureBlackDarkTheme,
            burnInProtection = parsedBurnIn,
            burnInDimmedOpacityPercent = (prefs[Keys.BURN_IN_DIMMED_OPACITY_PCT] ?: defaultOpacityForPreset).coerceIn(10, 90),
            burnInDimUntilTap = prefs[Keys.BURN_IN_DIM_UNTIL_TAP] ?: default.burnInDimUntilTap,
            pausedMediaDismissSec = prefs[Keys.PAUSED_MEDIA_DISMISS_SEC] ?: default.pausedMediaDismissSec,
            enableMultiActivitySplit = prefs[Keys.MULTI_ACTIVITY] ?: default.enableMultiActivitySplit,
            shizukuSuppressHeadsUp = prefs[Keys.SHIZUKU_SUPPRESS_HEADS_UP] ?: default.shizukuSuppressHeadsUp,
            shizukuHideStatusBarNotifIcons = prefs[Keys.SHIZUKU_HIDE_STATUS_ICONS] ?: default.shizukuHideStatusBarNotifIcons,
            defaultNotificationsExpanded = prefs[Keys.NOTIF_EXPANDED] ?: default.defaultNotificationsExpanded,
            notificationAutoCollapseSec = prefs[Keys.NOTIF_COLLAPSE_SEC] ?: default.notificationAutoCollapseSec,
            blockSilentNotifications = prefs[Keys.BLOCK_SILENT] ?: default.blockSilentNotifications,
            blockLowImportanceNotifications = prefs[Keys.BLOCK_LOW] ?: default.blockLowImportanceNotifications,
            useAppAllowlist = prefs[Keys.USE_ALLOWLIST] ?: default.useAppAllowlist,
            allowedPackages = prefs[Keys.ALLOWED_PACKAGES] ?: default.allowedPackages,
            perAppAccentColors = decodeColorMap(prefs[Keys.PER_APP_COLORS]),
            hideInFullscreen = prefs[Keys.HIDE_FULLSCREEN] ?: default.hideInFullscreen,
            hideInLandscape = hideLand,
            hideInGames = prefs[Keys.HIDE_GAMES] ?: default.hideInGames,
            hideOnLockScreen = prefs[Keys.HIDE_LOCKSCREEN] ?: default.hideOnLockScreen,
            respectDndFocus = prefs[Keys.RESPECT_DND] ?: default.respectDndFocus,
            focusAllowedPackages = prefs[Keys.FOCUS_PACKAGES] ?: default.focusAllowedPackages,
            singleTapWhenIdle = prefs[Keys.SINGLE_TAP_IDLE]
                ?.let { runCatching { GestureAction.valueOf(it) }.getOrNull() }
                ?: default.singleTapWhenIdle,
            longPressAction = prefs[Keys.LONG_PRESS]
                ?.let { runCatching { GestureAction.valueOf(it) }.getOrNull() }
                ?: default.longPressAction,
            shortcutAppPackage = prefs[Keys.SHORTCUT_APP] ?: default.shortcutAppPackage,
            hapticPattern = prefs[Keys.HAPTIC_PATTERN]
                ?.let { runCatching { HapticPattern.valueOf(it) }.getOrNull() }
                ?: default.hapticPattern,
            enabledCardTypes = enabledCards,
            cardOrder = parsedOrder,
            customIntentApiEnabled = prefs[Keys.CUSTOM_API_ENABLED] ?: default.customIntentApiEnabled,
            customApiSecretToken = prefs[Keys.CUSTOM_API_TOKEN] ?: default.customApiSecretToken,
            pinnedNoteText = prefs[Keys.PINNED_NOTE_TEXT] ?: default.pinnedNoteText,
            pinnedNoteVisible = prefs[Keys.PINNED_NOTE_VISIBLE] ?: default.pinnedNoteVisible
        )
    }

    private fun encodeViewProfiles(map: Map<DisplayViewMode, ViewProfileConfig>): String =
        map.entries.joinToString("|") { (mode, cfg) ->
            listOf(
                mode.name,
                if (cfg.enabled) "1" else "0",
                if (cfg.showWhenIdle) "1" else "0",
                cfg.offsetXDp.toString(),
                cfg.offsetYDp.toString(),
                cfg.baseWidthDp.toString(),
                cfg.baseHeightDp.toString(),
                cfg.cornerRadiusDp.toString()
            ).joinToString(",")
        }

    private fun decodeViewProfiles(
        raw: String?,
        fallback: Map<DisplayViewMode, ViewProfileConfig>
    ): Map<DisplayViewMode, ViewProfileConfig> {
        if (raw.isNullOrBlank()) return fallback
        val parsed = mutableMapOf<DisplayViewMode, ViewProfileConfig>()
        raw.split("|").forEach { entry ->
            val p = entry.split(",")
            if (p.size == 8) {
                val mode = runCatching { DisplayViewMode.valueOf(p[0]) }.getOrNull() ?: return@forEach
                parsed[mode] = ViewProfileConfig(
                    enabled = p[1] == "1",
                    showWhenIdle = p[2] == "1",
                    offsetXDp = p[3].toFloatOrNull() ?: 0f,
                    offsetYDp = p[4].toFloatOrNull() ?: 16f,
                    baseWidthDp = p[5].toFloatOrNull() ?: 34f,
                    baseHeightDp = p[6].toFloatOrNull() ?: 34f,
                    cornerRadiusDp = p[7].toFloatOrNull() ?: 24f
                )
            }
        }
        return fallback + parsed
    }

    private fun encodeColorMap(map: Map<String, Long>): String =
        map.entries.joinToString(";") { "${it.key}=${it.value}" }

    private fun decodeColorMap(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("=")
            if (parts.size == 2) {
                val color = parts[1].toLongOrNull() ?: return@mapNotNull null
                parts[0] to color
            } else {
                null
            }
        }.toMap()
    }
}
