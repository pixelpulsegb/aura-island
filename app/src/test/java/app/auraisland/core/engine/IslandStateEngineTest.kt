package app.auraisland.core.engine

import app.auraisland.core.model.CardType
import app.auraisland.core.model.DisplayViewMode
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.IslandSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class IslandStateEngineTest {

    @Test
    fun splitModeActivatesWhenTwoActivitiesExist() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(IslandSettings(enableMultiActivitySplit = true))

        engine.upsertActivity(
            IslandActivity.Media(
                packageName = "com.spotify.music",
                title = "Track A",
                artist = "Artist",
                isPlaying = true
            )
        )
        engine.upsertActivity(
            IslandActivity.Timer(
                id = "t1",
                label = "Pasta",
                endTimeMillis = 120_000L
            )
        )
        runCurrent()

        val state = engine.uiState.value
        assertEquals(IslandVisualState.SPLIT, state.visualState)
        assertNotNull(state.primaryActivity)
        assertNotNull(state.secondaryActivity)

        val initialPrimaryId = state.primaryActivity!!.id
        val initialSecondaryId = state.secondaryActivity!!.id
        engine.swapPrimaryAndSecondary()
        runCurrent()

        assertEquals(initialSecondaryId, engine.uiState.value.primaryActivity?.id)
        assertEquals(initialPrimaryId, engine.uiState.value.secondaryActivity?.id)
    }

    @Test
    fun smartContextRulesHideIslandInGamesAndFullscreen() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(IslandSettings(hideInGames = true, hideInFullscreen = true))
        engine.upsertActivity(
            IslandActivity.Media(
                packageName = "com.spotify.music",
                title = "Track A",
                artist = "Artist",
                isPlaying = true
            )
        )
        runCurrent()
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)

        engine.updateContext { it.copy(isInGame = true) }
        runCurrent()
        assertEquals(IslandVisualState.HIDDEN, engine.uiState.value.visualState)
        assertEquals("Auto-hidden in game", engine.uiState.value.suppressedReason)

        engine.updateContext { it.copy(isInGame = false, isFullscreen = true) }
        runCurrent()
        assertEquals(IslandVisualState.HIDDEN, engine.uiState.value.visualState)
    }

    @Test
    fun notificationFilteringRespectsSilentAndAllowlistAndPerAppAccent() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(
            IslandSettings(
                blockSilentNotifications = true,
                useAppAllowlist = true,
                allowedPackages = setOf("com.whatsapp"),
                perAppAccentColors = mapOf("com.whatsapp" to 0xFF00E676L)
            )
        )

        // Blocked because silent
        engine.upsertActivity(
            IslandActivity.Notification(
                id = "n1",
                notificationKey = "k1",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                title = "Silent",
                body = "Shh",
                isSilentOrLow = true
            )
        )
        // Blocked because not in allowlist
        engine.upsertActivity(
            IslandActivity.Notification(
                id = "n2",
                notificationKey = "k2",
                packageName = "com.spam.app",
                appName = "Spam",
                title = "Promo",
                body = "Buy now"
            )
        )
        runCurrent()
        assertEquals(IslandVisualState.IDLE, engine.uiState.value.visualState)

        // Allowed notification pops out into an Expanded card by default & gets per-app accent color
        engine.upsertActivity(
            IslandActivity.Notification(
                id = "n3",
                notificationKey = "k3",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                title = "Sam",
                body = "Hey!"
            )
        )
        runCurrent()
        assertEquals(IslandVisualState.EXPANDED, engine.uiState.value.visualState)
        assertEquals(0xFF00E676L, engine.uiState.value.primaryActivity?.accentColorArgb)
    }

    @Test
    fun quickReplyFocusPreventsTransientAutoDismiss() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(IslandSettings(notificationAutoCollapseSec = 3))

        engine.upsertActivity(
            IslandActivity.Notification(
                id = "n_reply",
                notificationKey = "k_reply",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                title = "Alex",
                body = "Ping",
                canReply = true
            )
        )
        engine.expand()
        engine.setQuickReplyFocused(true)
        advanceTimeBy(10_000L)
        runCurrent()

        assertEquals(IslandVisualState.EXPANDED, engine.uiState.value.visualState)
        assertNotNull(engine.uiState.value.primaryActivity)
    }

    @Test
    fun cycleActivityMovesAcrossStackedCards() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(
            IslandSettings(
                cardOrder = listOf(CardType.MEDIA, CardType.TIMER, CardType.NAVIGATION) +
                    CardType.entries.filterNot { it in listOf(CardType.MEDIA, CardType.TIMER, CardType.NAVIGATION) }
            )
        )

        engine.upsertActivity(IslandActivity.Media(packageName = "pkg", title = "Song", artist = "A", isPlaying = true))
        engine.upsertActivity(IslandActivity.Timer(id = "t1", label = "Timer", endTimeMillis = 60_000L))
        engine.upsertActivity(IslandActivity.Navigation(distanceText = "100 m", instruction = "Turn left", etaText = "5m"))
        runCurrent()

        assertEquals("media_active", engine.uiState.value.primaryActivity?.id)
        engine.cycleActivity(1)
        runCurrent()
        assertEquals("t1", engine.uiState.value.primaryActivity?.id)
        engine.cycleActivity(1)
        runCurrent()
        assertEquals("nav_active", engine.uiState.value.primaryActivity?.id)
        engine.cycleActivity(-1)
        runCurrent()
        assertEquals("t1", engine.uiState.value.primaryActivity?.id)
    }

    @Test
    fun pinnedNoteSyncedFromSettings() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(IslandSettings(pinnedNoteText = "Gate #4821", pinnedNoteVisible = true))
        runCurrent()

        val primary = engine.uiState.value.primaryActivity as? IslandActivity.PinnedNote
        assertNotNull(primary)
        assertEquals("Gate #4821", primary?.text)

        engine.updateSettings(IslandSettings(pinnedNoteText = "Gate #4821", pinnedNoteVisible = false))
        runCurrent()
        assertNull(engine.uiState.value.primaryActivity)
    }

    @Test
    fun chargingOverlayStatePersistsOnTopOfOtherActiveCards() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateChargingState(
            ChargingOverlayState(
                isCharging = true,
                batteryPercent = 82,
                isFastCharging = true
            )
        )
        engine.upsertActivity(
            IslandActivity.Media(
                packageName = "com.spotify.music",
                title = "Midnight City",
                artist = "M83",
                isPlaying = true
            )
        )
        engine.upsertActivity(
            IslandActivity.Timer(id = "t1", label = "Tea", endTimeMillis = 60_000L)
        )
        runCurrent()

        val state = engine.uiState.value
        assertEquals(IslandVisualState.SPLIT, state.visualState)
        assertEquals(true, state.chargingState.isCharging)
        assertEquals(82, state.chargingState.batteryPercent)
        assertEquals(true, state.chargingState.isFastCharging)
    }

    @Test
    fun perViewProfilesSwitchCleanlyForLandscapeAndFoldableInnerScreen() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        val settings = IslandSettings().withUpdatedProfile(DisplayViewMode.UNFOLDED_PORTRAIT) {
            it.copy(enabled = true, offsetXDp = 90f, baseWidthDp = 30f)
        }
        engine.updateSettings(settings)
        engine.upsertActivity(
            IslandActivity.Media(packageName = "com.spotify.music", title = "Song", artist = "A", isPlaying = true)
        )
        runCurrent()
        assertEquals(DisplayViewMode.PORTRAIT, engine.uiState.value.activeViewMode)
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)

        // Rotating to landscape hides the island by default (no stray holepunch on video!)
        engine.updateContext { it.copy(isLandscape = true) }
        runCurrent()
        assertEquals(DisplayViewMode.LANDSCAPE, engine.uiState.value.activeViewMode)
        assertEquals(IslandVisualState.HIDDEN, engine.uiState.value.visualState)

        // Unfolding on a foldable phone switches to the inner portrait profile automatically
        engine.updateContext { it.copy(isLandscape = false, isFoldableDevice = true, isUnfoldedInnerScreen = true) }
        runCurrent()
        assertEquals(DisplayViewMode.UNFOLDED_PORTRAIT, engine.uiState.value.activeViewMode)
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)
        assertEquals(90f, engine.uiState.value.activeProfile.offsetXDp, 0.01f)
    }

    @Test
    fun pausedMediaAutoHidesAfterConfiguredDelay() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(IslandSettings(pausedMediaDismissSec = 30))

        engine.upsertActivity(
            IslandActivity.Media(
                id = "media_com.audible.application",
                packageName = "com.audible.application",
                title = "Dune",
                artist = "Frank Herbert",
                isPlaying = false
            )
        )
        runCurrent()
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)

        advanceTimeBy(31_000L)
        runCurrent()
        assertEquals(IslandVisualState.IDLE, engine.uiState.value.visualState)
        assertNull(engine.uiState.value.primaryActivity)
    }

    @Test
    fun petHubExpandsAndCleansUpOnCollapse() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.setPetCompanionActive(true)
        runCurrent()

        engine.openPetHub(petName = "Mochi", speciesId = "mochi_cat", accentArgb = 0xFFF6AD55L)
        runCurrent()
        assertEquals(IslandVisualState.EXPANDED, engine.uiState.value.visualState)
        assertEquals(IslandActivity.Pet.PET_HUB_ID, engine.uiState.value.primaryActivity?.id)

        engine.collapse()
        runCurrent()
        assertEquals(IslandVisualState.IDLE, engine.uiState.value.visualState)
        assertNull(engine.uiState.value.primaryActivity)
    }

    @Test
    fun mediaPositionExtrapolatesFromElapsedAnchorAndSpeed() {
        val media = IslandActivity.Media(
            packageName = "com.spotify.music",
            title = "Track",
            artist = "Artist",
            isPlaying = true,
            positionMillis = 181_000L,
            durationMillis = 300_000L,
            playbackSpeed = 1.0f,
            positionUpdateElapsedMs = 10_000L
        )
        assertEquals(226_000L, media.currentPositionMillis(nowElapsedMs = 55_000L))

        val audiobook = media.copy(playbackSpeed = 1.5f)
        assertEquals(248_500L, audiobook.currentPositionMillis(nowElapsedMs = 55_000L))
        assertEquals(300_000L, audiobook.currentPositionMillis(nowElapsedMs = 200_000L))

        val paused = media.copy(isPlaying = false)
        assertEquals(181_000L, paused.currentPositionMillis(nowElapsedMs = 55_000L))

        val wallClockFallback = IslandActivity.Media(
            packageName = "com.spotify.music",
            title = "Playground",
            artist = "Artist",
            isPlaying = true,
            positionMillis = 92_000L,
            durationMillis = 243_000L,
            playbackSpeed = 1.0f,
            positionUpdateElapsedMs = 0L,
            timestampMillis = 1_000_000L
        )
        assertEquals(
            122_000L,
            wallClockFallback.currentPositionMillis(nowElapsedMs = 0L, nowWallMs = 1_030_000L)
        )
    }

    @Test
    fun screenOffSuppressesIslandImmediately() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.upsertActivity(
            IslandActivity.Media(packageName = "com.spotify.music", title = "Song", artist = "A", isPlaying = true)
        )
        runCurrent()
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)

        engine.updateContext { it.copy(isScreenOff = true, isLocked = true) }
        runCurrent()
        assertEquals(IslandVisualState.HIDDEN, engine.uiState.value.visualState)

        engine.updateContext { it.copy(isScreenOff = false, isLocked = false) }
        runCurrent()
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)
    }

    @Test
    fun removingLastUnselectedActivityCollapsesExpandedState() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.upsertActivity(
            IslandActivity.Media(id = "media_1", packageName = "pkg", title = "Song", artist = "A", isPlaying = true)
        )
        runCurrent()
        engine.expand()
        runCurrent()
        assertEquals(IslandVisualState.EXPANDED, engine.uiState.value.visualState)

        engine.removeActivity("media_1")
        runCurrent()
        assertEquals(IslandVisualState.IDLE, engine.uiState.value.visualState)

        // Adding another activity afterwards must start collapsed rather than stuck expanded
        engine.upsertActivity(
            IslandActivity.Media(id = "media_2", packageName = "pkg", title = "Next", artist = "A", isPlaying = true)
        )
        runCurrent()
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)
    }

    @Test
    fun timerUpdatePreservesInitialTotalDuration() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.upsertActivity(
            IslandActivity.Timer(
                id = "timer_1",
                label = "Kitchen",
                isStopwatch = false,
                endTimeMillis = 1_300_000L,
                totalDurationMillis = 300_000L
            )
        )
        runCurrent()

        engine.upsertActivity(
            IslandActivity.Timer(
                id = "timer_1",
                label = "Kitchen",
                isStopwatch = false,
                endTimeMillis = 1_300_000L,
                totalDurationMillis = 240_000L
            )
        )
        runCurrent()

        val timer = engine.getActivity("timer_1") as IslandActivity.Timer
        assertEquals(300_000L, timer.totalDurationMillis)

        // Replacing the same notification key with a different timer resets totalDurationMillis
        engine.upsertActivity(
            IslandActivity.Timer(
                id = "timer_1",
                label = "Tea",
                isStopwatch = false,
                endTimeMillis = 1_500_000L,
                totalDurationMillis = 60_000L
            )
        )
        runCurrent()

        val replaced = engine.getActivity("timer_1") as IslandActivity.Timer
        assertEquals(60_000L, replaced.totalDurationMillis)
    }

    @Test
    fun removingLastVisibleActivityCollapsesEvenWithFilteredActivity() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(IslandSettings(blockSilentNotifications = true))

        // Filtered-out silent notification stays in backing map
        engine.upsertActivity(
            IslandActivity.Notification(
                id = "notif_silent",
                notificationKey = "silent",
                packageName = "com.example",
                appName = "Silent",
                title = "Low",
                body = "Ignored",
                isSilentOrLow = true
            )
        )
        engine.upsertActivity(
            IslandActivity.Media(id = "media_1", packageName = "pkg", title = "Song", artist = "A", isPlaying = true)
        )
        runCurrent()

        engine.expand()
        runCurrent()
        assertEquals(IslandVisualState.EXPANDED, engine.uiState.value.visualState)

        // Removing the only visible activity must collapse even though notif_silent remains
        engine.removeActivity("media_1")
        runCurrent()
        assertEquals(IslandVisualState.IDLE, engine.uiState.value.visualState)
    }

    @Test
    fun activeAppPackageNameExtractsExpectedPackages() {
        assertEquals(
            "com.spotify.music",
            IslandActivity.Media(packageName = "com.spotify.music", title = "T", artist = "A", isPlaying = true).activeAppPackageName()
        )
        assertEquals(
            "com.whatsapp",
            IslandActivity.Notification(id = "n", notificationKey = "k", packageName = "com.whatsapp", appName = "WA", title = "Hi", body = "Hey").activeAppPackageName()
        )
        assertEquals(
            "com.google.android.apps.maps",
            IslandActivity.Navigation(distanceText = "10m", instruction = "Turn", etaText = "1m", sourcePackage = "com.google.android.apps.maps").activeAppPackageName()
        )
        assertEquals(
            null,
            IslandActivity.Bluetooth(id = "bt", deviceName = "Buds", deviceAddress = "00:11").activeAppPackageName()
        )
    }

    @Test
    fun transientBluetoothDoesNotHijackExpandedPetHubOrDisabledBluetoothCard() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.setPetCompanionActive(true)
        engine.openPetHub(petName = "Mochi", speciesId = "mochi_cat", accentArgb = 0xFFF6AD55L)
        runCurrent()
        assertEquals(IslandActivity.Pet.PET_HUB_ID, engine.uiState.value.primaryActivity?.id)

        // Background Bluetooth connect arrives while user is inside Pet Hub mini-game
        engine.upsertActivity(
            IslandActivity.Bluetooth(id = "bt_1", deviceName = "Pixel Buds", deviceAddress = "AA:BB")
        )
        runCurrent()
        assertEquals(IslandActivity.Pet.PET_HUB_ID, engine.uiState.value.primaryActivity?.id)
        assertEquals(IslandVisualState.EXPANDED, engine.uiState.value.visualState)

        // When Bluetooth popup auto-dismisses after 5s, Pet Hub remains expanded & open!
        advanceTimeBy(6_000L)
        runCurrent()
        assertEquals(IslandActivity.Pet.PET_HUB_ID, engine.uiState.value.primaryActivity?.id)
        assertEquals(IslandVisualState.EXPANDED, engine.uiState.value.visualState)

        // If BLUETOOTH card type is disabled, upserting Bluetooth must never select it
        engine.collapse()
        engine.updateSettings(IslandSettings(enabledCardTypes = CardType.entries.toSet() - CardType.BLUETOOTH))
        engine.upsertActivity(
            IslandActivity.Bluetooth(id = "bt_2", deviceName = "Watch", deviceAddress = "CC:DD")
        )
        runCurrent()
        assertEquals(null, engine.uiState.value.primaryActivity)
    }

    @Test
    fun doneChargingDismissalStaysHiddenUntilUnpluggedOrChargingResumes() = runTest {
        val engine = IslandStateEngine(backgroundScope)

        // Charging reaches 100% / done -> card is visible and can expand
        engine.updateChargingState(
            ChargingOverlayState(isCharging = true, batteryPercent = 100, isFullOrDone = true)
        )
        runCurrent()
        assertTrue(engine.uiState.value.chargingState.showChargingCard)
        engine.expand()
        runCurrent()
        assertEquals(IslandVisualState.EXPANDED, engine.uiState.value.visualState)

        // Dismiss Done charging card -> hides card & collapses
        engine.dismissDoneChargingCard()
        runCurrent()
        assertFalse(engine.uiState.value.chargingState.showChargingCard)
        assertEquals(IslandVisualState.IDLE, engine.uiState.value.visualState)

        // Repeated done-charging broadcasts stay dismissed while plugged in
        engine.updateChargingState(
            ChargingOverlayState(isCharging = true, batteryPercent = 100, isFullOrDone = true)
        )
        runCurrent()
        assertFalse(engine.uiState.value.chargingState.showChargingCard)

        // Unplugging resets dismissal so next active charge surfaces normally
        engine.updateChargingState(ChargingOverlayState(isCharging = false, batteryPercent = 100))
        runCurrent()
        assertFalse(engine.uiState.value.chargingState.isDoneChargingDismissed)

        engine.updateChargingState(
            ChargingOverlayState(isCharging = true, batteryPercent = 82, isFullOrDone = false)
        )
        runCurrent()
        assertTrue(engine.uiState.value.chargingState.showChargingCard)

        // Active charging below 100% also clears dismissal if battery drops while plugged
        engine.updateChargingState(
            ChargingOverlayState(isCharging = true, batteryPercent = 100, isFullOrDone = true)
        )
        engine.dismissDoneChargingCard()
        runCurrent()
        assertFalse(engine.uiState.value.chargingState.showChargingCard)

        engine.updateChargingState(
            ChargingOverlayState(isCharging = true, batteryPercent = 94, isFullOrDone = false)
        )
        runCurrent()
        assertTrue(engine.uiState.value.chargingState.showChargingCard)
    }

    @Test
    fun updatingPausedMediaAutoHideUpdatesActivePausedTimerImmediately() = runTest {
        val engine = IslandStateEngine(backgroundScope)
        engine.updateSettings(IslandSettings(pausedMediaDismissSec = 30))

        engine.upsertActivity(
            IslandActivity.Media(
                id = "media_com.spotify.music",
                packageName = "com.spotify.music",
                title = "Midnight City",
                artist = "M83",
                isPlaying = false
            )
        )
        runCurrent()
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)

        // Switching to Never before the 30s timer expires keeps paused media pinned indefinitely
        advanceTimeBy(15_000L)
        engine.updateSettings(IslandSettings(pausedMediaDismissSec = 0))
        advanceTimeBy(60_000L)
        runCurrent()
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)
        assertNotNull(engine.uiState.value.primaryActivity)

        // Switching to 5m (300s) starts a fresh 300s countdown on the active paused card
        engine.updateSettings(IslandSettings(pausedMediaDismissSec = 300))
        advanceTimeBy(60_000L)
        runCurrent()
        assertEquals(IslandVisualState.COMPACT, engine.uiState.value.visualState)
        assertNotNull(engine.uiState.value.primaryActivity)

        advanceTimeBy(245_000L)
        runCurrent()
        assertEquals(IslandVisualState.IDLE, engine.uiState.value.visualState)
        assertNull(engine.uiState.value.primaryActivity)
    }
}
