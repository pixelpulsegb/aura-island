package app.auraisland.ui.overlay

import android.graphics.PathMeasure as AndroidPathMeasure
import android.graphics.RectF as AndroidRectF
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.auraisland.AuraIslandApp
import app.auraisland.core.engine.IslandAction
import app.auraisland.core.engine.IslandActionBus
import app.auraisland.core.engine.IslandStateEngine
import app.auraisland.core.engine.IslandVisualState
import app.auraisland.core.model.BurnInProtectionLevel
import app.auraisland.core.model.IslandActivity
import app.auraisland.core.model.PillOutlineMode
import app.auraisland.pet.InsidePetIdlePillContent
import app.auraisland.pet.MediaVinylPetCompanion
import app.auraisland.pet.PET_BREAKOUT_HALO_DP
import app.auraisland.pet.PET_PERCH_HEADROOM_DP
import app.auraisland.pet.PetAccessory
import app.auraisland.pet.PetEngine
import app.auraisland.pet.PetPerchTrack
import app.auraisland.pet.PetPerimeterBreakoutOverlay
import app.auraisland.pet.PetPlacementMode
import app.auraisland.pet.PetReactionMood
import app.auraisland.pet.PetSpecies
import app.auraisland.pet.PetState
import app.auraisland.pet.PetVisualStyle
import app.auraisland.pet.PixelPetSpriteView
import app.auraisland.ui.theme.AuraIslandTheme
import app.auraisland.ui.theme.ExpressiveMotion
import kotlinx.coroutines.delay

private val PureIslandBlack = Color(0xFF000000)

enum class OverlayLayerMode {
    COMBINED,
    PILL_ONLY,
    CARDS_ONLY
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun IslandOverlayRoot(
    stateEngine: IslandStateEngine,
    actionBus: IslandActionBus,
    petEngine: PetEngine = AuraIslandApp.instance.petEngine,
    isPreviewMode: Boolean = false,
    layerMode: OverlayLayerMode = OverlayLayerMode.COMBINED
) {
    val uiState by stateEngine.uiState.collectAsStateWithLifecycle()
    val petState by petEngine.state.collectAsStateWithLifecycle()
    val petActivityPulse by petEngine.activityPulse.collectAsStateWithLifecycle()
    val isBreakoutActive by petEngine.isBreakoutActive.collectAsStateWithLifecycle()

    AuraIslandTheme(darkTheme = true) {
        if (uiState.visualState == IslandVisualState.HIDDEN && !isPreviewMode) {
            return@AuraIslandTheme
        }

        val settings = uiState.settings
        val primary = uiState.primaryActivity
        val secondary = uiState.secondaryActivity
        val charging = uiState.chargingState
        val showChargingCard = charging.showChargingCard
        val showChargingRing = charging.isCharging &&
            settings.showChargingEdgeRing &&
            settings.pillOutlineMode != PillOutlineMode.OFF
        val isExpanded = uiState.visualState == IslandVisualState.EXPANDED &&
            (primary != null || showChargingCard)

        // Precompute ordered expanded card stack so we assign STRICTLY ONE pet host on screen!
        val orderedCards = remember(uiState.activeStack, uiState.selectedIndex) {
            val list = uiState.activeStack
            if (list.isEmpty()) emptyList()
            else {
                val sel = list.getOrNull(uiState.selectedIndex)
                if (sel != null) listOf(sel) + list.filterNot { it.id == sel.id }
                else list
            }
        }
        val topCard = orderedCards.firstOrNull()
        val petHostCardKey: String? = when {
            !isExpanded || !petState.enabled -> null
            topCard is IslandActivity.Pet -> "pet_hub"
            topCard is IslandActivity.Media -> "media_carousel"
            topCard != null -> topCard.id
            showChargingCard -> "liquid_charging"
            else -> null
        }

        // Slow, calm ~1.3s hand-off: when a card expands, keep the pet briefly in the pill (~450ms)
        // as the card glides open, then hand off smoothly so the pet leaps into ONLY the top card!
        var petHandedOffToCard by remember { mutableStateOf(false) }
        LaunchedEffect(isExpanded, petHostCardKey) {
            if (isExpanded && isBreakoutActive) {
                petEngine.setBreakoutActive(false)
            }
            if (!isExpanded || petHostCardKey == null) {
                petHandedOffToCard = false
            } else if (petHostCardKey == "pet_hub") {
                // Pet Hub card itself owns the pet immediately (no duplicate in pill)
                petHandedOffToCard = true
            } else {
                petHandedOffToCard = false
                delay(450L)
                petHandedOffToCard = true
            }
        }

        val showBreakoutNow = petState.enabled && isBreakoutActive && !isExpanded
        // Pet stays visible in/on the pill when collapsed, OR during the brief 450ms pre-jump beat
        // right after expanding a card (then disappears from pill the instant it leaps onto the card!)
        val petStillInPill = petState.enabled && (!isExpanded || !petHandedOffToCard)

        val showPerchedPet = petStillInPill &&
            petState.placementMode == PetPlacementMode.PERCHED &&
            primary !is IslandActivity.Media &&
            primary !is IslandActivity.Pet &&
            !showBreakoutNow
        val showInsidePetIdle = petStillInPill &&
            petState.placementMode == PetPlacementMode.INSIDE &&
            primary == null &&
            !showBreakoutNow
        val petReactionMood = when {
            petState.isSleeping -> PetReactionMood.SLEEPING
            primary is IslandActivity.Pet && primary.isMilestone -> PetReactionMood.CELEBRATING
            primary is IslandActivity.Media && primary.isPlaying -> PetReactionMood.MUSIC_JAM
            charging.isCharging -> PetReactionMood.CHARGING_ZOOM
            else -> PetReactionMood.WALKING
        }

        val accentColor by animateColorAsState(
            targetValue = primary?.accentColorArgb?.let { Color(it) }
                ?: if (petState.enabled) Color(petState.activeSpecies.accentArgb) else Color(0xFFD0BCFF),
            animationSpec = ExpressiveMotion.effectsDefault(),
            label = "islandAccent"
        )

        val smartChargingColor = when {
            charging.isFullOrDone || charging.batteryPercent >= 99 -> Color(0xFF00E676)
            charging.isWireless -> Color(0xFFFFD54F)
            charging.isFastCharging -> Color(0xFF39D98A)
            else -> Color(0xFF4ADE80)
        }
        val chargingRingColor by animateColorAsState(
            targetValue = when {
                !settings.pillOutlineUseDynamicColor ->
                    Color(settings.pillOutlineColorArgb)
                settings.pillOutlineMode == PillOutlineMode.ALWAYS_ON && (primary != null || petState.enabled) ->
                    accentColor
                else -> smartChargingColor
            },
            animationSpec = ExpressiveMotion.effectsDefault(),
            label = "chargingRingColor"
        )
        val animatedChargingProgress by animateFloatAsState(
            targetValue = (charging.batteryPercent / 100f).coerceIn(0f, 1f),
            animationSpec = ExpressiveMotion.spatialDefault(),
            label = "chargingProgress"
        )
        // AMOLED burn-in protection for the charging ring: gentle breathing pulse + slow traveling
        // highlight so the green subpixels never sit at constant static peak luminance (and dims
        // further once 100% full for safe overnight charging).
        val chargingPulse: Float
        val chargingShimmer: Float
        if (showChargingRing) {
            val chargeTransition = rememberInfiniteTransition(label = "amoledChargingRing")
            val pulseVal by chargeTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "chargingPulse"
            )
            val shimmerVal by chargeTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "chargingShimmer"
            )
            chargingPulse = pulseVal
            chargingShimmer = shimmerVal
        } else {
            chargingPulse = 0f
            chargingShimmer = 0f
        }
        val isChargeComplete = charging.isFullOrDone || charging.batteryPercent >= 100

