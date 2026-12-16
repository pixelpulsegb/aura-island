package app.auraisland.core.engine

import android.media.session.PlaybackState
import android.view.MotionEvent
import app.auraisland.core.model.BurnInProtectionLevel
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.IslandSettings
import app.auraisland.core.model.ProgressCategory
import app.auraisland.service.IslandAccessibilityService
import app.auraisland.service.IslandNotificationListenerService
import app.auraisland.ui.overlay.burnInSemanticKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GithubIssuesRegressionTest {

    @Test
    fun burnInOpacityClampsAndRespectsOffMode() {
        assertEquals(
            1.0f,
            IslandSettings(
                burnInProtection = BurnInProtectionLevel.OFF,
                burnInDimmedOpacityPercent = 15
            ).effectiveBurnInDimmedAlpha(),
            0.0001f
        )
        assertEquals(
            0.10f,
            IslandSettings(
                burnInProtection = BurnInProtectionLevel.ENHANCED,
                burnInDimmedOpacityPercent = 5
            ).effectiveBurnInDimmedAlpha(),
            0.0001f
        )
        assertEquals(
            0.20f,
            IslandSettings(
                burnInProtection = BurnInProtectionLevel.ENHANCED,
                burnInDimmedOpacityPercent = 20
            ).effectiveBurnInDimmedAlpha(),
            0.0001f
        )
        assertEquals(
            0.90f,
            IslandSettings(
                burnInProtection = BurnInProtectionLevel.SUBTLE,
                burnInDimmedOpacityPercent = 99
            ).effectiveBurnInDimmedAlpha(),
            0.0001f
        )
    }

    @Test
    fun burnInSemanticKeyIgnoresPlaybackAndTimerTicks() {
        val tick1 = IslandActivity.Media(
            id = "media_com.google.android.youtube",
            packageName = "com.google.android.youtube",
            title = "Song A",
            artist = "Artist A",
            isPlaying = true,
            positionMillis = 1_000L,
            timestampMillis = 100_000L
        )
        val tick2 = tick1.copy(
            isPlaying = true,
            positionMillis = 12_500L,
            timestampMillis = 112_500L
        )
        val nextSong = tick1.copy(title = "Song B")

        assertEquals(burnInSemanticKey(tick1), burnInSemanticKey(tick2))
        assertNotEquals(burnInSemanticKey(tick1), burnInSemanticKey(nextSong))

        val progress1 = IslandActivity.Progress(
            id = "progress_1",
            sourcePackage = "com.android.chrome",
            title = "Downloading",
            progress = 10,
            maxProgress = 100,
            category = ProgressCategory.DOWNLOAD,
            timestampMillis = 1000L
        )
        val progress2 = progress1.copy(progress = 45, timestampMillis = 2000L)
        assertEquals(burnInSemanticKey(progress1), burnInSemanticKey(progress2))
    }

    @Test
    fun mediaControllerPriorityAndDisplayEligibilityRankPlayingOverIdle() {
        val playing = IslandNotificationListenerService.playbackStatePriority(PlaybackState.STATE_PLAYING)
        val buffering = IslandNotificationListenerService.playbackStatePriority(PlaybackState.STATE_BUFFERING)
        val paused = IslandNotificationListenerService.playbackStatePriority(PlaybackState.STATE_PAUSED)
        val connecting = IslandNotificationListenerService.playbackStatePriority(PlaybackState.STATE_CONNECTING)
        val none = IslandNotificationListenerService.playbackStatePriority(PlaybackState.STATE_NONE)

        assertTrue(playing > buffering)
        assertTrue(buffering > paused)
        assertTrue(paused > connecting)
        assertTrue(connecting > none)

        assertTrue(IslandNotificationListenerService.isPlaybackStateDisplayActive(PlaybackState.STATE_PLAYING))
        assertTrue(IslandNotificationListenerService.isPlaybackStateDisplayActive(PlaybackState.STATE_BUFFERING))
        assertTrue(IslandNotificationListenerService.isPlaybackStateDisplayActive(PlaybackState.STATE_PAUSED))
        assertFalse(IslandNotificationListenerService.isPlaybackStateDisplayActive(PlaybackState.STATE_NONE))
        assertFalse(IslandNotificationListenerService.isPlaybackStateDisplayActive(PlaybackState.STATE_STOPPED))
        assertFalse(IslandNotificationListenerService.isPlaybackStateDisplayActive(null))
    }

    @Test
    fun autoCollapseTriggersOnGenericSystemUiShadeAndAppSwitch() {
        assertTrue(
            IslandAccessibilityService.shouldAutoCollapseOnWindowStateChange(
                packageName = "com.android.systemui",
                className = "android.widget.FrameLayout",
                eventText = "",
                contentDesc = "",
                ownPackage = "app.auraisland",
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 400L
            )
        )
        assertFalse(
            IslandAccessibilityService.shouldAutoCollapseOnWindowStateChange(
                packageName = "com.android.systemui",
                className = "com.android.systemui.volume.VolumeDialogImpl",
                eventText = "",
                contentDesc = "Volume",
                ownPackage = "app.auraisland",
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 400L
            )
        )
        assertTrue(
            IslandAccessibilityService.shouldAutoCollapseOnWindowStateChange(
                packageName = "com.android.launcher3",
                className = "com.android.launcher3.uioverlays.QuickstepLauncher",
                eventText = "",
                contentDesc = "",
                ownPackage = "app.auraisland",
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 400L
            )
        )
        assertFalse(
            IslandAccessibilityService.shouldAutoCollapseOnWindowStateChange(
                packageName = "app.auraisland",
                className = "app.auraisland.MainActivity",
                eventText = "",
                contentDesc = "",
                ownPackage = "app.auraisland",
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 400L
            )
        )
        assertFalse(
            IslandAccessibilityService.shouldAutoCollapseOnWindowStateChange(
                packageName = "com.android.systemui",
                className = "android.widget.FrameLayout",
                eventText = "",
                contentDesc = "",
                ownPackage = "app.auraisland",
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 100L
            )
        )
        assertFalse(
            IslandAccessibilityService.shouldAutoCollapseOnWindowStateChange(
                packageName = "com.google.android.inputmethod.latin",
                className = "android.inputmethodservice.SoftInputWindow",
                eventText = "",
                contentDesc = "",
                ownPackage = "app.auraisland",
                isExpanded = true,
                isQuickReplyFocused = true,
                elapsedSinceExpandMs = 500L
            )
        )
    }

    @Test
    fun autoCollapseTriggersOnSystemPilferCancelAndTopEdgeSlowDrag() {
        assertTrue(
            IslandAccessibilityService.shouldAutoCollapseOnOverlayTouch(
                actionMasked = MotionEvent.ACTION_CANCEL,
                downInTopEdge = false,
                deltaY = 0f,
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 300L
            )
        )
        assertTrue(
            IslandAccessibilityService.shouldAutoCollapseOnOverlayTouch(
                actionMasked = MotionEvent.ACTION_OUTSIDE,
                downInTopEdge = false,
                deltaY = 0f,
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 300L
            )
        )
        assertTrue(
            IslandAccessibilityService.shouldAutoCollapseOnOverlayTouch(
                actionMasked = MotionEvent.ACTION_MOVE,
                downInTopEdge = true,
                deltaY = 20f,
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 300L
            )
        )
        assertFalse(
            IslandAccessibilityService.shouldAutoCollapseOnOverlayTouch(
                actionMasked = MotionEvent.ACTION_MOVE,
                downInTopEdge = false,
                deltaY = 20f,
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 300L
            )
        )
        assertFalse(
            IslandAccessibilityService.shouldAutoCollapseOnOverlayTouch(
                actionMasked = MotionEvent.ACTION_CANCEL,
                downInTopEdge = true,
                deltaY = 0f,
                isExpanded = true,
                isQuickReplyFocused = false,
                elapsedSinceExpandMs = 50L
            )
        )
        assertFalse(
            IslandAccessibilityService.shouldAutoCollapseOnOverlayTouch(
                actionMasked = MotionEvent.ACTION_CANCEL,
                downInTopEdge = true,
                deltaY = 0f,
                isExpanded = true,
                isQuickReplyFocused = true,
                elapsedSinceExpandMs = 300L
            )
        )
    }
}
