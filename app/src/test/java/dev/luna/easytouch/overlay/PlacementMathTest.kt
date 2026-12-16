package dev.luna.easytouch.overlay

import dev.luna.easytouch.data.BubbleSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementMathTest {

    private val geometry = ScreenGeometry(
        width = 1000,
        height = 2000,
        leftInset = 0,
        topInset = 100,
        rightInset = 0,
        bottomInset = 100,
    )

    @Test
    fun bubbleBoundsRespectInsetsAndSize() {
        val bounds = PlacementMath.bubbleBounds(geometry, bubbleSize = 100, marginPx = 6)
        assertEquals(6, bounds.left)
        assertEquals(894, bounds.right)
        assertEquals(106, bounds.top)
        assertEquals(1794, bounds.bottom)
    }

    @Test
    fun initialBubblePositionUsesSideAndFraction() {
        assertEquals(894, PlacementMath.initialBubbleX(geometry, BubbleSide.RIGHT, 100, 6))
        assertEquals(6, PlacementMath.initialBubbleX(geometry, BubbleSide.LEFT, 100, 6))
        assertEquals(950, PlacementMath.initialBubbleY(geometry, 0.5f, 100, 6))
        assertEquals(106, PlacementMath.initialBubbleY(geometry, 0f, 100, 6))
        assertEquals(1794, PlacementMath.initialBubbleY(geometry, 1f, 100, 6))
    }

    @Test
    fun snapPicksNearestHorizontalEdge() {
        val bounds = PlacementMath.bubbleBounds(geometry, 100, 6)
        assertEquals(6, PlacementMath.snapTargetX(bounds, geometry.width, 100, 100))
        assertEquals(894, PlacementMath.snapTargetX(bounds, geometry.width, 800, 100))
        assertEquals(0.5f, PlacementMath.yFraction(bounds, 950), 0.001f)
    }

    @Test
    fun rtlSwapsLogicalAndPhysicalSides() {
        assertEquals(BubbleSide.RIGHT, PlacementMath.physicalSide(BubbleSide.LEFT, isRtl = true))
        assertEquals(BubbleSide.LEFT, PlacementMath.physicalSide(BubbleSide.RIGHT, isRtl = true))
        assertEquals(BubbleSide.LEFT, PlacementMath.physicalSide(BubbleSide.LEFT, isRtl = false))
        val logical = PlacementMath.logicalSide(BubbleSide.RIGHT, isRtl = true)
        assertEquals(BubbleSide.LEFT, logical)
        assertEquals(
            BubbleSide.RIGHT,
            PlacementMath.physicalSide(logical, isRtl = true),
        )
    }

    @Test
    fun panelTargetPlacesNextToBubbleAndClamps() {
        val rightAnchor = PanelAnchor(
            bubbleCenterX = 900f,
            bubbleCenterY = 950f,
            bubbleLeft = 850f,
            bubbleRight = 950f,
            side = BubbleSide.RIGHT,
        )
        val right = PlacementMath.panelTarget(
            geometry = geometry,
            panelWidth = 300,
            panelHeight = 400,
            anchor = rightAnchor,
            smartPlacement = true,
            marginPx = 8f,
            gapPx = 12f,
        )
        assertEquals(538, right.x)
        assertEquals(750, right.y)

        val leftAnchor = rightAnchor.copy(
            bubbleLeft = 50f,
            bubbleRight = 150f,
            side = BubbleSide.LEFT,
        )
        val left = PlacementMath.panelTarget(
            geometry = geometry,
            panelWidth = 300,
            panelHeight = 400,
            anchor = leftAnchor,
            smartPlacement = true,
            marginPx = 8f,
            gapPx = 12f,
        )
        assertEquals(162, left.x)
    }

    @Test
    fun panelTargetWithoutSmartPlacementCentersHorizontallyAndDocksBottom() {
        val anchor = PanelAnchor(500f, 950f, 450f, 550f, BubbleSide.RIGHT)
        val target = PlacementMath.panelTarget(
            geometry = geometry,
            panelWidth = 300,
            panelHeight = 400,
            anchor = anchor,
            smartPlacement = false,
            marginPx = 8f,
            gapPx = 12f,
        )
        assertEquals(350, target.x)
        assertEquals(1492, target.y)
        assertTrue(target.y <= geometry.height - geometry.bottomInset)
    }

    @Test
    fun panelTargetClampsTinyPanelSizeSafely() {
        val anchor = PanelAnchor(500f, 950f, 450f, 550f, BubbleSide.RIGHT)
        val target = PlacementMath.panelTarget(
            geometry = geometry,
            panelWidth = 0,
            panelHeight = 0,
            anchor = anchor,
            smartPlacement = true,
            marginPx = 8f,
            gapPx = 12f,
        )
        assertEquals(PointPx(0, 0), target)
    }
}
