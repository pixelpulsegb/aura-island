package app.auraisland.core.engine

import app.auraisland.core.model.GestureAction
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed interface IslandAction {
    // Media actions (targeted to a specific media app package when multiple sessions are active)
    data class MediaPlayPause(val packageName: String = "") : IslandAction
    data class MediaNext(val packageName: String = "") : IslandAction
    data class MediaPrevious(val packageName: String = "") : IslandAction
    data class MediaSeekTo(val positionMillis: Long, val packageName: String = "") : IslandAction
    data class MediaCustomAction(val action: String, val packageName: String = "") : IslandAction
    data class MediaOpenApp(val packageName: String) : IslandAction

    // Notification actions & inline quick-reply
    data class NotificationQuickReply(val notificationKey: String, val replyText: String) : IslandAction
    data class NotificationInvokeAction(
        val notificationKey: String,
        val actionIndex: Int,
        val collapseAfter: Boolean = true
    ) : IslandAction
    data class NotificationOpen(val notificationKey: String) : IslandAction
    data class NotificationDismiss(val notificationKey: String) : IslandAction
    data class OpenActivityApp(val packageName: String, val notificationKey: String = "") : IslandAction

    // System hardware / quick controls
    data object ToggleFlashlight : IslandAction
    data class SetFlashlightStrength(val level: Int) : IslandAction
    data class SetVolume(val fraction: Float) : IslandAction
    data class SetBrightness(val fraction: Float) : IslandAction
    data object ToggleAdaptiveBrightness : IslandAction
    data object CycleRingerMode : IslandAction
    data class SelectAudioRoute(val routeId: String) : IslandAction
    data object OpenSystemMediaOutput : IslandAction

    // Gesture & custom actions
    data class ExecuteGesture(val action: GestureAction) : IslandAction
    data class OpenUri(val uri: String) : IslandAction
    data object OpenNotificationShade : IslandAction
    data object PerformHaptic : IslandAction
}

class IslandActionBus {
    private val _actions = MutableSharedFlow<IslandAction>(extraBufferCapacity = 32)
    val actions: SharedFlow<IslandAction> = _actions.asSharedFlow()

    fun emit(action: IslandAction) {
        _actions.tryEmit(action)
    }
}
