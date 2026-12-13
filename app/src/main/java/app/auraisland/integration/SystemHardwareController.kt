package app.auraisland.integration

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import app.auraisland.AuraIslandApp
import app.auraisland.core.engine.ChargingOverlayState
import app.auraisland.core.engine.IslandStateEngine
import app.auraisland.core.model.AudioRouteOption
import app.auraisland.core.model.BluetoothDeviceKind
import app.auraisland.core.model.CardType
import app.auraisland.core.model.HapticPattern
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.QuickControlKind
import app.auraisland.core.model.RingerModeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class SystemHardwareController(
    private val context: Context,
    private val stateEngine: IslandStateEngine,
    private val scope: CoroutineScope
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private var backCameraId: String? = null
    private var maxTorchStrength: Int = 1
    private var currentTorchStrength: Int = 1
    private val lastBluetoothPopupElapsedMs = ConcurrentHashMap<String, Long>()
    private val bluetoothPopupCooldownMs = 60_000L
    private var isTorchOn: Boolean = false
    private var isRegistered: Boolean = false
    private var lastChargingState: Boolean? = null
    private var restoreAdaptiveJob: Job? = null

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId != backCameraId) return
            isTorchOn = enabled
            if (enabled) {
                stateEngine.upsertActivity(
                    IslandActivity.Flashlight(
                        isOn = true,
                        strengthLevel = currentTorchStrength,
                        maxStrengthLevel = maxTorchStrength
                    )
                )
            } else {
                stateEngine.removeActivity("flashlight_active")
            }
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            if (cameraId != backCameraId) return
            currentTorchStrength = newStrengthLevel
            if (isTorchOn) {
                stateEngine.upsertActivity(
                    IslandActivity.Flashlight(
                        isOn = true,
                        strengthLevel = newStrengthLevel,
                        maxStrengthLevel = maxTorchStrength
                    )
                )
            }
        }
    }

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED,
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_POWER_DISCONNECTED -> handleBatteryIntent(intent)

                BluetoothDevice.ACTION_ACL_CONNECTED ->
                    handleBluetoothEvent(intent, connected = true, isBatteryUpdateOnly = false)
                BluetoothDevice.ACTION_ACL_DISCONNECTED ->
                    handleBluetoothEvent(intent, connected = false, isBatteryUpdateOnly = false)
                "android.bluetooth.device.action.BATTERY_LEVEL_CHANGED" ->
                    handleBluetoothEvent(intent, connected = true, isBatteryUpdateOnly = true)
            }
        }
    }

    fun startMonitoring() {
        if (isRegistered) return
        isRegistered = true
        discoverBackCamera()
        runCatching {
            cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction("android.bluetooth.device.action.BATTERY_LEVEL_CHANGED")
        }
        ContextCompat.registerReceiver(context, systemReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        // Immediately seed live charging state from sticky battery broadcast
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let { sticky ->
            handleBatteryIntent(sticky)
        }
    }

    fun stopMonitoring() {
        if (!isRegistered) return
        isRegistered = false
        runCatching { cameraManager.unregisterTorchCallback(torchCallback) }
        runCatching { context.unregisterReceiver(systemReceiver) }
    }

    private fun discoverBackCamera() {
        runCatching {
            for (id in cameraManager.cameraIdList) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    backCameraId = id
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        maxTorchStrength = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                        currentTorchStrength = chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: 1
                    }
                    break
                }
            }
        }
    }

    fun toggleFlashlight() {
        val camId = backCameraId ?: run {
            discoverBackCamera()
            backCameraId
        } ?: return

        runCatching {
            if (isTorchOn) {
                cameraManager.setTorchMode(camId, false)
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxTorchStrength > 1) {
                    cameraManager.turnOnTorchWithStrengthLevel(camId, currentTorchStrength.coerceIn(1, maxTorchStrength))
                } else {
                    cameraManager.setTorchMode(camId, true)
                }
            }
        }
    }

    fun setFlashlightStrength(level: Int) {
        val camId = backCameraId ?: return
        val clamped = level.coerceIn(0, maxTorchStrength)
        runCatching {
            if (clamped == 0) {
                cameraManager.setTorchMode(camId, false)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && maxTorchStrength > 1) {
                currentTorchStrength = clamped
                cameraManager.turnOnTorchWithStrengthLevel(camId, clamped)
            } else {
                cameraManager.setTorchMode(camId, true)
            }
        }
    }

    fun openVolumeCard() {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        stateEngine.upsertActivity(
            IslandActivity.QuickControl(
                kind = QuickControlKind.VOLUME,
                valueFraction = cur.toFloat() / max.toFloat()
            )
        )
    }

    fun setMediaVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * max).toInt()
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        stateEngine.upsertActivity(
            IslandActivity.QuickControl(
                kind = QuickControlKind.VOLUME,
                valueFraction = clamped
            )
        )
    }

    fun isAdaptiveBrightnessEnabled(): Boolean = runCatching {
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    }.getOrDefault(true)

    fun openBrightnessCard() {
        val adaptive = isAdaptiveBrightnessEnabled()
        val raw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        val initialFraction = (raw / 255f).coerceIn(0.01f, 1f)

        stateEngine.upsertActivity(
            IslandActivity.QuickControl(
                kind = QuickControlKind.BRIGHTNESS,
                valueFraction = initialFraction,
                isAdaptiveBrightness = adaptive,
                autoDismissMillis = 5_000L
            )
        )

        // Refine with exact perceptual DisplayManager brightness via Shizuku if connected
        AuraIslandApp.instance.shizukuBridge.getDisplayBrightnessPercent { pct ->
            if (pct != null) {
                stateEngine.upsertActivity(
                    IslandActivity.QuickControl(
                        kind = QuickControlKind.BRIGHTNESS,
                        valueFraction = (pct / 100f).coerceIn(0.01f, 1f),
                        isAdaptiveBrightness = isAdaptiveBrightnessEnabled(),
                        autoDismissMillis = 5_000L
                    )
                )
            }
        }
    }

    fun setBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.01f, 1f)
        val adaptive = isAdaptiveBrightnessEnabled()
        val shouldRestoreAdaptive = adaptive || (restoreAdaptiveJob?.isActive == true)
        val percent = (clamped * 100f).toInt().coerceIn(1, 100)

        // Preferred path: Shizuku DisplayManager API keeps Adaptive Brightness active and adapts natively
        val appliedViaShizuku = AuraIslandApp.instance.shizukuBridge.setDisplayBrightnessPercent(percent)

        if (!appliedViaShizuku && Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    (clamped * 255).toInt().coerceIn(5, 255)
                )
            }
            restoreAdaptiveJob?.cancel()
            if (shouldRestoreAdaptive) {
                restoreAdaptiveJob = scope.launch {
                    delay(4_500L)
                    runCatching {
                        Settings.System.putInt(
                            context.contentResolver,
                            Settings.System.SCREEN_BRIGHTNESS_MODE,
                            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                        )
                    }
                }
            }
        }

        stateEngine.upsertActivity(
            IslandActivity.QuickControl(
                kind = QuickControlKind.BRIGHTNESS,
                valueFraction = clamped,
                isAdaptiveBrightness = if (appliedViaShizuku) adaptive else shouldRestoreAdaptive,
                autoDismissMillis = 5_000L
            )
        )
    }

    fun toggleAdaptiveBrightness() {
        val currentlyAuto = isAdaptiveBrightnessEnabled() || (restoreAdaptiveJob?.isActive == true)
        restoreAdaptiveJob?.cancel()
        val nextAdaptive = !currentlyAuto
        val mode = if (nextAdaptive) {
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        } else {
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        }

        val setViaShizuku = AuraIslandApp.instance.shizukuBridge.setAdaptiveBrightnessMode(nextAdaptive)
        if (!setViaShizuku && Settings.System.canWrite(context)) {
            runCatching {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    mode
                )
            }
        }

        val currentFraction = (stateEngine.uiState.value.primaryActivity as? IslandActivity.QuickControl)
            ?.valueFraction
            ?: (runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
            }.getOrDefault(0.5f))

        stateEngine.upsertActivity(
            IslandActivity.QuickControl(
                kind = QuickControlKind.BRIGHTNESS,
                valueFraction = currentFraction.coerceIn(0.01f, 1f),
                isAdaptiveBrightness = nextAdaptive,
                autoDismissMillis = 5_000L
            )
        )
    }

    fun cycleRingerMode() {
        val nextMode = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> {
                if (notificationManager.isNotificationPolicyAccessGranted) {
                    AudioManager.RINGER_MODE_SILENT
                } else {
                    AudioManager.RINGER_MODE_NORMAL
                }
            }
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        runCatching { audioManager.ringerMode = nextMode }
        val state = when (nextMode) {
            AudioManager.RINGER_MODE_VIBRATE -> RingerModeState.VIBRATE
            AudioManager.RINGER_MODE_SILENT -> RingerModeState.SILENT
            else -> RingerModeState.SOUND
        }
        stateEngine.upsertActivity(
            IslandActivity.QuickControl(
                kind = QuickControlKind.RINGER_MODE,
                ringerMode = state
            )
        )
    }

    fun openAudioOutputSwitcher() {
        stateEngine.upsertActivity(
            IslandActivity.QuickControl(
                kind = QuickControlKind.AUDIO_OUTPUT,
                audioRoutes = getAvailableAudioRoutes(),
                autoDismissMillis = 8_000L
            )
        )
    }

    fun getAvailableAudioRoutes(): List<AudioRouteOption> {
        val activeCommId = audioManager.communicationDevice?.id
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val routes = mutableListOf<AudioRouteOption>()

        outputs.forEach { device ->
            val kind = when (device.type) {
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> BluetoothDeviceKind.EARBUDS
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET -> BluetoothDeviceKind.HEADPHONES
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> BluetoothDeviceKind.SPEAKER
                else -> null
            } ?: return@forEach

            val name = device.productName?.toString()?.takeIf { it.isNotBlank() }
                ?: when (kind) {
                    BluetoothDeviceKind.SPEAKER -> "Phone Speaker"
                    BluetoothDeviceKind.HEADPHONES -> "Wired Headphones"
                    else -> "Bluetooth Audio"
                }

            val id = device.id.toString()
            if (routes.none { it.name == name && it.kind == kind }) {
                routes += AudioRouteOption(
                    id = id,
                    name = name,
                    kind = kind,
                    isActive = activeCommId == device.id ||
                        (activeCommId == null && kind == BluetoothDeviceKind.EARBUDS)
                )
            }
        }

        if (routes.none { it.kind == BluetoothDeviceKind.SPEAKER }) {
            routes += AudioRouteOption(
                id = "builtin_speaker",
                name = "Phone Speaker",
                kind = BluetoothDeviceKind.SPEAKER,
                isActive = routes.none { it.isActive }
            )
        }
        return routes
    }

    fun selectAudioRoute(routeId: String) {
        val numericId = routeId.toIntOrNull()
        val match = audioManager.availableCommunicationDevices.firstOrNull { it.id == numericId }
        if (match != null) {
            runCatching { audioManager.setCommunicationDevice(match) }
        } else if (routeId == "builtin_speaker") {
            runCatching { audioManager.clearCommunicationDevice() }
        }
        openAudioOutputSwitcher()
    }

    fun openSystemMediaOutputSwitcher() {
        val pm = context.packageManager
        val volumeIntent = Intent(Settings.Panel.ACTION_VOLUME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val soundIntent = Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val btIntent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val target = when {
            volumeIntent.resolveActivity(pm) != null -> volumeIntent
            soundIntent.resolveActivity(pm) != null -> soundIntent
            else -> btIntent
        }
        runCatching { context.startActivity(target) }
        stateEngine.collapse()
    }

    fun performHaptic(pattern: HapticPattern) {
        if (pattern == HapticPattern.OFF) return
        val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        if (!vibrator.hasVibrator()) return

        val effect = when (pattern) {
            HapticPattern.EXPRESSIVE_SPRING -> VibrationEffect.createWaveform(
                longArrayOf(0, 14, 34, 22),
                intArrayOf(0, 140, 0, 210),
                -1
            )
            HapticPattern.CRISP_TICK -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            HapticPattern.SOFT_THUD -> VibrationEffect.createOneShot(26, 95)
            HapticPattern.DOUBLE_PULSE -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
            HapticPattern.OFF -> return
        }
        runCatching { vibrator.vibrate(effect) }
    }

    fun syncRealBatteryState() {
        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        if (batteryIntent != null) {
            handleBatteryIntent(batteryIntent)
        } else {
            stateEngine.updateChargingState(ChargingOverlayState(isCharging = false))
        }
    }

    private fun handleBatteryIntent(intent: Intent) {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = when (intent.action) {
            Intent.ACTION_POWER_DISCONNECTED -> false
            Intent.ACTION_POWER_CONNECTED -> true
            else -> status == BatteryManager.BATTERY_STATUS_CHARGING ||
                (status == BatteryManager.BATTERY_STATUS_FULL && plugged != 0) ||
                plugged != 0
        }
        val isActivelyCharging = status == BatteryManager.BATTERY_STATUS_CHARGING
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val percent = if (level >= 0) {
            (level * 100 / scale).coerceIn(0, 100)
        } else {
            stateEngine.uiState.value.chargingState.batteryPercent
        }
        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)
        val tempC = if (tempTenths > 0) tempTenths / 10f else null
        val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val remainingMs = if (isActivelyCharging) {
            runCatching { batteryManager?.computeChargeTimeRemaining() }
                .getOrNull()
                ?.takeIf { it > 0L }
        } else {
            null
        }
        // Treat as "done charging" whenever Android reports FULL (100%) OR plugged-in NOT_CHARGING
        // (e.g., Pixel's 80% charge optimization limit / adaptive charging hold).
        val isFullOrDone = when {
            !isCharging -> false
            intent.action == Intent.ACTION_POWER_CONNECTED -> false
            else -> status == BatteryManager.BATTERY_STATUS_FULL ||
                (status == BatteryManager.BATTERY_STATUS_NOT_CHARGING && plugged != 0)
        }
        val isWireless = plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS
        val isFast = plugged == BatteryManager.BATTERY_PLUGGED_AC

        // Always update the continuous perimeter charging ring & liquid charging card
        stateEngine.updateChargingState(
            ChargingOverlayState(
                isCharging = isCharging,
                batteryPercent = percent,
                isFastCharging = isFast,
                isWireless = isWireless,
                temperatureC = tempC,
                chargeTimeRemainingMillis = remainingMs,
                isFullOrDone = isFullOrDone
            )
        )

        val stateChanged = lastChargingState != null && lastChargingState != isCharging
        val isExplicitPlug = intent.action == Intent.ACTION_POWER_CONNECTED
        lastChargingState = isCharging

        if (isExplicitPlug || (stateChanged && isCharging)) {
            stateEngine.upsertActivity(
                IslandActivity.Charging(
                    batteryPercent = percent,
                    isCharging = true,
                    isFastCharging = isFast,
                    isWireless = isWireless,
                    temperatureC = tempC
                )
            )
        } else if (intent.action == Intent.ACTION_POWER_DISCONNECTED) {
            stateEngine.removeActivity("charging_status")
        }
    }

    @SuppressLint("MissingPermission")
    private fun handleBluetoothEvent(
        intent: Intent,
        connected: Boolean,
        isBatteryUpdateOnly: Boolean
    ) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val device: BluetoothDevice = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        } ?: return

        val address = device.address ?: return
        val id = "bt_$address"
        if (!connected) {
            lastBluetoothPopupElapsedMs.remove(address)
            if (stateEngine.getActivity(id) != null) {
                stateEngine.removeActivity(id)
            }
            return
        }

        if (CardType.BLUETOOTH !in stateEngine.uiState.value.settings.enabledCardTypes) {
            return
        }

        val batteryFromIntent = intent.getIntExtra("android.bluetooth.device.extra.BATTERY_LEVEL", -1)
        val battery = if (batteryFromIntent in 0..100) {
            batteryFromIntent
        } else {
            readBluetoothBatteryReflection(device)
        }

        if (isBatteryUpdateOnly) {
            val existing = stateEngine.getActivity(id) as? IslandActivity.Bluetooth ?: return
            if (battery != null && battery != existing.batteryPercent) {
                stateEngine.upsertActivity(existing.copy(batteryPercent = battery))
            }
            return
        }

        val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "Bluetooth Device" }
        val routes = getAvailableAudioRoutes()
        val isAudioMajor = runCatching {
            device.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.AUDIO_VIDEO
        }.getOrDefault(false)
        val isConnectedAudioRoute = routes.any { route ->
            route.kind != BluetoothDeviceKind.SPEAKER &&
                route.name.equals(name, ignoreCase = true)
        }
        if (!isAudioMajor && !isConnectedAudioRoute) {
            return
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        val previousPopupElapsed = lastBluetoothPopupElapsedMs[address]
        if (previousPopupElapsed != null && (nowElapsed - previousPopupElapsed) < bluetoothPopupCooldownMs) {
            return
        }
        lastBluetoothPopupElapsedMs[address] = nowElapsed

        val kind = when {
            "buds" in name.lowercase() || "pods" in name.lowercase() -> BluetoothDeviceKind.EARBUDS
            "watch" in name.lowercase() -> BluetoothDeviceKind.WATCH
            "speaker" in name.lowercase() || "jbl" in name.lowercase() -> BluetoothDeviceKind.SPEAKER
            "car" in name.lowercase() -> BluetoothDeviceKind.CAR
            else -> BluetoothDeviceKind.HEADPHONES
        }

        stateEngine.upsertActivity(
            IslandActivity.Bluetooth(
                id = id,
                deviceName = name,
                deviceAddress = address,
                batteryPercent = battery,
                deviceKind = kind,
                isConnected = true,
                availableRoutes = routes
            )
        )
    }

    private fun readBluetoothBatteryReflection(device: BluetoothDevice): Int? = runCatching {
        val method = device.javaClass.getMethod("getBatteryLevel")
        val value = method.invoke(device) as? Int ?: -1
        value.takeIf { it in 0..100 }
    }.getOrNull()
}
