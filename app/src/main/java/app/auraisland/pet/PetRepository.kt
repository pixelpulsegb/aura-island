package app.auraisland.pet

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.petDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aura_island_pet_state"
)

interface PetStore {
    val stateFlow: Flow<PetState>
    suspend fun save(state: PetState)
}

class PetRepository(private val context: Context) : PetStore {

    private object Keys {
        val ENABLED = booleanPreferencesKey("pet_enabled")
        val PLACEMENT_MODE = stringPreferencesKey("pet_placement_mode")
        val VISUAL_STYLE = stringPreferencesKey("pet_visual_style")
        val ACTIVE_SPECIES = stringPreferencesKey("pet_active_species")
        val UNLOCKED_SPECIES = stringSetPreferencesKey("pet_unlocked_species")
        val EQUIPPED_ACCESSORY = stringPreferencesKey("pet_equipped_accessory")
        val UNLOCKED_ACCESSORIES = stringSetPreferencesKey("pet_unlocked_accessories")
        val ACTIVE_HABITAT = stringPreferencesKey("pet_active_habitat")
        val UNLOCKED_HABITATS = stringSetPreferencesKey("pet_unlocked_habitats")
        val PET_NAME = stringPreferencesKey("pet_name")
        val COINS = intPreferencesKey("pet_coins")
        val XP = intPreferencesKey("pet_xp")
        val LEVEL = intPreferencesKey("pet_level")
        val MOOD = intPreferencesKey("pet_mood")
        val ENERGY = intPreferencesKey("pet_energy")
        val HUNGER = intPreferencesKey("pet_hunger")
        val IS_SLEEPING = booleanPreferencesKey("pet_is_sleeping")
        val POOP_COUNT = intPreferencesKey("pet_poop_count")
        val MEALS_SINCE_POOP = intPreferencesKey("pet_meals_since_poop")
        val LAST_CARE_UPDATE_MS = longPreferencesKey("pet_last_care_update_ms")
        val TODAY_STEPS = intPreferencesKey("pet_today_steps")
        val LIFETIME_STEPS = longPreferencesKey("pet_lifetime_steps")
        val REWARDED_BUCKETS = intPreferencesKey("pet_rewarded_buckets")
        val DAILY_STEP_GOAL = intPreferencesKey("pet_daily_goal")
        val CURRENT_STREAK = intPreferencesKey("pet_current_streak")
        val BEST_STREAK = intPreferencesKey("pet_best_streak")
        val RECENT_DAYS = stringPreferencesKey("pet_recent_days")
        val LAST_MILESTONE = intPreferencesKey("pet_last_milestone")
        val TODAY_EPOCH_DAY = longPreferencesKey("pet_today_epoch_day")
        val JUMP_HIGH_SCORE = intPreferencesKey("pet_jump_high_score")
        val CATCH_HIGH_SCORE = intPreferencesKey("pet_catch_high_score")
        val STARS_HIGH_SCORE = intPreferencesKey("pet_stars_high_score")
        val LAST_SENSOR_STEPS = floatPreferencesKey("pet_last_sensor_steps")
    }

    override val stateFlow: Flow<PetState> = context.petDataStore.data.map { prefs ->
        decode(prefs)
    }

    override suspend fun save(state: PetState) {
        context.petDataStore.edit { prefs ->
            prefs[Keys.ENABLED] = state.enabled
            prefs[Keys.PLACEMENT_MODE] = state.placementMode.name
            prefs[Keys.VISUAL_STYLE] = state.visualStyle.id
            prefs[Keys.ACTIVE_SPECIES] = state.activeSpecies.id
            prefs[Keys.UNLOCKED_SPECIES] = state.unlockedSpecies.map { it.id }.toSet()
            prefs[Keys.EQUIPPED_ACCESSORY] = state.equippedAccessory.id
            prefs[Keys.UNLOCKED_ACCESSORIES] = state.unlockedAccessories.map { it.id }.toSet()
            prefs[Keys.ACTIVE_HABITAT] = state.activeHabitat.id
            prefs[Keys.UNLOCKED_HABITATS] = state.unlockedHabitats.map { it.id }.toSet()
            prefs[Keys.PET_NAME] = state.petName
            prefs[Keys.COINS] = state.coins
            prefs[Keys.XP] = state.xp
            prefs[Keys.LEVEL] = state.level
            prefs[Keys.MOOD] = state.mood
            prefs[Keys.ENERGY] = state.energy
            prefs[Keys.HUNGER] = state.hunger
            prefs[Keys.IS_SLEEPING] = state.isSleeping
            prefs[Keys.POOP_COUNT] = state.poopCount
            prefs[Keys.MEALS_SINCE_POOP] = state.mealsSinceLastPoop
            prefs[Keys.LAST_CARE_UPDATE_MS] = state.lastCareUpdateMillis
            prefs[Keys.TODAY_STEPS] = state.todaySteps
            prefs[Keys.LIFETIME_STEPS] = state.lifetimeSteps
            prefs[Keys.REWARDED_BUCKETS] = state.rewardedStepBuckets
            prefs[Keys.DAILY_STEP_GOAL] = state.dailyStepGoal
            prefs[Keys.CURRENT_STREAK] = state.currentStreakDays
            prefs[Keys.BEST_STREAK] = state.bestStreakDays
            prefs[Keys.RECENT_DAYS] = encodeDays(state.recentDays)
            prefs[Keys.LAST_MILESTONE] = state.lastMilestoneAwardedToday
            prefs[Keys.TODAY_EPOCH_DAY] = state.todayEpochDay
            prefs[Keys.JUMP_HIGH_SCORE] = state.jumpHighScore
            prefs[Keys.CATCH_HIGH_SCORE] = state.catchHighScore
            prefs[Keys.STARS_HIGH_SCORE] = state.starsHighScore
            prefs[Keys.LAST_SENSOR_STEPS] = state.lastSensorTotalSteps
        }
    }

