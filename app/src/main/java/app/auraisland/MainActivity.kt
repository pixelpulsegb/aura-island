package app.auraisland

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets as ComposeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import app.auraisland.core.engine.DisplayCutoutDetector
import app.auraisland.core.model.AppThemeMode
import app.auraisland.core.model.DisplayViewMode
import app.auraisland.ui.app.AuraIslandMainScreen
import app.auraisland.ui.app.PermissionHelper
import app.auraisland.ui.app.PermissionStatus
import app.auraisland.ui.theme.AuraIslandTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var permissionStatus by mutableStateOf(
        PermissionStatus(
            accessibilityEnabled = false,
            notificationAccessEnabled = false,
            bluetoothConnectGranted = false,
            postNotificationsGranted = false,
            writeSettingsGranted = false,
            dndPolicyGranted = false
        )
    )

    private val runtimePermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permissionStatus = PermissionHelper.checkAll(this)
        (application as AuraIslandApp).stepCounterManager.startOrRefresh()
    }

    private val activityRecognitionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        permissionStatus = PermissionHelper.checkAll(this)
        (application as AuraIslandApp).stepCounterManager.startOrRefresh()
    }

    private val healthConnectPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionStatus = PermissionHelper.checkAll(this)
        val app = application as AuraIslandApp
        if (granted) {
            app.healthConnectStepSync.syncIfPermitted()
        } else {
            // On Android 14+, Health Connect permissions are managed in the Health Connect system sheet
            app.healthConnectStepSync.openPermissionsScreen()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        permissionStatus = PermissionHelper.checkAll(this)

        val app = application as AuraIslandApp
        val isFoldable = packageManager.hasSystemFeature(PackageManager.FEATURE_SENSOR_HINGE_ANGLE)
        app.stateEngine.updateContext { it.copy(isFoldableDevice = isFoldable) }

        window.decorView.post {
            lifecycleScope.launch {
                val current = app.settingsRepository.settingsFlow.first()
                val detected = detectCurrentCutoutSummary()
                if (detected != null) {
                    app.stateEngine.updateContext { it.copy(detectedCutoutSummary = detected.summary) }
                }
                if (!current.hasAutoDetectedCutout) {
                    autoDetectDisplayCutout(app, DisplayViewMode.PORTRAIT)
                }
            }
        }

        setContent {
            val uiState by app.stateEngine.uiState.collectAsStateWithLifecycle()
            val darkTheme = when (uiState.settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            val calibrationGuide = uiState.cutoutCalibrationGuideActive
            DisposableEffect(darkTheme, calibrationGuide) {
                val statusBarStyle = if (calibrationGuide) {
                    SystemBarStyle.light(
                        Color.argb(0xFF, 0xEA, 0xEE, 0xF5),
                        Color.argb(0xFF, 0xEA, 0xEE, 0xF5)
                    )
                } else {
                    SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { darkTheme }
                }
                enableEdgeToEdge(
                    statusBarStyle = statusBarStyle,
                    navigationBarStyle = SystemBarStyle.auto(
                        Color.argb(0xe6, 0xFF, 0xFF, 0xFF),
                        Color.argb(0x80, 0x1b, 0x1b, 0x1b)
                    ) { darkTheme }
                )
                onDispose {}
            }
            AuraIslandTheme(
                darkTheme = darkTheme,
                pureBlackDark = uiState.settings.pureBlackDarkTheme
            ) {
                LaunchedEffect(Unit) {
                    app.shizukuBridge.refreshStatus()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AuraIslandMainScreen(
                        app = app,
                        permissionStatus = permissionStatus,
                        onRequestRuntimePermissions = { requestNeededRuntimePermissions() },
                        onRequestActivityPermission = {
                            activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        },
                        onRequestHealthConnectPermission = {
                            if (app.healthConnectStepSync.isPermissionGranted()) {
                                app.healthConnectStepSync.syncIfPermitted()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                healthConnectPermissionLauncher.launch("android.permission.health.READ_STEPS")
                            }
                        },
                        onRefreshPermissions = {
                            permissionStatus = PermissionHelper.checkAll(this@MainActivity)
                            app.stepCounterManager.startOrRefresh()
                            app.healthConnectStepSync.syncIfPermitted()
                        },
                        onAutoDetectCutout = { mode -> autoDetectDisplayCutout(app, mode) }
                    )
                    if (calibrationGuide) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .windowInsetsTopHeight(ComposeWindowInsets.statusBars)
                                .background(ComposeColor(0xFFEAEEF5))
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        permissionStatus = PermissionHelper.checkAll(this)
        val app = application as AuraIslandApp
        app.shizukuBridge.refreshStatus()
        app.stepCounterManager.startOrRefresh()
        app.healthConnectStepSync.syncIfPermitted()
    }

    override fun onPause() {
        (application as AuraIslandApp).stateEngine.updateContext {
            it.copy(cutoutCalibrationGuideActive = false)
        }
        super.onPause()
    }

    private fun requestNeededRuntimePermissions() {
        val perms = mutableListOf(Manifest.permission.BLUETOOTH_CONNECT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms += Manifest.permission.POST_NOTIFICATIONS
        }
        runtimePermissionsLauncher.launch(perms.toTypedArray())
    }

    private fun detectCurrentCutoutSummary() = runCatching {
        val insets = window.decorView.rootWindowInsets ?: return@runCatching null
        val statusBarTop = insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top
        val metricsBounds = windowManager.currentWindowMetrics.bounds
        DisplayCutoutDetector.detectFromWindowInsets(
            cutout = insets.displayCutout,
            statusBarTopPx = statusBarTop,
            screenWidthPx = metricsBounds.width().takeIf { it > 0 } ?: resources.displayMetrics.widthPixels,
            screenHeightPx = metricsBounds.height().takeIf { it > 0 } ?: resources.displayMetrics.heightPixels,
            density = resources.displayMetrics.density
        )
    }.getOrNull()

    private fun autoDetectDisplayCutout(app: AuraIslandApp, targetMode: DisplayViewMode) {
        val detected = detectCurrentCutoutSummary() ?: return
        app.stateEngine.updateContext { it.copy(detectedCutoutSummary = detected.summary) }

        lifecycleScope.launch {
            app.settingsRepository.update { s ->
                s.withUpdatedProfile(targetMode) { p ->
                    p.copy(
                        offsetXDp = detected.offsetXDp,
                        offsetYDp = detected.offsetYDp,
                        baseWidthDp = detected.widthDp,
                        baseHeightDp = detected.heightDp,
                        cornerRadiusDp = detected.cornerRadiusDp
                    )
                }.copy(hasAutoDetectedCutout = true)
            }
        }
    }
}
