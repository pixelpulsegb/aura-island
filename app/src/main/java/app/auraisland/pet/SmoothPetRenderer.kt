package app.auraisland.pet

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform

/**
 * Option B: Clean smooth illustrated vector renderer for all 14 built-in public pets,
 * strictly fitting the same 12u x 10u bounding box so accessories and vehicles align cleanly.
 */
object SmoothPetRenderer {

    fun DrawScope.drawSmoothPet(
        species: PetSpecies,
        centerX: Float,
        bottomY: Float,
        unit: Float,
        walkStep: Int,
        sleeping: Boolean,
        blinking: Boolean,
        flipX: Boolean,
        alpha: Float
    ): Boolean {
        val localHandled = when (species.id) {
            PetSpecies.MOCHI_CAT.id,
            PetSpecies.YUZU_SHIBA.id,
            PetSpecies.PIP_AXOLOTL.id,
            PetSpecies.KITSUNE_FOX.id,
            PetSpecies.BAMBOO_PANDA.id,
            PetSpecies.CLOUD_BUNNY.id,
            PetSpecies.PEBBLE_PENGUIN.id,
            PetSpecies.SPROUT_FROG.id,
            PetSpecies.RUSTY_RED_PANDA.id,
            PetSpecies.STAR_CORGI.id,
            PetSpecies.BUBBLE_OTTER.id,
            PetSpecies.EMBER_DRAGON.id,
            PetSpecies.LUNA_OWL.id,
            PetSpecies.COSMO_ALIEN.id -> true
            else -> false
        }
        if (!localHandled) {
            return LocalPetPackLoader.pack?.drawSmooth(
                drawScope = this,
                speciesId = species.id,
                centerX = centerX,
                bottomY = bottomY,
                unit = unit,
                walkStep = walkStep,
                sleeping = sleeping,
                blinking = blinking,
                flipX = flipX,
                alpha = alpha
            ) == true
        }

        val u = unit
        val originY = bottomY - 10f * u
        val headYOffset = if (sleeping) 2.6f * u else 0f
        val stride = if (!sleeping && walkStep % 2 == 1) 0.55f * u else 0f
        val squashX = when {
            sleeping -> 1.045f
            walkStep % 2 == 1 -> 0.955f
            else -> 1.015f
        }
        val squashY = 2f - squashX

        withTransform({
            scale(
                scaleX = if (flipX) -squashX else squashX,
                scaleY = squashY,
                pivot = Offset(centerX, bottomY)
            )
        }) {
            when (species.id) {
                PetSpecies.MOCHI_CAT.id -> drawMochiCat(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.YUZU_SHIBA.id -> drawYuzuShiba(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.PIP_AXOLOTL.id -> drawPipAxolotl(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.KITSUNE_FOX.id -> drawKitsuneFox(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.BAMBOO_PANDA.id -> drawBambooPanda(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.CLOUD_BUNNY.id -> drawCloudBunny(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.PEBBLE_PENGUIN.id -> drawPebblePenguin(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.SPROUT_FROG.id -> drawSproutFrog(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.RUSTY_RED_PANDA.id -> drawRedPanda(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.STAR_CORGI.id -> drawStarCorgi(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.BUBBLE_OTTER.id -> drawBubbleOtter(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.EMBER_DRAGON.id -> drawEmberDragon(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.LUNA_OWL.id -> drawLunaOwl(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
                PetSpecies.COSMO_ALIEN.id -> drawCosmoAlien(centerX, originY, bottomY, u, headYOffset, stride, sleeping, blinking, alpha)
            }
        }
        return true
    }

    private fun DrawScope.drawGlossyEyes(
        cx: Float,
        eyeY: Float,
        spread: Float,
        radius: Float,
        u: Float,
        sleeping: Boolean,
        blinking: Boolean,
        alpha: Float,
        irisColor: Color = Color(0xFF111827)
    ) {
        val leftX = cx - spread
        val rightX = cx + spread
        if (sleeping || blinking) {
            val lidStroke = Stroke(width = 0.55f * u, cap = StrokeCap.Round)
            val c = irisColor.copy(alpha = alpha)
            listOf(leftX, rightX).forEach { ex ->
                val p = Path().apply {
                    moveTo(ex - radius, eyeY)
                    quadraticTo(ex, eyeY + radius * 0.65f, ex + radius, eyeY)
                }
                drawPath(p, c, style = lidStroke)
            }
        } else {
            val eyeCol = irisColor.copy(alpha = alpha)
            val shine = Color.White.copy(alpha = 0.92f * alpha)
            listOf(leftX, rightX).forEach { ex ->
                drawCircle(eyeCol, radius, Offset(ex, eyeY))
                drawCircle(shine, radius * 0.36f, Offset(ex - radius * 0.32f, eyeY - radius * 0.32f))
            }
        }
    }

    private fun DrawScope.drawBlush(cx: Float, blushY: Float, spread: Float, u: Float, alpha: Float, color: Color = Color(0xFFF472B6)) {
        val c = color.copy(alpha = 0.48f * alpha)
        drawOval(c, Offset(cx - spread - 0.8f * u, blushY - 0.45f * u), Size(1.6f * u, 0.9f * u))
        drawOval(c, Offset(cx + spread - 0.8f * u, blushY - 0.45f * u), Size(1.6f * u, 0.9f * u))
    }

    private fun DrawScope.drawPointedEars(
        cx: Float,
        topY: Float,
        u: Float,
        outerColor: Color,
        innerColor: Color,
        alpha: Float,
        earSpread: Float = 2.6f,
        earHeight: Float = 2.7f
    ) {
        val outC = outerColor.copy(alpha = alpha)
        val inC = innerColor.copy(alpha = alpha)
        listOf(-1f, 1f).forEach { dir ->
            val bx = cx + dir * earSpread * u
            val outer = Path().apply {
                moveTo(bx - dir * 1.5f * u, topY + 2.5f * u)
                lineTo(bx + dir * 0.8f * u, topY)
                lineTo(bx + dir * 1.9f * u, topY + earHeight * u)
                close()
            }
            val inner = Path().apply {
                moveTo(bx - dir * 0.9f * u, topY + 2.2f * u)
                lineTo(bx + dir * 0.7f * u, topY + 0.7f * u)
                lineTo(bx + dir * 1.3f * u, topY + (earHeight - 0.3f) * u)
                close()
            }
            drawPath(outer, outC)
            drawPath(inner, inC)
        }
    }

    private fun DrawScope.drawPaws(cx: Float, bottomY: Float, u: Float, stride: Float, pawColor: Color, alpha: Float) {
        val c = pawColor.copy(alpha = alpha)
        drawOval(c, Offset(cx - 2.6f * u - stride * 0.5f, bottomY - 1.3f * u), Size(2.0f * u, 1.3f * u))
        drawOval(c, Offset(cx + 0.6f * u + stride * 0.5f, bottomY - 1.3f * u), Size(2.0f * u, 1.3f * u))
    }

    private fun DrawScope.drawPlushOutline(
        outlineColor: Color,
        topLeft: Offset,
        size: Size,
        u: Float,
        alpha: Float
    ) {
        drawOval(
            color = outlineColor.copy(alpha = alpha * 0.88f),
            topLeft = topLeft,
            size = size,
            style = Stroke(width = (0.36f * u).coerceAtLeast(1.1f), join = StrokeJoin.Round)
        )
    }

    private fun DrawScope.drawPlushHeadCrownHighlight(
        cx: Float,
        headTopY: Float,
        u: Float,
        alpha: Float
    ) {
        drawOval(
            color = Color.White.copy(alpha = 0.32f * alpha),
            topLeft = Offset(cx - 2.4f * u, headTopY + 1.8f * u),
            size = Size(3.6f * u, 1.15f * u)
        )
    }

    private fun DrawScope.drawMochiCat(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val furBrush = Brush.verticalGradient(
            listOf(Color(0xFFFBD38D).copy(alpha = alpha), Color(0xFFED8936).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        // Curled ginger tail
        val tailPath = Path().apply {
            moveTo(cx + 2.4f * u, bottomY - 1.4f * u)
            cubicTo(cx + 6.0f * u, bottomY - 1.8f * u, cx + 6.0f * u, bottomY - 5.2f * u, cx + 4.3f * u, bottomY - 5.0f * u)
        }
        drawPath(tailPath, Color(0xFFDD6B20).copy(alpha = alpha), style = Stroke(width = 1.2f * u, cap = StrokeCap.Round))

        if (!sleep) {
            drawOval(furBrush, Offset(cx - 3.6f * u, bottomY - 4.7f * u), Size(7.2f * u, 4.3f * u))
            drawPlushOutline(Color(0xFF9A3412), Offset(cx - 3.6f * u, bottomY - 4.7f * u), Size(7.2f * u, 4.3f * u), u, alpha)
            drawOval(Color(0xFFFFF5EB).copy(alpha = alpha), Offset(cx - 2.0f * u, bottomY - 4.0f * u), Size(4.0f * u, 3.1f * u))
            drawPaws(cx, bottomY, u, stride, Color(0xFFFFF5EB), alpha)
        } else {
            drawOval(furBrush, Offset(cx - 4.5f * u, bottomY - 3.6f * u), Size(9.0f * u, 3.6f * u))
            drawPlushOutline(Color(0xFF9A3412), Offset(cx - 4.5f * u, bottomY - 3.6f * u), Size(9.0f * u, 3.6f * u), u, alpha)
        }

        val headTop = topY + hy
        drawPointedEars(cx, headTop + 0.1f * u, u, Color(0xFFDD6B20), Color(0xFFFBB6CE), alpha)
        drawOval(furBrush, Offset(cx - 4.1f * u, headTop + 1.4f * u), Size(8.2f * u, 5.4f * u))
        drawPlushOutline(Color(0xFF9A3412), Offset(cx - 4.1f * u, headTop + 1.4f * u), Size(8.2f * u, 5.4f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        // Forehead tabby stripes
        val stripeC = Color(0xFFC05621).copy(alpha = 0.75f * alpha)
        drawLine(stripeC, Offset(cx, headTop + 1.6f * u), Offset(cx, headTop + 2.6f * u), strokeWidth = 0.5f * u, cap = StrokeCap.Round)
        drawLine(stripeC, Offset(cx - 1.1f * u, headTop + 1.8f * u), Offset(cx - 0.8f * u, headTop + 2.6f * u), strokeWidth = 0.45f * u, cap = StrokeCap.Round)
        drawLine(stripeC, Offset(cx + 1.1f * u, headTop + 1.8f * u), Offset(cx + 0.8f * u, headTop + 2.6f * u), strokeWidth = 0.45f * u, cap = StrokeCap.Round)

        // Cream muzzle, eyes, pink nose
        drawOval(Color(0xFFFFF5EB).copy(alpha = alpha), Offset(cx - 2.2f * u, headTop + 4.3f * u), Size(4.4f * u, 2.2f * u))
        drawBlush(cx, headTop + 4.8f * u, 2.7f * u, u, alpha)
        drawGlossyEyes(cx, headTop + 3.8f * u, 1.85f * u, 0.72f * u, u, sleep, blink, alpha)
        drawOval(Color(0xFFF472B6).copy(alpha = alpha), Offset(cx - 0.45f * u, headTop + 4.6f * u), Size(0.9f * u, 0.65f * u))
    }

    private fun DrawScope.drawYuzuShiba(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val furBrush = Brush.verticalGradient(
            listOf(Color(0xFFF6AD55).copy(alpha = alpha), Color(0xFFDD6B20).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        // Fluffy curled tail
        drawCircle(Color(0xFFED8936).copy(alpha = alpha), 1.7f * u, Offset(cx + 4.0f * u, bottomY - 3.6f * u))
        drawCircle(Color(0xFFFFFDF7).copy(alpha = alpha), 0.9f * u, Offset(cx + 3.8f * u, bottomY - 3.5f * u))

        if (!sleep) {
            drawOval(furBrush, Offset(cx - 3.6f * u, bottomY - 4.7f * u), Size(7.2f * u, 4.3f * u))
            drawPlushOutline(Color(0xFF7C2D12), Offset(cx - 3.6f * u, bottomY - 4.7f * u), Size(7.2f * u, 4.3f * u), u, alpha)
            drawOval(Color(0xFFFFFDF7).copy(alpha = alpha), Offset(cx - 2.2f * u, bottomY - 4.1f * u), Size(4.4f * u, 3.2f * u))
            drawPaws(cx, bottomY, u, stride, Color(0xFFFFFDF7), alpha)
        } else {
            drawOval(furBrush, Offset(cx - 4.4f * u, bottomY - 3.6f * u), Size(8.8f * u, 3.6f * u))
            drawPlushOutline(Color(0xFF7C2D12), Offset(cx - 4.4f * u, bottomY - 3.6f * u), Size(8.8f * u, 3.6f * u), u, alpha)
        }

        val headTop = topY + hy
        drawPointedEars(cx, headTop + 0.1f * u, u, Color(0xFF9C4221), Color(0xFFFED7AA), alpha)
        drawOval(furBrush, Offset(cx - 4.2f * u, headTop + 1.4f * u), Size(8.4f * u, 5.4f * u))
        drawPlushOutline(Color(0xFF7C2D12), Offset(cx - 4.2f * u, headTop + 1.4f * u), Size(8.4f * u, 5.4f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        // Cream Shiba cheeks & snout
        drawOval(Color(0xFFFFFDF7).copy(alpha = alpha), Offset(cx - 3.3f * u, headTop + 4.0f * u), Size(6.6f * u, 2.7f * u))
        // Cute Shiba brow dots
        drawCircle(Color(0xFFFFFDF7).copy(alpha = alpha), 0.48f * u, Offset(cx - 1.7f * u, headTop + 2.9f * u))
        drawCircle(Color(0xFFFFFDF7).copy(alpha = alpha), 0.48f * u, Offset(cx + 1.7f * u, headTop + 2.9f * u))

        drawGlossyEyes(cx, headTop + 3.8f * u, 1.85f * u, 0.72f * u, u, sleep, blink, alpha)
        drawOval(Color(0xFF111827).copy(alpha = alpha), Offset(cx - 0.55f * u, headTop + 4.4f * u), Size(1.1f * u, 0.75f * u))
        if (!sleep) {
            drawOval(Color(0xFFFC8181).copy(alpha = alpha), Offset(cx - 0.55f * u, headTop + 5.2f * u), Size(1.1f * u, 0.85f * u))
        }
    }

    /**
     * Plump, wide-headed smiling Axolotl (Pip):
     * Rounded upright body + 4 stubby paws + short tucked translucent paddle fin + 3 feathery magenta gill branches per side!
     */
    private fun DrawScope.drawPipAxolotl(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val skinBrush = Brush.radialGradient(
            colors = listOf(Color(0xFFFED7E2).copy(alpha = alpha), Color(0xFFFBB6CE).copy(alpha = alpha), Color(0xFFF472B6).copy(alpha = alpha)),
            center = Offset(cx - 1f * u, topY + hy + 3.2f * u),
            radius = 7.5f * u
        )
        val gillColor = Color(0xFFD53F8C).copy(alpha = alpha)
        val gillTip = Color(0xFFEC4899).copy(alpha = alpha)
        val headTop = topY + hy

        // Short tucked paddle tail gently peeking at bottom-right (keeps creature squat & cute, NOT worm-like!)
        val tailFin = Path().apply {
            moveTo(cx + 2.0f * u, bottomY - 2.4f * u)
            quadraticTo(cx + 5.6f * u, bottomY - 3.6f * u, cx + 5.3f * u, bottomY - 1.3f * u)
            quadraticTo(cx + 3.8f * u, bottomY - 0.4f * u, cx + 1.8f * u, bottomY - 0.9f * u)
            close()
        }
        drawPath(tailFin, Color(0xFFF9A8D4).copy(alpha = 0.85f * alpha))

        // Chubby upright oval body & cream belly + 4 stubby cute paws
        if (!sleep) {
            drawOval(skinBrush, Offset(cx - 3.2f * u, bottomY - 4.4f * u), Size(6.4f * u, 3.8f * u))
            drawPlushOutline(Color(0xFF9D174D), Offset(cx - 3.2f * u, bottomY - 4.4f * u), Size(6.4f * u, 3.8f * u), u, alpha)
            drawOval(Color(0xFFFDF2F8).copy(alpha = 0.9f * alpha), Offset(cx - 2.0f * u, bottomY - 3.8f * u), Size(4.0f * u, 2.7f * u))
            // Four tiny stubby axolotl paws (outer + inner)
            val pawCol = Color(0xFFFBB6CE).copy(alpha = alpha)
            drawOval(pawCol, Offset(cx - 3.6f * u - stride * 0.4f, bottomY - 1.3f * u), Size(1.6f * u, 1.1f * u))
            drawOval(pawCol, Offset(cx - 1.5f * u + stride * 0.4f, bottomY - 1.1f * u), Size(1.4f * u, 1.0f * u))
            drawOval(pawCol, Offset(cx + 0.1f * u - stride * 0.4f, bottomY - 1.1f * u), Size(1.4f * u, 1.0f * u))
            drawOval(pawCol, Offset(cx + 2.0f * u + stride * 0.4f, bottomY - 1.3f * u), Size(1.6f * u, 1.1f * u))
        } else {
            drawOval(skinBrush, Offset(cx - 4.1f * u, bottomY - 3.5f * u), Size(8.2f * u, 3.3f * u))
            drawPlushOutline(Color(0xFF9D174D), Offset(cx - 4.1f * u, bottomY - 3.5f * u), Size(8.2f * u, 3.3f * u), u, alpha)
        }

        // 3 distinct feathery gill stalks flaring cleanly on BOTH sides of the wide head
        val stalkStroke = Stroke(width = 0.85f * u, cap = StrokeCap.Round)
        val gillAngles = listOf(-0.9f, 0.1f, 1.1f)
        listOf(-1f, 1f).forEach { dir ->
            val rootX = cx + dir * 3.3f * u
            gillAngles.forEachIndexed { idx, yOff ->
                val rootY = headTop + (3.2f + idx * 0.65f) * u
                val tipX = cx + dir * (5.6f - idx * 0.15f) * u
                val tipY = rootY + yOff * u
                drawLine(gillColor, Offset(rootX, rootY), Offset(tipX, tipY), strokeWidth = 0.85f * u, cap = StrokeCap.Round)
                drawCircle(gillTip, 0.55f * u, Offset(tipX, tipY))
                drawCircle(gillColor, 0.35f * u, Offset((rootX + tipX) * 0.55f, (rootY + tipY) * 0.55f - 0.35f * u))
            }
        }

        // Wide rounded cheerful axolotl head + glossy eyes + rosy cheeks + wide sweet smile
        drawOval(skinBrush, Offset(cx - 4.1f * u, headTop + 1.4f * u), Size(8.2f * u, 5.1f * u))
        drawPlushOutline(Color(0xFF9D174D), Offset(cx - 4.1f * u, headTop + 1.4f * u), Size(8.2f * u, 5.1f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        drawBlush(cx, headTop + 4.7f * u, 2.7f * u, u, alpha, color = Color(0xFFEC4899))
        drawGlossyEyes(cx, headTop + 3.6f * u, 2.0f * u, 0.72f * u, u, sleep, blink, alpha, Color(0xFF1A202C))
        // Wide sweet smile curve
        val smile = Path().apply {
            moveTo(cx - 1.7f * u, headTop + 4.9f * u)
            quadraticTo(cx, headTop + 6.0f * u, cx + 1.7f * u, headTop + 4.9f * u)
        }
        drawPath(smile, Color(0xFF9D174D).copy(alpha = 0.85f * alpha), style = Stroke(width = 0.45f * u, cap = StrokeCap.Round))
    }

    private fun DrawScope.drawKitsuneFox(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val foxBrush = Brush.verticalGradient(
            listOf(Color(0xFFFB923C).copy(alpha = alpha), Color(0xFFEA580C).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        // Bushy white-tipped tail
        drawOval(Color(0xFFEA580C).copy(alpha = alpha), Offset(cx + 2.2f * u, bottomY - 4.4f * u), Size(3.6f * u, 2.5f * u))
        drawCircle(Color(0xFFFFFBEB).copy(alpha = alpha), 1.15f * u, Offset(cx + 5.1f * u, bottomY - 3.6f * u))

        if (!sleep) {
            drawOval(foxBrush, Offset(cx - 3.3f * u, bottomY - 4.5f * u), Size(6.6f * u, 4.1f * u))
            drawPlushOutline(Color(0xFF7C2D12), Offset(cx - 3.3f * u, bottomY - 4.5f * u), Size(6.6f * u, 4.1f * u), u, alpha)
            drawOval(Color(0xFFFFFBEB).copy(alpha = alpha), Offset(cx - 1.8f * u, bottomY - 4.0f * u), Size(3.6f * u, 3.0f * u))
            drawPaws(cx, bottomY, u, stride, Color(0xFF7C2D12), alpha)
        } else {
            drawOval(foxBrush, Offset(cx - 4.3f * u, bottomY - 3.5f * u), Size(8.6f * u, 3.5f * u))
            drawPlushOutline(Color(0xFF7C2D12), Offset(cx - 4.3f * u, bottomY - 3.5f * u), Size(8.6f * u, 3.5f * u), u, alpha)
        }

        val headTop = topY + hy
        drawPointedEars(cx, headTop, u, Color(0xFF9A3412), Color(0xFFFEF3C7), alpha, earSpread = 2.7f, earHeight = 2.9f)
        drawOval(foxBrush, Offset(cx - 4.0f * u, headTop + 1.5f * u), Size(8.0f * u, 5.2f * u))
        drawPlushOutline(Color(0xFF7C2D12), Offset(cx - 4.0f * u, headTop + 1.5f * u), Size(8.0f * u, 5.2f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        drawOval(Color(0xFFFFFBEB).copy(alpha = alpha), Offset(cx - 3.1f * u, headTop + 4.1f * u), Size(6.2f * u, 2.5f * u))
        drawGlossyEyes(cx, headTop + 3.8f * u, 1.8f * u, 0.70f * u, u, sleep, blink, alpha)
        drawCircle(Color(0xFF111827).copy(alpha = alpha), 0.55f * u, Offset(cx, headTop + 4.8f * u))
    }

    private fun DrawScope.drawBambooPanda(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val white = Color(0xFFF8FAFC).copy(alpha = alpha)
        val dark = Color(0xFF1E293B).copy(alpha = alpha)
        val headTop = topY + hy

        if (!sleep) {
            drawOval(white, Offset(cx - 3.7f * u, bottomY - 4.6f * u), Size(7.4f * u, 4.2f * u))
            drawPlushOutline(Color(0xFF1E293B), Offset(cx - 3.7f * u, bottomY - 4.6f * u), Size(7.4f * u, 4.2f * u), u, alpha)
            drawRoundRect(dark, Offset(cx - 3.6f * u, bottomY - 4.2f * u), Size(7.2f * u, 1.4f * u), CornerRadius(0.7f * u))
            drawPaws(cx, bottomY, u, stride, Color(0xFF1E293B), alpha)
        } else {
            drawOval(white, Offset(cx - 4.4f * u, bottomY - 3.6f * u), Size(8.8f * u, 3.6f * u))
            drawPlushOutline(Color(0xFF1E293B), Offset(cx - 4.4f * u, bottomY - 3.6f * u), Size(8.8f * u, 3.6f * u), u, alpha)
        }

        drawCircle(dark, 1.5f * u, Offset(cx - 3.2f * u, headTop + 1.6f * u))
        drawCircle(dark, 1.5f * u, Offset(cx + 3.2f * u, headTop + 1.6f * u))
        drawOval(white, Offset(cx - 4.2f * u, headTop + 1.4f * u), Size(8.4f * u, 5.4f * u))
        drawPlushOutline(Color(0xFF1E293B), Offset(cx - 4.2f * u, headTop + 1.4f * u), Size(8.4f * u, 5.4f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        // Eye patches
        drawOval(dark, Offset(cx - 3.0f * u, headTop + 2.8f * u), Size(2.3f * u, 2.1f * u))
        drawOval(dark, Offset(cx + 0.7f * u, headTop + 2.8f * u), Size(2.3f * u, 2.1f * u))
        drawGlossyEyes(cx, headTop + 3.8f * u, 1.85f * u, 0.58f * u, u, sleep, blink, alpha, irisColor = Color.White)
        drawOval(dark, Offset(cx - 0.6f * u, headTop + 4.8f * u), Size(1.2f * u, 0.75f * u))
    }

    private fun DrawScope.drawCloudBunny(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val creamBrush = Brush.verticalGradient(
            listOf(Color(0xFFFAF5FF).copy(alpha = alpha), Color(0xFFE9D5FF).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        val headTop = topY + hy
        // Cotton puff tail
        drawCircle(Color.White.copy(alpha = alpha), 1.15f * u, Offset(cx + 3.7f * u, bottomY - 2.2f * u))

        if (!sleep) {
            drawOval(creamBrush, Offset(cx - 3.4f * u, bottomY - 4.5f * u), Size(6.8f * u, 4.1f * u))
            drawPlushOutline(Color(0xFF6D28D9), Offset(cx - 3.4f * u, bottomY - 4.5f * u), Size(6.8f * u, 4.1f * u), u, alpha)
            drawPaws(cx, bottomY, u, stride, Color(0xFFF3E8FF), alpha)
        } else {
            drawOval(creamBrush, Offset(cx - 4.3f * u, bottomY - 3.5f * u), Size(8.6f * u, 3.5f * u))
            drawPlushOutline(Color(0xFF6D28D9), Offset(cx - 4.3f * u, bottomY - 3.5f * u), Size(8.6f * u, 3.5f * u), u, alpha)
        }

        // Cute upright bunny ears tucked inside top headroom
        drawOval(Color(0xFFDDD6FE).copy(alpha = alpha), Offset(cx - 3.1f * u, headTop), Size(2.1f * u, 3.3f * u))
        drawOval(Color(0xFFDDD6FE).copy(alpha = alpha), Offset(cx + 1.0f * u, headTop), Size(2.1f * u, 3.3f * u))
        drawOval(Color(0xFFFBCFE8).copy(alpha = alpha), Offset(cx - 2.6f * u, headTop + 0.5f * u), Size(1.1f * u, 2.2f * u))
        drawOval(Color(0xFFFBCFE8).copy(alpha = alpha), Offset(cx + 1.5f * u, headTop + 0.5f * u), Size(1.1f * u, 2.2f * u))

        drawOval(creamBrush, Offset(cx - 4.0f * u, headTop + 1.7f * u), Size(8.0f * u, 5.2f * u))
        drawPlushOutline(Color(0xFF6D28D9), Offset(cx - 4.0f * u, headTop + 1.7f * u), Size(8.0f * u, 5.2f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop + 0.3f * u, u, alpha)
        drawBlush(cx, headTop + 4.9f * u, 2.6f * u, u, alpha)
        drawGlossyEyes(cx, headTop + 3.9f * u, 1.75f * u, 0.70f * u, u, sleep, blink, alpha, Color(0xFF4C1D95))
        drawOval(Color(0xFFF472B6).copy(alpha = alpha), Offset(cx - 0.45f * u, headTop + 4.7f * u), Size(0.9f * u, 0.65f * u))
    }

    private fun DrawScope.drawPebblePenguin(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val navy = Brush.verticalGradient(
            listOf(Color(0xFF1E293B).copy(alpha = alpha), Color(0xFF0F172A).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        val white = Color(0xFFF8FAFC).copy(alpha = alpha)
        val headTop = topY + hy

        if (!sleep) {
            // Flippers
            drawOval(Color(0xFF0F172A).copy(alpha = alpha), Offset(cx - 4.6f * u, bottomY - 4.5f * u), Size(2.0f * u, 3.2f * u))
            drawOval(Color(0xFF0F172A).copy(alpha = alpha), Offset(cx + 2.6f * u, bottomY - 4.5f * u), Size(2.0f * u, 3.2f * u))
            drawPaws(cx, bottomY, u, stride, Color(0xFFFB923C), alpha)
            drawOval(navy, Offset(cx - 3.7f * u, bottomY - 6.8f * u), Size(7.4f * u, 6.2f * u))
            drawPlushOutline(Color(0xFF0284C7), Offset(cx - 3.7f * u, bottomY - 6.8f * u), Size(7.4f * u, 6.2f * u), u, alpha)
            drawOval(white, Offset(cx - 2.4f * u, bottomY - 5.4f * u), Size(4.8f * u, 4.4f * u))
        } else {
            drawOval(navy, Offset(cx - 4.4f * u, bottomY - 3.6f * u), Size(8.8f * u, 3.6f * u))
            drawPlushOutline(Color(0xFF0284C7), Offset(cx - 4.4f * u, bottomY - 3.6f * u), Size(8.8f * u, 3.6f * u), u, alpha)
        }
        // Head & gold emperor neck glow
        drawOval(navy, Offset(cx - 3.6f * u, headTop + 1.1f * u), Size(7.2f * u, 5.2f * u))
        drawPlushOutline(Color(0xFF0284C7), Offset(cx - 3.6f * u, headTop + 1.1f * u), Size(7.2f * u, 5.2f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop - 0.2f * u, u, alpha)
        drawOval(Color(0xFFFDE047).copy(alpha = 0.85f * alpha), Offset(cx - 2.6f * u, headTop + 3.4f * u), Size(5.2f * u, 2.4f * u))
        drawOval(white, Offset(cx - 2.3f * u, headTop + 3.1f * u), Size(4.6f * u, 2.6f * u))
        drawGlossyEyes(cx, headTop + 3.3f * u, 1.55f * u, 0.65f * u, u, sleep, blink, alpha)
        // Orange penguin beak
        val beak = Path().apply {
            moveTo(cx - 0.9f * u, headTop + 4.1f * u)
            lineTo(cx + 0.9f * u, headTop + 4.1f * u)
            lineTo(cx, headTop + 5.3f * u)
            close()
        }
        drawPath(beak, Color(0xFFFB923C).copy(alpha = alpha))
    }

    private fun DrawScope.drawSproutFrog(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val greenBrush = Brush.verticalGradient(
            listOf(Color(0xFF86EFAC).copy(alpha = alpha), Color(0xFF22C55E).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        val headTop = topY + hy
        // Tiny green leaf sprout at center crown
        drawLine(Color(0xFF15803D).copy(alpha = alpha), Offset(cx, headTop + 2.0f * u), Offset(cx, headTop + 0.4f * u), strokeWidth = 0.45f * u)
        drawOval(Color(0xFF4ADE80).copy(alpha = alpha), Offset(cx, headTop + 0.1f * u), Size(1.9f * u, 1.0f * u))

        if (!sleep) {
            drawPaws(cx, bottomY, u, stride, Color(0xFF22C55E), alpha)
            drawOval(greenBrush, Offset(cx - 4.0f * u, bottomY - 4.7f * u), Size(8.0f * u, 4.3f * u))
            drawPlushOutline(Color(0xFF14532D), Offset(cx - 4.0f * u, bottomY - 4.7f * u), Size(8.0f * u, 4.3f * u), u, alpha)
            drawOval(Color(0xFFDCFCE7).copy(alpha = alpha), Offset(cx - 2.6f * u, bottomY - 3.9f * u), Size(5.2f * u, 3.0f * u))
        } else {
            drawOval(greenBrush, Offset(cx - 4.4f * u, bottomY - 3.6f * u), Size(8.8f * u, 3.6f * u))
            drawPlushOutline(Color(0xFF14532D), Offset(cx - 4.4f * u, bottomY - 3.6f * u), Size(8.8f * u, 3.6f * u), u, alpha)
        }

        // Wide frog face + raised eye domes
        drawOval(greenBrush, Offset(cx - 4.3f * u, headTop + 2.0f * u), Size(8.6f * u, 4.7f * u))
        drawPlushOutline(Color(0xFF14532D), Offset(cx - 4.3f * u, headTop + 2.0f * u), Size(8.6f * u, 4.7f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop + 0.5f * u, u, alpha)
        drawCircle(Color(0xFF86EFAC).copy(alpha = alpha), 1.45f * u, Offset(cx - 2.1f * u, headTop + 2.4f * u))
        drawCircle(Color(0xFF86EFAC).copy(alpha = alpha), 1.45f * u, Offset(cx + 2.1f * u, headTop + 2.4f * u))
        drawGlossyEyes(cx, headTop + 2.4f * u, 2.1f * u, 0.72f * u, u, sleep, blink, alpha)
        drawBlush(cx, headTop + 4.4f * u, 2.7f * u, u, alpha)
        val smile = Path().apply {
            moveTo(cx - 1.8f * u, headTop + 4.8f * u)
            quadraticTo(cx, headTop + 5.8f * u, cx + 1.8f * u, headTop + 4.8f * u)
        }
        drawPath(smile, Color(0xFF14532D).copy(alpha = alpha), style = Stroke(width = 0.45f * u, cap = StrokeCap.Round))
    }

    private fun DrawScope.drawRedPanda(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val rustBrush = Brush.verticalGradient(
            listOf(Color(0xFFEA580C).copy(alpha = alpha), Color(0xFFB91C1C).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        // Ringed fluffy tail
        drawOval(Color(0xFFEA580C).copy(alpha = alpha), Offset(cx + 2.2f * u, bottomY - 4.1f * u), Size(3.8f * u, 2.3f * u))
        drawOval(Color(0xFF7C2D12).copy(alpha = alpha), Offset(cx + 4.2f * u, bottomY - 4.0f * u), Size(1.3f * u, 2.1f * u))

        if (!sleep) {
            drawOval(rustBrush, Offset(cx - 3.5f * u, bottomY - 4.5f * u), Size(7.0f * u, 4.1f * u))
            drawPlushOutline(Color(0xFF7F1D1D), Offset(cx - 3.5f * u, bottomY - 4.5f * u), Size(7.0f * u, 4.1f * u), u, alpha)
            drawOval(Color(0xFF451A03).copy(alpha = alpha), Offset(cx - 2.3f * u, bottomY - 3.6f * u), Size(4.6f * u, 2.8f * u))
            drawPaws(cx, bottomY, u, stride, Color(0xFF451A03), alpha)
        } else {
            drawOval(rustBrush, Offset(cx - 4.4f * u, bottomY - 3.5f * u), Size(8.8f * u, 3.5f * u))
            drawPlushOutline(Color(0xFF7F1D1D), Offset(cx - 4.4f * u, bottomY - 3.5f * u), Size(8.8f * u, 3.5f * u), u, alpha)
        }

        val headTop = topY + hy
        drawPointedEars(cx, headTop + 0.1f * u, u, Color(0xFFFFFBEB), Color(0xFF7C2D12), alpha)
        drawOval(rustBrush, Offset(cx - 4.1f * u, headTop + 1.4f * u), Size(8.2f * u, 5.2f * u))
        drawPlushOutline(Color(0xFF7F1D1D), Offset(cx - 4.1f * u, headTop + 1.4f * u), Size(8.2f * u, 5.2f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        drawOval(Color(0xFFFFFBEB).copy(alpha = alpha), Offset(cx - 2.4f * u, headTop + 4.1f * u), Size(4.8f * u, 2.2f * u))
        drawCircle(Color(0xFFFFFBEB).copy(alpha = alpha), 0.5f * u, Offset(cx - 1.7f * u, headTop + 2.9f * u))
        drawCircle(Color(0xFFFFFBEB).copy(alpha = alpha), 0.5f * u, Offset(cx + 1.7f * u, headTop + 2.9f * u))
        drawGlossyEyes(cx, headTop + 3.8f * u, 1.85f * u, 0.70f * u, u, sleep, blink, alpha)
        drawCircle(Color(0xFF111827).copy(alpha = alpha), 0.5f * u, Offset(cx, headTop + 4.8f * u))
    }

    private fun DrawScope.drawStarCorgi(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val corgiBrush = Brush.verticalGradient(
            listOf(Color(0xFFFACC15).copy(alpha = alpha), Color(0xFFD97706).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        val white = Color(0xFFFFFDF7).copy(alpha = alpha)
        if (!sleep) {
            drawOval(corgiBrush, Offset(cx - 3.9f * u, bottomY - 4.5f * u), Size(7.8f * u, 4.1f * u))
            drawPlushOutline(Color(0xFF854D0E), Offset(cx - 3.9f * u, bottomY - 4.5f * u), Size(7.8f * u, 4.1f * u), u, alpha)
            drawOval(white, Offset(cx - 2.2f * u, bottomY - 4.0f * u), Size(4.4f * u, 3.2f * u))
            drawPaws(cx, bottomY, u, stride, Color(0xFFFFFDF7), alpha)
        } else {
            drawOval(corgiBrush, Offset(cx - 4.5f * u, bottomY - 3.5f * u), Size(9.0f * u, 3.5f * u))
            drawPlushOutline(Color(0xFF854D0E), Offset(cx - 4.5f * u, bottomY - 3.5f * u), Size(9.0f * u, 3.5f * u), u, alpha)
        }
        val headTop = topY + hy
        drawPointedEars(cx, headTop - 0.1f * u, u, Color(0xFFD97706), Color(0xFFFDE68A), alpha, earSpread = 2.8f, earHeight = 3.1f)
        drawOval(corgiBrush, Offset(cx - 4.0f * u, headTop + 1.5f * u), Size(8.0f * u, 5.2f * u))
        drawPlushOutline(Color(0xFF854D0E), Offset(cx - 4.0f * u, headTop + 1.5f * u), Size(8.0f * u, 5.2f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        drawOval(white, Offset(cx - 0.75f * u, headTop + 1.8f * u), Size(1.5f * u, 3.2f * u))
        drawOval(white, Offset(cx - 2.7f * u, headTop + 4.2f * u), Size(5.4f * u, 2.4f * u))
        drawGlossyEyes(cx, headTop + 3.8f * u, 1.8f * u, 0.70f * u, u, sleep, blink, alpha)
        drawCircle(Color(0xFF111827).copy(alpha = alpha), 0.55f * u, Offset(cx, headTop + 4.7f * u))
    }

    private fun DrawScope.drawBubbleOtter(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val otterBrush = Brush.verticalGradient(
            listOf(Color(0xFFA16207).copy(alpha = alpha), Color(0xFF78350F).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        val cream = Color(0xFFFEF3C7).copy(alpha = alpha)
        drawOval(Color(0xFF78350F).copy(alpha = alpha), Offset(cx + 2.3f * u, bottomY - 2.4f * u), Size(3.6f * u, 1.6f * u))

        if (!sleep) {
            drawOval(otterBrush, Offset(cx - 3.5f * u, bottomY - 4.6f * u), Size(7.0f * u, 4.2f * u))
            drawPlushOutline(Color(0xFF451A03), Offset(cx - 3.5f * u, bottomY - 4.6f * u), Size(7.0f * u, 4.2f * u), u, alpha)
            drawOval(cream, Offset(cx - 2.0f * u, bottomY - 4.1f * u), Size(4.0f * u, 3.1f * u))
            // Little cyan shell on tummy!
            drawCircle(Color(0xFF67E8F9).copy(alpha = alpha), 1.05f * u, Offset(cx, bottomY - 2.4f * u))
            drawPaws(cx, bottomY, u, stride, Color(0xFF78350F), alpha)
        } else {
            drawOval(otterBrush, Offset(cx - 4.3f * u, bottomY - 3.5f * u), Size(8.6f * u, 3.5f * u))
            drawPlushOutline(Color(0xFF451A03), Offset(cx - 4.3f * u, bottomY - 3.5f * u), Size(8.6f * u, 3.5f * u), u, alpha)
        }

        val headTop = topY + hy
        drawCircle(Color(0xFF78350F).copy(alpha = alpha), 1.15f * u, Offset(cx - 3.4f * u, headTop + 2.2f * u))
        drawCircle(Color(0xFF78350F).copy(alpha = alpha), 1.15f * u, Offset(cx + 3.4f * u, headTop + 2.2f * u))
        drawOval(otterBrush, Offset(cx - 4.0f * u, headTop + 1.5f * u), Size(8.0f * u, 5.1f * u))
        drawPlushOutline(Color(0xFF451A03), Offset(cx - 4.0f * u, headTop + 1.5f * u), Size(8.0f * u, 5.1f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        drawOval(cream, Offset(cx - 2.6f * u, headTop + 3.9f * u), Size(5.2f * u, 2.5f * u))
        drawGlossyEyes(cx, headTop + 3.6f * u, 1.75f * u, 0.70f * u, u, sleep, blink, alpha)
        drawOval(Color(0xFF1E293B).copy(alpha = alpha), Offset(cx - 0.65f * u, headTop + 4.3f * u), Size(1.3f * u, 0.8f * u))
    }

    private fun DrawScope.drawEmberDragon(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val redBrush = Brush.verticalGradient(
            listOf(Color(0xFFFB7185).copy(alpha = alpha), Color(0xFFE11D48).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        val gold = Color(0xFFFACC15).copy(alpha = alpha)
        val headTop = topY + hy

        // Mini dragon wing & flame tail
        val wing = Path().apply {
            moveTo(cx + 2.2f * u, bottomY - 4.2f * u)
            lineTo(cx + 5.6f * u, bottomY - 5.9f * u)
            lineTo(cx + 4.6f * u, bottomY - 2.8f * u)
            close()
        }
        drawPath(wing, Color(0xFF9F1239).copy(alpha = alpha))
        drawCircle(Color(0xFFF97316).copy(alpha = alpha), 0.9f * u, Offset(cx + 5.0f * u, bottomY - 2.0f * u))

        if (!sleep) {
            drawPaws(cx, bottomY, u, stride, Color(0xFFBE123C), alpha)
            drawOval(redBrush, Offset(cx - 3.5f * u, bottomY - 4.6f * u), Size(7.0f * u, 4.2f * u))
            drawPlushOutline(Color(0xFF881337), Offset(cx - 3.5f * u, bottomY - 4.6f * u), Size(7.0f * u, 4.2f * u), u, alpha)
            drawOval(Color(0xFFFDE68A).copy(alpha = alpha), Offset(cx - 1.9f * u, bottomY - 4.1f * u), Size(3.8f * u, 3.2f * u))
        } else {
            drawOval(redBrush, Offset(cx - 4.3f * u, bottomY - 3.5f * u), Size(8.6f * u, 3.5f * u))
            drawPlushOutline(Color(0xFF881337), Offset(cx - 4.3f * u, bottomY - 3.5f * u), Size(8.6f * u, 3.5f * u), u, alpha)
        }

        // Golden horns
        drawLine(gold, Offset(cx - 2.2f * u, headTop + 2.0f * u), Offset(cx - 3.0f * u, headTop + 0.1f * u), strokeWidth = 0.9f * u, cap = StrokeCap.Round)
        drawLine(gold, Offset(cx + 2.2f * u, headTop + 2.0f * u), Offset(cx + 3.0f * u, headTop + 0.1f * u), strokeWidth = 0.9f * u, cap = StrokeCap.Round)
        drawOval(redBrush, Offset(cx - 4.0f * u, headTop + 1.4f * u), Size(8.0f * u, 5.2f * u))
        drawPlushOutline(Color(0xFF881337), Offset(cx - 4.0f * u, headTop + 1.4f * u), Size(8.0f * u, 5.2f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop, u, alpha)
        drawGlossyEyes(cx, headTop + 3.7f * u, 1.8f * u, 0.72f * u, u, sleep, blink, alpha, Color(0xFF111827))
        drawCircle(Color(0xFFFDE047).copy(alpha = alpha), 0.35f * u, Offset(cx - 1.1f * u, headTop + 5.1f * u))
        drawCircle(Color(0xFFFDE047).copy(alpha = alpha), 0.35f * u, Offset(cx + 1.1f * u, headTop + 5.1f * u))
    }

    private fun DrawScope.drawLunaOwl(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val owlBrush = Brush.verticalGradient(
            listOf(Color(0xFF818CF8).copy(alpha = alpha), Color(0xFF4F46E5).copy(alpha = alpha)),
            startY = topY + hy,
            endY = bottomY
        )
        val headTop = topY + hy
        if (!sleep) {
            drawPaws(cx, bottomY, u, stride, Color(0xFFFACC15), alpha)
            drawOval(owlBrush, Offset(cx - 4.0f * u, bottomY - 7.5f * u), Size(8.0f * u, 6.8f * u))
            drawPlushOutline(Color(0xFF312E81), Offset(cx - 4.0f * u, bottomY - 7.5f * u), Size(8.0f * u, 6.8f * u), u, alpha)
            drawOval(Color(0xFFE0E7FF).copy(alpha = alpha), Offset(cx - 2.6f * u, bottomY - 4.8f * u), Size(5.2f * u, 3.6f * u))
        } else {
            drawOval(owlBrush, Offset(cx - 4.3f * u, bottomY - 3.6f * u), Size(8.6f * u, 3.6f * u))
            drawPlushOutline(Color(0xFF312E81), Offset(cx - 4.3f * u, bottomY - 3.6f * u), Size(8.6f * u, 3.6f * u), u, alpha)
        }

        // Ear tufts
        drawPointedEars(cx, headTop + 0.2f * u, u, Color(0xFF4338CA), Color(0xFFA5B4FC), alpha, earSpread = 2.7f, earHeight = 2.2f)
        drawOval(owlBrush, Offset(cx - 4.0f * u, headTop + 1.3f * u), Size(8.0f * u, 5.2f * u))
        drawPlushOutline(Color(0xFF312E81), Offset(cx - 4.0f * u, headTop + 1.3f * u), Size(8.0f * u, 5.2f * u), u, alpha)
        drawPlushHeadCrownHighlight(cx, headTop - 0.1f * u, u, alpha)
        // Big owl eye discs
        drawCircle(Color(0xFFFEF08A).copy(alpha = alpha), 1.45f * u, Offset(cx - 1.85f * u, headTop + 3.7f * u))
        drawCircle(Color(0xFFFEF08A).copy(alpha = alpha), 1.45f * u, Offset(cx + 1.85f * u, headTop + 3.7f * u))
        drawGlossyEyes(cx, headTop + 3.7f * u, 1.85f * u, 0.72f * u, u, sleep, blink, alpha)
        val beak = Path().apply {
            moveTo(cx - 0.65f * u, headTop + 4.2f * u)
            lineTo(cx + 0.65f * u, headTop + 4.2f * u)
            lineTo(cx, headTop + 5.4f * u)
            close()
        }
        drawPath(beak, Color(0xFFFACC15).copy(alpha = alpha))
    }

    private fun DrawScope.drawCosmoAlien(cx: Float, topY: Float, bottomY: Float, u: Float, hy: Float, stride: Float, sleep: Boolean, blink: Boolean, alpha: Float) {
        val jellyBrush = Brush.radialGradient(
            colors = listOf(Color(0xFF99F6E4).copy(alpha = alpha), Color(0xFF2DD4BF).copy(alpha = alpha), Color(0xFF0D9488).copy(alpha = alpha)),
            center = Offset(cx - 1.2f * u, topY + hy + 4f * u),
            radius = 7f * u
        )
        val headTop = topY + hy
        // Glowing twin star antennae
        val antC = Color(0xFFFDE047).copy(alpha = alpha)
        drawLine(Color(0xFF5EEAD4).copy(alpha = alpha), Offset(cx - 1.6f * u, headTop + 2.2f * u), Offset(cx - 2.3f * u, headTop + 0.5f * u), strokeWidth = 0.55f * u)
        drawLine(Color(0xFF5EEAD4).copy(alpha = alpha), Offset(cx + 1.6f * u, headTop + 2.2f * u), Offset(cx + 2.3f * u, headTop + 0.5f * u), strokeWidth = 0.55f * u)
        drawCircle(antC, 0.65f * u, Offset(cx - 2.3f * u, headTop + 0.5f * u))
        drawCircle(antC, 0.65f * u, Offset(cx + 2.3f * u, headTop + 0.5f * u))

        val bodyTop = if (sleep) bottomY - 4.4f * u else headTop + 1.6f * u
        val bodyH = (bottomY - bodyTop - if (sleep) 0f else 0.4f * u).coerceAtLeast(3.5f * u)
        val squishX = if (stride > 0f) 0.4f * u else 0f
        drawRoundRect(
            brush = jellyBrush,
            topLeft = Offset(cx - 4.4f * u - squishX * 0.5f, bodyTop),
            size = Size(8.8f * u + squishX, bodyH),
            cornerRadius = CornerRadius(4.2f * u, 4.2f * u)
        )
        drawRoundRect(
            color = Color(0xFF115E59).copy(alpha = alpha * 0.85f),
            topLeft = Offset(cx - 4.4f * u - squishX * 0.5f, bodyTop),
            size = Size(8.8f * u + squishX, bodyH),
            cornerRadius = CornerRadius(4.2f * u, 4.2f * u),
            style = Stroke(width = (0.36f * u).coerceAtLeast(1.1f), join = StrokeJoin.Round)
        )
        // Specular jelly highlight bubble
        drawOval(Color.White.copy(alpha = 0.45f * alpha), Offset(cx - 2.8f * u, bodyTop + 0.8f * u), Size(2.2f * u, 1.0f * u))
        drawGlossyEyes(cx, bodyTop + 2.9f * u, 1.75f * u, 0.72f * u, u, sleep, blink, alpha, Color(0xFF042F2E))
        drawBlush(cx, bodyTop + 4.1f * u, 2.5f * u, u, alpha, Color(0xFF67E8F9))
    }
}
