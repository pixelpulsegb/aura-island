package app.auraisland.core.engine

import android.graphics.Rect
import android.graphics.RectF
import android.view.DisplayCutout
import kotlin.math.abs
import kotlin.math.roundToInt

enum class CutoutShapeKind(val label: String) {
    CENTER_PUNCH_HOLE("Center Punch-Hole"),
    LEFT_CORNER_HOLE("Left Corner Punch-Hole"),
    RIGHT_CORNER_HOLE("Right Corner Punch-Hole"),
    DUAL_PILL("Dual-Camera Pill"),
    TOP_NOTCH("Top Notch / Teardrop"),
    NO_CUTOUT("No Cutout (Floating Pill)")
}

data class DetectedCutoutResult(
    val kind: CutoutShapeKind,
    val offsetXDp: Float,
    val offsetYDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val cornerRadiusDp: Float
) {
    val summary: String
        get() = "${kind.label} • ${widthDp.roundToInt()}×${heightDp.roundToInt()} dp"
}

/**
 * Universal Android display cutout detector supporting:
 * - Center punch-holes (Pixel, Samsung Galaxy S/A, Nothing, OnePlus 12/13, Xiaomi)
 * - Left & right corner punch-holes (OnePlus 8-11, Motorola, Realme, Redmi)
 * - Dual-camera pills (Honor Magic, Huawei, Galaxy S10+, dual-lens cutouts)
 * - Top notches & waterdrop/teardrop cutouts
 * - No-cutout / under-display-camera phones & tablets (Sony Xperia, RedMagic, Z Fold inner UDC)
 *
 * Guards against OEMs whose DisplayCutout.cutoutPath includes full-screen corner curves.
 */
object DisplayCutoutDetector {

    fun detectFromWindowInsets(
        cutout: DisplayCutout?,
        statusBarTopPx: Int,
        screenWidthPx: Int,
        screenHeightPx: Int,
        density: Float
    ): DetectedCutoutResult {
        val safeDensity = density.coerceAtLeast(1f)
        val safeScreenW = screenWidthPx.coerceAtLeast(320)
        val safeScreenH = screenHeightPx.coerceAtLeast(320)

        if (cutout == null) {
            return fallbackNoCutout(statusBarTopPx, safeDensity)
        }

        // 1. Find the top-edge camera bounding rect (prefer boundingRectTop; fallback to top-most rect in boundingRects)
        val topRect: Rect? = cutout.boundingRectTop.takeIf { !it.isEmpty }
            ?: cutout.boundingRects.firstOrNull { rect ->
                !rect.isEmpty &&
                    rect.top < (safeScreenH * 0.18f) &&
                    rect.width() < (safeScreenW * 0.65f)
            }

        // 2. Inspect exact cutoutPath only if its bounds are sane and match the top camera region
        // (protects against OEMs that include display corner arcs inside cutoutPath!)
        var exactRectF: RectF? = null
        val path = cutout.cutoutPath
        if (path != null) {
            val bounds = RectF()
            @Suppress("DEPRECATION")
            path.computeBounds(bounds, true)
            val widthOk = !bounds.isEmpty &&
                bounds.width() >= 10f * safeDensity &&
                bounds.width() <= safeScreenW * 0.55f
            val heightOk = bounds.height() >= 8f * safeDensity &&
                bounds.height() <= safeScreenH * 0.18f
            val matchesTopRect = topRect == null || (
                bounds.width() <= topRect.width() + 8f * safeDensity &&
                    bounds.height() <= topRect.height() + 8f * safeDensity &&
                    bounds.top <= topRect.bottom + 4f * safeDensity
                )
            if (widthOk && heightOk && matchesTopRect) {
                exactRectF = bounds
            }
        }

        return analyzeGeometry(
            topRectLeft = topRect?.left?.toFloat(),
            topRectTop = topRect?.top?.toFloat(),
            topRectWidth = topRect?.width()?.toFloat(),
            topRectHeight = topRect?.height()?.toFloat(),
            exactLeft = exactRectF?.left,
            exactTop = exactRectF?.top,
            exactWidth = exactRectF?.width(),
            exactHeight = exactRectF?.height(),
            statusBarTopPx = statusBarTopPx.toFloat(),
            screenWidthPx = safeScreenW.toFloat(),
            density = safeDensity
        )
    }

