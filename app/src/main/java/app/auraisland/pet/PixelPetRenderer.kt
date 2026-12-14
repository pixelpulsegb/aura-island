package app.auraisland.pet

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

enum class PetIdleActivity {
    SIT_CHILL,
    STROLL,
    SLEEP,
    EAT_SNACK,
    RIDE_BIKE,
    UNICYCLE,
    JUGGLE,
    PERIMETER_BREAKOUT
}

/**
 * Crisp 12x10 pixel-art sprites rendered natively on Jetpack Compose Canvas.
 * Zero bitmap asset overhead, razor-sharp at any DPI, and supports dynamic hats & OLED dimming.
 */
object PixelPetSprites {

    // 12x10 pixel grids for each species (walk frame 1, walk frame 2, sleep frame)
    private val catWalk1 = arrayOf(
        "..OO....OO..",
        ".OPPO..OPPO.",
        ".OOOOOOOOOO.",
        ".OOWOOOOOOW.",
        ".OOKOOOOOOK.",
        ".OOOOPPOOOO.",
        "..OOOOOOOO..",
        ".OODDOODDOO.",
        "..OO....OO..",
        "..WW....WW.."
    )
    private val catWalk2 = arrayOf(
        "..OO....OO..",
        ".OPPO..OPPO.",
        ".OOOOOOOOOO.",
        ".OOWOOOOOOW.",
        ".OOKOOOOOOK.",
        ".OOOOPPOOOO.",
        "..OOOOOOOO..",
        ".OODDOODDOO.",
        "...OO..OO...",
        "...WW..WW..."
    )
    private val catSleep = arrayOf(
        "............",
        "............",
        "............",
        "..OO....OO..",
        ".OPPO..OPPO.",
        ".OOOOOOOOOO.",
        ".OODDOODDOO.",
        ".OOOOOOOOOO.",
        ".WWOOOOOOWW.",
        "............"
    )

    private val shibaWalk1 = arrayOf(
        ".OO......OO.",
        ".OOW....WOO.",
        ".OOOOOOOOOO.",
        ".OOWWWWWWOO.",
        ".OWKWWWWKWO.",
        ".OWWWKKWWWO.",
        "..WWWPWWWW..",
        ".OOWWWWWWOO.",
        "..OO....OO..",
        "..WW....WW.."
    )
    private val shibaWalk2 = arrayOf(
        ".OO......OO.",
        ".OOW....WOO.",
        ".OOOOOOOOOO.",
        ".OOWWWWWWOO.",
        ".OWKWWWWKWO.",
        ".OWWWKKWWWO.",
        "..WWWPWWWW..",
        ".OOWWWWWWOO.",
        "...OO..OO...",
        "...WW..WW..."
    )
    private val shibaSleep = arrayOf(
        "............",
        "............",
        "............",
        ".OO......OO.",
        ".OOW....WOO.",
        ".OOOOOOOOOO.",
        ".OWDDWWDDWO.",
        ".OOWWWWWWOO.",
        ".WWOOOOOOWW.",
        "............"
    )

    private val axolotlWalk1 = arrayOf(
        "F..........F",
        "FF.PPPPPP.FF",
        ".FPPPPPPPPF.",
        "FPPKPPPPKPPF",
        ".PPPLPPPLPP.",
        "..PPPKKPPP..",
        "..PPPPPPPP..",
        ".PPPLLLLPPP.",
        "..PP....PP..",
        "............"
    )
    private val axolotlWalk2 = arrayOf(
        "............",
        "FF.PPPPPP.FF",
        "FFPPPPPPPPFF",
        ".PPKPPPPKPP.",
        ".PPPLPPPLPP.",
        "..PPPKKPPP..",
        "..PPPPPPPP..",
        ".PPPLLLLPPP.",
        "...PP..PP...",
        "............"
    )
    private val axolotlSleep = arrayOf(
        "............",
        "............",
        "............",
        "FF.PPPPPP.FF",
        ".FPPPPPPPPF.",
        ".PPDDPPDDPP.",
        "..PPPLLLPP..",
        ".PPPLLLLPPP.",
        "............",
        "............"
    )

