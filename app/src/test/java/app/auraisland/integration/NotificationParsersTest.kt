package app.auraisland.integration

import android.service.notification.NotificationListenerService
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.NavigationTurnType
import app.auraisland.core.model.ProgressCategory
import app.auraisland.service.IslandNotificationListenerService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationParsersTest {

    @Test
    fun parsesGoogleMapsTurnByTurnNavigation() {
        val result = NotificationParsers.parse(
            baseSnapshot(
                packageName = "com.google.android.apps.maps",
                appName = "Maps",
                title = "350 m • Turn right onto Howard St",
                text = "Toward Embarcadero",
                subText = "8 min • 2.4 km",
                isOngoing = true
            )
        )
        assertTrue(result is IslandActivity.Navigation)
        val nav = result as IslandActivity.Navigation
        assertEquals("350 m", nav.distanceText)
        assertEquals(NavigationTurnType.RIGHT, nav.turnType)
        assertEquals("8 min • 2.4 km", nav.etaText)
    }

    @Test
    fun parsesDownloadProgressNotification() {
        val result = NotificationParsers.parse(
            baseSnapshot(
                packageName = "com.android.providers.downloads",
                appName = "Download Manager",
                title = "Downloading firmware.zip",
                text = "62% complete",
                progress = 62,
                maxProgress = 100
            )
        )
        assertTrue(result is IslandActivity.Progress)
        val prog = result as IslandActivity.Progress
        assertEquals(ProgressCategory.DOWNLOAD, prog.category)
        assertEquals(0.62f, prog.fraction, 0.001f)
    }

    @Test
    fun cancelledDownloadReturnsNullAndCompletedDownloadBecomesTransientNotification() {
        val cancelled = NotificationParsers.parse(
            baseSnapshot(
                packageName = "com.android.chrome",
                appName = "Chrome",
                title = "Download canceled",
                text = "firmware.zip",
                progress = 40,
                maxProgress = 100,
                isOngoing = false
            )
        )
        assertNull(cancelled)

        val completed = NotificationParsers.parse(
            baseSnapshot(
                packageName = "com.android.chrome",
                appName = "Chrome",
                title = "Download complete",
                text = "firmware.zip",
                progress = 100,
                maxProgress = 100,
                isOngoing = false
            )
        )
        assertTrue(completed is IslandActivity.Notification)
    }

    @Test
    fun stopwatchTimerPreservesNotificationKeyAndClockActions() {
        val actions = listOf(
            app.auraisland.core.model.NotificationActionItem(index = 0, title = "Pause"),
            app.auraisland.core.model.NotificationActionItem(index = 1, title = "Lap")
        )
        val result = NotificationParsers.parse(
            baseSnapshot(
                key = "0|com.google.android.deskclock|42|null|1000",
                packageName = "com.google.android.deskclock",
                appName = "Clock",
                title = "Stopwatch",
                text = "00:14",
                isOngoing = true,
                usesChronometer = true,
                chronometerCountDown = false,
                actions = actions
            )
        )
        assertTrue(result is IslandActivity.Timer)
        val timer = result as IslandActivity.Timer
        assertTrue(timer.isStopwatch)
        assertEquals("0|com.google.android.deskclock|42|null|1000", timer.notificationKey)
        assertEquals(2, timer.actions.size)
        assertEquals("Pause", timer.actions[0].title)
        assertEquals("Lap", timer.actions[1].title)
    }

    @Test
    fun runningStopwatchSyncsWithChronometerBaseWallMillisEvenWhenWhenMillisIsNow() {
        val now = 1_000_000L
        val actualElapsed = 83_000L // 01:23 already elapsed in Google Clock
        val result = NotificationParsers.parse(
            baseSnapshot(
                key = "0|com.google.android.deskclock|99|null|1000",
                packageName = "com.google.android.deskclock",
                appName = "Clock",
                title = "Stopwatch",
                whenMillis = now, // OEM/Clock notification.when is misleading
                isOngoing = true,
                chronometerBaseWallMillis = now - actualElapsed,
                chronometerIsCountDownOverride = false,
                actions = listOf(app.auraisland.core.model.NotificationActionItem(0, "Pause")),
                nowMillis = now
            )
        )
        assertTrue(result is IslandActivity.Timer)
        val timer = result as IslandActivity.Timer
        assertTrue(timer.isStopwatch)
        assertEquals(now - actualElapsed, timer.baseElapsedMillis)
        assertEquals(false, timer.isPaused)
    }

    @Test
    fun pausedStopwatchWithResumeActionFreezesExactDisplayedTime() {
        val now = 2_000_000L
        val result = NotificationParsers.parse(
            baseSnapshot(
                key = "0|com.google.android.deskclock|99|null|1000",
                packageName = "com.google.android.deskclock",
                appName = "Clock",
                title = "Stopwatch",
                whenMillis = now,
                isOngoing = true,
                remoteViewsTexts = listOf("01:42", "Lap 2"),
                actions = listOf(
                    app.auraisland.core.model.NotificationActionItem(0, "Resume"),
                    app.auraisland.core.model.NotificationActionItem(1, "Reset")
                ),
                nowMillis = now
            )
        )
        assertTrue(result is IslandActivity.Timer)
        val timer = result as IslandActivity.Timer
        assertTrue(timer.isStopwatch)
        assertTrue(timer.isPaused)
        assertEquals(now - 102_000L, timer.baseElapsedMillis)
    }

    @Test
    fun countdownTimerUsesChronometerCountDownOverrideAndEndTime() {
        val now = 5_000_000L
        val remaining = 180_000L
        val result = NotificationParsers.parse(
            baseSnapshot(
                key = "0|com.google.android.deskclock|77|null|1000",
                packageName = "com.google.android.deskclock",
                appName = "Clock",
                title = "Pizza",
                isOngoing = true,
                chronometerBaseWallMillis = now + remaining,
                chronometerIsCountDownOverride = true,
                actions = listOf(app.auraisland.core.model.NotificationActionItem(0, "Pause")),
                nowMillis = now
            )
        )
        assertTrue(result is IslandActivity.Timer)
        val timer = result as IslandActivity.Timer
        assertEquals(false, timer.isStopwatch)
        assertEquals(now + remaining, timer.endTimeMillis)
        assertEquals(remaining, timer.totalDurationMillis)
    }

    @Test
    fun pausedMediaNotificationRemovalOnlyEvictsOnUserOrSystemDismissal() {
        assertFalse(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = false,
                reason = NotificationListenerService.REASON_CANCEL
            )
        )

        assertTrue(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = true,
                reason = NotificationListenerService.REASON_CANCEL
            )
        )
        assertTrue(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = true,
                reason = NotificationListenerService.REASON_CANCEL_ALL
            )
        )
        assertTrue(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = true,
                reason = NotificationListenerService.REASON_LISTENER_CANCEL
            )
        )
        assertTrue(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = true,
                reason = NotificationListenerService.REASON_USER_STOPPED
            )
        )
        assertTrue(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = true,
                reason = NotificationListenerService.REASON_PACKAGE_BANNED
            )
        )

        assertFalse(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = true,
                reason = NotificationListenerService.REASON_APP_CANCEL
            )
        )
        assertFalse(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = true,
                reason = NotificationListenerService.REASON_APP_CANCEL_ALL
            )
        )
        assertFalse(
            IslandNotificationListenerService.shouldEvictPausedMediaOnNotificationRemoved(
                isMediaNotification = true,
                reason = NotificationListenerService.REASON_TIMEOUT
            )
        )
    }

    @Test
    fun upcomingAlarmParsesAsNotificationInsteadOfStopwatch() {
        val result = NotificationParsers.parse(
            baseSnapshot(
                key = "0|com.google.android.deskclock|10|null|1000",
                packageName = "com.google.android.deskclock",
                appName = "Clock",
                title = "Upcoming alarm",
                text = "Thu 15:00",
                category = "alarm",
                isOngoing = false,
                usesChronometer = false,
                chronometerCountDown = false,
                actions = listOf(app.auraisland.core.model.NotificationActionItem(0, "Dismiss"))
            )
        )
        assertTrue(result is IslandActivity.Notification)
        val notif = result as IslandActivity.Notification
        assertEquals("Upcoming alarm", notif.title)
        assertEquals("Thu 15:00", notif.body)
        assertEquals(1, notif.actions.size)
        assertEquals("Dismiss", notif.actions[0].title)
    }

    @Test
    fun ringingCustomLabeledAlarmWithSnoozeDismissParsesAsNotification() {
        val result = NotificationParsers.parse(
            baseSnapshot(
                key = "0|com.google.android.deskclock|11|null|1000",
                packageName = "com.google.android.deskclock",
                appName = "Clock",
                title = "Morning",
                text = "Thu 13:00",
                category = null,
                isOngoing = true,
                usesChronometer = false,
                chronometerCountDown = false,
                actions = listOf(
                    app.auraisland.core.model.NotificationActionItem(0, "Snooze"),
                    app.auraisland.core.model.NotificationActionItem(1, "Dismiss")
                )
            )
        )
        assertTrue(result is IslandActivity.Notification)
        val notif = result as IslandActivity.Notification
        assertEquals("Morning", notif.title)
        assertEquals("Thu 13:00", notif.body)
        assertEquals(listOf("Snooze", "Dismiss"), notif.actions.map { it.title })
    }

    @Test
    fun snoozedAlarmParsesAsNotificationInsteadOfStopwatch() {
        val result = NotificationParsers.parse(
            baseSnapshot(
                key = "0|com.google.android.deskclock|12|null|1000",
                packageName = "com.google.android.deskclock",
                appName = "Clock",
                title = "Snoozing alarm",
                text = "Until 13:10",
                category = "alarm",
                isOngoing = true,
                usesChronometer = false,
                chronometerCountDown = false,
                actions = listOf(app.auraisland.core.model.NotificationActionItem(0, "Dismiss"))
            )
        )
        assertTrue(result is IslandActivity.Notification)
        val notif = result as IslandActivity.Notification
        assertEquals("Snoozing alarm", notif.title)
        assertEquals("Until 13:10", notif.body)
        assertEquals(listOf("Dismiss"), notif.actions.map { it.title })
    }

    private fun baseSnapshot(
        key: String = "0|pkg|1|null|1000",
        packageName: String = "com.example.app",
        appName: String = "App",
        title: String = "",
        text: String = "",
        subText: String = "",
        category: String? = null,
        isOngoing: Boolean = false,
        isSilentOrLow: Boolean = false,
        progress: Int = 0,
        maxProgress: Int = 0,
        isIndeterminate: Boolean = false,
        usesChronometer: Boolean = false,
        chronometerCountDown: Boolean = false,
        whenMillis: Long = 0L,
        canReply: Boolean = false,
        replyHint: String = "Reply…",
        actions: List<app.auraisland.core.model.NotificationActionItem> = emptyList(),
        nowMillis: Long = 10_000L,
        chronometerBaseWallMillis: Long? = null,
        chronometerIsCountDownOverride: Boolean? = null,
        remoteViewsTexts: List<String> = emptyList()
    ) = RawNotificationSnapshot(
        key = key,
        packageName = packageName,
        appName = appName,
        title = title,
        text = text,
        subText = subText,
        category = category,
        isOngoing = isOngoing,
        isSilentOrLow = isSilentOrLow,
        progress = progress,
        maxProgress = maxProgress,
        isIndeterminate = isIndeterminate,
        usesChronometer = usesChronometer,
        chronometerCountDown = chronometerCountDown,
        whenMillis = whenMillis,
        canReply = canReply,
        replyHint = replyHint,
        actions = actions,
        nowMillis = nowMillis,
        chronometerBaseWallMillis = chronometerBaseWallMillis,
        chronometerIsCountDownOverride = chronometerIsCountDownOverride,
        remoteViewsTexts = remoteViewsTexts
    )
}
