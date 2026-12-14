package app.auraisland.pet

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
    modifier: Modifier = Modifier
) {
    val accent = Color(species.accentArgb)
    Canvas(modifier = modifier) {
        drawRoomHabitatBackdrop(
            habitat = habitat,
            accent = accent,
            isSleep = false,
            tick = tick
        )
        val px = minOf(size.width / 32f, size.height / 30f).coerceIn(1.5f, 3.8.dp.toPx())
        val bob = abs(sin(tick * 0.24f)) * (1.8f * px)
        with(PixelPetSprites) {
            drawPixelPet(
                species = species,
                accessory = accessory,
                centerX = size.width * 0.50f,
                bottomY = size.height * 0.87f - bob,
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
 * Try-On Preview & Confirm Buy card. Used inside a Dialog in Pet Studio (`darkSurface = false` or theme)
 * and inline inside the Expanded Island Overlay (`darkSurface = true` to avoid Activity window token crashes).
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

    val useLightText = darkSurface || MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val titleColor = if (useLightText) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (useLightText) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
    val okColor = if (useLightText) Color(0xFF4ADE80) else Color(0xFF166534)
    val warnColor = if (useLightText) Color(0xFFFCA5A5) else MaterialTheme.colorScheme.error
    val panelBg = if (darkSurface) Color(0xFF121624).copy(alpha = 0.94f) else MaterialTheme.colorScheme.surface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(panelBg)
            .then(
                if (darkSurface) {
                    Modifier.border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                } else {
                    Modifier
                }
            )
            .padding(if (darkSurface) 12.dp else 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Try-On Preview",
                color = accent,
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

        // Live Interactive Try-On Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(136.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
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
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "🪙 ${item.costCoins}",
                    color = Color(0xFFFACC15),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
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
                                    else titleColor.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) accent else titleColor.copy(alpha = 0.16f),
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
                                color = if (selected) titleColor else subColor,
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
                    "Price: 🪙 ${item.costCoins} • Remaining: 🪙 $remaining"
                } else {
                    "Price: 🪙 ${item.costCoins} • Need ${-remaining} more 🪙"
                },
                color = if (canAfford) okColor else warnColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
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
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                colors = if (darkSurface) {
                    ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF0B0E14),
                        disabledContainerColor = Color.White.copy(alpha = 0.12f),
                        disabledContentColor = Color.White.copy(alpha = 0.45f)
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = 48.dp)
            ) {
                if (canAfford) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Buy",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF11141E))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "🪙 ${item.costCoins}",
                                color = Color(0xFFFACC15),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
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
