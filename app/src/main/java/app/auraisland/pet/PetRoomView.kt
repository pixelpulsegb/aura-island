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
import kotlin.math.sin
import kotlin.random.Random

private val POOP_FLOOR_SLOTS_X = floatArrayOf(0.42f, 0.58f, 0.72f)
private const val BED_CENTER_X = 0.16f
private const val BOWL_CENTER_X = 0.84f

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
    var targetX = 0.50f
    var facingLeft = false
    var hopFrames = 0
    var eatingFrames = 0
    var wanderCooldown = 90
    var tick = 0
    val particles = ArrayList<RoomParticle>(14)
    var frameSignal by mutableLongStateOf(0L)

    fun spawnHearts(cx: Float, baseY: Float) {
        for (i in 0 until 5) {
            particles.add(
                RoomParticle(
                    x = cx + (i - 2) * 0.032f,
                    y = baseY - (i % 2) * 0.06f,
                    vy = -0.008f - (i % 3) * 0.002f,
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
                    vy = -0.010f - (i % 2) * 0.003f,
                    alpha = 1f,
                    color = colors[i % colors.size],
                    isSparkle = true
                )
            )
        }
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

    // Smooth room animation loop (zero parent recompositions!)
    LaunchedEffect(petState.isSleeping) {
        var lastFrame = 0L
        while (true) {
            withFrameNanos { frameTime ->
                val dt = if (lastFrame == 0L) 1f else ((frameTime - lastFrame) / 16_666_666f).coerceIn(0.4f, 2.0f)
                lastFrame = frameTime
                room.tick += 1

                if (petState.isSleeping) {
                    room.targetX = BED_CENTER_X
                    room.eatingFrames = 0
                } else if (room.eatingFrames > 0) {
                    room.eatingFrames -= 1
                    room.targetX = BOWL_CENTER_X - 0.11f
                } else {
                    room.wanderCooldown -= 1
                    if (room.wanderCooldown <= 0) {
                        room.targetX = 0.34f + Random.nextFloat() * 0.40f
                        room.wanderCooldown = Random.nextInt(110, 210)
                    }
                }

                val dx = room.targetX - room.petX
                if (abs(dx) > 0.008f) {
                    room.petX += dx * 0.07f * dt
                    room.facingLeft = dx < 0f
                }
                if (room.hopFrames > 0) room.hopFrames -= 1

                var i = room.particles.size - 1
                while (i >= 0) {
                    val p = room.particles[i]
                    p.y += p.vy * dt
                    p.alpha -= 0.022f * dt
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
        room.eatingFrames = 135
        room.hopFrames = 14
        room.spawnSparkles(BOWL_CENTER_X - 0.08f, 0.72f)
        statusToast = "Yum! ${petState.petName} loved dinner (+24% Hunger)"
    }

    fun triggerPat() {
        onHaptic()
        val gotCoins = petEngine.petHeadpat()
        room.hopFrames = 18
        room.spawnHearts(room.petX, 0.56f)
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
            room.hopFrames = 16
            room.spawnSparkles(room.petX, 0.54f)
            statusToast = "Good morning, ${petState.petName}!"
        } else {
            statusToast = "Sweet dreams — energy recharging in bed"
        }
    }

    fun triggerCleanAll() {
        onHaptic()
        val cleaned = petEngine.cleanPoop(singleOnly = false)
        if (cleaned > 0) {
            room.spawnSparkles(0.56f, 0.72f)
            room.hopFrames = 14
            statusToast = "Spotless room! +${cleaned * PetEngine.COINS_PER_POOP_CLEANED} 🪙"
        } else {
            room.spawnSparkles(room.petX, 0.62f)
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
                .pointerInput(petState.poopCount, petState.petName) {
                    detectTapGestures { offset ->
                        val normX = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val normY = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        val activePoops = petState.poopCount.coerceIn(0, 3)
                        var hitPoop = false
                        if (activePoops > 0 && normY >= 0.56f) {
                            for (i in 0 until activePoops) {
                                if (abs(normX - POOP_FLOOR_SLOTS_X[i]) < 0.08f) {
                                    hitPoop = true
                                    break
                                }
                            }
                        }
                        if (hitPoop) {
                            onHaptic()
                            val cleaned = petEngine.cleanPoop(singleOnly = true)
                            if (cleaned > 0) {
                                room.spawnSparkles(normX, 0.74f)
                                room.hopFrames = 12
                                statusToast = "Sparkling clean! +${PetEngine.COINS_PER_POOP_CLEANED} 🪙"
                            }
                        } else {
                            triggerPat()
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = if (room.frameSignal >= 0L) room.tick else 0
                val w = size.width
                val h = size.height
                val floorY = h * 0.76f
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
                val winH = h * 0.34f
                val winLeft = w * 0.40f
                val winTop = h * 0.11f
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
                    val cloudOffset = ((tick * 0.18f) % (winW * 0.45f))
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
                val picY = h * 0.16f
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
                // Cozy oval rug in center floor
                drawRoundRect(
                    color = accent.copy(alpha = if (isSleep) 0.22f else 0.36f),
                    topLeft = Offset(w * 0.34f, floorY + 5.dp.toPx()),
                    size = Size(w * 0.36f, (h - floorY - 10.dp.toPx()).coerceAtLeast(8.dp.toPx())),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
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
                // Headboard & legs
                drawRect(Color(0xFF5C3A21), Offset(bedLeft, bedTop - 10.dp.toPx()), Size(5.dp.toPx(), 25.dp.toPx()))
                drawRect(Color(0xFF5C3A21), Offset(bedLeft + bedW - 4.dp.toPx(), bedTop + 4.dp.toPx()), Size(4.dp.toPx(), 11.dp.toPx()))
                // Mattress + fluffy pillow
                drawRoundRect(Color(0xFFF1F5F9), Offset(bedLeft + 4.dp.toPx(), bedTop), Size(bedW - 6.dp.toPx(), 11.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                drawRoundRect(Color.White, Offset(bedLeft + 6.dp.toPx(), bedTop - 3.dp.toPx()), Size(13.dp.toPx(), 6.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                // Accent blanket
                drawRoundRect(accent.copy(alpha = 0.85f), Offset(bedLeft + 18.dp.toPx(), bedTop - 1.dp.toPx()), Size(bedW - 21.dp.toPx(), 12.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))

                // 6. Food Bowl (right side)
                val bowlX = w * BOWL_CENTER_X
                val bowlY = floorY + 7.dp.toPx()
                if (room.eatingFrames > 0 || petState.hunger >= 60) {
                    // Golden kibble mound inside bowl
                    drawRoundRect(
                        color = Color(0xFFFBBF24),
                        topLeft = Offset(bowlX - 8.dp.toPx(), bowlY - 10.dp.toPx()),
                        size = Size(16.dp.toPx(), 6.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                drawRoundRect(
                    color = Color(0xFFFB7185),
                    topLeft = Offset(bowlX - 11.dp.toPx(), bowlY - 6.dp.toPx()),
                    size = Size(22.dp.toPx(), 8.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )

                // 7. Interactive Pixel Poops on floor
                val activePoops = petState.poopCount.coerceIn(0, 3)
                for (i in 0 until activePoops) {
                    val pxX = w * POOP_FLOOR_SLOTS_X[i]
                    val pxY = floorY + 8.dp.toPx()
                    val u = 2.1.dp.toPx()
                    val poopBrown = Color(0xFF78350F)
                    val poopHighlight = Color(0xFFA16207)
                    drawRect(poopBrown, Offset(floor(pxX - 3f * u), floor(pxY - 1.5f * u)), Size(6f * u, 2.2f * u))
                    drawRect(poopBrown, Offset(floor(pxX - 2f * u), floor(pxY - 3.3f * u)), Size(4f * u, 2.0f * u))
                    drawRect(poopBrown, Offset(floor(pxX - 0.8f * u), floor(pxY - 4.7f * u)), Size(1.8f * u, 1.6f * u))
                    drawRect(poopHighlight, Offset(floor(pxX - 1.5f * u), floor(pxY - 2.6f * u)), Size(1.3f * u, 1.0f * u))
                    // Little animated stink wisp
                    val wispLift = ((tick / 12 + i) % 4) * 1.4.dp.toPx()
                    drawRect(
                        color = Color(0xFFA3E635).copy(alpha = 0.65f),
                        topLeft = Offset(pxX + 2.dp.toPx(), pxY - 6.5f * u - wispLift),
                        size = Size(1.8.dp.toPx(), 2.8.dp.toPx())
                    )
                }

                // 8. Animated Pet Sprite inside Bedroom
                val pxSize = (if (compact) 2.6 else 3.0).dp.toPx()
                val isMoving = abs(room.targetX - room.petX) > 0.015f
                val petGroundY = if (isSleep && !isMoving) {
                    bedTop + 3.dp.toPx()
                } else {
                    floorY + 11.dp.toPx()
                }
                val bounce = when {
                    room.hopFrames > 0 -> abs(sin(room.hopFrames * 0.45f)) * 9.dp.toPx()
                    room.eatingFrames > 0 -> abs(sin(tick * 0.25f)) * 2.5.dp.toPx()
                    isMoving -> abs(sin(tick * 0.22f)) * 3.5.dp.toPx()
                    else -> 0f
                }
                val petCenterX = if (isSleep && !isMoving) bedCenter else room.petX * w
                val petBottomY = petGroundY - bounce

                with(PixelPetSprites) {
                    drawPixelPet(
                        species = petState.activeSpecies,
                        accessory = petState.equippedAccessory,
                        centerX = petCenterX,
                        bottomY = petBottomY,
                        pixelSize = pxSize,
                        walkStep = if (isMoving) tick / 6 else 0,
                        sleeping = isSleep && !isMoving,
                        blinking = !isSleep && (tick % 90 < 5),
                        flipX = room.facingLeft && !(isSleep && !isMoving),
                        alpha = 1f,
                        visualStyle = petState.visualStyle
                    )
                    if (isSleep && !isMoving) {
                        drawPixelSleepZzz(
                            centerX = petCenterX,
                            petTopY = petBottomY - 10f * pxSize,
                            pixelSize = pxSize,
                            tick = tick / 10,
                            alpha = 1f
                        )
                    }
                    if (room.eatingFrames > 0) {
                        drawPixelSnackEating(
                            centerX = petCenterX,
                            groundY = petGroundY,
                            pixelSize = pxSize,
                            tick = tick / 5,
                            flipX = false,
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
        Color.White.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val cardBg = if (darkSurface) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    }
    val trackBg = if (darkSurface) {
        Color.White.copy(alpha = 0.14f)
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
    val textColor = if (isDarkTheme) {
        tint
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val bgAlpha = when {
        highlight -> 0.28f
        isDarkTheme -> 0.16f
        else -> 0.14f
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = bgAlpha))
            .border(
                width = if (highlight) 1.5.dp else 1.dp,
                color = tint.copy(alpha = if (highlight) 0.78f else 0.45f),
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
