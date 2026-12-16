package app.auraisland.service

import android.app.ActivityOptions
import android.app.Notification
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.palette.graphics.Palette
import app.auraisland.AuraIslandApp
import app.auraisland.core.engine.IslandAction
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.MediaCustomActionItem
import app.auraisland.core.model.NotificationActionItem
import app.auraisland.integration.NotificationParsers
import app.auraisland.integration.RawNotificationSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class IslandNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val liveNotifications = ConcurrentHashMap<String, StatusBarNotification>()
    private val keyToActivityId = ConcurrentHashMap<String, String>()

    private var mediaSessionManager: MediaSessionManager? = null
    private val mediaControllers = ConcurrentHashMap<String, MediaController>()
    private val mediaCallbacks = ConcurrentHashMap<String, MediaController.Callback>()
    private val accentCache = ConcurrentHashMap<String, Pair<String, Long?>>()
    private val customActionIconCache = ConcurrentHashMap<String, Bitmap>()
    private val paletteJobs = ConcurrentHashMap<String, Job>()
    private var actionBusJob: Job? = null

    private val activeSessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        syncMediaControllers(controllers.orEmpty())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        val app = AuraIslandApp.instance

        // Sync current DND / Interruption filter
        updateDndState(currentInterruptionFilter)

        // Attach MediaSessionManager listener (tracks ALL active media apps: e.g. Audible + YT Music)
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val component = ComponentName(this, IslandNotificationListenerService::class.java)
        runCatching {
            val initialControllers = mediaSessionManager?.getActiveSessions(component).orEmpty()
            syncMediaControllers(initialControllers)
            mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener)
            mediaSessionManager?.addOnActiveSessionsChangedListener(activeSessionsListener, component)
        }

        // Seed existing ongoing notifications (timers, nav, progress) while skipping OS plumbing noise
        runCatching {
            activeNotifications?.forEach { sbn ->
                if (sbn.isOngoing && !isNoisySystemNotification(sbn)) {
                    processNotificationPosted(sbn)
                }
            }
        }

        // Observe IslandActionBus for media & notification commands (single collector even across reconnects)
        actionBusJob?.cancel()
        actionBusJob = serviceScope.launch {
            app.actionBus.actions.collect { action ->
                when (action) {
                    is IslandAction.MediaPlayPause -> {
                        val ctrl = resolveController(action.packageName) ?: return@collect
                        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
                        if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
                    }
                    is IslandAction.MediaNext -> resolveController(action.packageName)?.transportControls?.skipToNext()
                    is IslandAction.MediaPrevious -> resolveController(action.packageName)?.transportControls?.skipToPrevious()
                    is IslandAction.MediaSeekTo -> {
                        val ctrl = resolveController(action.packageName) ?: return@collect
                        val targetMs = action.positionMillis.coerceAtLeast(0L)
                        ctrl.transportControls.seekTo(targetMs)
                        val activityId = "media_${ctrl.packageName}"
                        val existing = app.stateEngine.uiState.value.activeStack
                            .filterIsInstance<IslandActivity.Media>()
                            .firstOrNull { it.id == activityId }
                        if (existing != null) {
                            app.stateEngine.upsertActivity(
                                existing.copy(
                                    positionMillis = targetMs,
                                    positionUpdateElapsedMs = SystemClock.elapsedRealtime(),
                                    timestampMillis = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                    is IslandAction.MediaCustomAction -> {
                        val ctrl = resolveController(action.packageName) ?: return@collect
                        val match = ctrl.playbackState?.customActions?.firstOrNull { it.action == action.action }
                        runCatching { ctrl.transportControls.sendCustomAction(action.action, match?.extras) }
                    }
                    is IslandAction.MediaOpenApp -> openMediaApp(action.packageName)

                    is IslandAction.NotificationQuickReply -> {
                        dispatchQuickReply(action.notificationKey, action.replyText)
                    }
                    is IslandAction.NotificationInvokeAction -> {
                        dispatchNotificationAction(action.notificationKey, action.actionIndex, action.collapseAfter)
                    }
                    is IslandAction.NotificationOpen -> openNotificationApp(action.notificationKey)
                    is IslandAction.OpenActivityApp -> openNotificationApp(action.notificationKey, action.packageName)
                    is IslandAction.NotificationDismiss -> {
                        runCatching { cancelNotification(action.notificationKey) }
                        removeByNotificationKey(action.notificationKey)
                    }
                    else -> Unit
                }
            }
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        cleanup()
    }

    override fun onDestroy() {
        cleanup()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onInterruptionFilterChanged(interruptionFilter: Int) {
        updateDndState(interruptionFilter)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName == packageName) return
        if (isNoisySystemNotification(sbn)) return
        processNotificationPosted(sbn)
    }

    private fun isNoisySystemNotification(sbn: StatusBarNotification): Boolean {
        val pkg = sbn.packageName
        if (pkg != "android" && pkg != "com.android.systemui") return false
        val extras = sbn.notification?.extras
        val hasProgress = (extras?.getInt(Notification.EXTRA_PROGRESS_MAX, 0) ?: 0) > 0
        if (hasProgress) return false
        // Filter persistent OS plumbing notifications (USB debugging, USB charging, virtual keyboard, etc.)
        return sbn.isOngoing || sbn.notification?.category == Notification.CATEGORY_SYSTEM
    }

    override fun onNotificationRemoved(
        sbn: StatusBarNotification?,
        rankingMap: RankingMap?,
        reason: Int
    ) {
        if (sbn == null) return
        removeByNotificationKey(sbn.key)
        val notification = sbn.notification
        val extras = notification?.extras ?: Bundle.EMPTY
        val isMediaNotification = notification?.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        val ctrl = mediaControllers[sbn.packageName]
        if (ctrl != null) {
            val st = ctrl.playbackState?.state
            val activelyPlaying = st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
            if (!activelyPlaying && shouldEvictPausedMediaOnNotificationRemoved(isMediaNotification, reason)) {
                AuraIslandApp.instance.stateEngine.removeActivity("media_${sbn.packageName}")
            }
        }
        reconcileStaleProgressActivities()
    }

    private fun processNotificationPosted(sbn: StatusBarNotification) {
        val notification = sbn.notification ?: return
        // Ignore group summary notifications to prevent duplicate cards
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) {
            removeByNotificationKey(sbn.key)
            return
        }

        val extras = notification.extras ?: Bundle.EMPTY
        // Skip media-style / transport notifications — MediaSessionManager renders the rich Media card,
        // and lazily started sessions (e.g. YouTube) may appear right when their media notification posts.
        val isMediaNotification = notification.category == Notification.CATEGORY_TRANSPORT ||
            extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
        val hasActiveMediaCard = isPlaybackStateDisplayActive(mediaControllers[sbn.packageName]?.playbackState?.state)
        if (isMediaNotification) {
            if (!hasActiveMediaCard) {
                refreshActiveMediaSessions()
            }
            removeByNotificationKey(sbn.key)
            return
        }
        if (sbn.isOngoing && hasActiveMediaCard) {
            removeByNotificationKey(sbn.key)
            return
        }

        liveNotifications[sbn.key] = sbn

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()

        val progress = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        val maxProgress = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val isIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        val countDown = extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)

        val ranking = Ranking()
        val hasRanking = currentRanking?.getRanking(sbn.key, ranking) == true
        val isSilentOrLow = hasRanking && (
            ranking.importance <= android.app.NotificationManager.IMPORTANCE_LOW ||
                ranking.isAmbient
            )

        val actionItems = mutableListOf<NotificationActionItem>()
        var canReply = false
        var replyHint = "Reply…"
        notification.actions?.forEachIndexed { index, act ->
            val remoteInput = act.remoteInputs?.firstOrNull()
            if (remoteInput != null) {
                canReply = true
                replyHint = remoteInput.label?.toString()?.takeIf { it.isNotBlank() } ?: "Reply…"
            }
            actionItems += NotificationActionItem(
                index = index,
                title = act.title?.toString().orEmpty().ifBlank { "Action" },
                isReply = remoteInput != null
            )
        }

        val nowMillis = System.currentTimeMillis()
        val clockExtract = if (sbn.packageName in NotificationParsers.clockPackages ||
            notification.category == Notification.CATEGORY_ALARM ||
            usesChronometer
        ) {
            extractClockRemoteViewsData(sbn.packageName, notification, nowMillis)
        } else {
            null
        }

        val appName = resolveAppName(sbn.packageName)
        val snapshot = RawNotificationSnapshot(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = title,
            text = text,
            subText = subText,
            category = notification.category,
            isOngoing = sbn.isOngoing,
            isSilentOrLow = isSilentOrLow,
            progress = progress,
            maxProgress = maxProgress,
            isIndeterminate = isIndeterminate,
            usesChronometer = usesChronometer,
            chronometerCountDown = countDown,
            whenMillis = notification.`when`,
            canReply = canReply,
            replyHint = replyHint,
            actions = actionItems,
            nowMillis = nowMillis,
            chronometerBaseWallMillis = clockExtract?.baseWallMillis,
            chronometerIsCountDownOverride = clockExtract?.isCountDown,
            remoteViewsTexts = clockExtract?.texts.orEmpty()
        )

        val parsed = NotificationParsers.parse(snapshot)
        if (parsed == null) {
            removeByNotificationKey(sbn.key)
            return
        }
        val activity = if (parsed is IslandActivity.Notification) {
            parsed.copy(appIcon = loadAppIconBitmap(sbn.packageName))
        } else {
            parsed
        }
        val previousActivityId = keyToActivityId[sbn.key]
        if (previousActivityId != null && previousActivityId != activity.id) {
            AuraIslandApp.instance.stateEngine.removeActivity(previousActivityId)
        }
        keyToActivityId[sbn.key] = activity.id
        AuraIslandApp.instance.stateEngine.upsertActivity(activity)
    }

    private fun sendPendingIntentAllowBackground(pendingIntent: android.app.PendingIntent): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val opts = ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
            pendingIntent.send(this, 0, null, null, null, null, opts)
        } else {
            pendingIntent.send()
        }
    }.isSuccess

    private fun launchPackageFromListener(pkg: String) {
        if (pkg.isBlank()) return
        packageManager.getLaunchIntentForPackage(pkg)?.let { launchIntent ->
            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )
            runCatching { startActivity(launchIntent) }
        }
    }

    private fun openMediaApp(packageName: String) {
        val controller = resolveController(packageName)
        val sessionActivity = controller?.sessionActivity
        val launched = sessionActivity != null && sendPendingIntentAllowBackground(sessionActivity)
        if (!launched) {
            launchPackageFromListener(packageName)
        }
        AuraIslandApp.instance.stateEngine.collapse()
    }

    private fun openNotificationApp(notificationKey: String, fallbackPackage: String = "") {
        val sbn = if (notificationKey.isNotBlank()) liveNotifications[notificationKey] else null
        val contentIntent = sbn?.notification?.contentIntent
        val launched = contentIntent != null && sendPendingIntentAllowBackground(contentIntent)
        if (!launched) {
            val targetPkg = sbn?.packageName?.takeIf { it.isNotBlank() } ?: fallbackPackage
            launchPackageFromListener(targetPkg)
        }
        AuraIslandApp.instance.stateEngine.collapse()
    }

    private fun drawableToBitmap(drawable: Drawable, size: Int = 96): Bitmap? = runCatching {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return@runCatching drawable.bitmap
        }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        bmp
    }.getOrNull()

    private fun loadAppIconBitmap(pkg: String): Bitmap? = runCatching {
        drawableToBitmap(packageManager.getApplicationIcon(pkg), size = 96)
    }.getOrNull()

    private fun loadCustomActionIcon(pkg: String, iconResId: Int): Bitmap? {
        if (iconResId == 0) return null
        val cacheKey = "$pkg:$iconResId"
        customActionIconCache[cacheKey]?.let { return it }
        val loaded = runCatching {
            val appRes = packageManager.getResourcesForApplication(pkg)
            val drawable = ResourcesCompat.getDrawable(appRes, iconResId, null) ?: return@runCatching null
            drawableToBitmap(drawable, size = 64)
        }.getOrNull()
        if (loaded != null) {
            customActionIconCache[cacheKey] = loaded
        }
        return loaded
    }

    private fun removeByNotificationKey(key: String) {
        liveNotifications.remove(key)
        val engine = AuraIslandApp.instance.stateEngine
        val mapped = keyToActivityId.remove(key)
        if (mapped != null) {
            engine.removeActivity(mapped)
        }
        engine.removeActivity("progress_$key")
        engine.removeActivity("notif_$key")
        engine.removeActivity("timer_$key")
    }

    private fun reconcileStaleProgressActivities() {
        val currentActiveKeys = runCatching {
            activeNotifications?.map { it.key }?.toSet()
        }.getOrNull() ?: return

        val engine = AuraIslandApp.instance.stateEngine
        val staleProgress = keyToActivityId.entries
            .filter { (key, id) -> id.startsWith("progress_") && key !in currentActiveKeys }
            .map { it.key }
        staleProgress.forEach { removeByNotificationKey(it) }

        engine.uiState.value.activeStack
            .filterIsInstance<IslandActivity.Progress>()
            .filter { it.notificationKey.isNotBlank() && it.notificationKey !in currentActiveKeys }
            .forEach { engine.removeActivity(it.id) }
    }

    private fun dispatchQuickReply(notificationKey: String, replyText: String) {
        if (replyText.isBlank()) return
        val sbn = liveNotifications[notificationKey] ?: return
        val replyAction = sbn.notification?.actions
            ?.firstOrNull { !it.remoteInputs.isNullOrEmpty() }
            ?: return
        val remoteInputs = replyAction.remoteInputs ?: return

        val fillInIntent = Intent()
        val results = Bundle()
        remoteInputs.forEach { input ->
            results.putCharSequence(input.resultKey, replyText)
        }
        RemoteInput.addResultsToIntent(remoteInputs, fillInIntent, results)

        runCatching {
            replyAction.actionIntent.send(this, 0, fillInIntent)
            AuraIslandApp.instance.stateEngine.setQuickReplyFocused(false)
            AuraIslandApp.instance.stateEngine.collapse()
            removeByNotificationKey(notificationKey)
        }
    }

    private fun dispatchNotificationAction(
        notificationKey: String,
        actionIndex: Int,
        collapseAfter: Boolean = true
    ) {
        val sbn = liveNotifications[notificationKey] ?: return
        val act = sbn.notification?.actions?.getOrNull(actionIndex) ?: return
        if (sendPendingIntentAllowBackground(act.actionIntent) && collapseAfter) {
            AuraIslandApp.instance.stateEngine.collapse()
        }
    }

    private fun resolveController(packageName: String): MediaController? {
        if (packageName.isNotBlank()) {
            mediaControllers[packageName]?.let { return it }
        }
        return mediaControllers.values.maxByOrNull {
            playbackStatePriority(it.playbackState?.state)
        }
    }

    private fun refreshActiveMediaSessions() {
        val component = ComponentName(this, IslandNotificationListenerService::class.java)
        runCatching {
            val controllers = mediaSessionManager?.getActiveSessions(component).orEmpty()
            syncMediaControllers(controllers)
        }
    }

    private fun syncMediaControllers(controllers: List<MediaController>) {
        // Track EVERY active controller (even STATE_NONE / CONNECTING — e.g. YouTube before hitting Play)
        // so its MediaController.Callback fires immediately as soon as playback starts.
        val activeByPkg = linkedMapOf<String, MediaController>()
        controllers.forEach { ctrl ->
            val pkg = ctrl.packageName
            val existing = activeByPkg[pkg]
            if (existing == null ||
                playbackStatePriority(ctrl.playbackState?.state) > playbackStatePriority(existing.playbackState?.state)
            ) {
                activeByPkg[pkg] = ctrl
            }
        }

        // Remove stale controllers that are no longer active
        val removedPkgs = mediaControllers.keys.filterNot { it in activeByPkg.keys }
        removedPkgs.forEach { pkg ->
            val oldCtrl = mediaControllers.remove(pkg)
            val oldCb = mediaCallbacks.remove(pkg)
            if (oldCtrl != null && oldCb != null) {
                runCatching { oldCtrl.unregisterCallback(oldCb) }
            }
            paletteJobs.remove(pkg)?.cancel()
            accentCache.remove(pkg)
            AuraIslandApp.instance.stateEngine.removeActivity("media_$pkg")
        }

        // Register or update each active media session
        activeByPkg.forEach { (pkg, ctrl) ->
            val existing = mediaControllers[pkg]
            if (existing?.sessionToken != ctrl.sessionToken) {
                mediaCallbacks.remove(pkg)?.let { cb ->
                    runCatching { existing?.unregisterCallback(cb) }
                }
                val callback = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(state: PlaybackState?) {
                        publishMediaState(ctrl, stateOverride = state)
                    }

                    override fun onMetadataChanged(metadata: MediaMetadata?) {
                        publishMediaState(ctrl)
                    }

                    override fun onSessionDestroyed() {
                        mediaControllers.remove(pkg)
                        mediaCallbacks.remove(pkg)
                        paletteJobs.remove(pkg)?.cancel()
                        accentCache.remove(pkg)
                        AuraIslandApp.instance.stateEngine.removeActivity("media_$pkg")
                    }
                }
                mediaControllers[pkg] = ctrl
                mediaCallbacks[pkg] = callback
                runCatching { ctrl.registerCallback(callback) }
            }
            publishMediaState(ctrl)
        }
    }

    private fun publishMediaState(controller: MediaController, stateOverride: PlaybackState? = null) {
        val engine = AuraIslandApp.instance.stateEngine
        val id = "media_${controller.packageName}"
        val state = stateOverride ?: controller.playbackState
        val isPlaying = state?.state == PlaybackState.STATE_PLAYING
        val isBuffering = state?.state == PlaybackState.STATE_BUFFERING
        val isActive = isPlaying || isBuffering || state?.state == PlaybackState.STATE_PAUSED
        if (!isActive) {
            engine.removeActivity(id)
            return
        }

        val metadata = controller.metadata
        val rawTitle = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty() }
        val rawArtist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
            .ifBlank { metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty() }
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val art: Bitmap? = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)

        // When a music app is closed, it often clears its MediaMetadata (size=0) while leaving
        // PlaybackState at PAUSED — evict immediately instead of showing a blank music-note icon!
        val hasMetadata = rawTitle.isNotBlank() || rawArtist.isNotBlank() || art != null
        if (!hasMetadata && !isPlaying && !isBuffering) {
            engine.removeActivity(id)
            return
        }

        val title = rawTitle.ifBlank { resolveAppName(controller.packageName) }
        val artist = rawArtist
        val artKey = art?.let { "$title|$artist|${it.width}x${it.height}" }
        val cached = accentCache[controller.packageName]
        val accentColor = when {
            art == null -> null
            cached?.first == artKey -> cached?.second
            else -> (engine.getActivity(id) as? IslandActivity.Media)?.accentColorArgb ?: cached?.second
        }
        val rawPosition = state?.position
            ?.takeIf { it != PlaybackState.PLAYBACK_POSITION_UNKNOWN }
            ?.coerceAtLeast(0L)
            ?: 0L
        val playbackSpeed = state?.playbackSpeed ?: if (isPlaying) 1f else 0f
        val updateElapsedMs = state?.lastPositionUpdateTime
            ?.takeIf { it > 0L }
            ?: SystemClock.elapsedRealtime()
        val customActions = state?.customActions.orEmpty()
            .take(2)
            .map { custom ->
                MediaCustomActionItem(
                    action = custom.action,
                    label = custom.name?.toString().orEmpty().ifBlank { custom.action },
                    iconBitmap = loadCustomActionIcon(controller.packageName, custom.icon)
                )
            }

        engine.upsertActivity(
            IslandActivity.Media(
                id = id,
                packageName = controller.packageName,
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                positionMillis = rawPosition,
                durationMillis = duration,
                playbackSpeed = playbackSpeed,
                positionUpdateElapsedMs = updateElapsedMs,
                albumArt = art,
                customActions = customActions,
                accentColorArgb = accentColor
            )
        )

        if (art != null && artKey != null && cached?.first != artKey) {
            val pkg = controller.packageName
            paletteJobs.remove(pkg)?.cancel()
            paletteJobs[pkg] = serviceScope.launch(Dispatchers.Default) {
                val computed = extractDynamicAccent(art)
                if (!isActive) return@launch
                accentCache[pkg] = artKey to computed
                withContext(Dispatchers.Main.immediate) {
                    if (!isActive) return@withContext
                    val current = engine.getActivity(id) as? IslandActivity.Media
                    if (current != null &&
                        current.title == title &&
                        current.artist == artist &&
                        current.accentColorArgb != computed
                    ) {
                        engine.upsertActivity(current.copy(accentColorArgb = computed))
                    }
                }
            }
        }
    }

    private fun extractDynamicAccent(bitmap: Bitmap): Long? = runCatching {
        val palette = Palette.from(bitmap).maximumColorCount(12).generate()
        val colorInt = palette.getVibrantColor(
            palette.getLightVibrantColor(
                palette.getDominantColor(0xFFD0BCFF.toInt())
            )
        )
        colorInt.toLong() and 0xFFFFFFFFL
    }.getOrNull()

    private fun updateDndState(filter: Int) {
        val dndActive = filter != INTERRUPTION_FILTER_ALL && filter != INTERRUPTION_FILTER_UNKNOWN
        AuraIslandApp.instance.stateEngine.updateContext { it.copy(isDndActive = dndActive) }
    }

    private data class ClockRemoteViewsExtract(
        val baseWallMillis: Long?,
        val isCountDown: Boolean?,
        val texts: List<String>
    )

    private fun extractClockRemoteViewsData(
        pkg: String,
        notification: Notification,
        nowMillis: Long
    ): ClockRemoteViewsExtract? {
        @Suppress("DEPRECATION")
        val viewsToInspect: List<RemoteViews> = listOfNotNull(
            notification.bigContentView,
            notification.contentView
        )
        if (viewsToInspect.isEmpty()) return null

        val remoteContext = runCatching {
            createPackageContext(pkg, Context.CONTEXT_IGNORE_SECURITY)
        }.getOrElse { this }

        var foundBaseWall: Long? = null
        var foundCountDown: Boolean? = null
        val collectedTexts = mutableListOf<String>()
        val elapsedNow = SystemClock.elapsedRealtime()

        for (rv in viewsToInspect) {
            runCatching {
                val root = rv.apply(remoteContext, FrameLayout(remoteContext))
                val queue = ArrayDeque<View>()
                queue.add(root)
                while (queue.isNotEmpty()) {
                    val v = queue.removeFirst()
                    when (v) {
                        is Chronometer -> {
                            val baseWall = nowMillis - (elapsedNow - v.base)
                            if (foundBaseWall == null) {
                                foundBaseWall = baseWall
                                foundCountDown = v.isCountDown
                            }
                            v.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { collectedTexts += it }
                        }
                        is TextView -> {
                            v.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { collectedTexts += it }
                        }
                    }
                    if (v is ViewGroup) {
                        for (i in 0 until v.childCount) {
                            queue.add(v.getChildAt(i))
                        }
                    }
                }
            }
        }

        return ClockRemoteViewsExtract(
            baseWallMillis = foundBaseWall,
            isCountDown = foundCountDown,
            texts = collectedTexts.distinct()
        )
    }

    private fun resolveAppName(pkg: String): String = runCatching {
        val appInfo = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(appInfo).toString()
    }.getOrDefault(pkg.substringAfterLast('.'))

    private fun cleanup() {
        isConnected = false
        actionBusJob?.cancel()
        actionBusJob = null
        mediaControllers.forEach { (pkg, ctrl) ->
            mediaCallbacks[pkg]?.let { cb -> runCatching { ctrl.unregisterCallback(cb) } }
        }
        mediaControllers.clear()
        mediaCallbacks.clear()
        paletteJobs.values.forEach { it.cancel() }
        paletteJobs.clear()
        accentCache.clear()
        customActionIconCache.clear()
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(activeSessionsListener) }
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set

        internal fun playbackStatePriority(state: Int?): Int = when (state) {
            PlaybackState.STATE_PLAYING -> 4
            PlaybackState.STATE_BUFFERING -> 3
            PlaybackState.STATE_PAUSED -> 2
            PlaybackState.STATE_CONNECTING -> 1
            else -> 0
        }

        internal fun isPlaybackStateDisplayActive(state: Int?): Boolean =
            state == PlaybackState.STATE_PLAYING ||
                state == PlaybackState.STATE_BUFFERING ||
                state == PlaybackState.STATE_PAUSED

        internal fun shouldEvictPausedMediaOnNotificationRemoved(
            isMediaNotification: Boolean,
            reason: Int
        ): Boolean {
            if (!isMediaNotification) return false
            return reason == REASON_CANCEL ||
                reason == REASON_CANCEL_ALL ||
                reason == REASON_LISTENER_CANCEL ||
                reason == REASON_LISTENER_CANCEL_ALL ||
                reason == REASON_USER_STOPPED ||
                reason == REASON_PACKAGE_BANNED
        }
    }
}