        // Adaptive OLED Burn-In Protection: dims persistent collapsed pill content based on semantic
        // content identity rather than playback/progress ticks so active songs stay smoothly dimmed.
        val burnIn = settings.burnInProtection
        val semanticBurnInKey = if (settings.burnInDimUntilTap) {
            "passive"
        } else {
            "${burnInSemanticKey(primary)}|${charging.isCharging}"
        }
        var isBurnInDimmed by remember { mutableStateOf(false) }
        LaunchedEffect(
            semanticBurnInKey,
            isExpanded,
            burnIn,
            settings.burnInDimUntilTap,
            isPreviewMode
        ) {
            if (isExpanded || isPreviewMode || burnIn == BurnInProtectionLevel.OFF) {
                isBurnInDimmed = false
            } else if (settings.burnInDimUntilTap) {
                delay(450L)
                isBurnInDimmed = true
            } else if (burnIn.delaySeconds > 0) {
                isBurnInDimmed = false
                delay(burnIn.delaySeconds * 1000L)
                isBurnInDimmed = true
            } else {
                isBurnInDimmed = false
            }
        }
        val oledAlpha by animateFloatAsState(
            targetValue = if (isBurnInDimmed) settings.effectiveBurnInDimmedAlpha() else 1.0f,
            animationSpec = tween(durationMillis = if (isBurnInDimmed) 1600 else 220),
            label = "oledBurnInAlpha"
        )
        val desiredStaticOutlineColor: Color? = when {
            showChargingRing -> null
            settings.pillOutlineMode == PillOutlineMode.ALWAYS_ON && settings.pillOutlineUseDynamicColor ->
                accentColor.copy(alpha = 0.85f * oledAlpha)
            settings.pillOutlineMode == PillOutlineMode.ALWAYS_ON ->
                Color(settings.pillOutlineColorArgb).copy(alpha = 0.92f * oledAlpha)
            else -> null
        }
        val useCalibrationFallback = !isPreviewMode &&
            uiState.cutoutCalibrationGuideActive &&
            !showChargingRing &&
            desiredStaticOutlineColor == null
        val staticOutlineColor: Color? = desiredStaticOutlineColor
            ?: if (useCalibrationFallback) Color(0xFF38BDF8) else null
        val staticOutlineWidth = if (useCalibrationFallback) {
            2.dp
        } else {
            settings.pillOutlineWidthDp.coerceIn(1f, 2.5f).dp
        }

        val profile = uiState.activeProfile
        val cutoutW = profile.baseWidthDp.coerceIn(18f, 140f)
        val cutoutH = profile.baseHeightDp.coerceIn(18f, 54f)
        val widthBoost = settings.pillWidthBoostDp.coerceIn(0f, 48f)
        val heightBoost = settings.pillHeightBoostDp.coerceIn(0f, 14f)

        // Reserve ~157dp on each side of the status bar so Clock + 4 notification icons (left, e.g.
        // Shizuku + 3 app alerts) and Signal + Wi-Fi + Battery (right) NEVER get overlapped by the pill.
        val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()
        val statusBarSafeMaxWidth = (screenWidthDp - 314f).coerceIn(96f, 200f)

