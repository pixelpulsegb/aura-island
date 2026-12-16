package app.auraisland.ui.overlay

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.absoluteValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.auraisland.AuraIslandApp
import app.auraisland.core.engine.ChargingOverlayState
import app.auraisland.core.engine.IslandAction
import app.auraisland.core.engine.IslandActionBus
import app.auraisland.core.engine.IslandStateEngine
import app.auraisland.core.engine.IslandUiState
import app.auraisland.core.model.AudioRouteOption
import app.auraisland.core.model.BluetoothDeviceKind
import app.auraisland.core.model.GestureAction
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.MediaCustomActionItem
import app.auraisland.core.model.NavigationTurnType
import app.auraisland.core.model.QuickControlKind
import app.auraisland.core.model.RingerModeState
import app.auraisland.pet.ExpandedPetCard
import app.auraisland.pet.PetEngine
import app.auraisland.pet.PetState
import app.auraisland.pet.PixelPetSprites
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.cos
import app.auraisland.ui.theme.ExpressiveMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sign
import kotlin.math.sin

private val PopOutCardShape = RoundedCornerShape(34.dp)

/**
 * Peeking Swipeable Multi-Media Carousel Pop-Out Card:
 * - Single media app: clean full-width card (14dp side margins)
 * - 2+ media apps (e.g. Audible + YouTube Music): slightly narrower card with the next card visibly
 *   peeking in from the right edge (depth-scaled) so it's immediately obvious you can swipe between them!
 */
