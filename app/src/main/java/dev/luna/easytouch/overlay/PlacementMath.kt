package dev.luna.easytouch.overlay

import dev.luna.easytouch.data.BubbleSide
import kotlin.math.roundToInt

data class PanelAnchor(
    val bubbleCenterX: Float,
    val bubbleCenterY: Float,
    val bubbleLeft: Float,
    val bubbleRight: Float,
    val side: BubbleSide,
)

data class BubbleBounds(
    val left: Int,
    val right: Int,
    val top: Int,
    val bottom: Int,
)

data class PointPx(
    val x: Int,
    val y: Int,
)

object PlacementMath {

    fun bubbleBounds(
        geometry: ScreenGeometry,
        bubbleSize: Int,
        marginPx: Int,
    ): BubbleBounds {
        val left = geometry.leftInset + marginPx
        val right = (geometry.width - geometry.rightInset - bubbleSize - marginPx)
            .coerceAtLeast(left)
        val top = geometry.topInset + marginPx
        val bottom = (geometry.height - geometry.bottomInset - bubbleSize - marginPx)
            .coerceAtLeast(top)
        return BubbleBounds(left, right, top, bottom)
    }

    fun initialBubbleX(
        geometry: ScreenGeometry,
        side: BubbleSide,
        bubbleSize: Int,
        marginPx: Int,
    ): Int {
        val bounds = bubbleBounds(geometry, bubbleSize, marginPx)
        return if (side == BubbleSide.RIGHT) bounds.right else bounds.left
    }

    fun initialBubbleY(
        geometry: ScreenGeometry,
        yFraction: Float,
        bubbleSize: Int,
        marginPx: Int,
    ): Int {
        val bounds = bubbleBounds(geometry, bubbleSize, marginPx)
        val fraction = yFraction.coerceIn(0f, 1f)
        return (bounds.top + (bounds.bottom - bounds.top) * fraction).roundToInt()
    }

    fun snapTargetX(
        bounds: BubbleBounds,
        geometryWidth: Int,
        currentX: Int,
        bubbleSize: Int,
    ): Int {
        val center = currentX + bubbleSize / 2f
        return if (center < geometryWidth / 2f) bounds.left else bounds.right
    }

    fun yFraction(bounds: BubbleBounds, targetY: Int): Float =
        if (bounds.bottom > bounds.top) {
            (targetY - bounds.top).toFloat() / (bounds.bottom - bounds.top)
        } else {
            0f
        }

    /** Converts the configured logical side to a physical screen side. */
    fun physicalSide(configured: BubbleSide, isRtl: Boolean): BubbleSide {
        if (!isRtl) return configured
        return if (configured == BubbleSide.LEFT) BubbleSide.RIGHT else BubbleSide.LEFT
    }

    /** Converts a physical screen side back to the configured logical side. */
    fun logicalSide(physical: BubbleSide, isRtl: Boolean): BubbleSide =
        physicalSide(physical, isRtl)

    fun panelTarget(
        geometry: ScreenGeometry,
        panelWidth: Int,
        panelHeight: Int,
        anchor: PanelAnchor,
        smartPlacement: Boolean,
        marginPx: Float,
        gapPx: Float,
    ): PointPx {
        if (panelWidth <= 0 || panelHeight <= 0) return PointPx(0, 0)
        val minX = geometry.leftInset + marginPx
        val maxX = (geometry.width - geometry.rightInset - panelWidth - marginPx)
            .coerceAtLeast(minX)
        val minY = geometry.topInset + marginPx
        val maxY = (geometry.height - geometry.bottomInset - panelHeight - marginPx)
            .coerceAtLeast(minY)
        val x = when {
            !smartPlacement ->
                ((geometry.width - panelWidth) / 2f).coerceIn(minX, maxX)
            anchor.side == BubbleSide.RIGHT ->
                (anchor.bubbleLeft - gapPx - panelWidth).coerceIn(minX, maxX)
            else ->
                (anchor.bubbleRight + gapPx).coerceIn(minX, maxX)
        }
        val y = if (!smartPlacement) {
            maxY
        } else {
            (anchor.bubbleCenterY - panelHeight / 2f).coerceIn(minY, maxY)
        }
        return PointPx(x.roundToInt(), y.roundToInt())
    }
}
