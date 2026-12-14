package app.auraisland.pet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.sin

enum class PetShopShelf(val label: String) {
    PETS("🐾 Pets"),
    HATS("👑 Hats"),
    ROOMS("🏡 Rooms")
}

sealed interface ShopItemPreview {
    data class Companion(val species: PetSpecies) : ShopItemPreview
    data class Hat(val accessory: PetAccessory) : ShopItemPreview
    data class Room(val habitat: PetHabitat) : ShopItemPreview

    val title: String
        get() = when (this) {
            is Companion -> "${species.defaultName} (${species.speciesLabel})"
            is Hat -> "${accessory.emoji} ${accessory.displayName}"
            is Room -> "${habitat.emoji} ${habitat.displayName}"
        }

    val subtitle: String
        get() = when (this) {
            is Companion -> species.tagline
            is Hat -> "Equip on your companion across the island & room"
            is Room -> habitat.tagline
        }

    val costCoins: Int
        get() = when (this) {
            is Companion -> species.unlockCostCoins
            is Hat -> accessory.costCoins
            is Room -> habitat.costCoins
        }

    fun accentColor(fallback: Color): Color = when (this) {
        is Companion -> Color(species.accentArgb)
        is Hat, is Room -> fallback
    }
}

/**
 * Live room backdrop + animated companion preview shared by Shop thumbnails and Try-On modal/panel.
 */
@Composable
fun HabitatPreviewCanvas(
    habitat: PetHabitat,
    species: PetSpecies,
    accessory: PetAccessory,
    visualStyle: PetVisualStyle,
    tick: Int,
    modifier: Modifier = Modifier,
    zoomForPortrait: Boolean = false
) {
    val accent = Color(species.accentArgb)
    Canvas(modifier = modifier) {
        drawRoomHabitatBackdrop(
            habitat = habitat,
            accent = accent,
            isSleep = false,
            tick = tick
        )
        val px = if (zoomForPortrait) {
            minOf(size.width / 20f, size.height / 18f).coerceIn(2.2f, 5.2.dp.toPx())
        } else {
            minOf(size.width / 32f, size.height / 30f).coerceIn(1.5f, 3.8.dp.toPx())
        }
        val bob = abs(sin(tick * 0.24f)) * (1.8f * px)
        with(PixelPetSprites) {
            drawPixelPet(
                species = species,
                accessory = accessory,
                centerX = size.width * 0.50f,
                bottomY = (if (zoomForPortrait) size.height * 0.89f else size.height * 0.87f) - bob,
                pixelSize = px,
                walkStep = tick / 2,
                sleeping = false,
                blinking = tick % 18 == 0,
                flipX = false,
                alpha = 1f,
                visualStyle = visualStyle
            )
        }
    }
}

/**
 * Single cohesive Try-On Preview & Buy card shared by the Pet Studio Dialog and the Cutout Pop-Out Card.
 */
@Composable
fun ShopPreviewConfirmPanel(
    item: ShopItemPreview,
    petState: PetState,
    tick: Int,
    darkSurface: Boolean,
    onSetVisualStyle: (PetVisualStyle) -> Unit,
    onCancel: () -> Unit,
    onConfirmBuy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewSpecies = (item as? ShopItemPreview.Companion)?.species ?: petState.activeSpecies
    val previewAccessory = (item as? ShopItemPreview.Hat)?.accessory ?: petState.equippedAccessory
    val previewHabitat = (item as? ShopItemPreview.Room)?.habitat ?: petState.activeHabitat
    val accent = item.accentColor(Color(petState.activeSpecies.accentArgb))
    val canAfford = petState.coins >= item.costCoins
    val remaining = petState.coins - item.costCoins

    val panelBg = if (darkSurface) Color(0xFF100E18) else Color(0xFF181428)
    val borderTint = Color(0xFFD0BCFF).copy(alpha = 0.36f)
    val titleColor = Color.White
    val subColor = Color.White.copy(alpha = 0.74f)
    val okColor = Color(0xFF4ADE80)
    val warnColor = Color(0xFFFCA5A5)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(panelBg)
            .border(1.4.dp, borderTint, RoundedCornerShape(24.dp))
            .padding(if (darkSurface) 14.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Try-On Preview",
                color = Color(0xFFD0BCFF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Balance: 🪙 ${petState.coins}",
                color = Color(0xFFFACC15),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Live Interactive Try-On Stage (zoomed portrait for Pets & Hats, full wide view for Rooms)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.2.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .semantics {
                    contentDescription = "Live preview of ${item.title}"
                }
        ) {
            HabitatPreviewCanvas(
                habitat = previewHabitat,
                species = previewSpecies,
                accessory = previewAccessory,
                visualStyle = petState.visualStyle,
                tick = tick,
                zoomForPortrait = item !is ShopItemPreview.Room,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Quick Pixel / Real switch when inspecting a new companion
        if (item is ShopItemPreview.Companion) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Preview Style", color = subColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PetVisualStyle.entries.forEach { style ->
                        val selected = petState.visualStyle == style
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.24f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) accent else Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onSetVisualStyle(style) }
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = style.label,
                                color = if (selected) Color.White else subColor,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.title,
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.subtitle,
                color = subColor,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (canAfford) {
                    "After purchase: 🪙 $remaining"
                } else {
                    "Need ${-remaining} more 🪙"
                },
                color = if (canAfford) okColor else warnColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Cancel",
                    color = titleColor,
                    maxLines = 1
                )
            }
            Button(
                onClick = onConfirmBuy,
                enabled = canAfford,
                border = BorderStroke(
                    width = 1.4.dp,
                    color = if (canAfford) Color(0xFFFACC15).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.16f)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2D1F4E),
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFF231D36),
                    disabledContentColor = Color.White.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .weight(1.35f)
                    .heightIn(min = 48.dp)
            ) {
                if (canAfford) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Buy",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = "🪙 ${item.costCoins}",
                            color = Color(0xFFFACC15),
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                } else {
                    Text(
                        text = "Need ${-remaining} 🪙",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun ShopShelfTabStrip(
    selectedShelf: PetShopShelf,
    accent: Color,
    darkSurface: Boolean,
    onSelectShelf: (PetShopShelf) -> Unit,
    modifier: Modifier = Modifier
) {
    val useLightText = darkSurface || MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val activeText = if (useLightText) Color.White else MaterialTheme.colorScheme.onSurface
    val idleText = if (useLightText) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PetShopShelf.entries.forEach { shelf ->
            val selected = shelf == selectedShelf
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) accent.copy(alpha = if (darkSurface) 0.26f else 0.18f)
                        else activeText.copy(alpha = 0.06f)
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) accent else activeText.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelectShelf(shelf) }
                    )
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = shelf.label,
                    color = if (selected) activeText else idleText,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
