package app.auraisland.pet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.auraisland.core.engine.IslandAction
import app.auraisland.core.engine.IslandActionBus
import app.auraisland.core.engine.IslandStateEngine
import app.auraisland.core.model.IslandActivity
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class PetHubTab(val label: String) {
    ROOM("Room"),
    GAMES("Games"),
    GEAR("Shop"),
    STREAKS("Streaks")
}

private enum class PetMiniGameChoice(val label: String) {
    JUMP("🏃 Jump"),
    CATCH("🍎 Catch"),
    STARS("⭐ Stars")
}

@Composable
fun ExpandedPetCard(
    activity: IslandActivity.Pet,
    petEngine: PetEngine,
    stateEngine: IslandStateEngine,
    actionBus: IslandActionBus
) {
    val petState by petEngine.state.collectAsStateWithLifecycle()
    val accent = remember(petState.activeSpecies) { Color(petState.activeSpecies.accentArgb) }
    var selectedTab by remember(activity.isMilestone) {
        mutableStateOf(if (activity.isMilestone) PetHubTab.STREAKS else PetHubTab.ROOM)
    }
    var selectedGame by remember { mutableStateOf(PetMiniGameChoice.JUMP) }

    LaunchedEffect(Unit) {
        petEngine.refreshCareState()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Optional golden milestone celebration banner
        if (activity.isMilestone && activity.milestoneTitle.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFACC15).copy(alpha = 0.16f))
                    .border(1.dp, Color(0xFFFACC15).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "🏆 ${activity.milestoneTitle}",
                        color = Color(0xFFFDE047),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (activity.milestoneSubtitle.isNotBlank()) {
                        Text(
                            text = activity.milestoneSubtitle,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (activity.bonusCoins > 0) {
                    Text(
                        text = "+${activity.bonusCoins} 🪙",
                        color = Color(0xFF4ADE80),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Header: Pet Avatar + Name/Lv + Coins/Steps + Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black)
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                PixelPetSpriteView(
                    species = petState.activeSpecies,
                    accessory = petState.equippedAccessory,
                    visualStyle = petState.visualStyle,
                    modifier = Modifier.size(30.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${petState.petName} • Lv.${petState.level}",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "🪙 ${petState.coins}",
                        color = Color(0xFFFACC15),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${"%,d".format(petState.todaySteps)} 🐾",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            IconButton(
                onClick = {
                    actionBus.emit(IslandAction.PerformHaptic)
                    stateEngine.collapse()
                },
                modifier = Modifier.size(48.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close pet card",
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 4-tab pill selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PetHubTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (isSelected) accent.copy(alpha = 0.28f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) accent else Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .selectable(
                            selected = isSelected,
                            role = Role.Tab,
                            onClick = {
                                actionBus.emit(IslandAction.PerformHaptic)
                                selectedTab = tab
                            }
                        )
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        // Active tab body
        when (selectedTab) {
            PetHubTab.ROOM -> CozyPetRoomView(
                petState = petState,
                petEngine = petEngine,
                onHaptic = { actionBus.emit(IslandAction.PerformHaptic) },
                darkSurface = true,
                compact = true
            )
            PetHubTab.GAMES -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PetMiniGameChoice.entries.forEach { gameChoice ->
                        val gameSelected = selectedGame == gameChoice
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (gameSelected) accent.copy(alpha = 0.24f)
                                    else Color.White.copy(alpha = 0.07f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (gameSelected) accent else Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .selectable(
                                    selected = gameSelected,
                                    role = Role.Tab,
                                    onClick = {
                                        actionBus.emit(IslandAction.PerformHaptic)
                                        selectedGame = gameChoice
                                    }
                                )
                                .padding(horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = gameChoice.label,
                                color = if (gameSelected) Color.White else Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                fontWeight = if (gameSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
                when (selectedGame) {
                    PetMiniGameChoice.JUMP -> IslandJumpMiniGame(
                        petState = petState,
                        petEngine = petEngine,
                        actionBus = actionBus,
                        accent = accent
                    )
                    PetMiniGameChoice.CATCH -> SnackCatchMiniGame(
                        petState = petState,
                        petEngine = petEngine,
                        actionBus = actionBus,
                        accent = accent
                    )
                    PetMiniGameChoice.STARS -> StarTapMiniGame(
                        petState = petState,
                        petEngine = petEngine,
                        actionBus = actionBus,
                        accent = accent
                    )
                }
            }
            PetHubTab.GEAR -> PetStepShopPanel(
                petState = petState,
                petEngine = petEngine,
                actionBus = actionBus,
                accent = accent
            )
            PetHubTab.STREAKS -> PetStreaksPanel(
                petState = petState,
                accent = accent
            )
        }
    }
}

private data class JumpObstacle(
    var x: Float,
    val isCoin: Boolean
)

private enum class JumpGamePhase {
    READY,
    RUNNING,
    GAME_OVER
}

/**
 * Plain non-Compose mutable state holder read ONLY inside Canvas draw scope so the game runs
 * at silky-smooth 60-120fps with ZERO per-frame recompositions of the expanded card!
 */
private class JumpCanvasEngine {
    var playerY = 0f
    var playerVy = 0f
    var animTick = 0
    val obstacles = ArrayList<JumpObstacle>(6)
    var frameSignal by mutableLongStateOf(0L)

    fun reset() {
        playerY = 0f
        playerVy = 0f
        animTick = 0
        obstacles.clear()
        obstacles.add(JumpObstacle(x = 1.18f, isCoin = false))
        obstacles.add(JumpObstacle(x = 1.72f, isCoin = true))
        frameSignal += 1L
    }
}

@Composable
private fun IslandJumpMiniGame(
    petState: PetState,
    petEngine: PetEngine,
    actionBus: IslandActionBus,
    accent: Color
) {
    val game = remember { JumpCanvasEngine() }
    var phase by remember { mutableStateOf(JumpGamePhase.READY) }
    var score by remember { mutableIntStateOf(0) }
    var runCoins by remember { mutableIntStateOf(0) }

    fun triggerJumpOrStart() {
        actionBus.emit(IslandAction.PerformHaptic)
        when (phase) {
            JumpGamePhase.READY, JumpGamePhase.GAME_OVER -> {
                score = 0
                runCoins = 0
                game.reset()
                phase = JumpGamePhase.RUNNING
            }
            JumpGamePhase.RUNNING -> {
                if (game.playerY >= -0.02f) {
                    game.playerVy = -0.056f
                }
            }
        }
    }

    LaunchedEffect(phase) {
        if (phase != JumpGamePhase.RUNNING) return@LaunchedEffect
        var lastFrame = 0L
        var localScore = 0
        var localCoins = 0
        while (phase == JumpGamePhase.RUNNING) {
            withFrameNanos { frameTime ->
                val dt = if (lastFrame == 0L) 1f else ((frameTime - lastFrame) / 16_666_666f).coerceIn(0.4f, 2.2f)
                lastFrame = frameTime
                game.animTick += 1

                game.playerY += game.playerVy * dt
                game.playerVy += 0.0038f * dt
                if (game.playerY > 0f) {
                    game.playerY = 0f
                    game.playerVy = 0f
                }

                val speed = (0.0115f + (localScore * 0.00018f).coerceAtMost(0.008f)) * dt
                var i = game.obstacles.size - 1
                var crashed = false
                while (i >= 0) {
                    val obs = game.obstacles[i]
                    obs.x -= speed
                    if (obs.x < -0.10f) {
                        game.obstacles.removeAt(i)
                        if (!obs.isCoin) {
                            localScore += 1
                            score = localScore
                        }
                    } else {
                        val dx = abs(obs.x - 0.18f)
                        if (!obs.isCoin && dx < 0.055f && game.playerY > -0.17f) {
                            crashed = true
                            break
                        } else if (obs.isCoin && dx < 0.068f && game.playerY < -0.10f) {
                            game.obstacles.removeAt(i)
                            localCoins += 2
                            localScore += 2
                            runCoins = localCoins
                            score = localScore
                            actionBus.emit(IslandAction.PerformHaptic)
                        }
                    }
                    i -= 1
                }

                if (crashed) {
                    phase = JumpGamePhase.GAME_OVER
                    actionBus.emit(IslandAction.PerformHaptic)
                    petEngine.recordJumpGameResult(score = localScore, coinsCollected = localCoins)
                } else {
                    var rightmost = 0f
                    for (j in 0 until game.obstacles.size) {
                        val ox = game.obstacles[j].x
                        if (ox > rightmost) rightmost = ox
                    }
                    if (rightmost < 0.62f) {
                        val spawnCoin = Random.nextFloat() < 0.42f
                        val gap = 0.45f + Random.nextFloat() * 0.30f
                        game.obstacles.add(JumpObstacle(x = 1.05f + gap * 0.3f, isCoin = spawnCoin))
                    }
                }
                game.frameSignal = frameTime
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF09090D))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .semantics {
                    contentDescription = "Island Jump mini-game, score $score, high score ${maxOf(petState.jumpHighScore, score)}. Tap to start or jump"
                    role = Role.Button
                }
                .pointerInput(Unit) {
                    detectTapGestures { triggerJumpOrStart() }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Reading frameSignal strictly inside draw scope avoids parent recompositions!
                val tick = if (game.frameSignal >= 0L) game.animTick else 0
                val groundY = size.height - 18.dp.toPx()

                for (i in 0 until 7) {
                    val sx = ((i * 63f - tick * 0.6f) % size.width + size.width) % size.width
                    val sy = 14.dp.toPx() + (i % 3) * 16.dp.toPx()
                    drawCircle(Color.White.copy(alpha = 0.20f), radius = 1.3.dp.toPx(), center = Offset(sx, sy))
                }
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(10.dp.toPx(), groundY),
                    end = Offset(size.width - 10.dp.toPx(), groundY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                for (idx in 0 until game.obstacles.size) {
                    val obs = game.obstacles[idx]
                    val ox = obs.x * size.width
                    if (!obs.isCoin) {
                        val cw = 11.dp.toPx()
                        val ch = 22.dp.toPx()
                        drawRoundRect(
                            color = Color(0xFF4ADE80),
                            topLeft = Offset(ox - cw / 2f, groundY - ch),
                            size = Size(cw, ch),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF22C55E),
                            topLeft = Offset(ox - cw, groundY - ch * 0.72f),
                            size = Size(cw * 0.55f, 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color(0xFF22C55E),
                            topLeft = Offset(ox + cw * 0.45f, groundY - ch * 0.58f),
                            size = Size(cw * 0.55f, 4.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    } else {
                        val bob = sin(tick * 0.16f) * 3.dp.toPx()
                        val cy = groundY - 38.dp.toPx() + bob
                        drawCircle(
                            color = Color(0xFFFACC15).copy(alpha = 0.28f),
                            radius = 10.dp.toPx(),
                            center = Offset(ox, cy)
                        )
                        drawCircle(
                            color = Color(0xFFFACC15),
                            radius = 6.dp.toPx(),
                            center = Offset(ox, cy)
                        )
                    }
                }

                val pxSize = 2.3.dp.toPx()
                val petBottom = groundY + game.playerY * size.height
                with(PixelPetSprites) {
                    drawPixelPet(
                        species = petState.activeSpecies,
                        accessory = petState.equippedAccessory,
                        centerX = size.width * 0.18f,
                        bottomY = petBottom,
                        pixelSize = pxSize,
                        walkStep = if (phase == JumpGamePhase.RUNNING) tick / 5 else 0,
                        sleeping = false,
                        blinking = phase == JumpGamePhase.GAME_OVER,
                        visualStyle = petState.visualStyle
                    )
                }
            }

            if (phase == JumpGamePhase.READY) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Tap to play",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (runCoins > 0) {
                    Text(
                        text = "+$runCoins 🪙",
                        color = Color(0xFFFACC15),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "SCORE $score  HI ${maxOf(petState.jumpHighScore, score)}",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when (phase) {
                    JumpGamePhase.READY -> "High score: ${petState.jumpHighScore}"
                    JumpGamePhase.RUNNING -> "Dodge cacti & grab coins"
                    JumpGamePhase.GAME_OVER -> "Score $score • +$runCoins 🪙"
                },
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { triggerJumpOrStart() },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = when (phase) {
                        JumpGamePhase.READY -> "Play"
                        JumpGamePhase.RUNNING -> "Jump"
                        JumpGamePhase.GAME_OVER -> "Retry"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PetStepShopPanel(
    petState: PetState,
    petEngine: PetEngine,
    actionBus: IslandActionBus,
    accent: Color
) {
    var selectedShelf by remember { mutableStateOf(PetShopShelf.PETS) }
    var pendingPreview by remember { mutableStateOf<ShopItemPreview?>(null) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            tick += 1
            delay(240L)
        }
    }

    pendingPreview?.let { item ->
        ShopPreviewConfirmPanel(
            item = item,
            petState = petState,
            tick = tick,
            darkSurface = true,
            onSetVisualStyle = { style ->
                actionBus.emit(IslandAction.PerformHaptic)
                petEngine.setVisualStyle(style)
            },
            onCancel = {
                actionBus.emit(IslandAction.PerformHaptic)
                pendingPreview = null
            },
            onConfirmBuy = {
                actionBus.emit(IslandAction.PerformHaptic)
                when (item) {
                    is ShopItemPreview.Companion -> petEngine.selectOrUnlockSpecies(item.species)
                    is ShopItemPreview.Hat -> petEngine.selectOrUnlockAccessory(item.accessory)
                    is ShopItemPreview.Room -> petEngine.selectOrUnlockHabitat(item.habitat)
                }
                pendingPreview = null
            }
        )
        return
    }

    val sortedSpecies = remember(PetSpecies.entries) {
        PetSpecies.entries.sortedWith(compareBy({ it.unlockCostCoins > 0 }, { it.unlockCostCoins }))
    }
    val sortedHats = remember {
        PetAccessory.entries.sortedWith(compareBy({ it.costCoins > 0 }, { it.costCoins }))
    }
    val sortedRooms = remember {
        PetHabitat.entries.sortedWith(compareBy({ it.costCoins > 0 }, { it.costCoins }))
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Rate bar + Pixel / Real style switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "100 steps = +${PetEngine.COINS_PER_100_STEPS} 🪙 • ${"%,d".format(petState.todaySteps)}/${"%,d".format(petState.dailyStepGoal)}",
                    color = Color.White.copy(alpha = 0.80f),
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                PetVisualStyle.entries.forEach { style ->
                    val selectedStyle = petState.visualStyle == style
                    Box(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selectedStyle) accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f))
                            .border(
                                width = 1.dp,
                                color = if (selectedStyle) accent else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .selectable(
                                selected = selectedStyle,
                                role = Role.RadioButton,
                                onClick = {
                                    actionBus.emit(IslandAction.PerformHaptic)
                                    petEngine.setVisualStyle(style)
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = style.label,
                            color = if (selectedStyle) Color.White else Color.White.copy(alpha = 0.76f),
                            fontSize = 11.sp,
                            fontWeight = if (selectedStyle) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // 3-Shelf Switcher (Pets | Hats | Rooms)
        ShopShelfTabStrip(
            selectedShelf = selectedShelf,
            accent = accent,
            darkSurface = true,
            onSelectShelf = { shelf ->
                actionBus.emit(IslandAction.PerformHaptic)
                selectedShelf = shelf
            }
        )

        // Shelf Visual Card Carousel (locked items open Try-On Preview + Confirm Buy!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (selectedShelf) {
                PetShopShelf.PETS -> {
                    sortedSpecies.forEach { species ->
                        val unlocked = species in petState.unlockedSpecies
                        val active = petState.activeSpecies == species
                        val spAccent = Color(species.accentArgb)
                        OverlayShopTile(
                            widthDp = 92,
                            label = species.defaultName,
                            statusText = when {
                                active -> "Active ✓"
                                unlocked -> "Select"
                                else -> "🔒 🪙${species.unlockCostCoins}"
                            },
                            active = active,
                            accent = spAccent,
                            stateDesc = when {
                                active -> "Active companion"
                                unlocked -> "Unlocked"
                                else -> "Locked, preview ${species.defaultName} for ${species.unlockCostCoins} coins"
                            },
                            clickLabel = when {
                                active -> "Already active"
                                unlocked -> "Select ${species.defaultName}"
                                else -> "Preview ${species.defaultName}"
                            },
                            onClick = {
                                actionBus.emit(IslandAction.PerformHaptic)
                                if (unlocked) {
                                    petEngine.selectOrUnlockSpecies(species)
                                } else {
                                    pendingPreview = ShopItemPreview.Companion(species)
                                }
                            }
                        ) {
                            PixelPetSpriteView(
                                species = species,
                                accessory = if (active) petState.equippedAccessory else PetAccessory.NONE,
                                walkStep = tick,
                                blinking = tick % 20 == 0,
                                visualStyle = petState.visualStyle,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                PetShopShelf.HATS -> {
                    sortedHats.forEach { acc ->
                        val unlocked = acc in petState.unlockedAccessories
                        val equipped = petState.equippedAccessory == acc
                        OverlayShopTile(
                            widthDp = 96,
                            label = acc.displayName,
                            statusText = when {
                                equipped -> "On ✓"
                                unlocked -> "Wear"
                                else -> "🔒 🪙${acc.costCoins}"
                            },
                            active = equipped,
                            accent = accent,
                            stateDesc = when {
                                equipped -> "Equipped"
                                unlocked -> "Owned"
                                else -> "Locked, preview ${acc.displayName} for ${acc.costCoins} coins"
                            },
                            clickLabel = when {
                                equipped -> "Unequip ${acc.displayName}"
                                unlocked -> "Equip ${acc.displayName}"
                                else -> "Preview ${acc.displayName}"
                            },
                            onClick = {
                                actionBus.emit(IslandAction.PerformHaptic)
                                if (unlocked) {
                                    petEngine.selectOrUnlockAccessory(acc)
                                } else {
                                    pendingPreview = ShopItemPreview.Hat(acc)
                                }
                            }
                        ) {
                            PixelPetSpriteView(
                                species = petState.activeSpecies,
                                accessory = acc,
                                walkStep = tick,
                                blinking = tick % 20 == 0,
                                visualStyle = petState.visualStyle,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                PetShopShelf.ROOMS -> {
                    sortedRooms.forEach { hab ->
                        val unlocked = hab in petState.unlockedHabitats
                        val active = petState.activeHabitat == hab
                        OverlayShopTile(
                            widthDp = 122,
                            label = "${hab.emoji} ${hab.displayName}",
                            statusText = when {
                                active -> "Active ✓"
                                unlocked -> "Use Room"
                                else -> "🔒 🪙${hab.costCoins}"
                            },
                            active = active,
                            accent = accent,
                            stateDesc = when {
                                active -> "Active room"
                                unlocked -> "Owned"
                                else -> "Locked, preview ${hab.displayName} for ${hab.costCoins} coins"
                            },
                            clickLabel = when {
                                active -> "Already active"
                                unlocked -> "Select ${hab.displayName}"
                                else -> "Preview ${hab.displayName}"
                            },
                            onClick = {
                                actionBus.emit(IslandAction.PerformHaptic)
                                if (unlocked) {
                                    petEngine.selectOrUnlockHabitat(hab)
                                } else {
                                    pendingPreview = ShopItemPreview.Room(hab)
                                }
                            }
                        ) {
                            HabitatPreviewCanvas(
                                habitat = hab,
                                species = petState.activeSpecies,
                                accessory = petState.equippedAccessory,
                                visualStyle = petState.visualStyle,
                                tick = tick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayShopTile(
    widthDp: Int,
    label: String,
    statusText: String,
    active: Boolean,
    accent: Color,
    stateDesc: String,
    clickLabel: String,
    onClick: () -> Unit,
    previewStage: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .width(widthDp.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) accent.copy(alpha = 0.22f)
                else Color.White.copy(alpha = 0.08f)
            )
            .border(
                width = if (active) 1.5.dp else 1.dp,
                color = if (active) accent else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp)
            )
            .semantics(mergeDescendants = true) {
                role = Role.Button
                stateDescription = stateDesc
            }
            .clickable(onClickLabel = clickLabel, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center
        ) {
            previewStage()
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = statusText,
            color = if (active) accent else Color(0xFFFACC15),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun PetStreaksPanel(
    petState: PetState,
    accent: Color
) {
    val today = remember(petState.todayEpochDay) { LocalDate.ofEpochDay(petState.todayEpochDay) }
    val pastByDay = remember(petState.recentDays) { petState.recentDays.associateBy { it.epochDay } }

    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        // Streak header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "🔥 ${petState.currentStreakDays}-Day Step Streak",
                    color = Color(0xFFFACC15),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Best: ${petState.bestStreakDays}d • Goal: ${"%,d".format(petState.dailyStepGoal)} steps",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp
                )
            }
            Text(
                text = "${(petState.dailyGoalProgressFraction * 100).toInt()}%",
                color = accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        LinearProgressIndicator(
            progress = { petState.dailyGoalProgressFraction },
            color = accent,
            trackColor = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
        )

        // 7-day rolling strip (last 6 days + today)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (offset in 6 downTo 0) {
                val date = today.minusDays(offset.toLong())
                val epoch = date.toEpochDay()
                val dayLetter = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                val isToday = offset == 0
                val reached = if (isToday) {
                    petState.todaySteps >= petState.dailyStepGoal
                } else {
                    pastByDay[epoch]?.goalReached == true
                }
                val cellText = when {
                    reached -> "✓"
                    isToday -> "${(petState.dailyGoalProgressFraction * 100).toInt()}%"
                    else -> "·"
                }
                val bg = when {
                    reached -> Color(0xFF4ADE80).copy(alpha = 0.22f)
                    isToday -> accent.copy(alpha = 0.22f)
                    else -> Color.White.copy(alpha = 0.06f)
                }
                val stroke = when {
                    reached -> Color(0xFF4ADE80).copy(alpha = 0.50f)
                    isToday -> accent.copy(alpha = 0.65f)
                    else -> Color.White.copy(alpha = 0.10f)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(1.dp, stroke, RoundedCornerShape(10.dp))
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(dayLetter, color = Color.White.copy(alpha = 0.78f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = cellText,
                        color = if (reached) Color(0xFF4ADE80) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Daily milestone progress badges (replaces test button with clean real progress)
        val milestones = remember(petState.dailyStepGoal) {
            listOf(
                2_500 to "2.5k",
                5_000 to "5k",
                petState.dailyStepGoal to "Goal",
                10_000 to "10k"
            ).distinctBy { it.first }.sortedBy { it.first }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            milestones.forEach { (threshold, label) ->
                val hit = petState.todaySteps >= threshold
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (hit) Color(0xFF4ADE80).copy(alpha = 0.18f)
                            else Color.White.copy(alpha = 0.06f)
                        )
                        .border(
                            1.dp,
                            if (hit) Color(0xFF4ADE80).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (hit) "✓ $label" else label,
                        color = if (hit) Color(0xFF4ADE80) else Color.White.copy(alpha = 0.74f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
