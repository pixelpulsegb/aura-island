package app.auraisland.pet

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PetEngineTest {

    @Test
    fun hardwareStepCounterHandlesBaselineDeltasAndRebootReset() = runTest {
        var day = 20_000L
        val engine = PetEngine(backgroundScope, store = null, epochDayProvider = { day })

        // First reading establishes baseline with 0 awarded steps
        engine.onHardwareStepCounterReading(5_000f)
        assertEquals(0, engine.state.value.todaySteps)
        assertEquals(5_000f, engine.state.value.lastSensorTotalSteps, 0.01f)

        // Normal walk delta (+250 steps)
        engine.onHardwareStepCounterReading(5_250f)
        assertEquals(250, engine.state.value.todaySteps)
        assertEquals(250L, engine.state.value.lifetimeSteps)

        // Device reboot resets sensor counter to 120 (< 5250) -> awards 120 steps cleanly
        engine.onHardwareStepCounterReading(120f)
        assertEquals(370, engine.state.value.todaySteps)
        assertEquals(370L, engine.state.value.lifetimeSteps)
    }

    @Test
    fun stepsAwardCoinsXpLevelsMilestonesAndStreaks() = runTest {
        var day = 20_000L
        val engine = PetEngine(backgroundScope, store = null, epochDayProvider = { day })
        val initialCoins = engine.state.value.coins
        val emitted = mutableListOf<PetMilestoneEvent>()
        val collector = backgroundScope.launch {
            engine.milestones.collect { emitted += it }
        }
        runCurrent()

        // Walk 2,500 steps -> 25 buckets (+50 coins) + 2,500 milestone (+15 coins) + level-ups (+30)
        engine.addSteps(2_500)
        runCurrent()

        val after2500 = engine.state.value
        assertEquals(2_500, after2500.todaySteps)
        assertTrue(after2500.level >= 2)
        assertTrue(after2500.coins > initialCoins + 65)
        assertEquals(1, emitted.size)
        assertTrue(emitted.first().title.contains("2,500"))

        // Cross daily step goal (8,000) -> streak becomes 1
        engine.addSteps(5_500)
        runCurrent()
        assertEquals(8_000, engine.state.value.todaySteps)
        assertEquals(1, engine.state.value.currentStreakDays)
        assertEquals(1, engine.state.value.bestStreakDays)

        // Next day rollover keeps streak and records yesterday
        day = 20_001L
        engine.addSteps(8_000)
        runCurrent()
        assertEquals(8_000, engine.state.value.todaySteps)
        assertEquals(2, engine.state.value.currentStreakDays)
        assertEquals(1, engine.state.value.recentDays.size)
        assertTrue(engine.state.value.recentDays.first().goalReached)

        // Skipping 2 days resets streak to 0 before today's steps
        day = 20_004L
        engine.addSteps(500)
        runCurrent()
        assertEquals(0, engine.state.value.currentStreakDays)
        assertEquals(2, engine.state.value.bestStreakDays)

        collector.cancel()
    }

    @Test
    fun careActionsJumpScoresAndShopUnlocksWork() = runTest {
        val engine = PetEngine(backgroundScope, store = null, epochDayProvider = { 20_000L })
        val startingCoins = engine.state.value.coins

        // Feed treat costs 15 coins
        assertTrue(engine.feedTreat())
        assertEquals(startingCoins - PetEngine.TREAT_COST_COINS, engine.state.value.coins)

        // Record Island Jump game
        engine.recordJumpGameResult(score = 14, coinsCollected = 250)
        assertEquals(14, engine.state.value.jumpHighScore)
        assertEquals(startingCoins - PetEngine.TREAT_COST_COINS + 250, engine.state.value.coins)

        // Unlock & equip Cozy Beanie (260 coins)
        assertTrue(engine.selectOrUnlockAccessory(PetAccessory.COZY_BEANIE))
        assertEquals(PetAccessory.COZY_BEANIE, engine.state.value.equippedAccessory)
        assertTrue(PetAccessory.COZY_BEANIE in engine.state.value.unlockedAccessories)

        // Not enough coins yet for Kitsune Fox (1,300 coins)
        assertFalse(engine.selectOrUnlockSpecies(PetSpecies.KITSUNE_FOX))

        // Earn coins via steps and unlock Yuzu Shiba (550 coins)
        engine.addSteps(15_000)
        assertTrue(engine.selectOrUnlockSpecies(PetSpecies.YUZU_SHIBA))
        assertEquals(PetSpecies.YUZU_SHIBA, engine.state.value.activeSpecies)
        assertEquals("Yuzu", engine.state.value.petName)

        // Placement toggle between PERCHED and INSIDE
        engine.setPlacementMode(PetPlacementMode.INSIDE)
        assertEquals(PetPlacementMode.INSIDE, engine.state.value.placementMode)

        // Visual style toggle between PIXEL and REAL
        assertEquals(PetVisualStyle.PIXEL, engine.state.value.visualStyle)
        engine.setVisualStyle(PetVisualStyle.REAL)
        assertEquals(PetVisualStyle.REAL, engine.state.value.visualStyle)
        assertEquals(PetVisualStyle.REAL, PetVisualStyle.fromId("real"))
        assertEquals(PetVisualStyle.PIXEL, PetVisualStyle.fromId("unknown"))
    }

    @Test
    fun bootedTodayAndHealthConnectSyncPickUpPreviousStepsWithoutDoubleCounting() = runTest {
        val day = 20_010L
        val engine = PetEngine(backgroundScope, store = null, epochDayProvider = { day })

        // Phone booted earlier today with 1,200 steps already walked -> imported immediately!
        engine.onHardwareStepCounterReading(1_200f, bootedToday = true)
        assertEquals(1_200, engine.state.value.todaySteps)

        // Health Connect reports 3,400 steps total today + 2 prior days hitting 8k goal
        engine.syncFromHealthConnect(
            healthConnectTodaySteps = 3_400,
            pastDaySteps = mapOf(
                (day - 1) to 8_500,
                (day - 2) to 9_100,
                (day - 3) to 4_000
            )
        )
        runCurrent()

        assertEquals(3_400, engine.state.value.todaySteps)
        assertEquals(2, engine.state.value.currentStreakDays)
        assertEquals(3, engine.state.value.recentDays.size)

        // Syncing again with same/lower count never double-counts
        val coinsAfterFirstSync = engine.state.value.coins
        engine.syncFromHealthConnect(healthConnectTodaySteps = 3_400, pastDaySteps = emptyMap())
        runCurrent()
        assertEquals(3_400, engine.state.value.todaySteps)
        assertEquals(coinsAfterFirstSync, engine.state.value.coins)
    }

    @Test
    fun coldStartDoesNotOverwriteSavedStateBeforeLoadCompletes() = runTest {
        val day = 20_020L
        val savedStates = mutableListOf<PetState>()
        val delayedStore = object : PetStore {
            override val stateFlow: Flow<PetState> = flow {
                delay(500L)
                emit(
                    PetState(
                        todayEpochDay = day,
                        coins = 500,
                        level = 5,
                        todaySteps = 2_000,
                        lifetimeSteps = 20_000L,
                        rewardedStepBuckets = 200,
                        lastSensorTotalSteps = 1_000f
                    )
                )
            }

            override suspend fun save(state: PetState) {
                savedStates += state
            }
        }

        val engine = PetEngine(backgroundScope, store = delayedStore, epochDayProvider = { day })

        // Trigger calls before delayedStore finishes emitting
        engine.setPlacementMode(PetPlacementMode.INSIDE)
        engine.updateHealthConnectStatus(supported = true, granted = true)
        engine.onHardwareStepCounterReading(1_100f, bootedToday = false)
        engine.onHardwareStepCounterReading(1_150f, bootedToday = false)
        runCurrent()

        // Ensure default initial state was NEVER written over saved data before load completed
        assertTrue(savedStates.isEmpty())

        // Advance past DataStore load delay and let queued mutations + latest sensor delta replay cleanly
        advanceTimeBy(600L)
        runCurrent()

        val state = engine.state.value
        assertEquals(5, state.level)
        assertEquals(PetPlacementMode.INSIDE, state.placementMode)
        assertEquals(2_150, state.todaySteps)
        assertEquals(500 + PetEngine.COINS_PER_100_STEPS, state.coins)
        assertTrue(state.healthConnectSupported)
        assertTrue(state.healthConnectGranted)
        assertTrue(savedStates.isNotEmpty())
        assertEquals(5, savedStates.last().level)
    }

    @Test
    fun failingStoreUnblocksEngineInsteadOfHanging() = runTest {
        val brokenStore = object : PetStore {
            override val stateFlow: Flow<PetState> = flow {
                throw IllegalStateException("Simulated DataStore read error")
            }

            override suspend fun save(state: PetState) = Unit
        }
        val engine = PetEngine(backgroundScope, store = brokenStore, epochDayProvider = { 20_020L })
        runCurrent()

        engine.addSteps(100)
        runCurrent()
        assertEquals(100, engine.state.value.todaySteps)
    }

    @Test
    fun cozyCareLoopFeedPetSleepCleanAndNeverDiesDecay() = runTest {
        var nowMs = 1_700_000_000_000L
        val engine = PetEngine(
            backgroundScope,
            store = null,
            epochDayProvider = { 20_020L },
            timeMillisProvider = { nowMs }
        )

        // Put pet to sleep and verify 3 hours of sleep recharges energy smoothly
        engine.toggleSleep()
        assertTrue(engine.state.value.isSleeping)
        val energyAfterSleepToggle = engine.state.value.energy
        nowMs += 3 * 3_600_000L
        engine.refreshCareState()
        assertTrue(engine.state.value.energy >= energyAfterSleepToggle)
        assertTrue(engine.state.value.isSleeping)

        // Feeding wakes sleeping pet, boosts hunger, and caps floor poop at 3
        val coinsBeforeFeed = engine.state.value.coins
        repeat(10) {
            engine.feedMeal()
        }
        assertFalse(engine.state.value.isSleeping)
        assertEquals(100, engine.state.value.hunger)
        assertEquals(PetEngine.MAX_POOP_COUNT, engine.state.value.poopCount)
        assertEquals(100 - 3 * 22, engine.state.value.hygiene)

        // Cleaning 1 poop awards COINS_PER_POOP_CLEANED, cleaning remaining restores hygiene to 100%
        // (10 meals gave 120 XP, cleaning 3 poops gives +36 XP -> levels up to Lv.2 for +15 bonus coins)
        val coinsBeforeClean = engine.state.value.coins
        assertEquals(1, engine.cleanPoop(singleOnly = true))
        assertEquals(2, engine.state.value.poopCount)
        assertEquals(coinsBeforeClean + PetEngine.COINS_PER_POOP_CLEANED, engine.state.value.coins)

        assertEquals(2, engine.cleanPoop(singleOnly = false))
        assertEquals(0, engine.state.value.poopCount)
        assertEquals(100, engine.state.value.hygiene)
        assertEquals(2, engine.state.value.level)
        assertEquals(coinsBeforeClean + 3 * PetEngine.COINS_PER_POOP_CLEANED + 15, engine.state.value.coins)

        // Headpat wakes & boosts mood and awards bonus coin on first pat, respects 30s cooldown
        nowMs += 10_000L
        assertTrue(engine.petHeadpat())
        assertEquals(100, engine.state.value.mood)
        nowMs += 5_000L
        assertFalse(engine.petHeadpat())
        nowMs += PetEngine.HEADPAT_COIN_COOLDOWN_MS
        assertTrue(engine.petHeadpat())

        // Record Snack Catch and Star Tap mini-game scores
        engine.recordCatchGameResult(score = 90, coinsCollected = 18)
        engine.recordStarTapGameResult(score = 115, coinsCollected = 22)
        assertEquals(90, engine.state.value.catchHighScore)
        assertEquals(115, engine.state.value.starsHighScore)

        // Never-dies check: 72 hours away awake floors hunger/mood/energy at 15 and caps poop at 3
        nowMs += 72 * 3_600_000L
        engine.refreshCareState()
        assertEquals(PetEngine.CARE_STAT_FLOOR, engine.state.value.hunger)
        assertEquals(PetEngine.CARE_STAT_FLOOR, engine.state.value.mood)
        assertEquals(PetEngine.CARE_STAT_FLOOR, engine.state.value.energy)
        assertEquals(PetEngine.MAX_POOP_COUNT, engine.state.value.poopCount)
    }

    @Test
    fun habitatUnlockAndSelectionRespectsCoinsAndPersists() = runTest {
        val engine = PetEngine(backgroundScope, store = null, epochDayProvider = { 20_020L })
        assertEquals(PetHabitat.COZY_BEDROOM, engine.state.value.activeHabitat)
        assertTrue(PetHabitat.COZY_BEDROOM in engine.state.value.unlockedHabitats)
        assertEquals(50, engine.state.value.coins)

        // Sunlit Desk costs 450 coins -> rejected initially
        assertFalse(engine.selectOrUnlockHabitat(PetHabitat.COZY_DESK))
        assertEquals(PetHabitat.COZY_BEDROOM, engine.state.value.activeHabitat)

        // Earn coins via mini-game score and unlock Sunlit Desk
        engine.recordJumpGameResult(score = 40, coinsCollected = 420)
        assertTrue(engine.selectOrUnlockHabitat(PetHabitat.COZY_DESK))
        assertEquals(PetHabitat.COZY_DESK, engine.state.value.activeHabitat)
        assertTrue(PetHabitat.COZY_DESK in engine.state.value.unlockedHabitats)
        assertEquals(20, engine.state.value.coins)

        // Switching back and forth between unlocked habitats charges zero coins
        assertTrue(engine.selectOrUnlockHabitat(PetHabitat.COZY_BEDROOM))
        assertEquals(PetHabitat.COZY_BEDROOM, engine.state.value.activeHabitat)
        assertTrue(engine.selectOrUnlockHabitat(PetHabitat.COZY_DESK))
        assertEquals(PetHabitat.COZY_DESK, engine.state.value.activeHabitat)
        assertEquals(20, engine.state.value.coins)
    }
}