    private val foxWalk1 = arrayOf(
        ".DD......DD.",
        ".DOO....OOD.",
        ".OOOOOOOOOO.",
        ".OOKOOOOOOK.",
        ".OWWOOOOOWW.",
        "..WWWKWWWW..",
        "..OOOOOOOO..",
        ".OOOWWWWOOW.",
        "..DD....DD..",
        "............"
    )
    private val foxWalk2 = arrayOf(
        ".DD......DD.",
        ".DOO....OOD.",
        ".OOOOOOOOOO.",
        ".OOKOOOOOOK.",
        ".OWWOOOOOWW.",
        "..WWWKWWWW..",
        "..OOOOOOOO..",
        ".OOOWWWWOOW.",
        "...DD..DD...",
        "............"
    )
    private val foxSleep = arrayOf(
        "............",
        "............",
        "............",
        ".DD......DD.",
        ".DOO....OOD.",
        ".OOOOOOOOOO.",
        ".OODDOODDOO.",
        ".WWOOOOOOWW.",
        "............",
        "............"
    )

    internal fun paletteForSpecies(species: PetSpecies): Map<Char, Color> = paletteFor(species)

    private fun paletteFor(species: PetSpecies): Map<Char, Color> = when (species) {
        PetSpecies.MOCHI_CAT -> mapOf(
            'O' to Color(0xFFF6AD55),
            'D' to Color(0xFFDD6B20),
            'P' to Color(0xFFFBB6CE),
            'W' to Color(0xFFFFF5EB),
            'K' to Color(0xFF111827)
        )
        PetSpecies.YUZU_SHIBA -> mapOf(
            'O' to Color(0xFFED8936),
            'D' to Color(0xFF9C4221),
            'W' to Color(0xFFFFFDF7),
            'K' to Color(0xFF111827),
            'P' to Color(0xFFFC8181)
        )
        PetSpecies.PIP_AXOLOTL -> mapOf(
            'F' to Color(0xFFD53F8C),
            'P' to Color(0xFFFBB6CE),
            'L' to Color(0xFFFED7E2),
            'D' to Color(0xFFB83280),
            'K' to Color(0xFF1A202C)
        )
        PetSpecies.KITSUNE_FOX -> mapOf(
            'O' to Color(0xFFEA580C),
            'D' to Color(0xFF9A3412),
            'W' to Color(0xFFFFFBEB),
            'K' to Color(0xFF111827)
        )
        PetSpecies.BAMBOO_PANDA,
        PetSpecies.CLOUD_BUNNY,
        PetSpecies.PEBBLE_PENGUIN,
        PetSpecies.SPROUT_FROG,
        PetSpecies.RUSTY_RED_PANDA -> requireNotNull(PetSpritePackA.paletteFor(species.id)) {
            "Missing Pack A palette for ${species.id}"
        }
        PetSpecies.STAR_CORGI,
        PetSpecies.BUBBLE_OTTER,
        PetSpecies.EMBER_DRAGON,
        PetSpecies.LUNA_OWL,
        PetSpecies.COSMO_ALIEN -> requireNotNull(PetSpritePackB.paletteFor(species.id)) {
            "Missing Pack B palette for ${species.id}"
        }
        else -> LocalPetPackLoader.pack?.paletteFor(species.id) ?: mapOf(
            'O' to Color(0xFFF6AD55),
            'K' to Color(0xFF111827)
        )
    }

    fun gridFor(species: PetSpecies, walkStep: Int, sleeping: Boolean): Array<String> = when (species) {
        PetSpecies.MOCHI_CAT -> when {
            sleeping -> catSleep
            walkStep % 2 == 0 -> catWalk1
            else -> catWalk2
        }
        PetSpecies.YUZU_SHIBA -> when {
            sleeping -> shibaSleep
            walkStep % 2 == 0 -> shibaWalk1
            else -> shibaWalk2
        }
        PetSpecies.PIP_AXOLOTL -> when {
            sleeping -> axolotlSleep
            walkStep % 2 == 0 -> axolotlWalk1
            else -> axolotlWalk2
        }
        PetSpecies.KITSUNE_FOX -> when {
            sleeping -> foxSleep
            walkStep % 2 == 0 -> foxWalk1
            else -> foxWalk2
        }
        PetSpecies.BAMBOO_PANDA,
        PetSpecies.CLOUD_BUNNY,
        PetSpecies.PEBBLE_PENGUIN,
        PetSpecies.SPROUT_FROG,
        PetSpecies.RUSTY_RED_PANDA -> requireNotNull(PetSpritePackA.gridFor(species.id, walkStep, sleeping)) {
            "Missing Pack A grid for ${species.id}"
        }
        PetSpecies.STAR_CORGI,
        PetSpecies.BUBBLE_OTTER,
        PetSpecies.EMBER_DRAGON,
        PetSpecies.LUNA_OWL,
        PetSpecies.COSMO_ALIEN -> requireNotNull(PetSpritePackB.gridFor(species.id, walkStep, sleeping)) {
            "Missing Pack B grid for ${species.id}"
        }
        else -> LocalPetPackLoader.pack?.gridFor(species.id, walkStep, sleeping) ?: catWalk1
    }

