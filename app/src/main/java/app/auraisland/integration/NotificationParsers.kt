package app.auraisland.integration

import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.NavigationTurnType
import app.auraisland.core.model.NotificationActionItem
import app.auraisland.core.model.ProgressCategory

data class RawNotificationSnapshot(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val subText: String,
    val category: String?,
    val isOngoing: Boolean,
    val isSilentOrLow: Boolean,
    val progress: Int,
    val maxProgress: Int,
    val isIndeterminate: Boolean,
    val usesChronometer: Boolean,
    val chronometerCountDown: Boolean,
    val whenMillis: Long,
    val canReply: Boolean,
    val replyHint: String,
    val actions: List<NotificationActionItem>,
    val nowMillis: Long = System.currentTimeMillis()
)

object NotificationParsers {

    private val navigationPackages = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "net.osmand",
        "com.here.app.maps"
    )

    private val clockPackages = setOf(
        "com.google.android.deskclock",
        "com.sec.android.app.clockpackage",
        "com.android.deskclock",
        "com.oneplus.deskclock"
    )

    private val recorderPackages = setOf(
        "com.google.android.apps.recorder",
        "com.sec.android.app.voicenote",
        "com.android.soundrecorder"
    )

    private val sportsScoreRegex = Regex("""\b([A-Z]{2,4})\s+(\d{1,3})\s*[-–:]\s*(\d{1,3})\s+([A-Z]{2,4})\b""")

    fun parse(snapshot: RawNotificationSnapshot): IslandActivity? {
        val pkg = snapshot.packageName
        val combined = "${snapshot.title} ${snapshot.text} ${snapshot.subText}".lowercase()

        // 1. Navigation (Google Maps / Waze turn-by-turn only — skip generic background Maps alerts)
        val looksLikeTurnByTurn = snapshot.category == "navigation" ||
            "turn " in combined || "head " in combined || "toward " in combined ||
            "min" in combined || "exit " in combined || "roundabout" in combined
        if (pkg in navigationPackages && snapshot.isOngoing && snapshot.title.isNotBlank() && looksLikeTurnByTurn) {
            return IslandActivity.Navigation(
                id = "nav_$pkg",
                distanceText = extractDistance(snapshot.title, snapshot.text),
                instruction = snapshot.title,
                etaText = snapshot.subText.ifBlank { snapshot.text },
                turnType = detectTurnType(combined),
                sourcePackage = pkg,
                timestampMillis = snapshot.nowMillis
            )
        }

        // 2. Voice Recording (Google Recorder, etc.)
        if ((pkg in recorderPackages || "recording" in combined) && snapshot.isOngoing &&
            ("record" in combined || snapshot.usesChronometer)
        ) {
            return IslandActivity.Recorder(
                id = "recorder_$pkg",
                title = snapshot.title.ifBlank { "Recording audio" },
                startedAtMillis = if (snapshot.whenMillis > 0L) snapshot.whenMillis else snapshot.nowMillis,
                isPaused = "paused" in combined,
                sourcePackage = pkg,
                timestampMillis = snapshot.nowMillis
            )
        }

        // 4. Clock / Timer / Stopwatch
        if (pkg in clockPackages || snapshot.category == "alarm" ||
            (snapshot.usesChronometer && snapshot.isOngoing && ("timer" in combined || "stopwatch" in combined))
        ) {
            val isStopwatch = "stopwatch" in combined || !snapshot.chronometerCountDown
            return IslandActivity.Timer(
                id = "timer_${snapshot.key}",
                label = snapshot.title.ifBlank { if (isStopwatch) "Stopwatch" else "Timer" },
                isStopwatch = isStopwatch,
                baseElapsedMillis = snapshot.whenMillis,
                endTimeMillis = if (!isStopwatch) snapshot.whenMillis else 0L,
                totalDurationMillis = if (!isStopwatch && snapshot.whenMillis > snapshot.nowMillis) {
                    (snapshot.whenMillis - snapshot.nowMillis).coerceAtLeast(1000L)
                } else {
                    60_000L
                },
                isPaused = "paused" in combined,
                sourcePackage = pkg,
                timestampMillis = snapshot.nowMillis
            )
        }

        // 5. Live Sports Scoreline (Google Sports / score pattern)
        val scoreMatch = sportsScoreRegex.find("${snapshot.title} ${snapshot.text}")
        if (scoreMatch != null && (pkg == "com.google.android.googlequicksearchbox" || snapshot.isOngoing)) {
            return IslandActivity.Sports(
                id = "sports_${snapshot.key}",
                homeTeam = scoreMatch.groupValues[1],
                homeScore = scoreMatch.groupValues[2],
                awayScore = scoreMatch.groupValues[3],
                awayTeam = scoreMatch.groupValues[4],
                statusText = snapshot.subText.ifBlank { snapshot.text.take(28) },
                league = snapshot.appName,
                timestampMillis = snapshot.nowMillis
            )
        }

        // 6. Progress Indication (Downloads, Installations, Uploads, Copying)
        val looksCancelled = !snapshot.isOngoing && (
            "cancel" in combined || "aborted" in combined
            )
        if (looksCancelled) {
            // Cancelled download/transfer notifications should clear any active progress card immediately
            return null
        }

        val isFinishedProgress = !snapshot.isOngoing && (
            "failed" in combined ||
                "download complete" in combined ||
                "completed" in combined ||
                "finished" in combined ||
                (snapshot.maxProgress > 0 && snapshot.progress >= snapshot.maxProgress)
            )

        if ((snapshot.maxProgress > 0 || snapshot.isIndeterminate) && !isFinishedProgress) {
            val category = when {
                "install" in combined || "updating" in combined -> ProgressCategory.INSTALL
                "upload" in combined -> ProgressCategory.UPLOAD
                "copy" in combined || "moving" in combined -> ProgressCategory.COPY
                "download" in combined -> ProgressCategory.DOWNLOAD
                else -> ProgressCategory.GENERIC
            }
            return IslandActivity.Progress(
                id = "progress_${snapshot.key}",
                notificationKey = snapshot.key,
                title = snapshot.title.ifBlank { snapshot.appName },
                subtitle = snapshot.text,
                progress = snapshot.progress,
                maxProgress = snapshot.maxProgress.coerceAtLeast(100),
                isIndeterminate = snapshot.isIndeterminate,
                category = category,
                sourcePackage = pkg,
                timestampMillis = snapshot.nowMillis
            )
        }

        // 7. Standard or Messaging Notification (with inline actions + Quick Reply!)
        if (snapshot.title.isBlank() && snapshot.text.isBlank()) return null

        return IslandActivity.Notification(
            id = "notif_${snapshot.key}",
            notificationKey = snapshot.key,
            packageName = pkg,
            appName = snapshot.appName,
            title = snapshot.title.ifBlank { snapshot.appName },
            body = snapshot.text,
            canReply = snapshot.canReply,
            replyHint = snapshot.replyHint,
            actions = snapshot.actions,
            isOngoing = snapshot.isOngoing,
            isSilentOrLow = snapshot.isSilentOrLow,
            timestampMillis = snapshot.nowMillis
        )
    }

    private fun detectTurnType(text: String): NavigationTurnType = when {
        "u-turn" in text || "u turn" in text -> NavigationTurnType.U_TURN
        "roundabout" in text -> NavigationTurnType.ROUNDABOUT
        "arrive" in text || "destination" in text -> NavigationTurnType.ARRIVE
        "slight left" in text || "keep left" in text -> NavigationTurnType.SLIGHT_LEFT
        "slight right" in text || "keep right" in text -> NavigationTurnType.SLIGHT_RIGHT
        "left" in text -> NavigationTurnType.LEFT
        "right" in text -> NavigationTurnType.RIGHT
        else -> NavigationTurnType.STRAIGHT
    }

    private fun extractDistance(title: String, text: String): String {
        val regex = Regex("""\b\d+(?:\.\d+)?\s*(?:m|km|ft|mi)\b""", RegexOption.IGNORE_CASE)
        return regex.find(title)?.value ?: regex.find(text)?.value ?: "Nav"
    }
}