        val useInsidePetPillDimensions = primary == null &&
            petState.enabled &&
            petState.placementMode == PetPlacementMode.INSIDE

        // Keep the pill at the exact configured size even when a card expands (no shrinking jump!)
        val pillTargetWidth = when {
            useInsidePetPillDimensions ->
                ((cutoutW + 66f).coerceIn(92f, 118f) + widthBoost).coerceAtMost(statusBarSafeMaxWidth).dp
            primary == null ->
                (cutoutW + widthBoost).coerceAtMost(statusBarSafeMaxWidth).dp
            secondary != null ->
                ((cutoutW + 64f).coerceIn(90f, 116f) + widthBoost).coerceAtMost(statusBarSafeMaxWidth).dp
            else ->
                ((cutoutW + 60f).coerceIn(88f, 112f) + widthBoost).coerceAtMost(statusBarSafeMaxWidth).dp
        }

        val pillTargetHeight = when {
            useInsidePetPillDimensions -> (cutoutH.coerceIn(32f, 40f) + heightBoost).coerceAtMost(50f).dp
            primary == null -> (cutoutH + heightBoost).coerceAtMost(50f).dp
            else -> (cutoutH.coerceIn(32f, 40f) + heightBoost).coerceAtMost(50f).dp
        }

        val pillCorner = profile.cornerRadiusDp.coerceAtLeast(pillTargetHeight.value / 2f).dp

        val animatedPillWidth by animateDpAsState(
            targetValue = pillTargetWidth,
            animationSpec = ExpressiveMotion.spatialBouncy(),
            label = "pillWidth"
        )
        val animatedPillHeight by animateDpAsState(
            targetValue = pillTargetHeight,
            animationSpec = ExpressiveMotion.spatialDefault(),
            label = "pillHeight"
        )

        val showPillLayer = layerMode != OverlayLayerMode.CARDS_ONLY
        val showCardsLayer = layerMode != OverlayLayerMode.PILL_ONLY

        // Dual-window mode keeps the pill window permanently WRAP_CONTENT at fixed (x, y) so
        // WindowManager NEVER resizes or shifts the pill surface on expand/collapse -> zero flicker!
        val topPadding = when {
            layerMode == OverlayLayerMode.CARDS_ONLY && isPreviewMode -> 86.dp
            layerMode == OverlayLayerMode.CARDS_ONLY -> (profile.offsetYDp + animatedPillHeight.value).dp
            isPreviewMode && (showPerchedPet || showBreakoutNow) -> 2.dp
            isPreviewMode -> 12.dp
            else -> profile.offsetYDp.dp
        }
        val xOffset = 0.dp

        val scrimAlpha by animateFloatAsState(
            targetValue = if (isExpanded && showCardsLayer && (layerMode == OverlayLayerMode.CARDS_ONLY || !isPreviewMode)) 0.32f else 0f,
            animationSpec = tween(durationMillis = 170),
            label = "islandScrimAlpha"
        )

