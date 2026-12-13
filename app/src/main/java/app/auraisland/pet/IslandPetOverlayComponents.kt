package app.auraisland.pet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

const val PET_PERCH_HEADROOM_DP = 21f
const val PET_BREAKOUT_HALO_DP = 18f

private fun PetIdleActivity.isMoving(): Boolean = when (this) {
    PetIdleActivity.STROLL,
    PetIdleActivity.RIDE_BIKE,
    PetIdleActivity.UNICYCLE,
    PetIdleActivity.PERIMETER_BREAKOUT -> true
    PetIdleActivity.SIT_CHILL,
    PetIdleActivity.SLEEP,
    PetIdleActivity.EAT_SNACK,
    PetIdleActivity.JUGGLE -> false
}

/**
 * Picks ONE playful animation to greet the user upon phone unlock (or rare idle wake-up).
 */
private fun pickUnlockPlayfulActivity(previous: PetIdleActivity): PetIdleActivity {
    val pool = listOf(
        PetIdleActivity.STROLL,
        PetIdleActivity.RIDE_BIKE,
        PetIdleActivity.UNICYCLE,
        PetIdleActivity.JUGGLE,
        PetIdleActivity.EAT_SNACK,
        PetIdleActivity.PERIMETER_BREAKOUT
    )
    return pool.filterNot { it == previous }.random()
}

private fun playfulDurationTicks(activity: PetIdleActivity): Int = when (activity) {
    PetIdleActivity.STROLL -> Random.nextInt(26, 38)     // ~4-6s relaxed walk
    PetIdleActivity.RIDE_BIKE -> Random.nextInt(24, 34)  // ~4-5s cruise
    PetIdleActivity.UNICYCLE -> Random.nextInt(26, 36)   // ~4-5.5s unicycle ride
    PetIdleActivity.JUGGLE -> Random.nextInt(28, 38)     // ~4.5-6s juggle show
    PetIdleActivity.EAT_SNACK -> Random.nextInt(28, 38)  // ~4.5-6s snack break
    else -> 30
}

/**
 * Perched Pixel Pet along the top edge of the Dynamic Island pill.
 * - Calm by default: sits peacefully blinking, then curls up for a slow nap after ~45s of stillness.
 * - Plays ONE relaxed random animation (bike, unicycle, juggle, snack, or stroll) each time you
 *   unlock your phone, then settles right back down to chill.
 */
