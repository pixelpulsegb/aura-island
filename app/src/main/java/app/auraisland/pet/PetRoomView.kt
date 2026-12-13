package app.auraisland.pet

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private val POOP_FLOOR_SLOTS_X = floatArrayOf(0.42f, 0.58f, 0.71f)
private val POOP_FLOOR_SLOTS_Y = floatArrayOf(0.78f, 0.87f, 0.80f)
private const val BED_CENTER_X = 0.16f
private const val BOWL_CENTER_X = 0.86f
private const val BOWL_CENTER_Y = 0.80f

private enum class RoomActivity {
    CHILL,
    STROLL,
    JUGGLE,
    RIDE_BIKE,
    UNICYCLE,
    CHASE_BALL
}

private data class RoomParticle(
    var x: Float,
    var y: Float,
    var vy: Float,
    var alpha: Float,
    val color: Color,
    val isSparkle: Boolean
)

/**
 * Plain non-Compose mutable state holder read strictly inside Canvas draw scope
 * so room animations run smoothly without recomposing the parent card every frame.
 */
private class RoomCanvasEngine {
    var petX = 0.50f
    var petY = 0.83f
    var targetX = 0.50f
    var targetY = 0.83f
    var facingLeft = false
    var hopFrames = 0
    var walkingToBowl = false
    var eatingFrames = 0
    var activity = RoomActivity.CHILL
    var activityTicks = 150
    var patrolDir = 1f
    var ballActive = false
    var ballX = 0.62f
    var ballY = 0.80f
    var ballVx = 0.004f
    var ballVy = -0.008f
    var tick = 0
    val particles = ArrayList<RoomParticle>(16)
    var frameSignal by mutableLongStateOf(0L)

    fun spawnHearts(cx: Float, baseY: Float) {
        for (i in 0 until 5) {
            particles.add(
                RoomParticle(
                    x = cx + (i - 2) * 0.032f,
                    y = baseY - (i % 2) * 0.06f,
                    vy = -0.007f - (i % 3) * 0.002f,
                    alpha = 1f,
                    color = Color(0xFFF472B6),
                    isSparkle = false
                )
            )
        }
    }

    fun spawnSparkles(cx: Float, baseY: Float) {
        val colors = listOf(Color(0xFFFACC15), Color(0xFF4ADE80), Color(0xFF38BDF8))
        for (i in 0 until 7) {
            particles.add(
                RoomParticle(
                    x = cx + (i - 3) * 0.036f,
                    y = baseY - (i % 3) * 0.05f,
                    vy = -0.009f - (i % 2) * 0.002f,
                    alpha = 1f,
                    color = colors[i % colors.size],
                    isSparkle = true
                )
            )
        }
    }

    fun tossBallToward(tx: Float, ty: Float) {
        ballActive = true
        ballX = tx.coerceIn(0.16f, 0.80f)
        ballY = (ty - 0.14f).coerceIn(0.45f, 0.78f)
        ballVx = if (tx < petX) -0.0042f else 0.0042f
        ballVy = -0.009f
        activity = RoomActivity.CHASE_BALL
        activityTicks = 320
    }
}

/**
 * Cozy Pixel Bedroom + Never-Dies Care Loop shared by both the Expanded Island Pet Card
 * and the main Pets tab (`PetStudioScreen`).
 */