@Composable
fun MediaCarouselPopOutCard(
    mediaList: List<IslandActivity.Media>,
    actionBus: IslandActionBus,
    petState: PetState? = null
) {
    if (mediaList.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { mediaList.size })
    val hasMultiple = mediaList.size > 1
    val pagerPadding = if (hasMultiple) {
        PaddingValues(start = 14.dp, end = 48.dp)
    } else {
        PaddingValues(horizontal = 14.dp)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = pagerPadding,
            pageSpacing = if (hasMultiple) 10.dp else 0.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = mediaList[page]
            val itemAccent = item.accentColorArgb?.let { Color(it) } ?: Color(0xFFD0BCFF)
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                .absoluteValue
                .coerceIn(0f, 1f)
            val cardScale = 1f - (pageOffset * 0.06f)
            val cardAlpha = 1f - (pageOffset * 0.22f)

            val backdropBrush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF121016),
                    itemAccent.copy(alpha = 0.34f),
                    itemAccent.copy(alpha = 0.56f)
                ),
                center = Offset(480f, 300f),
                radius = 780f
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                    }
                    .shadow(16.dp, PopOutCardShape, ambientColor = itemAccent.copy(alpha = 0.25f))
                    .clip(PopOutCardShape)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), PopOutCardShape),
                color = Color(0xFF100E14),
                shape = PopOutCardShape
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(backdropBrush)
                        .padding(
                            horizontal = if (hasMultiple) 18.dp else 20.dp,
                            vertical = if (hasMultiple) 15.dp else 18.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MediaPopOutContent(
                        media = item,
                        accentColor = itemAccent,
                        compactCard = hasMultiple,
                        actionBus = actionBus,
                        petState = if (page == pagerState.currentPage) petState else null
                    )
                }
            }
        }

        if (hasMultiple) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                mediaList.forEachIndexed { idx, _ ->
                    val selected = idx == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .width(if (selected) 18.dp else 6.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) Color.White else Color.White.copy(alpha = 0.36f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingPopOutCard(
    activity: IslandActivity,
    uiState: IslandUiState,
    accentColor: Color,
    stateEngine: IslandStateEngine,
    actionBus: IslandActionBus,
    petEngine: PetEngine = AuraIslandApp.instance.petEngine,
    hostPetOnCard: Boolean = false
) {
    val petState by petEngine.state.collectAsStateWithLifecycle()
    if (activity is IslandActivity.Charging) {
        LiquidChargingPopOutCard(
            charging = ChargingOverlayState(
                isCharging = activity.isCharging,
                batteryPercent = activity.batteryPercent,
                isFastCharging = activity.isFastCharging,
                isWireless = activity.isWireless,
                temperatureC = activity.temperatureC,
                chargeTimeRemainingMillis = uiState.chargingState.chargeTimeRemainingMillis,
                isFullOrDone = uiState.chargingState.isFullOrDone
            ),
            petState = if (hostPetOnCard) petState else null,
            onDismissDone = {
                actionBus.emit(IslandAction.PerformHaptic)
                stateEngine.dismissDoneChargingCard()
            },
            onClick = { stateEngine.collapse() }
        )
        return
    }

    val backdropBrush = remember(accentColor, activity) {
        val midAlpha = if (activity is IslandActivity.Pet) 0.15f else 0.34f
        val outerAlpha = if (activity is IslandActivity.Pet) 0.24f else 0.56f
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF0E1018),
                accentColor.copy(alpha = midAlpha),
                accentColor.copy(alpha = outerAlpha)
            ),
            center = Offset(520f, 340f),
            radius = 850f
        )
    }

    val swipeEnabled = activity is IslandActivity.Notification
    val swipeScope = rememberCoroutineScope()
    val swipeOffsetX = remember(activity.id) { Animatable(0f) }
    var cardWidthPx by remember(activity.id) { mutableFloatStateOf(900f) }
    var crossedThreshold by remember(activity.id) { mutableStateOf(false) }

    val swipeModifier = if (swipeEnabled) {
        val notif = activity as IslandActivity.Notification
        Modifier
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Dismiss notification") {
                        actionBus.emit(IslandAction.NotificationDismiss(notif.notificationKey))
                        stateEngine.removeActivity(notif.id)
                        true
                    }
                )
            }
            .onSizeChanged { size ->
                if (size.width > 0) cardWidthPx = size.width.toFloat()
            }
            .draggable(
                orientation = Orientation.Horizontal,
                state = rememberDraggableState { delta ->
                    swipeScope.launch {
                        val next = swipeOffsetX.value + delta
                        swipeOffsetX.snapTo(next)
                        val past = next.absoluteValue >= cardWidthPx * 0.30f
                        if (past && !crossedThreshold) {
                            crossedThreshold = true
                            actionBus.emit(IslandAction.PerformHaptic)
                        } else if (!past && crossedThreshold) {
                            crossedThreshold = false
                        }
                    }
                },
                onDragStopped = { velocity ->
                    swipeScope.launch {
                        val current = swipeOffsetX.value
                        val dismissByDistance = current.absoluteValue >= cardWidthPx * 0.30f
                        val dismissByFling = velocity.absoluteValue >= 1100f &&
                            current.absoluteValue >= cardWidthPx * 0.10f &&
                            velocity.sign == current.sign
                        if (dismissByDistance || dismissByFling) {
                            val dir = if (current != 0f) current.sign else velocity.sign
                            swipeOffsetX.animateTo(
                                targetValue = dir * (cardWidthPx * 1.18f),
                                animationSpec = tween(durationMillis = 160)
                            )
                            actionBus.emit(IslandAction.NotificationDismiss(notif.notificationKey))
                            stateEngine.removeActivity(notif.id)
                        } else {
                            crossedThreshold = false
                            swipeOffsetX.animateTo(
                                targetValue = 0f,
                                animationSpec = ExpressiveMotion.spatialBouncy()
                            )
                        }
                    }
                }
            )
            .graphicsLayer {
                val dx = swipeOffsetX.value
                translationX = dx
                rotationZ = (dx / cardWidthPx.coerceAtLeast(1f)) * 4.5f
                alpha = (1f - (dx.absoluteValue / (cardWidthPx * 0.85f).coerceAtLeast(1f)) * 0.65f)
                    .coerceIn(0.18f, 1f)
            }
    } else {
        Modifier
    }

    val showCardPet = hostPetOnCard &&
        petState.enabled &&
        activity !is IslandActivity.Pet &&
        activity !is IslandActivity.Media &&
        activity !is IslandActivity.Charging

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(swipeModifier)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (showCardPet) 18.dp else 0.dp)
                .shadow(18.dp, PopOutCardShape, ambientColor = accentColor.copy(alpha = 0.25f))
                .clip(PopOutCardShape)
                .border(1.dp, Color.White.copy(alpha = 0.16f), PopOutCardShape),
            color = Color(0xFF100E14),
            shape = PopOutCardShape
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(backdropBrush)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (activity) {
                        is IslandActivity.Media -> MediaPopOutContent(activity, accentColor, actionBus, petState = petState)
                        is IslandActivity.Notification -> NotificationExpandedCard(activity, accentColor, stateEngine, actionBus)
                        is IslandActivity.Timer -> TimerExpandedCard(activity, accentColor, stateEngine, actionBus)
                        is IslandActivity.Navigation -> NavigationExpandedCard(activity, accentColor, actionBus)
                        is IslandActivity.Bluetooth -> BluetoothExpandedCard(activity, accentColor, actionBus)
                        is IslandActivity.Progress -> ProgressExpandedCard(activity, accentColor, stateEngine, actionBus)
                        is IslandActivity.Flashlight -> FlashlightExpandedCard(activity, accentColor, actionBus)
                        is IslandActivity.Recorder -> RecorderExpandedCard(activity, accentColor, actionBus)
                        is IslandActivity.CustomCard -> CustomExpandedCard(activity, accentColor, stateEngine, actionBus)
                        is IslandActivity.PinnedNote -> PinnedNoteExpandedCard(activity, accentColor, stateEngine)
                        is IslandActivity.QuickControl -> QuickControlExpandedCard(activity, accentColor, actionBus)
                        is IslandActivity.Pet -> ExpandedPetCard(activity, petEngine, stateEngine, actionBus)
                        is IslandActivity.Charging -> Unit
                    }
                }
            }
        }

        // Perched pixel pet resting on the card's outer top border so it never overlaps Close / Open icons
        if (showCardPet) {
            val cardPetLeap = remember(activity.id) { Animatable(0f) }
            LaunchedEffect(activity.id) {
                cardPetLeap.snapTo(0f)
                cardPetLeap.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing))
            }
            Canvas(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 36.dp)
                    .size(width = 36.dp, height = 24.dp)
            ) {
                val u = cardPetLeap.value.coerceIn(0f, 1f)
                val px = 1.65.dp.toPx()
                val yOffset = (1f - u) * 20.dp.toPx()
                with(PixelPetSprites) {
                    drawPixelPet(
                        species = petState.activeSpecies,
                        accessory = petState.equippedAccessory,
                        centerX = size.width / 2f,
                        bottomY = size.height - 2.dp.toPx() - yOffset,
                        pixelSize = px,
                        walkStep = 0,
                        sleeping = false,
                        flipX = true,
                        alpha = u,
                        visualStyle = petState.visualStyle
                    )
                }
            }
        }
    }
}

/**
 * Animated Liquid-Wave Charging Pop-Out Card inspired by Expressive Island:
 * - Two overlapping smooth translucent green sine waves rising to batteryPercent
 * - Gently rising translucent bubbles
 * - Live Wattage & Voltage (W • V) + bold percentage readout
 */