@Composable
fun PetPerchTrack(
    petState: PetState,
    pillWidthDp: Dp,
    reactionMood: PetReactionMood,
    oledAlpha: Float,
    activityPulse: PetActivityPulse = PetActivityPulse(),
    isPreviewMode: Boolean = false,
    onRequestBreakout: () -> Unit = {},
    onTapPet: () -> Unit,
    modifier: Modifier = Modifier
) {
    var tick by remember { mutableIntStateOf(0) }
    var posFraction by remember { mutableFloatStateOf(0f) } // -1f .. +1f along available perch span
    var direction by remember { mutableFloatStateOf(1f) }
    var tapHopRemaining by remember { mutableIntStateOf(0) }
    var lastPlayful by remember { mutableStateOf(PetIdleActivity.STROLL) }
    var currentActivity by remember { mutableStateOf(PetIdleActivity.SIT_CHILL) }
    var ticksRemaining by remember { mutableIntStateOf(if (isPreviewMode) 10 else 44) }
    var lastHandledSeq by remember { mutableStateOf(activityPulse.seq) }

    // Play a relaxed animation on unlock, returning to Home, switching apps, walking, or charging!
    LaunchedEffect(activityPulse.seq) {
        if (activityPulse.seq != lastHandledSeq) {
            lastHandledSeq = activityPulse.seq
            val next = activityPulse.preferredActivity ?: pickUnlockPlayfulActivity(lastPlayful)
            lastPlayful = next
            if (next == PetIdleActivity.PERIMETER_BREAKOUT) {
                onRequestBreakout()
                currentActivity = PetIdleActivity.SIT_CHILL
                ticksRemaining = 48
            } else {
                currentActivity = next
                ticksRemaining = playfulDurationTicks(next)
            }
        }
    }

    LaunchedEffect(reactionMood, isPreviewMode) {
        while (true) {
            tick += 1
            ticksRemaining -= 1
            if (ticksRemaining <= 0) {
                when (currentActivity) {
                    PetIdleActivity.SIT_CHILL -> {
                        if (isPreviewMode || Random.nextFloat() < 0.65f) {
                            val next = pickUnlockPlayfulActivity(lastPlayful)
                            lastPlayful = next
                            currentActivity = next
                            ticksRemaining = playfulDurationTicks(next)
                        } else {
                            currentActivity = PetIdleActivity.SLEEP
                            ticksRemaining = Random.nextInt(45, 75) // ~28-46s cozy nap
                        }
                    }
                    PetIdleActivity.SLEEP -> {
                        val next = pickUnlockPlayfulActivity(lastPlayful)
                        lastPlayful = next
                        currentActivity = next
                        ticksRemaining = playfulDurationTicks(next)
                    }
                    else -> {
                        currentActivity = PetIdleActivity.SIT_CHILL
                        ticksRemaining = Random.nextInt(38, 58) // ~20-30s calm sit between activities
                    }
                }
            }

            val effectiveActivity = when (reactionMood) {
                PetReactionMood.SLEEPING -> PetIdleActivity.SLEEP
                PetReactionMood.MUSIC_JAM -> PetIdleActivity.SIT_CHILL
                PetReactionMood.CELEBRATING -> PetIdleActivity.JUGGLE
                else -> currentActivity
            }

            if (effectiveActivity.isMoving()) {
                val stepSpeed = when (effectiveActivity) {
                    PetIdleActivity.RIDE_BIKE -> 0.082f
                    PetIdleActivity.UNICYCLE -> 0.062f
                    else -> 0.045f
                }
                posFraction += direction * stepSpeed
                if (posFraction >= 1f) {
                    posFraction = 1f
                    direction = -1f
                } else if (posFraction <= -1f) {
                    posFraction = -1f
                    direction = 1f
                }
            }
            if (tapHopRemaining > 0) tapHopRemaining -= 1

            val frameDelay = when (effectiveActivity) {
                PetIdleActivity.SLEEP -> 620L
                PetIdleActivity.SIT_CHILL -> if (reactionMood == PetReactionMood.MUSIC_JAM) 220L else 520L
                else -> 150L
            }
            delay(frameDelay)
        }
    }

    val effectiveActivity = when (reactionMood) {
        PetReactionMood.SLEEPING -> PetIdleActivity.SLEEP
        PetReactionMood.MUSIC_JAM -> PetIdleActivity.SIT_CHILL
        PetReactionMood.CELEBRATING -> PetIdleActivity.JUGGLE
        else -> currentActivity
    }
    val isSleeping = effectiveActivity == PetIdleActivity.SLEEP
    val isBlinking = !isSleeping && (tick % 11 == 0)
    val trackWidth = maxOf(pillWidthDp, 56.dp)

    Box(
        modifier = modifier
            .width(trackWidth)
            .height(PET_PERCH_HEADROOM_DP.dp)
            .semantics {
                contentDescription = "${petState.petName} Island Pet"
                role = Role.Button
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClickLabel = "Open Island Pet Hub"
            ) {
                tapHopRemaining = 3
                onTapPet()
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val px = 1.32.dp.toPx()
            val spriteHalfW = 7f * px
            val usableHalfSpan = ((pillWidthDp.toPx() / 2f) - spriteHalfW - 3.dp.toPx()).coerceAtLeast(3.dp.toPx())
            val centerX = (size.width / 2f) + posFraction * usableHalfSpan
            val groundY = size.height

            val vehicleLift = when (effectiveActivity) {
                PetIdleActivity.RIDE_BIKE -> 3.8f * px
                PetIdleActivity.UNICYCLE -> 4.3f * px + sin(tick * 0.45f) * 0.5f * px
                else -> 0f
            }
            val actionBounce = when {
                tapHopRemaining > 0 -> 3.2.dp.toPx()
                reactionMood == PetReactionMood.CELEBRATING -> abs(sin(tick * 0.55f)) * 3.0.dp.toPx()
                reactionMood == PetReactionMood.MUSIC_JAM -> abs(sin(tick * 0.50f)) * 2.0.dp.toPx()
                effectiveActivity == PetIdleActivity.EAT_SNACK -> if (tick % 4 < 2) 0.8f * px else 0f
                effectiveActivity == PetIdleActivity.JUGGLE -> abs(sin(tick * 0.40f)) * 0.9f * px
                else -> 0f
            }

            val petBottomY = groundY - vehicleLift - actionBounce
            val petTopY = petBottomY - 10f * px

            with(PixelPetSprites) {
                when (effectiveActivity) {
                    PetIdleActivity.RIDE_BIKE -> drawPixelBike(
                        centerX = centerX,
                        groundY = groundY,
                        pixelSize = px,
                        tick = tick,
                        flipX = direction < 0f,
                        alpha = oledAlpha
                    )
                    PetIdleActivity.UNICYCLE -> drawPixelUnicycle(
                        centerX = centerX,
                        groundY = groundY,
                        pixelSize = px,
                        tick = tick,
                        flipX = direction < 0f,
                        alpha = oledAlpha
                    )
                    else -> Unit
                }

                drawPixelPet(
                    species = petState.activeSpecies,
                    accessory = petState.equippedAccessory,
                    centerX = centerX,
                    bottomY = petBottomY,
                    pixelSize = px,
                    walkStep = if (effectiveActivity == PetIdleActivity.STROLL) tick else 0,
                    sleeping = isSleeping,
                    blinking = isBlinking,
                    flipX = direction < 0f,
                    alpha = oledAlpha,
                    visualStyle = petState.visualStyle
                )

                when (effectiveActivity) {
                    PetIdleActivity.JUGGLE -> drawPixelJugglingBalls(
                        centerX = centerX,
                        petTopY = petTopY,
                        pixelSize = px,
                        tick = tick,
                        alpha = oledAlpha
                    )
                    PetIdleActivity.EAT_SNACK -> drawPixelSnackEating(
                        centerX = centerX,
                        groundY = groundY,
                        pixelSize = px,
                        tick = tick,
                        flipX = direction < 0f,
                        alpha = oledAlpha
                    )
                    PetIdleActivity.SLEEP -> drawPixelSleepZzz(
                        centerX = centerX,
                        petTopY = petTopY,
                        pixelSize = px,
                        tick = tick,
                        alpha = oledAlpha
                    )
                    else -> Unit
                }
            }

            val sparkleColor = when (reactionMood) {
                PetReactionMood.MUSIC_JAM -> Color(0xFFD0BCFF)
                PetReactionMood.CHARGING_ZOOM -> Color(0xFF4ADE80)
                PetReactionMood.CELEBRATING -> Color(0xFFFACC15)
                else -> null
            }
            if (sparkleColor != null && tick % 4 < 3) {
                val floatY = (petTopY - 1.2f * px - ((tick % 5) * 0.5f)).coerceAtLeast(2f)
                val sx = (centerX + 7.5f * px).coerceAtMost(size.width - 3f)
                drawCircle(
                    color = sparkleColor.copy(alpha = 0.85f * oledAlpha),
                    radius = 1.4.dp.toPx(),
                    center = Offset(sx, floatY)
                )
            }
        }
    }
}