        var scrimDragY by remember { mutableFloatStateOf(0f) }
        var scrimTriggered by remember { mutableStateOf(false) }
        val rootModifier = when {
            layerMode == OverlayLayerMode.CARDS_ONLY -> {
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .then(
                        if (isExpanded) {
                            Modifier
                                .pointerInput(isExpanded) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            scrimDragY = 0f
                                            scrimTriggered = false
                                        },
                                        onDragCancel = {
                                            if (isExpanded && !scrimTriggered) {
                                                stateEngine.collapse()
                                            }
                                            scrimDragY = 0f
                                            scrimTriggered = false
                                        },
                                        onDragEnd = {
                                            scrimDragY = 0f
                                            scrimTriggered = false
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            scrimDragY += dragAmount
                                            if (!scrimTriggered) {
                                                if (scrimDragY > 36f) {
                                                    scrimTriggered = true
                                                    actionBus.emit(IslandAction.PerformHaptic)
                                                    stateEngine.collapse()
                                                    actionBus.emit(IslandAction.OpenNotificationShade)
                                                } else if (scrimDragY < -36f) {
                                                    scrimTriggered = true
                                                    actionBus.emit(IslandAction.PerformHaptic)
                                                    stateEngine.collapse()
                                                }
                                            }
                                        }
                                    )
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    actionBus.emit(IslandAction.PerformHaptic)
                                    stateEngine.collapse()
                                }
                        } else {
                            Modifier
                        }
                    )
            }
            isPreviewMode -> Modifier.fillMaxWidth()
            else -> Modifier
        }

        val columnModifier = when {
            layerMode == OverlayLayerMode.CARDS_ONLY || isPreviewMode -> {
                Modifier
                    .fillMaxWidth()
                    .padding(top = topPadding, bottom = 8.dp)
            }
            else -> Modifier
        }

        Box(
            modifier = rootModifier,
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = columnModifier,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                var dragAccumX by remember { mutableFloatStateOf(0f) }
                var dragAccumY by remember { mutableFloatStateOf(0f) }
                var pillSwipeDownAccum by remember { mutableFloatStateOf(0f) }

                if (showPillLayer) {
                val pillShape = RoundedCornerShape(pillCorner)
                @Composable
                fun PillSurfaceBlock(pillWrapperModifier: Modifier) {
                    Box(
                        modifier = pillWrapperModifier,
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(animatedPillWidth)
                                .height(animatedPillHeight)
                            .shadow(
                                elevation = when {
                                    showChargingRing -> 8.dp
                                    staticOutlineColor != null -> 6.dp
                                    else -> 4.dp
                                },
                                shape = pillShape,
                                ambientColor = when {
                                    showChargingRing -> chargingRingColor.copy(alpha = 0.4f)
                                    staticOutlineColor != null -> staticOutlineColor.copy(alpha = 0.35f)
                                    else -> Color.Black
                                },
                                spotColor = when {
                                    showChargingRing -> chargingRingColor.copy(alpha = 0.45f)
                                    staticOutlineColor != null -> staticOutlineColor.copy(alpha = 0.4f)
                                    else -> Color.Black
                                }
                            )
                            .clip(pillShape)
                            .drawStaticPillOutline(
                                enabled = staticOutlineColor != null,
                                strokeWidthDp = staticOutlineWidth,
                                cornerRadius = pillCorner,
                                outlineColor = staticOutlineColor ?: Color.Transparent
                            )
                            .drawChargingEdgeRing(
                                enabled = showChargingRing,
                                progress = animatedChargingProgress,
                                cornerRadius = pillCorner,
                                ringColor = chargingRingColor.copy(alpha = oledAlpha),
                                pulse = chargingPulse,
                                shimmer = chargingShimmer,
                                isFullOrDone = isChargeComplete
                            )
                            .pointerInput(uiState.activeStack.size) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (dragAccumX > 40f) {
                                            actionBus.emit(IslandAction.PerformHaptic)
                                            stateEngine.cycleActivity(-1)
                                        } else if (dragAccumX < -40f) {
                                            actionBus.emit(IslandAction.PerformHaptic)
                                            stateEngine.cycleActivity(1)
                                        }
                                        dragAccumX = 0f
                                    },
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragAccumX += dragAmount
                                    }
                                )
                            }
                            .pointerInput(isExpanded, isPreviewMode) {
                                if (!isPreviewMode) {
                                    var pillDragTriggered = false
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            pillSwipeDownAccum = 0f
                                            pillDragTriggered = false
                                        },
                                        onDragCancel = {
                                            if (isExpanded && !pillDragTriggered) {
                                                stateEngine.collapse()
                                            }
                                            pillSwipeDownAccum = 0f
                                            pillDragTriggered = false
                                        },
                                        onDragEnd = {
                                            if (!pillDragTriggered) {
                                                if (pillSwipeDownAccum > 36f) {
                                                    if (isExpanded) {
                                                        stateEngine.collapse()
                                                    }
                                                    actionBus.emit(IslandAction.OpenNotificationShade)
                                                } else if (pillSwipeDownAccum < -36f && isExpanded) {
                                                    stateEngine.collapse()
                                                }
                                            }
                                            pillSwipeDownAccum = 0f
                                            pillDragTriggered = false
                                        },
                                        onVerticalDrag = { _, dragAmount ->
                                            pillSwipeDownAccum += dragAmount
                                            if (isExpanded && !pillDragTriggered) {
                                                if (pillSwipeDownAccum > 28f) {
                                                    pillDragTriggered = true
                                                    stateEngine.collapse()
                                                    actionBus.emit(IslandAction.OpenNotificationShade)
                                                } else if (pillSwipeDownAccum < -28f) {
                                                    pillDragTriggered = true
                                                    stateEngine.collapse()
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                            .semantics {
                                contentDescription = when {
                                    primary is IslandActivity.Media -> "Dynamic Island, playing ${primary.title}"
                                    primary is IslandActivity.Notification -> "Dynamic Island, notification from ${primary.appName}"
                                    primary is IslandActivity.Pet -> "Dynamic Island, ${petState.petName} Island Pet"
                                    primary != null -> "Dynamic Island, active card"
                                    charging.isCharging -> "Dynamic Island, charging ${charging.batteryPercent} percent"
                                    else -> "Aura Dynamic Island"
                                }
                                role = Role.Button
                            }
                            .combinedClickable(
                                onClickLabel = if (isExpanded) "Collapse Dynamic Island" else "Expand Dynamic Island",
                                onLongClickLabel = "Run long-press shortcut",
                                onClick = {
                                    actionBus.emit(IslandAction.PerformHaptic)
                                    when {
                                        // Always expand the normal card structure (Media, Charging, Notifications, Timers)
                                        // so tapping triggers your pet jumping onto that card instead of forcing the game open!
                                        primary != null || showChargingCard -> stateEngine.toggleExpanded()
                                        showInsidePetIdle -> stateEngine.openPetHub(
                                            petName = petState.petName,
                                            speciesId = petState.activeSpecies.id,
                                            accentArgb = petState.activeSpecies.accentArgb
                                        )
                                        else -> actionBus.emit(IslandAction.ExecuteGesture(settings.singleTapWhenIdle))
                                    }
                                },
                                onLongClick = {
                                    actionBus.emit(IslandAction.ExecuteGesture(settings.longPressAction))
                                }
                            ),
                        color = PureIslandBlack,
                        shape = pillShape
                    ) {
                    if (primary != null) {
                        // Keep UnifiedCompactPillContent mounted continuously so vinyl spin & layout
                        // NEVER reset or shift when the pet hops down into the expanded card!
                        Box(modifier = Modifier.graphicsLayer { alpha = oledAlpha }) {
                            UnifiedCompactPillContent(
                                primary = primary,
                                secondary = secondary,
                                accentColor = accentColor,
                                cutoutWidthDp = cutoutW.dp,
                                petState = petState,
                                showPetInPill = petStillInPill
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showInsidePetIdle,
                                enter = fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 2 },
                                exit = fadeOut(tween(300, easing = FastOutSlowInEasing)) +
                                    slideOutVertically(tween(300, easing = FastOutSlowInEasing)) { it / 2 },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                InsidePetIdlePillContent(
                                    petState = petState,
                                    isCharging = charging.isCharging,
                                    cutoutWidthDp = cutoutW.dp,
                                    oledAlpha = oledAlpha,
                                    activityPulse = petActivityPulse,
                                    isPreviewMode = isPreviewMode,
                                    initialPosNorm = petEngine.lastPillPosNorm,
                                    onPosChanged = { petEngine.lastPillPosNorm = it },
                                    onRequestBreakout = {
                                        if (!isExpanded) petEngine.setBreakoutActive(true)
                                    }
                                )
                            }
                        }
                    }
                }
                    if (showBreakoutNow) {
                        PetPerimeterBreakoutOverlay(
                            petState = petState,
                            pillWidthDp = animatedPillWidth,
                            pillHeightDp = animatedPillHeight,
                            oledAlpha = oledAlpha,
                            onLapFinished = { petEngine.setBreakoutActive(false) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    }
                }

                val pillWrapperBaseModifier = if (showBreakoutNow) {
                    Modifier
                        .offset(x = xOffset)
                        .width(animatedPillWidth + 16.dp)
                        .height(animatedPillHeight + (PET_BREAKOUT_HALO_DP + 6f).dp)
                } else {
                    Modifier.offset(x = xOffset)
                }

                if (isPreviewMode) {
                    if (showPerchedPet) {
                        PetPerchTrack(
                            petState = petState,
                            pillWidthDp = animatedPillWidth,
                            reactionMood = petReactionMood,
                            oledAlpha = oledAlpha,
                            activityPulse = petActivityPulse,
                            isPreviewMode = true,
                            onRequestBreakout = { petEngine.setBreakoutActive(true) },
                            onTapPet = {
                                actionBus.emit(IslandAction.PerformHaptic)
                                stateEngine.openPetHub(
                                    petName = petState.petName,
                                    speciesId = petState.activeSpecies.id,
                                    accentArgb = petState.activeSpecies.accentArgb
                                )
                            },
                            modifier = Modifier.offset(x = xOffset)
                        )
                    }
                    PillSurfaceBlock(pillWrapperBaseModifier)
                } else {
                    Box(contentAlignment = Alignment.TopCenter) {
                        PillSurfaceBlock(
                            Modifier
                                .padding(top = topPadding)
                                .then(pillWrapperBaseModifier)
                        )
                        if (showPerchedPet) {
                            val perchTopDp = (profile.offsetYDp - PET_PERCH_HEADROOM_DP).coerceAtLeast(0f).dp
                            PetPerchTrack(
                                petState = petState,
                                pillWidthDp = animatedPillWidth,
                                reactionMood = petReactionMood,
                                oledAlpha = oledAlpha,
                                activityPulse = petActivityPulse,
                                isPreviewMode = false,
                                onRequestBreakout = { petEngine.setBreakoutActive(true) },
                                onTapPet = {
                                    actionBus.emit(IslandAction.PerformHaptic)
                                    stateEngine.openPetHub(
                                        petName = petState.petName,
                                        speciesId = petState.activeSpecies.id,
                                        accentArgb = petState.activeSpecies.accentArgb
                                    )
                                },
                                modifier = Modifier
                                    .padding(top = perchTopDp)
                                    .offset(x = xOffset)
                                    .zIndex(2f)
                            )
                        }
                    }
                }
                }

                // 2. Floating Stacked Material 3 Expressive Pop-Out Cards (cleanly below status bar!)
                if (showCardsLayer) {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = fadeIn(ExpressiveMotion.effectsDefault()) +
                        scaleIn(ExpressiveMotion.spatialBouncy(), initialScale = 0.86f) +
                        expandVertically(ExpressiveMotion.spatialBouncy(), expandFrom = Alignment.Top),
                    exit = fadeOut(tween(durationMillis = 160)) +
                        scaleOut(tween(durationMillis = 170), targetScale = 0.92f) +
                        shrinkVertically(tween(durationMillis = 170), shrinkTowards = Alignment.Top)
                ) {
                    val stackTopGap = if (isPreviewMode) 12.dp else 18.dp
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = stackTopGap)
                            .then(
                                if (!isPreviewMode || layerMode == OverlayLayerMode.CARDS_ONLY) {
                                    Modifier.verticalScroll(rememberScrollState())
                                } else {
                                    Modifier
                                }
                            )
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragEnd = {
                                        if (dragAccumY < -48f) {
                                            actionBus.emit(IslandAction.PerformHaptic)
                                            stateEngine.collapse()
                                        }
                                        dragAccumY = 0f
                                    },
                                    onVerticalDrag = { _, dragAmount ->
                                        dragAccumY += dragAmount
                                    }
                                )
                            }
                            // Consume taps inside the card stack so they don't trigger outside-scrim dismiss
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val mediaCards = orderedCards.filterIsInstance<IslandActivity.Media>()
                        val hasExplicitChargingCard = orderedCards.any { it is IslandActivity.Charging }
                        var renderedMediaCarousel = false

                        orderedCards.forEach { cardActivity ->
                            if (cardActivity is IslandActivity.Media) {
                                if (!renderedMediaCarousel) {
                                    renderedMediaCarousel = true
                                    MediaCarouselPopOutCard(
                                        mediaList = mediaCards,
                                        actionBus = actionBus,
                                        petState = if (petHandedOffToCard && petHostCardKey == "media_carousel") petState else null
                                    )
                                }
                            } else {
                                val cardAccent = cardActivity.accentColorArgb?.let { Color(it) } ?: Color(0xFFD0BCFF)
                                Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                                    FloatingPopOutCard(
                                        activity = cardActivity,
                                        uiState = uiState,
                                        accentColor = cardAccent,
                                        stateEngine = stateEngine,
                                        actionBus = actionBus,
                                        petEngine = petEngine,
                                        hostPetOnCard = petHandedOffToCard && petHostCardKey == cardActivity.id
                                    )
                                }
                            }
                        }

                        // Always include the animated Liquid-Wave Charging Pop-Out Card when charging (unless Done & dismissed)!
                        if (showChargingCard && !hasExplicitChargingCard) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                                LiquidChargingPopOutCard(
                                    charging = charging,
                                    petState = if (petHandedOffToCard && petHostCardKey == "liquid_charging") petState else null,
                                    onDismissDone = {
                                        actionBus.emit(IslandAction.PerformHaptic)
                                        stateEngine.dismissDoneChargingCard()
                                    },
                                    onClick = {
                                        actionBus.emit(IslandAction.PerformHaptic)
                                        if (charging.isDoneCharging) {
                                            stateEngine.dismissDoneChargingCard()
                                        } else {
                                            stateEngine.collapse()
                                        }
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
}

@Composable
private fun UnifiedCompactPillContent(
    primary: IslandActivity,
    secondary: IslandActivity?,
    accentColor: Color,
    cutoutWidthDp: Dp,
    petState: PetState = PetState(),
    showPetInPill: Boolean = petState.enabled
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            ActivityLeadingGlyph(
                activity = primary,
                accentColor = accentColor,
                size = 24.dp,
                petAccessory = petState.equippedAccessory,
                showPetSprite = showPetInPill,
                petVisualStyle = petState.visualStyle
            )
        }

        // Reserved dead-zone over the physical camera lens
        Spacer(modifier = Modifier.width(cutoutWidthDp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (secondary != null) {
                val secColor = secondary.accentColorArgb?.let { Color(it) } ?: Color(0xFFEFB8C8)
                ActivityLeadingGlyph(
                    activity = secondary,
                    accentColor = secColor,
                    size = 22.dp,
                    petAccessory = petState.equippedAccessory,
                    showPetSprite = showPetInPill,
                    petVisualStyle = petState.visualStyle
                )
            } else {
                CompactTrailingTelemetry(
                    activity = primary,
                    accentColor = accentColor,
                    petState = petState,
                    showPetInPill = showPetInPill
                )
            }
        }
    }
}

