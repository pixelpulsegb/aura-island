package app.auraisland

import android.app.Application
import app.auraisland.core.data.SettingsRepository
import app.auraisland.core.engine.IslandActionBus
import app.auraisland.core.engine.IslandStateEngine
import app.auraisland.core.model.IslandActivity
import app.auraisland.integration.ShizukuBridge
import app.auraisland.integration.SystemHardwareController
import app.auraisland.pet.HealthConnectStepSync
import app.auraisland.pet.PetEngine
import app.auraisland.pet.PetIdleActivity
import app.auraisland.pet.PetRepository
import app.auraisland.pet.StepCounterManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class AuraIslandApp : Application() {

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var stateEngine: IslandStateEngine
        private set

    lateinit var actionBus: IslandActionBus
        private set

    lateinit var hardwareController: SystemHardwareController
        private set

    lateinit var shizukuBridge: ShizukuBridge
        private set

    lateinit var petRepository: PetRepository
        private set

    lateinit var petEngine: PetEngine
        private set

    lateinit var stepCounterManager: StepCounterManager
        private set

    lateinit var healthConnectStepSync: HealthConnectStepSync
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        settingsRepository = SettingsRepository(this)
        stateEngine = IslandStateEngine(appScope)
        actionBus = IslandActionBus()
        hardwareController = SystemHardwareController(
            context = this,
            stateEngine = stateEngine,
            scope = appScope
        )
        shizukuBridge = ShizukuBridge(
            context = this,
            scope = appScope
        ).also { it.init() }
        petRepository = PetRepository(this)
        petEngine = PetEngine(
            scope = appScope,
            store = petRepository
        )
        stepCounterManager = StepCounterManager(
            context = this,
            petEngine = petEngine
        )
        healthConnectStepSync = HealthConnectStepSync(
            context = this,
            petEngine = petEngine
        )

        // Start hardware monitoring immediately so the in-app preview also reflects live charging ring
        hardwareController.startMonitoring()
        stepCounterManager.startOrRefresh()
        healthConnectStepSync.syncIfPermitted()

        // Sync pet companion enablement with IslandStateEngine
        appScope.launch {
            petEngine.state
                .map { it.enabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    stateEngine.setPetCompanionActive(enabled)
                    if (enabled) {
                        stepCounterManager.startOrRefresh()
                        healthConnectStepSync.syncIfPermitted()
                    }
                }
        }

        // Trigger a playful pet animation when the charger is plugged in
        appScope.launch {
            var wasCharging: Boolean? = null
            stateEngine.uiState
                .map { it.chargingState.isCharging }
                .distinctUntilChanged()
                .collect { chargingNow ->
                    if (wasCharging == false && chargingNow && petEngine.state.value.enabled) {
                        petEngine.triggerPlayfulPulse(preferred = PetIdleActivity.JUGGLE, force = true)
                    }
                    wasCharging = chargingNow
                }
        }

        // Surface celebratory golden step milestone popups on the Dynamic Island
        appScope.launch {
            petEngine.milestones.collect { event ->
                val pState = petEngine.state.value
                if (!pState.enabled) return@collect
                stateEngine.upsertActivity(
                    IslandActivity.Pet(
                        id = IslandActivity.Pet.PET_MILESTONE_ID,
                        petName = pState.petName,
                        speciesId = pState.activeSpecies.id,
                        isMilestone = true,
                        milestoneTitle = event.title,
                        milestoneSubtitle = event.subtitle,
                        bonusCoins = event.bonusCoins,
                        accentColorArgb = 0xFFFACC15,
                        autoDismissMillis = 6_500L
                    )
                )
            }
        }

        appScope.launch {
            var lastSuppressHeadsUp: Boolean? = null
            var lastHideStatusIcons: Boolean? = null
            settingsRepository.settingsFlow.collect { settings ->
                stateEngine.updateSettings(settings)
                val shouldSuppress = settings.islandEnabled && settings.shizukuSuppressHeadsUp
                val shouldHideIcons = settings.islandEnabled && settings.shizukuHideStatusBarNotifIcons
                if (lastSuppressHeadsUp != null && lastSuppressHeadsUp != shouldSuppress) {
                    shizukuBridge.setHeadsUpSuppressed(shouldSuppress)
                }
                if (lastHideStatusIcons != null && lastHideStatusIcons != shouldHideIcons) {
                    shizukuBridge.setStatusBarNotifIconsHidden(shouldHideIcons)
                }
                lastSuppressHeadsUp = shouldSuppress
                lastHideStatusIcons = shouldHideIcons
            }
        }

        // Re-apply Shizuku toggles ONCE when UserService transitions to bound on cold boot
        appScope.launch {
            shizukuBridge.status
                .map { it.isServiceBound }
                .distinctUntilChanged()
                .collect { bound ->
                    if (bound) {
                        val s = stateEngine.uiState.value.settings
                        if (s.islandEnabled && s.shizukuSuppressHeadsUp) {
                            shizukuBridge.setHeadsUpSuppressed(true, silent = true)
                        }
                        if (s.islandEnabled && s.shizukuHideStatusBarNotifIcons) {
                            shizukuBridge.setStatusBarNotifIconsHidden(true, silent = true)
                        }
                    }
                }
        }
    }

    companion object {
        @Volatile
        lateinit var instance: AuraIslandApp
            private set
    }
}
