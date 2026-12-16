package app.auraisland.core.model

import android.graphics.Bitmap

enum class CardType(
    val displayName: String,
    val description: String,
    val defaultEnabled: Boolean = true
) {
    NOTIFICATION("Notifications", "Incoming alerts with inline quick-reply & actions"),
    MEDIA("Media Player", "Music, podcasts & audiobooks with album-art color"),
    TIMER("Clock & Timers", "Active countdown timers & stopwatches"),
    NAVIGATION("Navigation", "Turn-by-turn directions from Google Maps & Waze"),
    CHARGING("Charging & Battery", "Plug-in popups, fast & wireless charging status"),
    BLUETOOTH("Bluetooth & Audio", "Earbuds battery popups & quick audio output switcher"),
    PROGRESS("Live Progress", "Downloads, app installs, uploads & file transfers"),
    FLASHLIGHT("Flashlight", "Torch status with granular brightness slider"),
    RECORDER("Voice Recorder", "Active voice recording indicator & duration"),
    CUSTOM_CARD("Custom API Cards", "Tasker / Intent / webhook-driven live cards"),
    PINNED_NOTE("Pinned Quick Note", "Keep a quick reminder or clipboard snippet pinned"),
    ISLAND_PET("Island Pet", "Pixel companion, step counter rewards & mini-games");

    companion object {
        val defaultOrder: List<CardType> = entries.toList()
    }
}

data class NotificationActionItem(
    val index: Int,
    val title: String,
    val isReply: Boolean = false
)

data class MediaCustomActionItem(
    val action: String,
    val label: String,
    val iconBitmap: Bitmap? = null
)

enum class ProgressCategory {
    DOWNLOAD, UPLOAD, INSTALL, COPY, GENERIC
}

enum class NavigationTurnType {
    STRAIGHT, LEFT, RIGHT, SLIGHT_LEFT, SLIGHT_RIGHT, U_TURN, ARRIVE, ROUNDABOUT
}

enum class BluetoothDeviceKind {
    EARBUDS, HEADPHONES, SPEAKER, WATCH, CAR, GENERIC
}

data class AudioRouteOption(
    val id: String,
    val name: String,
    val kind: BluetoothDeviceKind,
    val isActive: Boolean,
    val batteryPercent: Int? = null
)

enum class QuickControlKind {
    VOLUME, BRIGHTNESS, RINGER_MODE, AUDIO_OUTPUT
}

enum class RingerModeState {
    SOUND, VIBRATE, SILENT
}

sealed interface IslandActivity {
    val id: String
    val cardType: CardType
    val timestampMillis: Long
    val accentColorArgb: Long?
    val isTransient: Boolean
    val autoDismissMillis: Long?

    data class Media(
        override val id: String = "media_active",
        val packageName: String,
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val positionMillis: Long = 0L,
        val durationMillis: Long = 0L,
        val playbackSpeed: Float = 1f,
        val positionUpdateElapsedMs: Long = 0L,
        val albumArt: Bitmap? = null,
        val customActions: List<MediaCustomActionItem> = emptyList(),
        override val accentColorArgb: Long? = null,
        override val timestampMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val cardType: CardType = CardType.MEDIA
        override val isTransient: Boolean = false
        override val autoDismissMillis: Long? = null

        fun currentPositionMillis(
            nowElapsedMs: Long,
            nowWallMs: Long = System.currentTimeMillis()
        ): Long {
            val basePos = positionMillis.coerceAtLeast(0L)
            val computed = if (!isPlaying) {
                basePos
            } else {
                val effectiveSpeed = if (playbackSpeed > 0f) playbackSpeed else 1f
                val elapsedDeltaMs = when {
                    positionUpdateElapsedMs > 0L -> (nowElapsedMs - positionUpdateElapsedMs).coerceAtLeast(0L)
                    else -> (nowWallMs - timestampMillis).coerceAtLeast(0L)
                }
                basePos + (elapsedDeltaMs * effectiveSpeed).toLong()
            }
            return if (durationMillis > 0L) {
                computed.coerceIn(0L, durationMillis)
            } else {
                computed.coerceAtLeast(0L)
            }
        }
    }

