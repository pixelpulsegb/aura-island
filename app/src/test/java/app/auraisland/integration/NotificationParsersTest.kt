package app.auraisland.integration

import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.NavigationTurnType
import app.auraisland.core.model.ProgressCategory
import org.junit.Assert.assertEquals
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
    fun parsesGoogleSportsScoreline() {
        val result = NotificationParsers.parse(
            baseSnapshot(
                packageName = "com.google.android.googlequicksearchbox",
                appName = "Google Sports",
                title = "LAL 104 - 98 BOS",
                text = "4th Qtr • 1:22",
                isOngoing = true
            )
        )
        assertTrue(result is IslandActivity.Sports)
        val sports = result as IslandActivity.Sports
        assertEquals("LAL", sports.homeTeam)
        assertEquals("104", sports.homeScore)
        assertEquals("98", sports.awayScore)
        assertEquals("BOS", sports.awayTeam)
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
        nowMillis: Long = 10_000L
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
        actions = emptyList(),
        nowMillis = nowMillis
    )
}
