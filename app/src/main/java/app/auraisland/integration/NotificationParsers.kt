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
    val nowMillis: Long = System.currentTimeMillis(),
    val chronometerBaseWallMillis: Long? = null,
    val chronometerIsCountDownOverride: Boolean? = null,
    val remoteViewsTexts: List<String> = emptyList()
)

object NotificationParsers {

    private val navigationPackages = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "net.osmand",
        "com.here.app.maps"
    )

    internal val clockPackages = setOf(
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
                notificationKey = snapshot.key,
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
                notificationKey = snapshot.key,
                actions = snapshot.actions,
                timestampMillis = snapshot.nowMillis
            )
        }

        // 4. Clock / Timer / Stopwatch (explicitly exclude alarm clock notifications so they render as Notifications with time + Snooze/Dismiss)
        val allTexts = buildList {
            if (snapshot.title.isNotBlank()) add(snapshot.title)
            if (snapshot.text.isNotBlank()) add(snapshot.text)
            if (snapshot.subText.isNotBlank()) add(snapshot.subText)
            addAll(snapshot.remoteViewsTexts)
        }
        val clockCombined = allTexts.joinToString(" ").lowercase()
        val actionTitles = snapshot.actions.map { it.title.lowercase() }
        val hasResumeAction = actionTitles.any { "resume" in it || "start" in it }
        val hasPauseOrStopAction = actionTitles.any { "pause" in it || "stop" in it }

        val isExplicitAlarm = !snapshot.usesChronometer &&
            snapshot.chronometerBaseWallMillis == null &&
            "timer" !in clockCombined &&
            "stopwatch" !in clockCombined &&
            (snapshot.category == "alarm" ||
                "alarm" in clockCombined ||
                (pkg in clockPackages && actionTitles.any { "snooze" in it || "dismiss" in it }))

        val looksLikeClockTimerOrStopwatch = !isExplicitAlarm && (
            snapshot.chronometerBaseWallMillis != null ||
                (snapshot.usesChronometer && (pkg in clockPackages || (snapshot.isOngoing && ("timer" in clockCombined || "stopwatch" in clockCombined)))) ||
                (pkg in clockPackages && ("timer" in clockCombined || "stopwatch" in clockCombined || hasPauseOrStopAction || hasResumeAction))
            )

        if (looksLikeClockTimerOrStopwatch) {
            val isPaused = "paused" in clockCombined || (hasResumeAction && !hasPauseOrStopAction)

            val isStopwatch = when {
                "stopwatch" in clockCombined -> true
                snapshot.chronometerIsCountDownOverride != null -> !snapshot.chronometerIsCountDownOverride
                "timer" in clockCombined -> false
                else -> !snapshot.chronometerCountDown
            }

            val parsedDisplayedMs = parseDisplayedDurationMillis(allTexts)
            val effectiveBaseElapsedMillis = if (isStopwatch) {
                when {
                    isPaused -> parsedDisplayedMs?.let { snapshot.nowMillis - it }
                        ?: snapshot.chronometerBaseWallMillis
                        ?: snapshot.whenMillis.takeIf { it > 0L }
                        ?: snapshot.nowMillis
                    else -> snapshot.chronometerBaseWallMillis
                        ?: parsedDisplayedMs?.let { snapshot.nowMillis - it }
                        ?: snapshot.whenMillis.takeIf { it > 0L }
                        ?: snapshot.nowMillis
                }
            } else {
                0L
            }

            val effectiveEndTimeMillis = if (!isStopwatch) {
                when {
                    isPaused -> parsedDisplayedMs?.let { snapshot.nowMillis + it }
                        ?: snapshot.chronometerBaseWallMillis
                        ?: snapshot.whenMillis.takeIf { it > 0L }
                        ?: snapshot.nowMillis
                    else -> snapshot.chronometerBaseWallMillis
                        ?: parsedDisplayedMs?.let { snapshot.nowMillis + it }
                        ?: snapshot.whenMillis.takeIf { it > 0L }
                        ?: snapshot.nowMillis
                }
            } else {
                0L
            }

            return IslandActivity.Timer(
                id = "timer_${snapshot.key}",
                label = snapshot.title.ifBlank { if (isStopwatch) "Stopwatch" else "Timer" },
                isStopwatch = isStopwatch,
                baseElapsedMillis = effectiveBaseElapsedMillis,
                endTimeMillis = effectiveEndTimeMillis,
                totalDurationMillis = if (!isStopwatch && effectiveEndTimeMillis > snapshot.nowMillis) {
                    (effectiveEndTimeMillis - snapshot.nowMillis).coerceAtLeast(1000L)
                } else {
                    60_000L
                },
                isPaused = isPaused,
                sourcePackage = pkg,
                notificationKey = snapshot.key,
                actions = snapshot.actions,
                timestampMillis = snapshot.nowMillis
            )
        }

        // 5. Progress Indication (Downloads, Installations, Uploads, Copying)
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
        val bodyText = snapshot.text.ifBlank {
            snapshot.subText.ifBlank {
                snapshot.remoteViewsTexts
                    .firstOrNull { it.isNotBlank() && !it.equals(snapshot.title, ignoreCase = true) }
                    .orEmpty()
            }
        }
        if (snapshot.title.isBlank() && bodyText.isBlank()) return null

        return IslandActivity.Notification(
            id = "notif_${snapshot.key}",
            notificationKey = snapshot.key,
            packageName = pkg,
            appName = snapshot.appName,
            title = snapshot.title.ifBlank { snapshot.appName },
            body = bodyText,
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

    internal fun parseDisplayedDurationMillis(texts: List<String>): Long? {
        val regex = Regex("""(?<!\d)(\d{1,2}):(\d{2})(?::(\d{2}))?(?!\d)""")
        for (raw in texts) {
            val match = regex.find(raw) ?: continue
            val g1 = match.groupValues[1].toLongOrNull() ?: continue
            val g2 = match.groupValues[2].toLongOrNull() ?: continue
            val g3 = match.groupValues[3].takeIf { it.isNotEmpty() }?.toLongOrNull()
            val totalSeconds = if (g3 != null) {
                g1 * 3600L + g2 * 60L + g3
            } else {
                g1 * 60L + g2
            }
            return totalSeconds * 1000L
        }
        return null
    }
}
