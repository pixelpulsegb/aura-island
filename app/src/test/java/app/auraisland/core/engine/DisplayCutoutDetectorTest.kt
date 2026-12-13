package app.auraisland.core.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayCutoutDetectorTest {

    @Test
    fun detectsCenterPunchHoleAccurately() {
        // 412dp screen @ 3x density (1236px), centered 30dp punch-hole at y = 16dp
        val result = DisplayCutoutDetector.analyzeGeometry(
            topRectLeft = 573f,
            topRectTop = 0f,
            topRectWidth = 90f,
            topRectHeight = 138f,
            exactLeft = 573f,
            exactTop = 48f,
            exactWidth = 90f,
            exactHeight = 90f,
            statusBarTopPx = 144f,
            screenWidthPx = 1236f,
            density = 3f
        )
        assertEquals(CutoutShapeKind.CENTER_PUNCH_HOLE, result.kind)
        assertEquals(0f, result.offsetXDp, 0.1f)
        assertEquals(32.5f, result.widthDp, 0.5f)
        assertEquals(32.5f, result.heightDp, 0.5f)
        assertEquals(15f, result.offsetYDp, 0.5f)
    }

    @Test
    fun detectsLeftCornerPunchHoleWithoutOffscreenOverflow() {
        // OnePlus-style left corner camera at x = 24dp..54dp on a 400dp screen @ 3x density
        val result = DisplayCutoutDetector.analyzeGeometry(
            topRectLeft = 72f,
            topRectTop = 0f,
            topRectWidth = 90f,
            topRectHeight = 132f,
            exactLeft = 72f,
            exactTop = 42f,
            exactWidth = 90f,
            exactHeight = 90f,
            statusBarTopPx = 132f,
            screenWidthPx = 1200f,
            density = 3f
        )
        assertEquals(CutoutShapeKind.LEFT_CORNER_HOLE, result.kind)
        assertTrue(result.offsetXDp < -100f)
        assertEquals(32.5f, result.widthDp, 0.5f)
    }

    @Test
    fun detectsDualCameraPillWithoutBlowingUpHeight() {
        // Honor Magic / S10+ style dual-camera pill: 86dp wide x 26dp tall at y = 12dp
        val result = DisplayCutoutDetector.analyzeGeometry(
            topRectLeft = 480f,
            topRectTop = 36f,
            topRectWidth = 258f,
            topRectHeight = 78f,
            statusBarTopPx = 126f,
            screenWidthPx = 1218f,
            density = 3f
        )
        assertEquals(CutoutShapeKind.DUAL_PILL, result.kind)
        assertEquals(88.5f, result.widthDp, 0.5f)
        assertEquals(28.5f, result.heightDp, 0.5f)
        assertEquals(0f, result.offsetXDp, 0.5f)
    }

    @Test
    fun detectsTopNotchAndNoCutoutGracefully() {
        val notch = DisplayCutoutDetector.analyzeGeometry(
            topRectLeft = 450f,
            topRectTop = 0f,
            topRectWidth = 300f,
            topRectHeight = 96f,
            statusBarTopPx = 108f,
            screenWidthPx = 1200f,
            density = 3f
        )
        assertEquals(CutoutShapeKind.TOP_NOTCH, notch.kind)
        assertEquals(34.5f, notch.heightDp, 0.5f)

        val noCutout = DisplayCutoutDetector.analyzeGeometry(
            topRectLeft = null,
            topRectTop = null,
            topRectWidth = null,
            topRectHeight = null,
            statusBarTopPx = 96f,
            screenWidthPx = 1200f,
            density = 3f
        )
        assertEquals(CutoutShapeKind.NO_CUTOUT, noCutout.kind)
        assertEquals(0f, noCutout.offsetXDp, 0.1f)
        assertEquals(36f, noCutout.widthDp, 0.1f)
    }

    @Test
    fun detectsPixelPunchHoleWhenCutoutStartsAtTopZero() {
        // Pixel Pro style: DisplayCutout bounds include bezel down from y=0 (38dp wide x 48dp tall)
        val result = DisplayCutoutDetector.analyzeGeometry(
            topRectLeft = 561f,
            topRectTop = 0f,
            topRectWidth = 114f,
            topRectHeight = 144f,
            exactLeft = 561f,
            exactTop = 0f,
            exactWidth = 114f,
            exactHeight = 144f,
            statusBarTopPx = 156f,
            screenWidthPx = 1236f,
            density = 3f
        )
        assertEquals(CutoutShapeKind.CENTER_PUNCH_HOLE, result.kind)
        assertEquals(0f, result.offsetXDp, 0.1f)
        assertTrue("Expected offsetYDp in 10..16dp, got ${result.offsetYDp}", result.offsetYDp in 10f..16f)
        assertTrue("Expected compact heightDp <= 38dp, got ${result.heightDp}", result.heightDp <= 38f)
    }
}