    fun DrawScope.drawPixelPet(
        species: PetSpecies,
        accessory: PetAccessory,
        centerX: Float,
        bottomY: Float,
        pixelSize: Float,
        walkStep: Int = 0,
        sleeping: Boolean = false,
        blinking: Boolean = false,
        flipX: Boolean = false,
        alpha: Float = 1f,
        visualStyle: PetVisualStyle = PetVisualStyle.PIXEL
    ) {
        val originY = bottomY - 10f * pixelSize
        val drewSmooth = if (visualStyle == PetVisualStyle.REAL) {
            with(SmoothPetRenderer) {
                drawSmoothPet(
                    species = species,
                    centerX = centerX,
                    bottomY = bottomY,
                    unit = pixelSize,
                    walkStep = walkStep,
                    sleeping = sleeping,
                    blinking = blinking,
                    flipX = flipX,
                    alpha = alpha
                )
            }
        } else {
            false
        }

        if (!drewSmooth) {
            val grid = gridFor(species, walkStep, sleeping)
            val palette = paletteFor(species)
            val rows = grid.size
            val cols = grid[0].length
            val spriteW = cols * pixelSize
            val spriteH = rows * pixelSize
            val originX = centerX - spriteW / 2f
            val gridOriginY = bottomY - spriteH
            val bodyFallback = PetSpritePackA.bodyColorFor(species.id)
                ?: PetSpritePackB.bodyColorFor(species.id)
                ?: LocalPetPackLoader.pack?.bodyColorFor(species.id)
                ?: palette['O']
                ?: palette['P']
                ?: Color.White

            for (r in 0 until rows) {
                val rowStr = grid[r]
                for (c in 0 until cols) {
                    val ch = rowStr[c]
                    if (ch == '.') continue
                    val drawCol = if (flipX) (cols - 1 - c) else c
                    val color = if (blinking && !sleeping && ch == 'K' && r <= 4) {
                        bodyFallback
                    } else {
                        palette[ch] ?: Color.White
                    }
                    drawRect(
                        color = color.copy(alpha = color.alpha * alpha),
                        topLeft = Offset(
                            x = floor(originX + drawCol * pixelSize),
                            y = floor(gridOriginY + r * pixelSize)
                        ),
                        size = Size(pixelSize + 0.5f, pixelSize + 0.5f)
                    )
                }
            }
        }

        // Draw dynamic pixel accessory flush on top of head
        val headTopY = when {
            drewSmooth -> originY + smoothHeadTopOffsetUnits(species.id, sleeping) * pixelSize
            sleeping -> originY + 3f * pixelSize
            else -> originY
        }
        drawAccessory(
            accessory = accessory,
            centerX = centerX,
            headTopY = headTopY,
            pixelSize = pixelSize,
            sleeping = sleeping,
            alpha = alpha
        )
    }

    private fun smoothHeadTopOffsetUnits(speciesId: String, sleeping: Boolean): Float {
        LocalPetPackLoader.pack?.smoothHeadTopOffsetUnits(speciesId, sleeping)?.let { return it }
        return when (speciesId) {
            PetSpecies.SPROUT_FROG.id -> if (sleeping) 4.4f else 1.8f
            else -> if (sleeping) 4.0f else 1.4f
        }
    }

