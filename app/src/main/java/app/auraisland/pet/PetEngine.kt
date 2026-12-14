package app.auraisland.pet

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

data class PetActivityPulse(
    val seq: Long = 0L,
    val preferredActivity: PetIdleActivity? = null
)

class PetEngine(
    private val scope: CoroutineScope,
    private val store: PetStore? = null,
    private val epochDayProvider: () -> Long = { LocalDate.now().toEpochDay() },
    private val timeMillisProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val _state = MutableStateFlow(
        PetState(
            todayEpochDay = epochDayProvider(),
            lastCareUpdateMillis = timeMillisProvider()
        )
    )
    val state: StateFlow<PetState> = _state.asStateFlow()

    private val _milestones = MutableSharedFlow<PetMilestoneEvent>(extraBufferCapacity = 8)
    val milestones: SharedFlow<PetMilestoneEvent> = _milestones.asSharedFlow()

    private val _activityPulse = MutableStateFlow(PetActivityPulse())
    val activityPulse: StateFlow<PetActivityPulse> = _activityPulse.asStateFlow()

    private val _isBreakoutActive = MutableStateFlow(false)
    val isBreakoutActive: StateFlow<Boolean> = _isBreakoutActive.asStateFlow()

    // Persisted in-memory pill position so the pet never teleports when cards open/close
    @Volatile
    var lastPillPosNorm: Float = -0.82f

    private var lastAutoPulseMs: Long = 0L
    private var lastPetCoinMs: Long = 0L
    private val stateLock = Any()
    private val pendingMutations = mutableListOf<() -> Unit>()
    private var pendingSensorReading: Pair<Float, Boolean>? = null
    private val loadCompleted = CompletableDeferred<Unit>().apply {
        if (store == null) complete(Unit)
    }
    @Volatile
    private var isStoreLoaded: Boolean = (store == null)
    private val saveChannel = Channel<PetState>(Channel.CONFLATED)

    fun setBreakoutActive(active: Boolean) {
        _isBreakoutActive.value = active
    }

    fun triggerBreakoutLap() {
        if (!_state.value.enabled) return
        _isBreakoutActive.value = true
    }

    /**
     * Triggers a single playful animation on the Island pet.
     * - [force] = true (phone unlock, charger plugged in): plays immediately.
     * - [force] = false (app switch, home return, walking steps): respects a calm 12s cooldown.
     */
    fun triggerPlayfulPulse(
        preferred: PetIdleActivity? = null,
        force: Boolean = false
    ) {
        val now = System.currentTimeMillis()
        if (!force && (now - lastAutoPulseMs) < 12_000L) return
        lastAutoPulseMs = now
        val nextSeq = _activityPulse.value.seq + 1L
        _activityPulse.value = PetActivityPulse(seq = nextSeq, preferredActivity = preferred)
    }

    init {
        if (store != null) {
            scope.launch {
                val loaded = runCatching { store.stateFlow.first() }.getOrNull()
                val rolled = loaded?.let {
                    applyCareTimeElapsed(
                        applyDayRollover(it, epochDayProvider()),
                        timeMillisProvider()
                    )
                }
                val mutationsToReplay = mutableListOf<() -> Unit>()
                var sensorToReplay: Pair<Float, Boolean>? = null
                synchronized(stateLock) {
                    val base = rolled ?: _state.value
                    val merged = base.copy(
                        hasHardwareStepSensor = _state.value.hasHardwareStepSensor,
                        stepPermissionGranted = _state.value.stepPermissionGranted,
                        healthConnectSupported = _state.value.healthConnectSupported,
                        healthConnectGranted = _state.value.healthConnectGranted
                    )
                    _state.value = merged
                    isStoreLoaded = true
                    mutationsToReplay.addAll(pendingMutations)
                    pendingMutations.clear()
                    sensorToReplay = pendingSensorReading
                    pendingSensorReading = null
                }
                mutationsToReplay.forEach { it() }
                sensorToReplay?.let { (steps, bootedToday) ->
                    onHardwareStepCounterReading(steps, bootedToday)
                }
                loadCompleted.complete(Unit)
                if (rolled != null && loaded != null && rolled != loaded) {
                    runCatching { store.save(_state.value) }
                }
                for (nextState in saveChannel) {
                    runCatching { store.save(nextState) }
                }
            }
        }
    }

    fun updateSensorAvailability(hasHardwareSensor: Boolean, permissionGranted: Boolean) {
        _state.value = _state.value.copy(
            hasHardwareStepSensor = hasHardwareSensor,
            stepPermissionGranted = permissionGranted
        )
    }

    fun updateHealthConnectStatus(supported: Boolean, granted: Boolean) {
        _state.value = _state.value.copy(
            healthConnectSupported = supported,
            healthConnectGranted = granted
        )
    }

    /**
     * Reconciles today's previous steps & the past 6 days from Android Health Connect.
     * Never double-counts: only adds the positive delta above already-tracked todaySteps.
     */
    fun syncFromHealthConnect(
        healthConnectTodaySteps: Int,
        pastDaySteps: Map<Long, Int>
    ) {
        scope.launch {
            loadCompleted.await()
            val todayEpoch = epochDayProvider()
            var current = applyDayRollover(_state.value, todayEpoch)

            // Merge past 6 days history
            if (pastDaySteps.isNotEmpty()) {
                val existingByDay = current.recentDays.associateBy { it.epochDay }.toMutableMap()
                pastDaySteps.forEach { (epochDay, hcSteps) ->
                    if (epochDay < todayEpoch) {
                        val prev = existingByDay[epochDay]?.steps ?: 0
                        val bestSteps = maxOf(prev, hcSteps.coerceAtLeast(0))
                        existingByDay[epochDay] = DayStepRecord(
                            epochDay = epochDay,
                            steps = bestSteps,
                            goalReached = bestSteps >= current.dailyStepGoal
                        )
                    }
                }
                val mergedRecent = existingByDay.values
                    .filter { it.epochDay < todayEpoch }
                    .sortedBy { it.epochDay }
                    .takeLast(6)

                // Compute consecutive goal-reached streak ending yesterday
                var pastStreak = 0
                var checkDay = todayEpoch - 1L
                while (existingByDay[checkDay]?.goalReached == true) {
                    pastStreak += 1
                    checkDay -= 1L
                }
                val todayAlreadyHit = current.todaySteps >= current.dailyStepGoal
                val recalculatedStreak = pastStreak + if (todayAlreadyHit) 1 else 0
                current = current.copy(
                    recentDays = mergedRecent,
                    currentStreakDays = maxOf(current.currentStreakDays, recalculatedStreak),
                    bestStreakDays = maxOf(current.bestStreakDays, recalculatedStreak)
                )
            }

            val missingToday = (healthConnectTodaySteps - current.todaySteps).coerceAtLeast(0)
            if (missingToday > 0) {
                addStepsInternal(current, missingToday.coerceAtMost(100_000))
            } else {
                commit(current)
            }
        }
    }

    fun setEnabled(enabled: Boolean) = mutate { it.copy(enabled = enabled) }

    fun setPlacementMode(mode: PetPlacementMode) = mutate { it.copy(placementMode = mode) }

    fun setVisualStyle(style: PetVisualStyle) = mutate { it.copy(visualStyle = style) }

    fun setPetName(name: String) {
        val clean = name.trim().take(16)
        if (clean.isEmpty()) return
        mutate { it.copy(petName = clean) }
    }

    fun setDailyStepGoal(goal: Int) {
        val clamped = goal.coerceIn(2_000, 20_000)
        mutate { it.copy(dailyStepGoal = clamped) }
    }

    /**
     * Handles raw monotonic cumulative readings from Android's hardware Sensor.TYPE_STEP_COUNTER.
     * - If the device booted today and we haven't recorded today's steps yet, imports all steps since boot
     *   so previous steps from earlier today are picked up immediately!
     * - Safely handles multi-day uptime baselines and device reboots (counter reset to 0).
     */
    fun onHardwareStepCounterReading(sensorTotalSteps: Float, bootedToday: Boolean = false) {
        if (sensorTotalSteps < 0f || !sensorTotalSteps.isFinite()) return
        synchronized(stateLock) {
            if (!isStoreLoaded) {
                val prevBooted = pendingSensorReading?.second == true
                pendingSensorReading = sensorTotalSteps to (prevBooted || bootedToday)
                return
            }
        }
        val current = applyDayRollover(_state.value, epochDayProvider())
        val previous = current.lastSensorTotalSteps
        if (previous < 0f) {
            if (bootedToday && current.todaySteps == 0 && sensorTotalSteps.roundToInt() > 0) {
                addStepsInternal(
                    base = current.copy(lastSensorTotalSteps = sensorTotalSteps),
                    deltaSteps = sensorTotalSteps.roundToInt().coerceAtMost(50_000)
                )
            } else {
                // Multi-day uptime: establish baseline without importing steps from prior days
                commit(current.copy(lastSensorTotalSteps = sensorTotalSteps))
            }
            return
        }
        val rawDelta = if (sensorTotalSteps >= previous) {
            (sensorTotalSteps - previous).roundToInt()
        } else {
            // Device rebooted and hardware counter reset to 0
            sensorTotalSteps.roundToInt()
        }
        // If phone booted today and todaySteps is still 0 (e.g. baseline was captured before this fix),
        // catch up to sensorTotalSteps since boot
        val delta = if (bootedToday && current.todaySteps == 0 && sensorTotalSteps.roundToInt() > rawDelta) {
            sensorTotalSteps.roundToInt()
        } else {
            rawDelta
        }
        if (delta <= 0) {
            if (sensorTotalSteps != previous) {
                commit(current.copy(lastSensorTotalSteps = sensorTotalSteps))
            }
            return
        }
        addStepsInternal(
            base = current.copy(lastSensorTotalSteps = sensorTotalSteps),
            deltaSteps = delta.coerceAtMost(50_000)
        )
    }

    /**
     * Adds steps directly (used by step simulator / playground testing and unit tests).
     */
    fun addSteps(deltaSteps: Int) {
        if (deltaSteps <= 0) return
        synchronized(stateLock) {
            if (!isStoreLoaded) {
                pendingMutations += { addSteps(deltaSteps) }
                return
            }
        }
        val current = applyDayRollover(_state.value, epochDayProvider())
        addStepsInternal(current, deltaSteps)
    }

    fun refreshCareState() {
        mutate { it }
    }

    fun feedTreat(): Boolean {
        if (!isStoreLoaded) return false
        val cur = applyCareTimeElapsed(
            applyDayRollover(_state.value, epochDayProvider()),
            timeMillisProvider()
        )
        if (cur.coins < TREAT_COST_COINS) return false
        val updated = grantXpAndLevels(
            cur.copy(
                coins = cur.coins - TREAT_COST_COINS,
                isSleeping = false,
                hunger = (cur.hunger + 20).coerceAtMost(100),
                mood = (cur.mood + 12).coerceAtMost(100),
                energy = (cur.energy + 16).coerceAtMost(100),
                lastCareUpdateMillis = timeMillisProvider()
            ),
            xpGain = 20
        )
        commit(updated)
        return true
    }

    fun feedMeal() {
        mutate { cur ->
            val nextMeals = cur.mealsSinceLastPoop + 1
            val shouldSpawnPoop = nextMeals >= 2 && cur.poopCount < MAX_POOP_COUNT
            grantXpAndLevels(
                cur.copy(
                    isSleeping = false,
                    hunger = (cur.hunger + 24).coerceAtMost(100),
                    mood = (cur.mood + 8).coerceAtMost(100),
                    energy = (cur.energy + 6).coerceAtMost(100),
                    poopCount = if (shouldSpawnPoop) cur.poopCount + 1 else cur.poopCount,
                    mealsSinceLastPoop = if (shouldSpawnPoop) 0 else nextMeals,
                    lastCareUpdateMillis = timeMillisProvider()
                ),
                xpGain = 12
            )
        }
    }

    fun headpat() {
        mutate { cur ->
            grantXpAndLevels(
                cur.copy(
                    mood = (cur.mood + 6).coerceAtMost(100),
                    lastCareUpdateMillis = timeMillisProvider()
                ),
                xpGain = 5
            )
        }
    }

    fun petHeadpat(): Boolean {
        if (!isStoreLoaded) return false
        val now = timeMillisProvider()
        val bonusCoin = if (lastPetCoinMs == 0L || (now - lastPetCoinMs) >= HEADPAT_COIN_COOLDOWN_MS) {
            lastPetCoinMs = now
            COINS_PER_HEADPAT
        } else {
            0
        }
        mutate { cur ->
            grantXpAndLevels(
                cur.copy(
                    isSleeping = false,
                    coins = cur.coins + bonusCoin,
                    mood = (cur.mood + 14).coerceAtMost(100),
                    lastCareUpdateMillis = now
                ),
                xpGain = 8
            )
        }
        return bonusCoin > 0
    }

    fun setSleeping(sleeping: Boolean) {
        mutate { cur ->
            if (cur.isSleeping == sleeping) return@mutate cur
            cur.copy(
                isSleeping = sleeping,
                energy = if (sleeping) (cur.energy + 6).coerceAtMost(100) else cur.energy,
                mood = if (!sleeping) (cur.mood + 5).coerceAtMost(100) else cur.mood,
                lastCareUpdateMillis = timeMillisProvider()
            )
        }
    }

    fun toggleSleep() {
        mutate { cur ->
            val nextSleep = !cur.isSleeping
            cur.copy(
                isSleeping = nextSleep,
                energy = if (nextSleep) (cur.energy + 6).coerceAtMost(100) else cur.energy,
                mood = if (!nextSleep) (cur.mood + 5).coerceAtMost(100) else cur.mood,
                lastCareUpdateMillis = timeMillisProvider()
            )
        }
    }

    fun rechargeWhileSleepingTick() {
        mutate { cur ->
            if (!cur.isSleeping || cur.energy >= 100) return@mutate cur
            cur.copy(
                energy = (cur.energy + 2).coerceAtMost(100),
                lastCareUpdateMillis = timeMillisProvider()
            )
        }
    }

    fun cleanPoop(singleOnly: Boolean = false): Int {
        if (!isStoreLoaded) return 0
        val rolled = applyCareTimeElapsed(
            applyDayRollover(_state.value, epochDayProvider()),
            timeMillisProvider()
        )
        if (rolled.poopCount <= 0) return 0
        val cleaned = if (singleOnly) 1 else rolled.poopCount
        val remaining = (rolled.poopCount - cleaned).coerceAtLeast(0)
        val updated = grantXpAndLevels(
            rolled.copy(
                poopCount = remaining,
                coins = rolled.coins + cleaned * COINS_PER_POOP_CLEANED,
                mood = (rolled.mood + cleaned * 8).coerceAtMost(100),
                lastCareUpdateMillis = timeMillisProvider()
            ),
            xpGain = cleaned * 12
        )
        commit(updated)
        return cleaned
    }

    fun playFetchComplete() {
        mutate { cur ->
            grantXpAndLevels(
                cur.copy(
                    isSleeping = false,
                    mood = (cur.mood + 10).coerceAtMost(100),
                    energy = (cur.energy - 3).coerceAtLeast(CARE_STAT_FLOOR),
                    lastCareUpdateMillis = timeMillisProvider()
                ),
                xpGain = 15
            )
        }
    }

    fun recordJumpGameResult(score: Int, coinsCollected: Int) {
        if (score <= 0 && coinsCollected <= 0) return
        mutate { cur ->
            val nextBest = maxOf(cur.jumpHighScore, score)
            grantXpAndLevels(
                cur.copy(
                    isSleeping = false,
                    coins = cur.coins + coinsCollected.coerceAtLeast(0),
                    jumpHighScore = nextBest,
                    mood = (cur.mood + 5).coerceAtMost(100),
                    lastCareUpdateMillis = timeMillisProvider()
                ),
                xpGain = (score * 3).coerceAtMost(120)
            )
        }
    }

    fun recordCatchGameResult(score: Int, coinsCollected: Int) {
        if (score <= 0 && coinsCollected <= 0) return
        mutate { cur ->
            val nextBest = maxOf(cur.catchHighScore, score)
            grantXpAndLevels(
                cur.copy(
                    isSleeping = false,
                    coins = cur.coins + coinsCollected.coerceAtLeast(0),
                    catchHighScore = nextBest,
                    mood = (cur.mood + 6).coerceAtMost(100),
                    energy = (cur.energy - 2).coerceAtLeast(CARE_STAT_FLOOR),
                    lastCareUpdateMillis = timeMillisProvider()
                ),
                xpGain = (score / 2).coerceIn(5, 100)
            )
        }
    }

    fun recordStarTapGameResult(score: Int, coinsCollected: Int) {
        if (score <= 0 && coinsCollected <= 0) return
        mutate { cur ->
            val nextBest = maxOf(cur.starsHighScore, score)
            grantXpAndLevels(
                cur.copy(
                    isSleeping = false,
                    coins = cur.coins + coinsCollected.coerceAtLeast(0),
                    starsHighScore = nextBest,
                    mood = (cur.mood + 6).coerceAtMost(100),
                    energy = (cur.energy - 2).coerceAtLeast(CARE_STAT_FLOOR),
                    lastCareUpdateMillis = timeMillisProvider()
                ),
                xpGain = (score / 2).coerceIn(5, 100)
            )
        }
    }

    fun selectOrUnlockSpecies(species: PetSpecies): Boolean {
        if (!isStoreLoaded) return false
        val cur = _state.value
        if (species in cur.unlockedSpecies) {
            val nextName = if (cur.petName == cur.activeSpecies.defaultName) {
                species.defaultName
            } else {
                cur.petName
            }
            commit(cur.copy(activeSpecies = species, petName = nextName))
            return true
        }
        if (cur.coins < species.unlockCostCoins) return false
        val nextName = if (cur.petName == cur.activeSpecies.defaultName) {
            species.defaultName
        } else {
            cur.petName
        }
        commit(
            cur.copy(
                coins = cur.coins - species.unlockCostCoins,
                unlockedSpecies = cur.unlockedSpecies + species,
                activeSpecies = species,
                petName = nextName
            )
        )
        return true
    }

    fun selectOrUnlockAccessory(accessory: PetAccessory): Boolean {
        if (!isStoreLoaded) return false
        val cur = _state.value
        if (accessory in cur.unlockedAccessories) {
            val toggled = if (cur.equippedAccessory == accessory && accessory != PetAccessory.NONE) {
                PetAccessory.NONE
            } else {
                accessory
            }
            commit(cur.copy(equippedAccessory = toggled))
            return true
        }
        if (cur.coins < accessory.costCoins) return false
        commit(
            cur.copy(
                coins = cur.coins - accessory.costCoins,
                unlockedAccessories = cur.unlockedAccessories + accessory,
                equippedAccessory = accessory
            )
        )
        return true
    }

    fun selectOrUnlockHabitat(habitat: PetHabitat): Boolean {
        if (!isStoreLoaded) return false
        val cur = _state.value
        if (habitat in cur.unlockedHabitats) {
            commit(cur.copy(activeHabitat = habitat))
            return true
        }
        if (cur.coins < habitat.costCoins) return false
        commit(
            cur.copy(
                coins = cur.coins - habitat.costCoins,
                unlockedHabitats = cur.unlockedHabitats + habitat,
                activeHabitat = habitat
            )
        )
        return true
    }

    fun triggerTestMilestone() {
        if (!isStoreLoaded) return
        val cur = _state.value
        val bonus = 25
        val event = PetMilestoneEvent(
            title = "5,000 Steps Milestone!",
            subtitle = "${cur.petName} is thrilled • +$bonus Coins",
            bonusCoins = bonus,
            stepsCount = maxOf(cur.todaySteps, 5_000)
        )
        val updated = grantXpAndLevels(
            cur.copy(
                coins = cur.coins + bonus,
                mood = 100,
                lastMilestoneBanner = event.title
            ),
            xpGain = 40
        )
        commit(updated)
        _milestones.tryEmit(event)
    }

    private fun addStepsInternal(base: PetState, deltaSteps: Int) {
        val prevToday = base.todaySteps
        val nextToday = prevToday + deltaSteps
        val nextLifetime = base.lifetimeSteps + deltaSteps

        // Award +5 coins and +10 XP for every 100 steps walked
        val nextBuckets = (nextLifetime / 100L).toInt()
        val earnedBuckets = (nextBuckets - base.rewardedStepBuckets).coerceAtLeast(0)
        val stepCoins = earnedBuckets * COINS_PER_100_STEPS
        val stepXp = earnedBuckets * XP_PER_100_STEPS

        var updated = base.copy(
            todaySteps = nextToday,
            lifetimeSteps = nextLifetime,
            rewardedStepBuckets = maxOf(base.rewardedStepBuckets, nextBuckets),
            coins = base.coins + stepCoins,
            mood = (base.mood + (earnedBuckets * 2).coerceAtMost(15)).coerceAtMost(100),
            energy = (base.energy + earnedBuckets.coerceAtMost(10)).coerceAtMost(100)
        )

        // Update streak if daily goal just crossed for the first time today
        val justHitDailyGoal = prevToday < base.dailyStepGoal && nextToday >= base.dailyStepGoal
        if (justHitDailyGoal) {
            val nextStreak = base.currentStreakDays + 1
            updated = updated.copy(
                currentStreakDays = nextStreak,
                bestStreakDays = maxOf(base.bestStreakDays, nextStreak)
            )
        }

        // Evaluate daily milestones: 2,500 -> 5,000 -> dailyStepGoal -> 10,000
        val milestoneTargets = listOf(
            2_500 to 15,
            5_000 to 25,
            base.dailyStepGoal to 50,
            10_000 to 60
        ).distinctBy { it.first }.sortedBy { it.first }

        var triggeredEvent: PetMilestoneEvent? = null
        var milestoneCoins = 0
        var highestAwarded = updated.lastMilestoneAwardedToday

        for ((threshold, reward) in milestoneTargets) {
            if (nextToday >= threshold && highestAwarded < threshold) {
                highestAwarded = threshold
                milestoneCoins += reward
                val label = if (threshold == base.dailyStepGoal) {
                    "Daily Goal (${"%,d".format(threshold)} Steps)!"
                } else {
                    "${"%,d".format(threshold)} Steps Milestone!"
                }
                triggeredEvent = PetMilestoneEvent(
                    title = label,
                    subtitle = "${updated.petName} celebrated • +$milestoneCoins Coins",
                    bonusCoins = milestoneCoins,
                    stepsCount = nextToday
                )
            }
        }

        if (triggeredEvent != null) {
            updated = updated.copy(
                coins = updated.coins + milestoneCoins,
                lastMilestoneAwardedToday = highestAwarded,
                mood = 100,
                lastMilestoneBanner = triggeredEvent.title
            )
        }

        val totalXpGain = stepXp + if (triggeredEvent != null) 35 else 0
        updated = grantXpAndLevels(updated, totalXpGain)
        commit(updated)

        if (triggeredEvent != null) {
            _milestones.tryEmit(triggeredEvent)
        } else if (deltaSteps >= 12) {
            val walkStyle = listOf(
                PetIdleActivity.STROLL,
                PetIdleActivity.RIDE_BIKE,
                PetIdleActivity.UNICYCLE
            ).random()
            triggerPlayfulPulse(preferred = walkStyle, force = false)
        }
    }

    private fun grantXpAndLevels(state: PetState, xpGain: Int): PetState {
        if (xpGain <= 0) return state
        var lv = state.level
        var xp = state.xp + xpGain
        var bonusCoins = 0
        while (true) {
            val needed = 150 + (lv - 1) * 75
            if (xp >= needed) {
                xp -= needed
                lv += 1
                bonusCoins += 15
            } else {
                break
            }
        }
        return state.copy(
            level = lv,
            xp = xp,
            coins = state.coins + bonusCoins
        )
    }

    private fun applyDayRollover(state: PetState, nowEpochDay: Long): PetState {
        if (nowEpochDay <= state.todayEpochDay) return state
        val prevDayReachedGoal = state.todaySteps >= state.dailyStepGoal
        val prevRecord = DayStepRecord(
            epochDay = state.todayEpochDay,
            steps = state.todaySteps,
            goalReached = prevDayReachedGoal
        )
        val dayGap = nowEpochDay - state.todayEpochDay
        val nextHistory = (state.recentDays.filterNot { it.epochDay == state.todayEpochDay } + prevRecord)
            .sortedBy { it.epochDay }
            .takeLast(6)
        val nextStreak = if (dayGap == 1L && prevDayReachedGoal) {
            state.currentStreakDays
        } else {
            0
        }
        return state.copy(
            todaySteps = 0,
            lastMilestoneAwardedToday = 0,
            lastMilestoneBanner = null,
            todayEpochDay = nowEpochDay,
            recentDays = nextHistory,
            currentStreakDays = nextStreak,
            energy = (state.energy + 25).coerceAtMost(100)
        )
    }

    private fun applyCareTimeElapsed(state: PetState, nowMillis: Long): PetState {
        if (nowMillis <= state.lastCareUpdateMillis) return state
        val elapsedMs = nowMillis - state.lastCareUpdateMillis
        if (elapsedMs < 15 * 60_000L) return state
        val elapsedHours = elapsedMs / 3_600_000f
        val nextHunger = (state.hunger - (elapsedHours * 4.0f).roundToInt())
            .coerceIn(CARE_STAT_FLOOR, 100)
        val nextMood = (state.mood - (elapsedHours * 2.5f).roundToInt())
            .coerceIn(CARE_STAT_FLOOR, 100)
        val nextEnergy = if (state.isSleeping) {
            (state.energy + (elapsedHours * 18.0f).roundToInt()).coerceIn(CARE_STAT_FLOOR, 100)
        } else {
            (state.energy - (elapsedHours * 3.0f).roundToInt()).coerceIn(CARE_STAT_FLOOR, 100)
        }
        val extraPoops = if (elapsedHours >= 6f && state.poopCount < MAX_POOP_COUNT) {
            (elapsedHours / 6f).toInt().coerceAtMost(MAX_POOP_COUNT - state.poopCount)
        } else {
            0
        }
        return state.copy(
            hunger = nextHunger,
            mood = nextMood,
            energy = nextEnergy,
            poopCount = (state.poopCount + extraPoops).coerceIn(0, MAX_POOP_COUNT),
            lastCareUpdateMillis = nowMillis
        )
    }

    private fun mutate(transform: (PetState) -> PetState) {
        synchronized(stateLock) {
            if (!isStoreLoaded) {
                pendingMutations += { mutate(transform) }
                return
            }
        }
        val rolled = applyCareTimeElapsed(
            applyDayRollover(_state.value, epochDayProvider()),
            timeMillisProvider()
        )
        commit(transform(rolled))
    }

    private fun commit(next: PetState) {
        _state.value = next
        if (store != null && isStoreLoaded) {
            saveChannel.trySend(next)
        }
    }

    companion object {
        const val TREAT_COST_COINS = 15
        const val COINS_PER_100_STEPS = 2
        const val XP_PER_100_STEPS = 10
        const val CARE_STAT_FLOOR = 15
        const val MAX_POOP_COUNT = 3
        const val COINS_PER_POOP_CLEANED = 5
        const val COINS_PER_HEADPAT = 1
        const val HEADPAT_COIN_COOLDOWN_MS = 30_000L
    }
}
