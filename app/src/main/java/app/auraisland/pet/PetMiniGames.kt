package app.auraisland.pet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.auraisland.core.engine.IslandAction
import app.auraisland.core.engine.IslandActionBus
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class MiniGamePhase {
    READY,
    RUNNING,
    GAME_OVER
}

private enum class FallingItemKind {
    SNACK,
    GOLDEN_STAR,
    SMELLY_BOOT
}

private data class FallingDrop(
    var x: Float,
    var y: Float,
    val speedY: Float,
    val kind: FallingItemKind
)

private class SnackCatchCanvasEngine {
    var petX = 0.50f
    var targetX = 0.50f
    var facingLeft = false
    var animTick = 0
    var lives = 3
    var spawnTimer = 0f
    val drops = ArrayList<FallingDrop>(10)
    var frameSignal by mutableLongStateOf(0L)

    fun reset() {
        petX = 0.50f
        targetX = 0.50f
        facingLeft = false
        animTick = 0
        lives = 3
        spawnTimer = 0.2f
        drops.clear()
        frameSignal += 1L
    }
}

/**
 * Mini-Game 2 — Snack Catch: glide your pet left/right to catch snacks & stars while dodging smelly boots.
 */
@Composable
fun SnackCatchMiniGame(
    petState: PetState,
    petEngine: PetEngine,
    actionBus: IslandActionBus,
    accent: Color
) {
    val game = remember { SnackCatchCanvasEngine() }
    var phase by remember { mutableStateOf(MiniGamePhase.READY) }
    var score by remember { mutableIntStateOf(0) }
    var runCoins by remember { mutableIntStateOf(0) }
    var livesLeft by remember { mutableIntStateOf(3) }

    fun startOrReset() {
        actionBus.emit(IslandAction.PerformHaptic)
        score = 0
        runCoins = 0
        livesLeft = 3
        game.reset()
        phase = MiniGamePhase.RUNNING
    }

    fun moveStep(delta: Float) {
        if (phase != MiniGamePhase.RUNNING) return
        game.targetX = (game.targetX + delta).coerceIn(0.10f, 0.90f)
        game.facingLeft = delta < 0f
    }

    LaunchedEffect(phase) {
        if (phase != MiniGamePhase.RUNNING) return@LaunchedEffect
        var lastFrame = 0L
        var localScore = 0
        var localCoins = 0
        var localLives = 3
        while (phase == MiniGamePhase.RUNNING) {
            withFrameNanos { frameTime ->
                val dt = if (lastFrame == 0L) 1f else ((frameTime - lastFrame) / 16_666_666f).coerceIn(0.4f, 2.2f)
                lastFrame = frameTime
                game.animTick += 1

                val dx = game.targetX - game.petX
                if (abs(dx) > 0.005f) {
                    game.petX = (game.petX + dx * 0.22f * dt).coerceIn(0.10f, 0.90f)
                    game.facingLeft = dx < 0f
                }

                game.spawnTimer -= 0.022f * dt
                if (game.spawnTimer <= 0f) {
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.56f -> FallingItemKind.SNACK
                        roll < 0.74f -> FallingItemKind.GOLDEN_STAR
                        else -> FallingItemKind.SMELLY_BOOT
                    }
                    val speedBoost = (localScore * 0.000045f).coerceAtMost(0.006f)
                    game.drops.add(
                        FallingDrop(
                            x = 0.12f + Random.nextFloat() * 0.76f,
                            y = -0.05f,
                            speedY = (0.0095f + Random.nextFloat() * 0.0045f + speedBoost),
                            kind = kind
                        )
                    )
                    game.spawnTimer = (0.78f - (localScore * 0.0012f)).coerceIn(0.36f, 0.78f)
                }

                var i = game.drops.size - 1
                var ended = false
                while (i >= 0) {
                    val d = game.drops[i]
                    d.y += d.speedY * dt
                    val hitPet = d.y in 0.70f..0.90f && abs(d.x - game.petX) < 0.105f
                    if (hitPet) {
                        game.drops.removeAt(i)
                        when (d.kind) {
                            FallingItemKind.SNACK -> {
                                localScore += 10
                                localCoins += 2
                                score = localScore
                                runCoins = localCoins
                                actionBus.emit(IslandAction.PerformHaptic)
                            }
                            FallingItemKind.GOLDEN_STAR -> {
                                localScore += 20
                                localCoins += 4
                                score = localScore
                                runCoins = localCoins
                                actionBus.emit(IslandAction.PerformHaptic)
                            }
                            FallingItemKind.SMELLY_BOOT -> {
                                localLives -= 1
                                livesLeft = localLives.coerceAtLeast(0)
                                actionBus.emit(IslandAction.PerformHaptic)
                                if (localLives <= 0) {
                                    ended = true
                                }
                            }
                        }
                    } else if (d.y > 1.05f) {
                        game.drops.removeAt(i)
                    }
                    i -= 1
                }

                if (ended) {
                    phase = MiniGamePhase.GAME_OVER
                    petEngine.recordCatchGameResult(score = localScore, coinsCollected = localCoins)
                }
                game.frameSignal = frameTime
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0A0D18))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .semantics {
                    contentDescription = "Snack Catch mini-game, score $score, high score ${maxOf(petState.catchHighScore, score)}"
                    role = Role.Button
                }
                .pointerInput(phase) {
                    detectTapGestures { offset ->
                        if (phase != MiniGamePhase.RUNNING) {
                            startOrReset()
                        } else {
                            val tapNorm = (offset.x / size.width.toFloat()).coerceIn(0.10f, 0.90f)
                            game.targetX = tapNorm
                        }
                    }
                }
                .pointerInput(phase) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        if (phase == MiniGamePhase.RUNNING && size.width > 0) {
                            moveStep(dragAmount.x / size.width.toFloat())
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = if (game.frameSignal >= 0L) game.animTick else 0
                val w = size.width
                val h = size.height
                val groundY = h - 14.dp.toPx()

                // Soft starry sky dots
                for (i in 0 until 6) {
                    val sx = (w * (0.12f + i * 0.16f))
                    val sy = 14.dp.toPx() + (i % 2) * 14.dp.toPx()
                    drawCircle(Color.White.copy(alpha = 0.18f), radius = 1.2.dp.toPx(), center = Offset(sx, sy))
                }
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(10.dp.toPx(), groundY),
                    end = Offset(w - 10.dp.toPx(), groundY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Falling items
                for (idx in 0 until game.drops.size) {
                    val d = game.drops[idx]
                    val dx = d.x * w
                    val dy = d.y * h
                    when (d.kind) {
                        FallingItemKind.SNACK -> {
                            drawCircle(Color(0xFFFB7185), radius = 5.5.dp.toPx(), center = Offset(dx, dy))
                            drawRect(Color(0xFF4ADE80), Offset(dx - 1.dp.toPx(), dy - 7.5.dp.toPx()), Size(2.5.dp.toPx(), 2.5.dp.toPx()))
                        }
                        FallingItemKind.GOLDEN_STAR -> {
                            drawCircle(Color(0xFFFACC15).copy(alpha = 0.28f), radius = 9.dp.toPx(), center = Offset(dx, dy))
                            drawRect(Color(0xFFFACC15), Offset(dx - 4.5.dp.toPx(), dy - 4.5.dp.toPx()), Size(9.dp.toPx(), 9.dp.toPx()))
                        }
                        FallingItemKind.SMELLY_BOOT -> {
                            drawRoundRect(
                                color = Color(0xFF78350F),
                                topLeft = Offset(dx - 5.dp.toPx(), dy - 5.dp.toPx()),
                                size = Size(8.dp.toPx(), 9.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                            drawRoundRect(
                                color = Color(0xFF92400E),
                                topLeft = Offset(dx - 5.dp.toPx(), dy + 1.dp.toPx()),
                                size = Size(12.dp.toPx(), 4.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }

                // Player pet
                val isMoving = abs(game.targetX - game.petX) > 0.02f
                with(PixelPetSprites) {
                    drawPixelPet(
                        species = petState.activeSpecies,
                        accessory = petState.equippedAccessory,
                        centerX = game.petX * w,
                        bottomY = groundY,
                        pixelSize = 2.3.dp.toPx(),
                        walkStep = if (isMoving && phase == MiniGamePhase.RUNNING) tick / 4 else 0,
                        sleeping = false,
                        blinking = phase == MiniGamePhase.GAME_OVER,
                        flipX = game.facingLeft,
                        visualStyle = petState.visualStyle
                    )
                }
            }

            if (phase == MiniGamePhase.READY) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.74f))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Tap or drag to catch snacks",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "❤".repeat(livesLeft.coerceAtLeast(0)) + "♡".repeat((3 - livesLeft).coerceAtLeast(0)),
                    color = Color(0xFFFB7185),
                    fontSize = 11.sp
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (runCoins > 0) {
                    Text("+$runCoins 🪙", color = Color(0xFFFACC15), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "SCORE $score  HI ${maxOf(petState.catchHighScore, score)}",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Bottom controls (>= 48dp accessible height)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClickLabel = "Move left") { moveStep(-0.18f) },
                contentAlignment = Alignment.Center
            ) {
                Text("◀ Left", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.09f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClickLabel = "Move right") { moveStep(0.18f) },
                contentAlignment = Alignment.Center
            ) {
                Text("Right ▶", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = { startOrReset() },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = when (phase) {
                        MiniGamePhase.READY -> "Play"
                        MiniGamePhase.RUNNING -> "Reset"
                        MiniGamePhase.GAME_OVER -> "Retry"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class StarTarget(
    val x: Float,
    val y: Float,
    var ttl: Float,
    val isComet: Boolean
)

private class StarTapCanvasEngine {
    var animTick = 0
    var hopFrames = 0
    var spawnCooldown = 0.15f
    var timeRemainingSec = 20f
    var runScore = 0
    var runCoins = 0
    val stars = ArrayList<StarTarget>(8)
    var frameSignal by mutableLongStateOf(0L)

    fun reset() {
        animTick = 0
        hopFrames = 0
        spawnCooldown = 0.10f
        timeRemainingSec = 20f
        runScore = 0
        runCoins = 0
        stars.clear()
        frameSignal += 1L
    }
}

/**
 * Mini-Game 3 — Star Tap: tap glowing pixel stars and rare comets before they fade over 20s!
 */
@Composable
fun StarTapMiniGame(
    petState: PetState,
    petEngine: PetEngine,
    actionBus: IslandActionBus,
    accent: Color
) {
    val game = remember { StarTapCanvasEngine() }
    var phase by remember { mutableStateOf(MiniGamePhase.READY) }
    var score by remember { mutableIntStateOf(0) }
    var runCoins by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(20) }

    fun startRound() {
        actionBus.emit(IslandAction.PerformHaptic)
        score = 0
        runCoins = 0
        secondsLeft = 20
        game.reset()
        phase = MiniGamePhase.RUNNING
    }

    LaunchedEffect(phase) {
        if (phase != MiniGamePhase.RUNNING) return@LaunchedEffect
        var lastFrame = 0L
        while (phase == MiniGamePhase.RUNNING) {
            withFrameNanos { frameTime ->
                val elapsedSec = if (lastFrame == 0L) 0.016f else ((frameTime - lastFrame) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastFrame = frameTime
                game.animTick += 1
                if (game.hopFrames > 0) game.hopFrames -= 1

                game.timeRemainingSec = (game.timeRemainingSec - elapsedSec).coerceAtLeast(0f)
                val secInt = game.timeRemainingSec.toInt() + if (game.timeRemainingSec > 0f) 1 else 0
                if (secInt != secondsLeft) secondsLeft = secInt

                game.spawnCooldown -= elapsedSec
                if (game.spawnCooldown <= 0f && game.stars.size < 5) {
                    game.stars.add(
                        StarTarget(
                            x = 0.14f + Random.nextFloat() * 0.72f,
                            y = 0.24f + Random.nextFloat() * 0.44f,
                            ttl = 1.65f,
                            isComet = Random.nextFloat() < 0.25f
                        )
                    )
                    game.spawnCooldown = 0.42f
                }

                var i = game.stars.size - 1
                while (i >= 0) {
                    val s = game.stars[i]
                    s.ttl -= elapsedSec
                    if (s.ttl <= 0f) game.stars.removeAt(i)
                    i -= 1
                }

                if (game.timeRemainingSec <= 0f) {
                    phase = MiniGamePhase.GAME_OVER
                    secondsLeft = 0
                    actionBus.emit(IslandAction.PerformHaptic)
                    petEngine.recordStarTapGameResult(score = game.runScore, coinsCollected = game.runCoins)
                }
                game.frameSignal = frameTime
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(118.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF090B17))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                .semantics {
                    contentDescription = "Star Tap mini-game, score $score, high score ${maxOf(petState.starsHighScore, score)}"
                    role = Role.Button
                }
                .pointerInput(phase) {
                    detectTapGestures { offset ->
                        if (phase != MiniGamePhase.RUNNING) {
                            startRound()
                        } else if (size.width > 0 && size.height > 0) {
                            val tx = offset.x / size.width.toFloat()
                            val ty = offset.y / size.height.toFloat()
                            var hitIdx = -1
                            for (i in game.stars.indices.reversed()) {
                                val st = game.stars[i]
                                if (abs(tx - st.x) < 0.11f && abs(ty - st.y) < 0.19f) {
                                    hitIdx = i
                                    break
                                }
                            }
                            if (hitIdx >= 0) {
                                val hit = game.stars.removeAt(hitIdx)
                                val pts = if (hit.isComet) 25 else 10
                                val coins = if (hit.isComet) 5 else 2
                                game.runScore += pts
                                game.runCoins += coins
                                score = game.runScore
                                runCoins = game.runCoins
                                game.hopFrames = 12
                                actionBus.emit(IslandAction.PerformHaptic)
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = if (game.frameSignal >= 0L) game.animTick else 0
                val w = size.width
                val h = size.height
                val floorY = h - 10.dp.toPx()

                for (idx in 0 until game.stars.size) {
                    val st = game.stars[idx]
                    val sx = st.x * w
                    val sy = st.y * h
                    val pulse = (st.ttl / 1.65f).coerceIn(0.25f, 1f)
                    val color = if (st.isComet) Color(0xFF38BDF8) else Color(0xFFFACC15)
                    drawCircle(color = color.copy(alpha = 0.25f * pulse), radius = 14.dp.toPx() * pulse, center = Offset(sx, sy))
                    drawRect(
                        color = color.copy(alpha = pulse),
                        topLeft = Offset(sx - 6.dp.toPx(), sy - 2.dp.toPx()),
                        size = Size(12.dp.toPx(), 4.dp.toPx())
                    )
                    drawRect(
                        color = color.copy(alpha = pulse),
                        topLeft = Offset(sx - 2.dp.toPx(), sy - 6.dp.toPx()),
                        size = Size(4.dp.toPx(), 12.dp.toPx())
                    )
                }

                val hopLift = if (game.hopFrames > 0) abs(sin(game.hopFrames * 0.45f)) * 7.dp.toPx() else 0f
                with(PixelPetSprites) {
                    drawPixelPet(
                        species = petState.activeSpecies,
                        accessory = petState.equippedAccessory,
                        centerX = w * 0.50f,
                        bottomY = floorY - hopLift,
                        pixelSize = 2.0.dp.toPx(),
                        walkStep = if (phase == MiniGamePhase.RUNNING) tick / 8 else 0,
                        sleeping = false,
                        blinking = phase == MiniGamePhase.GAME_OVER,
                        visualStyle = petState.visualStyle
                    )
                }
            }

            if (phase == MiniGamePhase.READY) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.74f))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Tap stars & comets in 20s",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = "⏱ ${secondsLeft}s",
                color = if (secondsLeft <= 5 && phase == MiniGamePhase.RUNNING) Color(0xFFFB7185) else Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (runCoins > 0) {
                    Text("+$runCoins 🪙", color = Color(0xFFFACC15), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "SCORE $score  HI ${maxOf(petState.starsHighScore, score)}",
                    color = Color.White.copy(alpha = 0.75f),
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
                    MiniGamePhase.READY -> "High score: ${petState.starsHighScore}"
                    MiniGamePhase.RUNNING -> "Tap stars (+2 🪙) & comets (+5 🪙)"
                    MiniGamePhase.GAME_OVER -> "Score $score • +$runCoins 🪙"
                },
                color = Color.White.copy(alpha = 0.74f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { startRound() },
                modifier = Modifier.heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = when (phase) {
                        MiniGamePhase.READY -> "Play"
                        MiniGamePhase.RUNNING -> "Restart"
                        MiniGamePhase.GAME_OVER -> "Retry"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