    private fun DrawScope.drawAccessory(
        accessory: PetAccessory,
        centerX: Float,
        headTopY: Float,
        pixelSize: Float,
        sleeping: Boolean,
        alpha: Float
    ) {
        val p = pixelSize
        when (accessory) {
            PetAccessory.NONE -> Unit
            PetAccessory.TINY_CROWN -> {
                val gold = Color(0xFFFACC15).copy(alpha = alpha)
                val gem = Color(0xFFEF4444).copy(alpha = alpha)
                val bx = centerX - 3f * p
                val by = headTopY - 2f * p
                // Base bar
                drawRect(gold, Offset(bx, by + p), Size(6f * p, p + 0.5f))
                // 3 crown prongs
                drawRect(gold, Offset(bx, by), Size(p + 0.5f, p + 0.5f))
                drawRect(gold, Offset(bx + 2.5f * p, by - 0.5f * p), Size(p + 0.5f, 1.5f * p + 0.5f))
                drawRect(gold, Offset(bx + 5f * p, by), Size(p + 0.5f, p + 0.5f))
                // Center ruby
                drawRect(gem, Offset(bx + 2.5f * p, by + p), Size(p + 0.5f, p + 0.5f))
            }
            PetAccessory.COZY_BEANIE -> {
                val red = Color(0xFFEF4444).copy(alpha = alpha)
                val brim = Color(0xFFFCA5A5).copy(alpha = alpha)
                val pom = Color(0xFFFFFFFF).copy(alpha = alpha)
                val bx = centerX - 4f * p
                val by = headTopY - 2f * p
                drawRect(red, Offset(bx + p, by), Size(6f * p, 2f * p))
                drawRect(brim, Offset(bx, by + 1.5f * p), Size(8f * p, p + 0.5f))
                drawRect(pom, Offset(centerX - p, by - p), Size(2f * p, p + 0.5f))
            }
            PetAccessory.COOL_SHADES -> {
                if (!sleeping) {
                    val frame = Color(0xFF0F172A).copy(alpha = alpha)
                    val shine = Color(0xFF38BDF8).copy(alpha = alpha)
                    val ey = headTopY + 3.4f * p
                    // Left & right lens
                    drawRect(frame, Offset(centerX - 4.2f * p, ey), Size(3.4f * p, 2f * p))
                    drawRect(frame, Offset(centerX + 0.8f * p, ey), Size(3.4f * p, 2f * p))
                    // Bridge
                    drawRect(frame, Offset(centerX - 0.8f * p, ey + 0.4f * p), Size(1.6f * p, 0.8f * p))
                    // Specular pixel gleam
                    drawRect(shine, Offset(centerX - 3.6f * p, ey + 0.4f * p), Size(p, 0.7f * p))
                    drawRect(shine, Offset(centerX + 1.4f * p, ey + 0.4f * p), Size(p, 0.7f * p))
                }
            }
            PetAccessory.AURORA_HALO -> {
                val haloColor = Color(0xFFC4B5FD).copy(alpha = 0.92f * alpha)
                val glowColor = Color(0xFF67E8F9).copy(alpha = 0.45f * alpha)
                val rx = 4.2f * p
                val ry = 1.1f * p
                val cy = headTopY - 2.2f * p
                drawOval(
                    color = glowColor,
                    topLeft = Offset(centerX - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = p * 1.4f)
                )
                drawOval(
                    color = haloColor,
                    topLeft = Offset(centerX - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = p * 0.65f)
                )
            }
            PetAccessory.WIZARD_HAT -> {
                val indigo = Color(0xFF4F46E5).copy(alpha = alpha)
                val brim = Color(0xFF3730A3).copy(alpha = alpha)
                val gold = Color(0xFFFACC15).copy(alpha = alpha)
                val by = headTopY - 0.8f * p
                drawRect(brim, Offset(centerX - 5.2f * p, by), Size(10.4f * p, 1.0f * p))
                drawRect(gold, Offset(centerX - 3.2f * p, by - 1.0f * p), Size(6.4f * p, 1.0f * p))
                drawRect(indigo, Offset(centerX - 2.6f * p, by - 2.4f * p), Size(5.2f * p, 1.4f * p))
                drawRect(indigo, Offset(centerX - 1.6f * p, by - 3.8f * p), Size(3.2f * p, 1.5f * p))
                drawRect(indigo, Offset(centerX - 0.6f * p, by - 4.9f * p), Size(1.6f * p, 1.2f * p))
                drawRect(gold, Offset(centerX - 0.4f * p, by - 2.5f * p), Size(1.0f * p, 1.0f * p))
            }
            PetAccessory.CHEF_HAT -> {
                val white = Color(0xFFF8FAFC).copy(alpha = alpha)
                val band = Color(0xFFCBD5E1).copy(alpha = alpha)
                val by = headTopY - 0.7f * p
                drawRect(band, Offset(centerX - 3.6f * p, by - 0.6f * p), Size(7.2f * p, 1.1f * p))
                drawRect(white, Offset(centerX - 4.2f * p, by - 2.3f * p), Size(8.4f * p, 1.8f * p))
                drawRect(white, Offset(centerX - 4.5f * p, by - 3.5f * p), Size(2.6f * p, 1.4f * p))
                drawRect(white, Offset(centerX - 1.5f * p, by - 4.1f * p), Size(3.0f * p, 2.0f * p))
                drawRect(white, Offset(centerX + 1.9f * p, by - 3.5f * p), Size(2.6f * p, 1.4f * p))
            }
            PetAccessory.PARTY_HAT -> {
                val pink = Color(0xFFEC4899).copy(alpha = alpha)
                val stripe = Color(0xFFFACC15).copy(alpha = alpha)
                val pom = Color(0xFFFFFFFF).copy(alpha = alpha)
                val by = headTopY - 0.6f * p
                drawRect(pink, Offset(centerX - 2.8f * p, by - 1.1f * p), Size(5.6f * p, 1.2f * p))
                drawRect(stripe, Offset(centerX - 2.0f * p, by - 2.1f * p), Size(4.0f * p, 1.0f * p))
                drawRect(pink, Offset(centerX - 1.2f * p, by - 3.3f * p), Size(2.4f * p, 1.3f * p))
                drawRect(pom, Offset(centerX - 0.8f * p, by - 4.4f * p), Size(1.6f * p, 1.2f * p))
            }
            PetAccessory.FLOWER_CROWN -> {
                val leaf = Color(0xFF22C55E).copy(alpha = alpha)
                val blossom1 = Color(0xFFF472B6).copy(alpha = alpha)
                val blossom2 = Color(0xFFFDE047).copy(alpha = alpha)
                val blossom3 = Color(0xFF38BDF8).copy(alpha = alpha)
                val by = headTopY - 0.9f * p
                drawRect(leaf, Offset(centerX - 4.4f * p, by), Size(8.8f * p, 1.1f * p))
                drawRect(blossom1, Offset(centerX - 3.8f * p, by - 0.9f * p), Size(1.8f * p, 1.6f * p))
                drawRect(blossom2, Offset(centerX - 0.9f * p, by - 1.1f * p), Size(1.8f * p, 1.7f * p))
                drawRect(blossom3, Offset(centerX + 2.0f * p, by - 0.9f * p), Size(1.8f * p, 1.6f * p))
            }
            PetAccessory.BOW_TIE -> {
                if (!sleeping) {
                    val crimson = Color(0xFFEF4444).copy(alpha = alpha)
                    val knot = Color(0xFFFCA5A5).copy(alpha = alpha)
                    val ny = headTopY + 7.2f * p
                    drawRect(crimson, Offset(centerX - 3.0f * p, ny - 0.8f * p), Size(2.2f * p, 1.8f * p))
                    drawRect(crimson, Offset(centerX + 0.8f * p, ny - 0.8f * p), Size(2.2f * p, 1.8f * p))
                    drawRect(knot, Offset(centerX - 0.8f * p, ny - 0.4f * p), Size(1.6f * p, 1.2f * p))
                }
            }
            PetAccessory.HEADPHONES -> {
                drawPixelHeadphones(
                    centerX = centerX,
                    petTopY = headTopY,
                    pixelSize = p,
                    accentColor = Color(0xFF38BDF8),
                    alpha = alpha
                )
            }
            PetAccessory.PIRATE_PATCH -> {
                if (!sleeping) {
                    val strap = Color(0xFF1E293B).copy(alpha = alpha)
                    val patch = Color(0xFF020617).copy(alpha = alpha)
                    val ey = headTopY + 3.2f * p
                    drawRect(strap, Offset(centerX - 4.4f * p, ey - 0.4f * p), Size(8.8f * p, 0.7f * p))
                    drawRect(patch, Offset(centerX - 3.6f * p, ey), Size(2.6f * p, 2.1f * p))
                }
            }
            PetAccessory.COZY_SCARF -> {
                val red = Color(0xFFEF4444).copy(alpha = alpha)
                val gold = Color(0xFFFBBF24).copy(alpha = alpha)
                val ny = headTopY + (if (sleeping) 4.2f else 6.8f) * p
                drawRect(red, Offset(centerX - 4.0f * p, ny), Size(8.0f * p, 1.4f * p))
                drawRect(gold, Offset(centerX - 2.4f * p, ny), Size(1.4f * p, 1.4f * p))
                drawRect(gold, Offset(centerX + 1.0f * p, ny), Size(1.4f * p, 1.4f * p))
                if (!sleeping) {
                    drawRect(red, Offset(centerX + 1.8f * p, ny + 1.2f * p), Size(1.8f * p, 2.2f * p))
                    drawRect(gold, Offset(centerX + 1.8f * p, ny + 2.5f * p), Size(1.8f * p, 0.7f * p))
                }
            }
        }
    }

