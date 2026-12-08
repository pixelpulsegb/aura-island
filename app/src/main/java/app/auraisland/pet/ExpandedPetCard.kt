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
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class PetHubTab(val label: String) {
    JUMP("Jump"),
    CARE("Care"),
    SHOP("Shop"),
    STREAKS("Streaks")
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
        mutableStateOf(if (activity.isMilestone) PetHubTab.STREAKS else PetHubTab.JUMP)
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
            PetHubTab.JUMP -> IslandJumpMiniGame(
                petState = petState,
                petEngine = petEngine,
                actionBus = actionBus,
                accent = accent
            )
            PetHubTab.CARE -> PetCarePlaypen(
                petState = petState,
                petEngine = petEngine,
                actionBus = actionBus
            )
            PetHubTab.SHOP -> PetStepShopPanel(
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
                            localCoins += 5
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
                        blinking = phase == JumpGamePhase.GAME_OVER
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

private data class FloatingHeart(var x: Float, var y: Float, var alpha: Float)

/**
 * Plain mutable holder for the Care Playpen — only invalidates Canvas while an interaction
 * (treat drop, fetch ball, or floating hearts) is actively animating!
 */
private class CarePlaypenEngine {
    var petX = 0.5f
    var targetX = 0.5f
    var animTick = 0
    var treatX = -1f
    var treatY = 0f
    var ballX = -1f
    var ballY = 0.3f
    var ballVx = 0f
    var ballVy = 0f
    val hearts = ArrayList<FloatingHeart>(8)
    var frameSignal by mutableLongStateOf(0L)

    fun isActive(): Boolean =
        treatX >= 0f || ballX >= 0f || hearts.isNotEmpty() || abs(targetX - petX) > 0.01f

    fun spawnHearts(cx: Float) {
        for (i in 0 until 4) {
            hearts.add(
                FloatingHeart(
                    x = cx + (i - 1.5f) * 0.05f,
                    y = 0.58f - (i % 2) * 0.08f,
                    alpha = 1f
                )
            )
        }
        frameSignal += 1L
    }
}

@Composable
private fun PetCarePlaypen(
    petState: PetState,
    petEngine: PetEngine,
    actionBus: IslandActionBus
) {
    val playpen = remember { CarePlaypenEngine() }
    var activeLoopTrigger by remember { mutableIntStateOf(0) }
    var statusToast by remember { mutableStateOf("Tap Treat, Headpat, or Fetch") }

    // Only run the 60fps animation loop while a treat, ball, or heart burst is active!
    LaunchedEffect(activeLoopTrigger) {
        if (!playpen.isActive()) return@LaunchedEffect
        while (playpen.isActive()) {
            withFrameNanos { frameTime ->
                playpen.animTick += 1
                if (playpen.treatX >= 0f) {
                    playpen.treatY = (playpen.treatY + 0.032f).coerceAtMost(0.84f)
                    playpen.targetX = playpen.treatX
                    if (abs(playpen.petX - playpen.treatX) < 0.05f && playpen.treatY >= 0.80f) {
                        playpen.treatX = -1f
                        playpen.spawnHearts(playpen.petX)
                        statusToast = "${petState.petName} loved the treat! +20 XP"
                    }
                } else if (playpen.ballX >= 0f) {
                    playpen.ballX += playpen.ballVx
                    playpen.ballY += playpen.ballVy
                    playpen.ballVy += 0.0045f
                    if (playpen.ballY >= 0.84f) {
                        playpen.ballY = 0.84f
                        playpen.ballVy = -playpen.ballVy * 0.58f
                        playpen.ballVx *= 0.84f
                    }
                    if (playpen.ballX > 0.92f || playpen.ballX < 0.08f) {
                        playpen.ballVx = -playpen.ballVx * 0.72f
                        playpen.ballX = playpen.ballX.coerceIn(0.08f, 0.92f)
                    }
                    playpen.targetX = playpen.ballX
                    if (abs(playpen.petX - playpen.ballX) < 0.06f && abs(playpen.ballVx) < 0.012f) {
                        playpen.ballX = -1f
                        petEngine.playFetchComplete()
                        actionBus.emit(IslandAction.PerformHaptic)
                        playpen.spawnHearts(playpen.petX)
                        statusToast = "Good catch! +15 XP"
                    }
                }

                playpen.petX += (playpen.targetX - playpen.petX) * 0.12f

                var i = playpen.hearts.size - 1
                while (i >= 0) {
                    val h = playpen.hearts[i]
                    h.y -= 0.012f
                    h.alpha -= 0.028f
                    if (h.alpha <= 0f) playpen.hearts.removeAt(i)
                    i -= 1
                }
                playpen.frameSignal = frameTime
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(98.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF09090D))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .semantics {
                    contentDescription = "Pet care playpen. $statusToast"
                    role = Role.Button
                }
                .clickable(onClickLabel = "Headpat ${petState.petName}") {
                    petEngine.headpat()
                    actionBus.emit(IslandAction.PerformHaptic)
                    playpen.spawnHearts(playpen.petX)
                    activeLoopTrigger += 1
                    statusToast = "${petState.petName} purrs happily! +5 XP"
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = if (playpen.frameSignal >= 0L) playpen.animTick else 0
                val floorY = size.height - 14.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.18f),
                    start = Offset(12.dp.toPx(), floorY),
                    end = Offset(size.width - 12.dp.toPx(), floorY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                if (playpen.treatX >= 0f) {
                    drawCircle(
                        color = Color(0xFFFBBF24),
                        radius = 5.5.dp.toPx(),
                        center = Offset(playpen.treatX * size.width, playpen.treatY * size.height)
                    )
                }
                if (playpen.ballX >= 0f) {
                    drawCircle(
                        color = Color(0xFF38BDF8),
                        radius = 5.5.dp.toPx(),
                        center = Offset(playpen.ballX * size.width, playpen.ballY * size.height)
                    )
                }

                val isMoving = abs(playpen.targetX - playpen.petX) > 0.02f
                val bounce = if (isMoving) abs(sin(tick * 0.14f)) * 5.dp.toPx() else 0f
                with(PixelPetSprites) {
                    drawPixelPet(
                        species = petState.activeSpecies,
                        accessory = petState.equippedAccessory,
                        centerX = playpen.petX * size.width,
                        bottomY = floorY - bounce,
                        pixelSize = 2.6.dp.toPx(),
                        walkStep = if (isMoving) tick / 6 else 0,
                        flipX = playpen.targetX < playpen.petX
                    )
                }

                for (idx in 0 until playpen.hearts.size) {
                    val h = playpen.hearts[idx]
                    drawCircle(
                        color = Color(0xFFF472B6).copy(alpha = h.alpha.coerceIn(0f, 1f)),
                        radius = 3.5.dp.toPx(),
                        center = Offset(h.x * size.width, h.y * size.height)
                    )
                }
            }

            Text(
                text = statusToast,
                color = Color.White.copy(alpha = 0.70f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Mood / Energy / XP chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PetStatMiniTile("Mood", "${petState.mood}%", Color(0xFFF472B6), Modifier.weight(1f))
            PetStatMiniTile("Energy", "${petState.energy}%", Color(0xFF4ADE80), Modifier.weight(1f))
            PetStatMiniTile("XP", "${petState.xp}/${petState.xpForNextLevel}", Color(0xFFC4B5FD), Modifier.weight(1f))
        }

        // Care action buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PetCareActionPill(
                label = "🍪 Treat (-10)",
                tint = Color(0xFFFACC15),
                modifier = Modifier.weight(1f)
            ) {
                actionBus.emit(IslandAction.PerformHaptic)
                if (petEngine.feedTreat()) {
                    playpen.treatX = 0.18f + Random.nextFloat() * 0.64f
                    playpen.treatY = 0.12f
                    activeLoopTrigger += 1
                    statusToast = "Dropped a tasty treat!"
                } else {
                    statusToast = "Need 10 coins — walk or play Jump"
                }
            }
            PetCareActionPill(
                label = "💖 Headpat",
                tint = Color(0xFFF472B6),
                modifier = Modifier.weight(1f)
            ) {
                actionBus.emit(IslandAction.PerformHaptic)
                petEngine.headpat()
                playpen.spawnHearts(playpen.petX)
                activeLoopTrigger += 1
                statusToast = "${petState.petName} loves headpats! +5 XP"
            }
            PetCareActionPill(
                label = "🎾 Fetch",
                tint = Color(0xFF38BDF8),
                modifier = Modifier.weight(1f)
            ) {
                actionBus.emit(IslandAction.PerformHaptic)
                playpen.ballX = if (playpen.petX > 0.5f) 0.85f else 0.15f
                playpen.ballY = 0.25f
                playpen.ballVx = if (playpen.petX > 0.5f) -0.026f else 0.026f
                playpen.ballVy = -0.025f
                activeLoopTrigger += 1
                statusToast = "Go get it, ${petState.petName}!"
            }
        }
    }
}

@Composable
private fun PetStatMiniTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
        Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun PetCareActionPill(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.18f))
            .border(1.dp, tint.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun PetStepShopPanel(
    petState: PetState,
    petEngine: PetEngine,
    actionBus: IslandActionBus,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "100 steps = +5 🪙 & +10 XP",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 11.sp
            )
            Text(
                text = "${"%,d".format(petState.todaySteps)} / ${"%,d".format(petState.dailyStepGoal)}",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Species strip
        Text("Pixel Companions", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PetSpecies.entries.forEach { species ->
                val unlocked = species in petState.unlockedSpecies
                val active = petState.activeSpecies == species
                val speciesAccent = Color(species.accentArgb)
                val speciesStateDesc = when {
                    active -> "Active companion"
                    unlocked -> "Unlocked"
                    else -> "Locked, ${species.unlockCostCoins} coins"
                }
                Column(
                    modifier = Modifier
                        .width(86.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (active) speciesAccent.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.07f)
                        )
                        .border(
                            1.dp,
                            if (active) speciesAccent else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(14.dp)
                        )
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            stateDescription = speciesStateDesc
                        }
                        .clickable(
                            onClickLabel = when {
                                active -> "Already active"
                                unlocked -> "Select ${species.defaultName}"
                                else -> "Unlock ${species.defaultName}"
                            }
                        ) {
                            actionBus.emit(IslandAction.PerformHaptic)
                            petEngine.selectOrUnlockSpecies(species)
                        }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PixelPetSpriteView(
                        species = species,
                        accessory = if (active) petState.equippedAccessory else PetAccessory.NONE,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = species.defaultName,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = when {
                            active -> "Active"
                            unlocked -> "Select"
                            else -> "🪙 ${species.unlockCostCoins}"
                        },
                        color = if (active) speciesAccent else Color(0xFFFACC15),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Accessories strip
        Text("Hats & Accessories", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PetAccessory.entries.forEach { acc ->
                val unlocked = acc in petState.unlockedAccessories
                val equipped = petState.equippedAccessory == acc
                val accStateDesc = when {
                    equipped -> "Equipped"
                    unlocked -> "Unlocked"
                    else -> "Locked, ${acc.costCoins} coins"
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (equipped) accent.copy(alpha = 0.24f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            1.dp,
                            if (equipped) accent else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(14.dp)
                        )
                        .semantics(mergeDescendants = true) {
                            role = Role.Button
                            stateDescription = accStateDesc
                        }
                        .clickable(
                            onClickLabel = when {
                                equipped -> "Already equipped"
                                unlocked -> "Equip ${acc.displayName}"
                                else -> "Unlock ${acc.displayName}"
                            }
                        ) {
                            actionBus.emit(IslandAction.PerformHaptic)
                            petEngine.selectOrUnlockAccessory(acc)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "${acc.emoji} ${acc.displayName}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = when {
                            equipped -> "On"
                            unlocked -> "Wear"
                            else -> "🪙${acc.costCoins}"
                        },
                        color = if (equipped) accent else Color(0xFFFACC15),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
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