@Composable
private fun ActivityLeadingGlyph(
    activity: IslandActivity,
    accentColor: Color,
    size: Dp,
    petAccessory: PetAccessory = PetAccessory.NONE,
    showPetSprite: Boolean = true,
    petVisualStyle: PetVisualStyle = PetVisualStyle.PIXEL
) {
    when {
        activity is IslandActivity.Pet -> {
            val spriteAlpha by animateFloatAsState(
                targetValue = if (showPetSprite) 1f else 0f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                label = "petLeadingGlyphAlpha"
            )
            Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
                if (spriteAlpha > 0.01f) {
                    PixelPetSpriteView(
                        species = PetSpecies.fromId(activity.speciesId),
                        accessory = petAccessory,
                        visualStyle = petVisualStyle,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = spriteAlpha
                                translationY = (1f - spriteAlpha) * 8.dp.toPx()
                            }
                    )
                }
            }
        }
        activity is IslandActivity.Media && activity.albumArt != null -> {
            // Smooth slow vinyl-record spin while playing; pauses cleanly at its exact angle without snapping
            val vinylRotation = remember(activity.title) { Animatable(0f) }
            LaunchedEffect(activity.isPlaying, activity.title) {
                while (activity.isPlaying) {
                    val start = vinylRotation.value % 360f
                    vinylRotation.snapTo(start)
                    vinylRotation.animateTo(
                        targetValue = start + 360f,
                        animationSpec = tween(durationMillis = 9_500, easing = LinearEasing)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = activity.albumArt.asImageBitmap(),
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = vinylRotation.value }
                        .clip(CircleShape)
                )
                // Subtle center vinyl spindle dot when playing
                if (activity.isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0A0E))
                            .border(0.75.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    )
                }
            }
        }
        activity is IslandActivity.Notification && activity.appIcon != null -> {
            Image(
                bitmap = activity.appIcon.asImageBitmap(),
                contentDescription = activity.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconForActivity(activity),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
        }
    }
}

