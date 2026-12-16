package app.auraisland.ui.app

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.auraisland.AuraIslandApp
import app.auraisland.core.engine.ChargingOverlayState
import app.auraisland.core.model.AppThemeMode
import app.auraisland.core.model.AudioRouteOption
import app.auraisland.core.model.BluetoothDeviceKind
import app.auraisland.core.model.BurnInProtectionLevel
import app.auraisland.core.model.CardType
import app.auraisland.core.model.DisplayViewMode
import app.auraisland.core.model.GestureAction
import app.auraisland.core.model.HapticPattern
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.IslandSettings
import app.auraisland.core.model.NavigationTurnType
import app.auraisland.core.model.NotificationActionItem
import app.auraisland.core.model.PillOutlineColorPresets
import app.auraisland.core.model.PillOutlineMode
import app.auraisland.core.model.ProgressCategory

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeDashboardTab(
    app: AuraIslandApp,
    settings: IslandSettings,
    permissionStatus: PermissionStatus,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onRequestRuntimePermissions: () -> Unit,
    onRequestActivityPermission: () -> Unit = {},
    onRequestHealthConnectPermission: () -> Unit = {},
    onOpenPetStudio: () -> Unit = {},
    onRefreshPermissions: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val successGreen = accessibleSuccessColor()
    val shizukuStatus by app.shizukuBridge.status.collectAsStateWithLifecycle()
    val islandUiState by app.stateEngine.uiState.collectAsStateWithLifecycle()
    val petState by app.petEngine.state.collectAsStateWithLifecycle()

    val optionalChecks = listOfNotNull(
        permissionStatus.bluetoothConnectGranted && permissionStatus.postNotificationsGranted,
        permissionStatus.writeSettingsGranted,
        permissionStatus.dndPolicyGranted,
        permissionStatus.activityRecognitionGranted,
        if (app.healthConnectStepSync.isSupported()) permissionStatus.healthConnectStepsGranted else null,
        if (shizukuStatus.isInstalled) shizukuStatus.isReady else null
    )
    val optionalGranted = optionalChecks.count { it }
    val optionalTotal = optionalChecks.size

    var setupExpanded by remember(permissionStatus.coreReady) {
        mutableStateOf(!permissionStatus.coreReady)
    }
    var optionalDrawerExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Master Control Card
        item {
            ExpressiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        val activeNow = settings.islandEnabled && permissionStatus.coreReady
                        val statusColor = if (activeNow) successGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        val statusPrefix = when {
                            activeNow -> "Active"
                            settings.islandEnabled -> "Setup required"
                            else -> "Paused"
                        }
                        Text("Aura Island", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "$statusPrefix • ${
                                islandUiState.detectedCutoutSummary ?: if (permissionStatus.coreReady) {
                                    "Overlay & live activities ready"
                                } else {
                                    "Follow Guided Setup below"
                                }
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColor
                        )
                    }
                    Switch(
                        checked = settings.islandEnabled,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(islandEnabled = enabled) } },
                        modifier = Modifier.semantics {
                            contentDescription = "Enable Aura Island"
                        }
                    )
                }
            }
        }

        // Guided 3-Step Setup Card (Auto-collapses cleanly once core permissions are granted)
        item {
            ExpressiveCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .semantics {
                            stateDescription = if (setupExpanded) "Expanded" else "Collapsed"
                        }
                        .clickable(
                            role = Role.Button,
                            onClickLabel = if (setupExpanded) "Collapse guided setup" else "Expand guided setup"
                        ) { setupExpanded = !setupExpanded }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (permissionStatus.coreReady) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (permissionStatus.coreReady) successGreen else MaterialTheme.colorScheme.error
                        )
                        Column {
                            Text(
                                text = if (permissionStatus.coreReady) "All set" else "Guided 3-Step Setup",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (permissionStatus.coreReady) {
                                    "Core permissions granted • $optionalGranted/$optionalTotal optional active"
                                } else {
                                    "Complete Steps 1 & 2 below to activate the Dynamic Island"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (permissionStatus.coreReady) successGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (setupExpanded) "Hide" else "Manage",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = if (setupExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (setupExpanded) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                AnimatedVisibility(visible = setupExpanded) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Step 1: Restricted Settings Unlock (Android 13+)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "Step 1 • Unlock Restricted Settings (Android 13+)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Sideloaded APKs lock Accessibility until unlocked: tap a greyed toggle once, then open App Info → ⋮ menu → Allow restricted settings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.90f)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedButton(
                                        onClick = { PermissionHelper.openAppInfoSettings(context) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text("Open App Info", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        // Step 2: Required Core Permissions
                        Column {
                            Text(
                                text = "Step 2 • Required Core Permissions",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            PermissionRow(
                                title = "Accessibility Overlay",
                                subtitle = "Draws around the camera cutout & detects fullscreen/games",
                                granted = permissionStatus.accessibilityEnabled,
                                onClick = { PermissionHelper.openAccessibilitySettings(context) }
                            )
                            PermissionRow(
                                title = "Notification & Media Access",
                                subtitle = "Powers notifications, quick-reply, media, timers & maps",
                                granted = permissionStatus.notificationAccessEnabled,
                                onClick = { PermissionHelper.openNotificationListenerSettings(context) }
                            )
                        }

                        // Step 3: Collapsible Optional Permissions & Shizuku Drawer
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .semantics {
                                        stateDescription = if (optionalDrawerExpanded) "Expanded" else "Collapsed"
                                    }
                                    .clickable(
                                        role = Role.Button,
                                        onClickLabel = if (optionalDrawerExpanded) "Collapse optional permissions" else "Expand optional permissions"
                                    ) {
                                        optionalDrawerExpanded = !optionalDrawerExpanded
                                    }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Step 3 • Optional Permissions & Shizuku",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$optionalGranted/$optionalTotal active • Brightness, Earbuds, Steps & Shizuku",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (optionalDrawerExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (optionalDrawerExpanded) "Collapse optional drawer" else "Expand optional drawer",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = optionalDrawerExpanded) {
                                Column(modifier = Modifier.padding(top = 6.dp)) {
                                    PermissionRow(
                                        title = "Bluetooth & Post Notifications",
                                        subtitle = "Earbuds battery popups & system alerts",
                                        granted = permissionStatus.bluetoothConnectGranted && permissionStatus.postNotificationsGranted,
                                        onClick = onRequestRuntimePermissions
                                    )
                                    PermissionRow(
                                        title = "Modify System Settings",
                                        subtitle = "Enables display brightness slider inside the island",
                                        granted = permissionStatus.writeSettingsGranted,
                                        onClick = { PermissionHelper.openWriteSettings(context) }
                                    )
                                    PermissionRow(
                                        title = "Do Not Disturb Access",
                                        subtitle = "Enables Silent ringer toggle & Focus rules",
                                        granted = permissionStatus.dndPolicyGranted,
                                        onClick = { PermissionHelper.openDndPolicySettings(context) }
                                    )
                                    PermissionRow(
                                        title = "Physical Activity / Steps",
                                        subtitle = "Powers Island Pet live step counter",
                                        granted = permissionStatus.activityRecognitionGranted,
                                        onClick = onRequestActivityPermission
                                    )
                                    if (app.healthConnectStepSync.isSupported()) {
                                        PermissionRow(
                                            title = "Health Connect Steps",
                                            subtitle = "Imports today's earlier steps & 7-day streak history",
                                            granted = permissionStatus.healthConnectStepsGranted,
                                            onClick = onRequestHealthConnectPermission
                                        )
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Shizuku Integration (Non-Root)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val statusText = when {
                                        shizukuStatus.isReady -> {
                                            val mode = if (shizukuStatus.privilegeUid == 0) "Root" else "ADB"
                                            "Connected ($mode) • Ready"
                                        }
                                        shizukuStatus.isBinderAlive -> "Shizuku running • Tap Grant Access"
                                        shizukuStatus.isInstalled -> "Shizuku installed • Start the Shizuku service first"
                                        else -> "Shizuku not installed (optional for auto-grants & heads-up suppression)"
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (shizukuStatus.isReady) successGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    shizukuStatus.lastActionMessage?.let { msg ->
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = msg,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!shizukuStatus.isPermissionGranted) {
                                            Button(
                                                onClick = { app.shizukuBridge.requestPermission() },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Grant Shizuku")
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    app.shizukuBridge.grantElevatedPermissions(
                                                        onComplete = onRefreshPermissions
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text("Auto-Grant")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                app.shizukuBridge.refreshStatus()
                                                app.shizukuBridge.bindIfPermitted()
                                            }
                                        ) {
                                            Text("Refresh")
                                        }
                                    }
                                    if (shizukuStatus.isReady) {
                                        Spacer(Modifier.height(6.dp))
                                        ToggleRow(
                                            title = "Suppress stock Android heads-up banners",
                                            checked = settings.shizukuSuppressHeadsUp,
                                            onCheckedChange = { suppress ->
                                                onUpdateSettings { it.copy(shizukuSuppressHeadsUp = suppress) }
                                                app.shizukuBridge.setHeadsUpSuppressed(suppress)
                                            }
                                        )
                                        ToggleRow(
                                            title = "Hide system notification icons in status bar",
                                            checked = settings.shizukuHideStatusBarNotifIcons,
                                            onCheckedChange = { hide ->
                                                onUpdateSettings { it.copy(shizukuHideStatusBarNotifIcons = hide) }
                                                app.shizukuBridge.setStatusBarNotifIconsHidden(hide)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact Pet Quick-Jump Card (full Pet Studio lives directly in the Pets tab)
        item {
            ExpressiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isDarkTheme = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            tint = Color(
                                if (isDarkTheme) petState.activeSpecies.accentArgb
                                else petState.activeSpecies.lightAccentArgb
                            )
                        )
                        Column {
                            Text(
                                text = "Island Pet • ${petState.petName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Level ${petState.level} • 🪙 ${petState.coins} coins • Customize in Pets tab",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(onClick = onOpenPetStudio) {
                        Text("Pets Tab")
                    }
                }
            }
        }

        // Interactive Test Playground (instant preview of all core + upgrade cards!)
        item {
            ExpressiveCard {
                Text("Interactive Test Playground", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Trigger realistic live activities to test spring morphing, split-pill mode, quick-reply, and swipe cycling.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = {
                            val pet = app.petEngine.state.value
                            app.stateEngine.openPetHub(
                                petName = pet.petName,
                                speciesId = pet.activeSpecies.id,
                                accentArgb = pet.activeSpecies.accentArgb
                            )
                        },
                        label = { Text("Island Pet Games") }
                    )

                    AssistChip(
                        onClick = { app.petEngine.triggerTestMilestone() },
                        label = { Text("Pet Step Milestone") }
                    )

                    AssistChip(
                        onClick = {
                            app.stateEngine.upsertActivity(
                                IslandActivity.Notification(
                                    id = "demo_msg_${System.currentTimeMillis()}",
                                    notificationKey = "demo_msg",
                                    packageName = "com.whatsapp",
                                    appName = "Messages",
                                    title = "Alex Rivera",
                                    body = "Are we still on for coffee at 3 PM?",
                                    canReply = true,
                                    replyHint = "Quick reply to Alex…",
                                    actions = listOf(
                                        NotificationActionItem(0, "Mark Read"),
                                        NotificationActionItem(1, "On my way!")
                                    ),
                                    accentColorArgb = 0xFF81C784L
                                )
                            )
                            app.stateEngine.expand()
                        },
                        label = { Text("Quick-Reply Notification") }
                    )

                    AssistChip(
                        onClick = {
                            app.stateEngine.upsertActivity(
                                IslandActivity.Media(
                                    id = "media_com.google.android.apps.youtube.music",
                                    packageName = "com.google.android.apps.youtube.music",
                                    title = "Midnight City",
                                    artist = "M83 • YouTube Music",
                                    isPlaying = true,
                                    positionMillis = 92_000L,
                                    durationMillis = 243_000L,
                                    accentColorArgb = 0xFFD4A039L
                                )
                            )
                            app.stateEngine.upsertActivity(
                                IslandActivity.Media(
                                    id = "media_com.audible.application",
                                    packageName = "com.audible.application",
                                    title = "Project Hail Mary",
                                    artist = "Andy Weir • Audible",
                                    isPlaying = false,
                                    positionMillis = 1_420_000L,
                                    durationMillis = 3_600_000L,
                                    accentColorArgb = 0xFFEF8E38L
                                )
                            )
                            app.stateEngine.expand()
                        },
                        label = { Text("2 Media Apps (Swipe)") }
                    )

                    AssistChip(
                        onClick = {
                            app.stateEngine.upsertActivity(
                                IslandActivity.Bluetooth(
                                    id = "demo_buds",
                                    deviceName = "Pixel Buds Pro 2",
                                    deviceAddress = "00:11:22:33",
                                    batteryPercent = 88,
                                    deviceKind = BluetoothDeviceKind.EARBUDS,
                                    availableRoutes = listOf(
                                        AudioRouteOption("1", "Pixel Buds Pro 2", BluetoothDeviceKind.EARBUDS, true, 88),
                                        AudioRouteOption("builtin_speaker", "Phone Speaker", BluetoothDeviceKind.SPEAKER, false)
                                    ),
                                    autoDismissMillis = 9_000L
                                )
                            )
                            app.stateEngine.expand()
                        },
                        label = { Text("Earbuds & Audio Switcher") }
                    )

                    AssistChip(
                        onClick = {
                            val current = app.stateEngine.uiState.value.chargingState
                            if (current.isCharging) {
                                app.stateEngine.updateChargingState(ChargingOverlayState(isCharging = false))
                            } else {
                                app.stateEngine.updateChargingState(
                                    ChargingOverlayState(
                                        isCharging = true,
                                        batteryPercent = 76,
                                        isFastCharging = true,
                                        chargeTimeRemainingMillis = 24 * 60_000L
                                    )
                                )
                            }
                        },
                        label = { Text("Toggle Charging Edge Ring") }
                    )

                    AssistChip(
                        onClick = {
                            app.stateEngine.upsertActivity(
                                IslandActivity.Navigation(
                                    distanceText = "250 m",
                                    instruction = "Turn right onto Market St",
                                    etaText = "12 min • 4.2 km",
                                    turnType = NavigationTurnType.RIGHT
                                )
                            )
                        },
                        label = { Text("Maps Navigation") }
                    )

                    AssistChip(
                        onClick = {
                            app.stateEngine.upsertActivity(
                                IslandActivity.Progress(
                                    id = "demo_dl",
                                    title = "Android_15_Update.zip",
                                    subtitle = "1.4 GB / 2.1 GB • 42 MB/s",
                                    progress = 68,
                                    maxProgress = 100,
                                    category = ProgressCategory.DOWNLOAD
                                )
                            )
                        },
                        label = { Text("Download Progress") }
                    )

                    AssistChip(
                        onClick = {
                            app.stateEngine.upsertActivity(
                                IslandActivity.CustomCard(
                                    id = "custom_demo",
                                    title = "CI Pipeline Passing",
                                    subtitle = "AuraIsland v1.0 release build",
                                    badgeText = "TASKER API",
                                    progressFraction = 0.84f,
                                    accentColorArgb = 0xFF80CBC4L
                                )
                            )
                        },
                        label = { Text("Custom API Card") }
                    )

                    OutlinedButton(
                        onClick = {
                            app.stateEngine.collapse()
                            app.stateEngine.uiState.value.activeStack.forEach {
                                app.stateEngine.removeActivity(it.id)
                            }
                            onShowMessage("Cleared playground activities")
                        }
                    ) {
                        Text("Clear All")
                    }
                }
            }
        }
    }
}

@Composable
fun CardsHubTab(
    app: AuraIslandApp,
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onShowMessage: (String) -> Unit
) {
    var activeSection by rememberSaveable { mutableIntStateOf(0) }
    val segments = listOf("Integrations", "Rules", "Gestures")

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                segments.forEachIndexed { index, title ->
                    val selected = activeSection == index
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(
                                selected = selected,
                                role = Role.Tab,
                                onClick = { activeSection = index }
                            )
                            .semantics {
                                stateDescription = if (selected) "Selected" else "Not selected"
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (activeSection) {
                0 -> CardsManagerTab(
                    app = app,
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onShowMessage = onShowMessage
                )
                1 -> NotificationsAndRulesTab(
                    app = app,
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onShowMessage = onShowMessage
                )
                2 -> GesturesAndHapticsTab(
                    app = app,
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )
            }
        }
    }
}

@Composable
fun CardsManagerTab(
    app: AuraIslandApp,
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    var noteDraft by remember(settings.pinnedNoteText) { mutableStateOf(settings.pinnedNoteText) }
    var tokenDraft by remember(settings.customApiSecretToken) { mutableStateOf(settings.customApiSecretToken) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Pinned Quick Note Upgrade Card
        item {
            ExpressiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pinned Quick Note", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = settings.pinnedNoteVisible,
                        onCheckedChange = { show ->
                            onUpdateSettings { it.copy(pinnedNoteText = noteDraft, pinnedNoteVisible = show) }
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "Show Pinned Quick Note on Island"
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    label = { Text("Keep a reminder, gate code, or snippet in the island") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val hasNote = noteDraft.isNotBlank()
                        onUpdateSettings { it.copy(pinnedNoteText = noteDraft, pinnedNoteVisible = hasNote) }
                        onShowMessage(if (hasNote) "Pinned note to Island" else "Cleared pinned note")
                    }
                ) {
                    Text("Pin to Island")
                }
            }
        }

        // Extensible Tasker / Intent API Card
        item {
            ExpressiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Custom Card Broadcast API", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Push live cards from Tasker, MacroDroid, Termux, or ADB",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.customIntentApiEnabled,
                        onCheckedChange = { enabled -> onUpdateSettings { it.copy(customIntentApiEnabled = enabled) } },
                        modifier = Modifier.semantics {
                            contentDescription = "Enable Custom Card Broadcast API"
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tokenDraft,
                    onValueChange = {
                        tokenDraft = it
                        onUpdateSettings { s -> s.copy(customApiSecretToken = it) }
                    },
                    label = { Text("Optional Secret Token (extra: token)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Action: app.auraisland.ACTION_SHOW_CARD\nExtras: id, title, subtitle, badge, progress (0-100), accent_color (#RRGGBB), duration_ms",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Ordered Card Integrations List
        item {
            Text(
                "Live Card Integrations & Priority Order",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        itemsIndexed(settings.cardOrder, key = { _, type -> type.name }) { index, cardType ->
            val enabled = cardType in settings.enabledCardTypes
            ExpressiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cardType.displayName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            cardType.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { previewCardType(app, cardType) }
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = "Preview ${cardType.displayName}")
                    }
                    IconButton(
                        enabled = index > 0,
                        onClick = {
                            onUpdateSettings { s ->
                                val mutable = s.cardOrder.toMutableList()
                                val item = mutable.removeAt(index)
                                mutable.add(index - 1, item)
                                s.copy(cardOrder = mutable)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up")
                    }
                    IconButton(
                        enabled = index < settings.cardOrder.lastIndex,
                        onClick = {
                            onUpdateSettings { s ->
                                val mutable = s.cardOrder.toMutableList()
                                val item = mutable.removeAt(index)
                                mutable.add(index + 1, item)
                                s.copy(cardOrder = mutable)
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down")
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { checked ->
                            onUpdateSettings { s ->
                                val next = if (checked) s.enabledCardTypes + cardType else s.enabledCardTypes - cardType
                                s.copy(enabledCardTypes = next)
                            }
                        },
                        modifier = Modifier.semantics {
                            contentDescription = "Enable ${cardType.displayName} card"
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsAndRulesTab(
    app: AuraIslandApp,
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val installedApps by produceState<List<InstalledAppInfo>>(initialValue = emptyList(), context) {
        value = withContext(Dispatchers.IO) {
            PermissionHelper.loadLaunchableApps(context)
        }
    }
    var appSearchQuery by remember { mutableStateOf("") }
    var showSelectedAppsOnly by remember { mutableStateOf(false) }

    val displayedApps = remember(installedApps, appSearchQuery, showSelectedAppsOnly, settings.allowedPackages, settings.useAppAllowlist) {
        val q = appSearchQuery.trim().lowercase()
        installedApps
            .asSequence()
            .filter { info ->
                if (showSelectedAppsOnly && settings.useAppAllowlist && info.packageName !in settings.allowedPackages) {
                    false
                } else if (q.isNotEmpty()) {
                    info.label.lowercase().contains(q) || info.packageName.lowercase().contains(q)
                } else {
                    true
                }
            }
            .toList()
    }
    val presetColors = listOf(
        0xFFD0BCFFL to "Lavender",
        0xFF81C784L to "Mint Green",
        0xFF4FC3F7L to "Sky Blue",
        0xFFFFB74DL to "Amber",
        0xFFEF5350L to "Coral Red",
        0xFFEFB8C8L to "Blossom Pink"
    )

    val notificationsEnabled = CardType.NOTIFICATION in settings.enabledCardTypes

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExpressiveCard {
                Text("Notification Behavior", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                ToggleRow(
                    title = "Show notifications in Island pill",
                    checked = notificationsEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { s ->
                            val nextCards = if (enabled) {
                                s.enabledCardTypes + CardType.NOTIFICATION
                            } else {
                                s.enabledCardTypes - CardType.NOTIFICATION
                            }
                            s.copy(enabledCardTypes = nextCards)
                        }
                        if (!enabled) {
                            app.stateEngine.uiState.value.activeStack
                                .filterIsInstance<IslandActivity.Notification>()
                                .forEach { app.stateEngine.removeActivity(it.id) }
                        }
                    }
                )
                Text(
                    text = if (notificationsEnabled) {
                        "Incoming app alerts appear on the Island alongside live cards and your pet."
                    } else {
                        "Notifications hidden. Only live cards (Media, Charging, Timers, Navigation) & Island Pet show."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnimatedVisibility(visible = notificationsEnabled) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = !settings.defaultNotificationsExpanded,
                                onClick = { onUpdateSettings { it.copy(defaultNotificationsExpanded = false) } },
                                label = { Text("Minimized Pill") },
                                leadingIcon = selectedCheckLeadingIcon(!settings.defaultNotificationsExpanded),
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = settings.defaultNotificationsExpanded,
                                onClick = { onUpdateSettings { it.copy(defaultNotificationsExpanded = true) } },
                                label = { Text("Expanded Card") },
                                leadingIcon = selectedCheckLeadingIcon(settings.defaultNotificationsExpanded),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = {
                                app.stateEngine.upsertActivity(
                                    IslandActivity.Notification(
                                        id = "test_notif_${System.currentTimeMillis()}",
                                        notificationKey = "test_notif",
                                        packageName = "com.whatsapp",
                                        appName = "Messages",
                                        title = "Test Notification",
                                        body = "Previewing ${if (settings.defaultNotificationsExpanded) "Expanded Pop-Out" else "Minimized Pill"} mode (${settings.notificationAutoCollapseSec}s).",
                                        canReply = true,
                                        replyHint = "Quick reply…",
                                        actions = listOf(NotificationActionItem(0, "Mark Read")),
                                        accentColorArgb = 0xFF81C784L
                                    )
                                )
                                onShowMessage("Sent test notification")
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Send Test Notification")
                        }
                        Spacer(Modifier.height(8.dp))
                        ToggleRow(
                            title = "Block silent notifications",
                            checked = settings.blockSilentNotifications,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(blockSilentNotifications = v) } }
                        )
                        ToggleRow(
                            title = "Block low-importance notifications",
                            checked = settings.blockLowImportanceNotifications,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(blockLowImportanceNotifications = v) } }
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Notification auto-hide delay: ${settings.notificationAutoCollapseSec}s",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Slider(
                            value = settings.notificationAutoCollapseSec.toFloat(),
                            onValueChange = { sec ->
                                onUpdateSettings { it.copy(notificationAutoCollapseSec = sec.toInt().coerceIn(2, 15)) }
                            },
                            valueRange = 2f..15f,
                            steps = 12,
                            modifier = Modifier.semantics {
                                contentDescription = "Notification auto-hide delay, ${settings.notificationAutoCollapseSec} seconds"
                            }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Auto-hide paused media after",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    "How long a paused player stays in the island. Pick Never to keep paused music pinned until you dismiss it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10 to "10s", 30 to "30s", 60 to "60s", 300 to "5m", 0 to "Never").forEach { (sec, label) ->
                        val isSelected = settings.pausedMediaDismissSec == sec
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateSettings { it.copy(pausedMediaDismissSec = sec) } },
                            label = { Text(label) },
                            leadingIcon = selectedCheckLeadingIcon(isSelected)
                        )
                    }
                }
            }
        }

        // Smart Context Rules Upgrade
        item {
            ExpressiveCard {
                Text("Smart Context Rules", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Automatically adapt or hide the island depending on what you're doing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    title = "Auto-hide in fullscreen videos & apps",
                    checked = settings.hideInFullscreen,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideInFullscreen = v) } }
                )
                ToggleRow(
                    title = "Auto-hide in landscape orientation",
                    checked = settings.hideInLandscape,
                    onCheckedChange = { v ->
                        onUpdateSettings {
                            it.copy(hideInLandscape = v)
                                .withUpdatedProfile(DisplayViewMode.LANDSCAPE) { p -> p.copy(enabled = !v) }
                        }
                    }
                )
                ToggleRow(
                    title = "Auto-hide while playing games",
                    checked = settings.hideInGames,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideInGames = v) } }
                )
                ToggleRow(
                    title = "Hide on lock screen / Always-On Display",
                    checked = settings.hideOnLockScreen,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(hideOnLockScreen = v) } }
                )
                ToggleRow(
                    title = "Respect Do Not Disturb / Focus mode",
                    checked = settings.respectDndFocus,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(respectDndFocus = v) } }
                )
            }
        }

        // Per-App Allowlist & Accent Colors
        item {
            ExpressiveCard {
                ToggleRow(
                    title = "Only allow selected apps on Island",
                    checked = settings.useAppAllowlist,
                    onCheckedChange = { v ->
                        if (!v) showSelectedAppsOnly = false
                        onUpdateSettings { it.copy(useAppAllowlist = v) }
                    }
                )
                Text(
                    "Showing ${displayedApps.size} of ${installedApps.size} apps • Tap color dots to assign a custom per-app accent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = appSearchQuery,
                    onValueChange = { appSearchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("Search apps A–Z…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (appSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { appSearchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    }
                )
                if (settings.useAppAllowlist) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = !showSelectedAppsOnly,
                            onClick = { showSelectedAppsOnly = false },
                            label = { Text("All Apps (${installedApps.size})") },
                            leadingIcon = selectedCheckLeadingIcon(!showSelectedAppsOnly)
                        )
                        FilterChip(
                            selected = showSelectedAppsOnly,
                            onClick = { showSelectedAppsOnly = !showSelectedAppsOnly },
                            label = { Text("Selected (${settings.allowedPackages.size})") },
                            leadingIcon = selectedCheckLeadingIcon(showSelectedAppsOnly)
                        )
                    }
                }
            }
        }

        items(displayedApps, key = { it.packageName }) { appInfo ->
            val allowed = appInfo.packageName in settings.allowedPackages
            val selectedColor = settings.perAppAccentColors[appInfo.packageName]
            ExpressiveCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = appInfo.label,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (settings.useAppAllowlist) {
                            Switch(
                                checked = allowed,
                                onCheckedChange = { checked ->
                                    onUpdateSettings { s ->
                                        val next = if (checked) s.allowedPackages + appInfo.packageName else s.allowedPackages - appInfo.packageName
                                        s.copy(allowedPackages = next)
                                    }
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = "Allow ${appInfo.label} notifications on Island"
                                }
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        presetColors.forEach { (argb, colorName) ->
                            val isPicked = selectedColor == argb
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .semantics {
                                        contentDescription = "${appInfo.label} accent color $colorName"
                                        selected = isPicked
                                        role = Role.RadioButton
                                    }
                                    .clickable(
                                        onClickLabel = if (isPicked) "Clear $colorName accent" else "Set $colorName accent"
                                    ) {
                                        onUpdateSettings { s ->
                                            val map = s.perAppAccentColors.toMutableMap()
                                            if (isPicked) map.remove(appInfo.packageName) else map[appInfo.packageName] = argb
                                            s.copy(perAppAccentColors = map)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(argb))
                                        .border(
                                            width = if (isPicked) 2.5.dp else 1.dp,
                                            color = if (isPicked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GesturesAndHapticsTab(
    app: AuraIslandApp,
    settings: IslandSettings,
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit
) {
    val context = LocalContext.current
    val showShortcutAppPicker = settings.singleTapWhenIdle == GestureAction.LAUNCH_APP ||
        settings.longPressAction == GestureAction.LAUNCH_APP
    val installedApps by produceState<List<InstalledAppInfo>>(initialValue = emptyList(), context, showShortcutAppPicker) {
        if (showShortcutAppPicker) {
            value = withContext(Dispatchers.IO) {
                PermissionHelper.loadLaunchableApps(context)
            }
        }
    }
    var appSearchQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ExpressiveCard {
                Text("Single-Tap Action (When Idle)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GestureAction.entries.forEach { action ->
                        val isSelected = settings.singleTapWhenIdle == action
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateSettings { it.copy(singleTapWhenIdle = action) } },
                            label = { Text(action.label) },
                            leadingIcon = selectedCheckLeadingIcon(isSelected)
                        )
                    }
                }
            }
        }

        item {
            ExpressiveCard {
                Text("Long-Press Shortcut", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tip: Pick \"Open Active App\" to jump straight into whichever app is currently active in the island.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GestureAction.entries.forEach { action ->
                        val isSelected = settings.longPressAction == action
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateSettings { it.copy(longPressAction = action) } },
                            label = { Text(action.label) },
                            leadingIcon = selectedCheckLeadingIcon(isSelected)
                        )
                    }
                }
            }
        }

        if (showShortcutAppPicker) {
            item {
                ExpressiveCard {
                    Text("Selected App Shortcut", style = MaterialTheme.typography.titleMedium)
                    val selectedLabel = installedApps
                        .firstOrNull { it.packageName == settings.shortcutAppPackage }
                        ?.label
                        ?: settings.shortcutAppPackage.takeIf { it.isNotBlank() }
                        ?: "None chosen yet"
                    Text(
                        text = "Current: $selectedLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = appSearchQuery,
                        onValueChange = { appSearchQuery = it },
                        label = { Text("Search installed apps") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    val filtered = installedApps.filter { info ->
                        appSearchQuery.isBlank() ||
                            info.label.contains(appSearchQuery, ignoreCase = true) ||
                            info.packageName.contains(appSearchQuery, ignoreCase = true)
                    }.take(12)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        filtered.forEach { appInfo ->
                            val selected = settings.shortcutAppPackage == appInfo.packageName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    )
                                    .clickable {
                                        onUpdateSettings { it.copy(shortcutAppPackage = appInfo.packageName) }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(appInfo.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            ExpressiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tactile Haptic Pattern", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = { app.hardwareController.performHaptic(settings.hapticPattern) }
                    ) {
                        Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Feel")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HapticPattern.entries.forEach { pattern ->
                        val selected = settings.hapticPattern == pattern
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onUpdateSettings { it.copy(hapticPattern = pattern) }
                                        app.hardwareController.performHaptic(pattern)
                                    }
                                )
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(pattern.label, fontWeight = FontWeight.SemiBold)
                                Text(pattern.description, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CutoutTunerTab(
    settings: IslandSettings,
    activeViewMode: DisplayViewMode,
    isFoldableDevice: Boolean,
    detectedCutoutSummary: String? = null,
    app: AuraIslandApp? = null,
    cutoutGuideEnabled: Boolean = true,
    onToggleCutoutGuide: (Boolean) -> Unit = {},
    onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
    onAutoDetectCutout: (DisplayViewMode) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    var selectedMode by remember(activeViewMode) { mutableStateOf(activeViewMode) }
    val profile = settings.profileFor(selectedMode)
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val safeMaxPillDp = (screenWidthDp - 314).coerceIn(96, 200)
    val availableModes = remember(isFoldableDevice) {
        if (isFoldableDevice) DisplayViewMode.entries
        else listOf(DisplayViewMode.PORTRAIT, DisplayViewMode.LANDSCAPE)
    }
    val chargingPreviewState = app?.let {
        it.stateEngine.uiState.collectAsStateWithLifecycle().value.chargingState
    }
    var isPreviewingCharging by remember { mutableStateOf(false) }

    DisposableEffect(app) {
        onDispose {
            if (isPreviewingCharging) {
                app?.hardwareController?.syncRealBatteryState()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pill Outline Color & Style Card
        item {
            ExpressiveCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Pill Outline Color", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    val previewDotColor = when {
                        settings.pillOutlineMode == PillOutlineMode.OFF -> MaterialTheme.colorScheme.outlineVariant
                        settings.pillOutlineUseDynamicColor && settings.pillOutlineMode == PillOutlineMode.ALWAYS_ON -> Color(0xFFD0BCFF)
                        settings.pillOutlineUseDynamicColor -> Color(0xFF4ADE80)
                        else -> Color(settings.pillOutlineColorArgb)
                    }
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(previewDotColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), CircleShape)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = settings.pillOutlineMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PillOutlineMode.entries.forEach { mode ->
                        val isSelected = settings.pillOutlineMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (mode != PillOutlineMode.CHARGING_ONLY && isPreviewingCharging) {
                                    isPreviewingCharging = false
                                    app?.hardwareController?.syncRealBatteryState()
                                }
                                onUpdateSettings { s ->
                                    when (mode) {
                                        PillOutlineMode.OFF -> s.copy(
                                            pillOutlineMode = mode,
                                            showChargingEdgeRing = false
                                        )
                                        PillOutlineMode.CHARGING_ONLY -> s.copy(
                                            pillOutlineMode = mode,
                                            showChargingEdgeRing = true
                                        )
                                        PillOutlineMode.ALWAYS_ON -> s.copy(
                                            pillOutlineMode = mode,
                                            showChargingEdgeRing = true
                                        )
                                    }
                                }
                            },
                            label = { Text(mode.label) },
                            leadingIcon = selectedCheckLeadingIcon(isSelected)
                        )
                    }
                }

                if (settings.pillOutlineMode != PillOutlineMode.OFF) {
                    Spacer(Modifier.height(12.dp))
                    val activePreset = PillOutlineColorPresets.firstOrNull {
                        it.argb == settings.pillOutlineColorArgb
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (settings.pillOutlineUseDynamicColor) {
                                "Outline Color: Dynamic"
                            } else {
                                "Outline Color: ${activePreset?.name ?: "Custom"}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (settings.pillOutlineMode == PillOutlineMode.CHARGING_ONLY && app != null) {
                            val isShowingRingPreview = isPreviewingCharging || chargingPreviewState?.isCharging == true
                            AssistChip(
                                onClick = {
                                    if (isPreviewingCharging || chargingPreviewState?.isCharging == true) {
                                        isPreviewingCharging = false
                                        app.hardwareController.syncRealBatteryState()
                                    } else {
                                        isPreviewingCharging = true
                                        app.stateEngine.updateChargingState(
                                            ChargingOverlayState(
                                                isCharging = true,
                                                batteryPercent = 76,
                                                isFastCharging = true,
                                                chargeTimeRemainingMillis = 24 * 60_000L
                                            )
                                        )
                                    }
                                },
                                label = {
                                    Text(if (isShowingRingPreview) "Hide Preview" else "Preview Charging")
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = settings.pillOutlineUseDynamicColor,
                            onClick = {
                                onUpdateSettings { it.copy(pillOutlineUseDynamicColor = true) }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            label = { Text("Dynamic") },
                            leadingIcon = selectedCheckLeadingIcon(settings.pillOutlineUseDynamicColor)
                        )
                        PillOutlineColorPresets.forEach { preset ->
                            val selected = !settings.pillOutlineUseDynamicColor &&
                                settings.pillOutlineColorArgb == preset.argb
                            val swatchColor = Color(preset.argb)
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = {
                                            onUpdateSettings {
                                                it.copy(
                                                    pillOutlineUseDynamicColor = false,
                                                    pillOutlineColorArgb = preset.argb
                                                )
                                            }
                                        }
                                    )
                                    .semantics {
                                        contentDescription = "${preset.name} outline color"
                                        stateDescription = if (selected) "Selected" else "Not selected"
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                            },
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (settings.pillOutlineMode == PillOutlineMode.ALWAYS_ON) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Outline Thickness",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Spacer(Modifier.height(6.dp))
                    val thicknessOptions = listOf(
                        "Thin 1dp" to 1f,
                        "Medium 1.5dp" to 1.5f,
                        "Bold 2dp" to 2f
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        thicknessOptions.forEach { (label, dpVal) ->
                            val isSelected = kotlin.math.abs(settings.pillOutlineWidthDp - dpVal) < 0.2f
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    onUpdateSettings { it.copy(pillOutlineWidthDp = dpVal) }
                                },
                                label = { Text(label) },
                                leadingIcon = selectedCheckLeadingIcon(isSelected)
                            )
                        }
                    }
                }
            }
        }

        // Universal Hardware Cutout Auto-Detector Card
        item {
            ExpressiveCard {
                Text("Display Cutout Auto-Calibration", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = detectedCutoutSummary ?: "Tap Auto-Detect to measure punch-holes, corner cameras, dual pills, notches, or no-cutout screens.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onAutoDetectCutout(selectedMode)
                            onShowMessage("Auto-detected cutout for ${selectedMode.shortLabel}")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Sensors, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Auto-Detect", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateSettings { s ->
                                s.withUpdatedProfile(selectedMode) { p -> p.copy(offsetXDp = 0f) }
                            }
                            onShowMessage("Centered horizontal offset for ${selectedMode.shortLabel}")
                        }
                    ) {
                        Text("Center X", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(10.dp))
                ToggleRow(
                    title = "Light Top Bar & Cutout Alignment Guide",
                    checked = cutoutGuideEnabled,
                    onCheckedChange = onToggleCutoutGuide
                )
                Text(
                    text = "Brightens the top status bar and highlights the pill contour while in the Look tab so you can easily align your camera cutout even in Dark Mode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Quick Island Size Card (1-tap presets + Width/Height boost, auto-capped to avoid status bar icons)
        item {
            ExpressiveCard {
                Text("Island Pill Size", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Make the Dynamic Island wider or taller without shifting your camera cutout. Status-bar safe cap on this screen: ~${safeMaxPillDp} dp.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                val sizePresets = listOf(
                    Triple("Compact", 0f, 0f),
                    Triple("Medium", 14f, 2f),
                    Triple("Wide", 28f, 4f),
                    Triple("Max Safe", 44f, 6f)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sizePresets.forEach { (label, wBoost, hBoost) ->
                        val isSelected = kotlin.math.abs(settings.pillWidthBoostDp - wBoost) < 2f &&
                            kotlin.math.abs(settings.pillHeightBoostDp - hBoost) < 1.5f
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onUpdateSettings {
                                    it.copy(
                                        pillWidthBoostDp = wBoost,
                                        pillHeightBoostDp = hBoost
                                    )
                                }
                            },
                            label = { Text(label) },
                            leadingIcon = selectedCheckLeadingIcon(isSelected)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                TunerSlider(
                    label = "Extra Pill Width",
                    value = settings.pillWidthBoostDp,
                    range = 0f..48f,
                    unit = "dp",
                    onChange = { v -> onUpdateSettings { it.copy(pillWidthBoostDp = v) } }
                )
                TunerSlider(
                    label = "Extra Pill Height",
                    value = settings.pillHeightBoostDp,
                    range = 0f..14f,
                    unit = "dp",
                    onChange = { v -> onUpdateSettings { it.copy(pillHeightBoostDp = v) } }
                )
            }
        }

        // Foldable & Per-View Selector Card
        item {
            ExpressiveCard {
                Text("Display View Profiles", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (isFoldableDevice) {
                        "Foldable device detected • Separate profiles for cover & unfolded screens (Active: ${activeViewMode.shortLabel})"
                    } else {
                        "Standard phone detected • Configure Portrait & Landscape independently (Active: ${activeViewMode.shortLabel})"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableModes.forEach { mode ->
                        val isSelected = selectedMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedMode = mode },
                            label = { Text(mode.shortLabel) },
                            leadingIcon = selectedCheckLeadingIcon(isSelected)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Show island in ${selectedMode.fullLabel}",
                    checked = profile.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateSettings { s ->
                            val updated = s.withUpdatedProfile(selectedMode) { it.copy(enabled = enabled) }
                            if (selectedMode == DisplayViewMode.LANDSCAPE) {
                                updated.copy(hideInLandscape = !enabled)
                            } else {
                                updated
                            }
                        }
                    }
                )
                ToggleRow(
                    title = "Show idle camera hole when nothing is active",
                    checked = profile.showWhenIdle,
                    onCheckedChange = { showIdle ->
                        onUpdateSettings { s ->
                            s.withUpdatedProfile(selectedMode) { it.copy(showWhenIdle = showIdle) }
                        }
                    }
                )
                Text(
                    "Keeps an empty pill around the camera cutout when idle. To keep paused music visible, set Auto-hide paused media to Never in Cards → Rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            ExpressiveCard {
                ToggleRow(
                    title = "Charging Edge Progress Ring (Always On Top)",
                    checked = settings.showChargingEdgeRing,
                    onCheckedChange = { v ->
                        onUpdateSettings { s ->
                            val nextMode = if (v && s.pillOutlineMode == PillOutlineMode.OFF) {
                                PillOutlineMode.CHARGING_ONLY
                            } else {
                                s.pillOutlineMode
                            }
                            s.copy(showChargingEdgeRing = v, pillOutlineMode = nextMode)
                        }
                    }
                )
                Text(
                    "Draws your live charging progress around the edge of the camera cutout and keeps it visible around any active card.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Multi-Activity Split Pill",
                    checked = settings.enableMultiActivitySplit,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(enableMultiActivitySplit = v) } }
                )
                Text(
                    "Shows two active activities cleanly inside the pill flanking the camera cutout. Swipe to cycle.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            ExpressiveCard {
                Text("${selectedMode.shortLabel} Cutout Alignment & Size", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))

                TunerSlider(
                    label = "Horizontal Offset (X)",
                    value = profile.offsetXDp,
                    range = -120f..120f,
                    unit = "dp",
                    onChange = { v -> onUpdateSettings { it.withUpdatedProfile(selectedMode) { p -> p.copy(offsetXDp = v) } } }
                )
                TunerSlider(
                    label = "Vertical Offset (Y)",
                    value = profile.offsetYDp,
                    range = 0f..64f,
                    unit = "dp",
                    onChange = { v -> onUpdateSettings { it.withUpdatedProfile(selectedMode) { p -> p.copy(offsetYDp = v) } } }
                )
                TunerSlider(
                    label = "Camera Cutout Width",
                    value = profile.baseWidthDp,
                    range = 18f..180f,
                    unit = "dp",
                    onChange = { v -> onUpdateSettings { it.withUpdatedProfile(selectedMode) { p -> p.copy(baseWidthDp = v) } } }
                )
                TunerSlider(
                    label = "Camera Cutout Height",
                    value = profile.baseHeightDp,
                    range = 18f..54f,
                    unit = "dp",
                    onChange = { v -> onUpdateSettings { it.withUpdatedProfile(selectedMode) { p -> p.copy(baseHeightDp = v) } } }
                )
                TunerSlider(
                    label = "Corner Radius",
                    value = profile.cornerRadiusDp,
                    range = 8f..36f,
                    unit = "dp",
                    onChange = { v -> onUpdateSettings { it.withUpdatedProfile(selectedMode) { p -> p.copy(cornerRadiusDp = v) } } }
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onAutoDetectCutout(selectedMode)
                            onShowMessage("Auto-detected cutout for ${selectedMode.shortLabel}")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Sensors, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Auto-Detect")
                    }
                    OutlinedButton(
                        onClick = {
                            onUpdateSettings { s ->
                                val def = IslandSettings.defaultViewProfiles().getValue(selectedMode)
                                s.withUpdatedProfile(selectedMode) { def }
                            }
                            onShowMessage("Reset ${selectedMode.shortLabel} cutout profile")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset")
                    }
                }
            }
        }

        // App Appearance & Pure Black OLED Mode
        item {
            ExpressiveCard {
                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val isSelected = settings.themeMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) },
                            leadingIcon = selectedCheckLeadingIcon(isSelected)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    title = "Pure black OLED dark mode",
                    checked = settings.pureBlackDarkTheme,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(pureBlackDarkTheme = v) } }
                )
            }
        }

        // OLED Burn-In Protection
        item {
            ExpressiveCard {
                Text("OLED Burn-In Protection", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Gradually dims persistent collapsed island content to reduce OLED pixel wear. Touching the pill immediately restores full brightness.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BurnInProtectionLevel.entries.forEach { level ->
                        val selected = settings.burnInProtection == level
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onUpdateSettings { current ->
                                            val nextOpacity = if (level == BurnInProtectionLevel.OFF) {
                                                current.burnInDimmedOpacityPercent
                                            } else {
                                                (level.dimmedAlpha * 100f).toInt().coerceIn(10, 90)
                                            }
                                            current.copy(
                                                burnInProtection = level,
                                                burnInDimmedOpacityPercent = nextOpacity
                                            )
                                        }
                                    }
                                )
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(level.label, fontWeight = FontWeight.SemiBold)
                                Text(level.description, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (settings.burnInProtection != BurnInProtectionLevel.OFF) {
                        Spacer(Modifier.height(6.dp))
                        val opacityPct = settings.burnInDimmedOpacityPercent.coerceIn(10, 90)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Dimmed Opacity", fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "$opacityPct%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "Lower values make the dimmed island barely noticeable while still showing something is active.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = opacityPct.toFloat(),
                            onValueChange = { next ->
                                val pct = (next.toInt() / 5 * 5).coerceIn(10, 90)
                                onUpdateSettings { it.copy(burnInDimmedOpacityPercent = pct) }
                            },
                            valueRange = 10f..90f,
                            steps = 15
                        )
                        ToggleRow(
                            title = "Keep dimmed until tapped",
                            checked = settings.burnInDimUntilTap,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(burnInDimUntilTap = enabled) }
                            }
                        )
                        Text(
                            "Stay dimmed during background playback or track changes and brighten only when you tap the island.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun previewCardType(app: AuraIslandApp, type: CardType) {
    val engine = app.stateEngine
    when (type) {
        CardType.MEDIA -> engine.upsertActivity(
            IslandActivity.Media(
                packageName = "com.spotify.music",
                title = "Midnight City",
                artist = "M83",
                isPlaying = true,
                positionMillis = 95_000L,
                durationMillis = 243_000L,
                accentColorArgb = 0xFFCE93D8L
            )
        )
        CardType.NOTIFICATION -> engine.upsertActivity(
            IslandActivity.Notification(
                id = "preview_notif_${System.currentTimeMillis()}",
                notificationKey = "preview_notif",
                packageName = "com.whatsapp",
                appName = "Messages",
                title = "Alex Rivera",
                body = "Are we still on for coffee at 3 PM?",
                canReply = true,
                accentColorArgb = 0xFF81C784L
            )
        )
        CardType.TIMER -> engine.upsertActivity(
            IslandActivity.Timer(
                id = "preview_timer",
                label = "Coffee Timer",
                endTimeMillis = System.currentTimeMillis() + 180_000L,
                totalDurationMillis = 240_000L
            )
        )
        CardType.NAVIGATION -> engine.upsertActivity(
            IslandActivity.Navigation(
                distanceText = "250 m",
                instruction = "Turn right onto Market St",
                etaText = "10 min • 3.8 km",
                turnType = NavigationTurnType.RIGHT
            )
        )
        CardType.CHARGING -> engine.updateChargingState(
            ChargingOverlayState(
                isCharging = true,
                batteryPercent = 78,
                isFastCharging = true,
                chargeTimeRemainingMillis = 22 * 60_000L
            )
        )
        CardType.BLUETOOTH -> engine.upsertActivity(
            IslandActivity.Bluetooth(
                id = "preview_bt",
                deviceName = "Pixel Buds Pro 2",
                deviceAddress = "00:11:22:33",
                batteryPercent = 92,
                deviceKind = BluetoothDeviceKind.EARBUDS,
                availableRoutes = listOf(
                    AudioRouteOption("1", "Pixel Buds Pro 2", BluetoothDeviceKind.EARBUDS, true, 92),
                    AudioRouteOption("builtin_speaker", "Phone Speaker", BluetoothDeviceKind.SPEAKER, false)
                )
            )
        )
        CardType.PROGRESS -> engine.upsertActivity(
            IslandActivity.Progress(
                id = "preview_dl",
                title = "System_Update.zip",
                subtitle = "1.4 GB / 2.0 GB",
                progress = 70,
                maxProgress = 100,
                category = ProgressCategory.DOWNLOAD
            )
        )
        CardType.FLASHLIGHT -> engine.upsertActivity(
            IslandActivity.Flashlight(isOn = true, strengthLevel = 3, maxStrengthLevel = 5)
        )
        CardType.RECORDER -> engine.upsertActivity(
            IslandActivity.Recorder(
                title = "Voice Memo",
                startedAtMillis = System.currentTimeMillis() - 42_000L
            )
        )
        CardType.CUSTOM_CARD -> engine.upsertActivity(
            IslandActivity.CustomCard(
                id = "preview_custom",
                title = "Custom Live Card",
                subtitle = "Triggered via Tasker / ADB API",
                badgeText = "API",
                progressFraction = 0.8f
            )
        )
        CardType.PINNED_NOTE -> engine.upsertActivity(
            IslandActivity.PinnedNote(text = "Gate code #4821 • Pick up milk")
        )
        CardType.ISLAND_PET -> {
            val pet = app.petEngine.state.value
            engine.openPetHub(
                petName = pet.petName,
                speciesId = pet.activeSpecies.id,
                accentArgb = pet.activeSpecies.accentArgb
            )
            return
        }
    }
    engine.expand()
}

private fun selectedCheckLeadingIcon(selected: Boolean): (@Composable () -> Unit)? =
    if (selected) {
        {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    } else {
        null
    }

@Composable
private fun ExpressiveCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f),
                shape = shape
            ),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun accessibleSuccessColor(): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDark) Color(0xFF4ADE80) else Color(0xFF166534)
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val successGreen = accessibleSuccessColor()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics(mergeDescendants = true) {
                stateDescription = if (granted) "Granted" else "Not granted"
            }
            .clickable(
                role = Role.Button,
                onClickLabel = if (granted) "Review $title" else "Enable $title",
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = if (granted) successGreen else MaterialTheme.colorScheme.error
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontSize = 14.sp)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            text = if (granted) "Granted" else "Set up",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (granted) successGreen else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.clearAndSetSemantics {}
        )
    }
}

@Composable
private fun TunerSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    step: Float = 1f,
    onChange: (Float) -> Unit
) {
    val clamped = value.coerceIn(range.start, range.endInclusive)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                "%.0f %s".format(clamped, unit),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = { onChange((clamped - step).coerceIn(range.start, range.endInclusive)) },
                enabled = clamped > range.start,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label", modifier = Modifier.size(18.dp))
            }
            Slider(
                value = clamped,
                onValueChange = onChange,
                valueRange = range,
                modifier = Modifier
                    .weight(1f)
                    .semantics {
                        contentDescription = "$label, ${"%.0f %s".format(clamped, unit)}"
                    }
            )
            FilledTonalIconButton(
                onClick = { onChange((clamped + step).coerceIn(range.start, range.endInclusive)) },
                enabled = clamped < range.endInclusive,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label", modifier = Modifier.size(18.dp))
            }
        }
    }
}