/**
 * Inside-Pill calm companion when PetPlacementMode.INSIDE is active and NO other card occupies the pill.
 * - Calm by default: sits quietly in the clear outer wing (blinking occasionally), then drifts off
 *   into a gentle sleep after ~45s of stillness.
 * - Plays ONE relaxed random animation (bike, unicycle, juggle, snack, or stroll) each time you
 *   unlock your phone, then settles peacefully back into the outer wing!
 */
@Composable
fun InsidePetIdlePillContent(
    petState: PetState,
    isCharging: Boolean,
    cutoutWidthDp: Dp,
    oledAlpha: Float,
    activityPulse: PetActivityPulse = PetActivityPulse(),
    isPreviewMode: Boolean = false,
    initialPosNorm: Float = -0.82f,
    onPosChanged: (Float) -> Unit = {},
    onRequestBreakout: () -> Unit = {}
) {
    var tick by remember { mutableIntStateOf(0) }
    var posNorm by remember { mutableFloatStateOf(initialPosNorm.coerceIn(-0.92f, 0.92f)) }
    var direction by remember { mutableFloatStateOf(if (initialPosNorm < 0f) 1f else -1f) }
    var lastPlayful by remember { mutableStateOf(PetIdleActivity.STROLL) }
    var desiredActivity by remember { mutableStateOf(PetIdleActivity.SIT_CHILL) }
    var ticksRemaining by remember { mutableIntStateOf(if (isPreviewMode) 14 else 48) }
    var lastHandledSeq by remember { mutableStateOf(activityPulse.seq) }

    // Trigger a playful animation on unlock, Home return, app switch, walking steps, or charging!
    LaunchedEffect(activityPulse.seq) {
        if (activityPulse.seq != lastHandledSeq) {
            lastHandledSeq = activityPulse.seq
            val next = activityPulse.preferredActivity ?: pickUnlockPlayfulActivity(lastPlayful)
            lastPlayful = next
            if (next == PetIdleActivity.PERIMETER_BREAKOUT) {
                onRequestBreakout()
                desiredActivity = PetIdleActivity.SIT_CHILL
                ticksRemaining = 48
            } else {
                desiredActivity = next
                ticksRemaining = playfulDurationTicks(next)
                if (!next.isMoving() && abs(posNorm) >= 0.74f) {
                    direction = if (posNorm < 0f) 1f else -1f
                }
            }
        }
    }

    LaunchedEffect(isPreviewMode) {
        while (true) {
            tick += 1
            val inClearWing = abs(posNorm) >= 0.74f

            ticksRemaining -= 1
            if (ticksRemaining <= 0) {
                when (desiredActivity) {
                    PetIdleActivity.SIT_CHILL -> {
                        if (isPreviewMode || Random.nextFloat() < 0.65f) {
                            val next = pickUnlockPlayfulActivity(lastPlayful)
                            lastPlayful = next
                            desiredActivity = next
                            ticksRemaining = playfulDurationTicks(next)
                            if (!next.isMoving() && inClearWing) {
                                direction = if (posNorm < 0f) 1f else -1f
                            }
                        } else {
                            desiredActivity = PetIdleActivity.SLEEP
                            ticksRemaining = Random.nextInt(45, 75) // ~28-46s cozy nap
                        }
                    }
                    PetIdleActivity.SLEEP -> {
                        val next = pickUnlockPlayfulActivity(lastPlayful)
                        lastPlayful = next
                        desiredActivity = next
                        ticksRemaining = playfulDurationTicks(next)
                    }
                    else -> {
                        desiredActivity = PetIdleActivity.SIT_CHILL
                        ticksRemaining = Random.nextInt(38, 58) // ~20-30s calm sit
                    }
                }
            }

            // Ensure stationary states (sit/sleep/eat/juggle) ALWAYS finish walking to the clear outer wing first
            val activeNow = if (!desiredActivity.isMoving() && !inClearWing) {
                PetIdleActivity.STROLL
            } else {
                desiredActivity
            }

            if (activeNow.isMoving()) {
                val speed = when (activeNow) {
                    PetIdleActivity.RIDE_BIKE -> 0.075f
                    PetIdleActivity.UNICYCLE -> 0.056f
                    else -> 0.042f
                }
                posNorm += direction * speed
                if (posNorm >= 0.94f) {
                    posNorm = 0.94f
                    direction = -1f
                } else if (posNorm <= -0.94f) {
                    posNorm = -0.94f
                    direction = 1f
                }
                onPosChanged(posNorm)
            }

            val frameDelay = when (activeNow) {
                PetIdleActivity.SLEEP -> 620L
                PetIdleActivity.SIT_CHILL -> 520L
                else -> 150L
            }
            delay(frameDelay)
        }
    }

    val inClearWing = abs(posNorm) >= 0.74f
    val activeNow = if (petState.isSleeping) {
        PetIdleActivity.SLEEP
    } else if (!desiredActivity.isMoving() && !inClearWing) {
        PetIdleActivity.STROLL
    } else {
        desiredActivity
    }
    val isSleeping = petState.isSleeping || activeNow == PetIdleActivity.SLEEP
    val blinking = !isSleeping && (tick % 11 == 0)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp)
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val neededRows = when (activeNow) {
            PetIdleActivity.RIDE_BIKE -> 17.5f
            PetIdleActivity.UNICYCLE -> 18.2f
            PetIdleActivity.JUGGLE -> 16.2f
            else -> 13.8f
        }
        val maxPxForHeight = ((size.height - 6.dp.toPx()) / neededRows).coerceAtLeast(1.0.dp.toPx())
        val px = minOf(size.height / 18.5f, maxPxForHeight).coerceIn(1.0.dp.toPx(), 1.80.dp.toPx())
        val spriteHalfW = 6.5f * px
        val maxSpan = ((size.width / 2f) - spriteHalfW - 2.dp.toPx()).coerceAtLeast(1f)
        val centerX = (size.width / 2f) + posNorm * maxSpan

        // Smoothly fade the pet as it ducks behind the center physical camera cutout lens
        val distFromCenter = abs(centerX - size.width / 2f)
        val lensHalfPx = (cutoutWidthDp.toPx() * 0.42f).coerceAtLeast(8.dp.toPx())
        val cutoutFade = ((distFromCenter - lensHalfPx * 0.55f) / (lensHalfPx * 0.75f)).coerceIn(0f, 1f)

        val groundY = size.height - 3.dp.toPx()
        val vehicleLift = when (activeNow) {
            PetIdleActivity.RIDE_BIKE -> 3.8f * px
            PetIdleActivity.UNICYCLE -> 4.3f * px + sin(tick * 0.45f) * 0.5f * px
            else -> 0f
        }
        val actionBounce = when (activeNow) {
            PetIdleActivity.STROLL -> abs(sin(tick * 0.42f)) * 0.9f * px
            PetIdleActivity.EAT_SNACK -> if (tick % 4 < 2) 0.9f * px else 0f
            PetIdleActivity.JUGGLE -> abs(sin(tick * 0.38f)) * 1.0f * px
            else -> 0f
        }
        val petBottomY = groundY - vehicleLift - actionBounce
        val petTopY = petBottomY - 10f * px
        val combinedAlpha = oledAlpha * cutoutFade

        if (cutoutFade > 0.04f) {
            with(PixelPetSprites) {
                when (activeNow) {
                    PetIdleActivity.RIDE_BIKE -> drawPixelBike(
                        centerX = centerX,
                        groundY = groundY,
                        pixelSize = px,
                        tick = tick,
                        flipX = direction < 0f,
                        alpha = combinedAlpha
                    )
                    PetIdleActivity.UNICYCLE -> drawPixelUnicycle(
                        centerX = centerX,
                        groundY = groundY,
                        pixelSize = px,
                        tick = tick,
                        flipX = direction < 0f,
                        alpha = combinedAlpha
                    )
                    else -> Unit
                }

                drawPixelPet(
                    species = petState.activeSpecies,
                    accessory = petState.equippedAccessory,
                    centerX = centerX,
                    bottomY = petBottomY,
                    pixelSize = px,
                    walkStep = if (activeNow == PetIdleActivity.STROLL) tick else 0,
                    sleeping = isSleeping,
                    blinking = blinking,
                    flipX = direction < 0f,
                    alpha = combinedAlpha,
                    visualStyle = petState.visualStyle
                )

                when (activeNow) {
                    PetIdleActivity.JUGGLE -> drawPixelJugglingBalls(
                        centerX = centerX,
                        petTopY = petTopY,
                        pixelSize = px,
                        tick = tick,
                        alpha = combinedAlpha
                    )
                    PetIdleActivity.EAT_SNACK -> drawPixelSnackEating(
                        centerX = centerX,
                        groundY = groundY,
                        pixelSize = px,
                        tick = tick,
                        flipX = direction < 0f,
                        alpha = combinedAlpha
                    )
                    PetIdleActivity.SLEEP -> drawPixelSleepZzz(
                        centerX = centerX,
                        petTopY = petTopY,
                        pixelSize = px,
                        tick = tick,
                        alpha = combinedAlpha
                    )
                    else -> Unit
                }
            }

            if (isCharging && tick % 4 < 3) {
                drawCircle(
                    color = Color(0xFF4ADE80).copy(alpha = 0.85f * combinedAlpha),
                    radius = 1.4.dp.toPx(),
                    center = Offset(
                        x = (centerX + 6.5f * px).coerceIn(3f, (size.width - 3f).coerceAtLeast(3f)),
                        y = (petTopY - 1f * px).coerceAtLeast(3f)
                    )
                )
            }
        }
    }
}