@Composable
fun CozyPetRoomView(
    petState: PetState,
    petEngine: PetEngine,
    onHaptic: () -> Unit = {},
    darkSurface: Boolean = true,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val accent = remember(petState.activeSpecies) { Color(petState.activeSpecies.accentArgb) }
    val room = remember { RoomCanvasEngine() }
    var statusToast by remember(petState.petName, petState.isSleeping, petState.poopCount) {
        mutableStateOf(
            when {
                petState.isSleeping -> "${petState.petName} is snoozing in bed"
                petState.poopCount > 0 -> "Tap poop or Clean to tidy up (+${petState.poopCount * PetEngine.COINS_PER_POOP_CLEANED} 🪙)"
                else -> "Tap ${petState.petName} to pat or use care actions"
            }
        )
    }

    LaunchedEffect(Unit) {
        petEngine.refreshCareState()
    }

    // Gentle sleep recharge while resting in bed
    LaunchedEffect(petState.isSleeping) {
        while (petState.isSleeping) {
            delay(6_000L)
            petEngine.rechargeWhileSleepingTick()
        }
    }

    // Smooth, calm 60fps room animation loop (zero parent recompositions!)
    LaunchedEffect(petState.isSleeping) {
        var lastFrame = 0L
        while (true) {
            withFrameNanos { frameTime ->
                val dt = if (lastFrame == 0L) 1f else ((frameTime - lastFrame) / 16_666_666f).coerceIn(0.4f, 2.0f)
                lastFrame = frameTime
                room.tick += 1

                if (petState.isSleeping) {
                    room.walkingToBowl = false
                    room.eatingFrames = 0
                    room.ballActive = false
                    room.activity = RoomActivity.CHILL
                    room.targetX = BED_CENTER_X
                    room.targetY = 0.67f
                } else if (room.walkingToBowl) {
                    room.activity = RoomActivity.STROLL
                    room.ballActive = false
                    room.targetX = BOWL_CENTER_X - 0.105f
                    room.targetY = BOWL_CENTER_Y + 0.01f
                    if (abs(room.targetX - room.petX) < 0.02f && abs(room.targetY - room.petY) < 0.02f) {
                        room.walkingToBowl = false
                        room.eatingFrames = 155
                        room.facingLeft = false
                    }
                } else if (room.eatingFrames > 0) {
                    room.eatingFrames -= 1
                    room.activity = RoomActivity.CHILL
                    room.targetX = BOWL_CENTER_X - 0.105f
                    room.targetY = BOWL_CENTER_Y + 0.01f
                    room.facingLeft = false
                } else {
                    room.activityTicks -= 1
                    if (room.activityTicks <= 0) {
                        when (room.activity) {
                            RoomActivity.CHILL -> {
                                val roll = Random.nextFloat()
                                val next = when {
                                    roll < 0.45f -> RoomActivity.STROLL
                                    roll < 0.62f -> RoomActivity.CHASE_BALL
                                    roll < 0.76f -> RoomActivity.JUGGLE
                                    roll < 0.89f -> RoomActivity.RIDE_BIKE
                                    else -> RoomActivity.UNICYCLE
                                }
                                room.activity = next
                                when (next) {
                                    RoomActivity.STROLL -> {
                                        room.ballActive = false
                                        room.targetX = 0.15f + Random.nextFloat() * 0.66f
                                        room.targetY = 0.76f + Random.nextFloat() * 0.16f
                                        room.activityTicks = Random.nextInt(180, 290)
                                    }
                                    RoomActivity.CHASE_BALL -> {
                                        room.tossBallToward(0.24f + Random.nextFloat() * 0.50f, 0.68f)
                                    }
                                    RoomActivity.JUGGLE -> {
                                        room.ballActive = false
                                        room.activityTicks = Random.nextInt(190, 260)
                                    }
                                    RoomActivity.RIDE_BIKE, RoomActivity.UNICYCLE -> {
                                        room.ballActive = false
                                        room.patrolDir = if (room.petX > 0.50f) -1f else 1f
                                        room.targetY = 0.82f + Random.nextFloat() * 0.08f
                                        room.activityTicks = Random.nextInt(220, 320)
                                    }
                                    RoomActivity.CHILL -> Unit
                                }
                            }
                            else -> {
                                room.ballActive = false
                                room.activity = RoomActivity.CHILL
                                room.activityTicks = Random.nextInt(160, 260)
                            }
                        }
                    }

                    // Patrol gently back & forth while riding bike or unicycle
                    if (room.activity == RoomActivity.RIDE_BIKE || room.activity == RoomActivity.UNICYCLE) {
                        val step = if (room.activity == RoomActivity.RIDE_BIKE) 0.0036f * dt else 0.0028f * dt
                        room.petX += room.patrolDir * step
                        room.facingLeft = room.patrolDir < 0f
                        if (room.petX >= 0.78f) {
                            room.petX = 0.78f
                            room.patrolDir = -1f
                        } else if (room.petX <= 0.16f) {
                            room.petX = 0.16f
                            room.patrolDir = 1f
                        }
                        room.targetX = room.petX
                    }

                    // Bouncy toy ball physics & chase target
                    if (room.ballActive) {
                        room.ballX += room.ballVx * dt
                        room.ballY += room.ballVy * dt
                        room.ballVy += 0.00055f * dt
                        if (room.ballY >= 0.88f) {
                            room.ballY = 0.88f
                            room.ballVy = -abs(room.ballVy) * 0.68f
                            room.ballVx *= 0.88f
                            if (abs(room.ballVy) < 0.0018f) {
                                room.ballVy = -0.004f
                            }
                        }
                        if (room.ballX <= 0.13f) {
                            room.ballX = 0.13f
                            room.ballVx = abs(room.ballVx) * 0.85f
                        } else if (room.ballX >= 0.82f) {
                            room.ballX = 0.82f
                            room.ballVx = -abs(room.ballVx) * 0.85f
                        }
                        room.targetX = room.ballX
                        room.targetY = room.ballY.coerceIn(0.76f, 0.90f)
                        if (abs(room.ballX - room.petX) < 0.05f && abs(room.ballY - room.petY) < 0.07f) {
                            // Playful boop on the ball!
                            val pushDir = if (room.petX > 0.52f) -1f else 1f
                            room.ballVx = pushDir * (0.0045f + Random.nextFloat() * 0.0025f)
                            room.ballVy = -0.010f
                            room.hopFrames = 10
                            room.spawnSparkles(room.ballX, room.ballY)
                        }
                    }
                }

                // Calm, steady linear velocity toward targetX / targetY
                if (room.activity != RoomActivity.RIDE_BIKE && room.activity != RoomActivity.UNICYCLE) {
                    val speedX = if (room.walkingToBowl || petState.isSleeping) 0.0036f * dt else 0.0022f * dt
                    val speedY = if (room.walkingToBowl || petState.isSleeping) 0.0022f * dt else 0.0014f * dt
                    val dx = room.targetX - room.petX
                    val dy = room.targetY - room.petY
                    if (abs(dx) > 0.006f) {
                        val stepX = dx.coerceIn(-speedX, speedX)
                        room.petX += stepX
                        room.facingLeft = dx < 0f
                    }
                    if (abs(dy) > 0.005f) {
                        room.petY += dy.coerceIn(-speedY, speedY)
                    }
                }

                if (room.hopFrames > 0) room.hopFrames -= 1

                var i = room.particles.size - 1
                while (i >= 0) {
                    val p = room.particles[i]
                    p.y += p.vy * dt
                    p.alpha -= 0.020f * dt
                    if (p.alpha <= 0f) room.particles.removeAt(i)
                    i -= 1
                }
                room.frameSignal = frameTime
            }
        }
    }

    fun triggerFeed() {
        onHaptic()
        petEngine.feedMeal()
        room.ballActive = false
        room.activity = RoomActivity.STROLL
        room.walkingToBowl = true
        room.eatingFrames = 0
        room.hopFrames = 10
        room.spawnSparkles(BOWL_CENTER_X, BOWL_CENTER_Y - 0.04f)
        statusToast = "Dinner time! ${petState.petName} is heading to the bowl (+24% Hunger)"
    }

    fun triggerPat() {
        onHaptic()
        val gotCoins = petEngine.petHeadpat()
        room.hopFrames = 16
        room.spawnHearts(room.petX, room.petY - 0.24f)
        statusToast = if (gotCoins) {
            "${petState.petName} purrs! +14% Mood & +3 🪙"
        } else {
            "${petState.petName} is glowing with happiness!"
        }
    }

    fun triggerSleepToggle() {
        onHaptic()
        val willSleep = !petState.isSleeping
        petEngine.toggleSleep()
        if (!willSleep) {
            room.petY = 0.83f
            room.targetY = 0.83f
            room.hopFrames = 14
            room.spawnSparkles(room.petX, room.petY - 0.24f)
            statusToast = "Good morning, ${petState.petName}!"
        } else {
            room.ballActive = false
            room.walkingToBowl = false
            room.eatingFrames = 0
            statusToast = "Sweet dreams — energy recharging in bed"
        }
    }

    fun triggerCleanAll() {
        onHaptic()
        val cleaned = petEngine.cleanPoop(singleOnly = false)
        if (cleaned > 0) {
            room.spawnSparkles(0.56f, 0.80f)
            room.hopFrames = 14
            statusToast = "Spotless room! +${cleaned * PetEngine.COINS_PER_POOP_CLEANED} 🪙"
        } else {
            room.spawnSparkles(room.petX, room.petY - 0.16f)
            statusToast = "Room is already sparkling clean!"
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
    ) {
        // Pixel Bedroom Scene Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 144.dp else 170.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(
                    width = 1.dp,
                    color = if (darkSurface) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant,
                    shape = RoundedCornerShape(18.dp)
                )
                .semantics {
                    contentDescription = "${petState.petName}'s cozy bedroom. $statusToast"
                }
                .pointerInput(petState.poopCount, petState.petName, petState.isSleeping) {
                    detectTapGestures { offset ->
                        val normX = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val normY = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        val activePoops = petState.poopCount.coerceIn(0, 3)
                        var hitPoop = false
                        if (activePoops > 0) {
                            for (i in 0 until activePoops) {
                                if (abs(normX - POOP_FLOOR_SLOTS_X[i]) < 0.08f &&
                                    abs(normY - POOP_FLOOR_SLOTS_Y[i]) < 0.14f
                                ) {
                                    hitPoop = true
                                    break
                                }
                            }
                        }
                        if (hitPoop) {
                            onHaptic()
                            val cleaned = petEngine.cleanPoop(singleOnly = true)
                            if (cleaned > 0) {
                                room.spawnSparkles(normX, normY)
                                room.hopFrames = 12
                                statusToast = "Sparkling clean! +${PetEngine.COINS_PER_POOP_CLEANED} 🪙"
                            }
                        } else if (petState.isSleeping || hypot(normX - room.petX, normY - (room.petY - 0.10f)) < 0.16f) {
                            triggerPat()
                        } else {
                            onHaptic()
                            room.walkingToBowl = false
                            room.eatingFrames = 0
                            room.tossBallToward(normX, normY)
                            statusToast = "Bounced the toy ball for ${petState.petName}!"
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = if (room.frameSignal >= 0L) room.tick else 0
                val w = size.width
                val h = size.height
                val floorY = h * 0.70f
                val isSleep = petState.isSleeping

                // 1. Cozy striped wallpaper wall
                val wallBase = if (isSleep) Color(0xFF14182B) else Color(0xFF282E4A)
                val wallStripe = if (isSleep) Color(0xFF1A2038) else Color(0xFF303859)
                drawRect(wallBase, Offset.Zero, Size(w, floorY))
                val stripeW = w / 12f
                for (i in 0 until 12 step 2) {
                    drawRect(wallStripe, Offset(i * stripeW, 0f), Size(stripeW, floorY))
                }
                // Wall baseboard
                drawRect(
                    color = if (isSleep) Color(0xFF2A2139) else Color(0xFF4B3832),
                    topLeft = Offset(0f, floorY - 5.dp.toPx()),
                    size = Size(w, 5.dp.toPx())
                )

                // 2. Day / Night Window (top center-left)
                val winW = w * 0.23f
                val winH = h * 0.32f
                val winLeft = w * 0.40f
                val winTop = h * 0.10f
                drawRoundRect(
                    color = if (isSleep) Color(0xFF0B1026) else Color(0xFF60A5FA),
                    topLeft = Offset(winLeft, winTop),
                    size = Size(winW, winH),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                if (isSleep) {
                    // Twinkling pixel stars & glowing crescent moon
                    drawCircle(Color(0xFFFDE047), radius = 5.dp.toPx(), center = Offset(winLeft + winW * 0.72f, winTop + winH * 0.34f))
                    drawCircle(Color(0xFF0B1026), radius = 4.2.dp.toPx(), center = Offset(winLeft + winW * 0.76f, winTop + winH * 0.30f))
                    val starAlpha = 0.55f + 0.4f * abs(sin(tick * 0.04f))
                    drawRect(Color.White.copy(alpha = starAlpha), Offset(winLeft + winW * 0.22f, winTop + winH * 0.28f), Size(2.dp.toPx(), 2.dp.toPx()))
                    drawRect(Color.White.copy(alpha = starAlpha), Offset(winLeft + winW * 0.48f, winTop + winH * 0.62f), Size(2.dp.toPx(), 2.dp.toPx()))
                } else {
                    // Daytime sun & pixel cloud
                    drawCircle(Color(0xFFFACC15), radius = 5.dp.toPx(), center = Offset(winLeft + winW * 0.74f, winTop + winH * 0.32f))
                    val cloudOffset = ((tick * 0.14f) % (winW * 0.45f))
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.85f),
                        topLeft = Offset(winLeft + winW * 0.12f + cloudOffset * 0.4f, winTop + winH * 0.46f),
                        size = Size(winW * 0.36f, 6.dp.toPx()),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
                // Window mullions & sill
                drawRect(Color(0xFF94A3B8).copy(alpha = 0.6f), Offset(winLeft + winW / 2f - 1.dp.toPx(), winTop), Size(2.dp.toPx(), winH))
                drawRect(Color(0xFF94A3B8).copy(alpha = 0.6f), Offset(winLeft, winTop + winH / 2f - 1.dp.toPx()), Size(winW, 2.dp.toPx()))
                drawRect(Color(0xFF64748B), Offset(winLeft - 3.dp.toPx(), winTop + winH), Size(winW + 6.dp.toPx(), 4.dp.toPx()))

                // Framed mini pixel heart painting on right wall
                val picX = w * 0.76f
                val picY = h * 0.14f
                drawRect(Color(0xFF78350F), Offset(picX, picY), Size(24.dp.toPx(), 19.dp.toPx()))
                drawRect(Color(0xFFFEF3C7), Offset(picX + 2.5.dp.toPx(), picY + 2.5.dp.toPx()), Size(19.dp.toPx(), 14.dp.toPx()))
                drawRect(accent, Offset(picX + 8.dp.toPx(), picY + 6.dp.toPx()), Size(8.dp.toPx(), 7.dp.toPx()))

                // 3. Warm wooden plank floor & cozy rug
                drawRect(
                    color = if (isSleep) Color(0xFF3E2723) else Color(0xFF7C4A2D),
                    topLeft = Offset(0f, floorY),
                    size = Size(w, h - floorY)
                )
                val plankColor = if (isSleep) Color(0xFF2E1B18) else Color(0xFF5D341E)
                for (row in 1..2) {
                    val py = floorY + ((h - floorY) / 3f) * row
                    drawLine(plankColor, Offset(0f, py), Offset(w, py), strokeWidth = 1.2.dp.toPx())
                }
                // Cozy oval rug spanning center-floor
                drawRoundRect(
                    color = accent.copy(alpha = if (isSleep) 0.22f else 0.36f),
                    topLeft = Offset(w * 0.28f, floorY + 6.dp.toPx()),
                    size = Size(w * 0.44f, (h - floorY - 12.dp.toPx()).coerceAtLeast(10.dp.toPx())),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )

                // 4. Bedside Lamp (left-mid)
                val lampX = w * 0.29f
                val lampBaseY = floorY + 2.dp.toPx()
                if (!isSleep) {
                    drawCircle(
                        color = Color(0xFFFDE047).copy(alpha = 0.20f),
                        radius = 22.dp.toPx(),
                        center = Offset(lampX, floorY - 22.dp.toPx())
                    )
                }
                drawRect(Color(0xFF94A3B8), Offset(lampX - 1.5.dp.toPx(), lampBaseY - 18.dp.toPx()), Size(3.dp.toPx(), 18.dp.toPx()))
                drawRect(Color(0xFF64748B), Offset(lampX - 5.dp.toPx(), lampBaseY - 3.dp.toPx()), Size(10.dp.toPx(), 3.dp.toPx()))
                drawRoundRect(
                    color = if (isSleep) Color(0xFF475569) else Color(0xFFFBBF24),
                    topLeft = Offset(lampX - 7.5.dp.toPx(), lampBaseY - 27.dp.toPx()),
                    size = Size(15.dp.toPx(), 10.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )

                // 5. Cozy Pixel Bed (left side)
                val bedCenter = w * BED_CENTER_X
                val bedW = 48.dp.toPx()
                val bedLeft = (bedCenter - bedW / 2f).coerceAtLeast(6.dp.toPx())
                val bedTop = floorY - 11.dp.toPx()
                drawRect(Color(0xFF5C3A21), Offset(bedLeft, bedTop - 10.dp.toPx()), Size(5.dp.toPx(), 25.dp.toPx()))
                drawRect(Color(0xFF5C3A21), Offset(bedLeft + bedW - 4.dp.toPx(), bedTop + 4.dp.toPx()), Size(4.dp.toPx(), 11.dp.toPx()))
                drawRoundRect(Color(0xFFF1F5F9), Offset(bedLeft + 4.dp.toPx(), bedTop), Size(bedW - 6.dp.toPx(), 11.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                drawRoundRect(Color.White, Offset(bedLeft + 6.dp.toPx(), bedTop - 3.dp.toPx()), Size(13.dp.toPx(), 6.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                drawRoundRect(accent.copy(alpha = 0.85f), Offset(bedLeft + 18.dp.toPx(), bedTop - 1.dp.toPx()), Size(bedW - 21.dp.toPx(), 12.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))

                // 6. Single Permanent Room Food Bowl (pet walks here & eats directly out of it!)
                val bowlX = w * BOWL_CENTER_X
                val bowlY = h * BOWL_CENTER_Y
                if (room.eatingFrames > 0 || petState.hunger >= 60) {
                    val chompShrink = if (room.eatingFrames > 0 && tick % 20 < 10) 2.dp.toPx() else 0f
                    drawRoundRect(
                        color = Color(0xFFFBBF24),
                        topLeft = Offset(bowlX - 8.dp.toPx(), bowlY - 10.dp.toPx() + chompShrink),
                        size = Size(16.dp.toPx(), (6.dp.toPx() - chompShrink).coerceAtLeast(2.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                drawRoundRect(
                    color = Color(0xFFFB7185),
                    topLeft = Offset(bowlX - 11.dp.toPx(), bowlY - 6.dp.toPx()),
                    size = Size(22.dp.toPx(), 8.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                // Flying kibble crumbs right out of the permanent room bowl while eating
                if (room.eatingFrames > 0 && tick % 18 < 10) {
                    val lift = ((tick / 4) % 5) * 1.6.dp.toPx()
                    drawRect(
                        color = Color(0xFFFDE68A),
                        topLeft = Offset(bowlX - 5.dp.toPx(), bowlY - 14.dp.toPx() - lift),
                        size = Size(2.4.dp.toPx(), 2.4.dp.toPx())
                    )
                    drawRect(
                        color = Color(0xFFFBBF24),
                        topLeft = Offset(bowlX + 2.dp.toPx(), bowlY - 12.dp.toPx() - lift * 0.7f),
                        size = Size(2.2.dp.toPx(), 2.2.dp.toPx())
                    )
                }

                // 7. Interactive Pixel Poops on floor
                val activePoops = petState.poopCount.coerceIn(0, 3)
                for (i in 0 until activePoops) {
                    val pxX = w * POOP_FLOOR_SLOTS_X[i]
                    val pxY = h * POOP_FLOOR_SLOTS_Y[i]
                    val u = 2.1.dp.toPx()
                    val poopBrown = Color(0xFF78350F)
                    val poopHighlight = Color(0xFFA16207)
                    drawRect(poopBrown, Offset(floor(pxX - 3f * u), floor(pxY - 1.5f * u)), Size(6f * u, 2.2f * u))
                    drawRect(poopBrown, Offset(floor(pxX - 2f * u), floor(pxY - 3.3f * u)), Size(4f * u, 2.0f * u))
                    drawRect(poopBrown, Offset(floor(pxX - 0.8f * u), floor(pxY - 4.7f * u)), Size(1.8f * u, 1.6f * u))
                    drawRect(poopHighlight, Offset(floor(pxX - 1.5f * u), floor(pxY - 2.6f * u)), Size(1.3f * u, 1.0f * u))
                    val wispLift = ((tick / 14 + i) % 4) * 1.4.dp.toPx()
                    drawRect(
                        color = Color(0xFFA3E635).copy(alpha = 0.65f),
                        topLeft = Offset(pxX + 2.dp.toPx(), pxY - 6.5f * u - wispLift),
                        size = Size(1.8.dp.toPx(), 2.8.dp.toPx())
                    )
                }

                // Bouncy toy ball on the room floor
                if (room.ballActive) {
                    val bx = room.ballX * w
                    val by = room.ballY * h
                    val r = 5.5.dp.toPx()
                    drawCircle(Color.Black.copy(alpha = 0.22f), radius = r * 0.9f, center = Offset(bx, (h * 0.89f)))
                    drawCircle(Color(0xFF38BDF8), radius = r, center = Offset(bx, by))
                    drawCircle(Color(0xFFFACC15), radius = r * 0.48f, center = Offset(bx + r * 0.15f, by + r * 0.15f))
                    drawCircle(Color.White.copy(alpha = 0.9f), radius = r * 0.28f, center = Offset(bx - r * 0.35f, by - r * 0.35f))
                }

                // 8. Animated Pet Sprite + Playful Island Activities inside Bedroom
                val pxSize = (if (compact) 2.55 else 2.95).dp.toPx()
                val isRiding = room.activity == RoomActivity.RIDE_BIKE || room.activity == RoomActivity.UNICYCLE
                val isMoving = isRiding ||
                    room.walkingToBowl ||
                    abs(room.targetX - room.petX) > 0.014f ||
                    abs(room.targetY - room.petY) > 0.012f
                val sleepingSettled = isSleep && !isMoving
                val petGroundY = if (sleepingSettled) {
                    bedTop + 3.dp.toPx()
                } else {
                    (room.petY * h).coerceIn(floorY + 6.dp.toPx(), h - 6.dp.toPx())
                }
                val vehicleLift = when (room.activity) {
                    RoomActivity.RIDE_BIKE -> 3.8f * pxSize
                    RoomActivity.UNICYCLE -> 4.3f * pxSize + sin(tick * 0.12f) * 0.5f * pxSize
                    else -> 0f
                }
                val bounce = when {
                    room.hopFrames > 0 -> abs(sin(room.hopFrames * 0.42f)) * 8.dp.toPx()
                    room.eatingFrames > 0 -> abs(sin(tick * 0.14f)) * 2.0.dp.toPx()
                    room.activity == RoomActivity.JUGGLE -> abs(sin(tick * 0.12f)) * 1.4.dp.toPx()
                    isMoving && !isRiding -> abs(sin(tick * 0.13f)) * 2.4.dp.toPx()
                    else -> 0f
                }
                val petCenterX = if (sleepingSettled) bedCenter else (room.petX * w)
                val petBottomY = petGroundY - vehicleLift - bounce

                with(PixelPetSprites) {
                    when (room.activity) {
                        RoomActivity.RIDE_BIKE -> if (!isSleep && !room.walkingToBowl && room.eatingFrames == 0) {
                            drawPixelBike(
                                centerX = petCenterX,
                                groundY = petGroundY,
                                pixelSize = pxSize,
                                tick = tick / 4,
                                flipX = room.facingLeft,
                                alpha = 1f
                            )
                        }
                        RoomActivity.UNICYCLE -> if (!isSleep && !room.walkingToBowl && room.eatingFrames == 0) {
                            drawPixelUnicycle(
                                centerX = petCenterX,
                                groundY = petGroundY,
                                pixelSize = pxSize,
                                tick = tick / 4,
                                flipX = room.facingLeft,
                                alpha = 1f
                            )
                        }
                        else -> Unit
                    }

                    drawPixelPet(
                        species = petState.activeSpecies,
                        accessory = petState.equippedAccessory,
                        centerX = petCenterX,
                        bottomY = petBottomY,
                        pixelSize = pxSize,
                        walkStep = if (isMoving && !isRiding) tick / 11 else 0,
                        sleeping = sleepingSettled,
                        blinking = !isSleep && (tick % 110 < 5),
                        flipX = room.facingLeft && !sleepingSettled,
                        alpha = 1f,
                        visualStyle = petState.visualStyle
                    )

                    if (sleepingSettled) {
                        drawPixelSleepZzz(
                            centerX = petCenterX,
                            petTopY = petBottomY - 10f * pxSize,
                            pixelSize = pxSize,
                            tick = tick / 10,
                            alpha = 1f
                        )
                    } else if (room.activity == RoomActivity.JUGGLE && !room.walkingToBowl && room.eatingFrames == 0) {
                        drawPixelJugglingBalls(
                            centerX = petCenterX,
                            petTopY = petBottomY - 10f * pxSize,
                            pixelSize = pxSize,
                            tick = tick / 5,
                            alpha = 1f
                        )
                    }
                }

                // 9. Hearts & Sparkle particles
                for (idx in 0 until room.particles.size) {
                    val part = room.particles[idx]
                    val a = part.alpha.coerceIn(0f, 1f)
                    if (part.isSparkle) {
                        drawRect(
                            color = part.color.copy(alpha = a),
                            topLeft = Offset(part.x * w - 2.dp.toPx(), part.y * h - 2.dp.toPx()),
                            size = Size(4.dp.toPx(), 4.dp.toPx())
                        )
                    } else {
                        drawCircle(
                            color = part.color.copy(alpha = a),
                            radius = 3.2.dp.toPx(),
                            center = Offset(part.x * w, part.y * h)
                        )
                    }
                }

                // Subtle cozy nighttime tint over room when sleeping
                if (isSleep) {
                    drawRect(
                        color = Color(0xFF090D1F).copy(alpha = 0.22f),
                        topLeft = Offset.Zero,
                        size = size
                    )
                }
            }

            // Live status toast badge in top-left corner of room
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite }
            ) {
                Text(
                    text = statusToast,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 2x2 Accessible Care Stat Bars with numeric %
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoomStatBar(
                    label = "Hunger",
                    value = petState.hunger,
                    barColor = Color(0xFFF59E0B),
                    darkSurface = darkSurface,
                    modifier = Modifier.weight(1f)
                )
                RoomStatBar(
                    label = "Mood",
                    value = petState.mood,
                    barColor = Color(0xFFEC4899),
                    darkSurface = darkSurface,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoomStatBar(
                    label = "Energy",
                    value = petState.energy,
                    barColor = Color(0xFF22C55E),
                    darkSurface = darkSurface,
                    modifier = Modifier.weight(1f)
                )
                RoomStatBar(
                    label = "Hygiene",
                    value = petState.hygiene,
                    barColor = Color(0xFF38BDF8),
                    darkSurface = darkSurface,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4 Care Action Buttons (>= 48dp touch target height)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RoomCareActionButton(
                label = "🍖 Feed",
                tint = Color(0xFFF59E0B),
                darkSurface = darkSurface,
                modifier = Modifier.weight(1f),
                onClick = { triggerFeed() }
            )
            RoomCareActionButton(
                label = "💖 Pet",
                tint = Color(0xFFEC4899),
                darkSurface = darkSurface,
                modifier = Modifier.weight(1f),
                onClick = { triggerPat() }
            )
            RoomCareActionButton(
                label = if (petState.isSleeping) "☀️ Wake" else "🌙 Sleep",
                tint = if (petState.isSleeping) Color(0xFFFACC15) else Color(0xFF818CF8),
                darkSurface = darkSurface,
                modifier = Modifier.weight(1f),
                onClick = { triggerSleepToggle() }
            )
            RoomCareActionButton(
                label = if (petState.poopCount > 0) "🧹 (${petState.poopCount})" else "✨ Clean",
                tint = if (petState.poopCount > 0) Color(0xFFFB923C) else Color(0xFF38BDF8),
                darkSurface = darkSurface,
                highlight = petState.poopCount > 0,
                modifier = Modifier.weight(1f),
                onClick = { triggerCleanAll() }
            )
        }
    }
}

@Composable
private fun RoomStatBar(
    label: String,
    value: Int,
    barColor: Color,
    darkSurface: Boolean,
    modifier: Modifier = Modifier
) {
    val labelColor = if (darkSurface) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val cardBg = if (darkSurface) {
        Color(0xFF10131D).copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    }
    val trackBg = if (darkSurface) {
        Color.White.copy(alpha = 0.18f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = labelColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Text(
                text = "$value%",
                color = labelColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            color = barColor,
            trackColor = trackBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun RoomCareActionButton(
    label: String,
    tint: Color,
    darkSurface: Boolean,
    highlight: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDarkTheme = darkSurface || MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val containerColor = if (darkSurface) {
        if (highlight) Color(0xFF3A2414).copy(alpha = 0.92f)
        else Color(0xFF121622).copy(alpha = 0.88f)
    } else {
        tint.copy(alpha = if (highlight) 0.28f else if (isDarkTheme) 0.16f else 0.14f)
    }
    val borderColor = if (darkSurface) {
        tint.copy(alpha = if (highlight) 0.92f else 0.65f)
    } else {
        tint.copy(alpha = if (highlight) 0.78f else 0.45f)
    }
    val textColor = when {
        darkSurface -> Color.White
        isDarkTheme -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .border(
                width = if (highlight || darkSurface) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