@Composable
fun LiquidChargingPopOutCard(
    charging: ChargingOverlayState,
    petState: PetState? = null,
    onDismissDone: (() -> Unit)? = null,
    onClick: () -> Unit = {}
) {
    val transition = rememberInfiniteTransition(label = "liquidCharging")
    val wavePhase1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing)),
        label = "wave1"
    )
    val wavePhase2 by transition.animateFloat(
        initialValue = (2f * PI).toFloat(),
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing)),
        label = "wave2"
    )
    val bubblePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing)),
        label = "bubbles"
    )

    val levelFraction by animateFloatAsState(
        targetValue = (charging.batteryPercent / 100f).coerceIn(0.18f, 0.92f),
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "liquidLevel"
    )
    val petLeap = remember { Animatable(0f) }
    LaunchedEffect(petState?.enabled) {
        if (petState?.enabled == true) {
            petLeap.snapTo(0f)
            petLeap.animateTo(1f, animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing))
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(142.dp)
            .shadow(16.dp, PopOutCardShape, ambientColor = Color(0xFF4ADE80).copy(alpha = 0.35f))
            .clip(PopOutCardShape)
            .border(1.dp, Color(0xFF86EFAC).copy(alpha = 0.25f), PopOutCardShape)
            .semantics {
                contentDescription = "Charging status, ${charging.batteryPercent} percent"
                role = Role.Button
            }
            .clickable(onClickLabel = "Collapse charging card", onClick = onClick),
        color = Color(0xFF0A0E12),
        shape = PopOutCardShape
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Animated dual-wave liquid fill + floating bubble particles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val baseLineY = h * (1f - levelFraction * 0.78f).coerceIn(0.24f, 0.76f)
                val amp1 = 10.dp.toPx()
                val amp2 = 8.dp.toPx()

                // Back wave (deeper translucent green)
                val backPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, baseLineY)
                    val steps = 48
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val y = baseLineY - 4.dp.toPx() +
                            sin((x / w) * 2.4f * PI + wavePhase2).toFloat() * amp2
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = backPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF86EFAC).copy(alpha = 0.55f), Color(0xFF15803D).copy(alpha = 0.85f)),
                        startY = baseLineY - amp2,
                        endY = h
                    )
                )

                // Front wave (bright luminous emerald gradient)
                val frontPath = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, baseLineY)
                    val steps = 48
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val y = baseLineY +
                            sin((x / w) * 2.1f * PI + wavePhase1).toFloat() * amp1
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = frontPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF5ED969),
                            Color(0xFF2EB856),
                            Color(0xFF1D8C42),
                            Color(0xFF114B27)
                        ),
                        startY = baseLineY - amp1,
                        endY = h
                    )
                )

                // Rising translucent bubble particles inside the liquid
                val bubbleSpecs = listOf(
                    Triple(0.38f, 0.0f, 6.dp.toPx()),
                    Triple(0.50f, 0.35f, 4.dp.toPx()),
                    Triple(0.61f, 0.65f, 5.dp.toPx()),
                    Triple(0.77f, 0.22f, 6.5.dp.toPx())
                )
                bubbleSpecs.forEach { (xFrac, phaseOffset, radius) ->
                    val progress = (bubblePhase + phaseOffset) % 1f
                    val y = h - progress * (h - baseLineY - 10.dp.toPx()).coerceAtLeast(24f)
                    val alpha = (1f - progress) * 0.55f
                    if (y > baseLineY + 6.dp.toPx()) {
                        drawCircle(
                            color = Color.White.copy(alpha = alpha * 0.45f),
                            radius = radius,
                            center = Offset(w * xFrac, y)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = radius * 0.55f,
                            center = Offset(w * xFrac, y)
                        )
                    }
                }

                // Pixel Pet leaping smoothly in (~900ms) and calmly surfing the live green liquid wave!
                if (petState != null && petState.enabled) {
                    val u = petLeap.value.coerceIn(0f, 1f)
                    val surfX = w * 0.64f
                    val waveAngle = (surfX / w) * 2.1f * PI + wavePhase1
                    val waveY = baseLineY + sin(waveAngle).toFloat() * amp1
                    val slopeRad = cos(waveAngle).toFloat() * (amp1 * 2.1f * PI.toFloat() / w)
                    val slopeDeg = (slopeRad * (180f / PI.toFloat())).coerceIn(-14f, 14f)

                    val startY = 6.dp.toPx()
                    val currentY = startY + (waveY - startY) * u -
                        sin(u * PI).toFloat() * 16.dp.toPx()
                    val px = 2.05.dp.toPx()

                    rotate(degrees = if (u >= 0.9f) slopeDeg else 0f, pivot = Offset(surfX, currentY)) {
                        with(PixelPetSprites) {
                            drawPixelSurfboard(
                                centerX = surfX,
                                bottomY = currentY,
                                pixelSize = px,
                                alpha = u
                            )
                            drawPixelPet(
                                species = petState.activeSpecies,
                                accessory = petState.equippedAccessory,
                                centerX = surfX,
                                bottomY = currentY - 1.2f * px,
                                pixelSize = px,
                                walkStep = 0,
                                sleeping = false,
                                flipX = false,
                                alpha = u,
                                visualStyle = petState.visualStyle
                            )
                        }
                    }
                }
            }

            // Subtle dark readability scrim over the bright emerald wave so foreground text exceeds WCAG AA (>= 6:1)
            val chargingReadabilityScrim = Color(0xFF000000).copy(alpha = 0.52f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(chargingReadabilityScrim)
            )

            val isDone = charging.isFullOrDone || charging.batteryPercent >= 100
            // Foreground Charging Telemetry
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when {
                                isDone -> "Done charging"
                                charging.isWireless -> "Wireless charging"
                                else -> "Charging"
                            },
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val timeLeftText = when {
                            isDone -> "Tap ✕ to hide until next charge"
                            charging.chargeTimeRemainingMillis != null -> formatChargeTimeLeft(charging.chargeTimeRemainingMillis)
                            else -> "Estimating time left…"
                        }
                        Text(
                            text = timeLeftText,
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)) {
                                append("${charging.batteryPercent}")
                            }
                            withStyle(SpanStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)) {
                                append("%")
                            }
                        },
                        color = Color.White
                    )
                    if (isDone) {
                        IconButton(
                            onClick = { onDismissDone?.invoke() ?: onClick() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss done charging card",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaPopOutContent(
    media: IslandActivity.Media,
    accentColor: Color,
    actionBus: IslandActionBus,
    compactCard: Boolean = false,
    petState: PetState? = null
) {
    val artSize = if (compactCard) 56.dp else 64.dp
    val playSize = if (compactCard) 52.dp else 56.dp
    val skipSize = 48.dp
    var livePositionMs by remember(
        media.id,
        media.title,
        media.positionMillis,
        media.positionUpdateElapsedMs,
        media.playbackSpeed,
        media.isPlaying
    ) {
        mutableLongStateOf(media.currentPositionMillis(SystemClock.elapsedRealtime()))
    }
    LaunchedEffect(
        media.id,
        media.title,
        media.positionMillis,
        media.positionUpdateElapsedMs,
        media.playbackSpeed,
        media.isPlaying,
        media.durationMillis
    ) {
        livePositionMs = media.currentPositionMillis(SystemClock.elapsedRealtime())
        while (media.isPlaying && media.durationMillis > 0L) {
            delay(500L)
            livePositionMs = media.currentPositionMillis(SystemClock.elapsedRealtime())
        }
    }

    // Header: Rounded-square album art + Bold Title + Artist (tap to open the music app!)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClickLabel = "Open music app") {
                actionBus.emit(IslandAction.PerformHaptic)
                actionBus.emit(IslandAction.MediaOpenApp(media.packageName))
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (media.albumArt != null) {
            Image(
                bitmap = media.albumArt.asImageBitmap(),
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(artSize)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(artSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForActivity(media),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = media.title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = media.artist.ifBlank { "Now Playing" },
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (media.customActions.size >= 2) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                ExpressiveWaveformBars(color = Color.White.copy(alpha = 0.92f), animate = media.isPlaying)
            }
        }
    }

    // Animated Material 3 Expressive Wavy Squiggly Seekbar + Timestamps
    if (media.durationMillis > 0L) {
        val progress = (livePositionMs.toFloat() / media.durationMillis.toFloat()).coerceIn(0f, 1f)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            WavyProgressSeekbar(
                progress = progress,
                isPlaying = media.isPlaying,
                waveColor = Color(0xFFBBD7FF),
                petState = petState,
                petAccent = accentColor,
                onSeek = { frac ->
                    val latest = (AuraIslandApp.instance.stateEngine.getActivity(media.id) as? IslandActivity.Media) ?: media
                    val targetMs = (frac * latest.durationMillis).toLong().coerceIn(0L, latest.durationMillis.coerceAtLeast(0L))
                    livePositionMs = targetMs
                    AuraIslandApp.instance.stateEngine.upsertActivity(
                        latest.copy(
                            positionMillis = targetMs,
                            positionUpdateElapsedMs = SystemClock.elapsedRealtime(),
                            timestampMillis = System.currentTimeMillis()
                        )
                    )
                    actionBus.emit(IslandAction.MediaSeekTo(targetMs, latest.packageName))
                }
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatMediaTime(livePositionMs),
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                val remaining = (media.durationMillis - livePositionMs).coerceAtLeast(0L)
                Text(
                    text = "-${formatMediaTime(remaining)}",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

    // Expressive Transport Controls: optional custom actions (like/shuffle/repeat) + Prev, Play/Pause, Next, Open App
    val customActions = media.customActions.take(2)
    if (customActions.size >= 2) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MediaCustomActionButton(customActions[0], media.packageName, 44.dp, actionBus)
            MediaTransportIconButton(Icons.Rounded.SkipPrevious, "Previous", 44.dp) {
                actionBus.emit(IslandAction.PerformHaptic)
                actionBus.emit(IslandAction.MediaPrevious(media.packageName))
            }
            Surface(
                color = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .size(playSize)
                    .clip(CircleShape)
                    .clickable {
                        actionBus.emit(IslandAction.PerformHaptic)
                        actionBus.emit(IslandAction.MediaPlayPause(media.packageName))
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play or Pause",
                        tint = Color(0xFF141218),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            MediaTransportIconButton(Icons.Rounded.SkipNext, "Next", 44.dp) {
                actionBus.emit(IslandAction.PerformHaptic)
                actionBus.emit(IslandAction.MediaNext(media.packageName))
            }
            MediaCustomActionButton(customActions[1], media.packageName, 44.dp, actionBus)
        }
    } else {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (customActions.size == 1) {
                MediaCustomActionButton(
                    item = customActions[0],
                    packageName = media.packageName,
                    size = 44.dp,
                    actionBus = actionBus,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(if (compactCard) 18.dp else 22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaTransportIconButton(Icons.Rounded.SkipPrevious, "Previous", skipSize) {
                    actionBus.emit(IslandAction.PerformHaptic)
                    actionBus.emit(IslandAction.MediaPrevious(media.packageName))
                }

                Surface(
                    color = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(playSize)
                        .clip(CircleShape)
                        .clickable {
                            actionBus.emit(IslandAction.PerformHaptic)
                            actionBus.emit(IslandAction.MediaPlayPause(media.packageName))
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = Color(0xFF141218),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                MediaTransportIconButton(Icons.Rounded.SkipNext, "Next", skipSize) {
                    actionBus.emit(IslandAction.PerformHaptic)
                    actionBus.emit(IslandAction.MediaNext(media.packageName))
                }
            }

            // Far-right 4-bar waveform button (48dp Android minimum touch target) opens the active music app directly
            Surface(
                color = Color.White.copy(alpha = 0.10f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(48.dp)
                    .clip(CircleShape)
                    .semantics {
                        contentDescription = "Open music app"
                        role = Role.Button
                    }
                    .clickable(onClickLabel = "Open music app") {
                        actionBus.emit(IslandAction.PerformHaptic)
                        actionBus.emit(IslandAction.MediaOpenApp(media.packageName))
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ExpressiveWaveformBars(color = Color.White.copy(alpha = 0.92f), animate = media.isPlaying)
                }
            }
        }
    }
}

@Composable
private fun MediaTransportIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    size: Dp,
    onClick: () -> Unit
) {
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = CircleShape,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun MediaCustomActionButton(
    item: MediaCustomActionItem,
    packageName: String,
    size: Dp,
    actionBus: IslandActionBus,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = CircleShape,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .semantics {
                contentDescription = item.label
                role = Role.Button
            }
            .clickable(onClickLabel = item.label) {
                actionBus.emit(IslandAction.PerformHaptic)
                actionBus.emit(IslandAction.MediaCustomAction(item.action, packageName))
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (item.iconBitmap != null) {
                Image(
                    bitmap = item.iconBitmap.asImageBitmap(),
                    contentDescription = item.label,
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = fallbackIconForMediaCustomAction(item.action, item.label),
                    contentDescription = item.label,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun fallbackIconForMediaCustomAction(
    action: String,
    label: String
): androidx.compose.ui.graphics.vector.ImageVector {
    val key = "$action $label".lowercase()
    return when {
        "favorite" in key || "heart" in key || "love" in key -> Icons.Rounded.FavoriteBorder
        "thumb_up" in key || "thumbs_up" in key || "like" in key -> Icons.Rounded.ThumbUp
        "thumb_down" in key || "dislike" in key -> Icons.Rounded.ThumbDown
        "shuffle" in key -> Icons.Rounded.Shuffle
        "repeat" in key || "loop" in key -> Icons.Rounded.Repeat
        "replay" in key || "rewind" in key || "back" in key -> Icons.Rounded.Replay10
        "forward" in key || "skip_10" in key -> Icons.Rounded.Forward10
        else -> Icons.Rounded.Tune
    }
}

/**
 * Interactive Material 3 Expressive Wavy Squiggly Progress Seekbar.
 * Smoothly animates a sine wave along the played segment while playing, flattens when paused,
 * and supports both tap-to-seek and horizontal drag scrubbing.
 */
@Composable
private fun WavyProgressSeekbar(
    progress: Float,
    isPlaying: Boolean,
    waveColor: Color,
    petState: PetState? = null,
    petAccent: Color = Color(0xFFD0BCFF),
    onSeek: (Float) -> Unit
) {
    val currentOnSeek by rememberUpdatedState(onSeek)
    val animatedAmp by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = ExpressiveMotion.spatialDefault(),
        label = "waveAmp"
    )
    var lastPhase by remember { mutableFloatStateOf(0f) }
    val phase: Float = if (isPlaying || animatedAmp > 0.01f) {
        val transition = rememberInfiniteTransition(label = "wavySeekbar")
        val animPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
            label = "wavePhase"
        )
        lastPhase = animPhase
        animPhase
    } else {
        lastPhase
    }
    val showScrubberPet = petState != null && petState.enabled
    val petLeap = remember { Animatable(0f) }
    LaunchedEffect(showScrubberPet) {
        if (showScrubberPet) {
            petLeap.snapTo(0f)
            petLeap.animateTo(1f, animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing))
        }
    }
    var dragFrac by remember { mutableFloatStateOf(-1f) }
    val displayProgress = if (dragFrac >= 0f) dragFrac else progress.coerceIn(0f, 1f)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                contentDescription = "Media playback progress, ${(displayProgress * 100).toInt()} percent"
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    currentOnSeek(frac)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFrac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        dragFrac = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        if (dragFrac >= 0f) currentOnSeek(dragFrac)
                        dragFrac = -1f
                    },
                    onDragCancel = { dragFrac = -1f }
                )
            }
    ) {
        val w = size.width
        val cy = if (showScrubberPet) size.height - 9.dp.toPx() else size.height / 2f
        val thumbR = 6.dp.toPx()
        val thumbX = (thumbR + (w - 2f * thumbR) * displayProgress).coerceIn(thumbR, w - thumbR)
        val strokeW = 3.dp.toPx()

        // Unplayed straight muted track
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(thumbX, cy),
            end = Offset(w - thumbR, cy),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Played animated wavy squiggly path
        val waveLength = 28.dp.toPx()
        val amplitude = 4.2.dp.toPx() * animatedAmp
        val wavyPath = Path().apply {
            val startX = thumbR
            moveTo(startX, cy)
            val span = (thumbX - startX).coerceAtLeast(0f)
            val steps = (span / 3f).toInt().coerceAtLeast(1)
            for (i in 0..steps) {
                val x = startX + span * (i.toFloat() / steps)
                // Taper gently at both ends so it joins the thumb cleanly
                val edgeTaper = minOf((x - startX) / 14f, (thumbX - x) / 14f, 1f).coerceIn(0f, 1f)
                val y = cy + sin(((x - startX) / waveLength) * 2f * PI - phase).toFloat() * amplitude * edgeTaper
                lineTo(x, y)
            }
        }

        // Subtle luminous halo under the squiggly wave
        drawPath(
            path = wavyPath,
            color = waveColor.copy(alpha = 0.30f),
            style = Stroke(width = strokeW * 2.2f, cap = StrokeCap.Round)
        )
        drawPath(
            path = wavyPath,
            color = waveColor,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )

        // Crisp circular white thumb
        drawCircle(
            color = Color.White,
            radius = thumbR,
            center = Offset(thumbX, cy)
        )

        // Pixel Pet leaping smoothly onto the progress scrubber thumb & grooving along the track!
        if (showScrubberPet) {
            val activePet = petState!!
            val u = petLeap.value.coerceIn(0f, 1f)
            val px = 1.65.dp.toPx()
            val groove = if (isPlaying) kotlin.math.abs(sin(phase * 2f)) * 1.8.dp.toPx() else 0f
            val petX = thumbX.coerceIn(7f * px, w - 7f * px)
            val targetBottomY = cy - thumbR - 1.dp.toPx() - groove
            val petBottomY = targetBottomY - (1f - u) * 20.dp.toPx()
            val petTopY = petBottomY - 10f * px

            with(PixelPetSprites) {
                drawPixelPet(
                    species = activePet.activeSpecies,
                    accessory = activePet.equippedAccessory,
                    centerX = petX,
                    bottomY = petBottomY,
                    pixelSize = px,
                    walkStep = if (isPlaying) (phase * 2f).toInt() else 0,
                    sleeping = false,
                    flipX = false,
                    alpha = u,
                    visualStyle = activePet.visualStyle
                )
                if (isPlaying) {
                    drawPixelHeadphones(
                        centerX = petX,
                        petTopY = petTopY,
                        pixelSize = px,
                        accentColor = petAccent,
                        alpha = u
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationExpandedCard(
    notif: IslandActivity.Notification,
    accentColor: Color,
    stateEngine: IslandStateEngine,
    actionBus: IslandActionBus
) {
    var replyDraft by remember(notif.notificationKey) { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (notif.appIcon != null) {
                Image(
                    bitmap = notif.appIcon.asImageBitmap(),
                    contentDescription = notif.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                )
            }
            Surface(color = Color.White.copy(alpha = 0.14f), shape = CircleShape) {
                Text(
                    text = notif.appName,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.18f),
                shape = CircleShape,
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                    .semantics {
                        contentDescription = "Open ${notif.appName}"
                        role = Role.Button
                    }
                    .clickable(onClickLabel = "Open ${notif.appName}") {
                        actionBus.emit(IslandAction.PerformHaptic)
                        actionBus.emit(IslandAction.NotificationOpen(notif.notificationKey))
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Open",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            IconButton(
                onClick = {
                    actionBus.emit(IslandAction.PerformHaptic)
                    actionBus.emit(IslandAction.NotificationDismiss(notif.notificationKey))
                    stateEngine.removeActivity(notif.id)
                },
                modifier = Modifier.size(44.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.10f),
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Open ${notif.appName}") {
                actionBus.emit(IslandAction.PerformHaptic)
                actionBus.emit(IslandAction.NotificationOpen(notif.notificationKey))
            }
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = notif.title,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (notif.body.isNotBlank()) {
            Text(
                text = notif.body,
                color = Color.White.copy(alpha = 0.86f),
                fontSize = 14.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (notif.canReply) {
        var replyInputActive by remember(notif.notificationKey) { mutableStateOf(false) }
        val focusRequester = remember(notif.notificationKey) { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        LaunchedEffect(replyInputActive) {
            if (replyInputActive) {
                delay(80L)
                runCatching { focusRequester.requestFocus() }
                keyboardController?.show()
            }
        }

        if (!replyInputActive) {
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(22.dp))
                    .semantics { role = Role.Button }
                    .clickable(onClickLabel = "Type a reply") {
                        actionBus.emit(IslandAction.PerformHaptic)
                        stateEngine.setQuickReplyFocused(true)
                        replyInputActive = true
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = notif.replyHint,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyDraft,
                    onValueChange = { replyDraft = it },
                    placeholder = {
                        Text(notif.replyHint, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.42f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                stateEngine.setQuickReplyFocused(true)
                            }
                        }
                )
                Surface(
                    color = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = replyDraft.isNotBlank(), role = Role.Button) {
                            actionBus.emit(IslandAction.PerformHaptic)
                            actionBus.emit(IslandAction.NotificationQuickReply(notif.notificationKey, replyDraft))
                            replyDraft = ""
                            replyInputActive = false
                            stateEngine.setQuickReplyFocused(false)
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send Reply",
                            tint = Color(0xFF141218),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    val nonReplyActions = notif.actions.filterNot { it.isReply }
    if (nonReplyActions.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            nonReplyActions.forEach { act ->
                AssistChip(
                    onClick = {
                        actionBus.emit(IslandAction.PerformHaptic)
                        actionBus.emit(IslandAction.NotificationInvokeAction(notif.notificationKey, act.index))
                    },
                    label = { Text(act.title, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = Color.White.copy(alpha = 0.16f)
                    ),
                    border = null
                )
            }
        }
    }
}

private fun Modifier.openActivityAppOnTap(
    packageName: String,
    notificationKey: String,
    actionBus: IslandActionBus
): Modifier = if (packageName.isNotBlank() || notificationKey.isNotBlank()) {
    clickable(
        onClickLabel = "Open app",
        role = Role.Button
    ) {
        actionBus.emit(IslandAction.PerformHaptic)
        actionBus.emit(IslandAction.OpenActivityApp(packageName, notificationKey))
    }
} else {
    this
}

@Composable
private fun NotificationActionChipsRow(
    actions: List<app.auraisland.core.model.NotificationActionItem>,
    notificationKey: String,
    actionBus: IslandActionBus
) {
    if (actions.isEmpty() || notificationKey.isBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.take(3).forEach { act ->
            AssistChip(
                onClick = {
                    actionBus.emit(IslandAction.PerformHaptic)
                    actionBus.emit(
                        IslandAction.NotificationInvokeAction(
                            notificationKey = notificationKey,
                            actionIndex = act.index,
                            collapseAfter = false
                        )
                    )
                },
                label = { Text(act.title, fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.SemiBold) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = Color.White.copy(alpha = 0.16f)
                ),
                border = null
            )
        }
    }
}

@Composable
private fun TimerExpandedCard(
    timer: IslandActivity.Timer,
    accentColor: Color,
    stateEngine: IslandStateEngine,
    actionBus: IslandActionBus
) {
    var now by remember(timer.id, timer.timestampMillis, timer.isPaused) {
        mutableLongStateOf(if (timer.isPaused) timer.timestampMillis else System.currentTimeMillis())
    }
    LaunchedEffect(timer.id, timer.timestampMillis, timer.isPaused) {
        if (!timer.isPaused) {
            while (true) {
                now = System.currentTimeMillis()
                delay(500L)
            }
        }
    }

    val effectiveNow = if (timer.isPaused) timer.timestampMillis else now
    val displayMillis = if (timer.isStopwatch) {
        (effectiveNow - timer.baseElapsedMillis).coerceAtLeast(0L)
    } else {
        (timer.endTimeMillis - effectiveNow).coerceAtLeast(0L)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .openActivityAppOnTap(timer.sourcePackage, timer.notificationKey, actionBus)
                .padding(vertical = 2.dp)
        ) {
            Text(
                text = timer.label,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = formatDuration(displayMillis),
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        IconButton(onClick = { stateEngine.removeActivity(timer.id) }) {
            Icon(Icons.Rounded.Close, contentDescription = "Hide from island", tint = Color.White.copy(alpha = 0.8f))
        }
    }

    NotificationActionChipsRow(
        actions = timer.actions,
        notificationKey = timer.notificationKey,
        actionBus = actionBus
    )

    if (!timer.isStopwatch && timer.totalDurationMillis > 0L) {
        val progress = (displayMillis.toFloat() / timer.totalDurationMillis.toFloat()).coerceIn(0f, 1f)
        LinearProgressIndicator(
            progress = { progress },
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.2f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun NavigationExpandedCard(
    nav: IslandActivity.Navigation,
    accentColor: Color,
    actionBus: IslandActionBus
) {
    val turnIcon = when (nav.turnType) {
        NavigationTurnType.LEFT, NavigationTurnType.SLIGHT_LEFT -> Icons.Rounded.TurnLeft
        NavigationTurnType.RIGHT, NavigationTurnType.SLIGHT_RIGHT -> Icons.Rounded.TurnRight
        NavigationTurnType.U_TURN -> Icons.Rounded.UTurnLeft
        else -> Icons.Rounded.Straight
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .openActivityAppOnTap(nav.sourcePackage, nav.notificationKey, actionBus)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(turnIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(nav.distanceText, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(nav.instruction, color = Color.White.copy(alpha = 0.92f), fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (nav.etaText.isNotBlank()) {
                Text(nav.etaText, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun BluetoothExpandedCard(
    bt: IslandActivity.Bluetooth,
    accentColor: Color,
    actionBus: IslandActionBus
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Headphones, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Column {
                Text(bt.deviceName, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(if (bt.isConnected) "Connected" else "Disconnected", color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp)
            }
        }
        bt.batteryPercent?.let { pct ->
            Text("$pct%", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        }
    }

    if (bt.availableRoutes.isNotEmpty()) {
        AudioRouteSelectorRow(routes = bt.availableRoutes, accentColor = Color.White, actionBus = actionBus)
    }
}

@Composable
private fun ProgressExpandedCard(
    progress: IslandActivity.Progress,
    accentColor: Color,
    stateEngine: IslandStateEngine,
    actionBus: IslandActionBus
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .openActivityAppOnTap(progress.sourcePackage, progress.notificationKey, actionBus)
                .padding(vertical = 2.dp)
        ) {
            Text(progress.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (progress.subtitle.isNotBlank()) {
                Text(progress.subtitle, color = Color.White.copy(alpha = 0.76f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (progress.isIndeterminate) "Working" else "${(progress.fraction * 100).toInt()}%",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            IconButton(
                onClick = {
                    if (progress.notificationKey.isNotBlank()) {
                        actionBus.emit(IslandAction.NotificationDismiss(progress.notificationKey))
                    }
                    stateEngine.removeActivity(progress.id)
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
            }
        }
    }
    if (progress.isIndeterminate) {
        LinearProgressIndicator(
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.22f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    } else {
        LinearProgressIndicator(
            progress = { progress.fraction },
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.22f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun FlashlightExpandedCard(
    flash: IslandActivity.Flashlight,
    accentColor: Color,
    actionBus: IslandActionBus
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Rounded.FlashlightOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            Column {
                Text("Flashlight", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = if (flash.maxStrengthLevel > 1) {
                        "Brightness ${flash.strengthLevel} / ${flash.maxStrengthLevel}"
                    } else {
                        "Active"
                    },
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 13.sp
                )
            }
        }
        Button(
            onClick = {
                actionBus.emit(IslandAction.PerformHaptic)
                actionBus.emit(IslandAction.ToggleFlashlight)
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF141218)),
            shape = CircleShape
        ) {
            Icon(Icons.Rounded.FlashlightOff, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Off", fontWeight = FontWeight.Bold)
        }
    }

    if (flash.maxStrengthLevel > 1) {
        Slider(
            value = flash.strengthLevel.toFloat(),
            onValueChange = { level ->
                actionBus.emit(IslandAction.SetFlashlightStrength(level.toInt().coerceAtLeast(1)))
            },
            valueRange = 1f..flash.maxStrengthLevel.toFloat(),
            steps = (flash.maxStrengthLevel - 2).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
            ),
            modifier = Modifier.semantics {
                contentDescription = "Flashlight brightness, level ${flash.strengthLevel} of ${flash.maxStrengthLevel}"
            }
        )
    }
}

@Composable
private fun RecorderExpandedCard(
    recorder: IslandActivity.Recorder,
    accentColor: Color,
    actionBus: IslandActionBus
) {
    var now by remember(recorder.id, recorder.timestampMillis, recorder.isPaused) {
        mutableLongStateOf(if (recorder.isPaused) recorder.timestampMillis else System.currentTimeMillis())
    }
    LaunchedEffect(recorder.id, recorder.timestampMillis, recorder.isPaused) {
        if (!recorder.isPaused) {
            while (true) {
                now = System.currentTimeMillis()
                delay(500L)
            }
        }
    }
    val effectiveNow = if (recorder.isPaused) recorder.timestampMillis else now
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .openActivityAppOnTap(recorder.sourcePackage, recorder.notificationKey, actionBus)
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF5252))
            )
            Column {
                Text(recorder.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = formatDuration((effectiveNow - recorder.startedAtMillis).coerceAtLeast(0L)),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
        ExpressiveWaveformBars(color = Color.White, animate = !recorder.isPaused)
    }
    NotificationActionChipsRow(
        actions = recorder.actions,
        notificationKey = recorder.notificationKey,
        actionBus = actionBus
    )
}

@Composable
private fun CustomExpandedCard(
    custom: IslandActivity.CustomCard,
    accentColor: Color,
    stateEngine: IslandStateEngine,
    actionBus: IslandActionBus
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            if (custom.badgeText.isNotBlank()) {
                Surface(color = Color.White.copy(alpha = 0.16f), shape = CircleShape) {
                    Text(
                        text = custom.badgeText,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
            Text(custom.title, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            if (custom.subtitle.isNotBlank()) {
                Text(custom.subtitle, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
            }
        }
        IconButton(onClick = { stateEngine.removeActivity(custom.id) }) {
            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = Color.White.copy(alpha = 0.8f))
        }
    }
    custom.progressFraction?.let { frac ->
        LinearProgressIndicator(
            progress = { frac.coerceIn(0f, 1f) },
            color = Color.White,
            trackColor = Color.White.copy(alpha = 0.22f),
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
        )
    }
    custom.actionUri?.let { uri ->
        Button(
            onClick = { actionBus.emit(IslandAction.OpenUri(uri)) },
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF141218)),
            shape = CircleShape
        ) {
            Text("Open Action", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PinnedNoteExpandedCard(
    note: IslandActivity.PinnedNote,
    accentColor: Color,
    stateEngine: IslandStateEngine
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Pinned Note", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(note.text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
        IconButton(onClick = { stateEngine.removeActivity(note.id) }) {
            Icon(Icons.Rounded.Close, contentDescription = "Hide Note", tint = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun QuickControlExpandedCard(
    ctrl: IslandActivity.QuickControl,
    accentColor: Color,
    actionBus: IslandActionBus
) {
    when (ctrl.kind) {
        QuickControlKind.VOLUME -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = Color.White)
                Text("Media Volume", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("${(ctrl.valueFraction * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.ExtraBold)
            }
            Slider(
                value = ctrl.valueFraction,
                onValueChange = { actionBus.emit(IslandAction.SetVolume(it)) },
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.semantics {
                    contentDescription = "Media volume, ${(ctrl.valueFraction * 100).toInt()} percent"
                }
            )
        }
        QuickControlKind.BRIGHTNESS -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (ctrl.isAdaptiveBrightness) Icons.Rounded.BrightnessAuto else Icons.Rounded.Brightness6,
                    contentDescription = null,
                    tint = Color.White
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Brightness", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        text = if (ctrl.isAdaptiveBrightness) "Adaptive Auto" else "Manual",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp
                    )
                }
                Surface(
                    color = if (ctrl.isAdaptiveBrightness) Color.White else Color.White.copy(alpha = 0.16f),
                    shape = CircleShape,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(CircleShape)
                        .semantics {
                            contentDescription = "Adaptive brightness"
                        }
                        .toggleable(
                            value = ctrl.isAdaptiveBrightness,
                            role = Role.Switch,
                            onValueChange = {
                                actionBus.emit(IslandAction.PerformHaptic)
                                actionBus.emit(IslandAction.ToggleAdaptiveBrightness)
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Auto",
                            color = if (ctrl.isAdaptiveBrightness) Color(0xFF141218) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "${(ctrl.valueFraction * 100).toInt()}%",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
            Slider(
                value = ctrl.valueFraction,
                onValueChange = { actionBus.emit(IslandAction.SetBrightness(it)) },
                colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.semantics {
                    contentDescription = "Screen brightness, ${(ctrl.valueFraction * 100).toInt()} percent"
                }
            )
        }
        QuickControlKind.RINGER_MODE -> {
            val icon = when (ctrl.ringerMode) {
                RingerModeState.SOUND -> Icons.Rounded.NotificationsActive
                RingerModeState.VIBRATE -> Icons.Rounded.Vibration
                RingerModeState.SILENT -> Icons.Rounded.NotificationsOff
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Column {
                        Text("Sound Profile", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                        Text(ctrl.ringerMode.name, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = { actionBus.emit(IslandAction.CycleRingerMode) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF141218)),
                    shape = CircleShape
                ) {
                    Text("Cycle", fontWeight = FontWeight.Bold)
                }
            }
        }
        QuickControlKind.AUDIO_OUTPUT -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Audio Output",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        actionBus.emit(IslandAction.PerformHaptic)
                        actionBus.emit(IslandAction.OpenSystemMediaOutput)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF141218)
                    ),
                    shape = CircleShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Media Switcher", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            AudioRouteSelectorRow(routes = ctrl.audioRoutes, accentColor = Color.White, actionBus = actionBus)
        }
    }
}

@Composable
private fun AudioRouteSelectorRow(
    routes: List<AudioRouteOption>,
    accentColor: Color,
    actionBus: IslandActionBus
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        routes.forEach { route ->
            val icon = when (route.kind) {
                BluetoothDeviceKind.SPEAKER -> Icons.Rounded.Speaker
                else -> Icons.Rounded.Headphones
            }
            AssistChip(
                onClick = {
                    actionBus.emit(IslandAction.PerformHaptic)
                    actionBus.emit(IslandAction.SelectAudioRoute(route.id))
                },
                leadingIcon = {
                    Icon(icon, contentDescription = null, tint = if (route.isActive) Color(0xFF141218) else Color.White, modifier = Modifier.size(16.dp))
                },
                label = {
                    Text(
                        text = route.name,
                        color = if (route.isActive) Color(0xFF141218) else Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = if (route.isActive) accentColor else Color.White.copy(alpha = 0.16f)
                ),
                border = null
            )
        }
    }
}

private fun formatDuration(millis: Long): String {
    val totalSec = millis / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) "%d:%02d:%02d".format(hours, mins, secs) else "%02d:%02d".format(mins, secs)
}

private fun formatMediaTime(millis: Long): String {
    val totalSec = (millis / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) "%d:%02d:%02d".format(hours, mins, secs) else "%d:%02d".format(mins, secs)
}

private fun formatChargeTimeLeft(millis: Long): String {
    val totalMins = ((millis + 30_000L) / 60_000L).coerceAtLeast(1L)
    val hours = totalMins / 60L
    val mins = totalMins % 60L
    return when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m left"
        hours > 0L -> "${hours}h left"
        else -> "$mins min left"
    }
}
