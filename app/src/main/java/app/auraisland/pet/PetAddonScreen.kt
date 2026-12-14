package app.auraisland.pet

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.auraisland.AuraIslandApp
import kotlinx.coroutines.delay

/**
 * Compact featured Add-on card shown on Aura Island's Home dashboard.
 * Lets users toggle the Island Pet Add-on, switch Perched vs Inside Pill placement,
 * open the Expanded Pet Card directly on the preview island, or enter the full Pet Studio.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PetAddonHomeCard(
    app: AuraIslandApp,
    onOpenStudio: () -> Unit
) {
    val petState by app.petEngine.state.collectAsStateWithLifecycle()
    val accent = Color(petState.activeSpecies.accentArgb)
    val accentText = accessiblePetTextColor(petState.activeSpecies)
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            tick += 1
            delay(220L)
        }
    }

    val cardShape = RoundedCornerShape(24.dp)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (petState.enabled) accent.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f),
                shape = cardShape
            ),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.Black)
                            .border(1.4.dp, accent.copy(alpha = 0.70f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        PixelPetSpriteView(
                            species = petState.activeSpecies,
                            accessory = petState.equippedAccessory,
                            walkStep = tick,
                            blinking = tick % 18 == 0,
                            visualStyle = petState.visualStyle,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Island Pet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${petState.petName} • Lv.${petState.level} • ${"%,d".format(petState.todaySteps)} steps • 🪙 ${petState.coins}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = petState.enabled,
                    onCheckedChange = { app.petEngine.setEnabled(it) },
                    modifier = Modifier.semantics {
                        contentDescription = "Enable Island Pet Add-on"
                    }
                )
            }

            if (petState.enabled) {
                LinearProgressIndicator(
                    progress = { petState.dailyGoalProgressFraction },
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PetPlacementMode.entries.forEach { mode ->
                        FilterChip(
                            selected = petState.placementMode == mode,
                            onClick = { app.petEngine.setPlacementMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            app.stateEngine.openPetHub(
                                petName = petState.petName,
                                speciesId = petState.activeSpecies.id,
                                accentArgb = petState.activeSpecies.accentArgb
                            )
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pets,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Play on Island", maxLines = 1)
                    }
                    OutlinedButton(onClick = onOpenStudio) {
                        Text("Pet Studio", maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Full Island Pet Add-on Studio screen:
 * - Step counter permission & live stats + step simulator
 * - Placement mode selector (Perched on Pill vs camera/card-safe Inside Pill)
 * - Pet name editor
 * - Pixel species & accessories wardrobe
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PetStudioScreen(
    app: AuraIslandApp,
    activityRecognitionGranted: Boolean,
    healthConnectGranted: Boolean = false,
    onRequestActivityPermission: () -> Unit,
    onRequestHealthConnectPermission: () -> Unit = {},
    onBack: () -> Unit,
    showBackButton: Boolean = true
) {
    val petState by app.petEngine.state.collectAsStateWithLifecycle()
    val accent = Color(petState.activeSpecies.accentArgb)
    val accentText = accessiblePetTextColor(petState.activeSpecies)
    val successGreen = petAccessibleSuccessColor()
    var nameDraft by remember(petState.petName) { mutableStateOf(petState.petName) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            tick += 1
            delay(200L)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    }
                    Column {
                        Text(
                            text = "Island Pet Studio",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${petState.petName} • Level ${petState.level} • 🪙 ${petState.coins} Coins",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = petState.enabled,
                    onCheckedChange = { app.petEngine.setEnabled(it) },
                    modifier = Modifier.semantics {
                        contentDescription = "Enable Island Pet Add-on"
                    }
                )
            }
        }

        // Cozy Pet Bedroom & Zero-Stress Care Card
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${petState.petName}'s Cozy Room",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (petState.isSleeping) "Sleeping peacefully • Tap Wake or feed anytime"
                            else "Chill companion • Stats never drop below 15%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(
                        modifier = Modifier.heightIn(min = 48.dp),
                        onClick = {
                            app.stateEngine.openPetHub(
                                petName = petState.petName,
                                speciesId = petState.activeSpecies.id,
                                accentArgb = petState.activeSpecies.accentArgb
                            )
                        }
                    ) {
                        Text("Open on Island", maxLines = 1)
                    }
                }
                Spacer(Modifier.height(10.dp))
                CozyPetRoomView(
                    petState = petState,
                    petEngine = app.petEngine,
                    darkSurface = false,
                    compact = false
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pet Style",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Switch between retro Pixel & smooth Real",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PetVisualStyle.entries.forEach { style ->
                            FilterChip(
                                selected = petState.visualStyle == style,
                                modifier = Modifier.heightIn(min = 48.dp),
                                onClick = { app.petEngine.setVisualStyle(style) },
                                label = {
                                    Text(if (style == PetVisualStyle.PIXEL) "👾 Pixel" else "✨ Real")
                                }
                            )
                        }
                    }
                }
            }
        }

        // Step Tracking & Goals Card
        item {
            StudioCard {
                Text("Step Counter & Daily Goal", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                val sensorStatus = when {
                    healthConnectGranted && activityRecognitionGranted ->
                        "Health Connect + Live Step Counter active (syncs earlier steps & 7-day history)"
                    healthConnectGranted ->
                        "Health Connect active • Syncs today's earlier steps & history"
                    !petState.hasHardwareStepSensor ->
                        "No hardware step sensor detected. Connect Health Connect or use test steps"
                    activityRecognitionGranted ->
                        "Live step counter active • Connect Health Connect to import earlier steps today"
                    else ->
                        "Grant Physical Activity or Health Connect to track & import phone steps"
                }
                Text(
                    text = sensorStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (healthConnectGranted || (activityRecognitionGranted && petState.hasHardwareStepSensor)) {
                        successGreen
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!activityRecognitionGranted && petState.hasHardwareStepSensor) {
                        Button(onClick = onRequestActivityPermission) {
                            Text("Grant Step Counter")
                        }
                    }
                    if (app.healthConnectStepSync.isSupported()) {
                        if (!healthConnectGranted) {
                            Button(onClick = onRequestHealthConnectPermission) {
                                Text("Connect Health Connect")
                            }
                        } else {
                            OutlinedButton(onClick = { app.healthConnectStepSync.syncIfPermitted() }) {
                                Text("Sync Previous Steps Now")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${"%,d".format(petState.todaySteps)} / ${"%,d".format(petState.dailyStepGoal)} steps today",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "🔥 ${petState.currentStreakDays}d streak",
                        style = MaterialTheme.typography.titleSmall,
                        color = accentText,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { petState.dailyGoalProgressFraction },
                    color = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )

                Spacer(Modifier.height(10.dp))
                Text("Daily Goal", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5_000, 6_000, 8_000, 10_000, 12_000).forEach { goal ->
                        FilterChip(
                            selected = petState.dailyStepGoal == goal,
                            onClick = { app.petEngine.setDailyStepGoal(goal) },
                            label = { Text("${goal / 1000}k") }
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text("Quick Test Controls", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = { app.petEngine.addSteps(250) }) {
                        Text("+250 Steps")
                    }
                    OutlinedButton(onClick = { app.petEngine.addSteps(1000) }) {
                        Text("+1,000 Steps")
                    }
                    OutlinedButton(onClick = { app.petEngine.triggerTestMilestone() }) {
                        Text("Test Milestone")
                    }
                    OutlinedButton(onClick = { app.petEngine.triggerBreakoutLap() }) {
                        Text("Peek Smash")
                    }
                    Button(
                        onClick = {
                            app.stateEngine.openPetHub(
                                petName = petState.petName,
                                speciesId = petState.activeSpecies.id,
                                accentArgb = petState.activeSpecies.accentArgb
                            )
                        }
                    ) {
                        Text("Play on Island")
                    }
                }
            }
        }

        // Pet Placement Card (Inside vs On Top of Pill)
        item {
            StudioCard {
                Text("Pet Placement", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PetPlacementMode.entries.forEach { mode ->
                        val selected = petState.placementMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                                )
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { app.petEngine.setPlacementMode(mode) }
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pet Name Customization
        item {
            StudioCard {
                Text("Pet Name", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it.take(16) },
                        singleLine = true,
                        label = { Text("Companion Name") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { app.petEngine.setPetName(nameDraft) },
                        enabled = nameDraft.isNotBlank() && nameDraft.trim() != petState.petName
                    ) {
                        Text("Save")
                    }
                }
            }
        }

        // Organized 3-Shelf Visual Pet Shop (Pets | Hats | Rooms) with Try-On Preview & Confirm Buy
        item {
            var selectedShelf by remember { mutableStateOf(PetShopShelf.PETS) }
            var pendingShopItem by remember { mutableStateOf<ShopItemPreview?>(null) }

            val sortedSpecies = remember(PetSpecies.entries) {
                PetSpecies.entries.sortedWith(compareBy({ it.unlockCostCoins > 0 }, { it.unlockCostCoins }))
            }
            val sortedHats = remember {
                PetAccessory.entries.sortedWith(compareBy({ it.costCoins > 0 }, { it.costCoins }))
            }
            val sortedRooms = remember {
                PetHabitat.entries.sortedWith(compareBy({ it.costCoins > 0 }, { it.costCoins }))
            }

            val ownedSummary = when (selectedShelf) {
                PetShopShelf.PETS -> "${petState.unlockedSpecies.size} / ${sortedSpecies.size} unlocked"
                PetShopShelf.HATS -> "${petState.unlockedAccessories.size - 1} / ${sortedHats.size - 1} owned"
                PetShopShelf.ROOMS -> "${petState.unlockedHabitats.size} / ${sortedRooms.size} unlocked"
            }

            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Pet Shop",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$ownedSummary • Tap locked items to preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFACC15).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFFFACC15).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "🪙 ${petState.coins}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFFACC15) else Color(0xFF92400E)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                ShopShelfTabStrip(
                    selectedShelf = selectedShelf,
                    accent = accent,
                    darkSurface = false,
                    onSelectShelf = { selectedShelf = it }
                )
                Spacer(Modifier.height(12.dp))

                when (selectedShelf) {
                    PetShopShelf.PETS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sortedSpecies.chunked(2).forEach { rowSpecies ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowSpecies.forEach { species ->
                                        val unlocked = species in petState.unlockedSpecies
                                        val active = petState.activeSpecies == species
                                        val spAccent = Color(species.accentArgb)
                                        val spAccentText = accessiblePetTextColor(species)
                                        StudioShopTile(
                                            title = species.defaultName,
                                            subtitle = species.speciesLabel,
                                            badgeText = when {
                                                active -> "Active ✓"
                                                unlocked -> "Owned"
                                                else -> "🔒 🪙 ${species.unlockCostCoins}"
                                            },
                                            active = active,
                                            unlocked = unlocked,
                                            accent = spAccent,
                                            activeTextColor = spAccentText,
                                            stateDesc = when {
                                                active -> "Active companion"
                                                unlocked -> "Owned"
                                                else -> "Locked, preview or buy for ${species.unlockCostCoins} coins"
                                            },
                                            clickLabel = when {
                                                active -> "Already active"
                                                unlocked -> "Select ${species.defaultName}"
                                                else -> "Preview ${species.defaultName}"
                                            },
                                            onClick = {
                                                if (unlocked) {
                                                    app.petEngine.selectOrUnlockSpecies(species)
                                                } else {
                                                    pendingShopItem = ShopItemPreview.Companion(species)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(60.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF171326)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                PixelPetSpriteView(
                                                    species = species,
                                                    accessory = if (active) petState.equippedAccessory else PetAccessory.NONE,
                                                    walkStep = tick,
                                                    blinking = tick % 20 == 0,
                                                    visualStyle = petState.visualStyle,
                                                    modifier = Modifier.size(44.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (rowSpecies.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    PetShopShelf.HATS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sortedHats.chunked(2).forEach { rowHats ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowHats.forEach { acc ->
                                        val unlocked = acc in petState.unlockedAccessories
                                        val equipped = petState.equippedAccessory == acc
                                        StudioShopTile(
                                            title = acc.displayName,
                                            subtitle = if (acc == PetAccessory.NONE) "Clean look" else "${acc.emoji} Accessory",
                                            badgeText = when {
                                                equipped -> "Equipped ✓"
                                                unlocked -> "Wear"
                                                else -> "🔒 🪙 ${acc.costCoins}"
                                            },
                                            active = equipped,
                                            unlocked = unlocked,
                                            accent = accent,
                                            activeTextColor = accentText,
                                            stateDesc = when {
                                                equipped -> "Equipped"
                                                unlocked -> "Owned"
                                                else -> "Locked, preview or buy for ${acc.costCoins} coins"
                                            },
                                            clickLabel = when {
                                                equipped -> "Unequip ${acc.displayName}"
                                                unlocked -> "Equip ${acc.displayName}"
                                                else -> "Preview ${acc.displayName}"
                                            },
                                            onClick = {
                                                if (unlocked) {
                                                    app.petEngine.selectOrUnlockAccessory(acc)
                                                } else {
                                                    pendingShopItem = ShopItemPreview.Hat(acc)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(60.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF171326)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                PixelPetSpriteView(
                                                    species = petState.activeSpecies,
                                                    accessory = acc,
                                                    walkStep = tick,
                                                    blinking = tick % 22 == 0,
                                                    visualStyle = petState.visualStyle,
                                                    modifier = Modifier.size(44.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (rowHats.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    PetShopShelf.ROOMS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            sortedRooms.chunked(2).forEach { rowRooms ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowRooms.forEach { hab ->
                                        val unlocked = hab in petState.unlockedHabitats
                                        val active = petState.activeHabitat == hab
                                        StudioShopTile(
                                            title = "${hab.emoji} ${hab.displayName}",
                                            subtitle = hab.tagline,
                                            badgeText = when {
                                                active -> "Active ✓"
                                                unlocked -> "Use Room"
                                                else -> "🔒 🪙 ${hab.costCoins}"
                                            },
                                            active = active,
                                            unlocked = unlocked,
                                            accent = accent,
                                            activeTextColor = accentText,
                                            stateDesc = when {
                                                active -> "Active room theme"
                                                unlocked -> "Owned"
                                                else -> "Locked, preview or buy for ${hab.costCoins} coins"
                                            },
                                            clickLabel = when {
                                                active -> "Already active"
                                                unlocked -> "Select ${hab.displayName}"
                                                else -> "Preview ${hab.displayName}"
                                            },
                                            onClick = {
                                                if (unlocked) {
                                                    app.petEngine.selectOrUnlockHabitat(hab)
                                                } else {
                                                    pendingShopItem = ShopItemPreview.Room(hab)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(78.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                            ) {
                                                HabitatPreviewCanvas(
                                                    habitat = hab,
                                                    species = petState.activeSpecies,
                                                    accessory = petState.equippedAccessory,
                                                    visualStyle = petState.visualStyle,
                                                    tick = tick,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                    if (rowRooms.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            pendingShopItem?.let { item ->
                Dialog(
                    onDismissRequest = { pendingShopItem = null },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                        ) {
                            ShopPreviewConfirmPanel(
                                item = item,
                                petState = petState,
                                tick = tick,
                                darkSurface = false,
                                onSetVisualStyle = { app.petEngine.setVisualStyle(it) },
                                onCancel = { pendingShopItem = null },
                                onConfirmBuy = {
                                    when (item) {
                                        is ShopItemPreview.Companion -> app.petEngine.selectOrUnlockSpecies(item.species)
                                        is ShopItemPreview.Hat -> app.petEngine.selectOrUnlockAccessory(item.accessory)
                                        is ShopItemPreview.Room -> app.petEngine.selectOrUnlockHabitat(item.habitat)
                                    }
                                    pendingShopItem = null
                                }
                            )
                        }
                    }
                }
            }
        }

        // Offline Secret Code card (hidden until codes are registered)
        if (PetSecretCodeManager.registeredCodes.isNotEmpty()) {
            item {
                var secretCodeInput by remember { mutableStateOf("") }
                var secretFeedback by remember { mutableStateOf<String?>(null) }
                var secretSuccess by remember { mutableStateOf(false) }

                StudioCard {
                    Text("Secret Code", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Have a secret unlock code? Enter it below — verified 100% offline on your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = secretCodeInput,
                            onValueChange = { secretCodeInput = it.take(32) },
                            label = { Text("Secret code") },
                            placeholder = { Text("Enter code...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            modifier = Modifier.heightIn(min = 48.dp),
                            onClick = {
                                when (val res = PetSecretCodeManager.evaluate(secretCodeInput)) {
                                    SecretCodeResult.Empty -> {
                                        secretSuccess = false
                                        secretFeedback = "Enter a code first."
                                    }
                                    SecretCodeResult.Invalid -> {
                                        secretSuccess = false
                                        secretFeedback = "Code not recognized."
                                    }
                                    is SecretCodeResult.Unlocked -> {
                                        secretSuccess = true
                                        secretFeedback = "Unlocked: ${res.entry.label}"
                                        secretCodeInput = ""
                                    }
                                }
                            }
                        ) {
                            Text("Redeem")
                        }
                    }
                    secretFeedback?.let { feedback ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = feedback,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (secretSuccess) successGreen else MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun petAccessibleSuccessColor(): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDark) Color(0xFF4ADE80) else Color(0xFF166534)
}

@Composable
private fun accessiblePetTextColor(species: PetSpecies): Color {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return if (isDark) Color(species.accentArgb) else Color(species.lightAccentArgb)
}

@Composable
private fun StudioShopTile(
    title: String,
    subtitle: String,
    badgeText: String,
    active: Boolean,
    unlocked: Boolean,
    accent: Color,
    activeTextColor: Color,
    stateDesc: String,
    clickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    previewStage: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                when {
                    active -> accent.copy(alpha = 0.16f)
                    unlocked -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.48f)
                }
            )
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) accent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(18.dp)
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = stateDesc
            }
            .clickable(onClickLabel = clickLabel, onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        previewStage()
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        active -> accent.copy(alpha = 0.18f)
                        unlocked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        else -> Color(0xFFFACC15).copy(alpha = 0.16f)
                    }
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = when {
                    active -> activeTextColor
                    unlocked -> MaterialTheme.colorScheme.primary
                    else -> if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFFACC15) else Color(0xFF92400E)
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun StudioCard(content: @Composable () -> Unit) {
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            content()
        }
    }
}