/**
 * Compact trailing Pet buddy inside the right wing of the Media pill!
 * Replaces the 4 equalizer lines whenever Island Pet is enabled:
 * - Faces left toward the spinning album-art vinyl record
 * - Bops to the beat and tosses floating pixel music notes toward the spinning circle when playing
 * - Sits calmly watching the paused vinyl when playback pauses
 */
@Composable
fun MediaVinylPetCompanion(
    petState: PetState,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(isPlaying) {
        while (true) {
            tick += 1
            delay(if (isPlaying) 135L else 550L)
        }
    }

    val blinking = !isPlaying && (tick % 10 == 0)

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val minPx = 1.0.dp.toPx()
        val maxPx = 1.95.dp.toPx()
        val px = minOf(size.height / 14.5f, size.width / 15.5f).coerceIn(minPx, maxPx)
        // Tuck pet cleanly inward toward the camera cutout without ever throwing on compact widths
        val minX = 6.5f * px
        val maxX = size.width - 6.5f * px
        val centerX = if (maxX > minX) (size.width * 0.50f).coerceIn(minX, maxX) else size.width * 0.50f
        val groundY = size.height - 1.5.dp.toPx()
        // Playful beat bob + occasional happy jump spin!
        val isBigBeat = isPlaying && (tick % 16 in 12..14)
        val grooveBounce = when {
            isBigBeat -> 3.2f * px
            isPlaying -> abs(sin(tick * 0.70f)) * 2.1f * px
            else -> 0f
        }
        val petBottomY = groundY - grooveBounce
        val petTopY = petBottomY - 10f * px

        with(PixelPetSprites) {
            drawPixelPet(
                species = petState.activeSpecies,
                accessory = petState.equippedAccessory,
                centerX = centerX,
                bottomY = petBottomY,
                pixelSize = px,
                walkStep = if (isPlaying) tick else 0,
                sleeping = false,
                blinking = blinking,
                flipX = true, // Face left toward the spinning album-art vinyl!
                alpha = 1f,
                visualStyle = petState.visualStyle
            )
            if (isPlaying) {
                if (petState.equippedAccessory != PetAccessory.HEADPHONES) {
                    drawPixelHeadphones(
                        centerX = centerX,
                        petTopY = petTopY,
                        pixelSize = px,
                        accentColor = accentColor,
                        alpha = 1f
                    )
                }
                drawPixelMusicNotes(
                    centerX = centerX,
                    petTopY = petTopY,
                    pixelSize = px,
                    tick = tick,
                    accentColor = accentColor,
                    alpha = 1f
                )
            }
        }
    }
}