    /**
     * Draws a crisp pixel mini-bicycle underneath the pet with spinning spokes.
     */
    fun DrawScope.drawPixelBike(
        centerX: Float,
        groundY: Float,
        pixelSize: Float,
        tick: Int,
        flipX: Boolean,
        alpha: Float
    ) {
        val p = pixelSize
        val dir = if (flipX) -1f else 1f
        val wheelR = 2.1f * p
        val rearX = centerX - 4.0f * p * dir
        val frontX = centerX + 4.0f * p * dir
        val wheelY = groundY - wheelR

        val tireColor = Color(0xFF94A3B8).copy(alpha = alpha)
        val spokeColor = Color(0xFFE2E8F0).copy(alpha = 0.85f * alpha)
        val frameColor = Color(0xFF38BDF8).copy(alpha = alpha)
        val handleColor = Color(0xFFF8FAFC).copy(alpha = alpha)

        // Two pixel-style tires + rotating cross spokes
        listOf(rearX, frontX).forEach { wx ->
            drawCircle(
                color = tireColor,
                radius = wheelR,
                center = Offset(wx, wheelY),
                style = Stroke(width = p * 0.9f)
            )
            val ang = (tick * 0.65f) * dir
            val dx = cos(ang) * (wheelR * 0.7f)
            val dy = sin(ang) * (wheelR * 0.7f)
            drawLine(
                color = spokeColor,
                start = Offset(wx - dx, wheelY - dy),
                end = Offset(wx + dx, wheelY + dy),
                strokeWidth = p * 0.55f
            )
        }

        // Frame crossbar & fork
        drawLine(
            color = frameColor,
            start = Offset(rearX, wheelY),
            end = Offset(centerX, wheelY - 2.2f * p),
            strokeWidth = p * 0.85f
        )
        drawLine(
            color = frameColor,
            start = Offset(centerX, wheelY - 2.2f * p),
            end = Offset(frontX, wheelY),
            strokeWidth = p * 0.85f
        )
        // Handlebars sticking up in front
        val barTopX = frontX - 0.8f * p * dir
        val barTopY = wheelY - 4.2f * p
        drawLine(
            color = handleColor,
            start = Offset(frontX, wheelY),
            end = Offset(barTopX, barTopY),
            strokeWidth = p * 0.75f
        )
        drawRect(
            color = handleColor,
            topLeft = Offset(barTopX - 0.6f * p, barTopY - 0.4f * p),
            size = Size(1.6f * p, 0.8f * p)
        )
    }