    private fun decode(prefs: Preferences): PetState {
        val default = PetState()
        val activeSpecies = PetSpecies.fromId(prefs[Keys.ACTIVE_SPECIES])
        val freeSpecies = PetSpecies.entries.filter { it.unlockCostCoins == 0 }.toSet()
        val unlockedSpecies = prefs[Keys.UNLOCKED_SPECIES]
            ?.map { PetSpecies.fromId(it) }
            ?.toSet()
            ?.plus(freeSpecies)
            ?: default.unlockedSpecies
        val equippedAcc = PetAccessory.fromId(prefs[Keys.EQUIPPED_ACCESSORY])
        val unlockedAcc = prefs[Keys.UNLOCKED_ACCESSORIES]
            ?.map { PetAccessory.fromId(it) }
            ?.toSet()
            ?.plus(PetAccessory.NONE)
            ?: default.unlockedAccessories
        val activeHabitat = PetHabitat.fromId(prefs[Keys.ACTIVE_HABITAT])
        val unlockedHabitats = prefs[Keys.UNLOCKED_HABITATS]
            ?.map { PetHabitat.fromId(it) }
            ?.toSet()
            ?.plus(PetHabitat.COZY_BEDROOM)
            ?: default.unlockedHabitats
        val placement = prefs[Keys.PLACEMENT_MODE]
            ?.let { runCatching { PetPlacementMode.valueOf(it) }.getOrNull() }
            ?: default.placementMode
        val visualStyle = PetVisualStyle.fromId(prefs[Keys.VISUAL_STYLE])

        return PetState(
            enabled = prefs[Keys.ENABLED] ?: default.enabled,
            placementMode = placement,
            visualStyle = visualStyle,
            activeSpecies = activeSpecies,
            unlockedSpecies = unlockedSpecies,
            equippedAccessory = equippedAcc,
            unlockedAccessories = unlockedAcc,
            activeHabitat = activeHabitat,
            unlockedHabitats = unlockedHabitats,
            petName = prefs[Keys.PET_NAME]?.takeIf { it.isNotBlank() } ?: activeSpecies.defaultName,
            coins = prefs[Keys.COINS] ?: default.coins,
            xp = prefs[Keys.XP] ?: default.xp,
            level = (prefs[Keys.LEVEL] ?: default.level).coerceAtLeast(1),
            mood = (prefs[Keys.MOOD] ?: default.mood).coerceIn(15, 100),
            energy = (prefs[Keys.ENERGY] ?: default.energy).coerceIn(15, 100),
            hunger = (prefs[Keys.HUNGER] ?: default.hunger).coerceIn(15, 100),
            isSleeping = prefs[Keys.IS_SLEEPING] ?: default.isSleeping,
            poopCount = (prefs[Keys.POOP_COUNT] ?: default.poopCount).coerceIn(0, 3),
            mealsSinceLastPoop = (prefs[Keys.MEALS_SINCE_POOP] ?: default.mealsSinceLastPoop).coerceIn(0, 10),
            lastCareUpdateMillis = prefs[Keys.LAST_CARE_UPDATE_MS] ?: default.lastCareUpdateMillis,
            todaySteps = (prefs[Keys.TODAY_STEPS] ?: default.todaySteps).coerceAtLeast(0),
            lifetimeSteps = (prefs[Keys.LIFETIME_STEPS] ?: default.lifetimeSteps).coerceAtLeast(0L),
            rewardedStepBuckets = (prefs[Keys.REWARDED_BUCKETS] ?: default.rewardedStepBuckets).coerceAtLeast(0),
            dailyStepGoal = (prefs[Keys.DAILY_STEP_GOAL] ?: default.dailyStepGoal).coerceIn(1000, 30000),
            currentStreakDays = (prefs[Keys.CURRENT_STREAK] ?: default.currentStreakDays).coerceAtLeast(0),
            bestStreakDays = (prefs[Keys.BEST_STREAK] ?: default.bestStreakDays).coerceAtLeast(0),
            recentDays = decodeDays(prefs[Keys.RECENT_DAYS]),
            lastMilestoneAwardedToday = prefs[Keys.LAST_MILESTONE] ?: default.lastMilestoneAwardedToday,
            todayEpochDay = prefs[Keys.TODAY_EPOCH_DAY] ?: LocalDate.now().toEpochDay(),
            jumpHighScore = (prefs[Keys.JUMP_HIGH_SCORE] ?: default.jumpHighScore).coerceAtLeast(0),
            catchHighScore = (prefs[Keys.CATCH_HIGH_SCORE] ?: default.catchHighScore).coerceAtLeast(0),
            starsHighScore = (prefs[Keys.STARS_HIGH_SCORE] ?: default.starsHighScore).coerceAtLeast(0),
            lastSensorTotalSteps = prefs[Keys.LAST_SENSOR_STEPS] ?: default.lastSensorTotalSteps
        )
    }

    private fun encodeDays(days: List<DayStepRecord>): String =
        days.takeLast(7).joinToString("|") {
            "${it.epochDay},${it.steps},${if (it.goalReached) 1 else 0}"
        }

    private fun decodeDays(raw: String?): List<DayStepRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("|").mapNotNull { entry ->
            val p = entry.split(",")
            if (p.size == 3) {
                val day = p[0].toLongOrNull() ?: return@mapNotNull null
                val steps = p[1].toIntOrNull() ?: return@mapNotNull null
                DayStepRecord(epochDay = day, steps = steps, goalReached = p[2] == "1")
            } else {
                null
            }
        }
    }
}