    data class Notification(
        override val id: String,
        val notificationKey: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val body: String,
        val appIcon: Bitmap? = null,
        val canReply: Boolean = false,
        val replyHint: String = "Reply…",
        val actions: List<NotificationActionItem> = emptyList(),
        val isOngoing: Boolean = false,
        val isSilentOrLow: Boolean = false,
        override val accentColorArgb: Long? = null,
        override val timestampMillis: Long = System.currentTimeMillis(),
        override val autoDismissMillis: Long? = 6_000L
    ) : IslandActivity {
        override val cardType: CardType = CardType.NOTIFICATION
        override val isTransient: Boolean = !isOngoing
    }

    data class Timer(
        override val id: String,
        val label: String,
        val isStopwatch: Boolean = false,
        val baseElapsedMillis: Long = 0L,
        val endTimeMillis: Long = 0L,
        val totalDurationMillis: Long = 0L,
        val isPaused: Boolean = false,
        val sourcePackage: String = "",
        val notificationKey: String = "",
        val actions: List<NotificationActionItem> = emptyList(),
        override val accentColorArgb: Long? = 0xFFFFB74D,
        override val timestampMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val cardType: CardType = CardType.TIMER
        override val isTransient: Boolean = false
        override val autoDismissMillis: Long? = null
    }

    data class Navigation(
        override val id: String = "nav_active",
        val distanceText: String,
        val instruction: String,
        val etaText: String,
        val turnType: NavigationTurnType = NavigationTurnType.STRAIGHT,
        val sourcePackage: String = "",
        val notificationKey: String = "",
        override val accentColorArgb: Long? = 0xFF4FC3F7,
        override val timestampMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val cardType: CardType = CardType.NAVIGATION
        override val isTransient: Boolean = false
        override val autoDismissMillis: Long? = null
    }

    data class Charging(
        override val id: String = "charging_status",
        val batteryPercent: Int,
        val isCharging: Boolean,
        val isFastCharging: Boolean = false,
        val isWireless: Boolean = false,
        val temperatureC: Float? = null,
        override val accentColorArgb: Long? = 0xFF66BB6A,
        override val timestampMillis: Long = System.currentTimeMillis(),
        override val autoDismissMillis: Long? = 4_500L
    ) : IslandActivity {
        override val cardType: CardType = CardType.CHARGING
        override val isTransient: Boolean = true
    }

    data class Bluetooth(
        override val id: String,
        val deviceName: String,
        val deviceAddress: String,
        val batteryPercent: Int? = null,
        val deviceKind: BluetoothDeviceKind = BluetoothDeviceKind.EARBUDS,
        val isConnected: Boolean = true,
        val availableRoutes: List<AudioRouteOption> = emptyList(),
        override val accentColorArgb: Long? = 0xFF7986CB,
        override val timestampMillis: Long = System.currentTimeMillis(),
        override val autoDismissMillis: Long? = 5_000L
    ) : IslandActivity {
        override val cardType: CardType = CardType.BLUETOOTH
        override val isTransient: Boolean = true
    }

    data class Progress(
        override val id: String,
        val notificationKey: String = "",
        val title: String,
        val subtitle: String = "",
        val progress: Int,
        val maxProgress: Int,
        val isIndeterminate: Boolean = false,
        val category: ProgressCategory = ProgressCategory.DOWNLOAD,
        val sourcePackage: String = "",
        override val accentColorArgb: Long? = 0xFF4DD0E1,
        override val timestampMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val cardType: CardType = CardType.PROGRESS
        override val isTransient: Boolean = false
        override val autoDismissMillis: Long? = null

        val fraction: Float
            get() = if (maxProgress <= 0) 0f else (progress.toFloat() / maxProgress).coerceIn(0f, 1f)
    }