    /**
     * Draws a crisp pixel unicycle underneath the pet with a spinning single wheel & seat post.
     */
    fun DrawScope.drawPixelUnicycle(
        centerX: Float,
        groundY: Float,
        pixelSize: Float,
        tick: Int,
        flipX: Boolean,
        alpha: Float
    ) {
        val p = pixelSize
        val dir = if (flipX) -1f else 1f
        val wheelR = 2.3f * p
        val wheelY = groundY - wheelR
        val tireColor = Color(0xFFF472B6).copy(alpha = alpha)
        val hubColor = Color(0xFFFDE047).copy(alpha = alpha)
        val postColor = Color(0xFFE2E8F0).copy(alpha = alpha)

        drawCircle(
            color = tireColor,
            radius = wheelR,
            center = Offset(centerX, wheelY),
            style = Stroke(width = p * 0.9f)
        )
        val ang = (tick * 0.75f) * dir
        val dx = cos(ang) * (wheelR * 0.75f)
        val dy = sin(ang) * (wheelR * 0.75f)
        drawLine(
            color = hubColor,
            start = Offset(centerX - dx, wheelY - dy),
            end = Offset(centerX + dx, wheelY + dy),
            strokeWidth = p * 0.6f
        )
        // Vertical post up to seat
        drawLine(
            color = postColor,
            start = Offset(centerX, wheelY),
            end = Offset(centerX, wheelY - 3.0f * p),
            strokeWidth = p * 0.85f
        )
        drawRect(
            color = tireColor,
            topLeft = Offset(centerX - 1.5f * p, wheelY - 3.4f * p),
            size = Size(3f * p, 0.9f * p)
        )
    }

    /**
     * Draws 3 colorful juggling balls looping in a compact, high-visibility cascade arc
     * cleanly above the pet's head without clipping the pill edge or camera cutout.
     */
    fun DrawScope.drawPixelJugglingBalls(
        centerX: Float,
        petTopY: Float,
        pixelSize: Float,
        tick: Int,
        alpha: Float
    ) {
        val p = pixelSize
        val colors = listOf(
            Color(0xFFFB7185), // coral
            Color(0xFFFACC15), // gold
            Color(0xFF38BDF8)  // cyan
        )
        val rx = 4.2f * p
        val ry = 3.8f * p
        val arcBaseY = (petTopY + 0.8f * p).coerceAtLeast(3.8f * p)
        colors.forEachIndexed { i, color ->
            val phase = tick * 0.36f + (i * (2f * PI.toFloat() / 3f))
            val bx = (centerX + cos(phase) * rx).coerceIn(2f * p, (size.width - 2f * p).coerceAtLeast(2f * p))
            val by = (arcBaseY - kotlin.math.abs(sin(phase)) * ry).coerceAtLeast(1.8f * p)
            drawRect(
                color = color.copy(alpha = alpha),
                topLeft = Offset(floor(bx - p * 0.9f), floor(by - p * 0.9f)),
                size = Size(p * 1.8f, p * 1.8f)
            )
        }
    }

