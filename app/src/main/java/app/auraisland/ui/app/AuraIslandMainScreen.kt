package app.auraisland.ui.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.auraisland.AuraIslandApp
import app.auraisland.core.model.DisplayViewMode
import app.auraisland.core.model.IslandSettings
import app.auraisland.pet.PetStudioScreen
import app.auraisland.ui.overlay.IslandOverlayRoot
import app.auraisland.ui.overlay.OverlayLayerMode
import kotlinx.coroutines.launch

private data class NavTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    NavTab("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab("Look", Icons.Rounded.Palette, Icons.Outlined.Palette),
    NavTab("Cards", Icons.Rounded.Layers, Icons.Outlined.Layers),
    NavTab("Pets", Icons.Rounded.Pets, Icons.Outlined.Pets)
)

@Composable
fun AuraIslandMainScreen(
    app: AuraIslandApp,
    permissionStatus: PermissionStatus,
    requestedTabIndex: Int = 0,
    requestedTabSeq: Int = 0,
    onRequestRuntimePermissions: () -> Unit,
    onRequestActivityPermission: () -> Unit = {},
    onRequestHealthConnectPermission: () -> Unit = {},
    onRefreshPermissions: () -> Unit,
    onAutoDetectCutout: (DisplayViewMode) -> Unit
) {
    val uiState by app.stateEngine.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val useNavigationRail = LocalConfiguration.current.screenWidthDp >= 600
    var selectedTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(requestedTabSeq) {
        if (requestedTabSeq > 0) {
            selectedTab = requestedTabIndex.coerceIn(0, mainTabs.lastIndex)
        }
    }
    var cutoutGuideEnabled by remember { mutableStateOf(true) }
    val cutoutCalibrationActive = selectedTab == 1 && cutoutGuideEnabled

    LaunchedEffect(cutoutCalibrationActive) {
        app.stateEngine.updateContext {
            it.copy(cutoutCalibrationGuideActive = cutoutCalibrationActive)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            app.stateEngine.updateContext { it.copy(cutoutCalibrationGuideActive = false) }
        }
    }

    BackHandler(enabled = selectedTab != 0) { selectedTab = 0 }

    val updateSettings: ((IslandSettings) -> IslandSettings) -> Unit = { transform ->
        scope.launch { app.settingsRepository.update(transform) }
    }

    val showMessage: (String) -> Unit = { message ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (useNavigationRail) {
            NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                mainTabs.forEachIndexed { index, tab ->
                    val isSelected = selectedTab == index
                    NavigationRailItem(
                        selected = isSelected,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title
                            )
                        },
                        label = { Text(tab.title, fontWeight = FontWeight.SemiBold) }
                    )
                }
            }
            VerticalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )
        }

        Scaffold(
            modifier = Modifier.weight(1f),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = when {
                useNavigationRail && cutoutCalibrationActive -> WindowInsets.systemBars.only(
                    WindowInsetsSides.Bottom + WindowInsetsSides.End
                )
                useNavigationRail -> WindowInsets.systemBars.only(
                    WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.End
                )
                cutoutCalibrationActive -> WindowInsets.systemBars.only(
                    WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal
                )
                else -> ScaffoldDefaults.contentWindowInsets
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            mainTabs.forEachIndexed { index, tab ->
                                val isSelected = selectedTab == index
                                NavigationBarItem(
                                    selected = isSelected,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = { Text(tab.title, fontWeight = FontWeight.SemiBold) }
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .then(if (useNavigationRail) Modifier.widthIn(max = 840.dp) else Modifier)
                        .fillMaxSize()
                ) {
                    if (cutoutCalibrationActive) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF1F5F9))
                                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                                .heightIn(min = 42.dp)
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Text(
                                text = "Light Calibration Guide • Cyan ring frames your real camera cutout",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }

                    // Persistent Interactive Live Island Preview Stage at the top of the companion app
                    LiveIslandPreviewHeader(
                        app = app,
                        suppressedReason = uiState.suppressedReason
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (selectedTab) {
                            0 -> HomeDashboardTab(
                                app = app,
                                settings = settings,
                                permissionStatus = permissionStatus,
                                onUpdateSettings = updateSettings,
                                onRequestRuntimePermissions = onRequestRuntimePermissions,
                                onRequestActivityPermission = onRequestActivityPermission,
                                onRequestHealthConnectPermission = onRequestHealthConnectPermission,
                                onOpenPetStudio = { selectedTab = 3 },
                                onRefreshPermissions = onRefreshPermissions,
                                onShowMessage = showMessage
                            )
                            1 -> CutoutTunerTab(
                                settings = settings,
                                activeViewMode = uiState.activeViewMode,
                                isFoldableDevice = uiState.isFoldableDevice,
                                detectedCutoutSummary = uiState.detectedCutoutSummary,
                                app = app,
                                cutoutGuideEnabled = cutoutGuideEnabled,
                                onToggleCutoutGuide = { cutoutGuideEnabled = it },
                                onUpdateSettings = updateSettings,
                                onAutoDetectCutout = onAutoDetectCutout,
                                onShowMessage = showMessage
                            )
                            2 -> CardsHubTab(
                                app = app,
                                settings = settings,
                                onUpdateSettings = updateSettings,
                                onShowMessage = showMessage
                            )
                            3 -> PetStudioScreen(
                                app = app,
                                activityRecognitionGranted = permissionStatus.activityRecognitionGranted,
                                healthConnectGranted = permissionStatus.healthConnectStepsGranted,
                                onRequestActivityPermission = onRequestActivityPermission,
                                onRequestHealthConnectPermission = onRequestHealthConnectPermission,
                                onBack = { selectedTab = 0 },
                                showBackButton = false
                            )
                        }
                    }
                }
                IslandOverlayRoot(
                    stateEngine = app.stateEngine,
                    actionBus = app.actionBus,
                    petEngine = app.petEngine,
                    isPreviewMode = true,
                    layerMode = OverlayLayerMode.CARDS_ONLY
                )
            }
        }
    }
}

@Composable
private fun LiveIslandPreviewHeader(
    app: AuraIslandApp,
    suppressedReason: String?
) {
    val previewShape = RoundedCornerShape(28.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = previewShape,
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(previewShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.48f),
                    shape = previewShape
                )
                .padding(bottom = 12.dp)
        ) {
            // Subtle simulated phone status bar flanks so users immediately judge pill clearance
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "9:41",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.90f)
                )
                Text(
                    text = "5G  84%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.90f)
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IslandOverlayRoot(
                    stateEngine = app.stateEngine,
                    actionBus = app.actionBus,
                    petEngine = app.petEngine,
                    isPreviewMode = true,
                    layerMode = OverlayLayerMode.PILL_ONLY
                )
                Text(
                    text = suppressedReason ?: "Live Preview • Tap, long-press, or swipe pill",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.92f)
                )
            }
        }
    }
}