    data class Flashlight(
        override val id: String = "flashlight_active",
        val isOn: Boolean,
        val strengthLevel: Int = 1,
        val maxStrengthLevel: Int = 1,
        override val accentColorArgb: Long? = 0xFFFFD54F,
        override val timestampMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val cardType: CardType = CardType.FLASHLIGHT
        override val isTransient: Boolean = false
        override val autoDismissMillis: Long? = null
    }

    data class Recorder(
        override val id: String = "recorder_active",
        val title: String,
        val startedAtMillis: Long,
        val isPaused: Boolean = false,
        val sourcePackage: String = "",
        val notificationKey: String = "",
        val actions: List<NotificationActionItem> = emptyList(),
        override val accentColorArgb: Long? = 0xFFEF5350,
        override val timestampMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val cardType: CardType = CardType.RECORDER
        override val isTransient: Boolean = false
        override val autoDismissMillis: Long? = null
    }

    data class CustomCard(
        override val id: String,
        val title: String,
        val subtitle: String = "",
        val badgeText: String = "",
        val progressFraction: Float? = null,
        val actionUri: String? = null,
        override val accentColorArgb: Long? = 0xFFCE93D8,
        override val timestampMillis: Long = System.currentTimeMillis(),
        override val autoDismissMillis: Long? = null
    ) : IslandActivity {
        override val cardType: CardType = CardType.CUSTOM_CARD
        override val isTransient: Boolean = autoDismissMillis != null
    }

    data class PinnedNote(
        override val id: String = "pinned_note",
        val text: String,
        override val accentColorArgb: Long? = 0xFFA5D6A7,
        override val timestampMillis: Long = System.currentTimeMillis()
    ) : IslandActivity {
        override val cardType: CardType = CardType.PINNED_NOTE
        override val isTransient: Boolean = false
        override val autoDismissMillis: Long? = null
    }

    data class QuickControl(
        override val id: String = "quick_control",
        val kind: QuickControlKind,
        val valueFraction: Float = 0.5f,
        val isAdaptiveBrightness: Boolean = true,
        val ringerMode: RingerModeState = RingerModeState.SOUND,
        val audioRoutes: List<AudioRouteOption> = emptyList(),
        override val accentColorArgb: Long? = 0xFFB39DDB,
        override val timestampMillis: Long = System.currentTimeMillis(),
        override val autoDismissMillis: Long? = 4_000L
    ) : IslandActivity {
        override val cardType: CardType = CardType.BLUETOOTH
        override val isTransient: Boolean = true
    }

    data class Pet(
        override val id: String = PET_HUB_ID,
        val petName: String = "Mochi",
        val speciesId: String = "mochi_cat",
        val isMilestone: Boolean = false,
        val milestoneTitle: String = "",
        val milestoneSubtitle: String = "",
        val bonusCoins: Int = 0,
        override val accentColorArgb: Long? = 0xFFF6AD55,
        override val timestampMillis: Long = System.currentTimeMillis(),
        override val autoDismissMillis: Long? = null
    ) : IslandActivity {
        override val cardType: CardType = CardType.ISLAND_PET
        override val isTransient: Boolean = isMilestone

        companion object {
            const val PET_HUB_ID = "island_pet_hub"
            const val PET_MILESTONE_ID = "island_pet_milestone"
        }
    }

    fun activeAppPackageName(): String? = when (this) {
        is Media -> packageName.takeIf { it.isNotBlank() }
        is Notification -> packageName.takeIf { it.isNotBlank() }
        is Timer -> sourcePackage.takeIf { it.isNotBlank() }
        is Navigation -> sourcePackage.takeIf { it.isNotBlank() }
        is Progress -> sourcePackage.takeIf { it.isNotBlank() }
        is Recorder -> sourcePackage.takeIf { it.isNotBlank() }
        is Charging,
        is Bluetooth,
        is Flashlight,
        is CustomCard,
        is PinnedNote,
        is QuickControl,
        is Pet -> null
    }
}