/**
 * Pill Smash & Head-Peek Breakout!
 * - Phase 1 (0..0.22): Tiny pixel crack lines & burst sparks appear on the bottom edge of the pill.
 * - Phase 2 (0.22..0.80): Pet pops its head & paws out below the pill, looks left and right curiously.
 * - Phase 3 (0.80..1.0): Smoothly ducks back inside the pill and the crack vanishes.
 * Pops cleanly downward so the camera pill never shifts and nothing clips the top bezel!
 */
@Composable
fun PetPerimeterBreakoutOverlay(
    petState: PetState,
    pillWidthDp: Dp,
    pillHeightDp: Dp,
    oledAlpha: Float,
    onLapFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 3_600, easing = LinearEasing)
        )
        onLapFinished()
    }

    val accent = remember(petState.activeSpecies) { Color(petState.activeSpecies.accentArgb) }

    Canvas(modifier = modifier) {
        val u = progress.value.coerceIn(0f, 1f)
        val pillH = pillHeightDp.toPx()
        val pillBottomY = pillH
        val cx = size.width / 2f
        val px = 1.65.dp.toPx()

        // Slight off-center peek spot in the left or right clear zone below the pill
        val peekX = cx - (pillWidthDp.toPx() * 0.24f)

        // Phase 1: Smash sparks & tiny pixel crack lines on the bottom edge of the pill
        if (u < 0.34f) {
            val sparkT = (u / 0.34f).coerceIn(0f, 1f)
            val sparkAlpha = (1f - sparkT) * oledAlpha
            val crackColor = Color.White.copy(alpha = 0.85f * sparkAlpha)
            // Pixel crack zig-zag on bottom edge
            drawLine(
                color = crackColor,
                start = Offset(peekX - 3f * px, pillBottomY - 1f),
                end = Offset(peekX, pillBottomY + 2.5f * px),
                strokeWidth = 1.4.dp.toPx()
            )
            drawLine(
                color = crackColor,
                start = Offset(peekX, pillBottomY + 2.5f * px),
                end = Offset(peekX + 3.2f * px, pillBottomY - 1f),
                strokeWidth = 1.4.dp.toPx()
            )
            // Bursting golden/accent pixel sparks
            val burstR = sparkT * 13.dp.toPx()
            val sparkAngles = listOf(0.35, 1.05, 1.57, 2.09, 2.78)
            sparkAngles.forEachIndexed { idx, ang ->
                val sx = peekX + (cos(ang) * burstR).toFloat()
                val sy = pillBottomY + (sin(ang) * burstR).toFloat()
                drawRect(
                    color = (if (idx % 2 == 0) Color(0xFFFACC15) else accent).copy(alpha = sparkAlpha),
                    topLeft = Offset(sx - 1.5.dp.toPx(), sy - 1.5.dp.toPx()),
                    size = Size(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }

        // Phase 2 & 3: Pet pops its head & paws out below the pill, looks left/right, then ducks back in!
        val emergeFrac = when {
            u < 0.14f -> 0f
            u < 0.30f -> ((u - 0.14f) / 0.16f).coerceIn(0f, 1f) // Pop out!
            u < 0.80f -> 1f                                      // Peek & look around!
            else -> (1f - (u - 0.80f) / 0.20f).coerceIn(0f, 1f)  // Duck back inside!
        }

        if (emergeFrac > 0.02f) {
            // Smooth pop-out distance below the pill bottom edge
            val popDepth = emergeFrac * 10.5f * px
            val wiggle = if (u in 0.30f..0.80f) sin(u * 38f) * 1.1f * px else 0f
            val lookLeft = u in 0.48f..0.66f
            val blinking = u in 0.42f..0.46f || u in 0.70f..0.73f

            // Draw pet peeking down from the bottom edge of the pill
            val petBottomY = pillBottomY + popDepth + wiggle
            with(PixelPetSprites) {
                drawPixelPet(
                    species = petState.activeSpecies,
                    accessory = petState.equippedAccessory,
                    centerX = peekX,
                    bottomY = petBottomY,
                    pixelSize = px,
                    walkStep = 0,
                    sleeping = false,
                    blinking = blinking,
                    flipX = lookLeft,
                    alpha = oledAlpha * emergeFrac.coerceAtMost(1f),
                    visualStyle = petState.visualStyle
                )
            }

            // Little curious '!' pixel pop beside head while looking around
            if (u in 0.32f..0.52f) {
                val exColor = Color(0xFFFACC15).copy(alpha = 0.92f * oledAlpha)
                val exX = peekX + 7.2f * px
                val exY = pillBottomY + 2.5f * px
                drawRect(exColor, Offset(exX, exY), Size(1.3f * px, 3.2f * px))
                drawRect(exColor, Offset(exX, exY + 4.1f * px), Size(1.3f * px, 1.3f * px))
            }
        }
    }
}