    /**
     * Draws a cute pixel food bowl / snack + flying crumb pixels right in front of the pet.
     */
    fun DrawScope.drawPixelSnackEating(
        centerX: Float,
        groundY: Float,
        pixelSize: Float,
        tick: Int,
        flipX: Boolean,
        alpha: Float
    ) {
        val p = pixelSize
        val dir = if (flipX) -1f else 1f
        val bowlX = (centerX + 5.6f * p * dir).coerceIn(3f * p, (size.width - 3f * p).coerceAtLeast(3f * p))
        val bowlColor = Color(0xFFFB7185).copy(alpha = alpha)
        val foodColor = Color(0xFFFBBF24).copy(alpha = alpha)
        val crumbColor = Color(0xFFFDE68A).copy(alpha = 0.9f * alpha)

        // Tiny food bowl
        drawRect(
            color = bowlColor,
            topLeft = Offset(floor(bowlX - 2f * p), floor(groundY - 1.8f * p)),
            size = Size(4f * p, 1.8f * p)
        )
        // Kibble / cookie mound shrinking & refilling subtly
        val moundH = if (tick % 8 < 5) 1.3f * p else 0.7f * p
        drawRect(
            color = foodColor,
            topLeft = Offset(floor(bowlX - 1.4f * p), floor(groundY - 1.8f * p - moundH)),
            size = Size(2.8f * p, moundH)
        )
        // Flying pixel crumbs while chomping
        if (tick % 4 < 2) {
            val lift = (tick % 3) * 1.1f * p
            drawRect(
                color = crumbColor,
                topLeft = Offset(floor(bowlX - 0.5f * p * dir), floor(groundY - 4.2f * p - lift)),
                size = Size(p * 0.9f, p * 0.9f)
            )
            drawRect(
                color = crumbColor,
                topLeft = Offset(floor(bowlX + 1.2f * p * dir), floor(groundY - 3.6f * p - lift * 0.6f)),
                size = Size(p * 0.8f, p * 0.8f)
            )
        }
    }

    /**
     * Draws tiny rising pixel 'Z' sleep glyphs above a napping pet.
     */
    fun DrawScope.drawPixelSleepZzz(
        centerX: Float,
        petTopY: Float,
        pixelSize: Float,
        tick: Int,
        alpha: Float
    ) {
        val p = pixelSize
        val zColor = Color(0xFF94A3B8).copy(alpha = 0.85f * alpha)
        val step = (tick / 2) % 6
        val zx = centerX + 5.2f * p + (step * 0.35f * p)
        val zy = (petTopY + 1.2f * p - step * 0.7f * p).coerceAtLeast(1.5f * p)
        // Tiny 3x3 pixel 'Z'
        drawRect(zColor, Offset(floor(zx), floor(zy)), Size(2.2f * p, 0.65f * p))
        drawRect(zColor, Offset(floor(zx + 0.7f * p), floor(zy + 0.7f * p)), Size(0.8f * p, 0.7f * p))
        drawRect(zColor, Offset(floor(zx), floor(zy + 1.4f * p)), Size(2.2f * p, 0.65f * p))
    }

    /**
     * Draws crisp pixel DJ headphones over the pet's ears while vibing to playing media!
     */
    fun DrawScope.drawPixelHeadphones(
        centerX: Float,
        petTopY: Float,
        pixelSize: Float,
        accentColor: Color,
        alpha: Float
    ) {
        val p = pixelSize
        val bandColor = Color(0xFFE2E8F0).copy(alpha = 0.95f * alpha)
        val cupOuter = Color(0xFF1E293B).copy(alpha = alpha)
        val cupGlow = accentColor.copy(alpha = alpha)

        // Over-head headband arch
        drawRect(bandColor, Offset(floor(centerX - 4.8f * p), floor(petTopY - 0.8f * p)), Size(9.6f * p, 1.0f * p))
        drawRect(bandColor, Offset(floor(centerX - 5.4f * p), floor(petTopY)), Size(1.1f * p, 3.0f * p))
        drawRect(bandColor, Offset(floor(centerX + 4.3f * p), floor(petTopY)), Size(1.1f * p, 3.0f * p))

        // Left & right glowing earcups
        drawRect(cupOuter, Offset(floor(centerX - 6.3f * p), floor(petTopY + 2.2f * p)), Size(2.0f * p, 3.2f * p))
        drawRect(cupGlow, Offset(floor(centerX - 5.9f * p), floor(petTopY + 2.7f * p)), Size(1.2f * p, 2.2f * p))

        drawRect(cupOuter, Offset(floor(centerX + 4.3f * p), floor(petTopY + 2.2f * p)), Size(2.0f * p, 3.2f * p))
        drawRect(cupGlow, Offset(floor(centerX + 4.7f * p), floor(petTopY + 2.7f * p)), Size(1.2f * p, 2.2f * p))
    }