    /**
     * Pure geometric classifier & normalizer (unit-testable across all phone cutout shapes).
     */
    fun analyzeGeometry(
        topRectLeft: Float?,
        topRectTop: Float?,
        topRectWidth: Float?,
        topRectHeight: Float?,
        exactLeft: Float? = null,
        exactTop: Float? = null,
        exactWidth: Float? = null,
        exactHeight: Float? = null,
        statusBarTopPx: Float = 0f,
        screenWidthPx: Float,
        density: Float
    ): DetectedCutoutResult {
        val safeDensity = density.coerceAtLeast(1f)
        val screenWidthDp = (screenWidthPx / safeDensity).coerceAtLeast(320f)

        val hasExact = exactLeft != null && exactTop != null && exactWidth != null && exactHeight != null &&
            exactWidth > 0f && exactHeight > 0f
        val hasTop = topRectLeft != null && topRectTop != null && topRectWidth != null && topRectHeight != null &&
            topRectWidth > 0f && topRectHeight > 0f

        if (!hasExact && !hasTop) {
            return fallbackNoCutout(statusBarTopPx.roundToInt(), safeDensity)
        }

        val leftPx: Float
        val topPx: Float
        val widthPx: Float
        val heightPx: Float

        if (hasExact) {
            leftPx = exactLeft!!
            topPx = exactTop!!
            widthPx = exactWidth!!
            heightPx = exactHeight!!
        } else {
            val rawW = topRectWidth!!
            val rawH = topRectHeight!!
            val rawTop = topRectTop!!
            leftPx = topRectLeft!!
            widthPx = rawW
            // On punch-hole phones, boundingRectTop starts at y=0 (includes top bezel margin above lens!),
            // so if it's taller than it is wide (narrow punch-hole column), estimate circular lens at bottom of rect.
            // On wide pills or notches (rawW > rawH * 1.18f), preserve the ACTUAL rawH so we NEVER blow up height!
            if (rawTop <= 2f && rawH > rawW * 1.15f && rawW <= 44f * safeDensity) {
                heightPx = rawW
                topPx = (rawTop + rawH - heightPx).coerceAtLeast(0f)
            } else {
                heightPx = rawH
                topPx = rawTop.coerceAtLeast(0f)
            }
        }

        val rawWidthDp = widthPx / safeDensity
        val rawHeightDp = heightPx / safeDensity
        val topDp = topPx / safeDensity
        val centerXDp = (leftPx + widthPx / 2f) / safeDensity
        val rawOffsetXDp = centerXDp - (screenWidthDp / 2f)

        val aspectRatio = rawWidthDp / rawHeightDp.coerceAtLeast(1f)
        val isAttachedToTopEdge = topDp <= 3.5f

        val kind = when {
            aspectRatio >= 1.38f && !isAttachedToTopEdge -> CutoutShapeKind.DUAL_PILL
            isAttachedToTopEdge && aspectRatio >= 1.25f -> CutoutShapeKind.TOP_NOTCH
            rawOffsetXDp <= -(screenWidthDp * 0.16f) -> CutoutShapeKind.LEFT_CORNER_HOLE
            rawOffsetXDp >= (screenWidthDp * 0.16f) -> CutoutShapeKind.RIGHT_CORNER_HOLE
            isAttachedToTopEdge -> CutoutShapeKind.TOP_NOTCH
            else -> CutoutShapeKind.CENTER_PUNCH_HOLE
        }

        val paddedWidthDp = (rawWidthDp + 2.5f).coerceIn(22f, 136f)
        val paddedHeightDp = (rawHeightDp + 2.5f).coerceIn(22f, 48f)

        // Snap near-center offsets (< 3dp OEM rounding jitter) cleanly to 0dp
        val maxOffsetX = ((screenWidthDp / 2f) - (paddedWidthDp / 2f) - 12f).coerceAtLeast(0f)
        val offsetXDp = if (abs(rawOffsetXDp) < 3f) {
            0f
        } else {
            rawOffsetXDp.coerceIn(-maxOffsetX, maxOffsetX)
        }

        // For notches attached at y=0, give a tiny 2dp polish offset or sit flush at top; for holes use exact topDp
        val offsetYDp = (topDp - 1f).coerceIn(0f, 56f)
        val cornerRadiusDp = (minOf(paddedWidthDp, paddedHeightDp) / 2f).coerceIn(11f, 28f)

        return DetectedCutoutResult(
            kind = kind,
            offsetXDp = (offsetXDp * 10f).roundToInt() / 10f,
            offsetYDp = (offsetYDp * 10f).roundToInt() / 10f,
            widthDp = (paddedWidthDp * 10f).roundToInt() / 10f,
            heightDp = (paddedHeightDp * 10f).roundToInt() / 10f,
            cornerRadiusDp = (cornerRadiusDp * 10f).roundToInt() / 10f
        )
    }

    private fun fallbackNoCutout(statusBarTopPx: Int, density: Float): DetectedCutoutResult {
        val statusBarDp = if (statusBarTopPx > 0) (statusBarTopPx / density) else 32f
        val pillH = 30f
        val centeredY = ((statusBarDp - pillH) / 2f).coerceIn(6f, 24f)
        return DetectedCutoutResult(
            kind = CutoutShapeKind.NO_CUTOUT,
            offsetXDp = 0f,
            offsetYDp = centeredY,
            widthDp = 36f,
            heightDp = pillH,
            cornerRadiusDp = 18f
        )
    }
}