@Composable
private fun CompactTrailingTelemetry(
    activity: IslandActivity,
    accentColor: Color,
    petState: PetState = PetState(),
    showPetInPill: Boolean = petState.enabled
) {
    when (activity) {
        is IslandActivity.Media -> {
            if (petState.enabled) {
                // Keep a fixed slot so nothing shifts when the pet hops down into the music card,
                // and never flash the 4 equalizer bars back in while the Pet add-on is enabled.
                val petSlotVisibility by animateFloatAsState(
                    targetValue = if (showPetInPill) 1f else 0f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                    label = "mediaPillPetHandoff"
                )
                Box(
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .width(30.dp)
                        .height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (petSlotVisibility > 0.01f) {
                        MediaVinylPetCompanion(
                            petState = petState,
                            isPlaying = activity.isPlaying,
                            accentColor = accentColor,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = petSlotVisibility
                                    translationY = (1f - petSlotVisibility) * 10.dp.toPx()
                                }
                        )
                    }
                }
            } else {
                ExpressiveWaveformBars(color = Color.White.copy(alpha = 0.92f), animate = activity.isPlaying)
            }
        }
        is IslandActivity.Recorder -> {
            ExpressiveWaveformBars(color = Color(0xFFEF5350), animate = !activity.isPaused)
        }
        is IslandActivity.Timer -> {
            var now by remember(activity.id, activity.timestampMillis, activity.isPaused) {
                mutableLongStateOf(if (activity.isPaused) activity.timestampMillis else System.currentTimeMillis())
            }
            LaunchedEffect(activity.id, activity.timestampMillis, activity.isPaused) {
                if (!activity.isPaused) {
                    while (true) {
                        now = System.currentTimeMillis()
                        delay(1000L)
                    }
                }
            }
            val effectiveNow = if (activity.isPaused) activity.timestampMillis else now
            val displayMs = if (activity.isStopwatch) {
                (effectiveNow - activity.baseElapsedMillis).coerceAtLeast(0L)
            } else {
                (activity.endTimeMillis - effectiveNow).coerceAtLeast(0L)
            }
            val totalSec = displayMs / 1000L
            val compactText = when {
                totalSec >= 3600L -> "${totalSec / 3600L}h"
                totalSec >= 600L -> "${totalSec / 60L}m"
                else -> "%d:%02d".format(totalSec / 60L, totalSec % 60L)
            }
            Text(
                text = compactText,
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
        is IslandActivity.Charging -> {
            Text(
                text = "${activity.batteryPercent}%",
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        is IslandActivity.Bluetooth -> {
            Text(
                text = activity.batteryPercent?.let { "$it%" } ?: "BT",
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        is IslandActivity.Progress -> {
            Text(
                text = if (activity.isIndeterminate) "…" else "${(activity.fraction * 100).toInt()}%",
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        is IslandActivity.Navigation -> {
            Text(
                text = activity.distanceText,
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        is IslandActivity.Flashlight -> {
            Text(
                text = if (activity.maxStrengthLevel > 1) "${activity.strengthLevel}/${activity.maxStrengthLevel}" else "ON",
                color = accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        is IslandActivity.Pet -> {
            Text(
                text = if (activity.isMilestone && activity.bonusCoins > 0) {
                    "+${activity.bonusCoins}🪙"
                } else {
                    petState.formattedCompactSteps
                },
                color = if (activity.isMilestone) Color(0xFFFACC15) else accentColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
    }
}

private fun buildPillPerimeterPath(
    width: Float,
    height: Float,
    halfStroke: Float,
    cornerRadiusPx: Float
): android.graphics.Path? {
    val left = halfStroke
    val top = halfStroke
    val right = width - halfStroke
    val bottom = height - halfStroke
    if (right <= left || bottom <= top) return null

    val maxRadius = minOf((right - left) / 2f, (bottom - top) / 2f)
    val r = cornerRadiusPx.coerceAtMost(maxRadius)
    val midX = (left + right) / 2f

    return android.graphics.Path().apply {
        moveTo(midX, top)
        lineTo(right - r, top)
        arcTo(AndroidRectF(right - 2f * r, top, right, top + 2f * r), -90f, 90f, false)
        lineTo(right, bottom - r)
        arcTo(AndroidRectF(right - 2f * r, bottom - 2f * r, right, bottom), 0f, 90f, false)
        lineTo(left + r, bottom)
        arcTo(AndroidRectF(left, bottom - 2f * r, left + 2f * r, bottom), 90f, 90f, false)
        lineTo(left, top + r)
        arcTo(AndroidRectF(left, top, left + 2f * r, top + 2f * r), 180f, 90f, false)
        lineTo(midX, top)
        close()
    }
}

private fun Modifier.drawStaticPillOutline(
    enabled: Boolean,
    strokeWidthDp: Dp,
    cornerRadius: Dp,
    outlineColor: Color
): Modifier = drawWithContent {
    drawContent()
    if (!enabled || outlineColor.alpha <= 0.01f) return@drawWithContent
    val strokePx = strokeWidthDp.toPx()
    val perimeter = buildPillPerimeterPath(
        width = size.width,
        height = size.height,
        halfStroke = strokePx / 2f,
        cornerRadiusPx = cornerRadius.toPx()
    ) ?: return@drawWithContent
    drawPath(
        path = perimeter.asComposePath(),
        color = outlineColor,
        style = Stroke(width = strokePx)
    )
}

/**
 * Draws an AMOLED-safe breathing & shimmering charging progress bar along the outer edge of the
 * camera-cutout island capsule (clockwise from 12 o'clock). Gently modulates luminance, stroke
 * width, and a traveling energy highlight so green subpixels never sit statically pinned.
 */
private fun Modifier.drawChargingEdgeRing(
    enabled: Boolean,
    progress: Float,
    cornerRadius: Dp,
    ringColor: Color,
    pulse: Float = 0.5f,
    shimmer: Float = 0f,
    isFullOrDone: Boolean = false
): Modifier = drawWithContent {
    drawContent()
    if (!enabled) return@drawWithContent

    // Gently breathe stroke thickness & brightness (and dim lower once 100% full for overnight safety)
    val baseAlpha = if (isFullOrDone) {
        0.18f + 0.28f * pulse
    } else {
        0.36f + 0.56f * pulse
    }
    val glowAlpha = if (isFullOrDone) {
        0.06f + 0.12f * pulse
    } else {
        0.12f + 0.24f * pulse
    }
    val strokeDp = 2.0f + 0.5f * pulse
    val strokePx = strokeDp.dp.toPx()
    val perimeter = buildPillPerimeterPath(
        width = size.width,
        height = size.height,
        halfStroke = strokePx / 2f,
        cornerRadiusPx = cornerRadius.toPx()
    ) ?: return@drawWithContent

    // Ultra-faint uncharged track (also breathes with pulse to prevent static burn-in)
    drawPath(
        path = perimeter.asComposePath(),
        color = ringColor.copy(alpha = ringColor.alpha * (0.08f + 0.08f * pulse)),
        style = Stroke(width = strokePx)
    )

    val clamped = progress.coerceIn(0.01f, 1f)
    val measure = AndroidPathMeasure(perimeter, false)
    val chargedLen = measure.length * clamped
    val segment = android.graphics.Path()
    measure.getSegment(0f, chargedLen, segment, true)
    val composeSegment = segment.asComposePath()

    // Soft breathing halo
    drawPath(
        path = composeSegment,
        color = ringColor.copy(alpha = ringColor.alpha * glowAlpha),
        style = Stroke(width = strokePx * 1.85f, cap = StrokeCap.Round)
    )
    // Main pulsing charging progress stroke
    drawPath(
        path = composeSegment,
        color = ringColor.copy(alpha = ringColor.alpha * baseAlpha),
        style = Stroke(width = strokePx, cap = StrokeCap.Round)
    )

    // Traveling luminous shimmer comet along the charged arc while actively charging
    if (!isFullOrDone && chargedLen > 12f) {
        val cometLen = (chargedLen * 0.22f).coerceIn(10f, 48f)
        val cometStart = ((chargedLen + cometLen) * shimmer - cometLen).coerceIn(0f, chargedLen)
        val cometEnd = (cometStart + cometLen).coerceAtMost(chargedLen)
        if (cometEnd > cometStart + 1f) {
            val cometPath = android.graphics.Path()
            measure.getSegment(cometStart, cometEnd, cometPath, true)
            drawPath(
                path = cometPath.asComposePath(),
                color = Color.White.copy(alpha = ringColor.alpha * 0.55f),
                style = Stroke(width = strokePx * 0.95f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Sleek 4-bar thin animated equalizer inspired by Expressive Island.
 */
@Composable
fun ExpressiveWaveformBars(
    color: Color,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val heights = if (animate) {
        val transition = rememberInfiniteTransition(label = "waveform")
        val b1 by transition.animateFloat(
            initialValue = 0.28f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
            label = "b1"
        )
        val b2 by transition.animateFloat(
            initialValue = 0.88f,
            targetValue = 0.25f,
            animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
            label = "b2"
        )
        val b3 by transition.animateFloat(
            initialValue = 0.40f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(370), RepeatMode.Reverse),
            label = "b3"
        )
        val b4 by transition.animateFloat(
            initialValue = 0.72f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(tween(470), RepeatMode.Reverse),
            label = "b4"
        )
        listOf(b1, b2, b3, b4)
    } else {
        listOf(0.30f, 0.55f, 0.42f, 0.68f)
    }
    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height((14f * frac).dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

fun iconForActivity(activity: IslandActivity): ImageVector = when (activity) {
    is IslandActivity.Media -> Icons.Rounded.MusicNote
    is IslandActivity.Notification -> Icons.Rounded.Notifications
    is IslandActivity.Timer -> Icons.Rounded.Timer
    is IslandActivity.Navigation -> Icons.Rounded.Navigation
    is IslandActivity.Charging -> Icons.Rounded.BatteryChargingFull
    is IslandActivity.Bluetooth -> Icons.Rounded.BluetoothAudio
    is IslandActivity.Progress -> Icons.Rounded.Download
    is IslandActivity.Flashlight -> Icons.Rounded.FlashlightOn
    is IslandActivity.Recorder -> Icons.Rounded.Mic
    is IslandActivity.CustomCard -> Icons.Rounded.Extension
    is IslandActivity.PinnedNote -> Icons.Rounded.PushPin
    is IslandActivity.QuickControl -> Icons.Rounded.Tune
    is IslandActivity.Pet -> Icons.Rounded.Pets
}

internal fun burnInSemanticKey(primary: IslandActivity?): String = when (primary) {
    null -> "idle"
    is IslandActivity.Media -> "media|${primary.id}|${primary.title}|${primary.artist}"
    is IslandActivity.Notification -> "notif|${primary.id}|${primary.title}|${primary.body}"
    is IslandActivity.Timer -> "timer|${primary.id}"
    is IslandActivity.Progress -> "progress|${primary.id}|${primary.title}"
    is IslandActivity.Navigation -> "nav|${primary.id}|${primary.instruction}"
    is IslandActivity.Charging -> "charging|${primary.id}|${primary.isCharging}"
    else -> primary.id
}