    /**
     * Draws bold, high-contrast pulsing sound-wave arcs & crisp music notes radiating
     * from the pet toward the spinning album-art vinyl!
     */
    fun DrawScope.drawPixelMusicNotes(
        centerX: Float,
        petTopY: Float,
        pixelSize: Float,
        tick: Int,
        accentColor: Color,
        alpha: Float
    ) {
        val p = pixelSize
        val pulsePhase = tick % 6

        // 1. Two pulsing curved sound-wave arcs radiating LEFT toward the spinning vinyl
        val waveX = centerX - 6.5f * p
        val waveY = petTopY + 4.5f * p
        for (ring in 0..1) {
            val active = ((pulsePhase + ring * 3) % 6) < 4
            if (active) {
                val r = (2.4f + ring * 2.1f + (pulsePhase % 3) * 0.4f) * p
                val ringAlpha = (0.90f - ring * 0.30f) * alpha
                drawArc(
                    color = accentColor.copy(alpha = ringAlpha),
                    startAngle = 135f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(waveX - r, waveY - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = 1.05f * p)
                )
            }
        }

        // 2. Bold, crisp double-beamed music note bouncing above & left toward the vinyl
        val step = tick % 8
        val nx = (centerX - (6.8f + step * 0.4f) * p).coerceAtLeast(1.2f * p)
        val ny = (petTopY - 0.6f * p - (step % 4) * 0.55f * p).coerceAtLeast(1.0f * p)
        val noteColor = Color.White.copy(alpha = (0.95f - step * 0.06f).coerceIn(0.45f, 1f) * alpha)
        val glowColor = accentColor.copy(alpha = 0.9f * alpha)

        // Bright beam top bar
        drawRect(glowColor, Offset(floor(nx + 0.8f * p), floor(ny)), Size(3.2f * p, 0.95f * p))
        // Two stems
        drawRect(noteColor, Offset(floor(nx + 0.8f * p), floor(ny + 0.8f * p)), Size(0.8f * p, 2.5f * p))
        drawRect(noteColor, Offset(floor(nx + 3.2f * p), floor(ny + 0.8f * p)), Size(0.8f * p, 2.5f * p))
        // Two chunky noteheads
        drawRect(glowColor, Offset(floor(nx), floor(ny + 2.6f * p)), Size(1.6f * p, 1.3f * p))
        drawRect(glowColor, Offset(floor(nx + 2.4f * p), floor(ny + 2.6f * p)), Size(1.6f * p, 1.3f * p))
    }

    /**
     * Draws a tiny golden surfboard under the pet (used when surfing the Liquid Charging wave!).
     */
    fun DrawScope.drawPixelSurfboard(
        centerX: Float,
        bottomY: Float,
        pixelSize: Float,
        alpha: Float
    ) {
        val p = pixelSize
        val boardColor = Color(0xFFFACC15).copy(alpha = alpha)
        val stripeColor = Color(0xFFFB7185).copy(alpha = alpha)
        drawRect(
            color = boardColor,
            topLeft = Offset(floor(centerX - 6.8f * p), floor(bottomY - 1.2f * p)),
            size = Size(13.6f * p, 1.8f * p)
        )
        drawRect(
            color = stripeColor,
            topLeft = Offset(floor(centerX - 4.0f * p), floor(bottomY - 0.6f * p)),
            size = Size(8.0f * p, 0.7f * p)
        )
    }
}

@Composable
fun PixelPetSpriteView(
    species: PetSpecies,
    accessory: PetAccessory,
    modifier: Modifier = Modifier,
    walkStep: Int = 0,
    sleeping: Boolean = false,
    blinking: Boolean = false,
    flipX: Boolean = false,
    alpha: Float = 1f,
    visualStyle: PetVisualStyle = PetVisualStyle.PIXEL
) {
    Canvas(modifier = modifier) {
        val px = minOf(size.width / 13f, size.height / 13f).coerceAtLeast(1.5f)
        with(PixelPetSprites) {
            drawPixelPet(
                species = species,
                accessory = accessory,
                centerX = size.width / 2f,
                bottomY = size.height - px * 0.5f,
                pixelSize = px,
                walkStep = walkStep,
                sleeping = sleeping,
                blinking = blinking,
                flipX = flipX,
                alpha = alpha,
                visualStyle = visualStyle
            )
        }
    }
}
